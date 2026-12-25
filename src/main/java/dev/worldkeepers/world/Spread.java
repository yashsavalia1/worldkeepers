package dev.worldkeepers.world;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.world.Plan.Place;
import dev.worldkeepers.world.WorldSystem.Site;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.SoftReference;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * The dungeons and small places that stand all over a world. The land is cut into cells, every two by two cells hold each kind once, shuffled by the seed
 * (design/notes/grid.py). So everybody knows where the next one is before its chunks exist.
 */
public final class Spread {
    static final double CELL = Content.num(Design.section("numbers"), "cell", 224);
    /** Two by two cells. */
    private static final double BLOCK = 2 * CELL;
    /** How often a place may move away from its point to stand well, how often when a town or the sea is in the way, and how many blocks that is at most. */
    private static final int LOOKS = 14, LOOKS_FAR = 460, FAR = 260;

    record Kind(int index, String ns, String id, boolean dungeon, JsonObject json, Set<String> zones, List<Build> builds, List<Assembly.Room> rooms, boolean lock) {
        String place() {
            return ns + "/" + id;
        }
    }

    /** room: number of its room, -1 outside of rooms. */
    public record Mark(String key, BlockPos at, int room) {}

    /** box: with its walls. inside: all of it that is air. far: doors from the entrance. */
    public record Room(String id, String kind, BoundingBox box, BoundingBox inside, int far) {}

    /**
     * One place of a kind, in the waking half of a world with two; only its marks lie in both. at: the ground block at its entrance. key: its name for saves.
     * rooms: empty for small places. door: the middle of the first door behind the entrance, gate: of the one before the miniboss. Both null without one.
     */
    public record Spot(String place, String key, boolean dungeon, BlockPos at, BoundingBox box, List<Room> rooms, List<Mark> marks, BlockPos door, Direction out, boolean lock, BlockPos gate, String gateBlock, List<Place> places) {
        @Override
        public boolean equals(Object o) {
            return o instanceof Spot s && s.key.equals(key);
        }

        @Override
        public int hashCode() {
            return key.hashCode();
        }

        public Mark mark(BlockPos pos) {
            for (Mark m : marks) if (m.at.equals(pos)) return m;
            return null;
        }

        /** Where somebody is who is in it, one block of wall included. */
        public boolean holds(BlockPos pos) {
            if (!box.isInside(pos)) return false;
            if (rooms.isEmpty()) return true;
            for (Room r : rooms) if (r.box.isInside(pos)) return true;
            for (Place p : places) if (p.pad() != null && p.site().box().isInside(pos)) return true;
            return pos.getY() < at.getY() && Math.abs(pos.getX() - at.getX()) < 4 && Math.abs(pos.getZ() - at.getZ()) < 4;
        }
    }

    // ------------------------------------------------------------ the points of the grid

    /** Where the kinds of a world belong, before the ground has a say. */
    static final class Points {
        final long seed;
        final int n;
        /** So far out from the middle nothing stands: the town or the hall that was built there by hand. What the dice put closer moves outwards. */
        final double hub;
        private final Map<Long, double[]> known = new ConcurrentHashMap<>();

        Points(long seed, int n, double hub) {
            this.seed = seed;
            this.hub = hub;
            this.n = n;
        }

        private static int[] shuffled(long h) {
            int[] out = {0, 1, 2, 3};
            for (int i = 3; i > 0; i--) {
                h = Rnd.mix(h + i);
                int k = (int) Math.floorMod(h, (long) i + 1), t = out[i];
                out[i] = out[k];
                out[k] = t;
            }
            return out;
        }

        /** x and z of every kind in this block of two by two cells. */
        double[] block(int bx, int bz) {
            long key = (long) bx << 32 ^ bz & 0xffffffffL;
            double[] p = known.get(key);
            if (p != null) return p;
            long h = Rnd.hash(seed, bx, bz, 4711);
            int[] first = shuffled(h), more = shuffled(h + 99);
            p = new double[2 * n];
            for (int k = 0; k < n; k++) {
                // From the fifth kind on they stand where four cells meet.
                boolean extra = k >= 4;
                int cell = (extra ? more : first)[k % 4];
                double u = Rnd.unit(Rnd.mix(h + 2 * k + 7)) - .5, v = Rnd.unit(Rnd.mix(h + 2 * k + 8)) - .5, swing = extra ? .25 : .5;
                p[2 * k] = (bx * 2 + (cell & 1) + (extra ? 0 : .5) + u * swing) * CELL;
                p[2 * k + 1] = (bz * 2 + (cell >> 1) + (extra ? 0 : .5) + v * swing) * CELL;
                double r = Math.hypot(p[2 * k], p[2 * k + 1]);
                if (r >= hub || r < 1) continue;
                double out = (hub + .15 * r) / r;
                p[2 * k] *= out;
                p[2 * k + 1] *= out;
            }
            if (known.size() > 4096) known.clear();
            known.put(key, p);
            return p;
        }

        /** Distance to the nearest point of each kind. */
        void near(double x, double z, double[] out) {
            Arrays.fill(out, 1e9);
            int bx = (int) Math.floor(x / BLOCK), bz = (int) Math.floor(z / BLOCK);
            int wide = hub > 0 && Math.max(Math.abs(x), Math.abs(z)) < 1400 ? 2 : 1;
            for (int i = -wide; i <= wide; i++) for (int j = -wide; j <= wide; j++) {
                double[] p = block(bx + i, bz + j);
                for (int k = 0; k < n; k++) out[k] = Math.min(out[k], Math.hypot(p[2 * k] - x, p[2 * k + 1] - z));
            }
        }
    }

    /** How much room the buildings in the middle of a world take, with what has to stay free around them. */
    static double hub(String ns) {
        double out = 0;
        // With the arrival building, whether content lists it or not.
        for (JsonObject s : Layout.entries(ns)) {
            boolean mid = s.has("at") ? Content.list(s, "at").asList().stream().allMatch(v -> Math.abs(v.getAsDouble()) < 60) : Content.num(s, "dist", 0) == 0;
            JsonObject b = mid ? Content.get("builds", Content.str(s, "build", "")) : null;
            if (b != null) out = Math.max(out, Math.max(Content.list(b, "size").get(0).getAsDouble(), Content.list(b, "size").get(2).getAsDouble()) / 2);
        }
        return out == 0 ? 0 : Math.min(330, out + 100);
    }

    /** The kinds of a world in the order that gives them their number: dungeons, then small places. */
    static List<String> names(String ns) {
        List<String> out = new ArrayList<>();
        for (String s : new String[]{"dungeons", "spread"}) for (JsonObject d : Content.objects(Content.file(ns), s)) out.add(Content.str(d, "id", ""));
        return out;
    }

    /** The plan's entry of a place, "firstmark/cellar". Empty when there is none. */
    public static JsonObject design(String place) {
        int cut = place.indexOf('/');
        if (cut > 0) for (JsonObject p : Content.objects(Design.world(place.substring(0, cut)), "places")) if (Content.str(p, "id", "").equals(place.substring(cut + 1))) return p;
        return new JsonObject();
    }

    /** The keys of the plan that really close a door. */
    public static List<String> keys(String place) {
        List<String> out = new ArrayList<>();
        for (String need : Content.strings(design(place), "need")) for (JsonObject i : Content.objects(Design.world(place.substring(0, place.indexOf('/'))), "items")) {
            if (Content.str(i, "id", "").equals(need) && Content.str(i, "type", "").equals("key")) out.add(need);
        }
        return out;
    }

    // ------------------------------------------------------------ one world

    private final Plan plan;
    private final Land land;
    private final Points points;
    private final List<Kind> kinds = new ArrayList<>();
    private final Map<Long, Optional<Spot>> known = new ConcurrentHashMap<>();
    private final Map<String, Spot> byKey = new ConcurrentHashMap<>();
    private final List<Spot> single = new ArrayList<>();
    private static final Map<String, SoftReference<Assembly.Raw>> FILES = new ConcurrentHashMap<>();

    Spread(Plan plan, Land land) {
        this.plan = plan;
        this.land = land;
        String ns = plan.ns;
        kinds.addAll(kinds(ns));
        points = land instanceof Terrain t ? t.points() : ((Wild) land).zones().points();
        // Buildings made by hand that are a place of the plan.
        for (Place p : plan.places) {
            String id = p.site().id();
            if (!p.site().ns().equals(ns) || design(ns + "/" + id.substring(id.indexOf(':') + 1)).size() == 0) continue;
            Spot s = spot(ns + "/" + id.substring(id.indexOf(':') + 1), p);
            single.add(s);
            byKey.put(s.key, s);
        }
    }

    private static List<Kind> kinds(String ns) {
        List<Kind> out = new ArrayList<>();
        for (String section : new String[]{"dungeons", "spread"}) for (JsonObject d : Content.objects(Content.file(ns), section)) {
            boolean dungeon = section.equals("dungeons");
            String id = Content.str(d, "id", "");
            List<String> zones = Content.strings(d, "zones");
            List<Assembly.Room> rooms = dungeon ? Assembly.read(Content.objects(Content.file(ns), "builds"), id) : List.of();
            boolean lock = Content.flag(d, "lock", !keys(ns + "/" + id).isEmpty());
            out.add(new Kind(out.size(), ns, id, dungeon, d, zones.isEmpty() ? null : Set.copyOf(zones), Content.strings(d, "builds").stream().map(Build::get).filter(Objects::nonNull).toList(), rooms, lock));
        }
        return out;
    }

    private Spot spot(String place, Place p) {
        List<Mark> marks = new ArrayList<>();
        for (Build.Mark m : p.build().marks) marks.add(new Mark(m.key(), Plan.at(p.site(), m), -1));
        if (mirror() > 0 && p.mirror() != null && p.mirror() != p.build()) for (Build.Mark m : p.mirror().marks) marks.add(new Mark(m.key(), Plan.at(p.site(), m).east(mirror()), -1));
        return new Spot(place, p.site().json().has("spot") ? p.site().id() : place, false, p.site().center(), p.site().box(), List.of(), List.copyOf(marks), null, Direction.SOUTH, false, null, "", List.of(p));
    }

    private int mirror() {
        return land instanceof Terrain t ? t.mirror : 0;
    }

    private static BoundingBox turned(int[] b, BlockPos c, Rotation r) {
        return BoundingBox.fromCorners(c.offset(Build.turn(b[0], b[1], b[2], r)), c.offset(Build.turn(b[3], b[4], b[5], r)));
    }

    static Assembly.Raw file(String id) {
        SoftReference<Assembly.Raw> ref = FILES.get(id);
        Assembly.Raw raw = ref == null ? null : ref.get();
        if (raw != null) return raw;
        if (Content.get("builds", id) == null) return null;
        try (InputStream in = Content.build(id)) {
            raw = Assembly.read(in);
        } catch (IOException | NullPointerException e) {
            Worldkeepers.LOG.error("Room {} cannot be read", id, e);
            return null;
        }
        FILES.put(id, new SoftReference<>(raw));
        return raw;
    }

    // ------------------------------------------------------------ where each one stands

    private Spot get(Kind k, int bx, int bz) {
        long key = Rnd.mix((long) bx << 32 ^ bz & 0xffffffffL) + k.index;
        Optional<Spot> hit = known.get(key);
        if (hit != null) return hit.orElse(null);
        Spot s = null;
        try {
            s = find(k, bx, bz);
        } catch (RuntimeException e) {
            Worldkeepers.LOG.error("{} at {},{}", k.place(), bx, bz, e);
        }
        if (known.size() > 8000) known.clear();
        known.put(key, Optional.ofNullable(s));
        if (s != null) byKey.put(s.key, s);
        return s;
    }

    private Spot find(Kind k, int bx, int bz) {
        double[] p = points.block(bx, bz);
        double px = p[2 * k.index], pz = p[2 * k.index + 1];
        if (!plan.wild && Math.hypot(px, pz) > land.limit() - 40) return null;
        long h = Rnd.hash(points.seed, bx, bz, 5000 + k.index);
        String key = k.place() + "@" + bx + "," + bz, had = plan.fixed.get(key);
        if (had != null) {
            Spot s = again(k, key, h, had);
            if (s != null) return s;
        }
        Assembly rooms = k.dungeon ? Assembly.make(k.json, k.rooms, k.lock, h) : null;
        Build one = k.dungeon || k.builds.isEmpty() ? null : k.builds.get((int) Math.floorMod(h, (long) k.builds.size()));
        if (rooms == null && one == null) {
            Worldkeepers.LOG.error("{}: nothing to build it from", k.place());
            return null;
        }
        Build house = k.dungeon ? Build.get(rooms.text("outside")) : one;
        int[] flat = one != null ? new int[]{-one.bx, 0, -one.bz, one.sx - 1 - one.bx, 0, one.sz - 1 - one.bz} : around(rooms, house);
        int wide = Math.max(flat[3] - flat[0], flat[5] - flat[2]) / 2 + 1, foot = rooms != null && rooms.buried ? house == null ? 5 : house.radius() : wide;
        List<Spot> near = before(k, bx, bz, px, pz);
        double least = Double.MAX_VALUE;
        BlockPos best = null;
        Rotation turn = Rotation.NONE;
        // Asking the Overworld for heights is slow, so only a few spots by the water are looked at closely.
        for (int j = 0, close = 0; j < LOOKS || (least >= 1000 || plan.wild && least >= 40 && close < 24 && j < 170) && j < LOOKS_FAR; j++) {
            double far = 12 * Math.sqrt(j), a = 2.4 * j + Rnd.unit(h) * 6;
            int x = (int) Math.round(px + Math.cos(a) * far), z = (int) Math.round(pz + Math.sin(a) * far);
            Rotation r = Rotation.values()[(int) (Rnd.mix(h + 3) + j & 3)];
            BoundingBox box = turned(flat, new BlockPos(x, 0, z), r);
            double bad = far / 40;
            for (Place o : plan.places) if ((o.pad() != null || rooms != null && rooms.buried) && Layout.gap(o.site().box(), box) < (Layout.arrival(o.site()) ? 60 : 12)) bad += 1000;
            for (Spot o : near) if (Layout.gap(o.box, box) < 8) bad += 1000;
            if (bad >= least) continue;
            if (plan.roads().near(x, z, foot + 6)) bad += 60;
            JsonObject zone = k.zones == null ? null : land.zone(x, land.level(), z);
            if (zone != null && !k.zones.contains(Content.str(zone, "id", ""))) bad += 30;
            if (bad < least && land instanceof Wild w && w.sea(x, z)) bad += 300;
            else if (bad < least) {
                close++;
                bad += land.trouble(x, z, Math.min(40, foot));
            }
            if (bad < least) {
                least = bad;
                best = new BlockPos(x, 0, z);
                turn = r;
            }
            if (least < 4) break;
        }
        if (best == null || least >= 1000) return null;
        int x = best.getX(), z = best.getZ(), g = land.ground(x, z);
        // In the open sea of the Overworld a dungeon gets an island of its own, small places stay away.
        if (plan.wild && g < land.wet() && !k.dungeon) return null;
        JsonObject json = json(k, key);
        int y = Layout.height(json, land, x, z, Math.min(40, foot / 2));
        // Between two islands the ground is that of a far lower or higher one.
        if (land instanceof Terrain t && t.kind.equals("islands")) y = Math.clamp(y, t.level() - 32, t.level() + 32);
        BlockPos at = new BlockPos(x, y, z);
        return one != null ? single(k, json, one, at, turn) : dungeon(k, key, json, rooms, house, at, turn, false);
    }

    private static JsonObject json(Kind k, String key) {
        JsonObject json = new JsonObject();
        json.addProperty("id", key);
        json.addProperty("spot", k.place());
        json.addProperty("name", Content.str(design(k.place()), "name", k.id));
        json.add("y", !k.dungeon && k.json.has("y") ? k.json.get("y") : new com.google.gson.JsonPrimitive("surface"));
        json.addProperty("pad", Content.integer(k.json, "pad", 6));
        return json;
    }

    private Spot single(Kind k, JsonObject json, Build one, BlockPos at, Rotation turn) {
        String key = Content.str(json, "id", "");
        json.addProperty("build", one.id);
        json.addProperty("save", at.getX() + " " + at.getY() + " " + at.getZ() + " " + turn.ordinal() + " " + one.id);
        Site site = new Site(key, k.ns, json, at, turn, one.box(at, turn));
        return spot(k.place(), new Place(site, one, mirror() == 0 ? null : dream(one), Layout.pad(site, land, List.of(one))));
    }

    /** What this world has already stays as it was built, whatever a later version draws. */
    private Spot again(Kind k, String key, long h, String had) {
        String[] v = had.split(" ", 5);
        BlockPos at = new BlockPos(Integer.parseInt(v[0]), Integer.parseInt(v[1]), Integer.parseInt(v[2]));
        Rotation r = Rotation.values()[Integer.parseInt(v[3])];
        if (!k.dungeon) return Build.get(v[4]) == null ? null : single(k, json(k, key), Build.get(v[4]), at, r);
        Assembly a = Assembly.load(k.json, k.rooms, k.lock, h, v[4]);
        return a == null ? null : dungeon(k, key, json(k, key), a, Build.get(a.text("outside")), at, r, true);
    }

    private static Build dream(Build b) {
        Build d = Build.get(Assembly.half(b.id));
        return d == null ? b : d;
    }

    /** Everything on the map, with the building outside. */
    private static int[] around(Assembly rooms, Build house) {
        Assembly.Raw all = rooms.measure(Spread::file);
        int[] b = {-all.bx(), -all.by(), -all.bz(), all.sx() - 1 - all.bx(), all.sy() - 1 - all.by(), all.sz() - 1 - all.bz()};
        if (house == null || !rooms.buried) return b;
        Build.Mark m = house.marks.stream().filter(o -> o.key().equals("down")).findFirst().orElse(null);
        int x = -house.bx - (m == null ? 0 : m.at().getX()), z = -house.bz - (m == null ? 0 : m.at().getZ());
        return new int[]{Math.min(b[0], x), b[1], Math.min(b[2], z), Math.max(b[3], x + house.sx - 1), b[4], Math.max(b[5], z + house.sz - 1)};
    }

    private static int turn(int bx, int bz) {
        return (bx & 1) + 2 * (bz & 1);
    }

    /** What is placed before this one and could be in its way. */
    private List<Spot> before(Kind k, int bx, int bz, double x, double z) {
        List<Spot> out = new ArrayList<>();
        // Both may move by FAR, and are up to 180 wide. The Overworld answers slowly, there it looks less far.
        int wide = plan.wild ? 1 : 2, look = plan.wild ? 400 : 2 * FAR + 180;
        for (int i = -wide; i <= wide; i++) for (int j = -wide; j <= wide; j++) {
            double[] p = points.block(bx + i, bz + j);
            for (Kind o : kinds) {
                // Of the same kind the one in an even block comes first, so that no two wait for each other.
                if (o.index > k.index || o.index == k.index && turn(bx + i, bz + j) >= turn(bx, bz) || Math.hypot(p[2 * o.index] - x, p[2 * o.index + 1] - z) > look) continue;
                Spot s = get(o, bx + i, bz + j);
                if (s != null) out.add(s);
            }
        }
        return out;
    }

    private Spot dungeon(Kind k, String key, JsonObject json, Assembly plain, Build house, BlockPos at, Rotation r, boolean deep) {
        Assembly rooms = plain;
        List<Place> places = new ArrayList<>();
        BlockPos d = house == null ? new BlockPos(0, 1, 0) : house.marks.stream().filter(m -> m.key().equals("down")).findFirst().map(Build.Mark::at).orElse(new BlockPos(0, 1, 0));
        // A stair may begin at the bottom of a pit, then the building stays on the ground.
        if (!deep) plain.top = Math.min(0, d.getY() - 1);
        if (plain.buried && !deep) {
            // Deep enough that no room looks out of a valley, but not through the bottom of the world.
            int low = at.getY(), deepest = 0, high = 0;
            for (int i = 0; i < plain.rooms.size(); i++) {
                int[] b = plain.box(i);
                deepest = Math.min(deepest, plain.rooms.get(i).floor());
                if (b[4] > plain.drop + high) high = b[4] - plain.drop;
                BlockPos q = at.offset(Build.turn((b[0] + b[3]) / 2, 0, (b[2] + b[5]) / 2, r));
                int g = land.ground(q.getX(), q.getZ());
                if (g != Land.NONE) low = Math.min(low, g);
            }
            int drop = Math.min(plain.drop, Math.min(low - at.getY() - 2, plain.top) - high - 2), bottom = (land instanceof Terrain t ? t.minY : plan.level.getMinBuildHeight()) + 6;
            rooms = plain.at(Math.min(plain.top - Assembly.HIGH - 2, Math.max(drop, bottom - at.getY() - deepest * Assembly.HIGH)));
        }
        if (plain.buried) {
            if (house != null) {
                BlockPos c = at.above().subtract(Build.turn(d.getX(), Math.max(1, d.getY()), d.getZ(), r));
                JsonObject own = json.deepCopy();
                own.addProperty("build", house.id);
                Site site = new Site(key + "|", k.ns, own, c, r, house.box(c, r));
                places.add(new Place(site, house, mirror() == 0 ? null : dream(house), Layout.pad(site, land, List.of(house))));
            }
        }
        // High over the ground, but not through the top of the world.
        if (plain.drop > 0 && !deep) rooms = plain.at(Math.min(plain.drop, (land instanceof Terrain t ? t.minY + t.height : plan.level.getMaxBuildHeight()) - at.getY() - (plain.box()[4] - plain.drop) - 40));
        Assembly all = rooms;
        Assembly.Raw size = all.measure(Spread::file);
        Build main = Build.of(key, size, () -> all.blocks(Spread::file, false)), dream = mirror() == 0 ? null : Build.of(key + "~", size, () -> all.blocks(Spread::file, true));
        json.addProperty("build", key);
        json.addProperty("save", at.getX() + " " + at.getY() + " " + at.getZ() + " " + r.ordinal() + " " + all.save());
        Site site = new Site(key, k.ns, json, at, r, main.box(at, r));
        places.add(new Place(site, main, dream, all.buried ? null : Layout.pad(site, land, List.of(main))));
        BoundingBox box = site.box();
        for (Place p : places) box = BoundingBox.encapsulatingBoxes(List.of(box, p.site().box())).orElse(box);
        List<Mark> marks = new ArrayList<>();
        for (int half = 0; half < (dream == null ? 1 : 2); half++) for (Assembly.Mark m : all.marks(Spread::file, half == 1)) marks.add(new Mark(m.key(), at.offset(Build.turn(m.x(), m.y(), m.z(), r)).east(half * mirror()), m.room()));
        List<String> foes = Content.strings(design(k.place()), "foes");
        for (int i = 0; i < all.rooms.size() && !foes.isEmpty(); i++) {
            int room = i, n = 0;
            Assembly.Room o = all.rooms.get(i).room();
            if (!o.kind().equals("fight") || marks.stream().anyMatch(m -> m.room() == room && m.key().startsWith("foe:"))) continue;
            for (int[] f : all.floor(Spread::file, i, 2 + o.w() * o.d())) marks.add(new Mark("foe:" + k.ns + ":" + foes.get((i + n++) % foes.size()), at.offset(Build.turn(f[0], f[1], f[2], r)), i));
        }
        for (Place p : places) if (p.build() == house) for (Build.Mark m : house.marks) marks.add(new Mark(m.key(), Plan.at(p.site(), m), -1));
        List<Room> list = new ArrayList<>();
        int[] far = all.steps();
        for (int i = 0; i < all.rooms.size(); i++) {
            int[] b = all.box(i);
            list.add(new Room(all.rooms.get(i).room().id(), all.rooms.get(i).room().kind(), turned(b, at, r), turned(new int[]{b[0] + 1, b[1] + 1, b[2] + 1, b[3] - 1, b[4] - 1, b[5] - 1}, at, r), far[i]));
        }
        int[] door = all.first(), gate = all.gate();
        return new Spot(k.place(), key, true, at, box, List.copyOf(list), List.copyOf(marks), door == null ? null : at.offset(Build.turn(door[0], door[1], door[2], r)),
                door == null ? Direction.SOUTH : r.rotate(Direction.fromDelta(door[3], 0, door[4])), k.lock && door != null,
                gate == null ? null : at.offset(Build.turn(gate[0], gate[1], gate[2], r)), all.text("gate"), List.copyOf(places));
    }

    // ------------------------------------------------------------ for the generator

    /** Every building of this grid whose blocks or level ground reach into the area. Coordinates of the normal half. */
    List<Place> near(int x0, int z0, int x1, int z1) {
        List<Place> out = new ArrayList<>();
        for (Spot s : spots(x0, z0, x1, z1)) for (Place p : s.places) if (Plan.touches(p, x0, z0, x1, z1)) out.add(p);
        return out;
    }

    private List<Spot> spots(int x0, int z0, int x1, int z1) {
        if (kinds.isEmpty()) return List.of();
        List<Spot> out = new ArrayList<>();
        int reach = FAR + 160;
        double look = reach + points.hub;
        for (int bx = (int) Math.floor((x0 - look) / BLOCK); bx <= Math.floor((x1 + look) / BLOCK); bx++) for (int bz = (int) Math.floor((z0 - look) / BLOCK); bz <= Math.floor((z1 + look) / BLOCK); bz++) {
            double[] p = points.block(bx, bz);
            for (Kind k : kinds) {
                double x = p[2 * k.index], z = p[2 * k.index + 1];
                if (x < x0 - reach || x > x1 + reach || z < z0 - reach || z > z1 + reach) continue;
                Spot s = get(k, bx, bz);
                if (s != null) out.add(s);
            }
        }
        return out;
    }

    // ------------------------------------------------------------ for everybody

    /** The same spot in the waking half. */
    public static BlockPos awake(ServerLevel level, BlockPos pos) {
        return Plan.of(level) instanceof Plan p && p.land instanceof Terrain t && t.mirrored(pos.getX()) ? pos.west(t.mirror) : pos;
    }

    /** The place that holds this position, or null. */
    public static Spot at(ServerLevel level, BlockPos pos) {
        Plan p = Plan.of(level);
        if (p == null || p.spread == null) return null;
        int off = p.land instanceof Terrain t && t.mirrored(pos.getX()) ? t.mirror : 0;
        BlockPos in = pos.west(off);
        for (Place q : p.chunk(in.getX() >> 4, in.getZ() >> 4)) {
            if (!q.site().json().has("spot") || !q.site().box().isInside(in)) continue;
            Spot s = p.spread.byKey.get(q.site().id().replace("|", ""));
            if (s != null && s.holds(in)) return s;
        }
        for (Spot s : p.spread.single) if (s.holds(in)) return s;
        return null;
    }

    /** All places of the grid and by hand that come within so many blocks. */
    public static List<Spot> around(ServerLevel level, BlockPos pos, int blocks) {
        Plan p = Plan.of(level);
        if (p == null || p.spread == null) return List.of();
        int off = p.land instanceof Terrain t && t.mirrored(pos.getX()) ? t.mirror : 0;
        BlockPos in = pos.west(off);
        List<Spot> out = new ArrayList<>(p.flat ? List.of() : p.spread.spots(in.getX(), in.getZ(), in.getX(), in.getZ()));
        out.addAll(p.spread.single);
        out.removeIf(s -> !s.box.inflatedBy(blocks).isInside(in));
        return out;
    }

    /** The piece of land one crafted map shows to somebody who is here, in the waking half: x and z from, x and z to. The same as the far land the client draws. */
    public static int[] sheet(ServerLevel level, BlockPos pos) {
        Plan p = Plan.of(level);
        if (p == null || p.spread == null) return null;
        BlockPos at = awake(level, pos), m = p.middle(at);
        int reach = (int) Math.min(1200, p.land.limit() + 60);
        return new int[]{m.getX() - reach, m.getZ() - reach, m.getX() + reach, m.getZ() + reach};
    }

    /** Every place that stands or will stand on that sheet. Slow where nobody has been yet, for a worker thread. */
    public static List<Spot> all(ServerLevel level, int[] sheet) {
        Plan p = Plan.of(level);
        if (p == null || p.spread == null) return List.of();
        List<Spot> out = new ArrayList<>(p.spread.single);
        for (Spot s : p.spread.spots(sheet[0], sheet[1], sheet[2], sheet[3])) if (!out.contains(s)) out.add(s);
        out.removeIf(s -> s.at.getX() < sheet[0] || s.at.getX() > sheet[2] || s.at.getZ() < sheet[1] || s.at.getZ() > sheet[3]);
        return out;
    }

    /** The land under a roof, which the client has no picture of: x, z, n, then n by n heights and zones as in WorldSystem.Far, packed. "" where it has one. */
    public static String cave(ServerLevel level, int[] sheet) {
        Plan p = Plan.of(level);
        if (p == null || p.flat || !(p.land instanceof Terrain t) || !t.kind.equals("cavern")) return "";
        int step = WorldSystem.Far.STEP, n = (sheet[2] - sheet[0]) / step + 1;
        Roads.Near around = new Roads.Near(Plan.pads(p.places), List.of());
        var bytes = new java.io.ByteArrayOutputStream();
        try (var out = new java.io.DataOutputStream(new java.util.zip.DeflaterOutputStream(bytes))) {
            byte[] zone = new byte[n * n];
            for (int v : new int[]{sheet[0], sheet[1], n}) out.writeInt(v);
            for (int i = 0; i < n * n; i++) {
                Terrain.Column c = t.plain(sheet[0] + i / n * step, sheet[1] + i % n * step, around);
                boolean wet = t.wet(c);
                out.writeShort(c.ground == Land.NONE ? 0 : wet ? t.fluidLevel : c.ground);
                zone[i] = (byte) (c.ground == Land.NONE ? -1 : (c.zone & 63) + (wet ? 64 : 0));
            }
            out.write(zone);
        } catch (IOException e) {
            return "";
        }
        return Base64.getEncoder().encodeToString(bytes.toByteArray());
    }

    /** Rocks with ore that lie close together in the open. ore: the block. */
    public record Field(String ore, BlockPos at, int rocks) {}

    /** The richest fields of ore rocks on that sheet, at most a dozen of each kind and never two close together. The dice are those of Decor.prefabs. */
    public static List<Field> fields(ServerLevel level, int[] sheet) {
        Plan p = Plan.of(level);
        Terrain t = p == null || p.flat ? null : p.land instanceof Wild w ? w.zones() : p.land instanceof Terrain own ? own : null;
        List<Field> out = new ArrayList<>();
        if (t == null) return out;
        Map<String, Map<Long, int[]>> cells = new TreeMap<>();
        for (int i = 0; i < t.zones.length; i++) {
            if (t.zones[i].mirror()) continue;
            int salt = 1000 + i * 50;
            for (JsonObject s : Content.objects(t.zones[i].json(), "scatter")) {
                salt++;
                Build b = Build.get(Content.str(s, "prefab", ""));
                String ore = b == null || b.radius() > 6 ? "" : Arrays.stream(b.palette()).map(v -> net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(v.getBlock()).toString()).filter(v -> v.endsWith("_ore") || v.endsWith("_vein")).findFirst().orElse("");
                if (ore.isEmpty()) continue;
                for (int cx = sheet[0] >> 4; cx <= sheet[2] >> 4; cx++) for (int cz = sheet[1] >> 4; cz <= sheet[3] >> 4; cz++) {
                    SplittableRandom r = new SplittableRandom(Rnd.hash(t.seed(), cx, cz, salt));
                    if (r.nextDouble() > Content.num(s, "chance", .3)) continue;
                    int x = cx * 16 + r.nextInt(16), z = cz * 16 + r.nextInt(16);
                    JsonObject zone = p.land.zone(x, p.land.level(), z);
                    if (zone == null || !Content.str(zone, "id", "").equals(t.zones[i].id())) continue;
                    int[] c = cells.computeIfAbsent(ore, k -> new TreeMap<>()).computeIfAbsent((long) Math.floorDiv(x, 80) << 32 ^ Math.floorDiv(z, 80) & 0xffffffffL, k -> new int[3]);
                    c[0]++;
                    c[1] += x;
                    c[2] += z;
                }
            }
        }
        cells.forEach((ore, all) -> {
            List<Field> kind = new ArrayList<>();
            for (int[] c : all.values().stream().sorted(Comparator.comparingInt(c -> -c[0])).toList()) {
                if (kind.size() >= 12 || c[0] < 3) break;
                BlockPos at = new BlockPos(c[1] / c[0], 0, c[2] / c[0]);
                if (kind.stream().anyMatch(f -> f.at.closerThan(at, 260))) continue;
                int g = p.land.ground(at.getX(), at.getZ());
                if (g != Land.NONE && g >= p.land.wet()) kind.add(new Field(ore, at.atY(g + 1), c[0]));
            }
            out.addAll(kind);
        });
        return out;
    }

    /** The nearest place of a kind that passes, or null. */
    public static Spot nearest(ServerLevel level, String place, BlockPos from, Predicate<Spot> ok) {
        Plan p = Plan.of(level);
        return p == null || p.spread == null ? null : p.spread.nearest(place, from, ok);
    }

    /** Works out what stands around here on another thread, so that nobody waits when it is asked for. */
    public static void warm(ServerLevel level, BlockPos pos) {
        Plan p = Plan.of(level);
        if (p == null || p.spread == null || p.flat) return;
        int off = p.land instanceof Terrain t && t.mirrored(pos.getX()) ? t.mirror : 0, bx = (int) Math.floor((pos.getX() - off) / BLOCK), bz = (int) Math.floor(pos.getZ() / BLOCK);
        if (p.spread.warm.add((long) bx << 32 ^ bz & 0xffffffffL)) net.minecraft.Util.backgroundExecutor().execute(() -> {
            for (Kind k : p.spread.kinds) for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) p.spread.get(k, bx + i, bz + j);
        });
    }

    private final Set<Long> warm = ConcurrentHashMap.newKeySet();

    private record Point(int bx, int bz, double far) {}

    Spot nearest(String place, BlockPos from, Predicate<Spot> ok) {
        int off = land instanceof Terrain t && t.mirrored(from.getX()) ? t.mirror : 0, x = from.getX() - off, z = from.getZ();
        Spot best = null;
        double least = Double.MAX_VALUE;
        for (Spot s : single) {
            double d = Math.hypot(s.at.getX() - x, s.at.getZ() - z);
            if (!s.place.equals(place) || d >= least || !ok.test(s)) continue;
            least = d;
            best = s;
        }
        Kind k = kinds.stream().filter(o -> o.place().equals(place)).findFirst().orElse(null);
        if (k == null) return best;
        int cx = (int) Math.floor(x / BLOCK), cz = (int) Math.floor(z / BLOCK);
        for (int ring = 2; ring <= 8; ring *= 2) {
            List<Point> all = new ArrayList<>();
            for (int i = -ring; i <= ring; i++) for (int j = -ring; j <= ring; j++) {
                double[] p = points.block(cx + i, cz + j);
                all.add(new Point(cx + i, cz + j, Math.hypot(p[2 * k.index] - x, p[2 * k.index + 1] - z)));
            }
            all.sort(Comparator.comparingDouble(Point::far));
            for (Point p : all) {
                if (p.far - FAR > least) return best;
                Spot s = get(k, p.bx, p.bz);
                double d = s == null ? 1e9 : Math.hypot(s.at.getX() - x, s.at.getZ() - z);
                if (s == null || d >= least || !ok.test(s)) continue;
                least = d;
                best = s;
            }
            if (best != null) return best;
        }
        return best;
    }

    /** Puts one into the world block by block, for tests: also where nothing of the grid is built. */
    public static Spot test(ServerLevel level, String place, long seed, BlockPos at) {
        Plan plan = Plan.of(level);
        Spread s = plan.spread;
        Kind k = kinds(place.substring(0, place.indexOf('/'))).stream().filter(o -> o.place().equals(place)).findFirst().orElseThrow();
        JsonObject json = new JsonObject();
        json.addProperty("spot", place);
        json.addProperty("y", "surface");
        Assembly rooms = Assembly.make(k.json, k.rooms, k.lock, seed);
        Spot spot = s.dungeon(k, place + "@test" + seed, json, rooms, Build.get(rooms.text("outside")), at, Rotation.values()[(int) (seed & 3)], false);
        stamp(level, spot);
        s.single.add(spot);
        s.tests = true;
        return spot;
    }

    boolean tests;

    private static void stamp(ServerLevel level, Spot s) {
        for (Place p : s.places) {
            BoundingBox b = p.site().box();
            p.build().stamp(p.site().center(), p.site().rotation(), b.minX(), b.minZ(), b.maxX(), b.maxZ(), (x, y, z, state) -> level.setBlock(new BlockPos(x, y, z), state, 2 | 16));
        }
    }
}
