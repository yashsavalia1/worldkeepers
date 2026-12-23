package dev.worldkeepers.mixin.workshop;

import dev.worldkeepers.worlds.WorkshopExtra;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.Hopper;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(HopperBlockEntity.class)
abstract class HopperMixin {
    /** Not in getSourceContainer: where that finds nothing, Fabric's item transfer looks for itself. */
    @Inject(method = "suckInItems", at = @At("HEAD"), cancellable = true)
    private static void worldkeepers$plot(Level level, Hopper hopper, CallbackInfoReturnable<Boolean> cir) {
        BlockPos at = BlockPos.containing(hopper.getLevelX(), hopper.getLevelY(), hopper.getLevelZ());
        if (WorkshopExtra.apart(level, at, at.above())) cir.setReturnValue(false);
    }
}
