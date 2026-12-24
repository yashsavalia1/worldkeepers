package dev.worldkeepers.mixin.block;

import dev.worldkeepers.block.BlockSystem;
import dev.worldkeepers.combat.Sets;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class ClimbMixin {
    @Inject(method = "onClimbable", at = @At("RETURN"), cancellable = true)
    private void wk$climbWalls(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() && (Object) this instanceof Player p && (BlockSystem.climbs(p) || Sets.climbs(p))) cir.setReturnValue(true);
    }
}
