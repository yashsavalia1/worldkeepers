package dev.worldkeepers.client.mixin.title;

import dev.worldkeepers.client.Paper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractButton.class)
abstract class ButtonMixin extends AbstractWidget {
    private ButtonMixin(int x, int y, int w, int h, Component label) {
        super(x, y, w, h, label);
    }

    /** A click leaves the focus behind. Only the mouse on it, or the keyboard, lights a button up. */
    @Override
    public boolean isHoveredOrFocused() {
        return isHovered() || isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard();
    }

    @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
    private void worldkeepers$skin(GuiGraphics g, int mx, int my, float partial, CallbackInfo ci) {
        AbstractButton b = (AbstractButton) (Object) this;
        Minecraft mc = Minecraft.getInstance();
        boolean blue = !(mc.screen instanceof PauseScreen), plain = b.getClass() == Button.class;
        Paper.skin(g, plain ? b.getMessage() : null, b.getX(), b.getY(), b.getWidth(), b.getHeight(), b.active, b.isHoveredOrFocused(), blue);
        // Buttons with their own picture decide themselves what to write.
        if (!plain) b.renderString(g, mc.font, b.active ? 0xFFFFFFFF : 0xFF9DB2C4);
        ci.cancel();
    }
}
