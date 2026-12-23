package dev.worldkeepers.mixin.workshop;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerGamePacketListenerImpl.class)
abstract class UseOnMixin {
    /** Guests may open doors and ring bells on claimed ground. What they may not do there is up to Claims. */
    @WrapOperation(method = "handleUseItemOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;mayInteract(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/BlockPos;)Z"))
    private boolean worldkeepers$guest(ServerLevel level, Player player, BlockPos pos, Operation<Boolean> vanilla) {
        return !level.getServer().isUnderSpawnProtection(level, pos, player) && level.getWorldBorder().isWithinBounds(pos);
    }
}
