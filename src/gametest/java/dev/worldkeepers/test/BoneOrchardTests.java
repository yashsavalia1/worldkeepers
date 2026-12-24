package dev.worldkeepers.test;

import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import dev.worldkeepers.mob.MobSystem;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.LockSupport;

/** The two long scenes of the Bone Orchard with a player who does nothing: they end by themselves, on safe ground, and leave nobody behind. */
public final class BoneOrchardTests implements FabricGameTest {
    private static final String NS = "bone_orchard";
    private static final Set<String> HEARD = ConcurrentHashMap.newKeySet();

    static {
        Hooks.onSignal((p, id, n) -> HEARD.add(p.getScoreboardName() + " " + id));
    }

    private static ServerPlayer guest(GameTestHelper t, String point) {
        HEARD.clear();
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        ServerLevel level = EmptyThroneTests.open(p.server, NS);
        // The test server leaves both at 0, so only the chunk a player stands in would tick. 5 is the lowest a client offers.
        level.getChunkSource().setViewDistance(5);
        level.getChunkSource().setSimulationDistance(5);
        BlockPos at = WorldSystem.find(p.server, NS + ":" + point);
        t.assertTrue(at != null, "no point " + point);
        p.teleportTo(level, at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        p.getAbilities().invulnerable = false;
        return p;
    }

    /** Runs act once the ground is there. A test player sends no packets, so chunks have to be told where it is, and this server ticks faster than ground grows. */
    private static void ready(GameTestHelper t, ServerPlayer p, Runnable act, BlockPos... also) {
        boolean[] on = {false};
        t.onEachTick(() -> {
            if (p.hasDisconnected() || p.isRemoved()) return;
            LockSupport.parkNanos(4_000_000);
            p.serverLevel().getChunkSource().move(p);
            if (on[0] || !p.serverLevel().isPositionEntityTicking(p.blockPosition()) || !Arrays.stream(also).allMatch(p.serverLevel()::isPositionEntityTicking)) return;
            on[0] = true;
            act.run();
        });
    }

    private static int actors(ServerLevel level) {
        int n = 0;
        for (var e : level.getAllEntities()) if (e instanceof WkMob && e.getTags().contains("bone_memory")) n++;
        return n;
    }

    private static boolean heard(ServerPlayer p, String signal) {
        return HEARD.contains(p.getScoreboardName() + " " + NS + ":" + signal);
    }

    private static double off(ServerPlayer p, String point) {
        return p.position().distanceTo(Vec3.atBottomCenterOf(WorldSystem.find(p.server, NS + ":" + point)));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "bone_walk", timeoutTicks = 20000)
    public void wholeWalk(GameTestHelper t) {
        ServerPlayer p = guest(t, "mulch_bell");
        ServerLevel level = p.serverLevel();
        ready(t, p, () -> {
            Facts.set(p.server, NS + ":stage_mulch", "4");
            Hooks.USES.get(NS + ":walk_bell").use(p, level, p.blockPosition(), ItemStack.EMPTY);
            t.assertTrue(!Keeper.of(p).tag().getBoolean("mulch_ride"), "he gets up with his eyes shut");
            Facts.set(p.server, NS + ":stage_mulch", "5");
            Hooks.USES.get(NS + ":walk_bell").use(p, level, p.blockPosition(), ItemStack.EMPTY);
            t.runAfterDelay(200, () -> {
                t.assertTrue(p.getVehicle() instanceof WkMob m && m.contentId().equals(NS + ":mulch_walking"), "nobody on the shoulder: " + p.getVehicle());
                t.assertTrue(p.getY() > 160, "the shoulder is at " + p.getY());
                t.assertTrue(heard(p, "mulch_up"), "the story does not know that he is up");
            });
        });
        t.succeedWhen(() -> {
            t.assertTrue(heard(p, "mulch_walked"), "still walking, at " + p.position());
            t.assertTrue(!p.isPassenger() && off(p, "mulch_crown") < 12, "put down at " + p.position());
            t.assertTrue(p.isAlive() && p.getHealth() == p.getMaxHealth(), "the ride hurt");
            t.assertValueEqual(actors(level), 0, "giants left behind");
            EmptyThroneTests.close(level);
        });
    }

    /** Leaving half way up, as logging out does. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "bone_leave", timeoutTicks = 6000)
    public void leaveOnTheWay(GameTestHelper t) {
        ServerPlayer p = guest(t, "mulch_bell");
        ServerLevel level = p.serverLevel();
        Facts.set(p.server, NS + ":stage_mulch", "5");
        ready(t, p, () -> {
            Hooks.USES.get(NS + ":walk_bell").use(p, level, p.blockPosition(), ItemStack.EMPTY);
            t.runAfterDelay(170, () -> {
                t.assertTrue(p.isPassenger(), "not on him yet");
                p.server.getPlayerList().remove(p);
            });
            t.runAfterDelay(230, () -> {
                t.assertValueEqual(actors(level), 0, "giants left behind");
                EmptyThroneTests.close(level);
                t.succeed();
            });
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "bone_alley", timeoutTicks = 9000)
    public void fiveBalls(GameTestHelper t) {
        ServerPlayer p = guest(t, "alley_throw");
        ServerLevel level = p.serverLevel();
        Vec3 d = Vec3.atBottomCenterOf(WorldSystem.find(p.server, NS + ":alley_back")).subtract(p.position());
        p.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        ready(t, p, () -> {
            Hooks.USES.get(NS + ":skittle_bell").use(p, level, p.blockPosition(), ItemStack.EMPTY);
            t.runAfterDelay(20, () -> t.assertTrue(actors(level) >= 11, "ten pins and a ball, and there are " + actors(level)));
        }, IntStream.range(0, 10).mapToObj(i -> WorldSystem.find(p.server, NS + ":alley_pin" + i)).toArray(BlockPos[]::new));
        t.succeedWhen(() -> {
            double best = Keeper.of(p).sub("records").getDouble(NS + ":skittles");
            t.assertTrue(best >= 20, "straight down the middle five times gives " + best);
            t.assertValueEqual(actors(level), 0, "pins left standing");
            EmptyThroneTests.close(level);
        });
    }

    private static void use(ServerPlayer p, String use, BlockPos at) {
        Hooks.USES.get(NS + ":" + use).use(p, p.serverLevel(), at, p.getMainHandItem());
    }

    private static ItemStack stack(String item) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(item)));
    }

    /** With a sword in the hand, as everybody walks about: the bell leaves the sword alone, and a bed finds the bone in the bag. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "bone_hands", timeoutTicks = 2000)
    public void swordInHand(GameTestHelper t) {
        ServerPlayer p = guest(t, "bed_pippin");
        p.setGameMode(GameType.SURVIVAL);
        BlockPos by = WorldSystem.find(p.server, NS + ":bed_pippin"), bed = BlockPos.findClosestMatch(by, 6, 2, b -> BuiltInRegistries.BLOCK.getKey(p.serverLevel().getBlockState(b).getBlock()).toString().equals(NS + ":bone_bed")).orElseThrow();
        BlockPos own = bed.offset(bed.subtract(by).multiply(2));
        ready(t, p, () -> {
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
            use(p, "lead_bell", p.blockPosition());
            t.assertTrue(!p.getCooldowns().isOnCooldown(Items.DIAMOND_SWORD), "the bell takes the sword away");
            use(p, "bed", bed);
            t.assertTrue(!heard(p, "planted_pippin"), "planted without a bone");
            t.assertTrue(CombatSystem.ANSWERS.containsAll(List.of(NS + ":lead_bell_block", NS + ":walk_bell", NS + ":skittle_bell", NS + ":bone_bed")), "bells and beds are deaf to a weapon");
            p.getInventory().setItem(20, new ItemStack(Items.BONE));
            use(p, "bed", own);
            t.assertTrue(heard(p, "planted_small") && !heard(p, "planted_pippin") && p.getInventory().getItem(20).isEmpty(), "a bed eight blocks from Pippin's is not one's own");
            p.getInventory().setItem(20, stack(NS + ":jawbone"));
            AttackBlockCallback.EVENT.invoker().interact(p, p.serverLevel(), InteractionHand.MAIN_HAND, bed, Direction.UP);
            t.assertTrue(heard(p, "planted_pippin") && p.getInventory().getItem(20).isEmpty(), "the jawbone stays in the bag");
            t.assertTrue(p.getMainHandItem().is(Items.DIAMOND_SWORD) && p.getMainHandItem().getCount() == 1, "the sword got planted");
            EmptyThroneTests.close(p.serverLevel());
            t.succeed();
        });
    }

    private static void show(ServerPlayer p, String giant) {
        try {
            var begin = Class.forName("dev.worldkeepers.worlds.BoneOrchard").getDeclaredMethod("begin", MinecraftServer.class, String.class, int.class, List.class, List.class);
            begin.setAccessible(true);
            begin.invoke(null, p.server, giant, 1, List.of(p), List.of());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Whoever leaves a memory by a return stone is not fetched back to the bed. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "bone_away", timeoutTicks = 6000)
    public void calledAway(GameTestHelper t) {
        ServerPlayer p = guest(t, "bed_pippin");
        p.setGameMode(GameType.SURVIVAL);
        BlockPos far = WorldSystem.find(p.server, NS + ":heel");
        int[] at = {0};
        ready(t, p, () -> show(p, "pippin"));
        t.onEachTick(() -> {
            if (at[0] == 0 && off(p, "kitchen_in") < 8) at[0] = 1;
            else if (at[0] > 0) at[0]++;
            if (at[0] == 100) p.teleportTo(p.serverLevel(), far.getX() + .5, far.getY(), far.getZ() + .5, 0, 0);
            if (at[0] < 1100) return;
            t.assertTrue(off(p, "heel") < 4, "fetched to " + p.position());
            EmptyThroneTests.close(p.serverLevel());
            t.succeed();
        });
    }

    /** The market lasts 78 seconds, the fight in it as long as it takes. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "bone_unnamed", timeoutTicks = 9000)
    public void fightInTheMarket(GameTestHelper t) {
        ServerPlayer p = guest(t, "bed_winnow");
        p.setGameMode(GameType.SURVIVAL);
        p.getAbilities().invulnerable = true;
        ServerLevel level = p.serverLevel();
        BlockPos home = WorldSystem.locate(p.server, "boss:" + NS + ":unnamed").pos();
        int[] at = {0};
        ready(t, p, () -> show(p, "winnow"));
        t.onEachTick(() -> {
            if (at[0] == 0 && off(p, "market_in") < 8) at[0] = 1;
            else if (at[0] > 0) at[0]++;
            if (at[0] < 60) return;
            WkMob foe = MobSystem.find(level, NS + ":unnamed");
            if (at[0] < 2400) {
                if (at[0] % 20 == 0) p.teleportTo(level, home.getX() + 5.5, home.getY(), home.getZ() + .5, 90, 0);
                if (at[0] % 200 == 80) {
                    MobSystem.wake(p, NS + ":unnamed");  // a test player always counts as creative, no boss wakes for that
                    if (foe != null) foe.hurt(level.damageSources().playerAttack(p), 1);
                }
                if (at[0] == 2300) t.assertTrue(foe != null && !foe.resting() && p.blockPosition().closerThan(home, 30), "no fight any more, at " + p.position() + ", " + foe);
            } else if (at[0] == 2400) foe.kill();
            else if (off(p, "bed_winnow") < 4) {
                EmptyThroneTests.close(level);
                t.succeed();
            }
        });
    }

    /** Nobody stands about: a whole winter and no care, and the giants are up in time. Three kinds of care take a third off. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "bone_growth")
    public void growsInTime(GameTestHelper t) {
        ServerPlayer p = guest(t, "bed_marl");
        MinecraftServer server = p.server;
        try {
            Class<?> orchard = Class.forName("dev.worldkeepers.worlds.BoneOrchard"), gardens = Class.forName(orchard.getName() + "$Garden"), plot = Class.forName(orchard.getName() + "$Bed");
            var grow = orchard.getDeclaredMethod("grow", MinecraftServer.class);
            var of = gardens.getDeclaredMethod("of", MinecraftServer.class);
            var fresh = plot.getDeclaredConstructor();
            var clock = gardens.getDeclaredField("clock");
            var beds = gardens.getDeclaredField("beds");
            var stage = plot.getDeclaredField("stage");
            var care = plot.getDeclaredField("care");
            for (var o : List.of(grow, of, fresh, clock, beds, stage, care)) o.setAccessible(true);
            Object garden = of.invoke(null, server);
            @SuppressWarnings("unchecked") Map<String, Object> all = (Map<String, Object>) beds.get(garden);
            Map<String, Object> before = new TreeMap<>(all);
            long then = clock.getLong(garden);
            for (var limit : Map.of("bellwether", 480, "marl", 600).entrySet()) {
                int[] took = new int[2];
                for (int cared = 0; cared < 2; cared++) {
                    Object bed = fresh.newInstance();
                    stage.setInt(bed, 0);
                    all.clear();
                    all.put(limit.getKey(), bed);
                    clock.setLong(garden, 1799);
                    String told = Hooks.STEPS.get(NS + ":" + (limit.getKey().equals("marl") ? "anniversary evening" : "still_walking eyes")).apply(p);
                    t.assertTrue(told.startsWith("(About ") && told.contains(" minutes. Faster: watering can, ") && told.length() < 150, "the tracker says nothing of use: " + told);
                    while (stage.getInt(bed) < 3 && took[cared] < 2000) {
                        if (cared == 1) {
                            @SuppressWarnings("unchecked") Set<String> had = (Set<String>) care.get(bed);
                            had.addAll(List.of("water", "feeding", "company"));
                        }
                        grow.invoke(null, server);
                        took[cared]++;
                    }
                }
                t.assertTrue(took[0] <= limit.getValue() && took[1] < took[0] * .7, limit.getKey() + " takes " + took[0] + " s without care and " + took[1] + " s with it");
                Facts.set(server, NS + ":stage_" + limit.getKey(), null);
            }
            all.clear();
            all.putAll(before);
            clock.setLong(garden, then);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        EmptyThroneTests.close(p.serverLevel());
        t.succeed();
    }

    /** Every step that names a place has one, a sleeping giant wakes for company, and whoever hunts boars for Vetch meets one. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "bone_guide", timeoutTicks = 3000)
    public void guided(GameTestHelper t) {
        ServerPlayer p = guest(t, "bed_winnow");
        List<String> lost = new ArrayList<>();
        for (var q : Content.objects(Content.file(NS), "quests")) for (var s : Content.objects(q, "steps")) {
            String pin = Content.str(s, "pin", ""), goal = Content.str(s, "goal", "");
            if (pin.isEmpty() && goal.startsWith("signal:")) {
                if (!Content.str(q, "id", "").endsWith("own_bone")) lost.add(Content.str(q, "id", "") + " " + Content.str(s, "id", "") + " has no marker");
            } else if (!pin.isEmpty() && WorldSystem.locate(p.server, pin) == null) lost.add(Content.str(q, "id", "") + " " + Content.str(s, "id", "") + " leads to nowhere: " + pin);
        }
        t.assertValueEqual(lost, List.of(), "steps without a way");
        boolean[] on = {false};
        var states = Facts.questState;
        ready(t, p, () -> {
            try {
                var sit = Class.forName("dev.worldkeepers.worlds.BoneOrchard").getDeclaredMethod("sit", ServerPlayer.class);
                sit.setAccessible(true);
                p.setPose(net.minecraft.world.entity.Pose.CROUCHING);
                for (int i = 0; i < 120; i++) sit.invoke(null, p);
                p.setPose(net.minecraft.world.entity.Pose.STANDING);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
            t.assertTrue(heard(p, "tended_winnow"), "six seconds beside Winnow count for nothing");
            // The quest opens late in the story, so only its state is put in place.
            Facts.questState = (who, id) -> id.equals(NS + ":own_bone") ? "step:hunt" : states.apply(who, id);
            WorldSystem.warp(p, NS + ":bellwether_at");
            on[0] = true;
        });
        t.succeedWhen(() -> {
            t.assertTrue(on[0], "not at the bed yet");
            boolean boar;
            try {
                var field = Class.forName("dev.worldkeepers.worlds.BoneOrchardExtra").getDeclaredField("BOARS");
                field.setAccessible(true);
                boar = ((Map<?, ?>) field.get(null)).get(p.getUUID()) instanceof WkMob m && m.isAlive() && m.distanceTo(p) < 40;
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
            t.assertTrue(boar, "no boar on the Furrow at " + p.position());
            Facts.questState = states;
            EmptyThroneTests.close(p.serverLevel());
        });
    }

    /** Every cell people can walk to from here that ends over a deep fall. */
    private static List<String> falls(ServerLevel level, BlockPos from, int low) {
        Predicate<BlockPos> free = b -> level.getBlockState(b).getCollisionShape(level, b).isEmpty();
        Deque<BlockPos> todo = new ArrayDeque<>(List.of(from));
        Set<BlockPos> seen = new HashSet<>(todo);
        List<String> falls = new ArrayList<>();
        while (!todo.isEmpty() && seen.size() < 9000) {
            BlockPos b = todo.poll();
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos n = b.relative(d);
                if (!free.test(n) || !free.test(n.above())) {
                    if (free.test(n.above()) && free.test(n.above(2)) && free.test(b.above(2)) && level.getBlockState(n).getCollisionShape(level, n).max(Direction.Axis.Y) <= 1 && seen.add(n.above())) todo.add(n.above());
                    continue;
                }
                int deep = 0;
                while (deep < 8 && free.test(n.below(deep + 1))) deep++;
                if (deep == 8) falls.add(b.toShortString() + " on " + level.getBlockState(b.below()).getBlock().getName().getString());
                else if (deep < 4 && n.getY() - deep >= low && seen.add(n.below(deep))) todo.add(n.below(deep));
            }
        }
        return falls;
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "bone_edges", timeoutTicks = 3000)
    public void nobodyFalls(GameTestHelper t) {
        ServerPlayer p = guest(t, "square_in");
        ServerLevel level = p.serverLevel();
        int[] at = {0};
        ready(t, p, () -> {
            t.assertValueEqual(falls(level, p.blockPosition(), 0), List.of(), "open edges of the last square");
            WorldSystem.warp(p, NS + ":nursery");
            at[0] = 1;
        });
        t.succeedWhen(() -> {
            t.assertTrue(at[0] == 1 && p.getY() < 120 && level.isPositionEntityTicking(p.blockPosition()), "not in the garden yet");
            t.assertValueEqual(falls(level, p.blockPosition(), p.blockPosition().getY() - 3), List.of(), "open edges of the palm where everybody arrives");
            EmptyThroneTests.close(level);
        });
    }
}
