package dev.worldkeepers.mixin.storage;

import dev.worldkeepers.storage.Reach;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The Advanced Wireless Terminal needs no beacon and knows no distance. */
@Pseudo
@Mixin(targets = "com.tom.storagemod.block.entity.StorageTerminalBlockEntity", remap = false)
abstract class TerminalMixin {
    @Inject(method = "canInteractWith", at = @At("HEAD"), cancellable = true, remap = false)
    private void worldkeepers$anywhere(Player p, boolean menu, CallbackInfoReturnable<Boolean> out) {
        if (Reach.anywhere((BlockEntity) (Object) this, p)) out.setReturnValue(true);
    }
}
