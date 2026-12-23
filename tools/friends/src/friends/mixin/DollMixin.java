package friends.mixin;

import friends.Texts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hundreds of figures are not needed to read what is written below them. */
@Mixin(targets = "dev.worldkeepers.client.ui.Doll", remap = false)
abstract class DollMixin {
    @Inject(method = "draw", at = @At("HEAD"), cancellable = true, remap = false)
    private static void friends$dry(CallbackInfoReturnable<Boolean> out) {
        if (Texts.dry) out.setReturnValue(true);
    }
}
