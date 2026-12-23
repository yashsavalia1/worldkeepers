package dev.worldkeepers.client.mixin.skills;

import dev.worldkeepers.client.skills.SkillClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A parry stretches a quarter of a second. Only what this client sees slows down, the server goes on. */
@Mixin(Minecraft.class)
abstract class SlowMotionMixin {
    @Inject(method = "getTickTargetMillis", at = @At("RETURN"), cancellable = true)
    private void slow(float ms, CallbackInfoReturnable<Float> cir) {
        if (SkillClient.slow()) cir.setReturnValue(cir.getReturnValue() * 4);
    }
}
