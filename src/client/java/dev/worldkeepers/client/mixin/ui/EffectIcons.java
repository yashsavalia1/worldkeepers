package dev.worldkeepers.client.mixin.ui;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The icons of effects step aside for the small map. */
@Mixin(Gui.class)
abstract class EffectIcons {
    @Unique private static final boolean MAP = FabricLoader.getInstance().isModLoaded("xaerominimap");

    @Inject(method = "renderEffects", at = @At("HEAD"))
    private void worldkeepers$aside(GuiGraphics g, DeltaTracker delta, CallbackInfo ci) {
        g.pose().pushPose();
        if (MAP) g.pose().translate(-72, 0, 0);
    }

    @Inject(method = "renderEffects", at = @At("RETURN"))
    private void worldkeepers$back(GuiGraphics g, DeltaTracker delta, CallbackInfo ci) {
        g.pose().popPose();
    }
}
