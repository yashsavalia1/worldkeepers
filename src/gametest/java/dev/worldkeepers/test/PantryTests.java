package dev.worldkeepers.test;

import dev.worldkeepers.block.BlockSystem;
import dev.worldkeepers.combat.Helper;
import dev.worldkeepers.combat.Probe;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.pantry.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;

import java.util.*;

/** Everything in the pantry, used. */
public final class PantryTests implements FabricGameTest {
    private static final Set<String> USED = new HashSet<>();
    private static boolean listening;

    private static ServerPlayer player(GameTestHelper t) {
        if (!listening) Hooks.onSignal((p, id, n) -> {
            if (id.equals("pantry:used")) USED.add(p.getUUID().toString());
        });
        listening = true;
        ServerPlayer p = CombatTests.player(t);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        // What other tests lent waits in chunks nobody visits.
        PantrySystem.sweep(p.server);
        // Every test starts at the same height, on a floor of its own that is wide enough.
        for (int x = -9; x < 18; x++) for (int z = -9; z < 18; z++) {
            t.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            for (int y = 1; y < 10; y++) if (!t.getBlockState(new BlockPos(x, y, z)).isAir()) t.setBlock(new BlockPos(x, y, z), Blocks.AIR);
        }
        for (ItemEntity e : t.getLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(60))) e.discard();
        return p;
    }

    private static void home(GameTestHelper t, ServerPlayer p, float pitch) {
        BlockPos at = t.absolutePos(new BlockPos(3, 1, 2));
        p.stopRiding();
        p.teleportTo(t.getLevel(), at.getX() + .5, at.getY(), at.getZ() + .5, 0, pitch);
        p.setOnGround(true);
        p.fallDistance = 0;
        p.setHealth(p.getMaxHealth());
    }

    /** True when it did something and was paid for. */
    private static boolean use(ServerPlayer p, String id, BlockPos at) {
        ItemStack s = BlockSystem.stack("pantry:" + id + "*2");
        int had = s.getCount();
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        p.getCooldowns().removeCooldown(s.getItem());
        USED.remove(p.getUUID().toString());
        Hooks.USES.get("pantry:" + id).use(p, p.serverLevel(), at, s);
        boolean did = USED.contains(p.getUUID().toString());
        // The rope and the chalk take theirs at the second use.
        if (did && PantrySystem.ALL.get(id).spent() && s.getCount() != had - 1) throw new IllegalStateException(id + " was used but not used up");
        if (!did && s.getCount() != had) throw new IllegalStateException(id + " did nothing and still cost one");
        if (did && PantrySystem.ALL.get(id).rest() > 0 && !p.getCooldowns().isOnCooldown(s.getItem())) throw new IllegalStateException(id + " has no rest");
        return did;
    }

    private static long solid(GameTestHelper t) {
        long h = 7;
        for (int x = -12; x < 21; x++) for (int z = -12; z < 21; z++) for (int y = -1; y < 13; y++) h = h * 31 + Block.getId(t.getBlockState(new BlockPos(x, y, z)));
        return h;
    }

    /** Whatever answers to a click says to which one, in every world. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void everyLabelSaysWhichClick(GameTestHelper t) {
        List<String> mute = new ArrayList<>();
        for (var item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
            if (!(item instanceof dev.worldkeepers.block.WkItem w) || item.components().has(net.minecraft.core.component.DataComponents.FOOD) || dev.worldkeepers.core.Content.str(w.def, "use", "").isEmpty()) continue;
            if (!(w.def + " " + Finds.how(item)).toLowerCase(Locale.ROOT).matches("(?s).*(right[ -]click|left[ -]click|works by itself).*")) mute.add(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString());
        }
        t.assertTrue(mute.isEmpty(), "no click: " + mute);
        t.succeed();
    }

    /** No presents before the first win, and every present with a word about it. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "pantry_parcel")
    public void parcelsWaitForTheFirstWin(GameTestHelper t) {
        ServerPlayer p = player(t);
        var jar = BlockSystem.stack("pantry:bee_jar").getItem();
        Finds.parcel(p);
        t.assertTrue(p.getInventory().countItem(jar) == 0, "a parcel for somebody who has beaten nobody");
        Keeper.of(p).sub("bosses").putInt("firstmark:lost_mile", 1);
        Finds.parcel(p);
        t.assertTrue(p.getInventory().countItem(jar) == 0, "a parcel in the minute after the boss");
        Keeper.of(p).sub("unasked").putLong("last", -100000);
        Finds.parcel(p);
        Finds.parcel(p);
        t.assertTrue(p.getInventory().items.stream().filter(s -> !s.isEmpty()).count() == 1, "more than one kind in a parcel");
        t.assertTrue(p.getInventory().countItem(jar) == 2 && Keeper.of(p).sub("pantry").getInt("parcels") == 1, "one parcel after the first win, jars: " + p.getInventory().countItem(jar));
        CombatTests.leave(p);
        t.succeed();
    }

    /** Once among dummies, once alone. Then everything has to be as before: the floor, the player, no guests, no blocks. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 12000, batch = "pantry_all")
    public void everythingOnceAmongDummiesAndOnceAlone(GameTestHelper t) {
        ServerPlayer p = player(t);
        t.setBlock(new BlockPos(9, 1, 2), Blocks.OAK_PLANKS);
        CompoundTag mine = Keeper.of(p).sub("pantry");
        var beaten = new net.minecraft.nbt.ListTag();
        dev.worldkeepers.mob.MobDef.ALL.values().stream().filter(d -> d.kind.equals("miniboss")).limit(2).forEach(d -> beaten.add(net.minecraft.nbt.StringTag.valueOf(d.id)));
        mine.put("beaten", beaten);
        p.setRespawnPosition(t.getLevel().dimension(), t.absolutePos(new BlockPos(1, 1, 1)), 0, true, false);
        long before = solid(t);
        Set<String> done = new HashSet<>();
        List<String> silent = new ArrayList<>(), all = PantrySystem.ALL.keySet().stream().filter(k -> !Set.of("pocket_house", "excuse_note", "ghost_milk", "zipline_kit", "copy_stamp", "block_paint", "weather_vane", "treasure_map", "pond_bottle").contains(k))
                // A prize may be fifteen seconds as a giant, who looks past everybody.
                .sorted(Comparator.comparing(k -> k.equals("lottery_ticket"))).toList();
        for (int i = 0; i < all.size() * 2; i++) {
            String id = all.get(i / 2);
            boolean alone = i % 2 == 1;
            t.runAfterDelay(1 + i * 45L, () -> {
                p.getInventory().clearContent();
                p.getInventory().setItem(9, new ItemStack(Items.PAPER, 4));
                home(t, p, id.equals("shadow_cordial") ? 12 : 8);
                List<Zombie> z = new ArrayList<>();
                if (!alone) for (double d : new double[]{3, 4.5, 6}) z.add(Probe.zombie(t, p, d));
                // The shot wants to go far, past the dummies.
                if (id.equals("siege_order")) {
                    p.setYRot(-60);
                    p.setXRot(9);
                }
                if (use(p, id, null)) done.add(id);
                else if (alone && !done.contains(id)) silent.add(id);
                Sched.in(44, () -> z.forEach(Entity::discard));
            });
        }
        t.runAfterDelay(all.size() * 90L + 2700, () -> {
            home(t, p, 0);
            MobSystem.remove(p.server, "pantry:pell");
            t.assertTrue(silent.isEmpty(), "did nothing: " + silent);
            for (ItemEntity e : t.getLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(40))) e.discard();
            String left = PantrySystem.leftovers(p);
            t.assertTrue(left.isEmpty(), "still there:" + left);
            t.assertTrue(solid(t) == before, "blocks have changed");
            t.assertTrue(p.getScale() == 1 && p.getAttributeValue(Attributes.GRAVITY) == .08, "size or weight");
            CombatTests.leave(p);
            t.succeed();
        });
    }

    private static String body(ServerPlayer p) {
        StringBuilder b = new StringBuilder("scale " + p.getScale());
        for (var a : List.of(Attributes.MAX_HEALTH, Attributes.JUMP_STRENGTH, Attributes.STEP_HEIGHT, Attributes.MOVEMENT_SPEED, Attributes.KNOCKBACK_RESISTANCE, Attributes.ATTACK_DAMAGE)) b.append(' ').append(a.getRegisteredName().replace("minecraft:generic.", "")).append(' ').append(p.getAttributeValue(a));
        return b.toString();
    }

    /** Giant, light, stone, fed: death, another life and a new connection. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 800, batch = "pantry_normal")
    public void backToNormal(GameTestHelper t) {
        ServerPlayer p = player(t);
        home(t, p, 0);
        String[] before = {""};
        ServerPlayer[] now = {p};
        t.runAfterDelay(30, () -> {
            p.setSprinting(false);
            before[0] = body(p);
            for (String s : List.of("giant_broth", "moonshine", "statue_syrup", "mirror_dust", "back_pay", "listeners_squash", "twin_cordial")) t.assertTrue(use(p, s, null), s);
            Foods.dish(p, "moon_mousse", 4800);
            Foods.dish(p, "no_such_dish", 4800);
            t.assertTrue(p.getScale() > 2, "not a giant: " + p.getScale());
            String saved = p.saveWithoutId(new CompoundTag()).toString();
            t.assertTrue(!saved.contains("pantry:giant") && !saved.contains("pantry:moon\""), "a size was saved");
        });
        t.runAfterDelay(50, () -> {
            p.setHealth(0);
            p.die(p.damageSources().genericKill());
        });
        t.runAfterDelay(56, () -> {
            p.connection.handleClientCommand(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.PERFORM_RESPAWN));
            now[0] = p.connection.player;
            t.assertTrue(now[0] != p && now[0].isAlive(), "did not respawn");
        });
        t.runAfterDelay(100, () -> {
            ServerPlayer o = now[0];
            t.assertTrue(body(o).equals(before[0]), "before " + before[0] + ", after " + body(o));
            // The meal was paid for, it goes on after death.
            t.assertTrue(o.getAttributeValue(Attributes.GRAVITY) < .05, "the meal is gone");
            home(t, o, 0);
            t.assertTrue(use(o, "mouse_tonic", null) && o.getScale() < .5, "not a mouse");
            ServerPlayConnectionEvents.DISCONNECT.invoker().onPlayDisconnect(o.connection, o.server);
            CombatTests.leave(o);
            t.assertTrue(o.getScale() == 1, "size after leaving");
        });
        t.runAfterDelay(200, () -> {
            String left = PantrySystem.leftovers(now[0]);
            t.assertTrue(left.isEmpty(), "still there:" + left);
            t.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 900, batch = "pantry_foes")
    public void whatHappensToFoes(GameTestHelper t) {
        ServerPlayer p = player(t);
        home(t, p, 20);
        Zombie a = Probe.zombie(t, p, 4), b = Probe.zombie(t, p, 5);
        b.setNoAi(false);
        a.setHealth(777);
        // Not the sun, please.
        for (Zombie z : List.of(a, b)) z.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.STONE_BUTTON));
        t.assertTrue(use(p, "hen_dream", null), "hens");
        t.runAfterDelay(30, () -> {
            t.assertTrue(a.isInvisible() && a.isAlive(), "no hen");
            t.assertTrue(!t.getLevel().getEntitiesOfClass(net.minecraft.world.entity.animal.Chicken.class, p.getBoundingBox().inflate(12)).isEmpty(), "no hen to see");
        });
        t.runAfterDelay(230, () -> {
            t.assertTrue(!a.isInvisible() && a.isNoAi() && !a.isSilent() && a.getTags().isEmpty() && a.getHealth() > 770, "the first one is not itself again: unseen " + a.isInvisible() + ", held " + !a.isNoAi() + ", silent " + a.isSilent() + ", tags " + a.getTags() + ", health " + a.getHealth() + ", burns " + a.isOnFire());
            t.assertTrue(!b.isInvisible() && !b.isNoAi() && b.getTags().isEmpty(), "the second one is not itself again " + b.getTags());
            b.discard();
            home(t, p, 20);
            a.moveTo(p.getX(), p.getY(), p.getZ() + 4);
            t.assertTrue(use(p, "teacup_hole", null), "cup");
        });
        t.runAfterDelay(245, () -> use(p, "storm_jar", null));
        t.runAfterDelay(345, () -> {
            t.assertTrue(a.getHealth() < 777 && a.isAlive(), "teacup and storm did not hurt");
            t.assertTrue(Keeper.of(p).tag().toString().contains("storm_in_teacup"), "no feat for the storm in the teacup");
            home(t, p, 0);
            a.moveTo(p.getX(), p.getY(), p.getZ() + 3);
            t.assertTrue(use(p, "eviction_notice", null), "eviction");
        });
        t.runAfterDelay(400, () -> {
            t.assertTrue(!a.isAlive(), "still lives here");
            CombatTests.leave(p);
            t.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 900, batch = "pantry_self")
    public void whatHappensToYou(GameTestHelper t) {
        ServerPlayer p = player(t);
        home(t, p, 0);
        double x = p.getX(), z = p.getZ();
        BlockPos wall = new BlockPos(3, 1, 4);
        // Through two blocks of wall.
        for (int dx = -2; dx <= 2; dx++) for (int y = 0; y < 3; y++) for (int d = 0; d < 2; d++) t.setBlock(wall.offset(dx, y, d), Blocks.BRICKS);
        p.moveTo(p.getX(), p.getY(), p.getZ() + 1, 0, 0);
        t.assertTrue(use(p, "ghost_milk", null) && p.getZ() > z + 3.5, "not through the wall");
        t.assertTrue(t.getBlockState(wall).is(Blocks.BRICKS), "the wall is hurt");
        for (int dx = -2; dx <= 2; dx++) for (int y = 0; y < 3; y++) for (int d = 0; d < 2; d++) t.setBlock(wall.offset(dx, y, d), Blocks.AIR);
        home(t, p, 0);
        p.setHealth(17);
        t.runAfterDelay(80, () -> {
            p.teleportTo(p.getX() + 4, p.getY(), p.getZ() + 3);
            p.setHealth(3);
        });
        t.runAfterDelay(90, () -> {
            t.assertTrue(use(p, "ten_ago", null) && Math.abs(p.getX() - x) < .1 && p.getHealth() >= 17, "not back: " + p.position() + " " + p.getHealth());
            // Once in five minutes a note helps, the next blow is real.
            p.getInventory().clearContent();
            p.getInventory().add(BlockSystem.stack("pantry:excuse_note*2"));
            p.invulnerableTime = 0;
            p.setHealth(2);
            p.hurt(p.damageSources().magic(), 40);
            t.assertTrue(p.isAlive() && p.getHealth() >= 7 && p.getInventory().countItem(BlockSystem.stack("pantry:excuse_note").getItem()) == 1, "the note was not accepted");
            p.removeAllEffects();
            p.setHealth(2);
        });
        t.runAfterDelay(120, () -> {
            t.assertTrue(use(p, "wall_card", null) && t.getBlockState(new BlockPos(3, 1, 5)).toString().contains("card_wall"), "no wall");
            t.setBlock(new BlockPos(1, 1, 5), Blocks.AIR);
            t.setBlock(new BlockPos(1, 1, 5), Blocks.GOLD_BLOCK);
        });
        t.runAfterDelay(460, () -> {
            t.assertTrue(t.getBlockState(new BlockPos(3, 1, 5)).isAir() && t.getBlockState(new BlockPos(1, 1, 5)).is(Blocks.GOLD_BLOCK), "the wall stays, or took something along");
            p.invulnerableTime = 0;
            p.removeAllEffects();
            p.hurt(p.damageSources().magic(), 400);
            t.assertTrue(!p.isAlive(), "a second note within five minutes");
            CombatTests.leave(p);
            t.succeed();
        });
    }

    /** A chest, a burning furnace, things on the floor, on the wall and on a stand: in and out again, turned, everything once. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300, batch = "pantry_house")
    public void houseKeepsItsThings(GameTestHelper t) {
        ServerPlayer p = player(t);
        home(t, p, 0);
        ServerLevel level = t.getLevel();
        AABB near = p.getBoundingBox().inflate(16);
        t.assertTrue(use(p, "pocket_house", null), "no house");
        ChestBlockEntity chest = find(level, p, ChestBlockEntity.class);
        chest.setItem(4, new ItemStack(Items.DIAMOND, 11));
        var oven = find(level, p, net.minecraft.world.level.block.entity.FurnaceBlockEntity.class);
        oven.setItem(0, new ItemStack(Items.RAW_IRON, 9));
        oven.setItem(1, new ItemStack(Items.COAL, 3));
        // The middle of the room.
        BlockPos o = net.minecraft.nbt.NbtUtils.readBlockPos(PantrySystem.house(p), "pos").orElseThrow();
        level.addFreshEntity(new ItemEntity(level, o.getX() + 3.5, o.getY() + 1.2, o.getZ() + 2.5, new ItemStack(Items.EMERALD, 7)));
        var stand = new net.minecraft.world.entity.decoration.ArmorStand(level, o.getX() + 2.5, o.getY() + 1.1, o.getZ() + 2.5);
        stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
        level.addFreshEntity(stand);
        BlockPos hook = o.offset(1, 3, 3);
        var frame = new net.minecraft.world.entity.decoration.ItemFrame(level, hook, net.minecraft.core.Direction.EAST);
        frame.setItem(new ItemStack(Items.CLOCK), false);
        level.addFreshEntity(frame);
        t.assertTrue(frame.survives(), "the frame does not hang");
        Zombie lodger = Probe.zombie(t, p, 5);
        t.runAfterDelay(60, () -> {
            t.assertTrue(oven.getItem(0).getCount() == 9 || oven.getItem(0).getCount() == 8, "the furnace is cold");
            t.assertTrue(use(p, "pocket_house", null) && find(level, p, ChestBlockEntity.class) == null, "not folded");
            t.assertTrue(level.getEntitiesOfClass(Entity.class, near, e -> !(e instanceof LivingEntity l && !(l instanceof net.minecraft.world.entity.decoration.ArmorStand)) && !(e instanceof net.minecraft.world.entity.Display)).isEmpty(), "something fell out: " + level.getEntitiesOfClass(Entity.class, near));
            t.assertTrue(lodger.isAlive(), "somebody was folded up");
            lodger.discard();
            // The server goes off and on while the house is in the pocket.
            PantrySystem.reread(p.server);
            p.setYRot(-90);
            t.assertTrue(use(p, "pocket_house", null), "no second house");
            t.assertTrue(find(level, p, ChestBlockEntity.class).getItem(4).getCount() == 11, "the diamonds are gone");
            var again = find(level, p, net.minecraft.world.level.block.entity.FurnaceBlockEntity.class);
            t.assertTrue(again.getItem(0).getCount() + again.getItem(2).getCount() == 9 && again.getItem(1).getCount() == 2, "the furnace is empty");
        });
        t.runAfterDelay(80, () -> {
            var items = level.getEntitiesOfClass(ItemEntity.class, near);
            t.assertTrue(items.size() == 1 && items.getFirst().getItem().getCount() == 7, "on the floor: " + items);
            var frames = level.getEntitiesOfClass(net.minecraft.world.entity.decoration.ItemFrame.class, near);
            t.assertTrue(frames.size() == 1 && frames.getFirst().survives() && frames.getFirst().getItem().is(Items.CLOCK), "on the wall: " + frames);
            var stands = level.getEntitiesOfClass(net.minecraft.world.entity.decoration.ArmorStand.class, near);
            t.assertTrue(stands.size() == 1 && stands.getFirst().getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(Items.GOLDEN_HELMET), "on the stand: " + stands);
            t.assertTrue(use(p, "pocket_house", null), "not folded again");
            // Something in the way: no house, nothing broken.
            for (int x = -9; x < 18; x += 3) for (int z = -9; z < 18; z += 3) t.setBlock(new BlockPos(x, 2, z), Blocks.GLASS);
            t.assertTrue(!use(p, "pocket_house", null) && t.getBlockState(new BlockPos(6, 2, 3)).is(Blocks.GLASS), "a house on top of something");
            for (int x = -9; x < 18; x += 3) for (int z = -9; z < 18; z += 3) t.setBlock(new BlockPos(x, 2, z), Blocks.AIR);
            // Taken apart by hand: what was in it is not there a second time.
            p.setYRot(0);
            t.assertTrue(use(p, "pocket_house", null), "no third house");
            level.getEntitiesOfClass(Entity.class, near, e -> !(e instanceof ServerPlayer)).forEach(Entity::discard);
            BlockPos c = net.minecraft.nbt.NbtUtils.readBlockPos(PantrySystem.house(p), "pos").orElseThrow();
            for (BlockPos q : BlockPos.betweenClosed(c, c.offset(6, 6, 6))) {
                level.removeBlockEntity(q);
                level.setBlock(q, Blocks.AIR.defaultBlockState(), 18);
            }
            ItemStack paper = p.getMainHandItem();
            p.getCooldowns().removeCooldown(paper.getItem());
            Hooks.USES.get("pantry:pocket_house").use(p, level, null, paper);
            t.assertTrue(PantrySystem.house(p).isEmpty() && paper.getCount() == 1, "twice");
            // Away while standing in it.
            t.assertTrue(use(p, "pocket_house", null), "no fourth house");
            find(level, p, ChestBlockEntity.class).setItem(0, new ItemStack(Items.DIAMOND, 5));
            BlockPos in = net.minecraft.nbt.NbtUtils.readBlockPos(PantrySystem.house(p), "pos").orElseThrow();
            p.teleportTo(in.getX() + 3.5, in.getY() + 1, in.getZ() + 2.5);
            CombatTests.leave(p);
            // The server goes off while the house is folding itself up far away.
            PantrySystem.house(p).putBoolean("busy", true);
            PantrySystem.reread(p.server);
            t.assertTrue(!PantrySystem.house(p).contains("busy"), "it folds for ever");
            t.assertTrue(PantrySystem.house(p).getBoolean("out") && find(level, p, ChestBlockEntity.class).getItem(0).getCount() == 5, "the house left as well");
            t.succeed();
        });
    }

    private static <T> T find(ServerLevel level, ServerPlayer p, Class<T> what) {
        for (BlockPos c : BlockPos.betweenClosed(p.blockPosition().offset(-12, -3, -12), p.blockPosition().offset(12, 8, 12))) if (what.isInstance(level.getBlockEntity(c))) return what.cast(level.getBlockEntity(c));
        return null;
    }

    /** Copying costs what it lays, painting keeps the shape, tidying loses nothing. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "pantry_builders")
    public void buildersThings(GameTestHelper t) {
        ServerPlayer p = player(t);
        home(t, p, 0);
        t.assertTrue(use(p, "pond_bottle", null) && t.getBlockState(new BlockPos(3, 1, 6)).is(Blocks.WATER) && !use(p, "pond_bottle", null), "pond");
        for (int x = -1; x < 8; x++) for (int z = 2; z < 10; z++) t.setBlock(new BlockPos(x, 1, z), Blocks.AIR);
        for (int y = 1; y < 4; y++) t.setBlock(new BlockPos(6, y, 6), Blocks.OAK_PLANKS);
        t.setBlock(new BlockPos(7, 1, 6), Blocks.OAK_STAIRS);
        t.setBlock(new BlockPos(7, 2, 6), Blocks.WHEAT);
        p.setShiftKeyDown(true);
        t.assertTrue(use(p, "copy_stamp", t.absolutePos(new BlockPos(6, 1, 6))) && use(p, "copy_stamp", t.absolutePos(new BlockPos(7, 3, 6))), "corners");
        p.setShiftKeyDown(false);
        p.getInventory().clearContent();
        p.getInventory().add(new ItemStack(Items.OAK_PLANKS, 2));
        p.getInventory().add(new ItemStack(Items.OAK_STAIRS, 5));
        int held = p.getInventory().countItem(Items.OAK_PLANKS);
        p.getInventory().selected = 8;
        t.assertTrue(use(p, "copy_stamp", t.absolutePos(new BlockPos(0, 0, 0))), "no print");
        int planks = 0, stairs = 0, other = 0;
        for (int x = -2; x < 3; x++) for (int z = -2; z < 3; z++) for (int y = 1; y < 5; y++) {
            var s = t.getBlockState(new BlockPos(x, y, z));
            if (s.is(Blocks.OAK_PLANKS)) planks++;
            else if (s.is(Blocks.OAK_STAIRS)) stairs++;
            else if (!s.isAir()) other++;
        }
        t.assertTrue(planks == 2 && stairs == 1 && other == 0, "printed " + planks + " " + stairs + " " + other + " out of " + held);
        t.assertTrue(p.getInventory().countItem(Items.OAK_PLANKS) == 0 && p.getInventory().countItem(Items.OAK_STAIRS) == 4, "wrong price");
        t.setBlock(new BlockPos(6, 1, 9), Blocks.WHITE_WOOL);
        t.setBlock(new BlockPos(6, 1, 10), Blocks.WHITE_WOOL);
        t.assertTrue(use(p, "block_paint", t.absolutePos(new BlockPos(6, 1, 9))) && !use(p, "block_paint", t.absolutePos(new BlockPos(6, 0, 9))), "paint");
        t.setBlock(new BlockPos(2, 1, 0), Blocks.CHEST);
        ChestBlockEntity c = (ChestBlockEntity) t.getLevel().getBlockEntity(t.absolutePos(new BlockPos(2, 1, 0)));
        c.setItem(0, new ItemStack(Items.COBBLESTONE, 60));
        p.getInventory().clearContent();
        p.getInventory().setItem(10, new ItemStack(Items.COBBLESTONE, 30));
        p.getInventory().setItem(20, new ItemStack(Items.DIAMOND, 3));
        t.runAfterDelay(20, () -> {
            t.assertTrue(t.getBlockState(new BlockPos(6, 1, 10)).is(Blocks.RED_WOOL), "not red");
            t.assertTrue(use(p, "tidy_bag", null), "tidy");
            t.assertTrue(c.countItem(Items.COBBLESTONE) == 90 && p.getInventory().countItem(Items.DIAMOND) == 3 && p.getInventory().countItem(Items.COBBLESTONE) == 0, "tidied away " + c.countItem(Items.COBBLESTONE));
            for (int x = -9; x < 18; x++) for (int z = -9; z < 18; z++) for (int y = 1; y < 6; y++) t.setBlock(new BlockPos(x, y, z), Blocks.AIR);
            CombatTests.leave(p);
            t.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 900, batch = "pantry_paper")
    public void ropeTreasureTicketsAndPhotographs(GameTestHelper t) {
        ServerPlayer p = player(t);
        home(t, p, 0);
        for (int y = 1; y < 6; y++) t.setBlock(new BlockPos(3, y, 14), Blocks.STONE);
        t.assertTrue(use(p, "zipline_kit", t.absolutePos(new BlockPos(3, 5, 14))), "first post");
        p.getCooldowns().removeCooldown(BlockSystem.stack("pantry:zipline_kit").getItem());
        BlockPos low = t.absolutePos(new BlockPos(3, 0, 1));
        Hooks.USES.get("pantry:zipline_kit").use(p, p.serverLevel(), low, p.getMainHandItem());
        t.assertTrue(p.getMainHandItem().getCount() == 1 && t.getBlockState(new BlockPos(3, 1, 1)).toString().contains("rope_post"), "no rope");
        Hooks.USES.get("pantry:ride_rope").use(p, p.serverLevel(), low.above(), ItemStack.EMPTY);
        t.assertTrue(p.isPassenger(), "not riding");
        t.runAfterDelay(80, () -> {
            t.assertTrue(!p.isPassenger() && p.getZ() > t.absolutePos(new BlockPos(3, 1, 11)).getZ() && p.getY() > low.getY() + 4, "did not arrive: " + p.position());
            t.setBlock(new BlockPos(3, 1, 1), Blocks.AIR);
        });
        ItemEntity[] diamond = new ItemEntity[1];
        t.runAfterDelay(110, () -> {
            t.assertTrue(t.getBlockState(new BlockPos(3, 6, 14)).isAir(), "the other post stays");
            t.assertTrue(t.getLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(20)).stream().anyMatch(e -> e.getItem().is(BlockSystem.stack("pantry:zipline_kit").getItem())), "the rope is lost");
            for (int y = 1; y < 6; y++) t.setBlock(new BlockPos(3, y, 14), Blocks.AIR);
            home(t, p, 0);
            t.assertTrue(use(p, "treasure_map", null), "map");
            CompoundTag x = Keeper.of(p).sub("pantry").getCompound("treasure");
            x.putInt("x", p.getBlockX() + 5);
            x.putInt("z", p.getBlockZ() + 5);
            Papers.near(p);
            t.assertTrue(x.contains("y"), "no X");
            BlockPos at = new BlockPos(x.getInt("x"), x.getInt("y"), x.getInt("z"));
            Hooks.USES.get("pantry:dig").use(p, p.serverLevel(), at, ItemStack.EMPTY);
            t.assertTrue(p.serverLevel().getBlockState(at).isAir(), "the X stays");
            // The X lies on the highest block of its column. That may be far above this floor.
            var gems = t.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(at.above()), e -> e.getItem().is(Items.DIAMOND));
            t.assertTrue(gems.size() == 1, "expected one diamond at " + at + ", found " + gems);
            diamond[0] = gems.getFirst();
        });
        t.runAfterDelay(170, () -> {
            ItemEntity gem = diamond[0];
            t.assertTrue(gem.isAlive() && gem.getItem().is(Items.DIAMOND) && gem.position().multiply(1, 0, 1).distanceTo(p.position().multiply(1, 0, 1)) <= 20 || p.getInventory().countItem(Items.DIAMOND) > 0, "no treasure at " + gem.position() + ", " + gem.getRemovalReason());
            home(t, p, 0);
            for (int roll : new int[]{0, 45, 65, 75, 85, 92, 99}) Papers.prize(p, roll);
            t.assertTrue(p.getScale() > 1.5, "ticket");
            p.getInventory().clearContent();
            p.getInventory().setItem(9, new ItemStack(Items.PAPER, 2));
            t.assertTrue(Quick.develop(p, new byte[16384]).isEmpty(), "a picture nobody took");
            t.assertTrue(use(p, "camera", null), "camera");
            t.assertTrue(Quick.develop(p, new byte[100]).isEmpty() && p.getInventory().countItem(Items.PAPER) == 2, "a film that is too short");
            t.assertTrue(use(p, "camera", null), "camera again");
            byte[] film = new byte[16384];
            Arrays.fill(film, (byte) 34);
            ItemStack photo = Quick.develop(p, film);
            t.assertTrue(photo.is(Items.FILLED_MAP) && net.minecraft.world.item.MapItem.getSavedData(photo, p.level()).colors[5] == 34 && p.getInventory().countItem(Items.PAPER) == 1, "no photograph");
            // From the belt.
            p.getInventory().clearContent();
            p.getInventory().setItem(20, BlockSystem.stack("pantry:confetti*2"));
            p.getCooldowns().removeCooldown(BlockSystem.stack("pantry:confetti").getItem());
            Quick.press(p, new Quick.Press("set", 2, "pantry:confetti"));
            Quick.press(p, new Quick.Press("use", 2, ""));
            t.assertTrue(p.getInventory().getItem(20).getCount() == 1, "the belt does not work");
            Quick.press(p, new Quick.Press("use", 77, ""));
        });
        t.runAfterDelay(700, () -> {
            String left = PantrySystem.leftovers(p);
            // Walls and fires of other tests may be waiting in chunks nobody visits.
            t.assertTrue(!left.contains("held") && !left.contains("forms") && !left.contains("pantry:"), "still there:" + left);
            t.assertTrue(t.getLevel().getEntitiesOfClass(net.minecraft.world.entity.Display.class, p.getBoundingBox().inflate(30)).isEmpty(), "something still hangs here");
            for (ItemEntity e : t.getLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(60))) e.discard();
            CombatTests.leave(p);
            t.succeed();
        });
    }

    /** All eleven dishes, and one of every family of the small ones. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600, batch = "pantry_food")
    public void food(GameTestHelper t) {
        ServerPlayer p = player(t);
        home(t, p, 0);
        List<String> meals = Content.all("items").entrySet().stream().filter(e -> e.getKey().startsWith("pantry:") && Content.str(e.getValue(), "kind", "").equals("food")).map(e -> e.getKey().substring(7)).toList();
        t.assertTrue(meals.size() == 11, "dishes: " + meals);
        for (String m : meals) {
            Foods.ate(p, BlockSystem.stack("pantry:" + m).getItem());
            t.assertTrue(PantrySystem.leftovers(p).contains(m) || m.equals("banquet") && PantrySystem.leftovers(p).split(",").length >= 3, m + " does nothing: " + PantrySystem.leftovers(p));
        }
        Foods.dish(p, "hour_sandwich", 100);
        p.setHealth(20);
        p.invulnerableTime = 0;
        Zombie z = Probe.zombie(t, p, 2);
        p.hurt(p.damageSources().mobAttack(z), 6);
        t.assertTrue(p.getHealth() == p.getMaxHealth(), "that did happen: " + p.getHealth());
        Set<String> kinds = new HashSet<>();
        for (var e : BuiltInRegistries.ITEM.entrySet()) {
            String gift = Foods.gift(e.getValue());
            if (gift == null) continue;
            kinds.add(gift);
            Foods.ate(p, e.getValue());
        }
        t.assertTrue(kinds.size() >= 6, "families: " + kinds);
        z.discard();
        t.runAfterDelay(110, () -> {
            String left = PantrySystem.leftovers(p);
            t.assertTrue(left.isEmpty(), "still there:" + left);
            CombatTests.leave(p);
            t.succeed();
        });
    }

    /** Half things work once, whole ones again and again. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "pantry_whole")
    public void finishedThings(GameTestHelper t) {
        ServerPlayer p = player(t);
        home(t, p, 0);
        ItemStack marks = BlockSystem.stack("worldkeepers:coin*30");
        p.getInventory().setItem(9, marks);
        p.setItemInHand(InteractionHand.MAIN_HAND, BlockSystem.stack("pantry:lottery_ticket*5"));
        Hooks.signal(p, "pantry:finish");
        t.assertTrue(p.getMainHandItem().getCount() == 5 && marks.getCount() == 30, "a ticket that never runs out");
        p.setItemInHand(InteractionHand.MAIN_HAND, BlockSystem.stack("pantry:wall_card*3"));
        Hooks.signal(p, "pantry:finish");
        ItemStack whole = p.getInventory().items.stream().filter(PantrySystem::finished).findFirst().orElse(ItemStack.EMPTY);
        t.assertTrue(!whole.isEmpty() && p.getInventory().countItem(marks.getItem()) == 18, "not finished");
        for (int i = 0; i < 2; i++) {
            p.getCooldowns().removeCooldown(whole.getItem());
            Hooks.USES.get("pantry:wall_card").use(p, p.serverLevel(), null, whole);
            t.assertTrue(whole.getCount() == 1 && p.getCooldowns().isOnCooldown(whole.getItem()), "used up");
            p.setYRot(90);
        }
        t.runAfterDelay(5, () -> {
            CombatTests.leave(p);
            t.succeed();
        });
    }

    /** Dumplings make faster only while they last, and what the pancakes remember is not a speed. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600, batch = "pantry_march")
    public void dumplingsWearOff(GameTestHelper t) {
        ServerPlayer p = player(t);
        home(t, p, 0);
        double[] was = {0};
        t.runAfterDelay(10, () -> {
            was[0] = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
            Foods.dish(p, "road_dumplings", 130);
        });
        // One step to and fro in half a second.
        for (int i = 0; i < 24; i++) {
            int n = i;
            t.runAfterDelay(12 + i * 10L, () -> p.moveTo(p.getX(), p.getY(), p.getZ() + (n % 2 == 0 ? 1.5 : -1.5)));
        }
        t.runAfterDelay(120, () -> t.assertTrue(p.getAttributeValue(Attributes.MOVEMENT_SPEED) > was[0] * 1.1, "not faster"));
        t.runAfterDelay(200, () -> {
            t.assertTrue(p.getAttributeValue(Attributes.MOVEMENT_SPEED) == was[0], "faster for good: " + p.getAttributeValue(Attributes.MOVEMENT_SPEED));
            Foods.dish(p, "banquet", 100);
            Keeper.of(p).sub("pantry").putString("with", "road_dumplings,pillow_pancakes");
            Foods.resume(p);
        });
        // In the air for a while, eight blocks deep.
        for (int i = 0; i < 24; i++) t.runAfterDelay(202 + i, () -> {
            p.setOnGround(false);
            p.fallDistance = 8;
            t.assertTrue(p.getAttributeValue(Attributes.MOVEMENT_SPEED) < was[0] * 2, "a fall made faster: " + p.getAttributeValue(Attributes.MOVEMENT_SPEED));
        });
        t.runAfterDelay(320, () -> {
            t.assertTrue(p.getAttributeValue(Attributes.MOVEMENT_SPEED) == was[0], "faster after the banquet");
            for (String m : List.of("long_lunch", "volcano_curry", "banquet")) t.assertTrue(BlockSystem.stack("pantry:" + m).get(net.minecraft.core.component.DataComponents.FOOD).canAlwaysEat(), m + " needs hunger");
            CombatTests.leave(p);
            t.succeed();
        });
    }

    /** A finished note speaks up and stays, a finished rope is not there twice, and Quickly goes by the last ring. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 4400, batch = "pantry_kept")
    public void finishedOnesAreNeitherLostNorDoubled(GameTestHelper t) {
        ServerPlayer p = player(t);
        home(t, p, 0);
        for (int y = 1; y < 6; y++) t.setBlock(new BlockPos(3, y, 14), Blocks.STONE);
        ItemStack kit = PantrySystem.whole("zipline_kit");
        p.setItemInHand(InteractionHand.MAIN_HAND, kit);
        for (BlockPos b : List.of(new BlockPos(3, 5, 14), new BlockPos(3, 0, 1))) {
            p.getCooldowns().removeCooldown(kit.getItem());
            Hooks.USES.get("pantry:zipline_kit").use(p, p.serverLevel(), t.absolutePos(b), kit);
        }
        t.assertTrue(kit.getCount() == 1 && t.getBlockState(new BlockPos(3, 1, 1)).toString().contains("rope_post"), "no rope");
        t.runAfterDelay(20, () -> t.setBlock(new BlockPos(3, 1, 1), Blocks.AIR));
        t.runAfterDelay(80, () -> {
            t.assertTrue(t.getBlockState(new BlockPos(3, 6, 14)).isAir(), "the other post stays");
            t.assertTrue(p.getInventory().countItem(kit.getItem()) == 1 && t.getLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(20), e -> e.getItem().is(kit.getItem())).isEmpty(), "two ropes");
            p.getInventory().clearContent();
            p.getInventory().setItem(9, PantrySystem.whole("excuse_note"));
            p.invulnerableTime = 0;
            p.hurt(p.damageSources().magic(), 400);
            t.assertTrue(p.isAlive() && PantrySystem.finished(p.getInventory().getItem(9)), "the note is gone");
            t.assertTrue(use(p, "merchant_bell", null), "no bell");
        });
        t.runAfterDelay(1500, () -> t.assertTrue(use(p, "merchant_bell", null), "no second bell"));
        t.runAfterDelay(2700, () -> t.assertTrue(MobSystem.find(t.getLevel(), "pantry:pell") != null, "gone by the first ring"));
        t.runAfterDelay(4100, () -> {
            t.assertTrue(MobSystem.find(t.getLevel(), "pantry:pell") == null, "he stays for good");
            CombatTests.leave(p);
            t.succeed();
        });
    }

    /** Everything can be made, has a home, a material from there, and is on Pell's coat sooner or later. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void everythingCanBeHad(GameTestHelper t) {
        Set<String> made = new HashSet<>();
        Map<String, String> parts = new HashMap<>();
        for (var r : t.getLevel().getRecipeManager().getRecipes()) {
            String out = BuiltInRegistries.ITEM.getKey(r.value().getResultItem(t.getLevel().registryAccess()).getItem()).toString();
            made.add(out);
            if (!out.startsWith("pantry:")) continue;
            String in = "";
            for (var i : r.value().getIngredients()) for (ItemStack x : i.getItems()) in += BuiltInRegistries.ITEM.getKey(x.getItem()) + " ";
            parts.merge(out, in, String::concat);
        }
        String shop = Finds.goods();
        List<String> not = new ArrayList<>(), all = new ArrayList<>(PantrySystem.ALL.keySet());
        all.add("bounce_shroom");
        for (String id : all) {
            if (!shop.contains("pantry:" + id + "*")) not.add(id + " (shop)");
            if (BuiltInRegistries.ITEM.get(ResourceLocation.parse("pantry:" + id)) == Items.AIR) not.add(id + " (item)");
        }
        for (String id : Content.all("items").keySet()) if (id.startsWith("pantry:")) {
            String home = Finds.HOME.entrySet().stream().filter(e -> e.getValue().contains(id.substring(7))).map(Map.Entry::getKey).findFirst().orElse(null);
            if (!made.contains(id)) not.add(id + " (recipe)");
            if (home == null) not.add(id + " (home)");
            else if (!home.equals("firstmark") && !parts.getOrDefault(id, "").contains(home + ":")) not.add(id + " (nothing of " + home + " in it)");
        }
        t.assertTrue(not.isEmpty(), "missing: " + not);
        t.assertTrue(PantrySystem.ALL.size() >= 49, "only " + PantrySystem.ALL.size());
        t.succeed();
    }
}
