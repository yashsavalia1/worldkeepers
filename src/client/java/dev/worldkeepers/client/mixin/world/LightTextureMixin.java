package dev.worldkeepers.client.mixin.world;

import com.mojang.blaze3d.platform.NativeImage;
import dev.worldkeepers.client.world.Sky;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The light of a world may change with the story, its dimension type cannot. */
@Mixin(LightTexture.class)
abstract class LightTextureMixin {
    @Shadow @Final private NativeImage lightPixels;

    @Inject(method = "getBrightness", at = @At("HEAD"), cancellable = true)
    private static void worldkeepers$light(DimensionType type, int level, CallbackInfoReturnable<Float> cir) {
        if (!Sky.active()) return;
        float f = level / 15f;
        cir.setReturnValue(Mth.lerp(Sky.light(), f / (4 - 3 * f), 1));
    }

    /** In dark worlds lamps are golden and the shade between them is blue. */
    @Inject(method = "updateLightTexture", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/DynamicTexture;upload()V"))
    private void worldkeepers$dusk(float partial, CallbackInfo ci) {
        if (!Sky.dusk()) return;
        for (int lamp = 0; lamp < 16; lamp++) for (int sky = 0; sky < 16; sky++) {
            int c = lightPixels.getPixelRGBA(lamp, sky);
            float w = Mth.square(lamp / 15f);
            int r = (int) Math.min(255, (c & 255) * Mth.lerp(w, .86f, 1.25f)), g = (int) Math.min(255, (c >> 8 & 255) * Mth.lerp(w, .96f, 1.08f)), b = (int) Math.min(255, (c >> 16 & 255) * Mth.lerp(w, 1.2f, .74f));
            lightPixels.setPixelRGBA(lamp, sky, 0xFF000000 | b << 16 | g << 8 | r);
        }
    }
}
