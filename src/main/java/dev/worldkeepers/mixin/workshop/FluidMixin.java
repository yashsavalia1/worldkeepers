package dev.worldkeepers.mixin.workshop;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.worldkeepers.worlds.WorkshopExtra;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FlowingFluid.class)
abstract class FluidMixin {
    @ModifyReturnValue(method = "canSpreadTo", at = @At("RETURN"))
    private boolean worldkeepers$plot(boolean can, BlockGetter level, BlockPos from, BlockState state, Direction way, BlockPos to, BlockState there, FluidState wet, Fluid fluid) {
        return can && !WorkshopExtra.apart(level, from, to);
    }
}
