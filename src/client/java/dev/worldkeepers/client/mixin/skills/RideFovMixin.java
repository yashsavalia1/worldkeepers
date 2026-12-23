package dev.worldkeepers.client.mixin.skills;

import dev.worldkeepers.client.ride.RideClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
abstract class RideFovMixin {
    @Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
    private void rush(CallbackInfoReturnable<Float> cir) {
        if ((Object) this == Minecraft.getInstance().player && RideClient.fov() > 1.001f) cir.setReturnValue(cir.getReturnValue() * (1 + (RideClient.fov() - 1) * Minecraft.getInstance().options.fovEffectScale().get().floatValue()));
    }
}
