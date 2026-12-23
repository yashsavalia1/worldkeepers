package dev.worldkeepers.client.mixin.ui;

import dev.worldkeepers.client.ui.UiClient;
import java.util.List;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The chat is quiet while a world introduces itself. Opened with its key it shows everything. */
@Mixin(ChatComponent.class)
abstract class Chat {
    @Shadow @Final private List<GuiMessage.Line> trimmedMessages;
    @Unique private boolean worldkeepers$moved;

    @Shadow public abstract boolean isChatFocused();

    @Shadow public abstract int getLinesPerPage();

    @Shadow public abstract double getScale();

    @Shadow private int getLineHeight() {
        return 0;
    }

    /** Only as many lines as fit between our things at the left edge and whoever speaks. */
    @Inject(method = "getLinesPerPage", at = @At("RETURN"), cancellable = true)
    private void worldkeepers$room(CallbackInfoReturnable<Integer> out) {
        if (isChatFocused()) return;
        double room = Minecraft.getInstance().getWindow().getGuiScaledHeight() - 40 - UiClient.lift() - Math.max(0, UiClient.under() - 6);
        out.setReturnValue(Math.max(0, Math.min(out.getReturnValue(), (int) (room / (getLineHeight() * getScale())))));
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void worldkeepers$quiet(GuiGraphics g, int tick, int mx, int my, boolean focused, CallbackInfo ci) {
        UiClient.chat = 0;
        if (!focused && UiClient.arriving()) {
            ci.cancel();
            return;
        }
        int lines = 0;
        for (int i = 0; !focused && i < Math.min(getLinesPerPage(), trimmedMessages.size()); i++) if (tick - trimmedMessages.get(i).addedTime() < 200) lines = i + 1;
        if (lines > 0) UiClient.chat = (float) (g.guiHeight() - 40 - UiClient.lift() - lines * getLineHeight() * getScale());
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
