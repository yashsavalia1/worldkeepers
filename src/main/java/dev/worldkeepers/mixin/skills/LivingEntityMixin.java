package dev.worldkeepers.mixin.skills;

import dev.worldkeepers.skills.SkillHooks;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @Shadow protected float lastHurt;

    @ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true)
    private float techniques(float amount, DamageSource src) {
        LivingEntity self = (LivingEntity) (Object) this;
        // This blow will be ignored, so it must not set anything off.
        if (self.isDeadOrDying() || self.invulnerableTime > 10 && !src.is(DamageTypeTags.BYPASSES_COOLDOWN) && amount <= lastHurt) return amount;
        return SkillHooks.modify(self, src, amount);
    }

    @Inject(method = "canBeSeenAsEnemy", at = @At("HEAD"), cancellable = true)
    private void hide(CallbackInfoReturnable<Boolean> cir) {
        if (SkillHooks.hidden((LivingEntity) (Object) this)) cir.setReturnValue(false);
    }
}
