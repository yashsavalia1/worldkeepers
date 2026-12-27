package dev.worldkeepers.client.economy.gacha;

import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.worldkeepers.combat.Weapon;
import dev.worldkeepers.economy.gacha.GachaNet;
import dev.worldkeepers.economy.gacha.Reveal;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.List;
import java.util.Random;

/** The whole show as a function of time. In blocks: x to the right, y up, z towards the one who looks. 0, 0, 0 is the middle of the foot of the machine's front. */
final class Stage {
    static final int[] LIGHT = {0xFFF6E2, 0x86C96C, 0x6CA0EA, 0xB078E0, 0xFFC640};
    private static final int RED = 0xC8342C, CREAM = 0xF4F0EA, BRASS = 0xFFFFFF;
    private static final int[] BALLS = {0xF4F4F0, 0x5FBF4A, 0x4A86E0, 0xF0C040, 0xD0483C}, PAPER = {RED, CREAM, 0xE0B84A, 0x4A86E0, 0x5FBF4A};
    private static final Vector3f X = new Vector3f(1, 0, 0), Y = new Vector3f(0, 1, 0), Z = new Vector3f(0, 0, 1);
    private static final Matrix4f HERE = new Matrix4f();
    /** Height and depth of the row and of the place where the last one opens. */
    private static final float FLOOR = .065f, PULL = .019f;

    final List<GachaNet.Capsule> capsules;
    final List<Integer> lights;
    final int end;
    final boolean calm;
    private final int n, last;
    private final float size;
    private final float[][] rest;
    private final Brush brush = new Brush();
    /** Where the camera starts: eye and the point it looks at. */
    private final float[] from;

    Stage(List<GachaNet.Capsule> capsules, boolean calm, float[] from) {
        this.capsules = capsules;
        this.calm = calm;
        this.from = from;
        lights = capsules.stream().map(GachaNet.Capsule::light).toList();
        n = capsules.size();
        last = n - 1;
        end = Reveal.end(lights);
        size = n == 1 ? .19f : .15f;
        rest = new float[n][];
        for (int i = 0; i < n; i++) rest[i] = n == 1 ? new float[]{.12f, 1.35f} : new float[]{(i - (n - 1) / 2f) * .36f, 1.3f + (i % 2) * .09f};
    }

    // ---- time

    private static float part(float t, float from, float to) {
        return Mth.clamp((t - from) / (to - from), 0, 1);
    }

    private static float soft(float x) {
        return x * x * (3 - 2 * x);
    }

    /** Runs a little too far and comes back. */
    private static float spring(float x) {
        return 1 + 2.2f * (x - 1) * (x - 1) * (x - 1) + 1.2f * (x - 1) * (x - 1);
    }

    private float shows(int i) {
        return Reveal.shows(lights, i);
    }

    private float bang(int i) {
        return Reveal.bangs(lights, i);
    }

    /** The capsule that opens at this moment. */
    int now(float t) {
        int i = 0;
        while (i < last && t >= (i == last - 1 ? Reveal.front(lights) + 3 : shows(i + 1))) i++;
        return i;
    }

    boolean open(int i, float t) {
        return t >= bang(i);
    }

    /** 0 to 1: how much light is in the seam. Gold holds its breath first. */
    private float glow(int i, float t) {
        float x = part(t, shows(i), bang(i));
        if (lights.get(i) == Reveal.GOLD && i == last) return x < .3f ? .05f * part(x, .05f, .15f) : .05f + .95f * (float) Math.pow((x - .3f) / .7f, 1.7);
        return (float) Math.pow(x, 1.3);
    }

    /** How much of the light of the place is gone. */
    float dark(float t) {
        int l = lights.get(last);
        float s = shows(last), b = bang(last), most = new float[]{0, .1f, .4f, .84f, .97f}[l] * (calm ? .75f : 1), then = new float[]{0, .05f, .2f, .5f, .55f}[l];
        return t < b ? most * part(t, s - 2, s + 6) : Mth.lerp(soft(part(t, b, b + 10)), most, then);
    }

    /** Eye and the point it looks at. narrow: the window is less wide than usual, over 1. */
    float[] camera(float t, float narrow) {
        float s = shows(last), b = bang(last), x = n == 1 ? rest[0][0] : 0, z = n == 1 ? rest[0][1] : 2.15f;
        float[][] k = n == 1 ? new float[][]{{0, from[0], from[1], from[2], from[3], from[4], from[5]}, {9, .15f, 1.45f, 3.2f, 0, 1.35f, 0}, {23, .05f, 1.3f, 2.85f, 0, 1.2f, 0}, {33, .5f, .8f, 3, .1f, .3f, .7f},
                {s, .42f, .62f, z + 1.35f, x, .2f, z}, {b, .2f, .44f, z + .86f, x, .22f, z}, {b + 8, .16f, .84f, z + 1.5f, x, .64f, z}, {b + 60, .02f, .82f, z + 1.36f, x, .64f, z}}
                : new float[][]{{0, from[0], from[1], from[2], from[3], from[4], from[5]}, {9, .15f, 1.45f, 3.2f, 0, 1.35f, 0}, {23, .05f, 1.35f, 3.05f, 0, 1.2f, 0}, {40, 0, 1.25f, 3.5f, 0, .4f, .9f}, {60, 0, .95f, 2.95f, 0, .36f, 1.2f}, {s - 9, 0, .9f, 2.9f, 0, .38f, 1.2f},
                {s, .3f, .62f, z + 1.35f, x, .2f, z}, {b, .16f, .44f, z + .86f, x, .22f, z}, {b + 8, .1f, .84f, z + 1.5f, x, .64f, z}, {b + 60, 0, .82f, z + 1.36f, x, .64f, z}};
        int i = 0;
        while (i < k.length - 2 && t >= k[i + 1][0]) i++;
        float u = soft(part(t, k[i][0], k[i + 1][0]));
        float[] out = new float[6];
        for (int j = 0; j < 6; j++) out[j] = Mth.lerp(u, k[i][j + 1], k[i + 1][j + 1]);
        float wide = Mth.lerp(part(t, 0, 9), 1, narrow);
        for (int j = 0; j < 3; j++) out[j] = out[j + 3] + (out[j] - out[j + 3]) * wide;
        return out;
    }

    // ---- where things are

    /** The middle of a capsule, before it opens. */
    private Vector3f at(int i, float t, float r) {
        float d = Reveal.drops(i), out = part(t, d, d + 3), u = t - d - 3, along = 1 - (float) Math.pow(1 - part(u, 0, 15), 2.2), y;
        if (u < 4) y = .38f - r + (r - .38f + FLOOR) * Math.max(0, u / 4) * Math.max(0, u / 4);
        else y = FLOOR + (u < 8.5f ? .17f * hop((u - 4) / 4.5f) : u < 12 ? .055f * hop((u - 8.5f) / 3.5f) : 0);
        Vector3f p = new Vector3f(Mth.lerp(along, .125f, rest[i][0]), y + r, Mth.lerp(along, Mth.lerp(out, -.25f, .2f), rest[i][1]));
        if (n > 1 && i == last) {
            float go = soft(part(t, Reveal.front(lights), shows(i)));
            p.lerp(new Vector3f(0, FLOOR + r, 2.15f), go);
        }
        return p;
    }

    private static float hop(float x) {
        return 4 * x * (1 - x);
    }

    private float radius(int i, float t) {
        return n > 1 && i == last ? Mth.lerp(part(t, Reveal.front(lights), shows(i)), size, .19f) : size;
    }

    private Matrix4f pose(int i, float t) {
        float r = radius(i, t), d = Reveal.drops(i);
        Vector3f p = at(i, t, r);
        Matrix4f m = new Matrix4f().translate(p);
        float left = (float) Math.pow(1 - part(t - d - 3, 0, 15), 2.2), dx = rest[i][0] - .125f, dz = rest[i][1] - .2f, way = Mth.sqrt(dx * dx + dz * dz);
        m.rotate(-left * way / r - (1 - part(t, d, d + 3)) * .8f, dz / way, 0, -dx / way);
        if (n > 1 && i == last) m.rotate(-(1 - soft(part(t, Reveal.front(lights), shows(i)))) * Mth.TWO_PI , .9f, 0, .43f);
        if (!calm) m.rotateZ(shake(i, t)).rotateX(shake(i, t + 1.3f) * .5f);
        // It lies a little askew, so that one sees shell and seam.
        return m.rotateX(.2f).rotateZ(.14f * ((i + 1) % 3 - 1)).rotateY(.5f + i * 1.7f);
    }

    private float shake(int i, float t) {
        int l = lights.get(i);
        float x = part(t, shows(i), bang(i));
        if (x <= 0 || x >= 1) return 0;
        if (i < last) return .16f * Mth.sin(t * 3.6f);
        return switch (l) {
            case 0 -> 0;
            case 1 -> .12f * Mth.sin(t * 2.4f) * hop(x);
            // Twice, with a pause between them.
            case 2 -> .3f * Mth.sin(t * 2.6f) * (x < .4f ? hop(x / .4f) : x > .55f ? hop((x - .55f) / .45f) : 0);
            case 3 -> .34f * Mth.sin(t * 2.8f) * x * Math.abs(Mth.sin(x * Mth.PI * 3));
            default -> x < .3f ? 0 : .22f * Mth.sin(t * 3.4f) * (x - .3f) / .7f;
        };
    }

    /** Thrown from p with speed v per tick, bounces twice and lies still. */
    private static Vector3f thrown(Vector3f p, float vx, float vy, float vz, float t, float floor) {
        Vector3f q = new Vector3f(p);
        for (float left = Math.min(t, 60); left > 0; left -= 1) {
            float d = Math.min(1, left);
            q.add(vx * d, vy * d, vz * d);
            vy -= PULL * d;
            if (q.y < floor) {
                q.y = floor;
                vy = vy < -.05f ? -vy * .42f : 0;
                vx *= .55f;
                vz *= .55f;
            }
        }
        return q;
    }

    // ---- drawing

    /** view: from here to what the shader knows. eye: as camera gives it. light: how bright the place is. alone: nothing else is there, so it brings its own tent. */
    void render(Matrix4f view, float[] eye, float t, float light, boolean alone) {
        Vector3f look = new Vector3f(eye[3] - eye[0], eye[4] - eye[1], eye[5] - eye[2]).normalize(), right = new Vector3f(look).cross(Y).normalize(), up = new Vector3f(right).cross(look);
        int i = now(t), l = lights.get(i);
        boolean big = i == last;
        float since = t - bang(i), dark = dark(t), g = glow(i, t);
        Vector3f heart = since < 0 ? at(i, Math.max(t, Reveal.drops(i)), radius(i, t)) : new Vector3f(big && n > 1 ? 0 : rest[i][0], height(i, since), big && n > 1 ? 2.15f : rest[i][1]);
        brush.view(view);
        brush.base = light * (1 - dark);
        brush.lampAt.set(heart).add(0, .12f, .1f);
        brush.lampColor = LIGHT[l];
        float strong = big ? new float[]{.35f, .5f, .8f, 1.5f, 1.6f}[l] : .4f;
        brush.lamp = since < 0 ? g * strong : strong * (.7f + (calm ? 0 : .9f) * (1 - part(since, 0, 12)));
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        if (!alone) shade(heart, right, up, dark, brush.lamp, LIGHT[l]);
        RenderSystem.disableBlend();
        // What stands there already is painted over, so its depth does not count.
        RenderSystem.depthFunc(519);
        brush.begin();
        if (alone) tent();
        machine(t);
        brush.end();
        RenderSystem.depthFunc(515);
        brush.begin();
        front(t);
        inside(t);
        for (int j = 0; j < n; j++) if (t >= Reveal.drops(j)) capsule(j, t);
        brush.end();
        RenderSystem.enableBlend();
        RenderSystem.depthMask(false);
        RenderSystem.blendFunc(SourceFactor.SRC_ALPHA, DestFactor.ONE_MINUS_SRC_ALPHA);
        brush.begin();
        brush.glass(HERE, -1.43f, 1.03f, 1.43f, 2.97f, .02f, .16f * (1 - dark));
        brush.end();
        for (int j = 0; j <= i; j++) if (t >= bang(j)) prize(view, j, t, j == i, right, up, look);
        RenderSystem.enableBlend();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.blendFunc(SourceFactor.SRC_ALPHA, DestFactor.ONE);
        brush.begin(true);
        if (g > 0 && since < 0) seam(i, t, g, right, up);
        brush.end();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    /** Takes the light out of the picture and gives back what the capsule lights. */
    private void shade(Vector3f heart, Vector3f right, Vector3f up, float dark, float lamp, int rgb) {
        if (dark <= 0) return;
        float[] r = {0, .25f, .55f, .95f, 1.5f, 2.4f, 40};
        int[] c = new int[r.length];
        for (int i = 0; i < r.length; i++) {
            float k = lamp * .8f / (1 + 1.1f * r[i] * r[i]);
            int out = 0;
            for (int s = 16; s >= 0; s -= 8) out |= Math.min(255, (int) (255 * Math.min(1, (1 - dark) * (s == 0 ? 1.05f : 1) + k * (rgb >> s & 255) / 255))) << s;
            c[i] = out;
        }
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(SourceFactor.DST_COLOR, DestFactor.ZERO);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        brush.begin();
        for (int i = 0; i < r.length - 1; i++) brush.ring(HERE, heart, right, up, r[i], r[i + 1], c[i], 1, c[i + 1], 1, 28);
        brush.end();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
    }

    /** Behind the picture in the menu. */
    private void tent() {
        for (int k = 0; k < 9; k++) {
            int c = k % 2 == 0 ? RED : CREAM;
            float x = -3.15f + k * .7f;
            brush.wall(HERE, x, 0, x + .7f, 4.5f, -1.05f, 2, 8, Brush.ENAMEL, c);
        }
        for (int s = -1; s <= 1; s += 2) for (int k = 0; k < 8; k++) {
            Matrix4f m = new Matrix4f().translate(s * 2.6f, 0, -1 + k * .7f + (s < 0 ? .7f : 0)).rotateY(-s * Mth.HALF_PI);
            brush.wall(m, 0, 0, .7f, 4.5f, 0, 2, 6, Brush.ENAMEL, k % 2 == 0 ? CREAM : RED);
        }
        for (int a = 0; a < 6; a++) for (int b = 0; b < 6; b++) {
            Matrix4f m = new Matrix4f().translate(-3 + a, 0, -1 + b + 1).rotateX(-Mth.HALF_PI);
            brush.wall(m, 0, 0, 1, 1, 0, 3, 3, Brush.ENAMEL, a > 1 && a < 4 && b > 1 ? 0x6E8F55 : (a + b) % 2 == 0 ? 0xE8E2D6 : 0xB9B09E);
        }
    }

    /** The big faces of the machine and what one sees through the glass. */
    private void machine(float t) {
        Matrix4f m = rattle(t);
        brush.wall(m, -1.5f, 0, 1.5f, 1, .004f, 6, 2, Brush.METAL, RED);
        brush.wall(m, -1.5f, 1, 1.5f, 3, -.92f, 8, 6, Brush.ENAMEL, 0xA88468);
        Matrix4f floor = new Matrix4f(m).translate(0, 1.02f, 0).rotateX(-Mth.HALF_PI), roof = new Matrix4f(m).translate(0, 2.98f, 0).rotateX(Mth.HALF_PI);
        brush.wall(floor, -1.5f, 0, 1.5f, .92f, 0, 8, 3, Brush.ENAMEL, 0xB08C6C);
        brush.wall(roof, -1.5f, -.92f, 1.5f, 0, 0, 8, 3, Brush.ENAMEL, 0xFFE2A0);
        for (int s = -1; s <= 1; s += 2) brush.wall(new Matrix4f(m).translate(s * 1.47f, 0, s < 0 ? 0 : -.92f).rotateY(-s * Mth.HALF_PI), s < 0 ? 0 : 0, 1, .92f, 3, 0, 3, 6, Brush.ENAMEL, 0xB48E70);
    }

    private Matrix4f rattle(float t) {
        float k = calm ? 0 : .012f * whirl(t);
        return new Matrix4f().translate(k * Mth.sin(t * 4.1f), k * .6f * Math.abs(Mth.sin(t * 5.3f)), 0);
    }

    /** Frame, slot, lever and the mouth of the pipe. */
    private void front(float t) {
        Matrix4f m = rattle(t);
        for (int s = -1; s <= 1; s += 2) brush.box(m, s * 1.5f - .06f, .98f, -.04f, s * 1.5f + .06f, 3.02f, .07f, Brush.BRASS, BRASS);
        brush.box(m, -1.56f, .96f, -.04f, 1.56f, 1.07f, .09f, Brush.BRASS, BRASS);
        brush.box(m, -1.56f, 2.94f, -.04f, 1.56f, 3.05f, .09f, Brush.BRASS, BRASS);
        for (int k = 0; k < 12; k++) brush.box(m, -1.5f + k * .25f, .82f, 0, -1.25f + k * .25f, .92f, .03f, Brush.ENAMEL, k % 2 == 0 ? CREAM : 0xE0B84A);
        brush.box(m, -1.5f, .04f, 0, 1.5f, .12f, .03f, Brush.BRASS, BRASS);
        // the mouth
        brush.box(m, -.14f, .1f, 0, .39f, .66f, .05f, Brush.ENAMEL, CREAM);
        brush.box(m, -.08f, .16f, .05f, .33f, .6f, .052f, Brush.ENAMEL, 0x241E1C);
        brush.box(m, -.14f, .06f, 0, .39f, .13f, .26f, Brush.BRASS, BRASS);
        for (float x : new float[]{-.14f, .36f}) brush.box(m, x, .1f, 0, x + .03f, .2f, .26f, Brush.BRASS, BRASS);
        // slot and lever
        brush.box(m, -.62f, .22f, 0, -.26f, .76f, .05f, Brush.BRASS, BRASS);
        brush.box(m, -.46f, .6f, .05f, -.42f, .72f, .055f, Brush.ENAMEL, 0x241E1C);
        float down = t < Reveal.LEVER ? 0 : t < Reveal.WHIRL ? soft(part(t, Reveal.LEVER, Reveal.WHIRL)) : 1 - spring(part(t, Reveal.WHIRL + 3, Reveal.WHIRL + 11));
        Matrix4f arm = new Matrix4f(m).translate(-.44f, .36f, .07f).rotateX(.35f + 1.75f * down);
        brush.box(new Matrix4f(m).translate(-.44f, .36f, .07f), -.08f, -.08f, -.03f, .08f, .08f, .06f, Brush.BRASS, 0xE8D0B0);
        brush.box(arm, -.025f, 0, -.025f, .025f, .42f, .025f, Brush.BRASS, BRASS);
        brush.half(new Matrix4f(arm).translate(0, .45f, 0), .075f, true, RED, 8, 2, false);
        brush.half(new Matrix4f(arm).translate(0, .45f, 0), .075f, false, RED, 8, 2, false);
        // a coin on its way
        float c = part(t, 2, 6);
        if (c > 0 && c < 1) brush.box(new Matrix4f(m).translate(-.44f, .66f, .4f - .36f * c).rotateZ(t * .3f), -.012f, -.045f, -.045f, .012f, .045f, .045f, Brush.BRASS, 0xE09060);
    }

    /** 0 to 1: how fast the capsules fly behind the glass. */
    private float whirl(float t) {
        float stop = Reveal.drops(last);
        return soft(part(t, Reveal.WHIRL, Reveal.WHIRL + 5)) * (1 - soft(part(t, stop - 1, stop + 13)));
    }

    private void inside(float t) {
        Random r = new Random(11);
        float w = whirl(t);
        Matrix4f m = rattle(t);
        for (int k = 0; k < 70; k++) {
            int row = k / 14, col = k % 7, deep = k % 14 / 7;
            float x = (col - 3) * .39f + ((row + deep) % 2 - .5f) * .2f + r.nextFloat() * .06f, y = 1.2f + row * .29f + r.nextFloat() * .05f + deep * .03f, z = -.22f - deep * .32f;
            float a = r.nextFloat() * Mth.TWO_PI + t * (.34f + .16f * r.nextFloat()), far = .4f + .85f * r.nextFloat(), lift = 1.98f + (.4f + .38f * r.nextFloat()) * Mth.sin(t * (.2f + .13f * r.nextFloat()) + k), turn = r.nextFloat() * Mth.TWO_PI;
            Matrix4f q = new Matrix4f(m).translate(Mth.lerp(w, x, far * Mth.cos(a)), Mth.lerp(w, y, lift), Mth.lerp(w, z, -.47f + .24f * Mth.sin(a))).rotateY(turn + a * w).rotateX(turn + 2 * a * w);
            int c = BALLS[k % BALLS.length];
            brush.half(q, .155f, true, c, 8, 2, false);
            brush.half(q, .155f, false, CREAM, 8, 2, false);
        }
    }

    /** The shell of a capsule: red until its light goes on, for nobody shall know before. */
    private void capsule(int i, float t) {
        float r = radius(i, t), since = t - bang(i);
        if (since < 0) {
            Matrix4f m = pose(i, t);
            // The halves part a little while the light pushes.
            brush.heat = glow(i, t) * (i == last ? .4f + .16f * lights.get(i) : .5f);
            float gap = glow(i, t) * r * (i == last ? .16f : .1f);
            brush.half(new Matrix4f(m).translate(0, gap, 0), r, true, RED, 14, 5, true);
            brush.half(new Matrix4f(m).translate(0, -gap * .4f, 0), r, false, CREAM, 14, 5, true);
            brush.heat = 0;
            return;
        }
        Vector3f p = at(i, t, r);
        if (i < last) {
            // In the row the lower half stays as a cup.
            float s = 1 - part(since, 9, 15);
            if (s > 0) brush.half(new Matrix4f().translate(thrown(p, .012f, .15f, -.045f, since, .1f)).rotate(since * .5f, .8f, .2f, .5f).scale(s), r, true, RED, 14, 5, true);
            brush.half(new Matrix4f().translate(p.x, FLOOR + r * 1.06f, p.z), r, false, CREAM, 14, 5, true);
            return;
        }
        float k = .7f + .12f * lights.get(i);
        Vector3f a = thrown(p, -.05f * k, .155f * k, .012f, since, FLOOR + r * .55f), b = thrown(p, .062f * k, .085f * k, .008f, since, FLOOR + r * .75f);
        float spin = Math.min(since, 24);
        brush.half(new Matrix4f().translate(a).rotate(spin * .42f, .3f, .2f, .9f), r, true, RED, 14, 5, true);
        brush.half(new Matrix4f().translate(b).rotate(-spin * .3f, .2f, .1f, .9f), r, false, CREAM, 14, 5, true);
    }

    /** What pushes out of the seam. */
    private void seam(int i, float t, float g, Vector3f right, Vector3f up) {
        int l = lights.get(i), c = LIGHT[l];
        float r = radius(i, t);
        Matrix4f m = pose(i, t);
        Vector3f p = at(i, t, r);
        for (int k = 0; k < 3; k++) brush.ring(m, new Vector3f(0, (k - 1) * .02f * r, 0), X, Z, r * .9f, r * (1.2f + (.5f + .3f * l) * g), 0xFFF8E8, .75f * g, c, 0, 20);
        brush.halo(HERE, p, right, up, r * (2.2f + 2.6f * g), 0xFFF4DC, c, .5f * g);
        if (l < 2 || i < last) return;
        int rays = l == 2 ? 5 : l == 3 ? 8 : 11;
        for (int k = 0; k < rays; k++) {
            float on = part(g, (float) k / rays * .8f, (float) k / rays * .8f + .2f);
            if (on > 0) brush.ray(HERE, p, X, Z, k * 2.4f + t * .02f, .06f + .02f * (k % 3), r, r * (2 + l * on * (1 + .4f * (k % 3))), k % 2 == 0 ? 0xFFF4D8 : c, .8f * on, 0);
        }
    }

    private void beam(Vector3f heart, float since) {
        float a = part(since, 0, 4) * (.62f + .06f * Mth.sin(since * .35f)), w = .24f + .5f * (1 - part(since, 0, 10));
        for (int k = 0; k < 3; k++) {
            float q = w * (1 - .3f * k), c = Mth.cos(k * 1.05f), s = Mth.sin(k * 1.05f);
            for (int side = -1; side <= 1; side += 2) {
                brush.bare(HERE, heart.x, 0, heart.z, 0xFFE7A0, a * .5f);
                brush.bare(HERE, heart.x + side * q * c, 0, heart.z + side * q * s, LIGHT[4], 0);
                brush.bare(HERE, heart.x + side * q * c, 14, heart.z + side * q * s, LIGHT[4], 0);
                brush.bare(HERE, heart.x, 14, heart.z, 0xFFE7A0, a * .3f);
            }
        }
        float ring = part(since, 0, 14);
        if (ring < 1) brush.ring(HERE, new Vector3f(heart.x, FLOOR + .02f, heart.z), X, Z, 2.6f * ring * .7f, 2.6f * ring, LIGHT[4], 0, 0xFFF0C0, .7f * (1 - ring), 32);
    }

    /** Height of the prize. */
    private float height(int i, float since) {
        boolean big = i == last;
        return Mth.lerp(spring(part(since, 0, 9)), .2f, big ? .72f : .5f) + .015f * Mth.sin(since * .12f);
    }

    private void prize(Matrix4f view, int i, float t, boolean active, Vector3f right, Vector3f up, Vector3f look) {
        int l = lights.get(i), c = LIGHT[l];
        boolean big = i == last;
        float since = t - bang(i);
        Vector3f p = new Vector3f(big && n > 1 ? 0 : rest[i][0], height(i, since), big && n > 1 ? 2.15f : rest[i][1]), behind = new Vector3f(look).mul(.28f).add(p);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(SourceFactor.SRC_ALPHA, DestFactor.ONE);
        brush.begin(true);
        float in = spring(part(since, 0, 7)), fade = active ? 1 : .6f * (1 - .8f * dark(t));
        if (big) {
            // the sun behind it, in two layers that turn against each other
            int rays = new int[]{0, 8, 10, 12, 16}[l];
            float reach = new float[]{.3f, .5f, .75f, 1, 1.45f}[l] * in;
            for (int k = 0; k < rays; k++) brush.ray(HERE, behind, right, up, Mth.TWO_PI * k / rays + since * .012f, Mth.PI / rays * .42f, .02f, reach * (k % 2 == 0 ? 1 : .7f), c, .42f, 0);
            for (int k = 0; k < rays / 2; k++) brush.ray(HERE, behind, right, up, Mth.TWO_PI * k / (rays / 2f) - since * .018f, Mth.PI / rays * .5f, .02f, reach * .8f, 0xFFF4DC, .28f, 0);
            brush.halo(HERE, behind, right, up, .4f + reach * .9f, 0xFFF6E0, c, .55f);
            if (l == Reveal.GOLD) beam(new Vector3f(behind.x, 0, behind.z), since);
        } else brush.halo(HERE, behind, right, up, .3f + .07f * l, 0xFFF4DC, c, .7f * fade);
        brush.end();
        RenderSystem.blendFunc(SourceFactor.SRC_ALPHA, DestFactor.ONE_MINUS_SRC_ALPHA);
        brush.begin();
        if (!calm && since < 6 && (big ? l > 1 : l > 2)) star(new Vector3f(behind).add(0, .12f, 0), right, up, since, big ? .3f + .09f * l : .24f, c);
        bits(p, since, big ? new int[]{5, 12, 24, 44, 60}[l] : 4 + 3 * l, big, l, right, up);
        if (big && l == Reveal.GOLD) confetti(p, since, right, up);
        brush.end();
        RenderSystem.depthMask(true);
        items(view, i, since, p, big, dark(t));
    }

    /** The jagged paper star of a comic, for a moment. */
    private void star(Vector3f at, Vector3f a, Vector3f b, float since, float r, int c) {
        float k = r * (.6f + .4f * spring(part(since, 0, 3))), fade = 1 - part(since, 3, 6);
        for (int layer = 0; layer < 3; layer++) {
            float s = new float[]{1.08f, 1, .62f}[layer] * k;
            int rgb = new int[]{0x2B2A28, 0xFBF7EC, c}[layer], points = 13;
            for (int i = 0; i < points; i++) {
                float t0 = Mth.TWO_PI * i / points + .2f, w = Mth.PI / points, far = s * (i % 3 == 0 ? 1.25f : i % 2 == 0 ? .95f : 1.1f);
                brush.spot(HERE, at, a, b, 0, 0, rgb, fade);
                brush.spot(HERE, at, a, b, s * .66f * Mth.cos(t0 - w), s * .66f * Mth.sin(t0 - w), rgb, fade);
                brush.spot(HERE, at, a, b, far * Mth.cos(t0), far * Mth.sin(t0), rgb, fade);
                brush.spot(HERE, at, a, b, s * .66f * Mth.cos(t0 + w), s * .66f * Mth.sin(t0 + w), rgb, fade);
            }
        }
    }

    /** Sparks: little stars with four points. */
    private void bits(Vector3f from, float since, int count, boolean big, int l, Vector3f a, Vector3f b) {
        Random r = new Random(5 + l);
        for (int k = 0; k < count; k++) {
            float turn = r.nextFloat() * Mth.TWO_PI, v = (big ? .06f : .035f) * (.4f + r.nextFloat()) * (1 + .22f * l), life = 10 + 16 * r.nextFloat() + 4 * l, size = (big ? .024f : .015f) * (.6f + r.nextFloat()), x = part(since, 0, life);
            if (x >= 1) continue;
            float slow = (1 - (float) Math.exp(-since * .16f)) / .16f;
            Vector3f p = new Vector3f(from.x, .24f, from.z).add(new Vector3f(a).mul(v * slow * Mth.cos(turn))).add(0, v * slow * (.55f + .8f * Math.abs(Mth.sin(turn))) - .0022f * since * since * .5f, v * slow * (r.nextFloat() - .3f));
            if (p.y < FLOOR) continue;
            float s = size * (1 - x * x) * (1 + .5f * Mth.sin(since * .9f + k)), q = s * .3f;
            int c = k % 3 == 0 ? 0xFFF8E6 : LIGHT[l];
            float[][] d = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};
            for (float[] e : d) {
                brush.spot(HERE, p, a, b, -e[1] * q, e[0] * q, c, 1);
                brush.spot(HERE, p, a, b, e[0] * s * 2.2f, e[1] * s * 2.2f, c, 1);
                brush.spot(HERE, p, a, b, e[1] * q, -e[0] * q, c, 1);
                brush.spot(HERE, p, a, b, -e[0] * q, -e[1] * q, c, 1);
            }
        }
    }

    /** Strips of paper in the colors of the tent. They fly up, slow down and flutter to the floor. */
    private void confetti(Vector3f from, float since, Vector3f a, Vector3f b) {
        Random r = new Random(3);
        for (int k = 0; k < 130; k++) {
            float turn = r.nextFloat() * Mth.TWO_PI, v = .05f + .13f * r.nextFloat(), rise = .16f + .2f * r.nextFloat(), fall = .022f + .016f * r.nextFloat(), slow = (1 - (float) Math.exp(-since * .13f)) / .13f, sway = r.nextFloat() * 6;
            float y = .25f + (rise + fall) * slow - fall * since, x = from.x + v * Mth.cos(turn) * slow + .05f * Mth.sin(since * .16f + sway), z = from.z + v * Mth.sin(turn) * slow * .75f;
            boolean down = y < FLOOR + .01f;
            Matrix4f m = new Matrix4f().translate(x, Math.max(FLOOR + .005f + k * .00004f, y), z).rotateY(sway + (down ? 0 : since * .2f)).rotateX(down ? Mth.HALF_PI : since * (.25f + .2f * r.nextFloat()) + sway);
            float w = .016f + .012f * r.nextFloat(), h = .03f + .022f * r.nextFloat(), shine = down ? .8f : .72f + .28f * Math.abs(Mth.sin(since * .3f + sway));
            int c = PAPER[k % PAPER.length], q = (int) ((c >> 16 & 255) * shine) << 16 | (int) ((c >> 8 & 255) * shine) << 8 | (int) ((c & 255) * shine);
            brush.bare(m, -w, -h, 0, q, 1);
            brush.bare(m, w, -h, 0, q, 1);
            brush.bare(m, w, h, 0, q, 1);
            brush.bare(m, -w, h, 0, q, 1);
        }
    }

    private void items(Matrix4f view, int i, float since, Vector3f p, boolean big, float dim) {
        List<ItemStack> all = capsules.get(i).items();
        if (all.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Lighting.setupLevel();
        int many = big ? Math.min(4, all.size()) : 1;
        float grow = spring(part(since, 0, 8)), scale = (big ? (many == 1 ? new float[]{.5f, .54f, .66f, .74f, .8f}[lights.get(i)] : .44f) : .27f) * Math.max(.05f, grow);
        // A few fast turns, then it sways and shows its face.
        float turn = 540 * (1 - (float) Math.pow(1 - part(since, 0, 16), 3)) + 180 + 26 * Mth.sin(Math.max(0, since - 14) * .07f);
        boolean blade = big && lights.get(i) == Reveal.GOLD && all.getFirst().getItem() instanceof Weapon;
        for (int k = 0; k < many; k++) {
            PoseStack pose = new PoseStack();
            pose.mulPose(view);
            pose.translate(p.x + (k - (many - 1) / 2f) * .38f * Math.min(1, grow), p.y, p.z);
            if (blade) pose.mulPose(Axis.ZP.rotationDegrees(swing(since)));
            pose.mulPose(Axis.YP.rotationDegrees(turn));
            pose.scale(scale, scale, scale);
            mc.getItemRenderer().renderStatic(all.get(k), ItemDisplayContext.FIXED, big ? LightTexture.FULL_BRIGHT : LightTexture.pack((int) (15 * (1 - .8f * dim)), 0), OverlayTexture.NO_OVERLAY, pose, buffers, mc.level, 0);
        }
        buffers.endBatch();
        float cut = part(since, SWING + 5, SWING + 13);
        if (!blade || cut <= 0 || cut >= 1) return;
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(SourceFactor.SRC_ALPHA, DestFactor.ONE);
        RenderSystem.depthMask(false);
        brush.begin(true);
        float reach = soft(part(since, SWING + 5, SWING + 9)), fade = 1 - part(since, SWING + 8, SWING + 13);
        for (int k = 0; k < 18; k++) {
            float a0 = 2.7f - 3.3f * reach * k / 18, a1 = 2.7f - 3.3f * reach * (k + 1) / 18, w0 = .2f * k / 18, w1 = .2f * (k + 1) / 18;
            for (int e = 0; e < 4; e++) {
                float q = e == 0 || e == 3 ? a0 : a1, r = e < 2 ? .7f : .7f - (e == 2 ? w1 : w0);
                brush.bare(HERE, p.x + r * Mth.cos(q), p.y + r * Mth.sin(q), p.z + .12f, e < 2 ? 0xFFF8E6 : LIGHT[4], fade * (e < 2 ? 1 : .1f) * (k + 2) / 18);
            }
        }
        brush.end();
        RenderSystem.depthMask(true);
    }

    static final int SWING = 14;

    /** One blow: back, through, and home again. */
    private static float swing(float since) {
        return since < SWING ? 0 : 55 * soft(part(since, SWING, SWING + 5)) - 175 * soft(part(since, SWING + 5, SWING + 9)) + 120 * soft(part(since, SWING + 11, SWING + 18));
    }

    boolean swings() {
        return lights.get(last) == Reveal.GOLD && !capsules.get(last).items().isEmpty() && capsules.get(last).items().getFirst().getItem() instanceof Weapon;
    }
}
