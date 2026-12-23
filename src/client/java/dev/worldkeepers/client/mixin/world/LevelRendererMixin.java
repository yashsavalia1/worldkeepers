package dev.worldkeepers.client.mixin.world;

import dev.worldkeepers.client.world.Sky;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
    /** Our own worlds have their own sky, so this is the Overworld. */
    @Inject(method = "renderSky", at = @At("TAIL"))
    private void worldkeepers$landmarks(Matrix4f view, Matrix4f projection, float partial, Camera camera, boolean foggy, Runnable fog, CallbackInfo ci) {
        if (!foggy) Sky.landmarks(view, projection, camera);
    }
}
