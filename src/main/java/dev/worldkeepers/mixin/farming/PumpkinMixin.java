package dev.worldkeepers.mixin.farming;

import dev.worldkeepers.farming.Farming;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** Sickle and harvester take the Giant Pumpkin. The ripe seedling itself stays, it still grows into one. */
@Pseudo
@Mixin(targets = "net.tonicarter.farming.Growth", remap = false)
public class PumpkinMixin {
    // Two methods have this name, so the types are needed: as they are called here, and in the released game.
    @Inject(method = {"ripe(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Z", "ripe(Lnet/minecraft/class_1922;Lnet/minecraft/class_2338;)Z"}, at = @At("HEAD"), cancellable = true, remap = false)
    private static void wk$ripe(BlockGetter level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        BlockState s = level.getBlockState(pos);
        if (Farming.is(s, Farming.PUMPKIN)) cir.setReturnValue(true);
        else if (Farming.is(s, Farming.SEEDLING)) cir.setReturnValue(false);
    }

    @Inject(method = "harvest", at = @At("HEAD"), cancellable = true, remap = false)
    private static void wk$harvest(ServerLevel level, BlockPos pos, ItemStack tool, Entity by, CallbackInfoReturnable<List<ItemStack>> cir) {
        if (Farming.is(level.getBlockState(pos), Farming.PUMPKIN)) cir.setReturnValue(Farming.pumpkin(level, pos, tool, by));
    }
}
