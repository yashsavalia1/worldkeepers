package dev.worldkeepers.client.mixin.ui;

import dev.worldkeepers.client.ui.UiClient;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The chat is quiet while a world introduces itself. Opened with its key it shows everything. */
@Mixin(ChatComponent.class)
abstract class Chat {
    @Unique private boolean worldkeepers$moved;

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void worldkeepers$quiet(GuiGraphics g, int tick, int mx, int my, boolean focused, CallbackInfo ci) {
        if (!focused && UiClient.arriving()) {
            ci.cancel();
            return;
        }
        // Above what somebody says and above the line over the hotbar.
        g.pose().pushPose();
        g.pose().translate(0, -(focused ? 0 : UiClient.lift()), 0);
        worldkeepers$moved = true;
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void worldkeepers$back(GuiGraphics g, int tick, int mx, int my, boolean focused, CallbackInfo ci) {
        if (worldkeepers$moved) g.pose().popPose();
        worldkeepers$moved = false;
    }
}
