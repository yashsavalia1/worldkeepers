package dev.worldkeepers.world;

import com.google.gson.JsonObject;
import dev.worldkeepers.core.Content;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** The shape of one world, a pure function of its content and the seed. */
final class Terrain implements Land {
    record Zone(String id, JsonObject json, String where, double a, double b, double base, double amp, BlockState top, BlockState under, BlockState stone, boolean mirror, double wild, boolean[] around) {}

    /** One column of the world: up to four solid spans, bottom to top. */
    static final class Column {
        int x, z, zone, ground, roof, spans;
        final int[] lo = new int[4], hi = new int[4];
        final double[] weights;
        /** 0 whole, 1 gone: how far the edge of the world has torn this column. */
        double torn;
        boolean pad;

        /** Cache for the biome lookup, which asks for the same column many times. */
        private int seenX = NONE, seenZ, seen;

        /** The first solid span that hangs free above the ground, or 4. */
        int hung = 4;

        Column(Terrain t) {
            weights = new double[t.zones.length];
        }

        void add(int l, int h) {
            if (h < l || spans == 4) return;
            lo[spans] = l;
            hi[spans++] = h;
        }
    }

    final String ns, kind;
    final Zone[] zones;
    final int minY, height, mirror;
    final double base, amp, rough, scale, roofY, roofAmp;
    /** 0 is endless. */
    final double edge;
    final int fluidLevel;
    final BlockState stone, deep, fluid, paper;
    private final long seed;
    private final int cx, cz;
    private final double[] share;
    private final Spread.Points points;
    private final ThreadLocal<double[]> nearest;
    /** Some zones begin or end at a height. */
    private final boolean layered;
    /** Height and swing of each plot of a quilt. */
    private final Map<Long, double[]> plots = new ConcurrentHashMap<>();
    private final boolean quilt, islands, cavern, solidBelow, roads;
    /** How wild the land is: peaks, canyons, and what stands or floats on it. 0 is off, 1 the usual. A zone sets its own with "drama". */
    private final double drama, spires, arches, canyons, floats;
    /** Known once the sites stand. Nothing wild grows where a building or a road goes. */
    private volatile Plan plan;
    private final Map<Long, Wonder> wonders = new ConcurrentHashMap<>();
    private final SimplexNoise[] n = new SimplexNoise[14];
    private final ThreadLocal<Column> scratch = ThreadLocal.withInitial(() -> new Column(this));

    Terrain(String ns, JsonObject world, long seed, int cx, int cz) {
        JsonObject gen = Content.obj(world, "gen");
        this.ns = ns;
        this.seed = Rnd.mix(seed + ns.hashCode());
        this.cx = cx;
        this.cz = cz;
        kind = Content.str(gen, "kind", "void");
        base = Content.num(gen, "base", 64);
        amp = Content.num(gen, "amp", 12);
        rough = Content.num(gen, "rough", .5);
        scale = Math.max(8, Content.num(gen, "scale", 90));
        roofY = Content.num(gen, "roof", 140);
        roofAmp = Content.num(gen, "roof_amp", 20);
        edge = Content.num(gen, "edge", 0);
        minY = Content.integer(gen, "min_y", -64);
        height = Content.integer(gen, "height", 384);
        mirror = Content.integer(gen, "mirror", 0);
        stone = Build.state(Content.str(gen, "stone", "minecraft:stone"));
        deep = Build.state(Content.str(gen, "deep", Content.str(gen, "stone", "minecraft:stone")));
        String f = Content.str(gen, "fluid", "");
        fluid = f.isEmpty() ? null : Build.state(f);
        fluidLevel = fluid == null ? NONE : Content.integer(gen, "level", 50);
        Block sheet = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse("worldkeepers:paper")).orElse(Blocks.WHITE_WOOL);
        paper = sheet.defaultBlockState();
        roads = Content.flag(gen, "roads", true);
        drama = Content.num(gen, "drama", 1);
        spires = Content.num(gen, "spires", drama);
        arches = Content.num(gen, "arches", drama);
        canyons = Content.num(gen, "canyons", drama);
        floats = Content.num(gen, "floats", drama * .6);
        quilt = kind.equals("quilt");
        islands = kind.equals("islands");
        cavern = kind.equals("cavern");
        solidBelow = quilt || cavern || kind.equals("hills") || kind.equals("sea");
        List<String> places = Spread.names(ns);
        points = new Spread.Points(this.seed, places.size(), ns.equals("firstmark") ? 0 : Spread.hub(ns));
        nearest = ThreadLocal.withInitial(() -> new double[places.size()]);
        zones = Content.objects(world, "zones").stream().map(z -> {
            JsonObject w = Content.obj(z, "where");
            String type = Content.str(w, "type", "");
            double a = switch (type) {
                case "ring" -> Content.num(w, "r0", 0);
                case "sector" -> Content.num(w, "deg0", 0);
                case "patch" -> Content.num(w, "weight", .3);
                default -> Content.num(w, "y", 0);
            };
            double b = type.equals("ring") ? Content.num(w, "r1", 1e9) : Content.num(w, "deg1", 360);
            BlockState under = Build.state(Content.str(z, "under", "minecraft:dirt"));
            String own = Content.str(z, "stone", "");
            return new Zone(Content.str(z, "id", ""), z, type, a, b, Content.num(z, "base", base), Content.num(z, "amp", amp),
                    Build.state(Content.str(z, "top", "minecraft:grass_block")), under, own.isEmpty() ? stone : Build.state(own), Content.flag(z, "mirror", false),
                    Content.num(z, "drama", Mth.clamp((Content.num(z, "amp", amp) - 2) / 9, 0, 1.3)), around(ns, z, places));
        }).toArray(Zone[]::new);
        // Weights up to 1 are shares of what is left. Larger ones compete with each other, the default zone counting as 1.
        share = new double[zones.length];
        double sum = quilt ? 0 : 1;
        boolean compete = false;
        for (Zone z : zones) compete |= z.where.equals("patch") && z.a > 1;
        for (int i = zones.length - 1; i >= 0; i--) {
            if (!zones[i].where.equals("patch")) continue;
            sum += zones[i].a;
            share[i] = compete ? zones[i].a / sum : zones[i].a;
        }
        boolean tall = false;
        for (Zone z : zones) tall |= z.where.equals("below") || z.where.equals("above");
        layered = tall;
        RandomSource r = RandomSource.create(this.seed);
        for (int i = 0; i < n.length; i++) n[i] = new SimplexNoise(r);
    }

    private static boolean[] around(String ns, JsonObject zone, List<String> places) {
        List<String> own = Content.strings(Content.obj(zone, "where"), "places");
        boolean[] out = new boolean[places.size()];
        for (String o : own) {
            if (places.contains(o)) out[places.indexOf(o)] = true;
            else dev.worldkeepers.Worldkeepers.LOG.error("{}: zone {} lies around {}, which is no dungeon() or spread()", ns, Content.str(zone, "id", ""), o);
        }
        return out;
    }

    Spread.Points points() {
        return points;
    }

    void plan(Plan p) {
        plan = p;
        wonders.clear();
    }

    // ------------------------------------------------------------ zones

    boolean mirrored(int x) {
        return mirror > 0 && x >= mirror / 2;
    }

    private static double smooth(double v) {
        v = Mth.clamp(v, 0, 1);
        return v * v * (3 - 2 * v);
    }

    /** 0 to 1 across a border 36 blocks wide. */
    private static double soft(double blocks) {
        return smooth(blocks / 36 + .5);
    }

    private static double turnBy(double v) {
        v %= 360;
        return v < 0 ? v + 360 : v;
    }

    /** How much each zone has to say here. First match wins, the last is the default. */
    private void weigh(double x, double z, boolean m, double[] w) {
        double qx = x - cx, qz = z - cz;
        if (quilt) {
            Plot p = plot((int) x, (int) z);
            qx = p.x + p.size / 2.;
            qz = p.z + p.size / 2.;
        } else {
            double a = 14 * n[0].getValue(x / 60, z / 60) + 4 * n[1].getValue(x / 17, z / 17), b = 14 * n[0].getValue(x / 60 + 90, z / 60 - 70) + 4 * n[1].getValue(x / 17 - 50, z / 17 + 50);
            qx += a;
            qz += b;
        }
        double r = Math.sqrt(qx * qx + qz * qz), angle = turnBy(Math.toDegrees(Math.atan2(qx, -qz))), rest = 1;
        int last = -1;
        double[] far = null;
        for (int i = 0; i < zones.length; i++) {
            Zone o = zones[i];
            w[i] = 0;
            if (o.mirror != m) continue;
            last = i;
            double s = switch (o.where) {
                case "ring" -> (o.a <= 0 ? 1 : soft(r - o.a)) * soft(o.b - r);
                case "sector" -> {
                    double in = turnBy(angle - o.a), width = turnBy(o.b - o.a);
                    if (width == 0) yield 1;
                    yield soft(Math.toRadians(in < width ? Math.min(in, width - in) : -Math.min(in - width, 360 - in)) * r);
                }
                case "patch" -> {
                    if (quilt) yield Rnd.unit(Rnd.hash(seed, (int) qx, (int) qz, 60 + i)) < share[i] ? 1 : 0;
                    double u = .5 + .55 * (.8 * n[2].getValue(qx / 150 + i * 37.7, qz / 150 - i * 11.3) + .2 * n[3].getValue(qx / 41 - i * 9.1, qz / 41));
                    yield soft((share[i] - u) * 110);
                }
                case "around" -> {
                    if (far == null) points.near(qx + cx, qz + cz, far = nearest.get());
                    double own = 1e9, other = 1e9;
                    for (int k = 0; k < far.length; k++) if (o.around[k]) own = Math.min(own, far[k]);
                    else other = Math.min(other, far[k]);
                    yield own > 1e8 ? 0 : soft((other - own) / 2);
                }
                case "below", "above" -> 0;
                default -> 1;
            };
            w[i] = rest * s;
            rest -= w[i];
        }
        if (last >= 0) w[last] += rest;
    }

    private int pick(double[] w, long hash) {
        double at = quilt ? .5 : .5 + (Rnd.unit(hash) - .5) * .5;
        int best = 0;
        for (int i = 0; i < w.length; i++) {
            if (w[i] > 0) best = i;
            at -= w[i];
            if (at < 0) break;
        }
        return best;
    }

    /** Zones by height cut into the zone of the column when they come before it. */
    int zoneAt(int column, int y, boolean m) {
        for (int i = 0; i < column; i++) {
            Zone o = zones[i];
            if (o.mirror == m && (o.where.equals("below") && y < o.a || o.where.equals("above") && y > o.a)) return i;
        }
        return column;
    }

    /** Index of the zone, or -1 when the world has none. */
    int zoneIndex(int x, int y, int z) {
        if (zones.length == 0) return -1;
        Column c = scratch.get();
        boolean m = mirrored(x);
        if (c.seenX != x || c.seenZ != z) {
            weigh(m ? x - mirror : x, z, m, c.weights);
            int best = 0;
            for (int i = 1; i < c.weights.length; i++) if (c.weights[i] > c.weights[best]) best = i;
            c.seenX = x;
            c.seenZ = z;
            c.seen = best;
        }
        return zoneAt(c.seen, y, m);
    }

    @Override
    public JsonObject zone(int x, int y, int z) {
        int i = zoneIndex(x, y, z);
        return i < 0 ? null : zones[i].json;
    }

    // ------------------------------------------------------------ shape

    private record Plot(int x, int z, int size) {}

    private Plot plot(int x, int z) {
        int s = Math.max(24, (int) scale), ox = x + s / 2, oz = z + s / 2, X = Math.floorDiv(ox, 2 * s), Z = Math.floorDiv(oz, 2 * s);
        if (X * Z != 0 && X + Z != 0 && Rnd.unit(Rnd.hash(seed, X, Z, 41)) < .35) return new Plot(X * 2 * s - s / 2, Z * 2 * s - s / 2, 2 * s);
        return new Plot(Math.floorDiv(ox, s) * s - s / 2, Math.floorDiv(oz, s) * s - s / 2, s);
    }

    private double hills(double x, double z, double b, double a) {
        double s = scale, wx = x + .35 * s * n[4].getValue(x / (s * 1.3), z / (s * 1.3)), wz = z + .35 * s * n[4].getValue(x / (s * 1.3) + 40, z / (s * 1.3) - 40);
        double h = n[5].getValue(wx / s, wz / s) * .72 + rough * (.42 * n[6].getValue(wx / (s * .45), wz / (s * .45)) + .13 * n[7].getValue(x / (s * .16), z / (s * .16)));
        double ridge = 1 - Math.abs(n[8].getValue(wx / (s * 2.3), wz / (s * 2.3)));
        h += rough * 1.1 * Math.pow(ridge, 5) - rough * .2;
        double y = b + a * h;
        // Broad steps with a steep face between them, only in some regions.
        double step = Math.max(5, a * .6), mask = smooth(n[9].getValue(x / (s * 2.6), z / (s * 2.6)) * 2) * Math.min(1, rough * 1.5);
        if (mask > 0) {
            double t = (y - b) / step, f = Math.floor(t);
            y = Mth.lerp(mask, y, b + (f + smooth((t - f - .5) * 4 + .5)) * step);
        }
        // Winding cuts: a river where there is a fluid, a dry gully elsewhere.
        double cut = 1 - smooth(Math.abs(n[10].getValue(wx / (s * 3.2), wz / (s * 3.2))) / (fluid == null ? .06 : .085)), bed = fluid == null ? y - Math.min(9, a * .55) * rough * 1.4 : Math.min(y, fluidLevel - 3.5);
        return Mth.lerp(cut, y, bed);
    }

    // ------------------------------------------------------------ wonders

    private static final int CELL = 104;

    /** One big thing in a cell of the map: a group of spires, an arch, or rocks that float. y is the ground at its foot. */
    private record Wonder(int kind, double x, double z, double y, double size, double turn, long hash) {
        static final Wonder NONE = new Wonder(0, 0, 0, 0, 0, 0, 0);
    }

    private double wild(double[] weights) {
        double sum = zones.length == 0 ? Mth.clamp((amp - 2) / 9, 0, 1.3) : 0;
        for (int i = 0; i < zones.length; i++) sum += weights[i] * zones[i].wild;
        return sum;
    }

    private Wonder wonder(int i, int k) {
        long key = (long) i << 32 ^ k & 0xffffffffL;
        Wonder hit = wonders.get(key);
        if (hit != null) return hit;
        Wonder made = make(i, k);
        if (wonders.size() > 6000) wonders.clear();
        wonders.put(key, made);
        return made;
    }

    private Wonder make(int i, int k) {
        long h = Rnd.hash(seed, i, k, 19);
        double x = (i + .5 + (Rnd.unit(Rnd.mix(h + 1)) - .5) * .3) * CELL, z = (k + .5 + (Rnd.unit(Rnd.mix(h + 2)) - .5) * .3) * CELL, roll = Rnd.unit(h);
        double[] w = new double[zones.length];
        weigh(x, z, false, w);
        double wild = wild(w);
        double a = .2 * spires * wild, b = a + .14 * arches * wild, c = b + (cavern ? 0 : .13 * floats * wild);
        int kind = roll < a ? 1 : roll < b ? 2 : roll < c ? 3 : 0;
        if (kind == 0) return Wonder.NONE;
        Plan p = plan;
        if (p != null) {
            for (Plan.Place q : p.places) if (q.pad() != null && q.pad().contains((int) x, (int) z, 52)) return Wonder.NONE;
            if (p.roads().near((int) x, (int) z, kind == 3 ? 14 : 40)) return Wonder.NONE;
        }
        int y = plain((int) x, (int) z);
        if (y == NONE || fluid != null && y < fluidLevel - 6 || edge > 0 && Math.hypot(x, z) > edge - 90) return Wonder.NONE;
        return new Wonder(kind, x, z, y, .7 + .6 * Rnd.unit(Rnd.mix(h + 3)), Rnd.unit(Rnd.mix(h + 4)) * Math.PI, h);
    }

    /** Where water falls from floating rocks in this chunk: x and z of the normal half. */
    java.util.List<int[]> falls(int x0, int z0) {
        java.util.List<int[]> out = new java.util.ArrayList<>();
        if (fluid == null || !fluid.is(Blocks.WATER) || quilt || islands || cavern) return out;
        for (int i = Math.floorDiv(x0 - 8, CELL); i <= Math.floorDiv(x0 + 24, CELL); i++) for (int k = Math.floorDiv(z0 - 8, CELL); k <= Math.floorDiv(z0 + 24, CELL); k++) {
            Wonder w = wonder(i, k);
            if (w.kind != 3 || (w.hash & 3) == 0) continue;
            int x = Mth.floor(w.x) + 4, z = Mth.floor(w.z);
            if (x >= x0 && x < x0 + 16 && z >= z0 && z < z0 + 16) out.add(new int[]{x, z});
        }
        return out;
    }

    /** Raises the ground to spires, returns the new height. Spans that hang free come later. */
    private double wonders(Column c, int x, int z, double y, double free, double roof) {
        int X = Math.floorDiv(x, CELL), Z = Math.floorDiv(z, CELL);
        for (int i = X - 1; i <= X + 1; i++) for (int k = Z - 1; k <= Z + 1; k++) {
            Wonder w = wonder(i, k);
            double dx = x - w.x, dz = z - w.z;
            if (w.kind == 0 || dx * dx + dz * dz > 48 * 48) continue;
            if (w.kind == 1) {
                boolean table = (w.hash >> 9 & 3) == 0;
                for (int n = 0; n < (table ? 2 : 3 + (int) (w.hash >> 12 & 3)); n++) {
                    long h = Rnd.mix(w.hash + 100 + n);
                    double at = n == 0 ? 0 : 8 + 22 * Rnd.unit(h), a = Rnd.unit(Rnd.mix(h + 1)) * Math.PI * 2, r = (n == 0 ? 11 : 4 + 6 * Rnd.unit(Rnd.mix(h + 2))) * w.size, high = (n == 0 ? 50 : 14 + 26 * Rnd.unit(Rnd.mix(h + 3))) * w.size;
                    double ex = dx - Math.cos(a) * at, ez = dz - Math.sin(a) * at, d = Math.sqrt(ex * ex + ez * ez) + 2.6 * n(7, x / 9., z / 9.) + 1.1 * n(6, x / 3.5, z / 3.5);
                    if (table) {
                        r *= 1.7;
                        high *= .62;
                    }
                    if (d >= r) continue;
                    double f = 1 - d / r, up = table ? smooth(f * 3.2) * (.86 + .14 * f) : Math.floor(f * 7 + n(4, x / 5., z / 5.) * .4) / 7 * .7 + f * f * .3;
                    y = Math.max(y, Math.min(roof - 9, w.y - 3 + high * free * Mth.clamp(up, 0, 1)));
                }
            } else if (free > .97) {
                double u = dx * Math.cos(w.turn) + dz * Math.sin(w.turn), v = dz * Math.cos(w.turn) - dx * Math.sin(w.turn);
                if (w.kind == 2) {
                    // A bridge of rock: thick at its feet, thin and narrow at the top.
                    double half = 26 * w.size, s = u / half, bow = v - 5 * Math.sin(u / half * 1.4);
                    if (Math.abs(s) > 1.15) continue;
                    double rise = 24 * w.size * (1 - s * s), wide = 3 + 5 * s * s + 1.2 * n(7, x / 8., z / 8.), e = 1 - bow * bow / (wide * wide);
                    if (e <= 0) continue;
                    double thick = (3.5 + 9 * s * s) * Math.sqrt(e), top = w.y + rise + 1.5 * n(6, x / 15., z / 15.);
                    if (top + 4 > roof) continue;
                    if (top - thick <= y + 1) y = Math.max(y, top);
                    else hang(c, top - thick, top);
                } else for (int n = 0; n < 1 + (int) (w.hash >> 12 & 3); n++) {
                    long h = Rnd.mix(w.hash + 200 + n);
                    double at = n == 0 ? 0 : 14 + 20 * Rnd.unit(h), a = Rnd.unit(Rnd.mix(h + 1)) * 6.28, r = (n == 0 ? 8 + 11 * Rnd.unit(h >> 3) : 3 + 6 * Rnd.unit(Rnd.mix(h + 2))) * w.size, mid = w.y + 24 + 34 * Rnd.unit(Rnd.mix(h + 3));
                    double ex = dx - Math.cos(a) * at, ez = dz - Math.sin(a) * at, d = Math.sqrt(ex * ex + ez * ez) + 1.8 * n(7, x / 9., z / 9.);
                    if (d >= r) continue;
                    if (mid + 6 > roof) continue;
                    double f = 1 - d / r;
                    hang(c, mid - r * (.35 + 1.5 * Math.pow(f, .8)), mid + 1.6 * n(6, x / 11., z / 11.));
                }
            }
        }
        return y;
    }

    private double n(int i, double x, double z) {
        return n[i].getValue(x, z);
    }

    private final ThreadLocal<double[]> hanging = ThreadLocal.withInitial(() -> new double[7]);

    private void hang(Column c, double lo, double hi) {
        double[] h = hanging.get();
        if (h[6] > 2) return;
        int i = (int) h[6]++;
        h[i * 2] = lo;
        h[i * 2 + 1] = hi;
    }

    /** Adds what hangs above the ground, lowest first, without touching what is below. */
    private void hung(Column c) {
        double[] h = hanging.get();
        int n = (int) h[6];
        h[6] = 0;
        c.hung = 4;
        for (int k = 0; k < n; k++) {
            int least = -1;
            for (int i = 0; i < n; i++) if (h[i * 2 + 1] > -1e8 && (least < 0 || h[i * 2] < h[least * 2])) least = i;
            int lo = Mth.floor(h[least * 2]), hi = Mth.floor(h[least * 2 + 1]), below = c.spans == 0 ? NONE : c.hi[c.spans - 1];
            h[least * 2 + 1] = -1e9;
            if (hi <= below || c.spans == 4) continue;
            if (c.hung == 4) c.hung = c.spans;
            if (lo <= below + 1 && c.spans > c.hung) c.hi[c.spans - 1] = hi;
            else c.add(Math.max(lo, below + 3), hi);
        }
    }

    /** Broad mountains and deep canyons, long before anything small. */
    private double large(double x, double z, double y, double wild) {
        if (drama <= 0) return y;
        double high = Math.max(0, n(9, x / 430 + 9, z / 430) + .25 * n(4, x / 160, z / 160) - .12);
        y += 58 * drama * wild * Math.pow(high, 1.35);
        double where = smooth((n(11, x / 380 - 40, z / 380) - .05) * 3) * Math.min(1, canyons * wild);
        if (where > 0) {
            double d = Math.abs(n(10, x / 330 + 60, z / 330 - 60) + .05 * n(6, x / 40, z / 40)), t = 1 - Mth.clamp((d - .018) / .05, 0, 1);
            // Two ledges on the way down.
            t = (Math.floor(t * 3) + smooth((t * 3 - Math.floor(t * 3)) * 2.2)) / 3;
            double floor = fluid != null && !cavern ? Math.max(fluidLevel - 3, y - 34) : y - 30;
            if (floor < y) y = Mth.lerp(Math.min(1, t) * where, y, floor);
        }
        return y;
    }

    private double pillar(double x, double z) {
        double p = Math.max(56, scale * .9), best = 0;
        int X = Mth.floor(x / p), Z = Mth.floor(z / p);
        for (int i = X - 1; i <= X + 1; i++) for (int k = Z - 1; k <= Z + 1; k++) {
            long h = Rnd.hash(seed, i, k, 7);
            if (Rnd.unit(h) > .55) continue;
            double dx = x - (i + .2 + .6 * Rnd.unit(Rnd.mix(h + 1))) * p, dz = z - (k + .2 + .6 * Rnd.unit(Rnd.mix(h + 2))) * p, in = 3 + 6 * Rnd.unit(Rnd.mix(h + 3)), out = in * 3.4;
            if (dx * dx + dz * dz > (out + 3) * (out + 3)) continue;
            double f = (out - Math.sqrt(dx * dx + dz * dz) - 2.5 * n[7].getValue(x / 8, z / 8)) / (out - in);
            best = Math.max(best, Mth.clamp(f, 0, 1));
        }
        return Math.pow(best, 2.6);
    }

    /** Length of the hanging rock here, as a share of the free height. */
    private double hanging(double x, double z) {
        if (n[9].getValue(x / 60, z / 60) < -.1) return 0;
        int X = Mth.floor(x / 13), Z = Mth.floor(z / 13);
        double best = 0;
        for (int i = X - 1; i <= X + 1; i++) for (int k = Z - 1; k <= Z + 1; k++) {
            long h = Rnd.hash(seed, i, k, 11);
            if (Rnd.unit(h) > .45) continue;
            double dx = x - (i + Rnd.unit(Rnd.mix(h + 1))) * 13, dz = z - (k + Rnd.unit(Rnd.mix(h + 2))) * 13, r = 2 + 3.5 * Rnd.unit(Rnd.mix(h + 3)), d = Math.sqrt(dx * dx + dz * dz);
            if (d < r) best = Math.max(best, Math.pow(1 - d / r, 1.4) * (.12 + .38 * Rnd.unit(Rnd.mix(h + 4))));
        }
        return best;
    }

    private double quiltHeight(Plot p, double x, double z) {
        if (plots.size() > 4000) plots.clear();
        double[] h = plots.computeIfAbsent((long) p.x << 32 ^ p.z & 0xffffffffL, k -> {
            double[] w = new double[zones.length];
            weigh(p.x + p.size / 2., p.z + p.size / 2., false, w);
            double b = zones.length == 0 ? base : 0, a = zones.length == 0 ? amp : 0;
            for (int i = 0; i < w.length; i++) {
                b += w[i] * zones[i].base;
                a += w[i] * zones[i].amp;
            }
            return new double[]{b + a * (Math.floor(Rnd.unit(Rnd.hash(seed, p.x, p.z, 43)) * 5) / 2 - 1), Math.min(3, a * .2)};
        });
        return h[0] + h[1] * n[6].getValue(x / 34 + p.x, z / 34 + p.z);
    }

    private double quilted(int x, int z) {
        Plot p = plot(x, z);
        double y = quiltHeight(p, x, z);
        int u = x - p.x, v = z - p.z, e = p.size - 1 - u, s = p.size - 1 - v, d = Math.min(Math.min(u, e), Math.min(v, s));
        boolean side = d == u || d == e;
        int nx = d == u ? x - d - 1 : d == e ? x + d + 1 : x, nz = side ? z : d == v ? z - d - 1 : z + d + 1;
        if (d > amp * 2.8 + 4) return y;
        double other = quiltHeight(plot(nx, nz), nx, nz), cell = Math.max(24, (int) scale);
        double along = Math.floorMod((side ? z : x) + (int) cell / 2, (int) cell) - cell / 2, mid = (y + other) / 2, run = Math.abs(y - other) * .75 + 1;
        // Once per side the ground climbs instead of breaking off, so that every plot can be reached on foot.
        if (Math.abs(along) < 4.5) return d < run ? mid + (y - mid) * d / run : y;
        return d < 2 ? Math.min(y, other) - 1 : y;
    }

    private boolean seam(int x, int z) {
        Plot p = plot(x, z);
        int u = x - p.x, v = z - p.z;
        return Math.min(Math.min(u, p.size - 1 - u), Math.min(v, p.size - 1 - v)) < 2;
    }

    /** The ground after all buildings have pulled at it. Where several do, the nearer one pulls harder, without a step between them. */
    static double level(List<Pad> pads, int x, int z, double y) {
        double sum = 0, pull = 0;
        for (Pad p : pads) {
            if (p.roof) continue;
            double k = 1 - smooth(p.distance(x, z) / p.blend), w = k > .9999 ? 1e4 : k / (1 - k);
            sum += w * p.y;
            pull += w;
        }
        return (y + sum) / (1 + pull);
    }

    /** How strongly a road shapes the ground at this distance from its middle. */
    static double road(double d) {
        return 1 - smooth((d - Roads.HALF - .7) / Roads.BLEND);
    }

    void shape(Column c, int bx, int bz, Roads.Near around) {
        shape(c, bx, bz, around, true);
    }

    private void shape(Column c, int bx, int bz, Roads.Near around, boolean full) {
        List<Pad> pads = around.pads();
        boolean m = mirrored(bx);
        int x = m ? bx - mirror : bx, z = bz;
        c.x = bx;
        c.z = bz;
        c.spans = 0;
        c.ground = c.roof = NONE;
        c.torn = 0;
        c.hung = 4;
        // Both halves have the same ground, so the heights always come from the normal one.
        weigh(x, z, false, c.weights);
        double b = zones.length == 0 ? base : 0, a = zones.length == 0 ? amp : 0, bare = bare(c.weights);
        for (int i = 0; i < zones.length; i++) {
            b += c.weights[i] * zones[i].base;
            a += c.weights[i] * zones[i].amp;
        }
        double wild = wild(c.weights);
        if (m) weigh(x, z, true, c.weights);
        c.zone = pick(c.weights, Rnd.hash(seed, x, z, 3));
        Pad near = null, above = null;
        double t = 0, ta = 0, open = 0;
        for (Pad p : pads) {
            double k = 1 - smooth(p.distance(x, z) / p.blend);
            if (p.roof) {
                if (k > ta) {
                    ta = k;
                    above = p;
                }
            } else if (k > t) {
                t = k;
                near = p;
            }
            open = Math.max(open, k);
        }
        Roads.Hit road = Roads.hit(around.ways(), x, z);
        double way = road == null || road.bridge() ? 0 : road(road.d()) * (1 - t);
        c.pad = open > 0 || way > 0;
        double r = Math.sqrt((double) x * x + (double) z * z);
        switch (kind) {
            case "void" -> {}
            case "islands" -> islands(c, x, z, b, a, near, t, bare);
            case "plateau" -> {
                double rim = r - (edge > 0 ? edge : 1100) - 40 * n[11].getValue(x / 140., z / 140.) - 9 * n[7].getValue(x / 23., z / 23.);
                double y = large(x, z, hills(x, z, b, a), wild) - 5 * smooth((rim + 26) / 26);
                y = level(pads, x, z, y);
                if (full && rim < -60) y = wonders(c, x, z, y, 1 - Math.max(open, way), minY + height - 4);
                if (way > 0 && y - road.y() <= Decor.DEEP) y = Mth.lerp(way, y, road.y());
                if (rim < 0 || t > .3) {
                    double thick = 26 + Math.min(80, Math.max(0, -rim) * .3) + 9 * n[6].getValue(x / 19., z / 19.) + 5 * n[7].getValue(x / 6., z / 6.);
                    c.add(Math.max(minY, Mth.floor(y - thick)), Mth.floor(y));
                    hung(c);
                } else {
                    double v = n[6].getValue(x / 30., z / 30.) * .8 + .2 * n[7].getValue(x / 9., z / 9.) - .3 - rim / 170;
                    if (v > 0) c.add(Mth.floor(y - 8 - v * 46), Mth.floor(y - 7 + v * 5));
                }
                if (edge > 0) c.torn = Mth.clamp((rim + 40) / 100, 0, 1);
            }
            default -> {
                double y = quilt ? quilted(x, z) : hills(x, z, b, a);
                if (!quilt && !cavern) y = large(x, z, y, wild);
                if (quilt && zones.length > 1 && t < .5 && seam(x, z)) for (int i = 0; i < zones.length; i++) if (zones[i].mirror == m) c.zone = i;
                if (kind.equals("sea")) {
                    double isle = n[11].getValue(x / (scale * 2.2), z / (scale * 2.2)) * .8 + n[6].getValue(x / (scale * .6), z / (scale * .6)) * .2;
                    if (isle > .3) y = Mth.lerp(smooth((isle - .3) / .3), y, Math.max(y, Math.max(fluidLevel, b) + 3 + a * .5 * (isle - .3) / .5));
                }
                y = level(pads, x, z, y);
                if (way > 0 && y - road.y() <= Decor.DEEP) y = Mth.lerp(way, y, road.y());
                open = Math.max(open, road == null ? 0 : road(road.d()));
                if (full && !quilt) y = wonders(c, x, z, y, 1 - open, cavern ? roofY - roofAmp - 6 : minY + height - 4);
                if (cavern) cavern(c, x, z, y, near, t, above, ta, open);
                else {
                    c.add(minY, Mth.floor(y));
                    hung(c);
                }
            }
        }
        if (c.spans > 0 && c.ground == NONE) c.ground = c.hi[0];
        if (edge > 0 && !kind.equals("plateau")) tear(c, x, z, r, open);
    }

    private void cavern(Column c, int x, int z, double y, Pad near, double t, Pad above, double ta, double open) {
        double top = roofY + roofAmp * (.65 * n[11].getValue(x / (scale * 1.3), z / (scale * 1.3)) + .3 * n[6].getValue(x / (scale * .33) + 70, z / (scale * .33)));
        top -= roofAmp * 1.1 * Math.pow(Math.max(0, 1 - 2.2 * Math.abs(n[8].getValue(x / (scale * 1.7) - 30, z / (scale * 1.7)))), 3);
        if (near != null) top = Mth.lerp(t, top, Math.max(top, near.top + 8));
        if (above != null) top = Mth.lerp(ta, top, above.y);
        double gap = Math.max(10, top - y), free = 1 - open, pillar = pillar(x, z) * free, hang = hanging(x, z) * free;
        double floor = y + gap * (.52 * pillar + hang * .22), roof = y + gap - gap * (.52 * pillar + hang * (1 - pillar));
        int ceiling = Math.min(minY + height - 1, (int) (roofY + roofAmp * 2 + 24));
        if (roof <= floor + 1) {
            hanging.get()[6] = 0;
            c.add(minY, ceiling);
            c.ground = NONE;
            return;
        }
        c.add(minY, Mth.floor(floor));
        double[] h = hanging.get();
        if (h[6] > 1) h[6] = 1;
        hung(c);
        if (c.spans > 1 && c.hi[1] > roof - 6) c.spans = 1;
        c.add(Mth.floor(roof), ceiling);
        c.ground = c.hi[0];
        c.roof = c.lo[c.spans - 1];
    }

    /** Share of zones with amp=0, which have no natural islands. */
    private double bare(double[] w) {
        double s = 0;
        for (int i = 0; i < w.length; i++) if (zones[i].amp == 0) s += w[i];
        return s;
    }

    private void islands(Column c, int x, int z, double b, double a, Pad near, double t, double bare) {
        double s = scale, cut = -.25 + rough * .5;
        double[] top = new double[3], low = new double[3];
        boolean[] has = new boolean[3];
        for (int i = 0; i < 3; i++) {
            double k = i == 0 ? s : s * .5, off = i * 77.7, th = i == 0 ? cut : cut + .45;
            double v = (n[5].getValue(x / k + off, z / k) * .75 + n[6].getValue(x / (k * .4) + off, z / (k * .4)) * .25 - th) / (1 - th) - 4 * bare;
            double lift = i == 0 ? 0 : i == 1 ? a * 1.5 + 34 : -a - 62;
            top[i] = b + lift + a * (i == 0 ? .8 : .4) * n[4].getValue(x / (s * 1.4) + off, z / (s * 1.4)) + 6 * Math.min(1, Math.max(0, v) * 4) - 5;
            double deep = 0;
            if (i == 0 && near != null) {
                double in = near.depth(x, z);
                top[0] = Mth.lerp(t, top[0], near.y);
                if (t > .25) {
                    v = Math.max(v, .02);
                    deep = in >= 0 ? 12 + Math.min(44, in * .9) : 12 * (t - .25) / .75;
                }
            }
            if (v <= 0) continue;
            has[i] = true;
            low[i] = top[i] - Math.max(deep, 3 + 44 * Math.pow(Math.min(1, v), .75)) - 7 * Math.min(1, v * 5 + deep / 12) * (.5 + .5 * n[7].getValue(x / 7. + off, z / 7.));
        }
        boolean hill = has[0];
        if (has[2] && (!hill || top[2] < low[0] - 8)) c.add(Mth.floor(low[2]), Mth.floor(top[2]));
        if (hill) c.add(Mth.floor(low[0]), Mth.floor(top[0]));
        if (has[1] && t == 0 && (!hill || low[1] > top[0] + 12)) c.add(Mth.floor(low[1]), Mth.floor(top[1]));
        c.ground = hill ? Mth.floor(top[0]) : c.spans > 0 ? c.hi[0] : NONE;
    }

    /** Beyond the edge the ground loses its underside, turns to paper and falls apart. */
    private void tear(Column c, int x, int z, double r, double open) {
        double k = (r + 24 * n[11].getValue(x / 45., z / 45.) - edge) / 170;
        if (k < -.25 || open > .5) return;
        double lift = smooth((k + .25) / .35), hole = .6 * Rnd.unit(Rnd.hash(seed, x >> 2, z >> 2, 5)) + .4 * (.5 + .5 * n[6].getValue(x / 25., z / 25.));
        if (k > 0 && hole < k * 1.08) {
            c.spans = 0;
            c.ground = c.roof = NONE;
            return;
        }
        for (int i = 0; i < c.spans; i++) {
            if (c.lo[i] == minY) c.lo[i] = Mth.floor(Mth.lerp(lift, minY, c.hi[i] - 30 + 9 * n[7].getValue(x / 9., z / 9.)));
            else if (cavern && i == c.spans - 1) c.hi[i] = Mth.floor(Mth.lerp(lift, c.hi[i], c.lo[i] + 20));
        }
        c.torn = Mth.clamp(k * 1.4 + .3, .01, 1);
    }

    // ------------------------------------------------------------ blocks

    boolean wet(Column c) {
        return fluid != null && !islands && c.torn == 0 && c.ground != NONE && c.ground < fluidLevel;
    }

    BlockState block(Column c, int span, int y, int depth, boolean steep) {
        boolean m = mirrored(c.x);
        if (c.torn > 0 && Rnd.unit(Rnd.hash(seed + y, c.x, c.z, 9)) < c.torn) return paper;
        if (y == minY && solidBelow && c.torn == 0) return Blocks.BEDROCK.defaultBlockState();
        boolean ceiling = cavern && span == c.spans - 1 && (c.spans >= 2 || c.ground == NONE);
        if (ceiling && y == c.hi[span]) return Blocks.BEDROCK.defaultBlockState();
        Zone o = zones.length == 0 ? null : zones[zoneAt(c.zone, y, m)];
        BlockState rock = o == null ? stone : o.stone;
        if (!ceiling && o != null && !steep) {
            if (depth == 0) return wet(c) || cavern && c.spans < 2 ? o.under : o.top;
            if (depth < 3 + (int) (Rnd.hash(seed, c.x, c.z, 13) & 1)) return o.under;
        }
        return y < below(c) ? deep : rock;
    }

    /** Where the deep rock begins, a little ragged. */
    private double below(Column c) {
        return solidBelow ? base - amp - 28 + 5 * (Rnd.unit(Rnd.hash(seed, c.x, c.z, 15)) - .5) : NONE;
    }

    void fill(ChunkAccess chunk, Roads.Near pads) {
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ(), bottom = Math.max(minY, chunk.getMinBuildHeight()), limit = Math.min(minY + height, chunk.getMaxBuildHeight()) - 1;
        Column[] cols = new Column[256];
        int[] h = new int[18 * 18];
        Column border = new Column(this);
        int highest = bottom;
        for (int i = 0; i < 18; i++) for (int k = 0; k < 18; k++) {
            boolean in = i > 0 && i < 17 && k > 0 && k < 17;
            Column c = in ? cols[(i - 1) * 16 + k - 1] = new Column(this) : border;
            shape(c, x0 + i - 1, z0 + k - 1, pads);
            h[i * 18 + k] = c.ground;
            if (in && c.spans > 0) highest = Math.max(highest, c.hi[c.spans - 1]);
        }
        Caves caves = cavern || islands || kind.equals("void") ? null : new Caves(x0, z0, bottom + 6, Math.min(limit, highest));
        LevelChunkSection[] sections = chunk.getSections();
        for (LevelChunkSection s : sections) s.acquire();
        try {
            for (int i = 0; i < 16; i++) for (int k = 0; k < 16; k++) {
                Column c = cols[i * 16 + k];
                int g = h[(i + 1) * 18 + k + 1], drop = 0;
                if (g != NONE) for (int o : new int[]{h[i * 18 + k + 1], h[(i + 2) * 18 + k + 1], h[(i + 1) * 18 + k], h[(i + 1) * 18 + k + 2]}) drop = Math.max(drop, o == NONE ? 0 : g - o);
                boolean steep = drop > 3, wet = wet(c);
                boolean plain = c.torn == 0 && !layered;
                BlockState rock = zones.length == 0 ? stone : zones[c.zone].stone;
                double low = below(c);
                for (int s = 0; s < c.spans; s++) {
                    int hi = Math.min(limit, c.hi[s]);
                    for (int y = Math.max(bottom, c.lo[s]); y <= hi; y++) {
                        if (caves != null && s < c.hung && y > bottom + 6 && !c.pad && !wet && caves.at(i, y, k) && (y < c.hi[s] - 5 || caves.mouth)) continue;
                        sections[(y - chunk.getMinBuildHeight()) >> 4].setBlockState(i, y & 15, k, plain && y > minY && c.hi[s] - y > 4 ? y < low ? deep : rock : block(c, s, y, c.hi[s] - y, steep), false);
                    }
                }
                if (wet) for (int y = c.ground + 1; y <= Math.min(limit, c.roof == NONE ? fluidLevel : Math.min(fluidLevel, c.roof - 1)); y++) {
                    sections[(y - chunk.getMinBuildHeight()) >> 4].setBlockState(i, y & 15, k, fluid, false);
                }
            }
        } finally {
            for (LevelChunkSection s : sections) s.release();
        }
        Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
    }

    /** Winding tunnels where two noises are both near zero, sampled every four blocks. */
    private final class Caves {
        private final int y0, ny;
        private final float[] a, b;
        final boolean mouth;

        Caves(int x0, int z0, int from, int to) {
            y0 = from;
            ny = Math.max(2, (to - from) / 4 + 2);
            a = new float[25 * ny];
            b = new float[25 * ny];
            mouth = n[9].getValue(x0 / 70., z0 / 70.) > .35;
            for (int i = 0; i < 5; i++) for (int k = 0; k < 5; k++) for (int j = 0; j < ny; j++) {
                int at = (i * 5 + k) * ny + j;
                double x = mirrored(x0) ? x0 - mirror + i * 4 : x0 + i * 4, z = z0 + k * 4, y = y0 + j * 4;
                a[at] = (float) n[12].getValue(x / 58, y / 34, z / 58);
                b[at] = (float) n[13].getValue(x / 58, y / 34, z / 58);
            }
        }

        private float mix(float[] f, int i, int j, int k, float u, float v, float w) {
            int p = (i * 5 + k) * ny + j, q = p + 5 * ny;
            return (float) Mth.lerp3(u, v, w, f[p], f[q], f[p + 1], f[q + 1], f[p + ny], f[q + ny], f[p + ny + 1], f[q + ny + 1]);
        }

        boolean at(int x, int y, int z) {
            int i = x >> 2, k = z >> 2, j = Math.max(0, y - y0) >> 2;
            if (j >= ny - 1) return false;
            float u = (x & 3) / 4f, v = (y - y0 & 3) / 4f, w = (z & 3) / 4f, one = mix(a, i, j, k, u, v, w);
            if (one > .1f || one < -.1f) return false;
            float two = mix(b, i, j, k, u, v, w);
            return one * one + two * two < .0095f;
        }
    }

    // ------------------------------------------------------------ land

    Column column(int x, int z, Roads.Near pads) {
        Column c = scratch.get();
        shape(c, x, z, pads);
        return c;
    }

    @Override
    public int ground(int x, int z) {
        return column(x, z, Roads.Near.NONE).ground;
    }

    @Override
    public int plain(int x, int z) {
        return plain(x, z, Roads.Near.NONE).ground;
    }

    /** Without spires, arches and floating rocks. */
    Column plain(int x, int z, Roads.Near around) {
        Column c = new Column(this);
        shape(c, x, z, around, false);
        return c;
    }

    @Override
    public int roof(int x, int z) {
        return column(x, z, Roads.Near.NONE).roof;
    }

    @Override
    public double trouble(int x, int z, int radius) {
        if (kind.equals("void") || islands) return 0;
        int lo = Integer.MAX_VALUE, hi = NONE;
        double bad = 0;
        for (int i = 0; i < 5; i++) {
            int g = ground(x + (i % 2 == 0 ? 0 : i == 1 ? radius : -radius), z + (i % 2 == 1 || i == 0 ? 0 : i == 2 ? radius : -radius));
            if (g == NONE) {
                bad += 8;
                continue;
            }
            if (g < fluidLevel) bad += 4;
            lo = Math.min(lo, g);
            hi = Math.max(hi, g);
        }
        // Nothing is built into an arch or under a floating rock.
        for (int i = Math.floorDiv(x - radius - 40, CELL); i <= Math.floorDiv(x + radius + 40, CELL); i++) for (int k = Math.floorDiv(z - radius - 40, CELL); k <= Math.floorDiv(z + radius + 40, CELL); k++) {
            if (plan == null || quilt) break;
            Wonder w = wonder(i, k);
            if (w.kind != 0 && Math.hypot(w.x - x, w.z - z) < radius + 40) bad += 20;
        }
        return bad + Math.max(0, hi - lo - Math.max(10, amp * .7));
    }

    @Override
    public boolean bare(int x, int z) {
        if (kind.equals("void")) return true;
        if (!islands || zones.length == 0) return false;
        Column c = column(x, z, Roads.Near.NONE);
        return bare(c.weights) > .5;
    }

    @Override
    public int wet() {
        return islands ? NONE : fluidLevel;
    }

    @Override
    public double limit() {
        return edge > 0 ? edge - 40 : kind.equals("plateau") ? 1040 : Double.MAX_VALUE;
    }

    @Override
    public boolean roads() {
        return roads && !islands && !kind.equals("void");
    }

    @Override
    public int level() {
        return (int) base;
    }

    @Override
    public long seed() {
        return seed;
    }
}
