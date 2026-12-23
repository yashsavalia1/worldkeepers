package dev.worldkeepers.client.mixin.world;

import com.mojang.blaze3d.platform.NativeImage;
import dev.worldkeepers.client.events.WeatherClient;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightTexture.class)
abstract class WeatherLightMixin {
    @Shadow @Final private NativeImage lightPixels;

    @Inject(method = "updateLightTexture", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/DynamicTexture;upload()V"))
    private void worldkeepers$weather(float partial, CallbackInfo ci) {
        float r = WeatherClient.light(0), g = WeatherClient.light(1), b = WeatherClient.light(2);
        if (r == 1 && g == 1 && b == 1) return;
        for (int lamp = 0; lamp < 16; lamp++) for (int sky = 0; sky < 16; sky++) {
            int c = lightPixels.getPixelRGBA(lamp, sky);
            lightPixels.setPixelRGBA(lamp, sky, 0xFF000000 | (int) Math.min(255, (c >> 16 & 255) * b) << 16 | (int) Math.min(255, (c >> 8 & 255) * g) << 8 | (int) Math.min(255, (c & 255) * r));
        }
    }
}
