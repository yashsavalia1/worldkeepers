package dev.worldkeepers.mixin.combat;

import dev.worldkeepers.combat.Armour;
import dev.worldkeepers.combat.Reserve;
import dev.worldkeepers.combat.Weapon;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @Inject(method = "getCurrentSwingDuration", at = @At("RETURN"), cancellable = true)
    private void swing(CallbackInfoReturnable<Integer> cir) {
        if ((Object) this instanceof Player p && p.getMainHandItem().getItem() instanceof Weapon w) cir.setReturnValue(w.type.swing);
    }

    @ModifyVariable(method = "heal", at = @At("HEAD"), argsOnly = true)
    private float reserve(float amount) {
        return (Object) this instanceof ServerPlayer p ? Reserve.heal(p, amount) : amount;
    }

    @Inject(method = "getDamageAfterArmorAbsorb", at = @At("HEAD"), cancellable = true)
    private void armour(DamageSource source, float amount, CallbackInfoReturnable<Float> cir) {
        if (!((Object) this instanceof Player p)) return;
        Float left = Armour.absorb(p, source, amount);
        if (left != null) cir.setReturnValue(left);
    }

    /** Our guards have already done their part in Defence, with their own share. */
    @Inject(method = "isDamageSourceBlocked", at = @At("HEAD"), cancellable = true)
    private void guard(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Player p && p.getUseItem().getItem() instanceof Weapon) cir.setReturnValue(false);
    }
}
