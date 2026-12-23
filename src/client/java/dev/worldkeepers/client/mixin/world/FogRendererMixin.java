package dev.worldkeepers.client.mixin.world;

import dev.worldkeepers.client.world.Sky;
import dev.worldkeepers.client.world.Skyline;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FogRenderer.class)
abstract class FogRendererMixin {
    @Inject(method = "setupFog", at = @At("TAIL"))
    private static void worldkeepers$fog(Camera camera, FogRenderer.FogMode mode, float distance, boolean thick, float partial, CallbackInfo ci) {
        if (!Sky.active() && (camera.getEntity() == null || !Skyline.endless(camera.getEntity().level())) || mode != FogRenderer.FogMode.FOG_TERRAIN || camera.getFluidInCamera() != FogType.NONE) return;
        if (camera.getEntity() instanceof LivingEntity e && (e.hasEffect(MobEffects.BLINDNESS) || e.hasEffect(MobEffects.DARKNESS))) return;
        Sky.fog();
    }
}
