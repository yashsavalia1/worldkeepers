package dev.worldkeepers.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.worldkeepers.client.ui.UiOptions;
import dev.worldkeepers.mob.Danger;
import dev.worldkeepers.mob.Danger.Shape;
import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.LinkedHashMap;
import java.util.Map;

/** Paints danger onto the ground: pale at first, filling up, white at the hit. Follows steps and slopes block by block. */
final class Decals {
    private static final class Live {
        final Shape s;
        final int total;
        int age;
        final Long2FloatOpenHashMap floor = new Long2FloatOpenHashMap();
        int floorY = Integer.MIN_VALUE;

        Live(Shape s, int age) {
            this.s = s;
            this.age = age;
            total = age + s.total();
        }
    }

    private static final Map<Integer, Live> LIVE = new LinkedHashMap<>();
    private static final int SAFE = 0x40FF80, CLEAR_DANGER = 0xFFB000, CLEAR_SAFE = 0x3C78FF;

    private Decals() {}

    static void add(Shape s) {
        Live old = LIVE.remove(s.id());
        // A locked shape goes on filling where the following one was.
        if (s.total() > 0) LIVE.put(s.id(), new Live(s, old == null ? 0 : old.age));
    }

    static void clear() {
        LIVE.clear();
    }

    static void tick() {
        LIVE.values().removeIf(l -> ++l.age > l.total + l.s.hold() + (l.s.kind() == Danger.WAVE ? 0 : 4));
    }

    // Per frame.
    private static VertexConsumer out;
    private static Matrix4f matrix;
    private static Vec3 cam;
    private static ClientLevel level;
    private static Live live;
    private static double base;

    /** Whoever stands in it sees it at the borders of the screen too, stronger as the hit comes closer. */
    static void hud(GuiGraphics g, float partial) {
        var p = Minecraft.getInstance().player;
        if (LIVE.isEmpty() || p == null || p.isSpectator() || Minecraft.getInstance().options.hideGui) return;
        float most = 0;
        int color = 0;
        for (Live l : LIVE.values()) {
            float left = l.total - l.age - partial, f = left < 0 ? 0 : 1 - left / Math.max(1, l.total);
            if (f <= most || l.s.color() == SAFE || !inside(l.s, p.position())) continue;
            most = f;
            color = color(l.s);
        }
        if (most > 0) Screenplay.edge(g, g.guiWidth(), g.guiHeight(), color, .15f + most * .6f);
    }

    private static boolean inside(Shape s, Vec3 q) {
        Entity e = s.attach() < 0 ? null : Minecraft.getInstance().level.getEntity(s.attach());
        Vec3 c = e == null ? s.at().getFirst() : e.position();
        if (Math.abs(q.y - c.y) > 6) return false;
        double dx = q.x - c.x, dz = q.z - c.z, d = Math.hypot(dx, dz), yaw = s.yaw() + (e instanceof LivingEntity b ? b.yBodyRot : 0);
        return switch (s.kind()) {
            case Danger.RING -> d <= s.a() && s.total() > 4;
            case Danger.LINE -> {
                Vec3 v = Vec3.directionFromRotation(0, (float) yaw);
                double along = dx * v.x + dz * v.z;
                yield along > 0 && along <= s.a() && Math.abs(dx * v.z - dz * v.x) <= s.b() / 2 + .3;
            }
            case Danger.CONE -> d <= s.a() && Math.abs(Mth.wrapDegrees((float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG - 90 - yaw))) <= s.b() / 2;
            case Danger.SPOTS -> s.at().stream().anyMatch(v -> Math.hypot(v.x - q.x, v.z - q.z) <= s.a() + .3);
            case Danger.SAFE -> d <= s.a() && s.at().stream().skip(1).noneMatch(v -> Math.hypot(v.x - q.x, v.z - q.z) < s.b());
            default -> false;
        };
    }

    private static boolean plain() {
        return UiOptions.now.clearWarnings;
    }

    private static int color(Shape s) {
        return plain() ? CLEAR_DANGER : s.color();
    }

    private static int safe() {
        return plain() ? CLEAR_SAFE : SAFE;
    }

    static void render(WorldRenderContext ctx) {
        PoseStack pose = ctx.matrixStack();
        if (LIVE.isEmpty() || pose == null || (level = Minecraft.getInstance().level) == null) return;
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        cam = ctx.camera().getPosition();
        float partial = ctx.tickCounter().getGameTimeDeltaPartialTick(false);
        matrix = pose.last().pose();
        for (Live l : LIVE.values()) {
            live = l;
            out = buffers.getBuffer(RenderType.debugQuads());
            shape(l, partial);
            if (!l.s.look().isEmpty()) falling(l, partial, pose, buffers);
        }
        buffers.endBatch(RenderType.debugQuads());
        buffers.endBatch();
    }

    private static int rgba(int rgb, float alpha) {
        return (int) (Mth.clamp(alpha, 0, 1) * 255) << 24 | rgb & 0xFFFFFF;
    }

    private static void shape(Live l, float partial) {
        Shape s = l.s;
        float t = l.age + partial, f = Mth.clamp(t / l.total, 0, 1);
        Vec3 at = s.at().getFirst();
        double yaw = s.yaw();
        Entity e = s.attach() < 0 ? null : level.getEntity(s.attach());
        if (e != null) {
            at = e.getPosition(partial);
            if (e instanceof LivingEntity b && s.kind() != Danger.RING && s.kind() != Danger.BEAM) yaw += Mth.rotLerp(partial, b.yBodyRotO, b.yBodyRot);
            // Floor heights depend on the column and the integer Y the search starts from.
            int y = Mth.floor(at.y);
            if (l.floorY != Integer.MIN_VALUE && l.floorY != y) l.floor.clear();
            l.floorY = y;
        }
        base = at.y;
        if (at.distanceToSqr(cam) > 80 * 80) return;
        float over = t - l.total, pale = .24f, full = .5f, edge = 1;
        int color = color(s);
        if (over > 0) {
            float fade = s.hold() > 0 ? 1 - Mth.clamp((over - s.hold()) / 4, 0, 1) : 1 - over / 4;
            boolean flash = s.hold() == 0 || over < 3;
            if (flash) color = 0xFFFFFF;
            pale = 0;
            full = (flash ? .75f : .32f + Mth.sin(t * .35f) * .08f) * fade;
            edge *= fade;
        } else {
            // A soft beat that gets faster towards the hit.
            full += Mth.sin(t * t / l.total * 1.1f) * .1f;
            float in = Math.min(1, t / 4);
            pale *= in;
            edge *= in;
        }
        switch (s.kind()) {
            case Danger.RING -> ring(at, s.a(), f, color, pale, full, edge);
            case Danger.SPOTS -> {
                for (Vec3 p : s.at()) {
                    base = p.y;
                    ring(p, s.a(), f, color, pale, full, edge);
                }
            }
            case Danger.LINE -> {
                Vec3 d = Vec3.directionFromRotation(0, (float) yaw), n = new Vec3(-d.z, 0, d.x).scale(s.b() / 2);
                if (pale > 0) poly(0, rgba(color, pale), quad(at, d, n, 0, s.a()));
                poly(1, rgba(color, full), quad(at, d, n, 0, s.a() * f));
                outline(rgba(color, edge), quad(at, d, n, 0, s.a()));
                if (s.b() > 1) curtain(quad(at, d, n, 0, s.a()), color, edge * (.25f + .35f * f));
                // Chevrons run ahead and show the way.
                if (s.b() > 1 && over <= 0) for (float q = t * .25f % 2; q < s.a() - .8; q += 2) {
                    Vec3 c = at.add(d.scale(q));
                    double w = .32;
                    for (int k = -1; k <= 1; k += 2) {
                        Vec3 tip = c.add(d.scale(.55)), out = c.add(n.scale(k * .75));
                        poly(2, rgba(0xFFFFFF, .4f), new double[]{tip.x, tip.z, out.x, out.z, out.x + d.x * w, out.z + d.z * w, tip.x + d.x * w, tip.z + d.z * w});
                    }
                }
            }
            case Danger.CONE -> {
                double half = Math.min(s.b(), 360) / 2;
                // Wider than a half circle is not convex any more.
                int slices = half > 80 ? 4 : half > 45 ? 2 : 1;
                for (int i = 0; i < slices; i++) {
                    double a0 = yaw - half + 2 * half * i / slices, a1 = yaw - half + 2 * half * (i + 1) / slices;
                    if (pale > 0) poly(0, rgba(color, pale), fan(at, s.a(), a0, a1));
                    poly(1, rgba(color, full), fan(at, s.a() * f, a0, a1));
                }
                arc(at, s.a(), yaw - half, yaw + half, rgba(color, edge));
                if (half < 178) for (double a : new double[]{yaw - half, yaw + half}) {
                    Vec3 d = Vec3.directionFromRotation(0, (float) a);
                    poly(2, rgba(DARK, edge * .6f), quad(at, d, new Vec3(-d.z, 0, d.x).scale(.15), 0, s.a()));
                    poly(3, rgba(color, edge), quad(at, d, new Vec3(-d.z, 0, d.x).scale(.07), 0, s.a()));
                }
                hem(at, s.a(), yaw - half, yaw + half, color, edge * (.25f + .35f * f));
            }
            case Danger.SAFE -> {
                double r = s.a();
                float alpha = over > 0 ? full : pale + full * f;
                for (int x = Mth.floor(at.x - r); x <= at.x + r; x++) for (int z = Mth.floor(at.z - r); z <= at.z + r; z++) {
                    double cx = x + .5, cz = z + .5;
                    if (Math.hypot(cx - at.x, cz - at.z) > r) continue;
                    boolean hole = false;
                    for (int i = 1; i < s.at().size(); i++) hole |= Math.hypot(cx - s.at().get(i).x, cz - s.at().get(i).z) < s.b();
                    if (!hole) poly(1, rgba(color, alpha), new double[]{x, z, x + 1, z, x + 1, z + 1, x, z + 1});
                }
                for (int i = 1; i < s.at().size(); i++) {
                    base = s.at().get(i).y;
                    ring(s.at().get(i), s.b(), .5f + Mth.sin(t * .4f) * .3f, safe(), .3f, .35f, 1);
                    column(s.at().get(i), s.b(), safe());
                }
            }
            case Danger.WAVE -> {
                double r = t * s.b();
                float fade = Mth.clamp((float) (s.a() - r) / 2, 0, 1);
                int n = Mth.clamp((int) (r * 5), 20, 72);
                for (int i = 0; i < n; i++) {
                    double a0 = Math.PI * 2 * i / n, a1 = Math.PI * 2 * (i + 1) / n, in = Math.max(0, r - .45), o = r + .45;
                    double[] q = {at.x + Math.cos(a0) * in, at.z + Math.sin(a0) * in, at.x + Math.cos(a0) * o, at.z + Math.sin(a0) * o, at.x + Math.cos(a1) * o, at.z + Math.sin(a1) * o, at.x + Math.cos(a1) * in, at.z + Math.sin(a1) * in};
                    poly(1, rgba(color, .7f * fade), q);
                    wall(at.x + Math.cos(a0) * r, at.z + Math.sin(a0) * r, at.x + Math.cos(a1) * r, at.z + Math.sin(a1) * r, .55f, rgba(color, .75f * fade), rgba(0xFFFFFF, 0));
                }
            }
            case Danger.BEAM -> {
                float q = Mth.clamp(over / Math.max(1, s.hold()), 0, 1);
                double y = yaw + s.b() * (q - .5);
                Vec3 d = Vec3.directionFromRotation(0, (float) y), n = new Vec3(-d.z, 0, d.x);
                poly(2, rgba(s.color(), .6f), quad(at, d, n.scale(.6), 0, s.a()));
                double h = e == null ? 1.2 : e.getBbHeight() * .55, start = e == null ? 0 : e.getBbWidth() * .45;
                Vec3 from = at.add(0, h, 0).add(d.scale(start)), to = at.add(0, Math.min(h, .9), 0).add(d.scale(s.a()));
                float w = .3f + Mth.sin(t * 1.7f) * .06f;
                bar(from, to, n, w * 1.7f, rgba(s.color(), .4f));
                bar(from, to, n, w, rgba(s.color(), .8f));
                bar(from, to, n, w * .45f, rgba(0xFFFFFF, 1));
            }
            default -> {}
        }
    }

    // --- things on the ground -----------------------------------------------------------------------------------------

    private static void ring(Vec3 c, double r, float f, int color, float pale, float full, float edge) {
        if (pale > 0) disc(0, c, r, rgba(color, pale));
        disc(1, c, r * f, rgba(color, full));
        arc(c, r, 0, 360, rgba(color, edge));
        hem(c, r, 0, 360, color, edge * (.25f + .35f * f));
    }

    private static final int DARK = 0x0A0808;

    /** Hard and white for those who asked for clear warnings. */
    private static int rim(int color) {
        return plain() ? color | 0xFFFFFF : color;
    }

    /** A low glowing hem that shows the border in tall grass, on dark ground and from far away. */
    private static void hem(Vec3 c, double r, double from, double to, int color, float alpha) {
        int n = Math.max(4, (int) ((to - from) / 360 * Mth.clamp(r * 5, 16, 48)));
        for (int i = 0; i < n; i++) {
            Vec3 a = Vec3.directionFromRotation(0, (float) (from + (to - from) * i / n)).scale(r), b = Vec3.directionFromRotation(0, (float) (from + (to - from) * (i + 1) / n)).scale(r);
            wall(c.x + a.x, c.z + a.z, c.x + b.x, c.z + b.z, .5f, rgba(color, alpha), rgba(color, 0));
        }
    }

    private static void curtain(double[] q, int color, float alpha) {
        for (int i = 0; i < q.length; i += 2) {
            int k = (i + 2) % q.length, n = Math.max(1, (int) Math.hypot(q[k] - q[i], q[k + 1] - q[i + 1]));
            for (int j = 0; j < n; j++) wall(Mth.lerp((double) j / n, q[i], q[k]), Mth.lerp((double) j / n, q[i + 1], q[k + 1]), Mth.lerp((j + 1.) / n, q[i], q[k]), Mth.lerp((j + 1.) / n, q[i + 1], q[k + 1]), .5f, rgba(color, alpha), rgba(color, 0));
        }
    }

    private static void disc(int layer, Vec3 c, double r, int color) {
        if (r < .05) return;
        double[] circle = null;
        for (int x = Mth.floor(c.x - r); x <= c.x + r; x++) for (int z = Mth.floor(c.z - r); z <= c.z + r; z++) {
            double fx = Math.max(Math.abs(x - c.x), Math.abs(x + 1 - c.x)), fz = Math.max(Math.abs(z - c.z), Math.abs(z + 1 - c.z));
            if (fx * fx + fz * fz <= r * r) {
                cell(layer, x, z, new double[]{x, z, x + 1, z, x + 1, z + 1, x, z + 1}, 4, color);
                continue;
            }
            double nx = Mth.clamp(c.x, x, x + 1) - c.x, nz = Mth.clamp(c.z, z, z + 1) - c.z;
            if (nx * nx + nz * nz >= r * r) continue;
            if (circle == null) circle = fan(null, r, c.x, c.z, 0, 360, 36);
            clip(layer, x, z, circle, color);
        }
    }

    /** The edge of a circle, as a thin bright band. */
    private static void arc(Vec3 c, double r, double from, double to, int color) {
        int n = Math.max(4, (int) ((to - from) / 360 * Mth.clamp(r * 7, 20, 72)));
        for (int i = 0; i < n; i++) {
            Vec3 a = Vec3.directionFromRotation(0, (float) (from + (to - from) * i / n)), b = Vec3.directionFromRotation(0, (float) (from + (to - from) * (i + 1) / n));
            double in = Math.max(0, r - .14), dark = Math.max(0, r - .26);
            poly(2, rgba(DARK, (color >>> 24) / 255f * .6f), new double[]{c.x + a.x * dark, c.z + a.z * dark, c.x + a.x * (r + .08), c.z + a.z * (r + .08), c.x + b.x * (r + .08), c.z + b.z * (r + .08), c.x + b.x * dark, c.z + b.z * dark});
            poly(3, rim(color), new double[]{c.x + a.x * in, c.z + a.z * in, c.x + a.x * r, c.z + a.z * r, c.x + b.x * r, c.z + b.z * r, c.x + b.x * in, c.z + b.z * in});
        }
    }

    private static double[] quad(Vec3 at, Vec3 d, Vec3 n, double from, double to) {
        return new double[]{at.x + d.x * from + n.x, at.z + d.z * from + n.z, at.x + d.x * to + n.x, at.z + d.z * to + n.z, at.x + d.x * to - n.x, at.z + d.z * to - n.z, at.x + d.x * from - n.x, at.z + d.z * from - n.z};
    }

    private static void outline(int color, double[] q) {
        for (int i = 0; i < q.length; i += 2) {
            int k = (i + 2) % q.length;
            double dx = q[k] - q[i], dz = q[k + 1] - q[i + 1], l = Math.hypot(dx, dz);
            if (l < .01) continue;
            double nx = -dz / l * .07, nz = dx / l * .07;
            poly(2, rgba(DARK, (color >>> 24) / 255f * .6f), new double[]{q[i] + nx * 2.1, q[i + 1] + nz * 2.1, q[k] + nx * 2.1, q[k + 1] + nz * 2.1, q[k] - nx * 2.1, q[k + 1] - nz * 2.1, q[i] - nx * 2.1, q[i + 1] - nz * 2.1});
            poly(3, rim(color), new double[]{q[i] + nx, q[i + 1] + nz, q[k] + nx, q[k + 1] + nz, q[k] - nx, q[k + 1] - nz, q[i] - nx, q[i + 1] - nz});
        }
    }

    private static double[] fan(Vec3 c, double r, double from, double to) {
        return fan(c, r, c.x, c.z, from, to, Math.max(3, (int) ((to - from) / 8)));
    }

    /** With a centre a slice, without one the whole circle. */
    private static double[] fan(Vec3 center, double r, double cx, double cz, double from, double to, int n) {
        int start = center == null ? 0 : 1, count = center == null ? n : n + 1;
        double[] q = new double[(start + count) * 2];
        if (center != null) {
            q[0] = cx;
            q[1] = cz;
        }
        for (int i = 0; i < count; i++) {
            Vec3 d = Vec3.directionFromRotation(0, (float) (from + (to - from) * i / n));
            q[(start + i) * 2] = cx + d.x * r;
            q[(start + i) * 2 + 1] = cz + d.z * r;
        }
        return q;
    }

    /** Lays a convex shape over the ground. */
    private static void poly(int layer, int color, double[] q) {
        double x0 = 1e9, x1 = -1e9, z0 = 1e9, z1 = -1e9;
        for (int i = 0; i < q.length; i += 2) {
            x0 = Math.min(x0, q[i]);
            x1 = Math.max(x1, q[i]);
            z0 = Math.min(z0, q[i + 1]);
            z1 = Math.max(z1, q[i + 1]);
        }
        for (int x = Mth.floor(x0); x < x1; x++) for (int z = Mth.floor(z0); z < z1; z++) clip(layer, x, z, q, color);
    }

    private static final double[][] BUFFER = new double[2][256];

    /** Cuts the shape to one block column. */
    private static void clip(int layer, int bx, int bz, double[] q, int color) {
        double[] in = BUFFER[0], res = BUFFER[1];
        int n = q.length / 2;
        System.arraycopy(q, 0, in, 0, q.length);
        for (int side = 0; side < 4 && n > 0; side++) {
            int axis = side >> 1, m = 0;
            double limit = (axis == 0 ? bx : bz) + (side & 1), sign = (side & 1) == 0 ? 1 : -1;
            for (int i = 0; i < n; i++) {
                int j = (i + 1) % n;
                double a = (in[i * 2 + axis] - limit) * sign, b = (in[j * 2 + axis] - limit) * sign;
                if (a >= 0) {
                    res[m * 2] = in[i * 2];
                    res[m++ * 2 + 1] = in[i * 2 + 1];
                }
                if (a >= 0 != b >= 0) {
                    double t = a / (a - b);
                    res[m * 2] = in[i * 2] + (in[j * 2] - in[i * 2]) * t;
                    res[m++ * 2 + 1] = in[i * 2 + 1] + (in[j * 2 + 1] - in[i * 2 + 1]) * t;
                }
            }
            double[] swap = in;
            in = res;
            res = swap;
            n = m;
        }
        if (n >= 3) cell(layer, bx, bz, in, n, color);
    }

    private static void cell(int layer, int bx, int bz, double[] q, int n, int color) {
        // Every other block darker: a pattern that needs no colour.
        if (layer == 1 && (bx + bz & 1) == 0 && plain()) color = (color >>> 24) << 24 | (color >> 1 & 0x7F7F7F);
        float y = floor(bx, bz);
        if (Float.isNaN(y)) return;
        double far = Math.hypot(bx - cam.x, bz - cam.z);
        float h = (float) (y - cam.y + .015 + layer * .008 + far * .0016);
        for (int i = 1; i + 1 < n; i += 2) {
            int last = Math.min(i + 2, n - 1);
            v(q[0], h, q[1], color);
            v(q[i * 2], h, q[i * 2 + 1], color);
            v(q[i * 2 + 2], h, q[i * 2 + 3], color);
            v(q[last * 2], h, q[last * 2 + 1], color);
        }
    }

    private static void v(double x, float h, double z, int color) {
        out.addVertex(matrix, (float) (x - cam.x), h, (float) (z - cam.z)).setColor(color);
    }

    /** Height of the ground in a column, the surface nearest to where the shape lies. */
    private static float floor(int x, int z) {
        long key = BlockPos.asLong(x, Mth.floor(base), z);
        if (live.floor.containsKey(key)) return live.floor.get(key);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, Mth.floor(base + .01), z);
        float y = Float.NaN;
        double top = top(p);
        if (top > 0) {
            for (int i = 0; i < 3 && top > 0; i++) {
                y = (float) (p.getY() + top);
                p.move(0, 1, 0);
                top = top(p);
            }
            if (top > 0) y = Float.NaN;
        } else for (int i = 0; i < 10 && Float.isNaN(y); i++) {
            p.move(0, -1, 0);
            top = top(p);
            if (top > 0) y = (float) (p.getY() + top);
        }
        live.floor.put(key, y);
        return y;
    }

    private static double top(BlockPos p) {
        var shape = level.getBlockState(p).getCollisionShape(level, p);
        return shape.isEmpty() ? 0 : Math.min(1, shape.max(Direction.Axis.Y));
    }

    // --- things in the air --------------------------------------------------------------------------------------------

    private static void wall(double x0, double z0, double x1, double z1, float high, int low, int up) {
        float a = floor(Mth.floor(x0), Mth.floor(z0)), b = floor(Mth.floor(x1), Mth.floor(z1));
        if (Float.isNaN(a) || Float.isNaN(b)) return;
        v(x0, (float) (a - cam.y), z0, low);
        v(x1, (float) (b - cam.y), z1, low);
        v(x1, (float) (b - cam.y) + high, z1, up);
        v(x0, (float) (a - cam.y) + high, z0, up);
    }

    private static void column(Vec3 c, double r, int color) {
        for (int i = 0; i < 24; i++) {
            double a = Math.PI * 2 * i / 24, b = Math.PI * 2 * (i + 1) / 24;
            wall(c.x + Math.cos(a) * r, c.z + Math.sin(a) * r, c.x + Math.cos(b) * r, c.z + Math.sin(b) * r, 1.8f, rgba(color, .45f), rgba(color, 0));
        }
    }

    private static void bar(Vec3 a, Vec3 b, Vec3 n, float w, int color) {
        for (int k = 0; k < 2; k++) {
            Vec3 o = k == 0 ? n.scale(w) : new Vec3(0, w, 0);
            Vec3[] q = {a.add(o), b.add(o), b.subtract(o), a.subtract(o)};
            for (Vec3 p : q) v(p.x, (float) (p.y - cam.y), p.z, color);
        }
    }

    /** What rains down hits the ground exactly when the circle is full. */
    private static void falling(Live l, float partial, PoseStack pose, MultiBufferSource buffers) {
        float left = l.total - l.age - partial;
        if (left < 0 || left > 26) return;
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(l.s.look())));
        if (stack.isEmpty()) return;
        for (Vec3 p : l.s.at()) {
            pose.pushPose();
            pose.translate(p.x - cam.x, p.y - cam.y + .5 + left * left * .035, p.z - cam.z);
            pose.mulPose(Axis.YP.rotationDegrees(left * 9));
            pose.mulPose(Axis.XP.rotationDegrees(left * 14));
            pose.scale(1.3f, 1.3f, 1.3f);
            Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, 0xF000F0, OverlayTexture.NO_OVERLAY, pose, buffers, level, 0);
            pose.popPose();
        }
    }
}
