package dev.worldkeepers.world;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

public final class Doubles {
    private Doubles() {}

    public static void init() {
        // WorldSystem saves each mark with its rotated position, including the dream copy of Lull.
        WorldSystem.onMark("point", (level, id, at, site) -> {
            if (!id.startsWith(site.ns() + ":fit_") || !WorldSystem.ours(level, at)) return;
            String part = id.substring(id.indexOf(":fit_") + 5);
            if (part.startsWith("depot_")) part = "depot";
            var block = BuiltInRegistries.BLOCK.getKey(level.getBlockState(at).getBlock());
            if (block.equals(ResourceLocation.fromNamespaceAndPath("create", part))) level.removeBlock(at, false);
        });
    }
}
