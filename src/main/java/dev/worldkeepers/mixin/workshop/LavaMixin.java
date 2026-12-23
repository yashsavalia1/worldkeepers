package dev.worldkeepers.mixin.workshop;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.worldkeepers.worlds.WorkshopExtra;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.material.LavaFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LavaFluid.class)
abstract class LavaMixin {
    @ModifyReturnValue(method = "isFlammable", at = @At("RETURN"))
    private boolean worldkeepers$plot(boolean burns, LevelReader level, BlockPos pos) {
        return burns && !WorkshopExtra.held(level, pos);
    }
}
