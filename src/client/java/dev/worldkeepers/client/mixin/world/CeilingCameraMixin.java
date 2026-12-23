package dev.worldkeepers.client.mixin.world;

import dev.worldkeepers.world.Ceiling;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
abstract class CeilingCameraMixin {
    @Shadow @Final private Quaternionf rotation;
    @Shadow @Final private Vector3f forwards;
    @Shadow @Final private Vector3f up;
    @Shadow @Final private Vector3f left;
    @Shadow private Entity entity;
    /** 0 upright, 1 upside down. */
    @Unique private float wk$roll, wk$rollOld;

    @Inject(method = "tick", at = @At("TAIL"))
    private void wk$turnOver(CallbackInfo ci) {
        wk$rollOld = wk$roll;
        wk$roll = Mth.clamp(wk$roll + (entity != null && Ceiling.turned(entity) ? .125f : -.125f), 0, 1);
    }

    @Inject(method = "setRotation", at = @At("TAIL"))
    private void wk$roll(float yRot, float xRot, CallbackInfo ci) {
        float t = Mth.lerp(net.minecraft.client.Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true), wk$rollOld, wk$roll);
        if (t <= 0) return;
        rotation.rotateZ((float) Math.PI * t * t * (3 - 2 * t));
        new Vector3f(0, 0, -1).rotate(rotation, forwards);
        new Vector3f(0, 1, 0).rotate(rotation, up);
        new Vector3f(-1, 0, 0).rotate(rotation, left);
    }
}
