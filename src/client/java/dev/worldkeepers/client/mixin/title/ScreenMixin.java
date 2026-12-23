package dev.worldkeepers.client.mixin.title;

import dev.worldkeepers.client.Paper;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every menu and loading screen outside a world lies on a blueprint. */
@Mixin(Screen.class)
abstract class ScreenMixin {
    @Shadow public int width;
    @Shadow public int height;

    @Inject(method = "renderPanorama", at = @At("HEAD"), cancellable = true)
    private void worldkeepers$blueprint(GuiGraphics g, float partial, CallbackInfo ci) {
        Paper.blueprint(g, 0, 0, width, height);
        ci.cancel();
    }
}
