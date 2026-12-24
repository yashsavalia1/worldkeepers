package dev.worldkeepers.mixin.gear;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.worldkeepers.gear.ToolSteps;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The upgrades on a tool decide how fast it digs and what it can mine. */
@Mixin(ItemStack.class)
abstract class ToolSpeedMixin {
    @ModifyReturnValue(method = "getDestroySpeed", at = @At("RETURN"))
    private float worldkeepers$speed(float plain, BlockState state) {
        return ToolSteps.speed((ItemStack) (Object) this, plain);
    }

    @ModifyReturnValue(method = "isCorrectToolForDrops", at = @At("RETURN"))
    private boolean worldkeepers$correct(boolean plain, BlockState state) {
        return ToolSteps.correct((ItemStack) (Object) this, state, plain);
    }
}
