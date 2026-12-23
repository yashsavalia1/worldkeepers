package friends.mixin;

import dev.worldkeepers.client.Paper;
import friends.Texts;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Every sheet and every drawn letter goes through Paper. */
@Mixin(value = Paper.class, remap = false)
abstract class PaperMixin {
    @Inject(method = "sprite", at = @At("HEAD"), remap = false)
    private static void friends$sprite(GuiGraphics g, String name, int x, int y, int w, int h, CallbackInfo ci) {
        if (Texts.on) Texts.paper(g, name, x, y, x + w, y + h, true);
    }

    @Inject(method = "sheet", at = @At("HEAD"), remap = false)
    private static void friends$sheet(GuiGraphics g, int x, int y, int w, int h, float sx, float sy, CallbackInfo ci) {
        if (Texts.on) Texts.paper(g, "sheet", x, y, x + w, y + h, true);
    }

    @Inject(method = "letters", at = @At("HEAD"), cancellable = true, remap = false)
    private static void friends$letters(GuiGraphics g, String text, float x, float y, float height, int argb, CallbackInfoReturnable<Float> out) {
        if (!Texts.on) return;
        float wide = Paper.lettersWidth(text, height);
        Texts.letters(g, text, x, y, wide, height, argb);
        if (Texts.dry) out.setReturnValue(wide);
    }

    @Inject(method = "letters", at = @At("RETURN"), remap = false)
    private static void friends$lettersDone(CallbackInfoReturnable<Float> out) {
        Texts.inLetters = false;
    }
}
