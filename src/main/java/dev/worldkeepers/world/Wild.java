package dev.worldkeepers.world;

import com.google.gson.JsonObject;
import dev.worldkeepers.core.Content;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** The Overworld as the planner sees it: asks the game's generator without making chunks. */
final class Wild implements Land {
    private final ServerLevel level;
    private final ChunkGenerator generator;
    private final RandomState random;
    private final Map<Long, Integer> heights = new ConcurrentHashMap<>();
    private volatile Terrain zones;

    Wild(ServerLevel level) {
        this.level = level;
        generator = level.getChunkSource().getGenerator();
        random = level.getChunkSource().randomState();
    }

    /** Zones are measured from the city, so they come after it. */
    void center(BlockPos hub) {
        zones = new Terrain("firstmark", Content.world("firstmark"), level.getSeed(), hub.getX(), hub.getZ());
    }

    Terrain zones() {
        return zones;
    }

    @Override
    public int ground(int x, int z) {
        if (heights.size() > 20000) heights.clear();
        return heights.computeIfAbsent(BlockPos.asLong(x, 0, z), k -> generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, random) - 1);
    }

    /** The rough height of the land, a hundred times faster than the real one: where the game's own height curve lies before the small noise. */
    double about(int x, int z) {
        return 128 * random.router().depth().compute(new net.minecraft.world.level.levelgen.DensityFunction.SinglePointContext(x, 0, z));
    }

    String biome(int x, int z) {
        return generator.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(80), QuartPos.fromBlock(z), random.sampler()).unwrapKey().map(k -> k.location().toString()).orElse("minecraft:plains");
    }

    boolean sea(int x, int z) {
        return wrong(x, z) >= 40;
    }

    private double wrong(int x, int z) {
        Holder<Biome> b = generator.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(64), QuartPos.fromBlock(z), random.sampler());
        return b.is(BiomeTags.IS_OCEAN) || b.is(BiomeTags.IS_RIVER) ? 40 : b.is(BiomeTags.IS_BEACH) || b.is(Biomes.SWAMP) || b.is(Biomes.MANGROVE_SWAMP) || b.is(Biomes.STONY_SHORE) ? 15 : 0;
    }

    @Override
    public double trouble(int x, int z, int radius) {
        double bad = 0;
        int n = radius > 40 ? 8 : 4;
        int[] px = new int[n + 1], pz = new int[n + 1];
        for (int i = 0; i <= n; i++) {
            double a = Math.PI * 2 * i / n, r = i == n ? 0 : n == 8 && i % 2 == 1 ? radius * .5 : radius;
            px[i] = x + (int) (Math.cos(a) * r);
            pz[i] = z + (int) (Math.sin(a) * r);
            bad += wrong(px[i], pz[i]);
        }
        // Heights cost a hundred times more than biomes.
        if (bad > 60) return bad + 100;
        int lo = Integer.MAX_VALUE, hi = NONE;
        for (int i = 0; i <= n; i++) {
            int g = ground(px[i], pz[i]);
            if (g < wet()) bad += 30;
            lo = Math.min(lo, g);
            hi = Math.max(hi, g);
        }
        return bad + Math.max(0, hi - lo - 7) * 1.5 + Math.max(0, lo - 100) * .5;
    }

    /** The nearest flat, dry place to 0,0 for something this wide. */
    BlockPos hub(int radius) {
        BlockPos best = BlockPos.ZERO;
        double least = Double.MAX_VALUE;
        for (int r = 0, tried = 0; r <= 4000 && (least > 12 || r <= 480) && tried < 700; r += r < 800 ? 64 : 160) {
            int n = Math.max(1, (int) (r * Math.PI * 2 / Math.max(110, r / 4.)));
            for (int i = 0; i < n; i++, tried++) {
                double a = Math.PI * 2 * i / n;
                int x = (int) (Math.cos(a) * r), z = (int) (Math.sin(a) * r);
                double bad = trouble(x, z, Math.min(110, radius)) + r / 200.;
                if (bad >= least) continue;
                least = bad;
                best = new BlockPos(x, 0, z);
            }
            if (least < 3 + r / 200.) break;
        }
        return best;
    }

    @Override
    public int wet() {
        return generator.getSeaLevel() - 1;
    }

    @Override
    public int level() {
        return generator.getSeaLevel() + 6;
    }

    @Override
    public JsonObject zone(int x, int y, int z) {
        Terrain t = zones;
        return t == null ? null : t.zone(x, y, z);
    }

    @Override
    public long seed() {
        return level.getSeed();
    }
}
