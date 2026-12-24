package dev.worldkeepers.test;

import com.google.gson.JsonObject;
import dev.worldkeepers.world.WorldSystem;
import dev.worldkeepers.combat.*;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.story.Talks;
import dev.worldkeepers.trades.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** The three trades from the first step to the last, and every fish. */
public final class TradesTests implements FabricGameTest {
    private static ServerPlayer player(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        p.setGameMode(GameType.SURVIVAL);
        TradesSystem.flags(p);
        return p;
    }

    private static CompoundTag mine(ServerPlayer p) {
        return Keeper.of(p).sub("trades");
    }

    private static ItemStack stack(String s) {
        return StorySystem.stack(s);
    }

    private static int has(ServerPlayer p, String id) {
        return p.getInventory().countItem(BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(id)));
    }

    /** The talk offers the lesson, and the lesson brings the step. */
    private static void learn(GameTestHelper t, ServerPlayer p, String trade, int n) {
        t.assertTrue(Keeper.of(p).flag("trades:" + trade + "_ready"), trade + " " + n + " is not ready: " + mine(p));
        Hooks.signal(p, "trades:learn_" + trade);
        t.assertTrue(mine(p).getInt(trade) == n, trade + " did not get to " + n);
        t.assertTrue(!Keeper.of(p).flag("trades:" + trade + "_ready"), trade + " " + n + " can be learned twice");
    }

    private static Weapon weapon(String ns, int i) {
        return CombatSystem.WEAPONS.entrySet().stream().filter(e -> e.getKey().startsWith(ns + ":") && !(e.getValue().family instanceof Relic)).map(Map.Entry::getValue).skip(i).findFirst().orElseThrow();
    }

    private static void hold(ServerPlayer p, ItemStack s) {
        p.getInventory().selected = 0;
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400, batch = "trades_smith")
    public void smithToTheEnd(GameTestHelper t) {
        ServerPlayer p = player(t);
        Keeper.of(p).tag().putInt("forged", 1);
        t.runAfterDelay(30, () -> {
            learn(t, p, "smith", 1);
            // Apart, together, apart: nothing is lost by a wrong decision.
            ItemStack good = new ItemStack(weapon("buried_sun", 0));
            good.set(CombatSystem.TIER, 3);
            good.set(CombatSystem.QUIRKS, List.of("burst"));
            hold(p, good.copy());
            t.assertTrue(Smith.make(p, "apart") && p.getInventory().countItem(good.getItem()) == 0 && has(p, "buried_sun:embersteel") == 5, "apart: " + p.getInventory().items.stream().filter(i -> !i.isEmpty()).toList());
            t.assertTrue(Smith.make(p, "again") && ItemStack.isSameItemSameComponents(p.getInventory().getItem(0), good) && has(p, "buried_sun:embersteel") == 0 && has(p, "worldkeepers:coin") == 0, "as it was: " + p.getInventory().getItem(0));
            hold(p, new ItemStack(weapon("buried_sun", 1)));
            t.assertTrue(Smith.make(p, "apart"), "apart 2");
            learn(t, p, "smith", 2);
            p.getInventory().clearContent();
            // Every weapon into every sibling, and what does not fit wakes up again.
            int turns = 0;
            for (Weapon a : CombatSystem.WEAPONS.values()) {
                if (a.family instanceof Relic) continue;
                for (Map.Entry<String, Weapon> b : CombatSystem.WEAPONS.entrySet()) {
                    if (b.getValue().family != a.family || b.getValue() == a) continue;
                    ItemStack s = new ItemStack(a);
                    s.set(CombatSystem.TIER, 4);
                    s.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Bess"));
                    s.set(CombatSystem.QUIRKS, List.of("burst"));
                    hold(p, s);
                    Smith.Work w = Smith.list(p, mine(p)).stream().filter(x -> x.key().equals("turn:" + b.getKey())).findFirst().orElse(null);
                    t.assertTrue(w != null && w.result().is(b.getValue()) && CombatSystem.tier(w.result()) == 4 && w.result().getHoverName().getString().contains("Bess") && w.result().getOrDefault(CombatSystem.QUIRKS, List.of()).contains("burst"), "turn into " + b.getKey());
                    turns++;
                }
            }
            t.assertTrue(turns > 100, "only " + turns + " turns");
            Weapon blade = CombatSystem.WEAPONS.values().stream().filter(w -> w.type == Type.SWORD && w.family.id.startsWith("buried_sun:")).findFirst().orElseThrow();
            String bow = CombatSystem.WEAPONS.entrySet().stream().filter(e -> e.getValue().family == blade.family && !(Set.of(Type.SWORD, Type.GREATSWORD, Type.DAGGERS, Type.SPEAR, Type.SHIELD, Type.SCYTHE, Type.GAUNTLETS, Type.FLAIL).contains(e.getValue().type))).map(Map.Entry::getKey).findFirst().orElseThrow();
            ItemStack s = new ItemStack(blade);
            s.set(CombatSystem.QUIRKS, List.of("bounce", "burst"));
            hold(p, s);
            p.getInventory().add(stack("buried_sun:embersteel*64"));
            t.assertTrue(Smith.make(p, "turn:" + bow) && Smith.asleep(p.getMainHandItem()).equals(List.of("bounce")), "asleep: " + Smith.asleep(p.getMainHandItem()));
            t.assertTrue(Smith.make(p, "turn:" + BuiltInRegistries.ITEM.getKey(blade)) && p.getMainHandItem().get(CombatSystem.QUIRKS).size() == 2 && Smith.asleep(p.getMainHandItem()).isEmpty(), "awake again");
            p.setItemInHand(InteractionHand.OFF_HAND, stack("buried_sun:embersteel*2"));
            p.getInventory().items.replaceAll(i -> BuiltInRegistries.ITEM.getKey(i.getItem()).toString().equals("buried_sun:embersteel") ? ItemStack.EMPTY : i);
            t.assertTrue(Smith.make(p, "turn:" + bow) && p.getOffhandItem().isEmpty(), "metal in the other hand counts, and is spent");
            learn(t, p, "smith", 3);
            t.assertTrue(has(p, "trades:folding_forge") == 1, "no folding forge");
            Hooks.signal(p, "craft:" + BuiltInRegistries.ITEM.getKey(weapon("museum", 0)));
            Hooks.signal(p, "worldkeepers:upgraded");
            t.assertTrue(!Keeper.of(p).flag("trades:smith_ready"), "one upgrade is the metal of two worlds");
            Hooks.signal(p, "craft:" + BuiltInRegistries.ITEM.getKey(weapon("workshop", 0)));
            learn(t, p, "smith", 4);
            p.getInventory().clearContent();
            hold(p, new ItemStack(blade));
            ItemStack old = new ItemStack(weapon("museum", 0));
            old.set(CombatSystem.QUIRKS, List.of("ember"));
            p.getInventory().setItem(5, old);
            t.assertTrue(Smith.make(p, "habit:5:ember") && p.getMainHandItem().get(CombatSystem.QUIRKS).equals(List.of("ember")) && p.getInventory().getItem(5).getItem() != old.getItem(), "habit");
            Hooks.signal(p, "kill:trades:lost_trunk");
            learn(t, p, "smith", 5);
            p.getInventory().clearContent();
            hold(p, new ItemStack(blade));
            p.getInventory().setItem(5, new ItemStack(weapon("museum", 0)));
            p.getInventory().setItem(6, stack("buried_sun:embersteel*4"));
            t.assertTrue(Smith.make(p, "two:5"), "two on one handle");
            ItemStack both = p.getMainHandItem().copy();
            Smith.flip(p);
            t.assertTrue(p.getMainHandItem().is(weapon("museum", 0)), "it did not turn over");
            p.getCooldowns().tick();
            Smith.flip(p);
            t.assertTrue(ItemStack.isSameItemSameComponents(p.getMainHandItem(), both), "it is not the same after two turns");
            t.assertTrue(Smith.make(p, "split") && p.getMainHandItem().is(blade) && p.getInventory().countItem(weapon("museum", 0)) == 1, "split");
            CombatTests.leave(p);
            t.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600, batch = "trades_cook")
    public void cookToTheEnd(GameTestHelper t) {
        ServerPlayer p = player(t);
        Hooks.signal(p, "craft:minecraft:bread", 1);
        Hooks.signal(p, "craft:minecraft:bread", 1);
        learn(t, p, "cook", 1);
        Hooks.signal(p, "craft:trades:penny_fry", 2);
        t.runAfterDelay(5, () -> {
            t.assertTrue(has(p, "trades:penny_fry") == 1, "no portion too many");
            learn(t, p, "cook", 2);
            for (String d : List.of("minecraft:bread", "minecraft:cookie", "trades:carp_boil", "minecraft:cooked_beef")) Hooks.signal(p, "craft:" + d, 1);
            learn(t, p, "cook", 3);
            p.getInventory().clearContent();
            p.getFoodData().setFoodLevel(5);
            hold(p, stack("trades:penny_fry*3"));
            p.startUsingItem(InteractionHand.MAIN_HAND);
            // Nobody sits at the keys of this player, so its hands need a push.
            for (int i = 1; i < 12; i++) t.runAfterDelay(i, p::doTick);
        });
        t.runAfterDelay(18, () -> {
            t.assertTrue(p.getMainHandItem().getCount() == 2 && p.getFoodData().getFoodLevel() > 5, "not eaten in two bites: " + p.getMainHandItem());
            hold(p, stack("trades:penny_fry*9"));
            ServerPlayer friend = t.makeMockServerPlayerInLevel();
            friend.setGameMode(GameType.SURVIVAL);
            friend.moveTo(p.getX() + 1, p.getY(), p.getZ());
            friend.getFoodData().setFoodLevel(3);
            t.assertTrue(Cook.feed(p, friend, p.getMainHandItem()) && friend.getFoodData().getFoodLevel() > 3, "the friend is still hungry");
            var wolf = t.spawn(EntityType.WOLF, 5, 1, 5);
            wolf.tame(p);
            wolf.setHealth(1);
            t.assertTrue(Cook.feed(p, wolf, p.getMainHandItem()) && wolf.getHealth() > 5, "the wolf");
            var z = t.spawn(EntityType.ZOMBIE, 5, 1, 4);
            Cook.feed(p, z, p.getMainHandItem());
            t.assertTrue(p.getMainHandItem().getCount() == 6, "three dishes for three: " + p.getMainHandItem());
            Cook.feed(p, z, p.getMainHandItem());
            t.assertTrue(p.getMainHandItem().getCount() == 6, "it eats for ever");
            z.discard();
            wolf.discard();
            CombatTests.leave(friend);
            learn(t, p, "cook", 4);
            dev.worldkeepers.pantry.Foods.dish(p, "long_lunch", 2000);
        });
        t.runAfterDelay(24, () -> dev.worldkeepers.pantry.Foods.dish(p, "iron_ration", 4000));
        t.runAfterDelay(30, () -> {
            t.assertTrue(p.getMaxHealth() > 20 && p.getArmorValue() >= 8, "two long dishes: health " + p.getMaxHealth() + ", armour " + p.getArmorValue());
            for (String d : List.of("minecraft:bread", "museum:x", "trades:trout_to_go", "trades:cousin_noodles")) if (!d.endsWith("x")) Hooks.signal(p, "craft:" + d, 1);
            learn(t, p, "cook", 5);
            t.assertTrue(has(p, "trades:long_pot") == 1, "no pot");
            BlockPos pot = t.absolutePos(new BlockPos(6, 1, 6));
            t.getLevel().setBlockAndUpdate(pot, BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("trades:long_pot")).defaultBlockState());
            Hooks.Use use = Hooks.USES.get("trades:long_pot");
            for (String d : List.of("trades:penny_fry", "trades:penny_fry", "trades:carp_boil", "trades:trout_to_go")) {
                ItemStack s = stack(d);
                use.use(p, t.getLevel(), pot, s);
            }
            p.removeAllEffects();
            for (int i = 0; i < 6; i++) use.use(p, t.getLevel(), pot, ItemStack.EMPTY);
            var fire = p.getEffect(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE);
            t.assertTrue(fire != null && fire.getDuration() > 4700 && p.hasEffect(net.minecraft.world.effect.MobEffects.LUCK) && p.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED), "three bowls, three effects: " + p.getActiveEffects());
            t.assertTrue(dev.worldkeepers.ui.Feats.has(p, "trades:full_table"), "six bowls did not empty it");
            // Two dishes in, and then somebody breaks it.
            use.use(p, t.getLevel(), pot, stack("trades:penny_fry"));
            use.use(p, t.getLevel(), pot, stack("trades:carp_boil"));
            t.getLevel().setBlockAndUpdate(pot, Blocks.AIR.defaultBlockState());
        });
        BlockPos half = t.absolutePos(new BlockPos(1, 1, 6));
        t.runAfterDelay(48, () -> {
            p.getInventory().clearContent();
            t.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(half).inflate(12)).forEach(Entity::discard);
            t.getLevel().setBlockAndUpdate(half, BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("trades:long_pot")).defaultBlockState());
            for (String d : List.of("trades:penny_fry", "trades:carp_boil", "trades:trout_to_go")) Hooks.USES.get("trades:long_pot").use(p, t.getLevel(), half, stack(d));
            for (int i = 0; i < 3; i++) Hooks.USES.get("trades:long_pot").use(p, t.getLevel(), half, ItemStack.EMPTY);
            t.getLevel().setBlockAndUpdate(half, Blocks.AIR.defaultBlockState());
        });
        t.runAfterDelay(68, () -> {
            int left = p.getInventory().items.stream().mapToInt(ItemStack::getCount).sum() + t.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(half).inflate(6)).stream().mapToInt(e -> e.getItem().getCount()).sum();
            t.assertTrue(left == 1, "three bowls left are one dish, not " + left);
            CombatTests.leave(p);
            t.succeed();
        });
        t.runAfterDelay(47, () -> {
            int lying = t.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(t.absolutePos(new BlockPos(6, 1, 6))).inflate(4)).size() + has(p, "trades:penny_fry") / 9;
            t.assertTrue(lying >= 2 || has(p, "trades:carp_boil") > 0, "what was in the pot is gone");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 900, batch = "trades_finder")
    public void finderToTheEnd(GameTestHelper t) {
        ServerPlayer p = player(t);
        Hooks.signal(p, "chest:x");
        Hooks.signal(p, "chest:y");
        learn(t, p, "finder", 1);
        for (int i = 0; i < 2; i++) {
            BlockPos at = t.absolutePos(new BlockPos(5, 0, 5 + i));
            t.getLevel().setBlockAndUpdate(at, Blocks.DIRT.defaultBlockState());
            Finder.put(p, new Finder.Knock(t.getLevel(), at, false));
            t.assertTrue(p.gameMode.destroyBlock(at) && Finder.knocking(p) == null && has(p, "worldkeepers:coin") > 0, "nothing in the ground");
        }
        learn(t, p, "finder", 2);
        t.assertTrue(has(p, "trades:label") == 4, "no labels");
        p.getInventory().clearContent();
        hold(p, stack("trades:label*3"));
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.DIAMOND, 7));
        Hooks.USES.get("trades:label").use(p, t.getLevel(), null, p.getMainHandItem());
        t.assertTrue(Finder.labelled(p.getOffhandItem()) && p.getMainHandItem().getCount() == 2, "no label on it");
        ItemStack lost = p.getOffhandItem().copy();
        p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        ItemEntity e = new ItemEntity(t.getLevel(), p.getX() + 3, p.getY() + 1, p.getZ(), lost);
        t.getLevel().addFreshEntity(e);
        e.hurt(t.getLevel().damageSources().lava(), 100);
        t.runAfterDelay(20, () -> {
            t.assertTrue(has(p, "minecraft:diamond") == 7, "burned, and it did not come back");
            t.assertTrue(p.getInventory().items.stream().noneMatch(Finder::labelled), "the label is not tired");
            for (Fishing.Fish f : Fishing.fish().get("museum").subList(0, 3)) {
                Hooks.signal(p, "trades:rod");
                Fishing.Cast c = Fishing.start(p, Fishing.water("museum"), p.position().add(0, 0, 5), new ItemStack(Items.FISHING_ROD));
                c.take(f);
                c.caught();
                c.end();
            }
            t.assertTrue(has(p, "minecraft:fishing_rod") == 1, "one rod, not " + has(p, "minecraft:fishing_rod"));
            learn(t, p, "finder", 3);
            t.assertTrue(has(p, "trades:twig") == 1, "no twig: " + p.getInventory().items.stream().filter(i -> !i.isEmpty()).toList());
            t.setBlock(new BlockPos(6, 1, 6), Blocks.GOLD_ORE);
            for (String s : List.of("minecraft:raw_gold", "minecraft:stone", "buried_sun:embersteel")) {
                hold(p, stack("trades:twig"));
                p.setItemInHand(InteractionHand.OFF_HAND, stack(s));
                p.getCooldowns().removeCooldown(p.getMainHandItem().getItem());
                Hooks.USES.get("trades:twig").use(p, t.getLevel(), null, p.getMainHandItem());
            }
            Vec3 gold = Finder.nearest(p, new ItemStack(Items.RAW_GOLD));
            t.assertTrue(gold != null && BlockPos.containing(gold).equals(t.absolutePos(new BlockPos(6, 1, 6))), "the twig points at " + gold);
            learn(t, p, "finder", 4);
            p.getInventory().clearContent();
            Hooks.signal(p, "chest:z");
        });
        t.runAfterDelay(50, () -> {
            t.assertTrue(has(p, "worldkeepers:coin") > 0, "no second bottom");
            TradesSystem.deed(p, "finder", 4, "museum");
            TradesSystem.deed(p, "finder", 4, "workshop");
            learn(t, p, "finder", 5);
            BlockPos at = t.absolutePos(new BlockPos(3, 0, 6));
            t.getLevel().setBlockAndUpdate(at, Blocks.DIRT.defaultBlockState());
            Finder.put(p, new Finder.Knock(t.getLevel(), at, true));
            p.gameMode.destroyBlock(at);
            p.getInventory().clearContent();
        });
        t.runAfterDelay(60, () -> {
            var all = t.getLevel().getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(20), m -> m.contentId().equals("trades:lost_trunk"));
            t.assertTrue(all.size() == 1 || t.getLevel().getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL, "no trunk");
            all.forEach(m -> m.hurt(t.getLevel().damageSources().genericKill(), 1e6f));
            t.assertTrue(all.isEmpty() || mine(p).getCompound("big").size() == 1 && p.getInventory().items.stream().anyMatch(s -> Quirks.rarity(s) > 0), "the trunk was empty: " + mine(p).getCompound("big"));
            t.assertTrue(all.isEmpty() || t.getLevel().getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(20), m -> m.isAlive() && m.contentId().equals("trades:lost_trunk")).isEmpty(), "it is still there");
            // Death: the labelled thing is there again, everything else is where it always goes.
            p.getInventory().clearContent();
            ItemStack dear = new ItemStack(Items.EMERALD, 5);
            CustomData.update(DataComponents.CUSTOM_DATA, dear, c -> c.putString("trades_label", p.getUUID().toString()));
            p.getInventory().add(dear);
            p.hurt(t.getLevel().damageSources().genericKill(), 1e6f);
            t.assertTrue(p.isDeadOrDying(), "still alive");
            t.assertTrue(has(p, "minecraft:emerald") == 0, "it fell out");
            ServerPlayer now = p.server.getPlayerList().respawn(p, false, Entity.RemovalReason.KILLED);
            t.runAfterDelay(20, () -> {
                t.assertTrue(has(now, "minecraft:emerald") == 5, "the labelled thing did not come back after death");
                t.assertTrue(mine(now).getInt("finder") == 5, "the trade did not survive death");
                now.moveTo(p.getX(), p.getY(), p.getZ());
                mine(now).put("big", new CompoundTag());
                ServerLevel level = t.getLevel();
                t.assertTrue(WorldSystem.siteAt(level, now.blockPosition(), 0) != null && !Finder.start(now), "something is buried under the city");
                // Out where nothing is built. A mock player loads no chunks around itself.
                BlockPos wild = new BlockPos(2000, now.getBlockY(), 2000);
                while (WorldSystem.siteAt(level, wild, 48) != null) wild = wild.east(100);
                for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) level.getChunkAt(wild.offset(x * 16, 0, z * 16));
                wild = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, wild);
                now.moveTo(wild.getX() + .5, wild.getY(), wild.getZ() + .5);
                boolean sky = Finder.start(now);
                t.assertTrue(sky && Finder.knocking(now).at.getY() < now.getY(), "nothing knocks under the open sky: " + sky + ", at " + wild + " on " + level.getBlockState(wild.below()));
                // The Buried Sun has a roof, and nothing knocks up there.
                List<BlockPos> roof = BlockPos.betweenClosedStream(wild.offset(-36, 9, -36), wild.offset(36, 9, 36)).map(BlockPos::immutable).toList();
                roof.forEach(q -> level.setBlock(q, Blocks.DIRT.defaultBlockState(), 2));
                boolean under = Finder.start(now) && Finder.knocking(now).at.getY() < now.getY();
                roof.forEach(q -> level.setBlock(q, Blocks.AIR.defaultBlockState(), 2));
                t.assertTrue(under, "under a roof it knocks in the roof, or not at all");
                CombatTests.leave(now);
                t.succeed();
            });
        });
    }

    /** Whoever never gets to Firstmark learns all the same. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "trades_letter")
    public void theLetterComes(GameTestHelper t) {
        ServerPlayer p = player(t);
        TradesSystem.deed(p, "finder", 0, "a");
        TradesSystem.deed(p, "finder", 0, "a");
        t.assertTrue(!Keeper.of(p).flag("trades:finder_ready"), "the same thing counted twice");
        TradesSystem.deed(p, "finder", 0, "b");
        mine(p).putInt("finder_wait", 5990);
        Keeper.of(p).sub("unasked").putLong("last", -100000);
        t.runAfterDelay(25, () -> {
            t.assertTrue(mine(p).getInt("finder") == 0, "a letter before the first boss");
            // No parcel left to come, or it takes the turn first.
            Keeper.of(p).sub("pantry").putInt("parcels", 6);
            Keeper.of(p).sub("bosses").putInt("firstmark:lost_mile", 1);
        });
        t.runAfterDelay(60, () -> {
            t.assertTrue(mine(p).getInt("finder") == 1, "no letter");
            CombatTests.leave(p);
            t.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100, batch = "trades_talk")
    public void theThreeTeach(GameTestHelper t) {
        ServerPlayer p = player(t);
        Map.of("tools", "marta", "fed", "bram", "tagged", "nettie").forEach((flag, who) -> {
            Keeper.of(p).flag("firstmark:" + flag, false);
            JsonObject page = Talks.open(p, "firstmark:" + who, -1);
            t.assertTrue(page != null && !page.toString().contains("Teach me something"), who + " offers a trade before the first gift: " + page);
            Keeper.of(p).flag("firstmark:" + flag, true);
            page = Talks.open(p, "firstmark:" + who, -1);
            t.assertTrue(page != null && !page.toString().contains("Teach me something"), who + " offers a trade before the first boss: " + page);
        });
        Keeper.of(p).flag("trades:open", true);
        // Marta hands out the coat first, once.
        Keeper.of(p).flag("firstmark:coat", true);
        Map.of("smith", "marta", "cook", "bram", "finder", "nettie").forEach((trade, who) -> {
            for (int step = 0; step <= 5; step++) for (boolean ready : new boolean[]{false, true}) {
                if (step == 5 && ready) continue;
                mine(p).putInt(trade, step);
                TradesSystem.flags(p);
                Keeper.of(p).flag("trades:" + trade + "_ready", ready);
                JsonObject npc = Content.get("npcs", "firstmark:" + who);
                JsonObject page = Talks.open(p, "firstmark:" + who, -1);
                List<String> want = ready ? List.of("I did what you said.", "It is cooked.", "I found it.") : List.of("Teach me something about iron.", "Teach me something about cooking.", "Teach me something about finding.");
                t.assertTrue(page != null && want.stream().anyMatch(page.toString()::contains), who + " at step " + step + (ready ? " ready" : "") + " says: " + page);
                String node = step == 5 ? trade + "_end" : trade + (ready ? "_lesson_" : "_errand_") + (step + 1);
                t.assertTrue(Content.objects(npc, "talk").stream().anyMatch(n -> Content.str(n, "name", "").equals(node)), who + " has no " + node);
            }
            mine(p).putInt(trade, 0);
        });
        for (String trade : TradesSystem.TRADES) for (int n = 1; n <= 5; n++) {
            JsonObject s = TradesSystem.lesson(trade, n);
            t.assertTrue(s != null && !Content.str(s, "text", "").isEmpty() && !Content.str(s, "text", "").contains("%"), trade + " " + n);
        }
        CombatTests.leave(p);
        t.succeed();
    }

    // ---- fishing

    /** Plays the line as a person would who looks at it. */
    private static String play(ServerPlayer p, Fishing.Cast c) {
        for (int i = 0; i < 9000; i++) {
            p.setHealth(p.getMaxHealth());
            Fishing.hold(p, c.state == Fishing.State.MOVE || c.state == Fishing.State.TUG && c.run == 0 && c.tension < .8);
            if (c.state == Fishing.State.LAND && c.body != null && i % 8 == 0) c.body.hurt(p.damageSources().playerAttack(p), 2);
            if (!c.tick()) {
                c.end();
                return "";
            }
        }
        c.end();
        return "still on the line after 9000 ticks: " + c.state + " " + c.dist;
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 800, batch = "trades_fish")
    public void everyFishInItsWorld(GameTestHelper t) {
        ServerPlayer p = player(t);
        t.assertTrue(Fishing.fish().size() == 11, "eleven worlds, not " + Fishing.fish().size());
        List<String> bad = new ArrayList<>();
        Vec3 at = p.position().add(0, 0, 10);
        int[] n = {0};
        List<Runnable> all = new ArrayList<>();
        Fishing.fish().forEach((ns, fish) -> {
            Fishing.Water w = Fishing.water(ns);
            JsonObject g = Content.get("gear", "trades:" + ns);
            if (fish.size() < 5 || fish.size() > 8 || fish.stream().filter(Fishing.Fish::big).count() != 1 || !fish.getLast().big()) bad.add(ns + " has a strange list");
            if (!w.ns().equals(ns) || w.on().size() != Content.strings(g, "on").size() || Content.get("records", w.record()) == null) bad.add(ns + " has no water");
            for (Fishing.Fish f : fish) all.add(() -> {
                p.getInventory().clearContent();
                hold(p, new ItemStack(Items.FISHING_ROD));
                Fishing.Cast c = Fishing.start(p, w, at, p.getMainHandItem());
                c.take(f);
                c.hooked();
                String wrong = play(p, c);
                if (!wrong.isEmpty() || has(p, f.id()) < 1 || !mine(p).getCompound("book").contains(f.id())) bad.add(f.id() + " " + wrong);
                if (f.big() && p.getInventory().items.stream().noneMatch(s -> Fishing.size(s) >= f.lo())) bad.add(f.id() + " has no size");
                n[0]++;
            });
        });
        for (int i = 0; i < all.size(); i++) t.runAfterDelay(1 + i * 3L, all.get(i));
        t.runAfterDelay(all.size() * 3L + 10, () -> {
            t.assertTrue(bad.isEmpty(), bad.toString());
            t.assertTrue(n[0] == Fishing.all() && Fishing.notches(mine(p)) == 5, "caught " + n[0] + " of " + Fishing.all());
            t.assertTrue(t.getLevel().getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(40), m -> m.getTags().contains("trades_fish")).isEmpty(), "a big one stayed behind");
            CombatTests.leave(p);
            t.succeed();
        });
    }

    /** Two at one pond, one table and one trunk. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "trades_two")
    public void twoTogether(GameTestHelper t) {
        ServerPlayer p = player(t), o = t.makeMockServerPlayerInLevel();
        o.setGameMode(GameType.SURVIVAL);
        o.getInventory().clearContent();
        o.moveTo(p.getX() + 2, p.getY(), p.getZ());
        TradesSystem.flags(o);
        hold(p, new ItemStack(Items.FISHING_ROD));
        hold(o, new ItemStack(Items.FISHING_ROD));
        Fishing.Fish noon = Fishing.fish().get("buried_sun").getLast(), smelt = Fishing.fish().get("buried_sun").getFirst();
        Fishing.Cast a = Fishing.start(p, Fishing.water("buried_sun"), p.position().add(0, 0, 9), p.getMainHandItem()), b = Fishing.start(o, Fishing.water("buried_sun"), o.position().add(0, 0, 9), o.getMainHandItem());
        a.take(noon);
        a.hooked();
        b.take(smelt);
        b.hooked();
        t.assertTrue(play(o, b).isEmpty() && has(o, smelt.id()) > 0 && has(p, smelt.id()) == 0 && Fishing.CASTS.containsKey(p.getUUID()), "one line took the other with it");
        a.moved = 9;
        a.dist = .01;
        for (int i = 0; i < 80 && a.tick(); i++) if (i > 20 && i % 8 == 0 && a.body != null) a.body.hurt(o.damageSources().playerAttack(o), 2);
        a.end();
        t.assertTrue(has(p, noon.id()) == 1 && has(o, noon.id()) == 0, "the friend hit it, whoever hooked it has it");
        BlockPos pot = t.absolutePos(new BlockPos(6, 1, 1));
        t.getLevel().setBlockAndUpdate(pot, BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("trades:long_pot")).defaultBlockState());
        Hooks.Use use = Hooks.USES.get("trades:long_pot");
        for (String d : List.of("trades:penny_fry", "trades:carp_boil", "trades:trout_to_go")) use.use(p, t.getLevel(), pot, stack(d));
        use.use(p, t.getLevel(), pot, ItemStack.EMPTY);
        use.use(o, t.getLevel(), pot, ItemStack.EMPTY);
        t.assertTrue(p.hasEffect(net.minecraft.world.effect.MobEffects.LUCK) && !o.hasEffect(net.minecraft.world.effect.MobEffects.LUCK) && o.hasEffect(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE), "the same bowl twice");
        // Somebody whose pockets are full, and a server that stops in the middle.
        for (int i = 0; i < 36; i++) o.getInventory().items.set(i, new ItemStack(Items.DIRT, 64));
        mine(o).putInt("finder", 2);
        mine(o).put("finder_seen", new CompoundTag());
        for (String k : List.of("a", "b", "c")) TradesSystem.deed(o, "finder", 2, k);
        Hooks.signal(o, "trades:learn_finder");
        t.assertTrue(has(o, "trades:twig") == 0 && mine(o).getInt("finder") == 3, "where did it go");
        try {
            Class<?> kept = Class.forName("dev.worldkeepers.trades.Kept");
            var of = kept.getDeclaredMethod("of", net.minecraft.server.MinecraftServer.class);
            var load = kept.getDeclaredMethod("load", CompoundTag.class, net.minecraft.core.HolderLookup.Provider.class);
            of.setAccessible(true);
            load.setAccessible(true);
            var one = (net.minecraft.world.level.saveddata.SavedData) of.invoke(null, p.server);
            CompoundTag disk = one.save(new CompoundTag(), p.registryAccess()), again = ((net.minecraft.world.level.saveddata.SavedData) load.invoke(null, disk, p.registryAccess())).save(new CompoundTag(), p.registryAccess());
            t.assertTrue(disk.toString().contains("trades:long_pot") && disk.toString().contains("trades:twig") && again.getList("boxes", 10).size() == disk.getList("boxes", 10).size() && again.getList("owed", 10).equals(disk.getList("owed", 10)), "the disk forgot something: " + disk);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        o.getInventory().items.set(9, ItemStack.EMPTY);
        t.runAfterDelay(20, () -> {
            t.assertTrue(has(o, "trades:twig") == 1, "there is room now, and nothing came");
            t.getLevel().setBlockAndUpdate(pot, Blocks.AIR.defaultBlockState());
            CombatTests.leave(o);
            CombatTests.leave(p);
            t.succeed();
        });
    }

    /** Every fish bites by itself, bait helps, and the big one comes after a while. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "trades_bite")
    public void everythingBites(GameTestHelper t) {
        ServerPlayer p = player(t);
        Fishing.fish().forEach((ns, fish) -> {
            Set<String> seen = new HashSet<>();
            hold(p, new ItemStack(Items.FISHING_ROD));
            Fishing.Cast c = Fishing.start(p, Fishing.water(ns), p.position().add(0, 0, 8), p.getMainHandItem());
            for (int i = 0; i < 3000; i++) {
                c.choose();
                seen.add(c.fish.id());
            }
            t.assertTrue(seen.size() == fish.size() - 1, ns + ": only " + seen);
            CompoundTag book = new CompoundTag(), dry = new CompoundTag();
            for (int i = 0; i < 3; i++) book.put(fish.get(i).id(), new CompoundTag());
            dry.putInt(ns, 10);
            mine(p).put("book", book);
            mine(p).put("dry", dry);
            c.choose();
            t.assertTrue(c.fish.big(), ns + ": the big one does not come");
            mine(p).remove("book");
            mine(p).remove("dry");
            int[] with = {0};
            Fishing.Fish f = fish.get(1);
            p.setItemInHand(InteractionHand.OFF_HAND, stack(f.likes()));
            t.assertTrue(!p.getOffhandItem().isEmpty(), "no bait " + f.likes());
            for (int i = 0; i < 300; i++) {
                c.choose();
                if (c.fish == f) with[0]++;
            }
            t.assertTrue(with[0] > 100, ns + ": bait does nothing, " + with[0]);
            p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            c.end();
        });
        CombatTests.leave(p);
        t.succeed();
    }

    /** With the real key, the real pond and the real clock. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 2400, batch = "trades_pond")
    public void aRealPond(GameTestHelper t) {
        ServerPlayer p = player(t);
        for (int x = 0; x < 8; x++) for (int z = 4; z < 12; z++) {
            t.setBlock(new BlockPos(x, 0, z), Blocks.WATER);
            for (int y = 1; y < 5; y++) t.setBlock(new BlockPos(x, y, z), Blocks.AIR);
        }
        hold(p, new ItemStack(Items.FISHING_ROD));
        p.setXRot(20);
        t.assertTrue(Fishing.land(p) != null, "the cork does not find the pond");
        var used = net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.invoker().interact(p, t.getLevel(), InteractionHand.MAIN_HAND);
        t.assertTrue(used.getResult().consumesAction() && Fishing.CASTS.containsKey(p.getUUID()), "no line in the water");
        Fishing.hold(p, false);
        boolean[] hooked = {false};
        t.onEachTick(() -> {
            Fishing.Cast c = Fishing.CASTS.get(p.getUUID());
            if (c == null) return;
            hooked[0] |= c.state == Fishing.State.TUG;
            Fishing.hold(p, c.state == Fishing.State.BITE || c.state == Fishing.State.TUG && c.run == 0);
        });
        t.succeedWhen(() -> {
            t.assertTrue(hooked[0] && mine(p).getCompound("book").size() == 1, "nothing caught yet");
            CombatTests.leave(p);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "trades_wall")
    public void theBigOneOnTheWall(GameTestHelper t) {
        ServerPlayer p = player(t);
        for (int x = 0; x < 8; x++) for (int y = 1; y < 5; y++) t.setBlock(new BlockPos(x, y, 5), Blocks.STONE);
        ItemStack s = stack("trades:noon");
        CustomData.update(DataComponents.CUSTOM_DATA, s, c -> {
            c.putDouble("trades_size", 81.5);
            c.putString("trades_by", "Harl");
        });
        ItemStack was = s.copy();
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, t.absolutePos(new BlockPos(3, 2, 5)).getCenter());
        hold(p, s);
        BlockPos wall = t.absolutePos(new BlockPos(3, 2, 5)), on = wall.relative(Direction.NORTH);
        Hooks.USES.get("trades:hang").use(p, t.getLevel(), wall, s);
        t.assertTrue(BuiltInRegistries.BLOCK.getKey(t.getLevel().getBlockState(on).getBlock()).toString().equals("trades:wall_noon") && s.isEmpty(), "it does not hang: " + t.getLevel().getBlockState(on));
        t.assertTrue(t.getLevel().getBlockState(on).getValue(HorizontalDirectionalBlock.FACING) == Direction.NORTH, "it looks at the wall");
        t.assertTrue(p.gameMode.destroyBlock(on), "it cannot be taken down");
        t.runAfterDelay(20, () -> {
            boolean back = t.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(on).inflate(6)).stream().anyMatch(e -> ItemStack.isSameItemSameComponents(e.getItem(), was)) || p.getInventory().items.stream().anyMatch(i -> ItemStack.isSameItemSameComponents(i, was));
            t.assertTrue(back, "the fish is gone from the wall");
            CombatTests.leave(p);
            t.succeed();
        });
    }

    private static net.minecraft.world.InteractionResult click(GameTestHelper t, ServerPlayer p, BlockPos at) {
        return net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.invoker().interact(p, t.getLevel(), InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(at.getCenter().add(0, .5, 0), Direction.UP, at, false));
    }

    private static net.minecraft.world.level.block.Block block(String id) {
        return BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse(id));
    }

    /** Through the real click: a crouching one belongs to the smith, on a forge too, and every other one to the forge. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100, batch = "trades_click")
    public void aForgeKnowsWhoCrouches(GameTestHelper t) {
        ServerPlayer p = player(t);
        UUID me = p.getUUID();
        int[] forge = {0};
        Hooks.onSignal((who, id, n) -> {
            if (who.getUUID().equals(me) && id.equals("worldkeepers:forge")) forge[0]++;
        });
        BlockPos at = t.absolutePos(new BlockPos(4, 1, 4));
        t.getLevel().setBlockAndUpdate(at, block("trades:folding_forge").defaultBlockState());
        mine(p).putInt("smith", 1);
        ItemStack blade = new ItemStack(weapon("museum", 0));
        hold(p, blade.copy());
        click(t, p, at);
        t.assertTrue(forge[0] == 1, "a plain click does not open the forge");
        p.setShiftKeyDown(true);
        t.assertTrue(click(t, p, at).consumesAction() && forge[0] == 1, "a crouching click opens the forge, not the smith's page");
        hold(p, new ItemStack(Items.IRON_SWORD));
        t.assertTrue(click(t, p, at).consumesAction() && forge[0] == 1, "no answer for a plain sword");
        // Taken apart, the hand is empty, and it has to go back together.
        hold(p, blade.copy());
        t.assertTrue(Smith.make(p, "apart"), "apart");
        hold(p, ItemStack.EMPTY);
        t.assertTrue(click(t, p, at).consumesAction() && forge[0] == 1, "an empty hand does not get to the last one");
        t.getLevel().setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
        CombatTests.leave(p);
        t.succeed();
    }

    /** At an edge one crouches the whole time. That is not pulling. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100, batch = "trades_crouch")
    public void whoeverCrouchesCanFish(GameTestHelper t) {
        ServerPlayer p = player(t);
        hold(p, new ItemStack(Items.FISHING_ROD));
        p.setShiftKeyDown(true);
        Fishing.Cast c = Fishing.start(p, Fishing.water("workshop"), p.position().add(0, 0, 8), p.getMainHandItem());
        Fishing.hold(p, false);
        int nibbled = 0;
        for (int i = 0; i < 2000 && c.state != Fishing.State.BITE; i++) {
            Fishing.State was = c.state;
            c.tick();
            if (was == Fishing.State.WAIT && c.state == Fishing.State.NIBBLE) nibbled++;
        }
        t.assertTrue(c.state == Fishing.State.BITE && nibbled == 1, "too early " + nibbled + " times, now " + c.state);
        c.tick();
        t.assertTrue(c.state == Fishing.State.BITE, "it hooked by itself");
        p.setShiftKeyDown(false);
        c.tick();
        p.setShiftKeyDown(true);
        c.tick();
        t.assertTrue(c.state == Fishing.State.TUG, "crouching anew does not hook it: " + c.state);
        c.end();
        CombatTests.leave(p);
        t.succeed();
    }

    /** What one fishes in must not answer the click itself, or the rod is never thrown. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100, batch = "trades_water")
    public void noWaterTalksOverTheRod(GameTestHelper t) {
        ServerPlayer p = player(t);
        hold(p, new ItemStack(Items.FISHING_ROD));
        // The Sunstream has a text, and a click on it reads that. The test has one level, so its water learns the block for a moment.
        var stream = block("buried_sun:sunstream");
        Set<net.minecraft.world.level.block.Block> on = Fishing.water("firstmark").on();
        for (int x = 0; x < 8; x++) for (int z = 4; z < 12; z++) {
            t.getLevel().setBlockAndUpdate(t.absolutePos(new BlockPos(x, 0, z)), stream.defaultBlockState());
            for (int y = 1; y < 5; y++) t.setBlock(new BlockPos(x, y, z), Blocks.AIR);
        }
        p.setXRot(20);
        on.add(stream);
        try {
            Vec3 to = Fishing.land(p);
            t.assertTrue(to != null, "the cork does not find the stream");
            t.assertTrue(click(t, p, BlockPos.containing(to.add(0, -.5, 0))).consumesAction() && Fishing.CASTS.containsKey(p.getUUID()), "the stream answers, and the rod is not thrown");
        } finally {
            on.remove(stream);
            if (Fishing.CASTS.get(p.getUUID()) != null) Fishing.CASTS.get(p.getUUID()).end();
        }
        CombatTests.leave(p);
        t.succeed();
    }

    /** A dish offered to somebody who does not take it stays in the hand, and the big fish needs its wall. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100, batch = "trades_wrong")
    public void aWrongTryCostsNothing(GameTestHelper t) {
        ServerPlayer p = player(t);
        mine(p).putInt("cook", 3);
        var cow = t.spawn(EntityType.COW, 5, 1, 5);
        hold(p, stack("trades:penny_fry*2"));
        var answer = net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.invoker().interact(p, t.getLevel(), InteractionHand.MAIN_HAND, cow, null);
        t.assertTrue(answer.consumesAction() && p.getMainHandItem().getCount() == 2, "the cook eats what the cow does not: " + answer);
        cow.discard();
        for (int y = 1; y < 4; y++) t.setBlock(new BlockPos(3, y, 5), Blocks.STONE);
        ItemStack s = stack("trades:noon");
        BlockPos pole = t.absolutePos(new BlockPos(3, 2, 5));
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, pole.getCenter());
        hold(p, s);
        Hooks.USES.get("trades:hang").use(p, t.getLevel(), pole, s);
        t.assertTrue(s.getCount() == 1 && t.getLevel().getBlockState(pole.relative(Direction.NORTH)).isAir(), "it hangs on a pole, with both ends in the air");
        CombatTests.leave(p);
        t.succeed();
    }

    /** What our recipes ask for makes our thing and nothing else. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100, batch = "trades_recipes")
    public void noRecipeClash(GameTestHelper t) {
        List<String> bad = new ArrayList<>();
        for (JsonObject r : Content.objects(Content.file("trades"), "recipes")) {
            List<ItemStack> in = new ArrayList<>();
            for (String s : Content.strings(r, "in")) {
                ItemStack all = stack(s);
                if (all.isEmpty() || all.is(Items.AIR)) bad.add(Content.str(r, "id", "") + " needs " + s);
                for (int i = 0; i < all.getCount(); i++) in.add(all.copyWithCount(1));
            }
            if (in.size() == 1) continue;
            while (in.size() < 9) in.add(ItemStack.EMPTY);
            var found = t.getLevel().getRecipeManager().getRecipesFor(RecipeType.CRAFTING, CraftingInput.of(3, 3, in), t.getLevel());
            if (found.size() != 1 || !found.getFirst().value().getResultItem(t.getLevel().registryAccess()).is(stack(Content.str(r, "out", "")).getItem())) bad.add(Content.str(r, "id", "") + ": " + found.stream().map(f -> f.id().toString()).toList());
        }
        t.assertTrue(bad.isEmpty(), bad.toString());
        t.succeed();
    }
}
