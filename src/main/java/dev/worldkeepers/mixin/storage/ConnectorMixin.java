package dev.worldkeepers.mixin.storage;

import dev.worldkeepers.storage.Reach;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Connectors look for chests in one tick out of twenty. When somebody opens the storage from afar, it is that tick. */
@Pseudo
@Mixin(targets = {"com.tom.storagemod.block.entity.InventoryConnectorBlockEntity", "com.tom.storagemod.block.entity.InventoryCableConnectorBlockEntity"}, remap = false)
abstract class ConnectorMixin {
    @ModifyVariable(method = "updateServer", at = @At("STORE"), ordinal = 0, remap = false)
    private long worldkeepers$now(long time) {
        return Reach.now ? Math.abs(((BlockEntity) (Object) this).getBlockPos().hashCode()) % 20 : time;
    }
}
