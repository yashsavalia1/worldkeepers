package dev.worldkeepers.test;

import dev.worldkeepers.mob.Dummy;
import dev.worldkeepers.mob.Road;
import dev.worldkeepers.story.Beginning;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.function.BiConsumer;

/** From the first door to the first boss. The bodies stand in the packages of what they test. */
public final class BeginningTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE, batch = "beginning1")
    public void order(GameTestHelper t) {
        Beginning.order(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "beginning2")
    public void backwards(GameTestHelper t) {
        Beginning.backwards(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "beginning3")
    public void oldSaves(GameTestHelper t) {
        Beginning.old(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "beginning4")
    public void two(GameTestHelper t) {
        Beginning.two(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "beginning_owner")
    public void owner(GameTestHelper t) {
        Beginning.owner(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "beginning_full")
    public void full(GameTestHelper t) {
        Beginning.full(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "beginning_later")
    public void later(GameTestHelper t) {
        Beginning.later(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "beginning_targets")
    public void targets(GameTestHelper t) {
        Beginning.targets(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "beginning_light")
    public void light(GameTestHelper t) {
        Beginning.light(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200, batch = "beginning5")
    public void wild(GameTestHelper t) {
        there(t, Road::wild);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200, batch = "beginning6")
    public void kinder(GameTestHelper t) {
        there(t, Road::kinder);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "beginning_arrive")
    public void arrive(GameTestHelper t) {
        Road.arrive(t, t.makeMockServerPlayerInLevel());
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 4100, batch = "beginning_room")
    public void room(GameTestHelper t) {
        Road.room(t, t.makeMockServerPlayerInLevel());
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "beginning_barrel")
    public void barrel(GameTestHelper t) {
        Road.barrel(t, t.makeMockServerPlayerInLevel());
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "beginning_tidy")
    public void tidy(GameTestHelper t) {
        Road.tidy(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200, batch = "beginning7")
    public void pony(GameTestHelper t) {
        there(t, Road::pony);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "beginning_pages")
    public void pages(GameTestHelper t) {
        Beginning.pages(t);
    }

    /** Test servers tick only the chunk somebody stands in. Waits until everything around the player runs. */
    private static void there(GameTestHelper t, BiConsumer<GameTestHelper, ServerPlayer> act) {
        ServerPlayer p = Dummy.join(t.getLevel(), "road" + t.getLevel().random.nextInt(10000));
        Vec3 at = Vec3.atBottomCenterOf(t.absolutePos(new BlockPos(6, 2, 6)));
        p.teleportTo(at.x, at.y, at.z);
        var chunks = t.getLevel().getChunkSource();
        chunks.setViewDistance(5);
        chunks.setSimulationDistance(5);
        t.onEachTick(() -> {
            if (!p.isRemoved() && !p.hasDisconnected()) chunks.move(p);
        });
        t.getLevel().getServer().execute(() -> dev.worldkeepers.core.Sched.in(1100, () -> p.server.getPlayerList().remove(p)));
        t.startSequence().thenWaitUntil(() -> {
            java.util.concurrent.locks.LockSupport.parkNanos(10_000_000);
            t.assertTrue(BlockPos.betweenClosedStream(p.blockPosition().offset(-24, 0, -24), p.blockPosition().offset(24, 0, 24)).allMatch(t.getLevel()::isPositionEntityTicking), "still loading");
        }).thenExecute(() -> act.accept(t, p));
    }
}
