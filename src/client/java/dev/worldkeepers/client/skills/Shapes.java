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
    private static final int ROPE = 0xC9A26B, LURE = 0xE2573F, POST = 0xF5F0E6;
    private static final double[] HOOPS = {.35, 1};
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
        WorldRenderEvents.AFTER_ENTITIES.register(Shapes::bodies);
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
            if (body(s) != null) continue;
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

    /** Traps and paving are things, not lines. The server only sends their circle, see Archer.trap and Abilities.road. */
    private static String body(Shape s) {
        return switch (s.kind()) {
            case "road" -> "worldkeepers:road_slab";
            case "circle" -> s.color() == ROPE && s.r() < 3 ? "worldkeepers:trap_snare" : s.color() == LURE && s.r() < 1 ? "worldkeepers:trap_lure" : s.color() == POST && s.r() < 1 ? "worldkeepers:trap_post" : null;
            default -> null;
        };
    }

    private static void bodies(WorldRenderContext ctx) {
        PoseStack pose = ctx.matrixStack();
        if (ALL.isEmpty() || pose == null || ctx.consumers() == null) return;
        Minecraft mc = Minecraft.getInstance();
        Vec3 cam = ctx.camera().getPosition();
        float partial = ctx.tickCounter().getGameTimeDeltaPartialTick(false);
        for (Drawn d : ALL.values()) {
            Shape s = d.s;
            boolean trip = s.kind().equals("line") && s.r() < 1;
            String body = trip ? "worldkeepers:trap_post" : body(s);
            if (body == null) continue;
            float t = d.age + partial, in = Mth.clamp(t / 6, .05f, 1) * Mth.clamp((d.left - partial) / 6, .05f, 1), wide = 1, yaw = 0;
            if (s.kind().equals("road")) {
                yaw = (float) (Mth.atan2(-s.b().x, s.b().z) * Mth.RAD_TO_DEG);
                wide = s.r() / 1.3f;
            } else if (s.color() == ROPE) wide = s.r() / 1.6f;
            thing(mc, pose, ctx, body, s.a(), cam, in, wide, yaw, t);
            if (trip) thing(mc, pose, ctx, body, s.b(), cam, in, wide, yaw, t);
        }
    }

    private static void thing(Minecraft mc, PoseStack pose, WorldRenderContext ctx, String body, Vec3 at, Vec3 cam, float in, float wide, float yaw, float t) {
        pose.pushPose();
        pose.translate(at.x - cam.x, at.y - cam.y + .01, at.z - cam.z);
        pose.scale(wide, in, wide);
        dev.worldkeepers.client.mob.MobClient.draw(body, pose, ctx.consumers(), net.minecraft.client.renderer.LevelRenderer.getLightColor(mc.level, net.minecraft.core.BlockPos.containing(at.x, at.y + .3, at.z)), t, 0, 0, yaw, -1);
        pose.popPose();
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

    /** Bars that taper to a point, on two hoops. */
    private static void cage(float r, float in, float a) {
        double h = 3.2 * in;
        for (int i = 0; i < 18; i++) {
            double p = Math.PI * 2 * i / 18, c = Math.cos(p), s = Math.sin(p), w = .07;
            for (int j = 0; j < 2; j++) {
                double x = j == 0 ? -s * w : c * w, z = j == 0 ? c * w : s * w;
                v(c * r - x, 0, s * r - z, .95f * a);
                v(c * r - x, h, s * r - z, .7f * a);
                v(c * r + x, h, s * r + z, .7f * a);
                v(c * r + x, 0, s * r + z, .95f * a);
                v(c * r - x * 2, h, s * r - z * 2, .9f * a);
                v(c * r, h + .45 * in, s * r, .9f * a);
                v(c * r, h + .45 * in, s * r, .9f * a);
                v(c * r + x * 2, h, s * r + z * 2, .9f * a);
            }
        }
        for (double y : HOOPS) {
            ring(r - .11, r + .11, h * y, .9f * a, .9f * a, 48, 0, 0);
            ring(r - .11, r + .11, h * y + .1, .7f * a, .7f * a, 48, 0, 0);
        }
        ring(0, r, .04, .02f * a, .22f * a, 48, 0, 0);
    }

    /** Glass that shows at the rim, held by pencil ribs. A light runs up along them. */
    private static void dome(float r, float t, float a) {
        int up = 8, round = 24;
        for (int j = 0; j < up; j++) {
            double e0 = Math.PI / 2 * j / up, e1 = Math.PI / 2 * (j + 1) / up, c0 = Math.cos(e0) * r, c1 = Math.cos(e1) * r, y0 = Math.sin(e0) * r, y1 = Math.sin(e1) * r;
            float f0 = a * (.05f + .3f * (float) Math.pow(1 - j / (float) up, 2)), f1 = a * (.05f + .3f * (float) Math.pow(1 - (j + 1) / (float) up, 2));
            float run = .45f + .5f * Math.max(0, 1 - Math.abs(t * .12f % 5 - j * .5f));
            for (int i = 0; i < round; i++) {
                double p = Math.PI * 2 * i / round, q = Math.PI * 2 * (i + 1) / round;
                v(Math.cos(p) * c0, y0, Math.sin(p) * c0, f0);
                v(Math.cos(p) * c1, y1, Math.sin(p) * c1, f1);
                v(Math.cos(q) * c1, y1, Math.sin(q) * c1, f1);
                v(Math.cos(q) * c0, y0, Math.sin(q) * c0, f0);
                if (i % 2 != 0) continue;
                // Every second row of ribs leans the other way, so that they cross into diamonds.
                for (int lean = -1; lean <= 1; lean += 2) {
                    double m0 = p + lean * Math.PI * 2 / round * j / 2, m1 = p + lean * Math.PI * 2 / round * (j + 1) / 2, w0 = .035 * r / Math.max(.4, c0), w1 = .035 * r / Math.max(.4, c1);
                    if (j == up - 1) continue;
                    v(Math.cos(m0 - w0 / 2) * c0 * 1.004, y0, Math.sin(m0 - w0 / 2) * c0 * 1.004, run * a);
                    v(Math.cos(m1 - w1 / 2) * c1 * 1.004, y1, Math.sin(m1 - w1 / 2) * c1 * 1.004, run * a);
                    v(Math.cos(m1 + w1 / 2) * c1 * 1.004, y1, Math.sin(m1 + w1 / 2) * c1 * 1.004, run * a);
                    v(Math.cos(m0 + w0 / 2) * c0 * 1.004, y0, Math.sin(m0 + w0 / 2) * c0 * 1.004, run * a);
                }
            }
        }
        double top = Math.PI / 2 * (up - 1) / up;
        ring(Math.cos(top) * r - .06, Math.cos(top) * r + .06, Math.sin(top) * r, .9f * a, .9f * a, 24, 0, 0);
        ring(r - .1, r, .06, .95f * a, .95f * a, 64, 0, 0);
        ring(r + .06, r + .5, .05, .35f * a, 0, 64, 0, 0);
        ring(r - .34, r - .28, .06, .7f * a, .7f * a, 60, t * .012, 3);
    }

    /** A guard line: a light curtain and pencil spears that lean on each other. */
    private static void wall(Vec3 d, float h, float t, float a) {
        if (h < 1) {
            // The rope of a tripline.
            quad(d, .2, .26, a, a);
            quad(d, .22, .24, a * .5f, a * .5f);
            return;
        }
        quad(d, 0, h, (.2f + .06f * Mth.sin(t * .25f)) * a, 0);
        quad(d, 0, .08, a, a);
        double len = Math.max(.1, d.horizontalDistance()), ux = d.x / len, uz = d.z / len;
        int n = Math.max(2, (int) (len / .9));
        for (int i = 0; i <= n; i++) {
            double at = len * i / n, y = d.y * i / n, lean = i % 2 == 0 ? .24 : -.24, w = .05;
            double x0 = ux * (at - lean), z0 = uz * (at - lean), x1 = ux * (at + lean), z1 = uz * (at + lean);
            v(x0 - ux * w, y, z0 - uz * w, .95f * a);
            v(x1 - ux * w, y + h, z1 - uz * w, .8f * a);
            v(x1 + ux * w, y + h, z1 + uz * w, .8f * a);
            v(x0 + ux * w, y, z0 + uz * w, .95f * a);
            v(x1 - ux * w * 3, y + h, z1 - uz * w * 3, a);
            v(x1 + ux * lean * .2, y + h + .36, z1 + uz * lean * .2, a);
            v(x1 + ux * lean * .2, y + h + .36, z1 + uz * lean * .2, a);
            v(x1 + ux * w * 3, y + h, z1 + uz * w * 3, a);
        }
        quad(d, h * .55, h * .55 + .06, .8f * a, .8f * a);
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
