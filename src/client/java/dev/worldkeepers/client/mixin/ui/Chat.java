package dev.worldkeepers.client.mixin.ui;

import dev.worldkeepers.client.ui.UiClient;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The chat is quiet while a world introduces itself. Opened with its key it shows everything. */
@Mixin(ChatComponent.class)
abstract class Chat {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void worldkeepers$quiet(GuiGraphics g, int tick, int mx, int my, boolean focused, CallbackInfo ci) {
        if (!focused && UiClient.arriving()) ci.cancel();
    }
}
