package dev.worldkeepers.mixin.gear;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.worldkeepers.gear.GearSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/** What a block gives passes through the tool that broke it. */
@Mixin(Block.class)
abstract class BlockDropsMixin {
    @ModifyReturnValue(method = "getDrops(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)Ljava/util/List;", at = @At("RETURN"))
    private static List<ItemStack> worldkeepers$tool(List<ItemStack> drops, BlockState state, ServerLevel level, BlockPos pos, BlockEntity be, Entity by, ItemStack tool) {
        return by instanceof ServerPlayer p ? GearSystem.drops(p, tool, state, pos, drops) : drops;
    }
}
