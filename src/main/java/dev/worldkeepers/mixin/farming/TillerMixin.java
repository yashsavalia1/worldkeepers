package dev.worldkeepers.mixin.farming;

import dev.worldkeepers.farming.Farming;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The mod's tiller only knows the ground of the game. */
@Pseudo
@Mixin(targets = "net.tonicarter.farming.item.TillerItem", remap = false)
public class TillerMixin {
    @Inject(method = "tilled", at = @At("RETURN"), cancellable = true, remap = false)
    private static void wk$ours(Level level, BlockPos pos, CallbackInfoReturnable<BlockState> cir) {
        if (cir.getReturnValue() == null && level.isEmptyBlock(pos.above()) && Farming.SOILS.contains(level.getBlockState(pos).getBlock())) cir.setReturnValue(Blocks.FARMLAND.defaultBlockState());
    }
}
