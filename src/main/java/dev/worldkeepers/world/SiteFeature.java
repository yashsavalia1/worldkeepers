package dev.worldkeepers.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Brings our buildings into the Overworld, as the last thing that happens to a chunk. */
final class SiteFeature extends Feature<NoneFeatureConfiguration> {
    /** Set while our own blocks are written, see the guard around sites in WorldGenRegionMixin. */
    static final ThreadLocal<Boolean> OWN = ThreadLocal.withInitial(() -> false);

    SiteFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        BlockPos at = ctx.origin();
        Plan plan = Plan.of(ctx.level().getLevel());
        if (plan == null || !(plan.land instanceof Wild wild)) return false;
        OWN.set(true);
        try {
            new Decor(plan, wild.zones(), ctx.level(), ctx.level().getChunk(at)).run();
        } finally {
            OWN.set(false);
        }
        return true;
    }
}
