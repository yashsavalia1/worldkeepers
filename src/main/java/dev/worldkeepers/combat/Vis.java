package dev.worldkeepers.combat;

import dev.worldkeepers.core.Fx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Shapes of light, drawn by the client. Colours are 0xRRGGBB, life in ticks. */
public final class Vis {
    public static final int SLASH = 0, RING = 1, DISC = 2, ORB = 3, PILLAR = 4, WALL = 5, BEAM = 6;

    private Vis() {}

    /** A blade's trail in front of a point. roll 0 goes from right to left, 180 back, 90 from above. */
    public static void slash(ServerLevel level, Vec3 at, float yaw, float pitch, float roll, float radius, float arc, int color, int life) {
        draw(level, SLASH, at, yaw, pitch, roll, radius, arc, color, life);
    }

    /** Grows outward along the ground. */
    public static void ring(ServerLevel level, Vec3 at, float radius, int color, int life) {
        draw(level, RING, at, 0, 0, 0, radius, .5f, color, life);
    }

    /** Lies on the ground and stays. */
    public static void disc(ServerLevel level, Vec3 at, float radius, int color, int life) {
        draw(level, DISC, at, 0, 0, 0, radius, 0, color, life);
    }

    public static void orb(ServerLevel level, Vec3 at, float radius, int color, int life) {
        draw(level, ORB, at, 0, 0, 0, radius, 0, color, life);
    }

    public static void pillar(ServerLevel level, Vec3 at, float width, float height, int color, int life) {
        draw(level, PILLAR, at, 0, 0, 0, height, width, color, life);
    }

    /** Stands across the direction of yaw. */
    public static void wall(ServerLevel level, Vec3 at, float yaw, float width, float height, int color, int life) {
        draw(level, WALL, at, yaw, 0, 0, height, width, color, life);
    }

    public static void beam(ServerLevel level, Vec3 from, Vec3 to, float width, int color, int life) {
        Vec3 d = to.subtract(from);
        draw(level, BEAM, from, (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())), 0, (float) d.length(), width, color, life);
    }

    private static void draw(ServerLevel level, int kind, Vec3 at, float yaw, float pitch, float roll, float size, float width, int color, int life) {
        Fx.near(level, at, 72, new CombatNet.Draw(kind, at, yaw, pitch, roll, size, width, color, life));
    }
}
