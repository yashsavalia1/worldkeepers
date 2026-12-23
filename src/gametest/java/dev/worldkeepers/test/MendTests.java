package dev.worldkeepers.test;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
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
            if (done[0] || !all.stream().allMatch(c -> level.areEntitiesLoaded(c.toLong()))) return;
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

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 2400)
    public void city(GameTestHelper t) {
        BlockPos at = middle(t, 3200, 100);
        at(t, at, 4, () -> {
            StringBuilder says = new StringBuilder();
            List<String> wrong = Check.city(t.getLevel(), at, MendTests.class.getResourceAsStream("/former/city.wkb"), says);
            Worldkeepers.LOG.info("GAME TESTS city repaired: {}", says);
            return wrong;
        });
    }

    /** The rails over the shaft of the Court of Roads arrive in a world of 0.2.4. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 2400)
    public void rails(GameTestHelper t) {
        BlockPos at = middle(t, 4000, 100);
        at(t, at, 4, () -> {
            StringBuilder says = new StringBuilder();
            int[] seen = {0, 0, 0};
            List<String> wrong = Check.repaired(t.getLevel(), at, "empty_throne:court_roads", MendTests.class.getResourceAsStream("/former/court_roads.wkb"), says, seen);
            Worldkeepers.LOG.info("GAME TESTS rails repaired: {}", says);
            if (seen[0] < 100) wrong.add("the old court has rails already: " + says);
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
            List<String> wrong = p.isRemoved() ? null : look.get();
            if (wrong == null) return;
            p.server.getPlayerList().remove(p);
            none(t, wrong);
        });
    }

    private static long lamps(ServerLevel l, List<BlockPos> at, String which) {
        var lamp = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("buried_sun:" + which));
        return at.stream().filter(b -> l.getBlockState(b).is(lamp)).count();
    }

    /** Until 0.2.2 the free ending of the Buried Sun put out all lamps of its city. Those worlds get them back. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 6000, batch = "mend_stoke")
    public void theLampsOfStokeComeBack(GameTestHelper t) throws ReflectiveOperationException {
        var s = t.getLevel().getServer();
        ServerLevel l = EmptyThroneTests.open(s, "buried_sun");
        BlockPos at = dev.worldkeepers.world.WorldSystem.find(s, "npc:buried_sun:oda");
        List<ChunkPos> near = ChunkPos.rangeClosed(new ChunkPos(at), 3).toList();
        Class<?> plans = Class.forName("dev.worldkeepers.world.Plan");
        var of = plans.getDeclaredMethod("of", net.minecraft.world.level.Level.class);
        var on = plans.getDeclaredField("on");
        var layer = Class.forName("dev.worldkeepers.world.Changes").getDeclaredMethod("layer", net.minecraft.server.MinecraftServer.class, String.class, String.class, String.class);
        for (var a : List.of(of, on, layer)) a.setAccessible(true);
        near.forEach(c -> l.setChunkForced(c.x, c.z, true));
        ServerPlayer p = dev.worldkeepers.mob.Dummy.join(l, "Lampe");   // land only changes while somebody is in that world, and at once where nobody looks
        p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
        p.teleportTo(l, at.getX(), at.getY() + 500, at.getZ(), 0, 0);
        String was = Facts.get(s, "buried_sun:resolution");
        List<BlockPos> lamps = new java.util.ArrayList<>();
        t.startSequence().thenWaitUntil(() -> {
            java.util.concurrent.locks.LockSupport.parkNanos(5_000_000);
            near.forEach(c -> t.assertTrue(l.isPositionEntityTicking(c.getMiddleBlockPosition(0)), "still loading"));
        }).thenIdle(20).thenExecute(() -> {
            for (BlockPos b : BlockPos.betweenClosed(at.offset(-40, -30, -40), at.offset(40, 40, 40))) lamps.add(b.immutable());
            lamps.removeIf(b -> lamps(l, List.of(b), "stoke_lantern") == 0);
            t.assertTrue(!lamps.isEmpty(), "no lamp near Oda");
            try {
                // a world of 0.2.2 that has chosen: its layers, and the ten changes that version had
                layer.invoke(null, s, "buried_sun:stoke", "swap", "{\"buried_sun:warm_window\":\"buried_sun:dark_window\",\"buried_sun:cold_window\":\"buried_sun:dark_window\",\"buried_sun:stoke_lantern\":\"buried_sun:dead_lantern\"}");
                layer.invoke(null, s, "buried_sun:stoke", "put", "buried_sun:stoke_free");
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }).thenWaitUntil(() -> t.assertTrue(lamps(l, lamps, "stoke_lantern") == 0 && lamps(l, lamps, "dead_lantern") > 0, "the old ending has not put the lamps out")).thenIdle(100).thenExecute(() -> {
            try {
                @SuppressWarnings("unchecked") var known = (java.util.Set<String>) on.get(of.invoke(null, s.overworld()));
                int i = 0;
                for (var c : Content.objects(Content.file("buried_sun"), "changes")) if (i++ < 10 && Content.obj(c, "when").toString().contains("\"free\"")) known.add("buried_sun#" + (i - 1));
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
            t.assertTrue(lamps(l, lamps, "stoke_lantern") == 0, "lit again by themselves");
            Facts.set(s, "buried_sun:resolution", "free");
        }).thenWaitUntil(() -> t.assertTrue(lamps(l, lamps, "dead_lantern") == 0 && lamps(l, lamps, "stoke_lantern") > 0, lamps(l, lamps, "dead_lantern") + " of " + lamps.size() + " lamps are still out")).thenExecute(() -> {
            dev.worldkeepers.Worldkeepers.LOG.info("lamps of Stoke: {} lit, all put out, {} lit again", lamps.size(), lamps(l, lamps, "stoke_lantern"));
            Facts.set(s, "buried_sun:resolution", was.equals(Facts.UNKNOWN) ? null : was);
            near.forEach(c -> l.setChunkForced(c.x, c.z, false));
            EmptyThroneTests.close(l);
        }).thenSucceed();
    }
}
