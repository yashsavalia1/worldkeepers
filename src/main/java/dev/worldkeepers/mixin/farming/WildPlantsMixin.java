package dev.worldkeepers.mixin.farming;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/** Regions Unexplored brings its plants, but no lands of its own: the Overworld keeps Minecraft's biomes. */
@Pseudo
@Mixin(targets = "net.regions_unexplored.config.state.common.BiomeTarget", remap = false)
abstract class WildPlantsMixin {
    @Inject(method = "canGenerate", at = @At("HEAD"), cancellable = true, remap = false)
    private void wk$noBiomes(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(false);
    }

    @Inject(method = "getWeight", at = @At("HEAD"), cancellable = true, remap = false)
    private void wk$noRegions(CallbackInfoReturnable<Optional<Integer>> cir) {
        cir.setReturnValue(Optional.of(0));
    }
}
