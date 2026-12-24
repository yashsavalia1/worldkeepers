package dev.worldkeepers.mixin.gear;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.worldkeepers.gear.GearSystem;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Whoever does not stand on the ground digs five times slower. Two upgrades end that. */
@Mixin(Player.class)
abstract class SteadyMixin {
    @ModifyExpressionValue(method = "getDestroySpeed", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;onGround()Z"))
    private boolean worldkeepers$steady(boolean ground) {
        return ground || GearSystem.steady((Player) (Object) this);
    }
}
