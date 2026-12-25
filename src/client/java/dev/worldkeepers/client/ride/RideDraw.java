package dev.worldkeepers.client.ride;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.worldkeepers.client.mob.MobClient;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.ride.Mount;
import dev.worldkeepers.ride.Physics;
import dev.worldkeepers.ride.RideNet;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Wings, ropes and the carpet that unrolls under a running chair. */
final class RideDraw {
    private RideDraw() {}

    static void render(WorldRenderContext ctx) {
        Minecraft mc = Minecraft.getInstance();
        PoseStack pose = ctx.matrixStack();
        if (pose == null || mc.level == null) return;
        float partial = ctx.tickCounter().getGameTimeDeltaPartialTick(false);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Vec3 cam = ctx.camera().getPosition();
        for (Player p : mc.level.players()) {
            String mode = RideClient.mode(p);
            if (mode.isEmpty() || p.isSpectator()) continue;
            boolean me = p == mc.player;
            RideNet.Pose o = RideClient.OTHERS.get(p.getId());
            if (!me && o == null) continue;
            Vec3 at = p.getPosition(partial);
            int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing(at.x, at.y + 1, at.z));
            if (mode.equals("glide")) {
                CompoundTag belt = Keeper.local.getCompound("ride");
                wing(p, me ? belt.getInt("glider") : o.level(), cloth(me ? StableScreen.tint() : o.tint()), me && !ctx.camera().isDetached(), me ? RideClient.tilt(partial) : Mth.clamp(Mth.wrapDegrees(p.getYRot() - p.yRotO) * 2, -20, 20), at.subtract(cam), partial, pose, buffers, light);
            } else if (mode.equals("swing")) {
                Entity e = mc.level.getEntity(me ? Motion.target : o.target());
                Vec3 to = e != null ? e.getPosition(partial).add(0, e.getBbHeight() / 2, 0) : me ? Motion.anchor : o.at();
                rope(p, me && !ctx.camera().isDetached(), at, to, Math.min(1, (RideClient.age(p) + partial) / 3), cam, partial, pose, buffers, light);
            }
        }
        for (Entity e : mc.level.entitiesForRendering()) if (e instanceof Mount m && !m.carpet.isEmpty()) carpet(m, cam, partial, pose, buffers);
        buffers.endBatch();
    }

    /** Seen from below a wing lies in its own shade. Light shines through cloth, so the colour is a little lighter than its dye. */
    private static int cloth(int rgb) {
        return net.minecraft.util.FastColor.ARGB32.lerp(.15f, 0xFF000000 | rgb, -1);
    }

    private static void wing(Player p, int level, int tint, boolean inside, float tilt, Vec3 at, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float open = Mth.clamp((RideClient.age(p) + partial) / 5, 0, 1), age = p.tickCount + partial;
        pose.pushPose();
        pose.translate(at.x, at.y + 2.3, at.z);
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partial, p.yRotO, p.getYRot())));
        // Own eyes hang right below it: ahead and higher, so that the sail frames the view and the bar stays out of it.
        if (inside) pose.translate(0, .45, .75);
        pose.mulPose(Axis.XP.rotationDegrees(Mth.clamp(Mth.lerp(partial, p.xRotO, p.getXRot()) * .45f, -20, 40) + Mth.sin(age * .5f) * .8f));
        pose.mulPose(Axis.ZP.rotationDegrees(tilt * 1.8f + Mth.sin(age * .23f) * 1.5f));
        pose.scale(.25f + .75f * open, 1, 1);
        MobClient.draw("worldkeepers:glider_" + Mth.clamp(level, 1, Physics.WINGS), pose, buffers, light, age, 0, 0, 0, tint);
        pose.popPose();
    }

    private static void rope(Player p, boolean inside, Vec3 at, Vec3 to, float out, Vec3 cam, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float yaw = Mth.rotLerp(partial, p.yRotO, p.getYRot());
        Vec3 side = Vec3.directionFromRotation(0, yaw + 90), ahead = Vec3.directionFromRotation(0, yaw);
        Vec3 hand = inside ? at.add(0, 1.32, 0).add(side.scale(.32)).add(ahead.scale(.35)) : at.add(0, 1.95, 0).add(side.scale(.32)).add(ahead.scale(.1)), tip = hand.lerp(to, out);
        Vec3 d = tip.subtract(hand);
        if (d.lengthSqr() < .01) return;
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f m = pose.last().pose();
        VertexConsumer vc = buffers.getBuffer(RenderType.debugQuads());
        Vec3 n = d.normalize(), a = n.cross(new Vec3(0, 1, 0));
        a = (a.lengthSqr() < .01 ? new Vec3(1, 0, 0) : a.normalize()).scale(.03);
        Vec3 b = n.cross(a);
        double sag = (1 - out) * .8 + .04 * d.length() * .2;
        int parts = 14;
        for (int i = 0; i < parts; i++) {
            float t0 = i / (float) parts, t1 = (i + 1) / (float) parts;
            Vec3 u = hand.add(d.scale(t0)).subtract(0, Math.sin(t0 * Math.PI) * sag, 0), v = hand.add(d.scale(t1)).subtract(0, Math.sin(t1 * Math.PI) * sag, 0);
            int c = i % 2 == 0 ? 0xFFB89868 : 0xFF97784C;
            strip(vc, m, u, v, a, c);
            strip(vc, m, u, v, b, c);
        }
        pose.popPose();
        pose.pushPose();
        pose.translate(tip.x - cam.x, tip.y - cam.y, tip.z - cam.z);
        pose.mulPose(Axis.YP.rotationDegrees((float) (Mth.atan2(d.x, d.z) * Mth.RAD_TO_DEG)));
        pose.mulPose(Axis.XP.rotationDegrees((float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG)));
        MobClient.draw("worldkeepers:hook_head", pose, buffers, light, 0, 0, 0, 0, -1);
        pose.popPose();
    }

    private static void strip(VertexConsumer vc, Matrix4f m, Vec3 u, Vec3 v, Vec3 w, int color) {
        quad(vc, m, u.subtract(w), u.add(w), v.add(w), v.subtract(w), color);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color) {
        for (Vec3 v : new Vec3[]{a, b, c, d}) vc.addVertex(m, (float) v.x, (float) v.y, (float) v.z).setColor(color);
        for (Vec3 v : new Vec3[]{d, c, b, a}) vc.addVertex(m, (float) v.x, (float) v.y, (float) v.z).setColor(color);
    }

    private static void carpet(Mount m, Vec3 cam, float partial, PoseStack pose, MultiBufferSource buffers) {
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f mat = pose.last().pose();
        VertexConsumer vc = buffers.getBuffer(RenderType.debugQuads());
        Vec3 before = null, side = null;
        int i = 0, n = m.carpet.size() + 1;
        var all = new java.util.ArrayList<>(m.carpet);
        if (m.acts()) all.add(m.getPosition(partial).add(Vec3.directionFromRotation(0, m.getYRot()).scale(1.2)));
        for (Vec3 v : all) {
            i++;
            if (before != null && v.distanceToSqr(before) > .001) {
                Vec3 d = v.subtract(before).multiply(1, 0, 1);
                if (d.lengthSqr() < 1e-6) continue;
                Vec3 s = d.normalize().yRot(Mth.HALF_PI).scale(.95), old = side == null ? s : side;
                int alpha = Math.min(255, i * 22);
                double wave = Math.sin((m.tickCount + partial - i) * .5) * .04, wave0 = Math.sin((m.tickCount + partial - i + 1) * .5) * .04;
                Vec3 a = before.add(0, wave0 - .06, 0), b = v.add(0, wave - .06, 0);
                quad(vc, mat, a.subtract(old), a.add(old), b.add(s), b.subtract(s), alpha << 24 | 0x8A2434);
                for (int e = -1; e <= 1; e += 2) quad(vc, mat, a.add(old.scale(e)).add(0, .01, 0), a.add(old.scale(e * .84)).add(0, .01, 0), b.add(s.scale(e * .84)).add(0, .01, 0), b.add(s.scale(e)).add(0, .01, 0), alpha << 24 | 0xD8A840);
                side = s;
            }
            before = v;
        }
        pose.popPose();
    }
}
