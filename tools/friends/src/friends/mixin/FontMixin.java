package friends.mixin;

import friends.Texts;
import net.minecraft.client.gui.Font;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Font.class)
abstract class FontMixin {
    @Inject(method = "plainSubstrByWidth(Ljava/lang/String;I)Ljava/lang/String;", at = @At("RETURN"))
    private void friends$cut(String text, int width, CallbackInfoReturnable<String> out) {
        if (Texts.on && out.getReturnValue().length() < text.length()) Texts.shortened(text, out.getReturnValue());
    }
}
