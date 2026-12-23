package dev.worldkeepers.client.mixin.ui;

import dev.worldkeepers.client.ui.UiClient;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Large titles are written like everything else on paper. */
@Mixin(Gui.class)
abstract class BigTitle {
    @Shadow private Component title;
    @Shadow private Component subtitle;
    @Shadow private int titleTime;
    @Shadow private int overlayMessageTime;
    @Shadow private int titleFadeInTime;
    @Shadow private int titleStayTime;
    @Shadow private int titleFadeOutTime;

    /** The time of a title stands still until the view and the name of the world have been seen. */
    @Inject(method = "tick()V", at = @At("HEAD"))
    private void worldkeepers$wait(CallbackInfo ci) {
        if (titleTime > 0 && title != null && (UiClient.hold(title) || UiClient.crowded())) titleTime++;
    }

    @Inject(method = "renderTitle", at = @At("HEAD"), cancellable = true)
    private void worldkeepers$paper(GuiGraphics g, DeltaTracker delta, CallbackInfo ci) {
        if (title == null || titleTime <= 0) return;
        if (UiClient.hold(title)) {
            ci.cancel();
            return;
        }
        float left = titleTime - delta.getGameTimeDeltaPartialTick(false), gone = titleFadeInTime + titleStayTime + titleFadeOutTime - left;
        float a = Mth.clamp(Math.min(gone / Math.max(1, titleFadeInTime), left / Math.max(1, titleFadeOutTime)), 0, 1);
        UiClient.title(g, title, subtitle, a);
        ci.cancel();
    }

    /** The game gives every line three seconds. One with three rows needs six. */
    @Inject(method = "setOverlayMessage", at = @At("RETURN"))
    private void worldkeepers$longer(Component text, boolean colors, CallbackInfo ci) {
        overlayMessageTime = Math.max(overlayMessageTime, 30 + UiClient.rows(text) * 30);
    }

    @Redirect(method = "renderOverlayMessage", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;drawStringWithBackdrop(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIII)I"))
    private int worldkeepers$strip(GuiGraphics g, Font font, Component text, int x, int y, int width, int color) {
        UiClient.action(g, font, text, color);
        return 0;
    }
}
