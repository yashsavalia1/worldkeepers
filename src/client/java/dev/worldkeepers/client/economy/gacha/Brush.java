package dev.worldkeepers.client.economy.gacha;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import dev.worldkeepers.Worldkeepers;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Draws the solid and the shining parts of the capsule show. Light is counted here, point by point, so that a capsule can light the machine. */
final class Brush {
    static final ResourceLocation PARTS = Worldkeepers.id("textures/gacha/parts.png");
    /** Corners in the picture, see tools/gacha_art.py. */
    static final int SHELL = 0, INSIDE = 32, BRASS = 16 << 8, METAL = 16 << 8 | 32, ENAMEL = 16 << 8 | 48, GLASS = 32 << 8, WHITE = 32 << 8 | 16;
    private static final Vector3f SUN = new Vector3f(-.35f, .78f, .52f).normalize();

    private final Vector3f p = new Vector3f(), n = new Vector3f();
    private final Matrix4f view = new Matrix4f();
    private BufferBuilder out;
    /** How bright the place itself is, 0 to 1, and the light that comes out of a capsule. */
    float base = 1, lamp;
    /** Light that shines through a shell from inside, most at the seam. */
    float heat;
    private float seam;
    final Vector3f lampAt = new Vector3f();
    int lampColor;

    void view(Matrix4f m) {
        view.set(m);
    }

    void begin() {
        begin(false);
    }

    void begin(boolean adds) {
        this.adds = adds;
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, PARTS);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.disableCull();
        out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
    }

    void end() {
        MeshData mesh = out.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);
        out = null;
    }

    private void lit(Matrix4f m, float x, float y, float z, float nx, float ny, float nz, float u, float v, int rgb) {
        m.transformPosition(p.set(x, y, z));
        m.transformDirection(n.set(nx, ny, nz)).normalize();
        float r = base * (.62f + .38f * Math.max(0, n.dot(SUN))), g = r, b = r;
        if (lamp > 0) {
            float dx = lampAt.x - p.x, dy = lampAt.y - p.y, dz = lampAt.z - p.z, d2 = dx * dx + dy * dy + dz * dz;
            float k = lamp * Math.max(.2f, .2f + .8f * (n.x * dx + n.y * dy + n.z * dz) / (Mth.sqrt(d2) + 1e-4f)) / (1 + 1.6f * d2);
            r += k * (lampColor >> 16 & 255) / 255;
            g += k * (lampColor >> 8 & 255) / 255;
            b += k * (lampColor & 255) / 255;
        }
        if (heat > 0) {
            float k = heat * (.25f + .75f * seam * seam);
            r += k * (lampColor >> 16 & 255) / 255;
            g += k * (lampColor >> 8 & 255) / 255;
            b += k * (lampColor & 255) / 255;
        }
        out.addVertex(view, p.x, p.y, p.z).setUv(u / 64, v / 64).setColor(part(r, rgb >> 16), part(g, rgb >> 8), part(b, rgb), 255);
    }

    private static int part(float light, int c) {
        return Mth.clamp((int) (light * (c & 255)), 0, 255);
    }

    /** For light that is added: it fades in its color, because the shader throws away what is almost clear. */
    boolean adds;

    /** A point that shines by itself. */
    void bare(Matrix4f m, float x, float y, float z, int rgb, float a) {
        m.transformPosition(p.set(x, y, z));
        float k = Mth.clamp(a, 0, 1), c = adds ? k : 1;
        out.addVertex(view, p.x, p.y, p.z).setUv(24f / 64, 40f / 64).setColor((int) ((rgb >> 16 & 255) * c), (int) ((rgb >> 8 & 255) * c), (int) ((rgb & 255) * c), adds ? 255 : (int) (k * 255));
    }

    /** A wall towards the viewer in cells, so that light can fall on parts of it. */
    void wall(Matrix4f m, float x0, float y0, float x1, float y1, float z, int nx, int ny, int tile, int rgb) {
        int tu = tile & 255, tv = tile >> 8;
        for (int i = 0; i < nx; i++) for (int j = 0; j < ny; j++) {
            float xa = Mth.lerp((float) i / nx, x0, x1), xb = Mth.lerp((i + 1f) / nx, x0, x1), ya = Mth.lerp((float) j / ny, y0, y1), yb = Mth.lerp((j + 1f) / ny, y0, y1);
            lit(m, xa, ya, z, 0, 0, 1, tu, tv + 16, rgb);
            lit(m, xb, ya, z, 0, 0, 1, tu + 16, tv + 16, rgb);
            lit(m, xb, yb, z, 0, 0, 1, tu + 16, tv, rgb);
            lit(m, xa, yb, z, 0, 0, 1, tu, tv, rgb);
        }
    }

    void box(Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, int tile, int rgb) {
        int u = tile & 255, v = tile >> 8, h = tile == BRASS ? 8 : 16;
        float[][] f = {{0, 0, 1, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1}, {0, 0, -1, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0}, {1, 0, 0, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1},
                {-1, 0, 0, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0}, {0, 1, 0, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0}, {0, -1, 0, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1}};
        for (float[] q : f) for (int i = 0; i < 4; i++) lit(m, q[3 + 3 * i], q[4 + 3 * i], q[5 + 3 * i], q[0], q[1], q[2], u + (i == 1 || i == 2 ? 16 : 0), v + (i < 2 ? h : 0), rgb);
    }

    /** Half a capsule with its brass rim. open: one can look into it. */
    void half(Matrix4f m, float r, boolean top, int rgb, int seg, int rings, boolean open) {
        float s = top ? 1 : -1;
        for (int layer = 0; layer < (open ? 2 : 1); layer++) {
            float q = layer == 0 ? r : r * .9f, turn = layer == 0 ? 1 : -1;
            int tu = layer == 0 ? SHELL : INSIDE;
            for (int j = 0; j < rings; j++) for (int i = 0; i < seg; i++) {
                float a0 = Mth.HALF_PI * j / rings, a1 = Mth.HALF_PI * (j + 1) / rings, b0 = Mth.TWO_PI * i / seg, b1 = Mth.TWO_PI * (i + 1) / seg, am = (a0 + a1) / 2, bm = (b0 + b1) / 2;
                float nx = turn * Mth.sin(am) * Mth.cos(bm), ny = turn * s * Mth.cos(am), nz = turn * Mth.sin(am) * Mth.sin(bm), u0 = tu + 32f * i / seg, u1 = tu + 32f * (i + 1) / seg, v0 = 16f * j / rings, v1 = 16f * (j + 1) / rings;
                seam = (float) j / rings;
                lit(m, q * Mth.sin(a0) * Mth.cos(b0), s * q * 1.08f * Mth.cos(a0), q * Mth.sin(a0) * Mth.sin(b0), nx, ny, nz, u0, v0, rgb);
                lit(m, q * Mth.sin(a0) * Mth.cos(b1), s * q * 1.08f * Mth.cos(a0), q * Mth.sin(a0) * Mth.sin(b1), nx, ny, nz, u1, v0, rgb);
                seam = (j + 1f) / rings;
                lit(m, q * Mth.sin(a1) * Mth.cos(b1), s * q * 1.08f * Mth.cos(a1), q * Mth.sin(a1) * Mth.sin(b1), nx, ny, nz, u1, v1, rgb);
                lit(m, q * Mth.sin(a1) * Mth.cos(b0), s * q * 1.08f * Mth.cos(a1), q * Mth.sin(a1) * Mth.sin(b0), nx, ny, nz, u0, v1, rgb);
            }
        }
        seam = 1;
        float o = r * 1.08f, h = s * r * .13f, in = r * .88f;
        int v = top ? 16 : 20;
        for (int i = 0; i < seg; i++) {
            float b0 = Mth.TWO_PI * i / seg, b1 = Mth.TWO_PI * (i + 1) / seg, c0 = Mth.cos(b0), s0 = Mth.sin(b0), c1 = Mth.cos(b1), s1 = Mth.sin(b1), nx = Mth.cos((b0 + b1) / 2), nz = Mth.sin((b0 + b1) / 2), u0 = 32f * i / seg, u1 = 32f * (i + 1) / seg;
            lit(m, o * c0, h, o * s0, nx, 0, nz, u0, top ? v : v + 4, 0xFFFFFF);
            lit(m, o * c1, h, o * s1, nx, 0, nz, u1, top ? v : v + 4, 0xFFFFFF);
            lit(m, o * c1, 0, o * s1, nx, 0, nz, u1, top ? v + 4 : v, 0xFFFFFF);
            lit(m, o * c0, 0, o * s0, nx, 0, nz, u0, top ? v + 4 : v, 0xFFFFFF);
            for (float y : open ? new float[]{0, h} : new float[]{h}) {
                float ny = y == 0 ? -s : s;
                lit(m, o * c0, y, o * s0, 0, ny, 0, u0, v, 0xFFFFFF);
                lit(m, o * c1, y, o * s1, 0, ny, 0, u1, v, 0xFFFFFF);
                lit(m, in * c1, y, in * s1, 0, ny, 0, u1, v + 3, 0xFFFFFF);
                lit(m, in * c0, y, in * s0, 0, ny, 0, u0, v + 3, 0xFFFFFF);
            }
        }
    }

    /** The streaks on the glass. */
    void glass(Matrix4f m, float x0, float y0, float x1, float y1, float z, float a) {
        float[][] q = {{x0, y0, 0, 48}, {x1, y0, 16, 48}, {x1, y1, 16, 32}, {x0, y1, 0, 32}};
        for (float[] c : q) {
            m.transformPosition(p.set(c[0], c[1], z));
            out.addVertex(view, p.x, p.y, p.z).setUv(c[2] / 64, c[3] / 64).setColor(1, 1, 1, a);
        }
    }

    /** A flat ring that fades from the inside out, in the plane of a and b. */
    void ring(Matrix4f m, Vector3f at, Vector3f a, Vector3f b, float r0, float r1, int c0, float a0, int c1, float a1, int steps) {
        for (int i = 0; i < steps; i++) {
            float t0 = Mth.TWO_PI * i / steps, t1 = Mth.TWO_PI * (i + 1) / steps;
            spot(m, at, a, b, r0 * Mth.cos(t0), r0 * Mth.sin(t0), c0, a0);
            spot(m, at, a, b, r0 * Mth.cos(t1), r0 * Mth.sin(t1), c0, a0);
            spot(m, at, a, b, r1 * Mth.cos(t1), r1 * Mth.sin(t1), c1, a1);
            spot(m, at, a, b, r1 * Mth.cos(t0), r1 * Mth.sin(t0), c1, a1);
        }
    }

    /** Soft light around a point. */
    void halo(Matrix4f m, Vector3f at, Vector3f a, Vector3f b, float r, int inside, int outside, float alpha) {
        float[] far = {0, .16f, .34f, .6f, 1}, weak = {1, .58f, .27f, .07f, 0};
        for (int i = 0; i < 4; i++) ring(m, at, a, b, r * far[i], r * far[i + 1], i == 0 ? inside : outside, alpha * weak[i], outside, alpha * weak[i + 1], 24);
    }

    /** One ray from the middle, narrow inside and wide outside. */
    void ray(Matrix4f m, Vector3f at, Vector3f a, Vector3f b, float turn, float wide, float r0, float r1, int rgb, float a0, float a1) {
        spot(m, at, a, b, r0 * Mth.cos(turn - wide), r0 * Mth.sin(turn - wide), rgb, a0);
        spot(m, at, a, b, r0 * Mth.cos(turn + wide), r0 * Mth.sin(turn + wide), rgb, a0);
        spot(m, at, a, b, r1 * Mth.cos(turn + wide), r1 * Mth.sin(turn + wide), rgb, a1);
        spot(m, at, a, b, r1 * Mth.cos(turn - wide), r1 * Mth.sin(turn - wide), rgb, a1);
    }

    /** A point at x along a and y along b from the middle. */
    void spot(Matrix4f m, Vector3f at, Vector3f a, Vector3f b, float x, float y, int rgb, float alpha) {
        bare(m, at.x + a.x * x + b.x * y, at.y + a.y * x + b.y * y, at.z + a.z * x + b.z * y, rgb, alpha);
    }
}
