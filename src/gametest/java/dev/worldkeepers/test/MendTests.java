package dev.worldkeepers.test;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.world.Check;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Supplier;

/** Buildings repaired after a world was made. */
public final class MendTests implements FabricGameTest {
    private static void none(GameTestHelper t, List<String> wrong) {
        wrong.forEach(w -> Worldkeepers.LOG.error("GAME TESTS repairs: {}", w));
        if (!wrong.isEmpty()) t.fail(wrong.size() + " wrong: " + wrong.subList(0, Math.min(8, wrong.size())));
        t.succeed();
    }

    private static BlockPos middle(GameTestHelper t, int x, int y) {
        BlockPos p = t.absolutePos(new BlockPos(x, 0, 0));
        return new BlockPos((p.getX() >> 4 << 4) + 8, y, (p.getZ() >> 4 << 4) + 8);
    }

    /** Once these chunks and their animals are there. */
    private static void at(GameTestHelper t, BlockPos at, int around, Callable<List<String>> test) {
        ServerLevel level = t.getLevel();
        List<ChunkPos> forced = ChunkPos.rangeClosed(new ChunkPos(at), around).toList(), all = ChunkPos.rangeClosed(new ChunkPos(at), around + 1).toList();
        forced.forEach(c -> level.setChunkForced(c.x, c.z, true));
        boolean[] done = {false};
        t.onEachTick(() -> {
            if (done[0]) return;
            java.util.concurrent.locks.LockSupport.parkNanos(2_000_000); // as below: the land is loaded beside the ticks
            if (!all.stream().allMatch(c -> level.areEntitiesLoaded(c.toLong()))) return;
            done[0] = true;
            List<String> wrong;
            try {
                wrong = test.call();
            } catch (Exception e) {
                Worldkeepers.LOG.error("GAME TESTS repairs", e);
                wrong = List.of(e.toString());
            }
            forced.forEach(c -> level.setChunkForced(c.x, c.z, false));
            none(t, wrong);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200)
    public void rules(GameTestHelper t) {
        BlockPos at = middle(t, 1600, 100);
        at(t, at, 0, () -> {
            ServerPlayer p = t.makeMockServerPlayerInLevel();
            List<String> wrong = Check.mend(t.getLevel(), at, p);
            p.server.getPlayerList().remove(p);
            return wrong;
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200)
    public void stuck(GameTestHelper t) {
        BlockPos at = middle(t, 2400, 100);
        at(t, at, 0, () -> {
            ServerPlayer p = t.makeMockServerPlayerInLevel();
            List<String> wrong = Check.stuck(t.getLevel(), at, p);
            p.server.getPlayerList().remove(p);
            return wrong;
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600)
    public void wild(GameTestHelper t) throws IOException {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        BlockPos at = t.absolutePos(new BlockPos(3, 40, 3));
        p.moveTo(at.getX(), at.getY() + 20, at.getZ());
        Supplier<List<String>> look = Check.wild(t.getLevel(), at);
        t.onEachTick(() -> { // may come twice in a tick, so also once more after the end
            java.util.concurrent.locks.LockSupport.parkNanos(5_000_000); // these ticks run without a pause, the search is done beside them
            List<String> wrong = p.isRemoved() ? null : look.get();
            if (wrong == null) return;
            p.server.getPlayerList().remove(p);
            none(t, wrong);
        });
    }
}
