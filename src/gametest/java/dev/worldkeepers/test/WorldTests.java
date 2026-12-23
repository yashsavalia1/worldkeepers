package dev.worldkeepers.test;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.world.Check;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.horse.Horse;

import java.util.List;
import java.util.function.BooleanSupplier;

public final class WorldTests implements FabricGameTest {
    private static void none(GameTestHelper t, List<String> wrong) {
        if (!wrong.isEmpty()) t.fail(wrong.size() + " wrong: " + wrong.subList(0, Math.min(8, wrong.size())));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void plans(GameTestHelper t) {
        // Processor time of this thread: the clock on the wall also counts whatever else the computer does.
        var clock = java.lang.management.ManagementFactory.getThreadMXBean();
        long start = clock.getCurrentThreadCpuTime(), wall = System.nanoTime();
        none(t, Check.plans(10000));
        long ms = (clock.getCurrentThreadCpuTime() - start) / 1000000;
        Worldkeepers.LOG.info("GAME TESTS plans: {} ms, {} on the wall", ms, (System.nanoTime() - wall) / 1000000);
        t.assertTrue(ms < 60000, "too slow: " + ms);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void kinds(GameTestHelper t) {
        StringBuilder times = new StringBuilder();
        none(t, Check.kinds(t.getLevel(), times));
        Worldkeepers.LOG.info("GAME TESTS per chunk: {}", times);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void giant(GameTestHelper t) {
        StringBuilder times = new StringBuilder();
        none(t, Check.giant(times));
        Worldkeepers.LOG.info("GAME TESTS 400 x 250 x 400: {}", times);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void building(GameTestHelper t) {
        none(t, Check.building(t.getLevel(), t.absolutePos(new BlockPos(4, 3, 4))));
        t.succeed();
    }

    /** The test server has no other dimensions, so this one flies high, hides in rock and brings a horse. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 24000)
    public void warps(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        BlockPos sky = t.absolutePos(new BlockPos(400, 150, 0)), rock = t.absolutePos(new BlockPos(800, -2, 0));
        WorldSystem.warp(p, level, sky);
        t.runAfterDelay(20000, () -> Worldkeepers.LOG.error("GAME TESTS warps: still at {} going to {} or {}, alive {} removed {} gone {} riding {}", p.position(), sky, rock, p.isAlive(), p.isRemoved(), p.hasDisconnected(), p.getVehicle()));
        t.runAfterDelay(1, () -> until(t, () -> p.blockPosition().closerThan(sky, 12), () -> {
            lands(t, p);
            Horse horse = EntityType.HORSE.create(level);
            horse.setTamed(true); // a wild one would throw its rider
            horse.moveTo(p.position());
            level.addFreshEntity(horse);
            p.startRiding(horse, true);
            WorldSystem.warp(p, level, rock);
            until(t, () -> p.blockPosition().closerThan(rock, 24), () -> {
                t.assertTrue(p.getVehicle() instanceof Horse, "the horse stayed behind");
                lands(t, p.getVehicle());
                p.getVehicle().discard();
                p.server.getPlayerList().remove(p);
                t.succeed();
            });
        }));
    }

    private static void lands(GameTestHelper t, Entity e) {
        BlockPos at = e.blockPosition();
        t.assertTrue(!e.level().getBlockState(at.below()).isAir() && e.level().noCollision(e, e.getBoundingBox().deflate(.01)), "bad landing at " + at + " on " + e.level().getBlockState(at.below()));
    }

    private static void until(GameTestHelper t, BooleanSupplier when, Runnable then) {
        if (when.getAsBoolean()) then.run();
        else t.runAfterDelay(2, () -> until(t, when, then));
    }
}
