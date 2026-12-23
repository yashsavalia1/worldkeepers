package dev.worldkeepers.client.mixin.title;

import dev.worldkeepers.client.Paper;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.PauseScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A sheet of paper under the buttons. */
@Mixin(PauseScreen.class)
abstract class PauseMixin {
    @Shadow @Final private boolean showPauseMenu;

    @Inject(method = "init", at = @At("TAIL"))
    private void worldkeepers$title(CallbackInfo ci) {
        if (showPauseMenu) for (var c : ((PauseScreen) (Object) this).children()) if (c instanceof StringWidget s) s.visible = false;
    }

    @Inject(method = "renderBackground", at = @At("TAIL"))
    private void worldkeepers$sheet(GuiGraphics g, int mx, int my, float partial, CallbackInfo ci) {
        int x0 = 9999, y0 = 9999, x1 = 0, y1 = 0;
        for (var c : ((PauseScreen) (Object) this).children()) {
            if (!(c instanceof AbstractButton b)) continue;
            x0 = Math.min(x0, b.getX());
            y0 = Math.min(y0, b.getY());
            x1 = Math.max(x1, b.getX() + b.getWidth());
            y1 = Math.max(y1, b.getY() + b.getHeight());
        }
        if (x1 <= x0 || !showPauseMenu) return;
        Paper.panel(g, x0 - 16, y0 - 36, x1 - x0 + 32, y1 - y0 + 52);
        Paper.letters(g, "Paused", (x0 + x1 - Paper.lettersWidth("Paused", 13)) / 2, y0 - 23, 13, Paper.INK);
    }
}
