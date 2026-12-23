package dev.worldkeepers.world;

import dev.worldkeepers.core.Content;
import dev.worldkeepers.world.Plan.Place;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

import java.util.*;

/** Roads from every site's front door to the nearest road, found by looking for the easiest way through the landscape. */
final class Roads {
    /** One straight piece, seven to nine blocks at most. along counts blocks from the start of its road. */
    record Way(float x0, float y0, float z0, float x1, float y1, float z1, float along, boolean bridge) {}

    record Hit(double side, double y, double along, boolean bridge) {
        double d() {
            return Math.abs(side);
        }
    }

    record Post(BlockPos at, int index, double dx, double dz) {}

    /** What reaches into one chunk. */
    record Near(List<Pad> pads, List<Way> ways) {
        static final Near NONE = new Near(List.of(), List.of());
    }

    static final Roads NONE = new Roads();
    static final double HALF = 2.3, BLEND = 11;
    private static final double REACH = HALF + BLEND + 1;
    private static final SimplexNoise WINDING = new SimplexNoise(RandomSource.create(5));

    private final Map<Long, List<Way>> chunks = new HashMap<>();
    /** Lamps and whatever else stands beside the road. */
    final Map<Long, List<Post>> posts = new HashMap<>();
    int length;

    private Land land;
    private List<Pad> pads = List.of();
    private int step, ox, oz;
    private final Map<Long, Integer> ground = new HashMap<>();
    private final List<double[]> laid = new ArrayList<>();

    private final boolean paved;

    private Roads() {
        paved = false;
    }

    Roads(Land land, List<Place> places, boolean wild, boolean paved) {
        this.paved = paved;
        this.land = land;
        step = wild ? 32 : 12;
        List<Place> stops = new ArrayList<>();
        for (Place p : places) {
            Build b = p.build();
            if (p.pad() == null || p.pad().roof || Math.max(b.sx, b.sz) < 18 || !Content.flag(p.site().json(), "road", true)) continue;
            if (Layout.arrival(p.site())) stops.addFirst(p);
            else stops.add(p);
        }
        if (stops.size() < 2) return;
        pads = stops.stream().map(Place::pad).toList();
        Place hub = stops.removeFirst();
        ox = hub.site().center().getX();
        oz = hub.site().center().getZ();
        stops.sort(Comparator.comparingDouble(p -> p.site().center().distSqr(hub.site().center())));
        Map<Long, Integer> open = new HashMap<>();
        List<double[]> doors = new ArrayList<>();
        for (Direction dir : wild ? List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST) : List.of(front(hub))) {
            double[] door = door(hub, dir);
            open.put(cell(door[3], door[4]), -1 - doors.size());
            doors.add(door);
        }
        Set<Integer> used = new HashSet<>();
        for (Place p : stops) {
            double[] from = door(p, front(p));
            List<Long> way = search(cell(from[3], from[4]), open.keySet());
            if (way.isEmpty()) continue;
            int end = open.get(way.getLast());
            List<double[]> line = new ArrayList<>(List.of(new double[]{from[0], from[2]}, new double[]{from[3], from[4]}));
            for (int i = 1; i < way.size() - 1; i++) line.add(new double[]{x(way.get(i)), z(way.get(i))});
            double last;
            if (end < 0) {
                double[] door = doors.get(-1 - end);
                used.add(end);
                line.add(new double[]{door[3], door[4]});
                line.add(new double[]{door[0], door[2]});
                last = door[1];
            } else {
                double[] join = null;
                double x = x(way.getLast()), z = z(way.getLast()), best = 1e9;
                for (double[] q : laid) if (Math.hypot(q[0] - x, q[2] - z) < best) {
                    best = Math.hypot(q[0] - x, q[2] - z);
                    join = q;
                }
                if (join == null) continue;
                line.add(new double[]{join[0], join[2]});
                last = join[1];
            }
            for (long c : way) open.putIfAbsent(c, laid.size());
            lay(line, from[1], last);
        }
        ground.clear();
    }

    /** The roads of a save as numbers: count, then x y z in sixteenths, height of the ground in blocks. */
    final List<int[]> saved = new ArrayList<>();

    Roads(Land land, List<Place> places, List<int[]> saved, boolean paved) {
        this.paved = paved;
        this.land = land;
        pads = places.stream().map(Place::pad).filter(p -> p != null && !p.roof).toList();
        for (int[] s : saved) {
            int n = s.length / 4;
            double[] x = new double[n], y = new double[n], z = new double[n], g = new double[n];
            for (int i = 0; i < n; i++) {
                x[i] = s[i * 4] / 16.;
                y[i] = s[i * 4 + 1] / 16.;
                z[i] = s[i * 4 + 2] / 16.;
                g[i] = s[i * 4 + 3];
            }
            cut(x, y, z, g);
        }
    }

    private static Direction front(Place p) {
        return p.site().rotation().rotate(p.build().front);
    }

    /** x y z of the door, x z of a point some way before it. */
    private double[] door(Place p, Direction dir) {
        BlockPos c = p.site().center();
        Build b = p.build();
        Rotation back = Build.back(p.site().rotation());
        int far = 0;
        for (int i = 1; i < 260; i++) {
            BlockPos q = Build.turn(dir.getStepX() * i, 0, dir.getStepZ() * i, back);
            int x = q.getX() + b.bx, z = q.getZ() + b.bz;
            if (x < 0 || z < 0 || x >= b.sx || z >= b.sz) break;
            if (b.foot().what(x, z) != Foot.FREE) far = i;
        }
        double x = c.getX() + .5 + dir.getStepX() * (far + 1), z = c.getZ() + .5 + dir.getStepZ() * (far + 1);
        return new double[]{x, p.pad().y, z, x + dir.getStepX() * 13, z + dir.getStepZ() * 13};
    }

    // ------------------------------------------------------------ the way

    private long cell(double x, double z) {
        return ChunkPos.asLong((int) Math.round((x - ox) / step), (int) Math.round((z - oz) / step));
    }

    private int x(long cell) {
        return ox + ChunkPos.getX(cell) * step;
    }

    private int z(long cell) {
        return oz + ChunkPos.getZ(cell) * step;
    }

    private int height(long cell) {
        return ground.computeIfAbsent(cell, c -> land.plain(x(c), z(c)));
    }

    private List<Long> search(long from, Set<Long> goal) {
        record Open(long cell, double cost) {}
        Map<Long, Double> cost = new HashMap<>();
        Map<Long, Long> before = new HashMap<>();
        PriorityQueue<Open> queue = new PriorityQueue<>(Comparator.comparingDouble(Open::cost));
        cost.put(from, 0.);
        queue.add(new Open(from, 0));
        for (int n = 0; !queue.isEmpty() && n < 30000; n++) {
            Open o = queue.poll();
            if (o.cost > cost.get(o.cell)) continue;
            if (goal.contains(o.cell)) {
                LinkedList<Long> way = new LinkedList<>();
                for (Long c = o.cell; c != null; c = before.get(c)) way.addFirst(c);
                return new ArrayList<>(way);
            }
            int g = height(o.cell);
            for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) {
                if (i == 0 && k == 0) continue;
                long next = ChunkPos.asLong(ChunkPos.getX(o.cell) + i, ChunkPos.getZ(o.cell) + k);
                double length = step * Math.sqrt(i * i + k * k);
                if (Math.hypot(x(next) - ox, z(next) - oz) > Math.min(1400, land.limit())) continue;
                double crowd = 1;
                for (Pad p : pads) if (p.contains(x(next), z(next), 7)) crowd = 40;
                int h = height(next);
                if (h == Land.NONE) continue;
                double slope = g == Land.NONE ? 0 : Math.abs(h - g) / length;
                double c = o.cost + length * crowd * (1 + 9 * slope + 30 * slope * slope + (h <= land.wet() ? 2.5 : 0));
                if (c >= cost.getOrDefault(next, 1e18)) continue;
                cost.put(next, c);
                before.put(next, o.cell);
                queue.add(new Open(next, c));
            }
        }
        return List.of();
    }

    /** Rounds the corners, finds a gentle height and cuts the line into pieces. */
    private void lay(List<double[]> line, double first, double last) {
        for (int n = 0; n < 3; n++) {
            List<double[]> soft = new ArrayList<>(List.of(line.getFirst()));
            for (int i = 0; i < line.size() - 1; i++) {
                double[] a = line.get(i), b = line.get(i + 1);
                soft.add(new double[]{a[0] * .75 + b[0] * .25, a[1] * .75 + b[1] * .25});
                soft.add(new double[]{a[0] * .25 + b[0] * .75, a[1] * .25 + b[1] * .75});
            }
            soft.add(line.getLast());
            line = soft;
        }
        double whole = 0;
        for (int i = 1; i < line.size(); i++) whole += Math.hypot(line.get(i)[0] - line.get(i - 1)[0], line.get(i)[1] - line.get(i - 1)[1]);
        double piece = land instanceof Wild ? 6 : 4, at = 0, next = 0;
        List<double[]> p = new ArrayList<>();
        for (int i = 1; i < line.size(); i++) {
            double[] a = line.get(i - 1), b = line.get(i);
            double l = Math.hypot(b[0] - a[0], b[1] - a[1]);
            for (; next < at + l; next += piece) {
                double f = (next - at) / l, x = a[0] + (b[0] - a[0]) * f, z = a[1] + (b[1] - a[1]) * f, free = Math.clamp(Math.min(next, whole - next) / 30 - .3, 0, 1);
                p.add(new double[]{x + free * 4 * WINDING.getValue(x / 47, z / 47), 0, z + free * 4 * WINDING.getValue(x / 47 + 90, z / 47), next});
            }
            at += l;
        }
        p.add(new double[]{line.getLast()[0], 0, line.getLast()[1], whole});
        int n = p.size(), wet = land.wet() == Land.NONE ? -1000 : land.wet();
        double[] g = new double[n], y = new double[n];
        for (int i = 0; i < n; i++) {
            int x = (int) Math.floor(p.get(i)[0]), z = (int) Math.floor(p.get(i)[2]), h = land.plain(x, z);
            g[i] = h == Land.NONE ? first : Terrain.level(pads, x, z, h);
            y[i] = Math.max(g[i], wet + 2);
        }
        y[0] = first;
        y[n - 1] = last;
        for (int k = 0; k < 50; k++) for (int i = 1; i < n - 1; i++) y[i] = Math.max(g[i] <= wet ? wet + 2 : -1000, y[i] * .5 + (y[i - 1] + y[i + 1]) * .25);
        for (int i = 1; i < n - 1; i++) y[i] = Math.clamp(y[i], y[i - 1] - piece * .5, y[i - 1] + piece * .5);
        for (int i = n - 2; i > 0; i--) y[i] = Math.clamp(y[i], y[i + 1] - piece * .5, y[i + 1] + piece * .5);
        double[] x = new double[n], z = new double[n];
        for (int i = 0; i < n; i++) {
            x[i] = p.get(i)[0];
            z[i] = p.get(i)[2];
            laid.add(new double[]{x[i], y[i], z[i]});
        }
        cut(x, y, z, g);
    }

    private void cut(double[] x, double[] y, double[] z, double[] g) {
        int n = x.length, wet = land.wet() == Land.NONE ? -1000 : land.wet(), side = 1;
        int[] keep = new int[n * 4];
        for (int i = 0; i < n; i++) {
            keep[i * 4] = (int) Math.round(x[i] * 16);
            keep[i * 4 + 1] = (int) Math.round(y[i] * 16);
            keep[i * 4 + 2] = (int) Math.round(z[i] * 16);
            keep[i * 4 + 3] = (int) Math.floor(g[i]);
        }
        saved.add(keep);
        double along = 0, every = paved ? 12 : land instanceof Terrain t && !Content.flag(Content.obj(Content.world(t.ns), "sky"), "sun", true) ? 26 : 44, post = every;
        int index = 0;
        for (int i = 1; i < n; i++) {
            boolean bridge = g[i] <= wet || g[i - 1] <= wet || y[i] - g[i] > 5 || y[i - 1] - g[i - 1] > 5;
            double dx = x[i] - x[i - 1], dz = z[i] - z[i - 1], l = Math.max(.1, Math.hypot(dx, dz));
            Way w = new Way((float) x[i - 1], (float) y[i - 1], (float) z[i - 1], (float) x[i], (float) y[i], (float) z[i], (float) along, bridge);
            for (int cx = (int) Math.floor(Math.min(x[i - 1], x[i]) - REACH) >> 4; cx <= (int) Math.floor(Math.max(x[i - 1], x[i]) + REACH) >> 4; cx++)
                for (int cz = (int) Math.floor(Math.min(z[i - 1], z[i]) - REACH) >> 4; cz <= (int) Math.floor(Math.max(z[i - 1], z[i]) + REACH) >> 4; cz++) chunks.computeIfAbsent(ChunkPos.asLong(cx, cz), k -> new ArrayList<>()).add(w);
            along += l;
            if (along < post || bridge || i > n - 4) continue;
            post = along + every;
            side = -side;
            double off = paved ? HALF + 1.2 : 4;
            Post lamp = new Post(BlockPos.containing(x[i] - dz / l * off * side, y[i], z[i] + dx / l * off * side), index++, dx / l, dz / l);
            if (pads.stream().noneMatch(q -> q.contains(lamp.at.getX(), lamp.at.getZ(), 3))) posts.computeIfAbsent(ChunkPos.asLong(lamp.at), k -> new ArrayList<>()).add(lamp);
        }
        length += (int) along;
    }

    // ------------------------------------------------------------ asking

    List<Way> chunk(int cx, int cz) {
        return chunks.getOrDefault(ChunkPos.asLong(cx, cz), List.of());
    }

    boolean near(int x, int z, double radius) {
        for (int cx = (int) Math.floor(x - radius) >> 4; cx <= (int) Math.floor(x + radius) >> 4; cx++) for (int cz = (int) Math.floor(z - radius) >> 4; cz <= (int) Math.floor(z + radius) >> 4; cz++) {
            Hit h = hit(chunk(cx, cz), x, z);
            if (h != null && h.d() < radius) return true;
        }
        return false;
    }

    /** The nearest place on the road, or null. */
    static Hit hit(List<Way> ways, double x, double z) {
        if (ways.isEmpty()) return null;
        x += .5;
        z += .5;
        double best = REACH * REACH, f = 0;
        Way way = null;
        for (Way w : ways) {
            double dx = w.x1 - w.x0, dz = w.z1 - w.z0, l = dx * dx + dz * dz, t = l < 1e-6 ? 0 : Math.clamp(((x - w.x0) * dx + (z - w.z0) * dz) / l, 0, 1), ex = w.x0 + dx * t - x, ez = w.z0 + dz * t - z, d = ex * ex + ez * ez;
            if (d >= best) continue;
            best = d;
            way = w;
            f = t;
        }
        if (way == null) return null;
        double turn = (way.x1 - way.x0) * (z - way.z0) - (way.z1 - way.z0) * (x - way.x0);
        return new Hit(Math.copySign(Math.sqrt(best), turn), way.y0 + (way.y1 - way.y0) * f, way.along + f * Math.hypot(way.x1 - way.x0, way.z1 - way.z0), way.bridge);
    }
}
