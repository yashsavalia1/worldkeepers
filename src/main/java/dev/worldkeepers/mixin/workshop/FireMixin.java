package dev.worldkeepers.mixin.workshop;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.worldkeepers.worlds.WorkshopExtra;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.FireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FireBlock.class)
abstract class FireMixin {
    @ModifyReturnValue(method = "getIgniteOdds(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)I", at = @At("RETURN"))
    private int worldkeepers$plot(int odds, LevelReader level, BlockPos pos) {
        return odds > 0 && WorkshopExtra.held(level, pos) ? 0 : odds;
    }

    @Inject(method = "checkBurnOut", at = @At("HEAD"), cancellable = true)
    private void worldkeepers$plot(Level level, BlockPos pos, int chance, RandomSource random, int age, CallbackInfo ci) {
        if (WorkshopExtra.held(level, pos)) ci.cancel();
    }
}
