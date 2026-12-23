package dev.worldkeepers.world;

import java.util.Arrays;

/** The real outline of a building's ground floor, as a map of distances around it. In the building's own directions. */
final class Foot {
    static final int MARGIN = 14;
    /** Gaps up to about twice this wide count as part of the building. */
    private static final int CLOSE = 8;
    static final byte FREE = 0, LAWN = 1, BUILT = 2;

    final int w, d;
    private final short[] far;
    private final byte[] what;

    Foot(int sx, int sz, byte[] ground) {
        w = sx + 2 * MARGIN;
        d = sz + 2 * MARGIN;
        what = new byte[w * d];
        boolean[] in = new boolean[w * d];
        for (int z = 0; z < sz; z++) for (int x = 0; x < sx; x++) {
            int i = (z + MARGIN) * w + x + MARGIN;
            what[i] = ground[z * sx + x];
            in[i] = what[i] != FREE;
        }
        float[] a = spread(in, true);
        for (int i = 0; i < in.length; i++) in[i] = a[i] <= CLOSE;
        a = spread(in, false);
        for (int i = 0; i < in.length; i++) in[i] = what[i] != FREE || a[i] > CLOSE;
        float[] out = spread(in, true), deep = spread(in, false);
        far = new short[w * d];
        for (int i = 0; i < far.length; i++) far[i] = (short) Math.clamp((out[i] - deep[i]) * 64, -32000, 32000);
    }

    /** Distance to the nearest cell whose value is {@code to}, by two sweeps. */
    private float[] spread(boolean[] in, boolean to) {
        float[] f = new float[w * d];
        Arrays.fill(f, 400);
        for (int i = 0; i < f.length; i++) if (in[i] == to) f[i] = 0;
        for (int z = 0; z < d; z++) for (int x = 0; x < w; x++) {
            int i = z * w + x;
            float v = f[i];
            if (x > 0) v = Math.min(v, f[i - 1] + 1);
            if (z > 0) {
                v = Math.min(v, f[i - w] + 1);
                if (x > 0) v = Math.min(v, f[i - w - 1] + 1.4f);
                if (x < w - 1) v = Math.min(v, f[i - w + 1] + 1.4f);
            }
            f[i] = v;
        }
        for (int z = d - 1; z >= 0; z--) for (int x = w - 1; x >= 0; x--) {
            int i = z * w + x;
            float v = f[i];
            if (x < w - 1) v = Math.min(v, f[i + 1] + 1);
            if (z < d - 1) {
                v = Math.min(v, f[i + w] + 1);
                if (x > 0) v = Math.min(v, f[i + w - 1] + 1.4f);
                if (x < w - 1) v = Math.min(v, f[i + w + 1] + 1.4f);
            }
            f[i] = v;
        }
        return f;
    }

    /** Blocks to the outline, negative inside. x and z count from the corner of the building's box. */
    double distance(int x, int z) {
        int u = Math.clamp(x + MARGIN, 0, w - 1), v = Math.clamp(z + MARGIN, 0, d - 1);
        double over = Math.hypot(x + MARGIN - u, z + MARGIN - v);
        return over + far[v * w + u] / 64.;
    }

    byte what(int x, int z) {
        int u = x + MARGIN, v = z + MARGIN;
        return u < 0 || v < 0 || u >= w || v >= d ? FREE : what[v * w + u];
    }
}
