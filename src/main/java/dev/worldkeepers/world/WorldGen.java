package dev.worldkeepers.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.worldkeepers.core.Content;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.StructureSet;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Makes the chunks of every dimension that content describes. */
final class WorldGen extends ChunkGenerator {
    static final MapCodec<WorldGen> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource),
            Codec.STRING.fieldOf("ns").forGetter(g -> g.ns)).apply(i, WorldGen::new));

    final String ns;
    volatile Plan plan;
    private volatile Terrain terrain;

    private WorldGen(BiomeSource biomes, String ns) {
        super(biomes);
        this.ns = ns;
    }

    Terrain terrain() {
        return terrain;
    }

    /** The first moment at which the generator learns the seed. */
    @Override
    public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> sets, RandomState random, long seed) {
        terrain = new Terrain(ns, Content.world(ns), seed, 0, 0);
        plan = null;
        if (biomeSource instanceof ZoneSource z) z.terrain = terrain;
        return super.createState(sets, random, seed);
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    private Roads.Near pads(int cx, int cz) {
        Plan p = plan;
        if (p == null) return Roads.Near.NONE;
        int x = terrain.mirrored(cx << 4) ? (cx << 4) - terrain.mirror >> 4 : cx;
        Roads.Near own = new Roads.Near(Plan.pads(p.near((x << 4) - 1, (cz << 4) - 1, (x << 4) + 16, (cz << 4) + 16)), p.roads().chunk(x, cz));
        if (!p.places.isEmpty() || terrain.kind.equals("void")) return own;
        return new Roads.Near(List.of(new Pad(-6, -6, 6, 6, terrain.level(), 10, terrain.level() + 8, false)), List.of());
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState random, StructureManager structures, ChunkAccess chunk) {
        return CompletableFuture.supplyAsync(Util.wrapThreadWithTaskName("worldkeepers_fill", () -> {
            terrain.fill(chunk, pads(chunk.getPos().x, chunk.getPos().z));
            return chunk;
        }), Util.backgroundExecutor());
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
        Plan p = plan;
        if (p != null) new Decor(p, terrain, level, chunk).run();
    }

    @Override
    public void applyCarvers(WorldGenRegion region, long seed, RandomState random, BiomeManager biomes, StructureManager structures, ChunkAccess chunk, GenerationStep.Carving step) {}

    @Override
    public void buildSurface(WorldGenRegion region, StructureManager structures, RandomState random, ChunkAccess chunk) {}

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {}

    @Override
    public int getGenDepth() {
        return terrain == null ? 384 : terrain.height;
    }

    @Override
    public int getSeaLevel() {
        return terrain == null || terrain.fluidLevel == Land.NONE ? getMinY() : terrain.fluidLevel + 1;
    }

    @Override
    public int getMinY() {
        return terrain == null ? -64 : terrain.minY;
    }

    private Terrain.Column column(int x, int z) {
        return terrain.column(x, z, pads(x >> 4, z >> 4));
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        Terrain.Column c = column(x, z);
        if (c.ground == Land.NONE) return level.getMinBuildHeight();
        return (type.isOpaque().test(Blocks.WATER.defaultBlockState()) && terrain.wet(c) ? terrain.fluidLevel : c.ground) + 1;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        BlockState[] out = new BlockState[level.getHeight()];
        Arrays.fill(out, Blocks.AIR.defaultBlockState());
        Terrain.Column c = column(x, z);
        for (int s = 0; s < c.spans; s++) for (int y = Math.max(c.lo[s], level.getMinBuildHeight()); y <= Math.min(c.hi[s], level.getMaxBuildHeight() - 1); y++) {
            out[y - level.getMinBuildHeight()] = terrain.block(c, s, y, c.hi[s] - y, false);
        }
        return new NoiseColumn(level.getMinBuildHeight(), out);
    }

    @Override
    public void addDebugScreenInfo(List<String> lines, RandomState random, BlockPos pos) {
        int i = terrain.zoneIndex(pos.getX(), pos.getY(), pos.getZ());
        lines.add("Zone: " + (i < 0 ? "none" : terrain.zones[i].id()));
    }
}
