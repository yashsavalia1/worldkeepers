package friends.mixin;

import friends.Texts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The screens of all ten worlds without a journey. */
@Mixin(targets = "dev.worldkeepers.client.ui.UiClient", remap = false)
abstract class HereMixin {
    @Inject(method = "here", at = @At("HEAD"), cancellable = true, remap = false)
    private static void friends$here(CallbackInfoReturnable<String> out) {
        if (Texts.here != null) out.setReturnValue(Texts.here);
    }
}
