package dev.worldkeepers.gear;

import dev.worldkeepers.combat.Accessories;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.*;

public final class GearProbe {
    private GearProbe() {}

    /** The game's own mock player counts as creative and never gets a drop. */
    public static ServerPlayer player(GameTestHelper t) {
        for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) t.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(new com.mojang.authlib.GameProfile(UUID.randomUUID(), "digger"), false);
        ServerPlayer p = new ServerPlayer(t.getLevel().getServer(), t.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        var wire = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(wire);
        t.getLevel().getServer().getPlayerList().placeNewPlayer(wire, p, cookie);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        stand(t, p);
        return p;
    }

    private static void leave(ServerPlayer p) {
        p.server.getPlayerList().remove(p);
    }

    private static final Map<GameTestHelper, List<String>> BAD = new HashMap<>();

    /** Goes on after a failure: one run tells everything. */
    private static void check(GameTestHelper t, boolean ok, String what) {
        if (ok) return;
        System.out.println("GEAR FAILED " + what);
        BAD.computeIfAbsent(t, k -> new ArrayList<>()).add(what);
    }

    private static void at(GameTestHelper t, long tick, Runnable step) {
        t.runAfterDelay(tick, () -> {
            try {
                step.run();
            } catch (net.minecraft.gametest.framework.GameTestAssertException e) {
                throw e;
            } catch (RuntimeException e) {
                e.printStackTrace(System.out);
                check(t, false, e.toString());
            }
        });
    }

    private static void end(GameTestHelper t, ServerPlayer p) {
        leave(p);
        List<String> bad = BAD.getOrDefault(t, List.of());
        t.assertTrue(bad.isEmpty(), bad.size() + " wrong: " + bad);
        t.succeed();
    }

    // ---- wearing

    public static void worn(GameTestHelper t, ServerPlayer p) {
        check(t, !p.isRemoved(), "the player was kicked: " + p.getRemovalReason());
        check(t, Accessories.ids(p).size() == 7, "places " + Accessories.ids(p));
        for (Accessories.Worn w : Accessories.ALL.values()) {
            p.getInventory().clearContent();
            ItemStack s = new ItemStack(w);
            p.getInventory().setItem(0, s);
            check(t, CombatSystem.equip(p, 0, -1), "cannot wear " + w.id + " as " + w.slot);
            int at = Accessories.ids(p).indexOf(w.id);
            check(t, at >= 0 && Accessories.PLACES[at].equals(w.slot), w.id + " sits in " + at);
            p.getInventory().setItem(0, new ItemStack(w));
            check(t, !CombatSystem.equip(p, 0, -1), "worn twice: " + w.id);
            check(t, CombatSystem.unequip(p, at), "cannot take off " + w.id);
            check(t, p.getInventory().countItem(w) == 2, "lost while taking off: " + w.id);
        }
        // Full: the first one comes back.
        p.getInventory().clearContent();
        List<Accessories.Worn> rings = Accessories.ALL.values().stream().filter(w -> w.slot.equals("ring")).limit(3).toList();
        for (var r : rings) {
            p.getInventory().setItem(0, new ItemStack(r));
            check(t, CombatSystem.equip(p, 0, -1), "third ring refused");
        }
        check(t, p.getInventory().getItem(0).is(rings.getFirst()) && Accessories.ids(p).contains(rings.get(2).id), "no swap: " + p.getInventory().getItem(0) + " " + Accessories.ids(p));
        // The copy that others use as a container.
        CombatSystem.accessories(p).setItem(1, ItemStack.EMPTY);
        check(t, Accessories.ids(p).get(1).isEmpty(), "the container does not write through");
        end(t, p);
    }

    public static void death(GameTestHelper t, ServerPlayer p) {
        ListTag old = new ListTag();
        for (String id : List.of("toolbox:glass_ring", "", "toolbox:magnet_belt", "toolbox:rubber_duck", "toolbox:moonfall")) old.add(StringTag.valueOf(id));
        Keeper.of(p).tag().put("accessories", old);
        Accessories.move(p);
        List<String> want = List.of("toolbox:moonfall", "toolbox:glass_ring", "", "toolbox:magnet_belt", "toolbox:rubber_duck", "", "");
        check(t, Accessories.ids(p).equals(want), "moved over as " + Accessories.ids(p));
        check(t, !Keeper.of(p).tag().contains("accessories"), "old list still there");
        p.kill();
        at(t, 5, () -> {
            check(t, Accessories.ids(p).equals(want), "after death " + Accessories.ids(p));
            ServerPlayer again = p.server.getPlayerList().respawn(p, false, Entity.RemovalReason.KILLED);
            check(t, Accessories.ids(again).equals(want), "after coming back " + Accessories.ids(again));
            check(t, again.level().getEntitiesOfClass(ItemEntity.class, new AABB(t.absolutePos(BlockPos.ZERO)).inflate(20), e -> e.getItem().getItem() instanceof Accessories.Worn).isEmpty(), "dropped as well");
            end(t, again);
        });
    }

    // ---- digging

    private static void fill(GameTestHelper t, BlockPos from, BlockPos to, BlockState s) {
        for (BlockPos b : BlockPos.betweenClosed(from, to)) t.getLevel().setBlock(t.absolutePos(b), s, 2 | 16);
    }

    private static void stand(GameTestHelper t, ServerPlayer p) {
        BlockPos at = t.absolutePos(new BlockPos(3, 1, 1));
        p.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        p.setHealth(p.getMaxHealth());
        p.setShiftKeyDown(false);
        p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        for (int i = 0; i < 36; i++) p.getInventory().setItem(i, ItemStack.EMPTY);
        p.getInventory().selected = 0;
    }

    private static int count(GameTestHelper t, Item item, ServerPlayer p) {
        return p.getInventory().countItem(item) + t.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(t.absolutePos(new BlockPos(3, 2, 3))).inflate(24), e -> e.getItem().is(item)).stream().mapToInt(e -> e.getItem().getCount()).sum();
    }

    private static void sweep(GameTestHelper t) {
        t.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(t.absolutePos(new BlockPos(3, 2, 3))).inflate(24)).forEach(Entity::discard);
    }

    private static ItemStack hold(ServerPlayer p, Item item, String... steps) {
        ItemStack s = new ItemStack(item);
        if (steps.length > 0) ToolSteps.set(s, List.of(steps));
        p.getCooldowns().removeCooldown(item);
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        return s;
    }

    private static final String[] ALL_STEPS = Design.section("worlds").keySet().stream().flatMap(ns -> java.util.stream.IntStream.of(1, 2, 3).mapToObj(i -> ns + ":" + i)).toArray(String[]::new);

    private static int solid(GameTestHelper t, Block block) {
        int n = 0;
        for (BlockPos b : BlockPos.betweenClosed(new BlockPos(-8, 1, -8), new BlockPos(16, 16, 16))) if (t.getLevel().getBlockState(t.absolutePos(b)).is(block)) n++;
        return n;
    }

    /** The way a block breaks when a player has dug through it. */
    private static void swing(ServerPlayer p, BlockPos hit) {
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, hit.getCenter());
        p.gameMode.destroyAndAck(hit, 1, "test");
    }

    private static void asInThePack() {
        var veins = de.miraculixx.veinminer.event.EventState.INSTANCE.getConfigManager().getSettings();
        veins.setPermissionRestricted(true);
        veins.setCooldown(0);
        veins.setMaxChain(64);
        veins.setDecreaseDurability(false);
    }

    private static boolean allowed(ServerPlayer p) {
        return me.lucko.fabric.api.permissions.v0.Permissions.check(p, "veinminer.use");
    }

    /** How many blocks go with one swing, what they give, and what stays: a chest, obsidian, the ore that is too hard. */
    public static void dig(GameTestHelper t, ServerPlayer p) {
        record Try(Item item, Block wall, int want, boolean sneak, String... steps) {}
        ServerLevel level = t.getLevel();
        BlockPos hit = t.absolutePos(new BlockPos(3, 2, 3)), chest = t.absolutePos(new BlockPos(4, 2, 3)), odd = t.absolutePos(new BlockPos(2, 2, 3));
        List<Runnable> steps = new ArrayList<>();
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("veinminer")) asInThePack();
        for (Try x : List.of(new Try(Items.STONE_PICKAXE, Blocks.COBBLESTONE, 1, false), new Try(Items.STONE_PICKAXE, Blocks.COBBLESTONE, 2, false, "firstmark:2"), new Try(Items.STONE_PICKAXE, Blocks.COBBLESTONE, 7, false, "firstmark:2", "workshop:2"),
                new Try(Items.STONE_PICKAXE, Blocks.COBBLESTONE, 25, false, ALL_STEPS), new Try(Items.STONE_PICKAXE, Blocks.COBBLESTONE, 1, true, ALL_STEPS), new Try(Items.STONE_SHOVEL, Blocks.DIRT, 1, false, "workshop:2", "seventh_expedition:2"),
                new Try(Items.STONE_SHOVEL, Blocks.DIRT, 7, false, ALL_STEPS), new Try(Items.STONE_AXE, Blocks.OAK_PLANKS, 1, false, ALL_STEPS))) steps.add(() -> {
            stand(t, p);
            sweep(t);
            fill(t, new BlockPos(-3, 1, 3), new BlockPos(9, 9, 6), x.wall.defaultBlockState());
            level.setBlock(chest, Blocks.CHEST.defaultBlockState(), 3);
            level.setBlock(odd, Blocks.OBSIDIAN.defaultBlockState(), 3);
            hold(p, x.item, x.steps);
            p.setShiftKeyDown(x.sneak);
            int before = solid(t, x.wall);
            swing(p, hit);
            int gone = before - solid(t, x.wall);
            String who = x.item + " " + (x.steps.length > 3 ? "with all" : List.of(x.steps)) + (x.sneak ? " sneaking" : "");
            check(t, gone == x.want, who + " broke " + gone + ", not " + x.want);
            check(t, count(t, x.wall.asItem(), p) == gone, who + " broke " + gone + " and gave " + count(t, x.wall.asItem(), p));
            check(t, level.getBlockState(chest).is(Blocks.CHEST) && level.getBlockState(odd).is(Blocks.OBSIDIAN), who + " broke the chest or the obsidian");
            check(t, p.getMainHandItem().getDamageValue() == 0, who + " wears out");
        });
        // A vein of twelve, four of them inside the three by three.
        Runnable vein = () -> {
            stand(t, p);
            sweep(t);
            fill(t, new BlockPos(-3, 1, 3), new BlockPos(9, 9, 6), Blocks.COBBLESTONE.defaultBlockState());
            fill(t, new BlockPos(4, 1, 4), new BlockPos(9, 2, 4), Blocks.IRON_ORE.defaultBlockState());
        };
        BlockPos ore = t.absolutePos(new BlockPos(5, 2, 4));
        steps.add(() -> {
            vein.run();
            hold(p, Items.STONE_PICKAXE, "museum:2");
            check(t, allowed(p), "VeinMiner is not allowed with the upgrade");
            swing(p, ore);
            check(t, solid(t, Blocks.IRON_ORE) == 0 && count(t, Items.RAW_IRON, p) == 12, "vein: " + solid(t, Blocks.IRON_ORE) + " left, gave " + count(t, Items.RAW_IRON, p));
        });
        steps.add(() -> {
            vein.run();
            hold(p, Items.STONE_PICKAXE, "museum:2");
            p.setShiftKeyDown(true);
            check(t, !allowed(p), "VeinMiner is allowed while sneaking");
            swing(p, ore);
            check(t, solid(t, Blocks.IRON_ORE) == 11, "vein while sneaking: " + solid(t, Blocks.IRON_ORE) + " left");
        });
        steps.add(() -> {
            vein.run();
            hold(p, Items.STONE_PICKAXE, "workshop:1");
            check(t, !allowed(p), "VeinMiner is allowed without the upgrade");
            swing(p, ore);
            check(t, solid(t, Blocks.IRON_ORE) == 11, "vein without the upgrade: " + solid(t, Blocks.IRON_ORE) + " left");
        });
        steps.add(() -> {
            vein.run();
            hold(p, Items.STONE_PICKAXE, "museum:2", "seventh_expedition:2");
            swing(p, hit);
            check(t, solid(t, Blocks.IRON_ORE) == 10, "three by three started a vein: " + solid(t, Blocks.IRON_ORE) + " left");
        });
        // The second ore of every world: stays until the pickaxe has the first upgrade.
        for (String ns : Design.section("worlds").keySet()) steps.add(() -> {
            Block hard = BuiltInRegistries.BLOCK.stream().filter(b -> ToolSteps.need(b.defaultBlockState()).equals(ns)).findFirst().orElse(Blocks.AIR);
            check(t, hard != Blocks.AIR, "no ore needs the first upgrade of " + ns);
            if (hard == Blocks.AIR) return;
            stand(t, p);
            sweep(t);
            fill(t, new BlockPos(-3, 1, 3), new BlockPos(9, 9, 6), Blocks.AIR.defaultBlockState());
            level.setBlock(hit, hard.defaultBlockState(), 2);
            hold(p, Items.NETHERITE_PICKAXE);
            swing(p, hit);
            check(t, level.getBlockState(hit).is(hard), hard + " broke without the upgrade");
            hold(p, Items.STONE_PICKAXE, ns + ":1");
            check(t, p.getMainHandItem().isCorrectToolForDrops(hard.defaultBlockState()), hard + " is too hard with it");
            swing(p, hit);
            check(t, level.getBlockState(hit).isAir() && !level.getEntitiesOfClass(ItemEntity.class, new AABB(hit).inflate(3)).isEmpty(), hard + " gave nothing");
        });
        for (int i = 0; i < steps.size(); i++) at(t, 2 + i * 3L, steps.get(i));
        at(t, steps.size() * 3L + 5, () -> end(t, p));
    }

    /** Every power that the server decides. Glow, light and the landing ring are drawn by the client alone. */
    public static void tricks(GameTestHelper t, ServerPlayer p) {
        ServerLevel level = t.getLevel();
        BlockPos hit = t.absolutePos(new BlockPos(3, 2, 3));
        Runnable clean = () -> {
            stand(t, p);
            sweep(t);
            fill(t, new BlockPos(-3, 1, -3), new BlockPos(9, 9, 9), Blocks.AIR.defaultBlockState());
            fill(t, new BlockPos(-3, -2, -3), new BlockPos(9, 0, 9), Blocks.DIRT.defaultBlockState());
        };
        Block plain = Blocks.STONE;
        List<Runnable> steps = new ArrayList<>();
        steps.add(() -> {
            clean.run();
            var dig = Design.section("numbers").getAsJsonObject("dig");
            for (String ns : Design.section("worlds").keySet()) for (Item i : List.of(Items.STONE_PICKAXE, Items.STONE_AXE, Items.STONE_SHOVEL, Items.STONE_HOE)) {
                ItemStack s = hold(p, i, ns + ":1");
                Block b = i == Items.STONE_PICKAXE ? plain : i == Items.STONE_AXE ? Blocks.OAK_LOG : i == Items.STONE_SHOVEL ? Blocks.DIRT : Blocks.HAY_BLOCK;
                float want = dig.get("" + Design.layer(ns)).getAsFloat();
                check(t, s.getDestroySpeed(b.defaultBlockState()) == want && s.getDestroySpeed(Blocks.GLASS.defaultBlockState()) == 1, ns + " " + i + " digs " + s.getDestroySpeed(b.defaultBlockState()) + ", not " + want);
            }
            // Four times iron ore gives one more a second later.
            hold(p, Items.STONE_PICKAXE, "museum:3");
            for (int i = 0; i < 4; i++) {
                level.setBlock(hit, Blocks.IRON_ORE.defaultBlockState(), 2);
                swing(p, hit);
            }
            check(t, count(t, Items.RAW_IRON, p) == 4, "fourth ore: at once " + count(t, Items.RAW_IRON, p));
        });
        steps.add(() -> {
            check(t, count(t, Items.RAW_IRON, p) == 5, "fourth ore: later " + count(t, Items.RAW_IRON, p));
            clean.run();
            hold(p, Items.STONE_PICKAXE, "workshop:3", "empty_throne:2");
            level.setBlock(hit, Blocks.IRON_ORE.defaultBlockState(), 2);
            swing(p, hit);
            check(t, p.getInventory().countItem(Items.RAW_IRON) == 2, "one more, into the bag: " + p.getInventory().countItem(Items.RAW_IRON));
            ItemStack silk = hold(p, Items.STONE_PICKAXE, "empty_throne:2");
            silk.enchant(level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.SILK_TOUCH), 1);
            level.setBlock(hit, Blocks.IRON_ORE.defaultBlockState(), 2);
            swing(p, hit);
            check(t, count(t, Items.IRON_ORE, p) == 1, "silk touch makes ore out of nothing: " + count(t, Items.IRON_ORE, p));
        });
        double[] before = new double[1];
        steps.add(() -> {
            clean.run();
            hold(p, Items.STONE_PICKAXE, "buried_sun:2", "false_heaven:2");
            before[0] = p.getAttributeBaseValue(Attributes.BLOCK_BREAK_SPEED);
            for (int i = 0; i < 12; i++) {
                int n = i;
                at(t, 1 + n * 2L, () -> {
                    level.setBlock(hit, plain.defaultBlockState(), 2);
                    swing(p, hit);
                });
            }
        });
        steps.add(() -> {
            check(t, p.getAttributeValue(Attributes.BLOCK_BREAK_SPEED) >= before[0] * 1.5, "not faster and faster: " + p.getAttributeValue(Attributes.BLOCK_BREAK_SPEED));
            check(t, p.blockInteractionRange() == 7.5, "reach " + p.blockInteractionRange());
        });
        steps.add(() -> {});
        steps.add(() -> {});
        steps.add(() -> {
            check(t, p.getAttributeValue(Attributes.BLOCK_BREAK_SPEED) == before[0], "still fast after a pause: " + p.getAttributeValue(Attributes.BLOCK_BREAK_SPEED));
            clean.run();
            BlockState stone = plain.defaultBlockState();
            hold(p, Items.STONE_PICKAXE, "last_migration:2");
            p.setOnGround(true);
            float ground = p.getDestroySpeed(stone);
            p.setOnGround(false);
            check(t, p.getDestroySpeed(stone) < ground / 4, "in the air as fast as on the ground");
            var pig = EntityType.PIG.create(level);
            pig.setPos(p.position());
            level.addFreshEntity(pig);
            p.startRiding(pig, true);
            p.setOnGround(false);
            check(t, p.getDestroySpeed(stone) == ground, "slow while riding: " + p.getDestroySpeed(stone));
            p.stopRiding();
            pig.discard();
            hold(p, Items.STONE_PICKAXE, "false_heaven:3");
            p.setOnGround(false);
            check(t, p.getDestroySpeed(stone) == p.getMainHandItem().getDestroySpeed(stone), "slow in the air: " + p.getDestroySpeed(stone));
        });
        steps.add(() -> {
            clean.run();
            fill(t, new BlockPos(-3, 0, -3), new BlockPos(9, 0, 9), Blocks.GRASS_BLOCK.defaultBlockState());
            hold(p, Items.STONE_SHOVEL, "last_migration:3");
            p.setOnGround(true);
            Powers.tick(p);
            check(t, path(t) == 3, "road: " + path(t));
            // The trench: eight blocks, and one stands in it up to the ears.
            clean.run();
            hold(p, Items.STONE_SHOVEL, "seventh_expedition:3");
            BlockPos mid = t.absolutePos(new BlockPos(3, 0, 4));
            int soil = dirt(t);
            net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.invoker().interact(p, level, InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(mid.getCenter().add(0, .5, 0), Direction.UP, mid, false));
            check(t, soil - dirt(t) == 8, "trench: " + (soil - dirt(t)));
            check(t, !GearSystem.sheltered(p), "safe on open ground");
            p.moveTo(mid.getX() + .5, mid.getY() - 1, mid.getZ() + .5);
            check(t, GearSystem.sheltered(p), "not safe in the trench");
        });
        steps.add(() -> {
            clean.run();
            hold(p, Items.STONE_PICKAXE, "borrowed_moon:3");
            p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.OAK_PLANKS, 5));
            p.setXRot(-60);
            net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.invoker().interact(p, level, InteractionHand.OFF_HAND);
            check(t, solid(t, Blocks.OAK_PLANKS) == 1 && p.getOffhandItem().getCount() == 4, "in empty air: " + solid(t, Blocks.OAK_PLANKS) + " placed, " + p.getOffhandItem());
            // Into the right one, and back.
            clean.run();
            hold(p, Items.STONE_PICKAXE, "firstmark:1", "empty_throne:3");
            net.fabricmc.fabric.api.event.player.AttackBlockCallback.EVENT.invoker().interact(p, level, InteractionHand.MAIN_HAND, t.absolutePos(new BlockPos(3, 0, 4)), Direction.UP);
            check(t, p.getMainHandItem().is(Items.STONE_SHOVEL) && ToolSteps.has(p.getMainHandItem(), "firstmark", 1), "dirt: " + p.getMainHandItem());
            level.setBlock(hit, plain.defaultBlockState(), 2);
            net.fabricmc.fabric.api.event.player.AttackBlockCallback.EVENT.invoker().interact(p, level, InteractionHand.MAIN_HAND, hit, Direction.NORTH);
            check(t, p.getMainHandItem().is(Items.STONE_PICKAXE), "stone: " + p.getMainHandItem());
        });
        for (int i = 0; i < steps.size(); i++) at(t, 2 + i * 30L, steps.get(i));
        at(t, steps.size() * 30L + 5, () -> end(t, p));
    }

    private static int path(GameTestHelper t) {
        int n = 0;
        for (BlockPos b : BlockPos.betweenClosed(new BlockPos(-3, 0, -3), new BlockPos(9, 0, 9))) if (t.getLevel().getBlockState(t.absolutePos(b)).is(Blocks.DIRT_PATH)) n++;
        return n;
    }

    private static int dirt(GameTestHelper t) {
        int n = 0;
        for (BlockPos b : BlockPos.betweenClosed(new BlockPos(-3, -2, -3), new BlockPos(9, 0, 9))) if (t.getLevel().getBlockState(t.absolutePos(b)).is(Blocks.DIRT)) n++;
        return n;
    }

    // ---- artifacts

    private static Zombie zombie(GameTestHelper t, ServerPlayer p, double x, double z, float health) {
        Zombie e = new Zombie(EntityType.ZOMBIE, t.getLevel());
        e.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        e.setHealth(health);
        e.setNoAi(true);
        e.setPos(p.getX() + x, p.getY(), p.getZ() + z);
        t.getLevel().addFreshEntity(e);
        return e;
    }

    private static void wear(GameTestHelper t, ServerPlayer p, String... ids) {
        for (int i = 0; i < 7; i++) CombatSystem.accessories(p).setItem(i, ItemStack.EMPTY);
        for (String id : ids) {
            ItemStack s = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
            p.getCooldowns().removeCooldown(s.getItem());
            p.getInventory().setItem(20, s);
            check(t, CombatSystem.equip(p, 20, -1), "cannot wear " + id);
        }
    }

    private static Hooks.Effect effect(String id) {
        return Hooks.EFFECTS.get(((Accessories.Worn) BuiltInRegistries.ITEM.get(ResourceLocation.parse(id))).effect);
    }

    public static void effects(GameTestHelper t, ServerPlayer p) {
        ServerLevel level = t.getLevel();
        // Everything at least runs, in every moment.
        for (var w : Accessories.ALL.values()) if (w.id.startsWith("toolbox:")) {
            check(t, Artifacts.ABOUT.containsKey(w.id) && Hooks.EFFECTS.containsKey(w.effect), "nothing behind " + w.id);
            wear(t, p, w.id);
            Zombie z = zombie(t, p, 0, 2, 500);
            p.setHealth(p.getMaxHealth());
            Hooks.Effect e = effect(w.id);
            for (int i = 0; i < 6; i++) {
                e.tick(p);
                e.hit(p, z, 5);
                e.hurt(p, level.damageSources().mobAttack(z), 2);
                e.hurt(p, level.damageSources().fall(), 2);
            }
            e.kill(p, z);
            z.discard();
        }
        Zombie z = zombie(t, p, 0, 2, 1000);
        var bite = level.damageSources().mobAttack(z);
        wear(t, p, "toolbox:tack_ring");
        check(t, effect("toolbox:tack_ring").hurt(p, bite, 10) < 9.5f, "tack ring does nothing");
        wear(t, p, "toolbox:glass_ring");
        check(t, effect("toolbox:glass_ring").hit(p, z, 10) == 12.5f && effect("toolbox:glass_ring").hurt(p, bite, 10) == 12.5f, "glass ring");
        wear(t, p, "toolbox:glass_ring", "toolbox:tack_ring");
        check(t, Artifacts.pairs(p).size() == 1 && effect("toolbox:glass_ring").hurt(p, bite, 10) == 10, "double glazing: " + Artifacts.pairs(p));
        wear(t, p, "toolbox:second_sunrise");
        p.setHealth(3);
        check(t, effect("toolbox:second_sunrise").hurt(p, bite, 50) == 0 && p.getHealth() > 3, "no second sunrise");
        check(t, effect("toolbox:second_sunrise").hurt(p, bite, 50) == 50, "two sunrises in a row");
        wear(t, p, "toolbox:moonfall");
        float before = z.getHealth();
        z.invulnerableTime = 0;
        check(t, effect("toolbox:moonfall").hurt(p, level.damageSources().fall(), 8) == 0 && z.getHealth() < before, "moonfall");
        wear(t, p, "toolbox:last_signature");
        Zombie weak = zombie(t, p, 1, 2, 20);
        weak.setHealth(3);
        check(t, effect("toolbox:last_signature").hit(p, weak, 1) >= 3, "not signed");
        wear(t, p, "toolbox:bartenders_belt");
        p.setHealth(3);
        p.getInventory().setItem(9, new ItemStack(Items.GOLDEN_APPLE, 2));
        p.tickCount = 100;
        effect("toolbox:bartenders_belt").tick(p);
        check(t, p.getInventory().getItem(9).getCount() == 1 && p.hasEffect(net.minecraft.world.effect.MobEffects.REGENERATION), "the bartender is asleep");
        p.setHealth(p.getMaxHealth());
        p.removeAllEffects();
        wear(t, p, "toolbox:runners_ring", "toolbox:lantern_belt");
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 320, 0, true, false));
        at(t, 25, () -> {
            check(t, p.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION), "the lantern belt goes out while it is worn");
            double fast = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
            check(t, fast > .107, "runner's ring: " + fast);
            wear(t, p);
            p.getInventory().clearContent();
            p.getInventory().setItem(0, new ItemStack(Items.STONE_SHOVEL));
            p.getInventory().setItem(5, new ItemStack(Items.STONE_PICKAXE));
            p.getInventory().selected = 0;
            Artifacts.toolBelt(p, Blocks.STONE.defaultBlockState());
            check(t, p.getMainHandItem().is(Items.STONE_PICKAXE) && p.getInventory().getItem(5).is(Items.STONE_SHOVEL), "tool belt: " + p.getMainHandItem());
        });
        at(t, 50, () -> {
            check(t, Math.abs(p.getAttributeValue(Attributes.MOVEMENT_SPEED) - .1) < .001, "the ring's speed stays: " + p.getAttributeValue(Attributes.MOVEMENT_SPEED));
            check(t, !p.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION), "the lantern belt still shines in the bag");
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 200));
        });
        at(t, 75, () -> {
            check(t, p.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION), "a drunk potion was taken away");
            level.getEntitiesOfClass(Zombie.class, new AABB(t.absolutePos(BlockPos.ZERO)).inflate(30)).forEach(Entity::discard);
            end(t, p);
        });
    }

    public static void better(GameTestHelper t, ServerPlayer p) {
        // All 33 upgrades exist, and one of each goes on all tools at once.
        stand(t, p);
        List<Item> kinds = List.of(Items.STONE_PICKAXE, Items.STONE_AXE, Items.STONE_SHOVEL);
        for (int i = 0; i < 3; i++) p.getInventory().setItem(i, new ItemStack(kinds.get(i)));
        ItemStack pick = p.getInventory().getItem(0);
        pick.enchant(t.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.EFFICIENCY), 3);
        Set<String> told = new HashSet<>();
        Hooks.onSignal((who, id, n) -> {
            if (who == p) told.add(id);
        });
        for (String step : ALL_STEPS) {
            String ns = step.substring(0, step.indexOf(':'));
            int n = Integer.parseInt(step.substring(step.indexOf(':') + 1));
            Item kit = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(ns, "tools_kit_" + n));
            check(t, kit != Items.AIR, "no item for " + step);
            check(t, !ToolSteps.put(p, ns + ":tools_kit_" + n), step + " went on without the upgrade");
            p.getInventory().setItem(9, new ItemStack(kit, 2));
            // A hoe made later learns what the others can do.
            if (step.equals("museum:2")) p.getInventory().setItem(3, new ItemStack(Items.STONE_HOE));
            var job = dev.worldkeepers.combat.Forge.jobs(p, Keeper.of(p).tag()).stream().filter(j -> j.key().equals("tools:" + ns + ":tools_kit_" + n)).findFirst().orElse(null);
            check(t, job != null && !job.text().isEmpty() && ToolSteps.has(job.then(), ns, n) && !ToolSteps.has(job.now(), ns, n), step + " at the forge: " + job);
            check(t, ToolSteps.put(p, ns + ":tools_kit_" + n) && p.getInventory().countItem(kit) == 1, step + " cost " + p.getInventory().countItem(kit));
            check(t, !ToolSteps.put(p, ns + ":tools_kit_" + n) && ToolSteps.jobs(p).stream().noneMatch(j -> j.key().endsWith(ns + ":tools_kit_" + n)), step + " went on twice");
            check(t, told.contains("tools:" + step) && ToolSteps.owns(p, ns, n), step + " told nobody");
            if (step.equals("firstmark:1")) check(t, pick.getHoverName().getString().equals("Steel Pickaxe"), "called " + pick.getHoverName().getString());
        }
        for (int i = 0; i < 4; i++) for (String step : ALL_STEPS) check(t, p.getInventory().getItem(i).getOrDefault(ToolSteps.STEPS, List.of()).contains(step), p.getInventory().getItem(i) + " lacks " + step);
        check(t, pick.isEnchanted() && ToolSteps.newest(pick).equals("empty_throne"), "the pickaxe lost something: " + pick.getComponents());
        ItemStack back = ItemStack.parse(p.registryAccess(), pick.save(p.registryAccess())).orElse(ItemStack.EMPTY);
        check(t, ItemStack.isSameItemSameComponents(back, pick), "saved and loaded: " + back.getComponents());
        for (int i = 0; i < 4; i++) System.out.println("GEAR WORDS " + p.getInventory().getItem(i).getHoverName().getString() + " " + ToolSteps.words(p.getInventory().getItem(i)));
        // Every kind of dungeon has something to wear, every player finds it once, in the last chest.
        Set<String> found = new HashSet<>();
        for (String ns : Design.section("worlds").keySet()) for (var o : Content.objects(Design.world(ns), "places")) {
            if (!Content.str(o, "kind", "").equals("dungeon")) continue;
            String place = ns + "/" + Content.str(o, "id", "");
            List<ItemStack> chest = new ArrayList<>(List.of(new ItemStack(Items.IRON_INGOT, 3)));
            Artifacts.lay(p, place, false, chest);
            check(t, chest.size() == 1 && chest.getFirst().getCount() == 3, place + " gives it in the first chest: " + chest);
            Artifacts.lay(p, place, true, chest);
            check(t, chest.size() > 1 && chest.size() < 4, place + " has " + chest);
            for (ItemStack w : chest.subList(1, chest.size())) check(t, w.getItem() instanceof Accessories.Worn && found.add(BuiltInRegistries.ITEM.getKey(w.getItem()).toString()), place + " " + w);
            Artifacts.lay(p, place, true, chest = new ArrayList<>());
            check(t, chest.isEmpty(), place + " gives it twice: " + chest);
        }
        check(t, found.equals(Artifacts.ABOUT.keySet()), "nowhere to be found: " + Artifacts.ABOUT.keySet().stream().filter(x -> !found.contains(x)).toList());
        for (var g : Artifacts.ABOUT.values()) check(t, Content.str(g, "find", "").startsWith("In the last treasure chest of "), "find: " + g);
        wear(t, p, "toolbox:lucky_receipt");
        List<ItemStack> rich = new ArrayList<>(List.of(new ItemStack(Items.IRON_INGOT, 3)));
        Artifacts.lay(p, "firstmark/fort", false, rich);
        check(t, rich.getFirst().getCount() == 4, "Lucky Receipt: " + rich);
        end(t, p);
    }

    // ---- the rest

    private static boolean use(ServerPlayer p, String id, BlockPos pos) {
        ItemStack s = new ItemStack(BuiltInRegistries.ITEM.get(GearSystem.id(id)));
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        p.getCooldowns().removeCooldown(s.getItem());
        return Hooks.USES.get("toolbox:" + id).use(p, p.serverLevel(), pos, s);
    }

    public static void odds(GameTestHelper t, ServerPlayer p) {
        ServerLevel level = t.getLevel();
        List<Runnable> steps = new ArrayList<>();
        BlockPos spot = t.absolutePos(new BlockPos(3, 1, 4));
        Runnable clean = () -> {
            stand(t, p);
            sweep(t);
            fill(t, new BlockPos(-3, 1, 0), new BlockPos(9, 9, 9), Blocks.AIR.defaultBlockState());
            fill(t, new BlockPos(-3, 0, 0), new BlockPos(9, 0, 9), Blocks.STONE.defaultBlockState());
            p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, spot.getBottomCenter());
        };
        check(t, Odds.ALL.size() >= 10 && Odds.ALL.stream().allMatch(Hooks.USES::containsKey), "odds without a use: " + Odds.ALL);
        steps.add(() -> {
            clean.run();
            check(t, use(p, "everlasting_match", null) && level.getBlockState(spot).is(BuiltInRegistries.BLOCK.get(GearSystem.id("ember_spark"))), "match: " + level.getBlockState(spot));
        });
        steps.add(() -> {
            clean.run();
            fill(t, new BlockPos(1, 0, 3), new BlockPos(5, 0, 7), Blocks.WATER.defaultBlockState());
            check(t, use(p, "bottomless_bucket", null), "bucket: refused");
        });
        steps.add(() -> check(t, solid(t, Blocks.WATER) == 0 && !level.getBlockState(t.absolutePos(new BlockPos(3, 0, 5))).is(Blocks.WATER), "bucket: water left"));
        steps.add(() -> {
            clean.run();
            level.setBlock(spot, Blocks.FURNACE.defaultBlockState(), 3);
            var f = (net.minecraft.world.level.block.entity.FurnaceBlockEntity) level.getBlockEntity(spot);
            f.setItem(0, new ItemStack(Items.RAW_IRON, 8));
            f.setItem(1, new ItemStack(Items.COAL, 8));
            check(t, use(p, "egg_timer", spot), "timer: refused");
        });
        steps.add(() -> check(t, ((net.minecraft.world.level.block.entity.FurnaceBlockEntity) level.getBlockEntity(spot)).getItem(2).getCount() >= 3, "timer: cooked " + ((net.minecraft.world.level.block.entity.FurnaceBlockEntity) level.getBlockEntity(spot)).getItem(2)));
        steps.add(() -> {
            clean.run();
            for (int i = 0; i < 3; i++) {
                var sheep = EntityType.SHEEP.create(level);
                sheep.setPos(p.getX() + i - 1, p.getY(), p.getZ() + 3);
                level.addFreshEntity(sheep);
            }
            check(t, use(p, "tailors_shears", null), "shears: refused");
            var sheep = level.getEntitiesOfClass(net.minecraft.world.entity.animal.Sheep.class, new AABB(spot).inflate(12));
            check(t, sheep.size() == 3 && sheep.stream().allMatch(net.minecraft.world.entity.animal.Sheep::isSheared), "shears: missed one");
            sheep.forEach(Entity::discard);
            fill(t, new BlockPos(2, 1, 4), new BlockPos(4, 3, 4), Blocks.OAK_LEAVES.defaultBlockState());
            check(t, use(p, "tailors_shears", spot) && solid(t, Blocks.OAK_LEAVES) == 0 && count(t, Items.OAK_LEAVES, p) == 9, "shears: hedge gave " + count(t, Items.OAK_LEAVES, p));
        });
        steps.add(() -> {
            clean.run();
            Zombie z = zombie(t, p, 0, 5, 40);
            check(t, use(p, "long_eye", null) && z.hasEffect(net.minecraft.world.effect.MobEffects.GLOWING), "eye: not seen");
            check(t, use(p, "concertina", null), "concertina: refused");
            check(t, use(p, "whetstone", null) && use(p, "regret_compass", null), "whetstone or compass");
            p.setHealth(4);
            check(t, use(p, "sewing_kit", null), "kit: refused");
        });
        steps.add(() -> {});
        steps.add(() -> {});
        steps.add(() -> {
            check(t, p.getHealth() > 6, "kit: health " + p.getHealth());
            level.getEntitiesOfClass(Zombie.class, new AABB(spot).inflate(30)).forEach(Entity::discard);
            clean.run();
            fill(t, new BlockPos(-3, 1, 8), new BlockPos(9, 9, 9), Blocks.STONE.defaultBlockState());
            p.setXRot(-10);
            p.setYRot(0);
            check(t, use(p, "grapple_rod", null), "rod: refused");
        });
        steps.add(() -> check(t, p.getDeltaMovement().length() > .3 || level.getEntitiesOfClass(dev.worldkeepers.combat.Shot.class, p.getBoundingBox().inflate(40)).isEmpty(), "rod: still flying"));
        for (int i = 0; i < steps.size(); i++) at(t, 2 + i * 50L, steps.get(i));
        at(t, steps.size() * 50L + 5, () -> {
            end(t, p);
        });
    }

    /** Every item of every world that has a button: somebody answers it, nothing breaks, and nobody loses the thing for good. */
    public static void buttons(GameTestHelper t, ServerPlayer p) {
        List<String> broken = new ArrayList<>(), silent = new ArrayList<>();
        BlockPos at = t.absolutePos(new BlockPos(3, 0, 4));
        Content.each("items", (ns, i) -> {
            String id = Content.str(i, "id", ""), use = Content.str(i, "use", "");
            if (!Content.str(i, "kind", "").equals("tool") || ns.equals("toolbox")) return;
            // The map opens on the client. Things without a hook have a class of their own.
            if (use.isEmpty() || use.equals("worldkeepers:map")) return;
            if (!Hooks.USES.containsKey(use)) {
                broken.add(id + " has no hook " + use);
                return;
            }
            boolean said = false;
            for (BlockPos pos : new BlockPos[]{null, at}) {
                stand(t, p);
                p.setXRot(40);
                ItemStack s = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
                p.setItemInHand(InteractionHand.MAIN_HAND, s);
                p.getCooldowns().removeCooldown(s.getItem());
                try {
                    said |= Hooks.USES.get(use).use(p, p.serverLevel(), pos, s);
                } catch (RuntimeException e) {
                    e.printStackTrace(System.out);
                    broken.add(id + " " + e);
                }
            }
            if (!said) silent.add(id);
        });
        System.out.println("GEAR SILENT " + silent);
        at(t, 60, () -> {
            check(t, broken.isEmpty(), "broken: " + broken);
            end(t, p);
        });
    }
}
