package dev.worldkeepers.client.skills;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** A helper that is sent home is gone on the server at once. Here it still turns around and shrinks. */
final class Farewell {
    private static final int TICKS = 9;

    private static final class Gone {
        LivingEntity who;
        int age;
    }

    private static final List<Gone> ALL = new ArrayList<>();

    private Farewell() {}

    static void init() {
        ClientEntityEvents.ENTITY_UNLOAD.register((e, level) -> {
            var mc = Minecraft.getInstance();
            boolean helper = e instanceof dev.worldkeepers.combat.Helper || e instanceof dev.worldkeepers.skills.Helper h && !h.kind().equals("sleeper");
            if (!helper || level != mc.level || mc.player == null || e.distanceTo(mc.player) > 40 || ((LivingEntity) e).deathTime > 0) return;
            Gone g = new Gone();
            g.who = (LivingEntity) e;
            ALL.add(g);
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!mc.isPaused()) ALL.removeIf(g -> ++g.age >= TICKS || g.who.level() != mc.level);
        });
        WorldRenderEvents.AFTER_ENTITIES.register(Farewell::render);
    }

    private static void render(WorldRenderContext ctx) {
        PoseStack pose = ctx.matrixStack();
        if (ALL.isEmpty() || pose == null || ctx.consumers() == null) return;
        Minecraft mc = Minecraft.getInstance();
        Vec3 cam = ctx.camera().getPosition();
        float partial = ctx.tickCounter().getGameTimeDeltaPartialTick(false);
        for (Gone g : ALL) {
            LivingEntity e = g.who;
            if (e.level() != mc.level) continue;
            float t = Math.min(1, (g.age + partial) / TICKS), left = 1 - t * t;
            pose.pushPose();
            pose.translate(e.getX() - cam.x, e.getY() - cam.y + Mth.sin(t * Mth.PI) * .5, e.getZ() - cam.z);
            pose.mulPose(Axis.YP.rotationDegrees(t * t * 540));
            pose.scale(left, left, left);
            mc.getEntityRenderDispatcher().getRenderer(e).render(e, e.getYRot(), 1, pose, ctx.consumers(), LevelRenderer.getLightColor(mc.level, e.blockPosition()));
            pose.popPose();
        }
    }
}
