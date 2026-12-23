package dev.worldkeepers.mixin.mob;

import dev.worldkeepers.mob.WkMob;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** How hard our creatures hit is decided by our own difficulty alone. The game's would make them harmless on Peaceful. */
@Mixin(DamageSource.class)
abstract class DamageSourceMixin {
    @Inject(method = "scalesWithDifficulty", at = @At("HEAD"), cancellable = true)
    private void wk$own(CallbackInfoReturnable<Boolean> cir) {
        if (((DamageSource) (Object) this).getEntity() instanceof WkMob) cir.setReturnValue(false);
    }
}
