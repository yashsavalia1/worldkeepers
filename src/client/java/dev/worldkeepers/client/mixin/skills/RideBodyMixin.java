package dev.worldkeepers.client.mixin.skills;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.worldkeepers.client.ride.RidePose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerRenderer.class)
abstract class RideBodyMixin {
    @Inject(method = "setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V", at = @At("TAIL"))
    private void ride(AbstractClientPlayer p, PoseStack pose, float bob, float body, float partial, float scale, CallbackInfo ci) {
        RidePose.body(p, pose, body, partial);
    }
}
