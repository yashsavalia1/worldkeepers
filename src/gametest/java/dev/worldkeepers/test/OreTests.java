package dev.worldkeepers.test;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.*;

/**
 * Measures where the ores lie on real, fresh land. Run: ores=Ore="WK_LAND=1 WK_ORES=museum,workshop", then python3 dev/ores.py build/far/ores.log.
 * One line for each patch (ORES-P) and for each chunk with all its ores (ORES-C).
 */
public final class OreTests implements FabricGameTest {
    private static final int HALF = 2, REACH = 640, STEP = 32;

    @GameTest(template = EMPTY_STRUCTURE, batch = "ores", timeoutTicks = 10_000_000)
    public void measure(GameTestHelper t) {
        String want = System.getenv("WK_ORES");
        if (want == null || System.getenv("WK_LAND") == null) {
            t.succeed();
            return;
        }
        var s = t.getLevel().getServer();
        for (String ns : want.split(",")) {
            ServerLevel l = Worldkeepers.level(s, ns);
            if (l == null) l = EmptyThroneTests.open(s, ns);
            l.noSave = true;
            world(l, ns);
        }
        t.succeed();
    }

    private static int ground(ServerLevel l, int x, int z) {
        return l.getChunkSource().getGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, l, l.getChunkSource().randomState()) - 1;
    }

    private static String zone(ServerLevel l, int x, int y, int z) {
        JsonObject o = WorldSystem.zone(l, new BlockPos(x, y, z));
        return o == null ? "-" : Content.str(o, "id", "-");
    }

    private static void world(ServerLevel l, String ns) {
        Set<String> raws = new HashSet<>();
        for (JsonObject r : Content.objects(Design.world(ns), "raws")) if (Content.str(r, "kind", "").equals("ore")) raws.add(Content.str(r, "id", ""));
        Set<Block> ores = new HashSet<>();
        for (JsonObject b : Content.objects(Content.file(ns), "blocks")) {
            String id = Content.str(b, "id", "");
            if (!Content.list(b, "ore").isEmpty() || raws.contains(id) || raws.contains(Content.str(b, "drops", ""))) ores.add(BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id)));
        }
        TagKey<Block> all = TagKey.create(Registries.BLOCK, ResourceLocation.parse("c:ores"));
        BlockPos hub = Objects.requireNonNullElse(WorldSystem.firstSpawn(l), BlockPos.ZERO);
        int mirror = WorldSystem.mirror(ns);
        for (int half = 0; half < (mirror == 0 ? 1 : 2); half++) {
            // The two patches of every area that lie nearest to the arrival, but not in the town.
            Map<String, List<int[]>> found = new TreeMap<>();
            Map<String, Integer> size = new TreeMap<>();
            for (int x = -REACH; x <= REACH; x += STEP) for (int z = -REACH; z <= REACH; z += STEP) {
                int px = hub.getX() + x + half * mirror, pz = hub.getZ() + z, g = ground(l, px, pz);
                if (g <= l.getMinBuildHeight()) continue;
                String at = zone(l, px, g, pz);
                size.merge(at, 1, Integer::sum);
                if (Math.hypot(x, z) > 100) found.computeIfAbsent(at, k -> new ArrayList<>()).add(new int[]{px, pz, (int) Math.hypot(x, z)});
            }
            for (var e : found.entrySet()) {
                e.getValue().sort(Comparator.comparingInt(a -> a[2]));
                List<int[]> took = new ArrayList<>();
                for (int[] a : e.getValue()) {
                    if (took.size() == 2) break;
                    if (took.stream().allMatch(o -> Math.hypot(o[0] - a[0], o[1] - a[1]) > 160)) took.add(a);
                }
                for (int[] a : took) patch(l, ns, e.getKey(), size.get(e.getKey()), a, ores, all);
            }
        }
    }

    private static void patch(ServerLevel l, String ns, String zone, int size, int[] at, Set<Block> ores, TagKey<Block> all) {
        long start = System.nanoTime();
        int cx = at[0] >> 4, cz = at[1] >> 4, side = 2 * HALF + 3;
        ChunkAccess[][] c = new ChunkAccess[side][side];
        for (int i = 0; i < side; i++) for (int k = 0; k < side; k++) c[i][k] = l.getChunk(cx - HALF - 1 + i, cz - HALF - 1 + k, ChunkStatus.FEATURES, true);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 1; i < side - 1; i++) for (int k = 1; k < side - 1; k++) {
            ChunkAccess chunk = c[i][k];
            StringBuilder out = new StringBuilder();
            for (int x = chunk.getPos().getMinBlockX(); x <= chunk.getPos().getMaxBlockX(); x++) for (int z = chunk.getPos().getMinBlockZ(); z <= chunk.getPos().getMaxBlockZ(); z++) {
                int g = Integer.MIN_VALUE;
                for (int y = chunk.getMinBuildHeight(); y < chunk.getMaxBuildHeight(); y++) {
                    if (chunk.getSection(chunk.getSectionIndex(y)).hasOnlyAir()) {
                        y |= 15;
                        continue;
                    }
                    BlockState b = chunk.getBlockState(p.set(x, y, z));
                    if (!ores.contains(b.getBlock()) && !b.is(all)) continue;
                    if (g == Integer.MIN_VALUE) g = ground(l, x, z);
                    // 0 closed, 1 seen in a cave, 2 seen from the land
                    int seen = 0;
                    for (Direction d : Direction.values()) {
                        int nx = x + d.getStepX(), ny = y + d.getStepY(), nz = z + d.getStepZ();
                        if (l.isOutsideBuildHeight(ny)) continue;
                        BlockState n = c[(nx >> 4) - cx + HALF + 1][(nz >> 4) - cz + HALF + 1].getBlockState(p.set(nx, ny, nz));
                        if (n.canOcclude() || !n.getFluidState().isEmpty()) continue;
                        seen = Math.max(seen, ny > ground(l, nx, nz) ? 2 : 1);
                    }
                    out.append(' ').append(BuiltInRegistries.BLOCK.getKey(b.getBlock())).append(',').append(x).append(',').append(y).append(',').append(z).append(',').append(g).append(',').append(seen).append(',').append(zone(l, x, y, z));
                }
            }
            Worldkeepers.LOG.info("ORES-C {} {} {},{}{}", ns, zone, chunk.getPos().x, chunk.getPos().z, out);
        }
        Worldkeepers.LOG.info("ORES-P {} {} size {} at {} {} away {} in {} ms", ns, zone, size, at[0], at[1], at[2], (System.nanoTime() - start) / 1000000);
    }
}
