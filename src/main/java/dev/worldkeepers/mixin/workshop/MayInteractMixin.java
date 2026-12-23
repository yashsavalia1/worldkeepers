package dev.worldkeepers.mixin.workshop;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.worldkeepers.worlds.WorkshopExtra;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerLevel.class)
abstract class MayInteractMixin {
    @ModifyReturnValue(method = "mayInteract", at = @At("RETURN"))
    private boolean worldkeepers$plot(boolean may, Player player, BlockPos pos) {
        return may && (!(player instanceof ServerPlayer p) || WorkshopExtra.may(p, pos));
    }
}
