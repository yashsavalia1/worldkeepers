package dev.worldkeepers.mixin.skills;

import dev.worldkeepers.ride.Ride;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
abstract class RideLock {
    @Inject(method = "wantsToStopRiding", at = @At("RETURN"), cancellable = true)
    private void lock(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue() && Ride.locked((Player) (Object) this)) cir.setReturnValue(false);
    }
}
