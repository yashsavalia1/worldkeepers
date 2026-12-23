package dev.worldkeepers.test;

import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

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
}
