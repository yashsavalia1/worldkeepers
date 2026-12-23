package dev.worldkeepers.client.mixin.combat;

import dev.worldkeepers.client.combat.CombatClient;
import net.minecraft.client.DeltaTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The hit stop: no time passes for the one who hits. */
@Mixin(DeltaTracker.Timer.class)
abstract class TimerMixin {
    @Shadow private float deltaTicks;
    @Shadow private long lastMs;

    @Inject(method = "advanceGameTime", at = @At("HEAD"), cancellable = true)
    private void stop(long now, CallbackInfoReturnable<Integer> cir) {
        if (now >= CombatClient.stopUntil) return;
        lastMs = now;
        deltaTicks = 0;
        cir.setReturnValue(0);
    }
}
