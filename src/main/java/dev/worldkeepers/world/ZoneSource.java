package dev.worldkeepers.world;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.worldkeepers.core.Content;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** One biome per zone of the world. The generator hands over the terrain once the seed is known. */
final class ZoneSource extends BiomeSource {
    static final MapCodec<ZoneSource> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.fieldOf("ns").forGetter(s -> s.ns),
            RegistryOps.<Biome, ZoneSource>retrieveGetter(Registries.BIOME)).apply(i, ZoneSource::new));

    private final String ns;
    private final List<Holder<Biome>> biomes = new ArrayList<>();
    volatile Terrain terrain;

    private ZoneSource(String ns, HolderGetter<Biome> lookup) {
        this.ns = ns;
        for (JsonObject z : Content.objects(Content.world(ns), "zones")) {
            biomes.add(lookup.getOrThrow(ResourceKey.create(Registries.BIOME, ResourceLocation.parse(Content.str(z, "id", "")))));
        }
        if (biomes.isEmpty()) biomes.add(lookup.getOrThrow(Biomes.THE_VOID));
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return biomes.stream();
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        Terrain t = terrain;
        return biomes.get(t == null ? 0 : Math.max(0, t.zoneIndex(QuartPos.toBlock(x), QuartPos.toBlock(y), QuartPos.toBlock(z))));
    }
}
