package dev.worldkeepers.ride;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The numbers behind the wing and the rope. Pure, so that a test can fly without a player. */
public final class Physics {
    /** gravity, drag, how fast it turns, top speed, what a climb gives. One row per glider. Climbing always costs more than the dive gave. */
    private static final double[][] WING = {{.056, .980, .12, 1.05, 5}, {.050, .985, .15, 1.4, 4.5}, {.044, .989, .19, 1.8, 4.2}, {.040, .990, .20, 1.9, 4.2}};
    /** The Sky Wings. One level more climbs twice as fast. */
    public static final int WINGS = 4;

    private Physics() {}

    /** One tick in the air. pitch and yaw like an entity's, weight 1 = the Overworld's gravity, rise: warm air. */
    public static Vec3 glide(Vec3 v, float pitch, float yaw, int level, double weight, double rise) {
        double[] w = WING[Mth.clamp(level, 1, WING.length) - 1];
        double r = Math.toRadians(pitch), c = Math.cos(r) * Math.cos(r), lx = -Math.sin(Math.toRadians(yaw)), lz = Math.cos(Math.toRadians(yaw));
        double x = v.x, y = v.y, z = v.z, e = Math.hypot(x, z);
        y += w[0] * weight * (-1 + c * .75);
        if (y < 0) {
            double m = -y * .1 * c;
            x += lx * m;
            y += m;
            z += lz * m;
        }
        if (pitch < 0) {
            double m = e * Math.sin(-r) * .04;
            x -= lx * m * 2;
            y += m * w[4];
            z -= lz * m * 2;
        } else {
            double m = Math.sin(r) * .02;
            x += lx * m;
            z += lz * m;
        }
        x = (x + (lx * e - x) * w[2]) * w[1];
        z = (z + (lz * e - z) * w[2]) * w[1];
        // The Sky Wings climb wherever one looks, without a dive before it.
        if (level >= WINGS && pitch < -5) {
            y += ((level > WINGS ? .84 : .42) * Math.sin(-r) - y) * .15;
            x += (lx * .75 * Math.cos(r) - x) * .06;
            z += (lz * .75 * Math.cos(r) - z) * .06;
        }
        Vec3 out = new Vec3(x, y * .98, z);
        double s = out.length();
        if (s > w[3]) out = out.scale(1 - (1 - w[3] / s) * .2);
        return out.add(0, rise, 0);
    }

    /** One tick on the rope. pull: how hard it reels in. The speed along the circle is never touched, that is what makes a swing. */
    public static Vec3 swing(Vec3 v, Vec3 toAnchor, double length, Vec3 wish, double pull, double weight) {
        double dist = Math.max(.01, toAnchor.length());
        Vec3 n = toAnchor.scale(1 / dist);
        v = v.add(wish.scale(.032)).add(0, -.062 * weight, 0).add(n.scale(pull));
        double out = v.dot(n);
        if (dist > length && out < 0) v = v.subtract(n.scale(out));
        if (dist > length) v = v.add(n.scale(Math.min(.2, (dist - length) * .1)));
        double s = v.length();
        return v.scale(s > 1.9 ? 1.9 / s : .996);
    }
}
