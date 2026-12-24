package dev.worldkeepers.mixin.gear;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.worldkeepers.gear.Dig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Only the two places where a player's own digging ends. Other mods break their extra blocks with destroyBlock, and those must not dig three by three. */
@Mixin(ServerPlayerGameMode.class)
abstract class SwingMixin {
    @Shadow @Final protected ServerPlayer player;

    @WrapOperation(method = {"destroyAndAck", "tick"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayerGameMode;destroyBlock(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean worldkeepers$swing(ServerPlayerGameMode self, BlockPos pos, Operation<Boolean> original) {
        return Dig.swing(player, pos, () -> original.call(self, pos));
    }
}
