package dev.worldkeepers.client.mixin.skills;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.worldkeepers.client.ride.RideClient;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Leaning into a turn. Follows the game's own setting for distortion, so that nobody gets seasick against their will. */
@Mixin(GameRenderer.class)
abstract class RideTiltMixin {
    @Inject(method = "bobHurt", at = @At("HEAD"))
    private void lean(PoseStack pose, float partial, CallbackInfo ci) {
        float tilt = RideClient.tilt(partial);
        if (Math.abs(tilt) > .05f) pose.mulPose(Axis.ZP.rotationDegrees(tilt));
    }
}
