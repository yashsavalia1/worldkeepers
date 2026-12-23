package dev.worldkeepers.client.mixin.world;

import dev.worldkeepers.world.Ceiling;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
abstract class CeilingBodyMixin {
    @Inject(method = "isEntityUpsideDown", at = @At("HEAD"), cancellable = true)
    private static void wk$body(LivingEntity e, CallbackInfoReturnable<Boolean> cir) {
        if (Ceiling.on(e)) cir.setReturnValue(true);
    }
}
