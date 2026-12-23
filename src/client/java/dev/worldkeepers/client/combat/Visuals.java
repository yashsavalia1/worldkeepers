package dev.worldkeepers.client.combat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.worldkeepers.combat.CombatNet;
import dev.worldkeepers.combat.Vis;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/** Draws the shapes of {@link Vis}. */
final class Visuals {
    private static final class Shape {
        final CombatNet.Draw d;
        int age;

        Shape(CombatNet.Draw d) {
            this.d = d;
        }
    }

    private static final List<Shape> SHAPES = new ArrayList<>();
    private static final int WHITE = 0xFFFFFF;

    private Visuals() {}

    static void add(CombatNet.Draw d) {
        CombatClient.here();
        if (SHAPES.size() > 400) SHAPES.removeFirst();
        SHAPES.add(new Shape(d));
    }

    static void clear() {
        SHAPES.clear();
        HEARD.clear();
    }

    static void tick() {
        SHAPES.removeIf(s -> ++s.age > s.d.life());
    }

    static void render(WorldRenderContext ctx) {
        CombatClient.here();
        PoseStack pose = ctx.matrixStack();
        if (pose == null) return;
        loot(ctx, pose);
        if (SHAPES.isEmpty()) return;
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer vc = buffers.getBuffer(RenderType.debugQuads());
        Vec3 cam = ctx.camera().getPosition();
        float partial = ctx.tickCounter().getGameTimeDeltaPartialTick(false);
        for (Shape s : SHAPES) {
            CombatNet.Draw d = s.d;
            float age = s.age + partial, t = Mth.clamp(age / (d.life() + 1), 0, 1);
            pose.pushPose();
            pose.translate(d.pos().x - cam.x, d.pos().y - cam.y, d.pos().z - cam.z);
            pose.mulPose(Axis.YP.rotationDegrees(-d.yaw()));
            pose.mulPose(Axis.XP.rotationDegrees(d.pitch()));
            pose.mulPose(Axis.ZP.rotationDegrees(d.roll()));
            Matrix4f m = pose.last().pose();
            int c = d.color();
            switch (d.kind()) {
                case Vis.SLASH -> slash(vc, m, d.size(), d.width(), c, t);
                case Vis.RING -> {
                    float r = d.size() * (1 - (1 - t) * (1 - t));
                    band(vc, m, Math.max(0, r - .7f), r, 0, 0, a(c, 0), a(c, .75f * (1 - t)));
                    band(vc, m, r, r, 0, .5f * (1 - t), a(WHITE, .7f * (1 - t)), a(c, 0));
                }
                case Vis.DISC -> {
                    float in = Math.min(1, age / 4), fade = in * Math.min(1, (d.life() + 1 - age) / 6), r = d.size() * in;
                    band(vc, m, 0, r, 0, 0, a(c, .1f * fade), a(c, .32f * fade));
                    band(vc, m, r - .1f, r, .01f, .01f, a(c, .9f * fade), a(WHITE, .9f * fade));
                    band(vc, m, r, r, 0, .22f, a(c, .5f * fade), a(c, 0));
                }
                case Vis.ORB -> {
                    float fade = Math.min(1, age / 2) * Math.min(1, (d.life() + 1 - age) / 3), r = d.size() * (.92f + .08f * Mth.sin(age * .8f));
                    ball(vc, m, r, a(c, .32f * fade));
                    ball(vc, m, r * .62f, a(mix(c), .75f * fade));
                }
                case Vis.PILLAR -> {
                    // From inside it would only be a white wall.
                    if (d.pos().subtract(cam).horizontalDistance() < d.width() + .5 && cam.y < d.pos().y + d.size()) break;
                    float h = d.size() * Math.min(1, t * 4), w = d.width() * (1 - t);
                    band(vc, m, w, w * .7f, 0, h, a(c, .7f), a(c, 0));
                    band(vc, m, w * .5f, w * .3f, 0, h * .8f, a(WHITE, .85f), a(c, 0));
                }
                case Vis.WALL -> {
                    float fade = Math.min(1, age / 2) * Math.min(1, (d.life() + 1 - age) / 3), w = d.width() / 2, h = d.size();
                    quad(vc, m, -w, 0, 0, w, 0, 0, w, h, 0, -w, h, 0, a(c, .5f * fade), a(c, .1f * fade));
                    int n = Math.max(3, Math.round(d.width() * 1.6f));
                    for (int i = 0; i <= n; i++) {
                        float x = -w + 2 * w * i / n, top = h * (.8f + .25f * Mth.sin(i * 2.4f));
                        quad(vc, m, x - .13f, 0, -.05f, x + .13f, 0, -.05f, x + .07f, top, -.05f, x - .07f, top, -.05f, a(mix(c), .95f * fade), a(c, .6f * fade));
                    }
                }
                case Vis.BEAM -> beam(vc, m, d.size(), d.width() * (1 - t * .8f), c, 1 - t);
                default -> {}
            }
            pose.popPose();
        }
        buffers.endBatch(RenderType.debugQuads());
    }

    private static final java.util.Set<Integer> HEARD = new java.util.HashSet<>();

    /** A light over weapons and armour worth picking up, and a sound the first time it is seen. */
    private static void loot(WorldRenderContext ctx, PoseStack pose) {
        var mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Vec3 cam = ctx.camera().getPosition();
        float partial = ctx.tickCounter().getGameTimeDeltaPartialTick(false);
        var buffers = mc.renderBuffers().bufferSource();
        for (var e : mc.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, mc.player.getBoundingBox().inflate(48))) {
            int rarity = dev.worldkeepers.combat.Quirks.rarity(e.getItem());
            if (rarity == 0) continue;
            if (HEARD.size() > 500) HEARD.clear();
            if (HEARD.add(e.getId())) mc.level.playLocalSound(e.getX(), e.getY(), e.getZ(), dev.worldkeepers.core.Sounds.get(rarity > 2 ? "sfx.chest_rare" : "sfx.chest"), net.minecraft.sounds.SoundSource.PLAYERS, .8f, .9f + rarity * .1f, false);
            Vec3 at = e.getPosition(partial).subtract(cam);
            int c = dev.worldkeepers.combat.Quirks.COLORS[rarity];
            float breath = .8f + .2f * Mth.sin((e.tickCount + partial) * .12f), h = 1.5f + rarity * 1.6f;
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            Matrix4f m = pose.last().pose();
            VertexConsumer vc = buffers.getBuffer(RenderType.debugQuads());
            band(vc, m, .07f + .03f * rarity, .03f, .1f, h, a(c, .6f * breath), a(c, 0));
            band(vc, m, 0, .5f + .1f * rarity, .03f, .03f, a(c, .5f * breath), a(c, 0));
            pose.popPose();
        }
        buffers.endBatch(RenderType.debugQuads());
    }

    /** In front is +z. The head runs ahead, the tail follows. */
    private static void slash(VertexConsumer vc, Matrix4f m, float r, float arc, int c, float t) {
        float head = Math.min(1, t * 2.4f), tail = Math.max(0, (t - .3f) / .7f), fade = 1 - t * t;
        int n = Math.max(8, (int) (arc / 9));
        for (int i = 0; i < n; i++) {
            float u0 = Mth.lerp((float) i / n, tail, head), u1 = Mth.lerp((i + 1f) / n, tail, head);
            float a0 = (float) Math.toRadians(arc * (.5f - u0)), a1 = (float) Math.toRadians(arc * (.5f - u1));
            float b0 = Mth.sin(Mth.PI * i / n), b1 = Mth.sin(Mth.PI * (i + 1) / n), in0 = r * (1 - .36f * b0), in1 = r * (1 - .36f * b1);
            float s0 = Mth.sin(a0), c0 = Mth.cos(a0), s1 = Mth.sin(a1), c1 = Mth.cos(a1);
            int edge = a(mix(c), .95f * fade), inner = a(c, .05f), body = a(c, .8f * fade);
            v(vc, m, s0 * in0, 0, c0 * in0, inner);
            v(vc, m, s1 * in1, 0, c1 * in1, inner);
            v(vc, m, s1 * r, 0, c1 * r, body);
            v(vc, m, s0 * r, 0, c0 * r, body);
            // The edge stands up a little, so that it is seen from the side as well.
            float h0 = .09f * b0, h1 = .09f * b1;
            v(vc, m, s0 * r, -h0, c0 * r, edge);
            v(vc, m, s1 * r, -h1, c1 * r, edge);
            v(vc, m, s1 * r, h1, c1 * r, edge);
            v(vc, m, s0 * r, h0, c0 * r, edge);
        }
    }

    static void beam(VertexConsumer vc, Matrix4f m, float length, float w, int c, float fade) {
        for (int i = 0; i < 2; i++) {
            float x = i == 0 ? w / 2 : 0, y = i == 0 ? 0 : w / 2;
            quad(vc, m, -x, -y, 0, x, y, 0, x, y, length, -x, -y, length, a(c, .75f * fade), a(c, .55f * fade));
            quad(vc, m, -x * .4f, -y * .4f, 0, x * .4f, y * .4f, 0, x * .4f, y * .4f, length, -x * .4f, -y * .4f, length, a(WHITE, .9f * fade), a(WHITE, .6f * fade));
        }
    }

    /** A ring between two circles at two heights. */
    private static void band(VertexConsumer vc, Matrix4f m, float r0, float r1, float y0, float y1, int c0, int c1) {
        int n = 28;
        for (int i = 0; i < n; i++) {
            float a = Mth.TWO_PI * i / n, b = Mth.TWO_PI * (i + 1) / n;
            v(vc, m, Mth.sin(a) * r0, y0, Mth.cos(a) * r0, c0);
            v(vc, m, Mth.sin(b) * r0, y0, Mth.cos(b) * r0, c0);
            v(vc, m, Mth.sin(b) * r1, y1, Mth.cos(b) * r1, c1);
            v(vc, m, Mth.sin(a) * r1, y1, Mth.cos(a) * r1, c1);
        }
    }

    static void ball(VertexConsumer vc, Matrix4f m, float r, int c) {
        int rows = 6, n = 10;
        for (int j = 0; j < rows; j++) {
            float p0 = Mth.PI * (j / (float) rows - .5f), p1 = Mth.PI * ((j + 1) / (float) rows - .5f);
            float r0 = Mth.cos(p0) * r, r1 = Mth.cos(p1) * r, y0 = Mth.sin(p0) * r, y1 = Mth.sin(p1) * r;
            for (int i = 0; i < n; i++) {
                float a = Mth.TWO_PI * i / n, b = Mth.TWO_PI * (i + 1) / n;
                v(vc, m, Mth.sin(a) * r0, y0, Mth.cos(a) * r0, c);
                v(vc, m, Mth.sin(b) * r0, y0, Mth.cos(b) * r0, c);
                v(vc, m, Mth.sin(b) * r1, y1, Mth.cos(b) * r1, c);
                v(vc, m, Mth.sin(a) * r1, y1, Mth.cos(a) * r1, c);
            }
        }
    }

    private static void quad(VertexConsumer vc, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, int from, int to) {
        v(vc, m, x0, y0, z0, from);
        v(vc, m, x1, y1, z1, from);
        v(vc, m, x2, y2, z2, to);
        v(vc, m, x3, y3, z3, to);
    }

    static void v(VertexConsumer vc, Matrix4f m, float x, float y, float z, int argb) {
        vc.addVertex(m, x, y, z).setColor(argb);
    }

    static int a(int rgb, float alpha) {
        return Mth.clamp((int) (alpha * 255), 0, 255) << 24 | rgb & 0xFFFFFF;
    }

    /** Halfway to white. */
    static int mix(int rgb) {
        return (rgb >> 16 & 255) + 255 >> 1 << 16 | (rgb >> 8 & 255) + 255 >> 1 << 8 | (rgb & 255) + 255 >> 1;
    }
}
