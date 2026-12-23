package dev.worldkeepers.client.mixin.skills;

import dev.worldkeepers.client.ride.RideClient;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
abstract class RideTravelMixin {
    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void ride(Vec3 input, CallbackInfo ci) {
        if (RideClient.travel((Player) (Object) this)) ci.cancel();
    }
}
