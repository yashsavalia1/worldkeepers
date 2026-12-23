package dev.worldkeepers.client.mixin.world;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.worldkeepers.client.events.WeatherClient;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FogRenderer.class)
abstract class WeatherFogMixin {
    @Shadow private static float fogRed;
    @Shadow private static float fogGreen;
    @Shadow private static float fogBlue;

    @Inject(method = "setupColor", at = @At("TAIL"))
    private static void worldkeepers$weather(Camera camera, float partial, ClientLevel level, int distance, float darken, CallbackInfo ci) {
        float t = WeatherClient.thick();
        if (t <= 0 || camera.getFluidInCamera() != FogType.NONE) return;
        if (camera.getEntity() instanceof LivingEntity e && (e.hasEffect(MobEffects.BLINDNESS) || e.hasEffect(MobEffects.DARKNESS))) return;
        int c = WeatherClient.air();
        fogRed = Mth.lerp(t, fogRed, (c >> 16 & 255) / 255f);
        fogGreen = Mth.lerp(t, fogGreen, (c >> 8 & 255) / 255f);
        fogBlue = Mth.lerp(t, fogBlue, (c & 255) / 255f);
        RenderSystem.clearColor(fogRed, fogGreen, fogBlue, 0);
    }
}
