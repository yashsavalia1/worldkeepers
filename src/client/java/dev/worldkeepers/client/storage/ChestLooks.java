package dev.worldkeepers.client.storage;

import atonkish.reinfchest.api.ReinforcedChestsClientRegistry;
import atonkish.reinfchest.block.ModBlocks;
import atonkish.reinfchest.block.entity.ModBlockEntityType;
import atonkish.reinfchest.block.entity.ReinforcedChestBlockEntity;
import atonkish.reinfchest.client.render.block.entity.ReinforcedChestBlockEntityRenderer;
import atonkish.reinfcore.api.ReinforcedCoreClientRegistry;
import dev.worldkeepers.storage.Chests;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;

/** Windows and pictures of our chests: textures/entity/reinforced_chest/&lt;metal&gt;/single, left and right. */
final class ChestLooks {
    private ChestLooks() {}

    static void init() {
        Chests.METALS.forEach((ns, m) -> {
            ReinforcedCoreClientRegistry.registerMaterialSingleBlockScreen(m);
            ReinforcedCoreClientRegistry.registerMaterialDoubleBlockScreen(m);
            ReinforcedChestsClientRegistry.registerMaterialSingleSprite(ns, m);
            ReinforcedChestsClientRegistry.registerMaterialLeftSprite(ns, m);
            ReinforcedChestsClientRegistry.registerMaterialRightSprite(ns, m);
            BlockEntityRenderers.register(ModBlockEntityType.REINFORCED_CHEST_MAP.get(m), ReinforcedChestBlockEntityRenderer::new);
            Block block = ModBlocks.REINFORCED_CHEST_MAP.get(m);
            var shown = new ReinforcedChestBlockEntity(m, BlockPos.ZERO, block.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH));
            BuiltinItemRendererRegistry.INSTANCE.register(block, (stack, mode, pose, buffers, light, overlay) -> Minecraft.getInstance().getBlockEntityRenderDispatcher().renderItem(shown, pose, buffers, light, overlay));
        });
    }
}
