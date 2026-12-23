package dev.worldkeepers.mixin.combat;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.worldkeepers.combat.Defence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {
    @WrapMethod(method = "hurt")
    private boolean before(DamageSource source, float amount, Operation<Boolean> original) {
        float left = Defence.before((ServerPlayer) (Object) this, source, amount);
        return (left > 0 || amount <= 0) && original.call(source, left);
    }
}
