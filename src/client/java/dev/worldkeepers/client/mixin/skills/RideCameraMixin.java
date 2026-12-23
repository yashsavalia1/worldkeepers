package dev.worldkeepers.client.mixin.skills;

import dev.worldkeepers.client.ride.RideClient;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Big animals need a camera that stands further back. Mods with their own camera may do it their way. */
@Mixin(Camera.class)
abstract class RideCameraMixin {
    @ModifyArg(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"), require = 0)
    private float further(float distance) {
        return distance * RideClient.zoom();
    }
}
