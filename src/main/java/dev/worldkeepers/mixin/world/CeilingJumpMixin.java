package dev.worldkeepers.mixin.world;

import dev.worldkeepers.world.Ceiling;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
abstract class CeilingJumpMixin {
    @Inject(method = "jumpFromGround", at = @At("TAIL"))
    private void wk$down(CallbackInfo ci) {
        LivingEntity e = (LivingEntity) (Object) this;
        if (Ceiling.on(e)) e.setDeltaMovement(e.getDeltaMovement().multiply(1, -1, 1));
    }
}
