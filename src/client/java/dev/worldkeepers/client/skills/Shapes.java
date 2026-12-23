package dev.worldkeepers.client.skills;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import dev.worldkeepers.skills.SkillNet.Shape;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.LinkedHashMap;
import java.util.Map;

/** Chalk and pencil lines in the world: circles, domes, lines, marks. */
final class Shapes {
    private static final class Drawn {
        Shape s;
        int age, left;
    }

    private static final Map<Integer, Drawn> ALL = new LinkedHashMap<>();
    private static BufferBuilder out;
    private static Matrix4f m;
    private static int rgb;
    /** Fight.leave clears zones only for players still near them in the world one left. */
    private static Object world;

    private Shapes() {}

    static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!mc.isPaused()) {
                here();
                ALL.values().removeIf(d -> {
                    d.age++;
                    return --d.left <= 0;
                });
            }
        });
        WorldRenderEvents.AFTER_TRANSLUCENT.register(Shapes::render);
    }

    private static void here() {
        Object now = Minecraft.getInstance().level;
        if (now == world) return;
        ALL.clear();
        world = now;
    }

    static void clear() {
        ALL.clear();
        world = null;
    }

    static void add(Shape s) {
        here();
        if (s.ticks() <= 0) {
            ALL.remove(s.id());
            return;
        }
        Drawn d = ALL.computeIfAbsent(s.id(), k -> new Drawn());
        d.s = s;
        d.left = s.ticks();
    }

    private static void render(WorldRenderContext ctx) {
        PoseStack pose = ctx.matrixStack();
        here();
        if (ALL.isEmpty() || pose == null) return;
        Minecraft mc = Minecraft.getInstance();
        Vec3 cam = ctx.camera().getPosition();
        float partial = ctx.tickCounter().getGameTimeDeltaPartialTick(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        for (Drawn d : ALL.values()) {
            Shape s = d.s;
            Vec3 at = s.a();
            if (s.entity() != 0) {
                Entity e = mc.level.getEntity(s.entity());
                if (e == null) continue;
                at = e.getPosition(partial).add(at);
            }
            pose.pushPose();
            pose.translate(at.x - cam.x, at.y - cam.y, at.z - cam.z);
            float t = d.age + partial, in = Mth.clamp(t / 6, .1f, 1), fade = Mth.clamp((d.left - partial) / 8, 0, 1);
            rgb = s.color() & 0xFFFFFF;
            if (s.kind().equals("text")) {
                text(ctx, pose, s.text(), fade);
                RenderSystem.setShader(GameRenderer::getPositionColorShader);
                RenderSystem.enableBlend();
                RenderSystem.disableCull();
                RenderSystem.depthMask(false);
                pose.popPose();
                continue;
            }
            boolean through = s.kind().equals("mark") || s.kind().equals("box");
            if (through) RenderSystem.disableDepthTest();
            else RenderSystem.enableDepthTest();
            if (s.kind().equals("mark")) pose.mulPose(ctx.camera().rotation());
            m = pose.last().pose();
            out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            switch (s.kind()) {
                case "circle" -> circle(s.r() * in, t, fade);
                case "cage" -> cage(s.r(), in, fade);
                case "dome" -> dome(s.r() * in, t, fade);
                case "line" -> wall(s.b().subtract(s.a()), s.r() * in, t, fade);
                case "crack" -> crack(s.r() * in, s.id(), fade);
                case "road" -> road(s.b(), s.r() * in, fade);
                case "mark" -> mark(s.r(), t, fade);
                case "box" -> box(s.r(), .8f * fade * (.75f + .25f * Mth.sin(t * .3f)));
                default -> {}
            }
            MeshData mesh = out.build();
            if (mesh != null) BufferUploader.drawWithShader(mesh);
            pose.popPose();
        }
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void v(double x, double y, double z, float a) {
        out.addVertex(m, (float) x, (float) y, (float) z).setColor(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) (Mth.clamp(a, 0, 1) * 255));
    }

    private static void ring(double r0, double r1, double y, float a0, float a1, int steps, double turn, int skip) {
        for (int i = 0; i < steps; i++) {
            if (skip > 0 && i % skip == 0) continue;
            double p = turn + Math.PI * 2 * i / steps, q = turn + Math.PI * 2 * (i + 1) / steps;
            v(Math.cos(p) * r0, y, Math.sin(p) * r0, a0);
            v(Math.cos(p) * r1, y, Math.sin(p) * r1, a1);
            v(Math.cos(q) * r1, y, Math.sin(q) * r1, a1);
            v(Math.cos(q) * r0, y, Math.sin(q) * r0, a0);
        }
    }

    private static void circle(float r, float t, float a) {
        ring(0, r, .05, .06f * a, .2f * a, 48, 0, 0);
        ring(r - .1, r, .06, .95f * a, .95f * a, 64, 0, 0);
        if (r < 1.2) return;
        ring(r - .42, r - .36, .06, .8f * a, .8f * a, 60, t * .015, 3);
        ring(r * .45, r * .45 + .05, .06, .6f * a, .6f * a, 48, -t * .02, 4);
        for (int i = 0; i < 6; i++) {
            double p = -t * .02 + Math.PI * i / 3;
            stroke(Math.cos(p) * r * .45, Math.sin(p) * r * .45, Math.cos(p + 2.094) * r * .45, Math.sin(p + 2.094) * r * .45, .025, .6f * a);
        }
    }

    /** A pencil line on the ground. */
    private static void stroke(double x0, double z0, double x1, double z1, double w, float a) {
        double dx = x1 - x0, dz = z1 - z0, len = Math.max(.001, Math.hypot(dx, dz)), nx = -dz / len * w, nz = dx / len * w;
        v(x0 + nx, .06, z0 + nz, a);
        v(x1 + nx, .06, z1 + nz, a);
        v(x1 - nx, .06, z1 - nz, a);
        v(x0 - nx, .06, z0 - nz, a);
    }

    private static void cage(float r, float in, float a) {
        double h = 3.2 * in;
        for (int i = 0; i < 20; i++) {
            double p = Math.PI * 2 * i / 20, q = p + .05;
            v(Math.cos(p) * r, 0, Math.sin(p) * r, .95f * a);
            v(Math.cos(p) * r, h, Math.sin(p) * r, .5f * a);
            v(Math.cos(q) * r, h, Math.sin(q) * r, .5f * a);
            v(Math.cos(q) * r, 0, Math.sin(q) * r, .95f * a);
        }
        ring(r - .12, r + .05, h, .9f * a, .9f * a, 48, 0, 0);
    }

    private static void dome(float r, float t, float a) {
        for (int j = 0; j < 6; j++) for (int i = 0; i < 24; i++) {
            double e0 = Math.PI / 2 * j / 6, e1 = Math.PI / 2 * (j + 1) / 6, p = Math.PI * 2 * i / 24, q = Math.PI * 2 * (i + 1) / 24;
            float f = (i + j) % 2 == 0 ? .1f : .2f + .06f * Mth.sin(t * .2f + i);
            v(Math.cos(p) * Math.cos(e0) * r, Math.sin(e0) * r, Math.sin(p) * Math.cos(e0) * r, f * a);
            v(Math.cos(p) * Math.cos(e1) * r, Math.sin(e1) * r, Math.sin(p) * Math.cos(e1) * r, f * a);
            v(Math.cos(q) * Math.cos(e1) * r, Math.sin(e1) * r, Math.sin(q) * Math.cos(e1) * r, f * a);
            v(Math.cos(q) * Math.cos(e0) * r, Math.sin(e0) * r, Math.sin(q) * Math.cos(e0) * r, f * a);
        }
        ring(r - .1, r, .06, .9f * a, .9f * a, 64, 0, 0);
    }

    private static void wall(Vec3 d, float h, float t, float a) {
        float pulse = .28f + .1f * Mth.sin(t * .25f);
        quad(d, 0, h, pulse * a, .04f * a);
        quad(d, 0, .07, a, a);
        quad(d, h - .05, h, .8f * a, .8f * a);
    }

    private static void quad(Vec3 d, double y0, double y1, float a0, float a1) {
        v(0, y0, 0, a0);
        v(0, y1, 0, a1);
        v(d.x, d.y + y1, d.z, a1);
        v(d.x, d.y + y0, d.z, a0);
    }

    private static void crack(float r, int seed, float a) {
        RandomSource random = RandomSource.create(seed);
        for (int i = 0; i < 9; i++) {
            double p = Math.PI * 2 * i / 9 + random.nextDouble() * .4, x = 0, z = 0;
            for (int j = 1; j <= 5; j++) {
                p += random.nextDouble() * .9 - .45;
                double nx = x + Math.cos(p) * r / 5, nz = z + Math.sin(p) * r / 5;
                stroke(x, z, nx, nz, .11 - j * .015, .9f * a);
                x = nx;
                z = nz;
            }
        }
    }

    private static void road(Vec3 dir, float r, float a) {
        Vec3 side = new Vec3(-dir.z, 0, dir.x);
        for (int i = -2; i <= 2; i++) {
            double o = i * r * .4;
            stroke(side.x * o - dir.x * .8, side.z * o - dir.z * .8, side.x * o + dir.x * .8, side.z * o + dir.z * .8, i == 0 ? .05 : .22, (i == 0 ? .9f : .4f) * a);
        }
    }

    /** Faces the camera: a small ring with four ticks. */
    private static void mark(float r, float t, float a) {
        double q = r * (1 + .08 * Math.sin(t * .4));
        for (int i = 0; i < 24; i++) {
            double p = Math.PI * 2 * i / 24, n = Math.PI * 2 * (i + 1) / 24;
            v(Math.cos(p) * q * .8, Math.sin(p) * q * .8, 0, a);
            v(Math.cos(p) * q, Math.sin(p) * q, 0, a);
            v(Math.cos(n) * q, Math.sin(n) * q, 0, a);
            v(Math.cos(n) * q * .8, Math.sin(n) * q * .8, 0, a);
        }
        for (int i = 0; i < 4; i++) {
            double p = Math.PI / 2 * i + t * .05, c = Math.cos(p), s = Math.sin(p), w = r * .07;
            v(c * q * .5 - s * w, s * q * .5 + c * w, 0, a);
            v(c * q * 1.3 - s * w, s * q * 1.3 + c * w, 0, a);
            v(c * q * 1.3 + s * w, s * q * 1.3 - c * w, 0, a);
            v(c * q * .5 + s * w, s * q * .5 - c * w, 0, a);
        }
    }

    private static void box(float n, float a) {
        double[][] c = {{0, 0, 0}, {n, 0, 0}, {n, n, 0}, {0, n, 0}, {0, 0, n}, {n, 0, n}, {n, n, n}, {0, n, n}};
        int[][] faces = {{0, 1, 2, 3}, {4, 5, 6, 7}, {0, 1, 5, 4}, {3, 2, 6, 7}, {0, 3, 7, 4}, {1, 2, 6, 5}};
        for (int[] f : faces) for (int i : f) v(c[i][0], c[i][1], c[i][2], a * .3f);
    }

    private static void text(WorldRenderContext ctx, PoseStack pose, String text, float a) {
        Font font = Minecraft.getInstance().font;
        pose.mulPose(ctx.camera().rotation());
        pose.scale(.025f, -.025f, .025f);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        int y = 0;
        for (var line : font.split(net.minecraft.network.chat.Component.literal(text), 150)) {
            font.drawInBatch(line, -font.width(line) / 2f, y, (int) Math.max(16, 255 * a) << 24 | rgb, false, pose.last().pose(), buffers, Font.DisplayMode.SEE_THROUGH, 0xA0202830, LightTexture.FULL_BRIGHT);
            y += 10;
        }
        buffers.endBatch();
    }
}
