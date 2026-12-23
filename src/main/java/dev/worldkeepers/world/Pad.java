package dev.worldkeepers.world;

import dev.worldkeepers.world.WorldSystem.Site;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

import java.util.List;

/** Level ground under a building. It follows the building's own outline and fades into the landscape over {@code blend} blocks. */
final class Pad {
    private static final SimplexNoise RAGGED = new SimplexNoise(RandomSource.create(77));
    /** How far noise may push the edge outwards. */
    private static final int WOBBLE = 6;

    final int x0, z0, x1, z1, y, blend, top;
    final boolean roof;
    private final BlockPos at;
    private final Rotation back;
    /** Everything that may ever stand here. Empty means the plain rectangle. */
    private final List<Build> builds;

    Pad(int x0, int z0, int x1, int z1, int y, int blend, int top, boolean roof) {
        this(new BoundingBox(x0, y, z0, x1, top, z1), y, blend, roof, BlockPos.ZERO, Rotation.NONE, List.of());
    }

    Pad(Site s, int y, int blend, List<Build> builds) {
        this(s.box(), y, blend, false, s.center(), Build.back(s.rotation()), builds);
    }

    private Pad(BoundingBox b, int y, int blend, boolean roof, BlockPos at, Rotation back, List<Build> builds) {
        x0 = b.minX();
        z0 = b.minZ();
        x1 = b.maxX();
        z1 = b.maxZ();
        top = b.maxY();
        this.y = y;
        this.blend = blend;
        this.roof = roof;
        this.at = at;
        this.back = back;
        this.builds = builds;
    }

    private double box(double x, double z) {
        double dx = Math.max(0, Math.max(x0 - x, x - x1)), dz = Math.max(0, Math.max(z0 - z, z - z1));
        return dx == 0 ? dz : dz == 0 ? dx : Math.sqrt(dx * dx + dz * dz);
    }

    /** Distance to the outline itself, negative inside. */
    double outline(int x, int z) {
        double box = box(x, z);
        if (builds.isEmpty() || box > blend + WOBBLE + 2) return box > 0 ? box : -depthOfBox(x, z);
        double best = 1e9;
        for (Build b : builds) {
            BlockPos p = Build.turn(x - at.getX(), 0, z - at.getZ(), back);
            best = Math.min(best, b.foot().distance(p.getX() + b.bx, p.getZ() + b.bz));
        }
        return best;
    }

    /** 0 on level ground, which reaches a few ragged blocks beyond the outline. */
    double distance(int x, int z) {
        double d = outline(x, z);
        if (d <= 0 || d > blend + WOBBLE) return Math.max(0, d);
        return Math.max(0, d - 3 - 2.2 * RAGGED.getValue(x / 21., z / 21.) - .8 * RAGGED.getValue(x / 6., z / 6.));
    }

    private double depthOfBox(double x, double z) {
        return Math.min(Math.min(x - x0, x1 - x), Math.min(z - z0, z1 - z));
    }

    /** Blocks to the edge, for places inside. */
    double depth(int x, int z) {
        return -outline(x, z);
    }

    /** What the building itself puts on the ground here, see {@link Foot}. */
    byte what(int x, int z) {
        if (x < x0 || x > x1 || z < z0 || z > z1) return Foot.FREE;
        if (builds.isEmpty()) return Foot.BUILT;
        BlockPos p = Build.turn(x - at.getX(), 0, z - at.getZ(), back);
        byte most = 0;
        for (Build b : builds) most = (byte) Math.max(most, b.foot().what(p.getX() + b.bx, p.getZ() + b.bz));
        return most;
    }

    boolean touches(int ax, int az, int bx, int bz) {
        int far = blend + WOBBLE;
        return ax <= x1 + far && bx >= x0 - far && az <= z1 + far && bz >= z0 - far;
    }

    boolean contains(int x, int z, int margin) {
        return x >= x0 - margin && x <= x1 + margin && z >= z0 - margin && z <= z1 + margin && outline(x, z) <= margin;
    }
}
