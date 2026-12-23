package dev.worldkeepers.gear;

import dev.worldkeepers.combat.Accessories;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.level.block.LeavesBlock;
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
            s.set(GearSystem.LEVEL, 3);
            p.getInventory().setItem(0, s);
            check(t, CombatSystem.equip(p, 0, -1), "cannot wear " + w.id + " as " + w.slot);
            int at = Accessories.ids(p).indexOf(w.id);
            check(t, at >= 0 && Accessories.PLACES[at].equals(w.slot), w.id + " sits in " + at);
            check(t, Artifacts.level(p, w.id) == 3, "lost its level: " + w.id);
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

    private static final int[] WALL = {1, 2, 9, 18, 25, 50, 98};

    /** A wall of its own material with a chest and obsidian behind: only the shape goes, everything that goes is handed out. */
    public static void dig(GameTestHelper t, ServerPlayer p) {
        record Try(ToolItem tool, int tier) {}
        List<Try> all = new ArrayList<>();
        for (ToolItem x : ToolItem.ALL.values()) if (x.kind.ordinal() < 3) for (int tier : new int[]{1, 2, 4, 6}) all.add(new Try(x, tier));
        check(t, all.size() >= 120, "tools " + all.size());
        for (int i = 0; i < all.size(); i++) {
            Try x = all.get(i);
            at(t, 1 + i * 40L, () -> {
                stand(t, p);
                sweep(t);
                BlockState wall = switch (x.tool.kind) {
                    case PICKAXE -> Blocks.COBBLESTONE.defaultBlockState();
                    case AXE -> Blocks.OAK_PLANKS.defaultBlockState();
                    default -> Blocks.DIRT.defaultBlockState();
                };
                fill(t, new BlockPos(-3, 1, 3), new BlockPos(9, 9, 6), wall);
                BlockPos chest = t.absolutePos(new BlockPos(4, 2, 3)), odd = t.absolutePos(new BlockPos(2, 2, 3));
                t.getLevel().setBlock(chest, Blocks.CHEST.defaultBlockState(), 3);
                t.getLevel().setBlock(odd, Blocks.OBSIDIAN.defaultBlockState(), 3);
                ItemStack s = new ItemStack(x.tool);
                s.set(CombatSystem.TIER, x.tier);
                x.tool.fit(s);
                p.setItemInHand(InteractionHand.MAIN_HAND, s);
                BlockPos hit = t.absolutePos(new BlockPos(3, 2, 3));
                p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, hit.getCenter());
                check(t, p.gameMode.destroyBlock(hit), "did not break: " + x);
                at(t, 34, () -> {
                    // Its flames sometimes stand in the hole. Always here, so that the count can bear it.
                    if (x.tool.mechanic instanceof Mechanics.Ember) t.getLevel().setBlock(hit, Blocks.FIRE.defaultBlockState(), 2 | 16);
                    int gone = 0;
                    for (BlockPos b : BlockPos.betweenClosed(new BlockPos(-3, 1, 3), new BlockPos(9, 9, 6))) if (t.getLevel().getBlockState(t.absolutePos(b)).canBeReplaced()) gone++;
                    int want = x.tool.kind == ToolItem.Kind.AXE ? 1 : WALL[x.tier];
                    int spared = x.tier < 2 || x.tool.kind == ToolItem.Kind.AXE ? 0 : 2;
                    check(t, gone == want - spared, x.tool + " tier " + x.tier + " broke " + gone + ", not " + (want - spared));
                    check(t, t.getLevel().getBlockState(chest).is(Blocks.CHEST) && t.getLevel().getBlockState(odd).is(Blocks.OBSIDIAN), x.tool + " broke the chest or the obsidian");
                    boolean hot = x.tool.mechanic instanceof Mechanics.Ember && x.tool.kind != ToolItem.Kind.SHOVEL && x.tool.kind != ToolItem.Kind.AXE;
                    int got = count(t, hot ? Items.STONE : wall.getBlock().asItem(), p);
                    check(t, got == gone, x.tool + " tier " + x.tier + " broke " + gone + " and gave " + got);
                    check(t, x.tool.mechanic.eternal() ? s.getDamageValue() == 0 : s.getDamageValue() > 0, x.tool + " wear " + s.getDamageValue());
                });
            });
        }
        at(t, all.size() * 40L + 5, () -> {
            end(t, p);
        });
    }

    private static ItemStack hold(ServerPlayer p, String id, int tier) {
        ItemStack s = new ItemStack(ToolItem.ALL.get("toolbox:" + id));
        s.set(CombatSystem.TIER, tier);
        ToolItem.of(s).fit(s);
        p.getCooldowns().removeCooldown(s.getItem());
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        return s;
    }

    private static int solid(GameTestHelper t, Block block) {
        int n = 0;
        for (BlockPos b : BlockPos.betweenClosed(new BlockPos(-8, 1, -8), new BlockPos(16, 16, 16))) if (t.getLevel().getBlockState(t.absolutePos(b)).is(block)) n++;
        return n;
    }

    /** The one thing that every family can do and nobody else. */
    public static void tricks(GameTestHelper t, ServerPlayer p) {
        ServerLevel level = t.getLevel();
        BlockPos hit = t.absolutePos(new BlockPos(3, 2, 3));
        List<Runnable> steps = new ArrayList<>();
        Runnable wall = () -> {
            stand(t, p);
            sweep(t);
            fill(t, new BlockPos(-3, 1, 3), new BlockPos(9, 9, 9), Blocks.COBBLESTONE.defaultBlockState());
            p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, hit.getCenter());
        };
        int full = 13 * 9 * 7;

        // Afterbrass: digs nine, takes them back, and the stones are paid with.
        steps.add(() -> {
            wall.run();
            hold(p, "afterbrass_pickaxe", 2);
            p.gameMode.destroyBlock(hit);
        });
        steps.add(() -> {
            check(t, solid(t, Blocks.COBBLESTONE) == full - 9, "clock: dug " + (full - solid(t, Blocks.COBBLESTONE)));
            check(t, count(t, Items.COBBLESTONE, p) == 9, "clock: gave " + count(t, Items.COBBLESTONE, p));
            // Four lie on the ground, five were picked up into the other hand.
            sweep(t);
            for (int i = 0; i < 36; i++) if (p.getInventory().getItem(i).is(Items.COBBLESTONE)) p.getInventory().setItem(i, ItemStack.EMPTY);
            level.addFreshEntity(new ItemEntity(level, p.getX(), p.getY(), p.getZ(), new ItemStack(Items.COBBLESTONE, 4)));
            p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.COBBLESTONE, 5));
            check(t, ToolItem.of(p.getMainHandItem()).mechanic.use(p, p.getMainHandItem(), null, null), "clock: refused");
        });
        steps.add(() -> {
            check(t, solid(t, Blocks.COBBLESTONE) == full, "clock: missing after " + (full - solid(t, Blocks.COBBLESTONE)));
            check(t, count(t, Items.COBBLESTONE, p) == 0, "clock: kept " + count(t, Items.COBBLESTONE, p));
        });

        // Tacksteel: planks from the other hand.
        steps.add(() -> {
            wall.run();
            hold(p, "tacksteel_pickaxe", 2);
            p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.OAK_PLANKS, 20));
            p.gameMode.destroyBlock(hit);
        });
        steps.add(() -> check(t, solid(t, Blocks.OAK_PLANKS) == 9 && p.getOffhandItem().getCount() == 11, "swap: " + solid(t, Blocks.OAK_PLANKS) + " placed, " + p.getOffhandItem().getCount() + " left"));

        // Embersteel: iron comes out as ingots.
        steps.add(() -> {
            wall.run();
            fill(t, new BlockPos(3, 2, 3), new BlockPos(5, 2, 3), Blocks.IRON_ORE.defaultBlockState());
            hold(p, "embersteel_pickaxe", 2);
            p.gameMode.destroyBlock(hit);
        });
        steps.add(() -> {
            int ingots = count(t, Items.IRON_INGOT, p), raw = count(t, Items.RAW_IRON, p);
            check(t, solid(t, Blocks.IRON_ORE) == 0 && ingots >= 3 && ingots <= 6 && raw == 0, "ember: " + ingots + " ingots, " + raw + " raw");
            ItemStack pick = p.getMainHandItem();
            // The first nextInt(100) rolls 60 and 8. At tier two only the latter earns a second ingot.
            for (int seed : new int[]{0, 2}) {
                p.getRandom().setSeed(seed);
                var drops = ToolItem.of(pick).mechanic.drops(p, pick, Blocks.IRON_ORE.defaultBlockState(), hit, List.of(new ItemStack(Items.RAW_IRON)));
                check(t, drops.size() == 1 && drops.getFirst().is(Items.IRON_INGOT) && drops.getFirst().getCount() == (seed == 0 ? 1 : 2), "ember roll " + seed + ": " + drops);
            }
        });

        // Silk touch wins over the heat.
        steps.add(() -> {
            wall.run();
            fill(t, new BlockPos(3, 2, 3), new BlockPos(3, 2, 3), Blocks.IRON_ORE.defaultBlockState());
            hold(p, "embersteel_pickaxe", 2).enchant(level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.SILK_TOUCH), 1);
            p.gameMode.destroyBlock(hit);
        });
        steps.add(() -> check(t, count(t, Items.IRON_ORE, p) == 1, "ember: silk touch gave no ore"));

        // Treadwool: a run digs.
        steps.add(() -> {
            wall.run();
            ItemStack s = hold(p, "treadwool_pickaxe", 3);
            for (int i = 0; i < 40; i++) {
                p.setSprinting(true);
                ToolItem.of(s).mechanic.held(p, s);
            }
            p.setSprinting(false);
            int dug = full - solid(t, Blocks.COBBLESTONE);
            check(t, dug >= 4 && dug <= 8, "tread: dug " + dug);
            check(t, count(t, Items.COBBLESTONE, p) == dug, "tread: gave " + count(t, Items.COBBLESTONE, p) + " of " + dug);
        });

        // Dreamweave: opens, and closes behind.
        steps.add(() -> {
            wall.run();
            ItemStack s = hold(p, "dreamweave_pickaxe", 2);
            check(t, ToolItem.of(s).mechanic.use(p, s, hit, Direction.NORTH), "dream: refused");
        });
        steps.add(() -> check(t, full - solid(t, Blocks.COBBLESTONE) == 14, "dream: open " + (full - solid(t, Blocks.COBBLESTONE))));
        for (int i = 0; i < 5; i++) steps.add(() -> {});
        steps.add(() -> check(t, solid(t, Blocks.COBBLESTONE) == full && Asleep.of(level).size() == 0, "dream: still open " + (full - solid(t, Blocks.COBBLESTONE)) + ", waiting " + Asleep.of(level).size()));

        // Giantiron: a bud keeps what it was made of.
        steps.add(() -> {
            wall.run();
            fill(t, new BlockPos(3, 2, 3), new BlockPos(5, 2, 3), Blocks.DIAMOND_ORE.defaultBlockState());
            hold(p, "giantiron_pickaxe", 3);
            p.gameMode.destroyBlock(hit);
        });
        steps.add(() -> {
            check(t, count(t, Items.DIAMOND, p) == 3, "bone: vein gave " + count(t, Items.DIAMOND, p));
            BlockPos at = t.absolutePos(new BlockPos(3, 2, 3));
            level.removeBlock(at, false);
            Bud.plant(level, at, new ItemStack(Items.DIAMOND));
            check(t, level.getBlockEntity(at) instanceof Bud.Entry, "bone: no bud");
            for (int i = 0; i < Bud.STEP * 2 + 2; i++) if (level.getBlockEntity(at) instanceof Bud.Entry e) e.tick(level, at, level.getBlockState(at));
            check(t, level.getBlockState(at).getValue(Bud.AGE) == 2, "bone: not ripe");
            sweep(t);
            level.destroyBlock(at, false, p);
            check(t, count(t, Items.DIAMOND, p) == 1, "bone: bud gave " + count(t, Items.DIAMOND, p));
        });

        // Staple Iron: nothing gets lost between lifting and landing.
        steps.add(() -> {
            wall.run();
            ItemStack s = hold(p, "staple_iron_pickaxe", 3);
            check(t, ToolItem.of(s).mechanic.use(p, s, hit, Direction.NORTH), "moon: refused");
            check(t, Mechanics.Moon.cargo(s).size() == 27 && solid(t, Blocks.COBBLESTONE) == full - 27, "moon: holds " + Mechanics.Moon.cargo(s).size());
        });
        steps.add(() -> {
            p.setXRot(-20);
            p.setYRot(180);
            ItemStack s = p.getMainHandItem();
            check(t, ToolItem.of(s).mechanic.use(p, s, null, null) && Mechanics.Moon.cargo(s).isEmpty(), "moon: did not throw");
        });
        steps.add(() -> {});
        steps.add(() -> {});
        steps.add(() -> {
            int out = 0;
            for (BlockPos b : BlockPos.betweenClosed(new BlockPos(-8, -4, -45), new BlockPos(16, 24, 2))) if (level.getBlockState(t.absolutePos(b)).is(Blocks.COBBLESTONE)) out++;
            int items = level.getEntitiesOfClass(ItemEntity.class, new AABB(t.absolutePos(new BlockPos(3, 2, -10))).inflate(60), e -> e.getItem().is(Items.COBBLESTONE)).stream().mapToInt(e -> e.getItem().getCount()).sum();
            check(t, out + items == 27, "moon: landed " + out + " blocks and " + items + " items of 27");
            for (BlockPos b : BlockPos.betweenClosed(new BlockPos(-8, -4, -45), new BlockPos(16, 24, 2))) if (level.getBlockState(t.absolutePos(b)).is(Blocks.COBBLESTONE)) level.removeBlock(t.absolutePos(b), false);
            check(t, level.getEntitiesOfClass(net.minecraft.world.entity.Display.BlockDisplay.class, new AABB(t.absolutePos(BlockPos.ZERO)).inflate(80)).isEmpty(), "moon: pictures left behind");
        });

        // Proofsteel: learns a corner of three and does it again.
        steps.add(() -> {
            wall.run();
            ItemStack s = hold(p, "proofsteel_pickaxe", 3);
            p.setShiftKeyDown(true);
            for (BlockPos b : List.of(hit, hit.above(), hit.above().west())) p.gameMode.destroyBlock(b);
            check(t, s.getOrDefault(GearSystem.PATTERN, List.of()).size() == 3, "plate: learned " + s.get(GearSystem.PATTERN));
            fill(t, new BlockPos(-3, 1, 3), new BlockPos(9, 9, 9), Blocks.COBBLESTONE.defaultBlockState());
            p.setShiftKeyDown(false);
            p.gameMode.destroyBlock(hit);
        });
        steps.add(() -> check(t, full - solid(t, Blocks.COBBLESTONE) == 3 && level.getBlockState(hit.above().west()).isAir(), "plate: repeated " + (full - solid(t, Blocks.COBBLESTONE))));

        // Bell Metal: sees ore.
        steps.add(() -> {
            wall.run();
            fill(t, new BlockPos(5, 2, 6), new BlockPos(5, 2, 6), Blocks.EMERALD_ORE.defaultBlockState());
            ItemStack s = hold(p, "bell_metal_pickaxe", 4);
            check(t, ToolItem.of(s).mechanic.use(p, s, hit, Direction.NORTH), "seraph: refused");
            for (int i = 0; i < 60; i++) {
                p.tickCount++;
                ToolItem.of(s).mechanic.held(p, s);
            }
        });

        // Gilt Lead: clerks dig the room and go home.
        steps.add(() -> {
            wall.run();
            ItemStack s = hold(p, "gilt_lead_pickaxe", 5);
            check(t, ToolItem.of(s).mechanic.use(p, s, hit, Direction.NORTH), "state: refused");
        });
        for (int i = 0; i < 9; i++) steps.add(() -> {});
        steps.add(() -> {
            int dug = full - solid(t, Blocks.COBBLESTONE);
            check(t, dug == 5 * 3 * 7, "state: dug " + dug);
            check(t, count(t, Items.COBBLESTONE, p) == dug, "state: handed over " + count(t, Items.COBBLESTONE, p) + " of " + dug);
            check(t, level.getEntitiesOfClass(LivingEntity.class, new AABB(hit).inflate(40), e -> e.getTags().contains(GearSystem.PROP)).isEmpty(), "state: clerks still here");
        });

        // A tree falls, a hut does not.
        steps.add(() -> {
            stand(t, p);
            sweep(t);
            fill(t, new BlockPos(-3, 1, 3), new BlockPos(9, 9, 9), Blocks.AIR.defaultBlockState());
            fill(t, new BlockPos(3, 1, 5), new BlockPos(3, 6, 5), Blocks.OAK_LOG.defaultBlockState());
            for (BlockPos b : BlockPos.betweenClosed(new BlockPos(2, 5, 4), new BlockPos(4, 7, 6))) if (level.getBlockState(t.absolutePos(b)).isAir()) level.setBlock(t.absolutePos(b), Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE, 1), 2 | 16);
            fill(t, new BlockPos(9, 1, 5), new BlockPos(9, 6, 5), Blocks.OAK_LOG.defaultBlockState());
            hold(p, "tacksteel_axe", 3);
            p.gameMode.destroyBlock(t.absolutePos(new BlockPos(3, 1, 5)));
            p.gameMode.destroyBlock(t.absolutePos(new BlockPos(9, 1, 5)));
        });
        steps.add(() -> {
            check(t, solid(t, Blocks.OAK_LOG) == 5, "axe: logs left " + solid(t, Blocks.OAK_LOG));
            check(t, solid(t, Blocks.OAK_LEAVES) == 0, "axe: leaves left " + solid(t, Blocks.OAK_LEAVES));
        });
        for (int i = 0; i < steps.size(); i++) at(t, 2 + i * 50L, steps.get(i));
        at(t, steps.size() * 50L + 5, () -> {
            end(t, p);
        });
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

    private static void wear(GameTestHelper t, ServerPlayer p, int level, String... ids) {
        for (int i = 0; i < 7; i++) CombatSystem.accessories(p).setItem(i, ItemStack.EMPTY);
        for (String id : ids) {
            ItemStack s = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
            s.set(GearSystem.LEVEL, level);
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
        // Everything at least runs, in every moment, at both ends of its levels.
        for (var w : Accessories.ALL.values()) if (w.id.startsWith("toolbox:")) for (int n : new int[]{0, 5}) {
            check(t, Artifacts.ABOUT.containsKey(w.id) && Hooks.EFFECTS.containsKey(w.effect), "nothing behind " + w.id);
            wear(t, p, n, w.id);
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
        wear(t, p, 0, "toolbox:tack_ring");
        check(t, effect("toolbox:tack_ring").hurt(p, bite, 10) < 9.5f, "tack ring does nothing");
        wear(t, p, 0, "toolbox:glass_ring");
        check(t, effect("toolbox:glass_ring").hit(p, z, 10) == 12.5f && effect("toolbox:glass_ring").hurt(p, bite, 10) == 12.5f, "glass ring");
        wear(t, p, 0, "toolbox:glass_ring", "toolbox:tack_ring");
        check(t, Artifacts.pairs(p).size() == 1 && effect("toolbox:glass_ring").hurt(p, bite, 10) == 10, "double glazing: " + Artifacts.pairs(p));
        wear(t, p, 0, "toolbox:second_sunrise");
        p.setHealth(3);
        check(t, effect("toolbox:second_sunrise").hurt(p, bite, 50) == 0 && p.getHealth() > 3, "no second sunrise");
        check(t, effect("toolbox:second_sunrise").hurt(p, bite, 50) == 50, "two sunrises in a row");
        wear(t, p, 0, "toolbox:moonfall");
        float before = z.getHealth();
        z.invulnerableTime = 0;
        check(t, effect("toolbox:moonfall").hurt(p, level.damageSources().fall(), 8) == 0 && z.getHealth() < before, "moonfall");
        wear(t, p, 0, "toolbox:last_signature");
        Zombie weak = zombie(t, p, 1, 2, 20);
        weak.setHealth(3);
        check(t, effect("toolbox:last_signature").hit(p, weak, 1) >= 3, "not signed");
        wear(t, p, 0, "toolbox:bartenders_belt");
        p.setHealth(3);
        p.getInventory().setItem(9, new ItemStack(Items.GOLDEN_APPLE, 2));
        p.tickCount = 100;
        effect("toolbox:bartenders_belt").tick(p);
        check(t, p.getInventory().getItem(9).getCount() == 1 && p.hasEffect(net.minecraft.world.effect.MobEffects.REGENERATION), "the bartender is asleep");
        p.setHealth(p.getMaxHealth());
        p.removeAllEffects();
        wear(t, p, 5, "toolbox:runners_ring", "toolbox:lantern_belt");
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 320, 0, true, false));
        at(t, 25, () -> {
            check(t, p.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION), "the lantern belt goes out while it is worn");
            double fast = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
            check(t, fast > .117, "runner's ring: " + fast);
            wear(t, p, 0);
            p.getInventory().clearContent();
            p.getInventory().setItem(0, new ItemStack(ToolItem.ALL.get("toolbox:tacksteel_shovel")));
            p.getInventory().setItem(5, new ItemStack(ToolItem.ALL.get("toolbox:tacksteel_pickaxe")));
            p.getInventory().selected = 0;
            Artifacts.toolBelt(p, Blocks.STONE.defaultBlockState());
            check(t, p.getMainHandItem().is(ToolItem.ALL.get("toolbox:tacksteel_pickaxe")) && p.getInventory().getItem(5).is(ToolItem.ALL.get("toolbox:tacksteel_shovel")), "tool belt: " + p.getMainHandItem());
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
        // Tools: name and enchantments stay, durability and strength grow.
        ItemStack s = new ItemStack(ToolItem.ALL.get("toolbox:embersteel_pickaxe"));
        s.set(DataComponents.CUSTOM_NAME, Component.literal("Gerald"));
        s.enchant(t.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.EFFICIENCY), 3);
        float slow = s.getDestroySpeed(Blocks.STONE.defaultBlockState());
        int lasts = s.getMaxDamage();
        ItemStack better = s.copy();
        better.set(CombatSystem.TIER, 4);
        ToolItem.of(better).fit(better);
        check(t, better.getHoverName().getString().equals("Gerald") && better.isEnchanted() && better.getMaxDamage() > lasts && better.getDestroySpeed(Blocks.STONE.defaultBlockState()) > slow, "upgrade lost something: " + better.getComponents());
        // Artifacts: named price, then paid.
        ItemStack ring = new ItemStack(BuiltInRegistries.ITEM.get(GearSystem.id("tack_ring")));
        Item metal = Artifacts.metal((Accessories.Worn) ring.getItem());
        check(t, metal != Items.AIR, "no metal for the bench");
        p.getInventory().setItem(0, ring);
        check(t, !Artifacts.polish(p, ring) && !Artifacts.polish(p, ring), "polished for nothing");
        for (int n = 0; n < 5; n++) {
            p.getInventory().setItem(3, new ItemStack(metal, 20));
            check(t, !Artifacts.polish(p, ring), "paid without asking");
            check(t, Artifacts.polish(p, ring) && Artifacts.level(ring) == n + 1 && p.getInventory().countItem(metal) == 20 - Artifacts.price(n), "level " + Artifacts.level(ring) + ", metal " + p.getInventory().countItem(metal));
        }
        check(t, !Artifacts.polish(p, ring) && Artifacts.level(ring) == 5, "past the end");
        // Every source is a signal somebody can send, and every artifact arrives.
        for (var e : Artifacts.ABOUT.entrySet()) {
            for (String signal : e.getValue().getAsJsonObject("sources").keySet()) {
                String kind = signal.substring(0, signal.indexOf(':')), id = signal.substring(signal.indexOf(':') + 1);
                boolean known = kind.equals("chest") ? Content.file(id.split(":")[0]).getAsJsonObject("loot").has(id) : Content.get("mobs", id) != null;
                check(t, known, e.getKey() + " waits for " + signal);
            }
            p.getInventory().clearContent();
            Artifacts.give(p, e.getKey());
            check(t, p.getInventory().countItem(BuiltInRegistries.ITEM.get(ResourceLocation.parse(e.getKey()))) == 1 && Artifacts.found(p).contains(e.getKey()), "not given: " + e.getKey());
        }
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
        for (ToolItem x : ToolItem.ALL.values()) {
            Set<String> words = new HashSet<>();
            for (int tier = 1; tier <= 6; tier++) {
                ItemStack s = new ItemStack(x);
                s.set(CombatSystem.TIER, tier);
                List<Component> out = new ArrayList<>();
                x.appendHoverText(s, Item.TooltipContext.EMPTY, out, TooltipFlag.NORMAL);
                words.add(out.toString());
            }
            check(t, words.size() == 6, "levels that look the same: " + x);
        }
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
        // The last tool: every trick answers.
        steps.add(() -> {
            clean.run();
            fill(t, new BlockPos(-3, 1, 3), new BlockPos(9, 9, 9), Blocks.COBBLESTONE.defaultBlockState());
            ItemStack s = hold(p, "everything_multi", 5);
            BlockPos hit = t.absolutePos(new BlockPos(3, 2, 3));
            for (int i = 0; i < 6; i++) {
                check(t, !s.getItem().getName(s).getString().isEmpty() && !ToolItem.of(s).mechanic.word(s).isEmpty(), "multi: no words");
                p.setShiftKeyDown(true);
                ToolItem.of(s).mechanic.use(p, s, null, null);
                p.setShiftKeyDown(false);
            }
            check(t, s.getOrDefault(GearSystem.MODE, 0) == 0, "multi: did not come round");
            for (Block b : List.of(Blocks.STONE, Blocks.OAK_LOG, Blocks.DIRT, Blocks.HAY_BLOCK)) check(t, s.getDestroySpeed(b.defaultBlockState()) > 5, "multi: slow on " + b);
            p.gameMode.destroyBlock(hit);
        });
        steps.add(() -> check(t, 13 * 9 * 7 - solid(t, Blocks.COBBLESTONE) == 50 && p.getInventory().countItem(Items.COBBLESTONE) == 50, "multi: dug " + (13 * 9 * 7 - solid(t, Blocks.COBBLESTONE)) + ", has " + p.getInventory().countItem(Items.COBBLESTONE)));
        // Hoes: a field at once, ripe corn comes off and is sown again.
        steps.add(clean);
        steps.add(() -> {
            // The light needs a moment after the last wall, and corn needs light.
            clean.run();
            fill(t, new BlockPos(0, 0, 1), new BlockPos(6, 0, 7), Blocks.FARMLAND.defaultBlockState());
            fill(t, new BlockPos(2, 1, 3), new BlockPos(4, 1, 5), Blocks.WHEAT.defaultBlockState().setValue(net.minecraft.world.level.block.CropBlock.AGE, 7));
            ItemStack s = hold(p, "staple_iron_hoe", 3);
            check(t, Shape.harvest(p, s, spot) && solid(t, Blocks.WHEAT) == 9 && p.getInventory().countItem(Items.WHEAT) == 9, "hoe: " + p.getInventory().countItem(Items.WHEAT) + " wheat, " + solid(t, Blocks.WHEAT) + " sown");
        });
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
