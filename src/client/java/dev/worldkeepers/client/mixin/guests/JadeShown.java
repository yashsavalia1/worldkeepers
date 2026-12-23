package dev.worldkeepers.client.mixin.guests;

import dev.worldkeepers.client.ui.UiClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Jade's box waits while a title is written across the same spot, and where our sign already names the person. */
@Pseudo
@Mixin(targets = "snownee.jade.overlay.OverlayRenderer", remap = false)
abstract class JadeShown {
    @Inject(method = "shouldShow", at = @At("HEAD"), cancellable = true, remap = false)
    private static void worldkeepers$titles(CallbackInfoReturnable<Boolean> out) {
        if (UiClient.naming() || UiClient.bubbles.stream().anyMatch(b -> b[0] < .4f && b[2] > -.4f && b[3] > .5f) || Minecraft.getInstance().crosshairPickEntity != null && UiClient.marked(Minecraft.getInstance().crosshairPickEntity)) out.setReturnValue(false);
    }
}
