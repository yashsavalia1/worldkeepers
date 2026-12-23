package dev.worldkeepers.client.mixin.guests;

import dev.worldkeepers.client.ui.UiClient;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Our goals on Xaero's Minimap, after its own waypoints. It only gets here while that map is on the screen, and it hands over its turn, zoom, size and shape. */
@Pseudo
@Mixin(targets = "xaero.hud.minimap.element.render.over.MinimapElementOverMapRendererHandler", remap = false)
abstract class XaeroMap {
    @Shadow private double ps, pc, zoom;
    @Shadow private int specW, specH;
    @Shadow private boolean circle;

    @Inject(method = "afterRender", at = @At("HEAD"), remap = false)
    private void worldkeepers$goals(GuiGraphics g, @Coerce Object info, MultiBufferSource.BufferSource buffers, CallbackInfo done) {
        buffers.endBatch();
        UiClient.minimap(g, ps, pc, zoom, specW, specH, circle);
    }
}
