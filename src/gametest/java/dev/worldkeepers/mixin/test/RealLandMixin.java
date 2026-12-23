package dev.worldkeepers.mixin.test;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** WK_LAND=1 runs the tests in a normal world with hills and our roads instead of the flat one. */
@Mixin(GameTestServer.class)
abstract class RealLandMixin {
    /** WK_SEED=7 beside it: another world. */
    @org.spongepowered.asm.mixin.injection.ModifyConstant(method = "<clinit>", constant = @org.spongepowered.asm.mixin.injection.Constant(longValue = 0))
    private static long seed(long none) {
        return System.getenv("WK_SEED") == null ? none : Long.parseLong(System.getenv("WK_SEED"));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Redirect(method = "method_40377", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/Registry;getHolderOrThrow(Lnet/minecraft/resources/ResourceKey;)Lnet/minecraft/core/Holder$Reference;"))
    private static Holder.Reference land(Registry all, ResourceKey<WorldPreset> flat) {
        return all.getHolderOrThrow(System.getenv("WK_LAND") == null ? flat : WorldPresets.NORMAL);
    }
}
