package dev.worldkeepers.mixin.mob;

import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Net;
import dev.worldkeepers.mob.WkMob;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Tells a player what each of their own hits took, after armor. */
@Mixin(LivingEntity.class)
abstract class DealtMixin {
    @ModifyArg(method = "actuallyHurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/damagesource/CombatTracker;recordDamage(Lnet/minecraft/world/damagesource/DamageSource;F)V"), index = 1)
    private float worldkeepers$dealt(DamageSource source, float amount) {
        LivingEntity self = (LivingEntity) (Object) this;
        var by = source.getEntity() instanceof OwnableEntity pet ? pet.getOwner() : source.getEntity();
        // Fire and poison have nobody behind them: they belong to whoever hit last.
        boolean small = source.getEntity() == null;
        if (small) by = self.getLastHurtByMob();
        if (by instanceof ServerPlayer p && p != self && amount > .05f) Fx.send(p, new Net.Dealt(self.getId(), self instanceof WkMob m ? (float) (amount * m.stamina()) : amount, small));
        return amount;
    }
}
