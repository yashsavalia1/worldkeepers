package dev.worldkeepers.mixin.storage;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** At Christmas the mod wraps all its chests in the same paper. Ours have to stay apart. */
@Pseudo
@Mixin(targets = "atonkish.reinfchest.client.render.block.entity.ReinforcedChestBlockEntityRenderer", remap = false)
abstract class ChestLookMixin {
    @Shadow private boolean christmas;

    @Inject(method = "<init>", at = @At("TAIL"), remap = false)
    private void worldkeepers$own(CallbackInfo done) {
        christmas = false;
    }
}
