package dev.worldkeepers.world;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Function;
import java.util.zip.GZIPInputStream;

/** Puts the rooms of a dungeon together, see tools/rooms.py. Same seed, same dungeon. Asks nothing of the game, so that it can be tried out without one (see main). */
public final class Assembly {
    static final int CELL = 15, HIGH = 8;
    static final String LOCK = "worldkeepers:dungeon_door", AIR = "minecraft:air";
    private static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};

    /** side 0 north, 1 east, 2 south, 3 west. floor 1 is the upper one of a tall room. deep: how thick the wall is. */
    record Door(int side, int cell, int floor, int deep) {}

    /** floor: the only one it may lie on, -1 for any. */
    record Room(String id, String kind, int w, int d, boolean tall, boolean always, int floor, List<Door> doors) {}

    /** x, z: its corner in cells once turned. The entrance is 0,0 on floor 0. turn: quarter turns clockwise. */
    record Put(Room room, int x, int z, int floor, int turn) {
        int w() {
            return turn % 2 == 0 ? room.w : room.d;
        }

        int d() {
            return turn % 2 == 0 ? room.d : room.w;
        }

        int side(Door o) {
            return (o.side + turn) % 4;
        }

        int[] cell(Door o) {
            int cx = o.side == 1 ? room.w - 1 : o.side == 3 ? 0 : o.cell, cz = o.side == 2 ? room.d - 1 : o.side == 0 ? 0 : o.cell, w = room.w, d = room.d;
            for (int i = 0; i < turn; i++) {
                int t = cx;
                cx = d - 1 - cz;
                cz = t;
                t = w;
                w = d;
                d = t;
            }
            return new int[]{x + cx, z + cz, floor + o.floor};
        }
    }

    record Link(int a, Door da, int b, Door db) {}

    /** A mark of a room, measured from the base like the blocks. */
    record Mark(int room, String key, int x, int y, int z) {}

    /** Blocks ordered y, z, x. 0 keeps what is there, n is palette n-1: a block, and after a tab its quarter turns. */
    record Raw(int sx, int sy, int sz, int bx, int by, int bz, char[] cells, List<String> palette, List<Mark> marks) {}

    final List<Put> rooms = new ArrayList<>();
    final List<Link> links = new ArrayList<>();
    final JsonObject json;
    final boolean buried;
    /** Height of floor 0 over the ground block at the entrance. */
    final int drop;
    /** Where the stair comes up, 0 on the ground. Lower where it begins in a pit. */
    int top;
    final boolean lock;
    private final int seed;
    private Door out;
    private final Map<Long, Integer> taken = new HashMap<>();
    private int x0, z0, x1, z1;

    // ------------------------------------------------------------ the plan of the rooms

    static List<Room> read(Collection<JsonObject> builds, String dungeon) {
        List<Room> out = new ArrayList<>();
        for (JsonObject b : builds) {
            if (!b.has("room")) continue;
            JsonObject r = b.getAsJsonObject("room");
            if (!r.get("dungeon").getAsString().equals(dungeon) || r.has("half")) continue;
            List<Door> doors = new ArrayList<>();
            for (JsonElement e : r.getAsJsonArray("doors")) {
                JsonArray o = e.getAsJsonArray();
                doors.add(new Door("NESW".indexOf(o.get(0).getAsString()), o.get(1).getAsInt(), o.get(2).getAsInt(), o.get(3).getAsInt()));
            }
            JsonArray c = r.getAsJsonArray("cells");
            out.add(new Room(b.get("id").getAsString(), r.get("kind").getAsString(), c.get(0).getAsInt(), c.get(1).getAsInt(), r.get("tall").getAsBoolean(), r.get("always").getAsBoolean(), r.has("floor") ? r.get("floor").getAsInt() : -1, List.copyOf(doors)));
        }
        return out;
    }

    private Assembly(JsonObject json, int drop, boolean lock, long seed) {
        this.json = json;
        this.drop = drop;
        this.lock = lock;
        this.seed = (int) seed;
        buried = json.get("depth").getAsInt() < 0;
    }

    /** The same rooms at another depth. */
    Assembly at(int drop) {
        Assembly a = new Assembly(json, drop, lock, seed);
        a.rooms.addAll(rooms);
        a.links.addAll(links);
        a.taken.putAll(taken);
        a.out = out;
        a.top = top;
        a.x0 = x0;
        a.z0 = z0;
        a.x1 = x1;
        a.z1 = z1;
        return a;
    }

    /** Null when these rooms do not fit together at all. */
    static Assembly make(JsonObject json, List<Room> pool, boolean lock, long seed) {
        Assembly best = null;
        int least = Integer.MAX_VALUE, found = 0;
        for (int k = 0; k < 400 && found < 25 && least > 0; k++) {
            Assembly a = new Assembly(json, json.get("depth").getAsInt(), lock, seed);
            if (!a.grow(pool, new SplittableRandom(Rnd.mix(seed * 31 + k)), k / 60)) continue;
            found++;
            int hang = a.hanging().size();
            if (hang >= least) continue;
            least = hang;
            best = a;
        }
        return best;
    }

    /** The arrangement in one line, for worlds that have it already. Null when a room is gone since. */
    String save() {
        StringBuilder out = new StringBuilder();
        out.append(drop).append(' ').append(out(this.out)).append(' ').append(top);
        for (Put p : rooms) out.append(";").append(p.room.id).append(' ').append(p.x).append(' ').append(p.z).append(' ').append(p.floor).append(' ').append(p.turn);
        out.append("|");
        for (Link l : links) out.append(l.a).append(' ').append(out(l.da)).append(' ').append(l.b).append(' ').append(out(l.db)).append(';');
        return out.toString();
    }

    private static String out(Door o) {
        return o == null ? "-" : o.side + "." + o.cell + "." + o.floor;
    }

    private static Door door(Room r, String text) {
        for (Door o : r.doors) if (out(o).equals(text)) return o;
        return null;
    }

    static Assembly load(JsonObject json, List<Room> pool, boolean lock, long seed, String text) {
        String[] half = text.split("\\|", -1), list = half[0].split(";"), first = list[0].split(" ");
        Assembly a = new Assembly(json, Integer.parseInt(first[0]), lock, seed);
        for (int i = 1; i < list.length; i++) {
            String[] v = list[i].split(" ");
            Room r = pool.stream().filter(p -> p.id.equals(v[0])).findFirst().orElse(null);
            if (r == null) return null;
            a.put(new Put(r, Integer.parseInt(v[1]), Integer.parseInt(v[2]), Integer.parseInt(v[3]), Integer.parseInt(v[4])));
        }
        for (String l : half[1].split(";")) {
            if (l.isEmpty()) continue;
            String[] v = l.split(" ");
            int x = Integer.parseInt(v[0]), y = Integer.parseInt(v[2]);
            Door p = door(a.rooms.get(x).room, v[1]), q = door(a.rooms.get(y).room, v[3]);
            if (p == null || q == null) return null;
            a.links.add(new Link(x, p, y, q));
        }
        a.out = door(a.rooms.getFirst().room, first[1]);
        a.top = Integer.parseInt(first[2]);
        return a;
    }

    private static int between(JsonObject json, String key, SplittableRandom r) {
        JsonArray v = json.getAsJsonArray(key);
        return r.nextInt(v.get(0).getAsInt(), v.get(1).getAsInt() + 1);
    }

    private static <T> List<T> shuffled(Collection<T> all, SplittableRandom r) {
        List<T> out = new ArrayList<>(all);
        for (int i = out.size() - 1; i > 0; i--) Collections.swap(out, i, r.nextInt(i + 1));
        return out;
    }

    private static List<Room> kind(List<Room> pool, String kind) {
        return pool.stream().filter(p -> p.kind.equals(kind)).toList();
    }

    /** ease: how much smaller it may get when nothing fits. */
    private boolean grow(List<Room> pool, SplittableRandom r, int ease) {
        int floors = between(json, "floors", r), n = Math.max(1, between(json, "rooms", r) - ease);
        List<Room> starts = shuffled(kind(pool, "entrance"), r), ends = shuffled(kind(pool, "miniboss"), r), stairs = shuffled(kind(pool, "stair"), r);
        if (starts.isEmpty() || ends.isEmpty() || floors > 1 && stairs.isEmpty()) return false;
        List<Room> rest = pool.stream().filter(p -> !p.kind.matches("entrance|miniboss|stair")).toList(), chosen = new ArrayList<>(rest.stream().filter(Room::always).toList());
        for (String k : new String[]{"treasure", "treasure", "search"}) shuffled(kind(rest, k), r).stream().filter(p -> !chosen.contains(p)).findFirst().ifPresent(chosen::add);
        while (chosen.size() < n && !rest.isEmpty()) {
            for (Room p : shuffled(rest, r)) if (chosen.size() < n && (!chosen.contains(p) || chosen.containsAll(rest))) chosen.add(p);
        }
        // Rooms with one door end a way, so they come late.
        Map<Room, Double> when = new HashMap<>();
        for (Room p : rest) when.put(p, r.nextDouble() + (p.doors.size() < 2 ? 1 : 0));
        List<Room> order = new ArrayList<>(chosen);
        order.sort(Comparator.comparingDouble(when::get));
        List<List<Room>> by = new ArrayList<>();
        for (int f = 0; f < floors; f++) by.add(new ArrayList<>());
        for (Room p : order) {
            if (p.floor >= 0) by.get(Math.min(p.floor, floors - 1)).add(p);
        }
        for (Room p : order) if (p.floor < 0) by.stream().min(Comparator.comparingInt(List::size)).orElseThrow().add(p);

        Room first = starts.getFirst();
        if (buried) put(new Put(first, 0, 0, 0, r.nextInt(4)));
        else {
            out = first.doors.get(r.nextInt(first.doors.size()));
            put(new Put(first, 0, 0, 0, (2 - out.side + 4) % 4));
        }
        double area = 1;
        for (Room p : chosen) area += p.w * p.d;
        int span = (int) Math.ceil(Math.sqrt(area / floors) * 1.45) + 1 + ease;
        span = Math.clamp(span, Math.max(3, Math.max(ends.getFirst().w, ends.getFirst().d) + 1), 7);
        int step = buried ? -1 : 1;
        for (int f = 0; f < floors; f++) {
            for (Room p : by.get(f)) if (!join(p, f * step, 0, span, r, false)) return false;
            if (f == floors - 1) break;
            Room s = stairs.get(f % stairs.size());
            if (!join(s, f * step, buried ? 1 : 0, span, r, false)) return false;
        }
        int deep = ends.getFirst().floor < 0 ? floors - 1 : Math.min(ends.getFirst().floor, floors - 1);
        if (!join(ends.getFirst(), deep * step, 0, span + 1, r, true)) return false;
        // Some ways round in a circle, so that one does not only walk back.
        for (int a = 1; a < rooms.size() - 1; a++) for (Door o : rooms.get(a).room.doors) {
            if (used(a, o)) continue;
            int[] c = rooms.get(a).cell(o);
            int side = rooms.get(a).side(o), b = taken.getOrDefault(key(c[0] + DX[side], c[1] + DZ[side], c[2]), -1);
            if (b <= 0 || b == a || b == rooms.size() - 1 || r.nextInt(100) >= 40) continue;
            for (Door q : rooms.get(b).room.doors) {
                int[] e = rooms.get(b).cell(q);
                if (!used(b, q) && rooms.get(b).side(q) == (side + 2) % 4 && e[0] == c[0] + DX[side] && e[1] == c[1] + DZ[side] && e[2] == c[2]) {
                    links.add(new Link(a, o, b, q));
                    break;
                }
            }
        }
        return true;
    }

    private static long key(int x, int z, int floor) {
        return (x + 512L) << 32 | (z + 512L) << 16 | floor + 512L;
    }

    private boolean used(int room, Door o) {
        if (room == 0 && o == out) return true;
        for (Link l : links) if (l.a == room && l.da == o || l.b == room && l.db == o) return true;
        return false;
    }

    private void put(Put p) {
        for (int x = 0; x < p.w(); x++) for (int z = 0; z < p.d(); z++) for (int f = 0; f <= (p.room.tall ? 1 : 0); f++) taken.put(key(p.x + x, p.z + z, p.floor + f), rooms.size());
        boolean one = rooms.isEmpty();
        x0 = one ? p.x : Math.min(x0, p.x);
        z0 = one ? p.z : Math.min(z0, p.z);
        x1 = one ? p.x + p.w() - 1 : Math.max(x1, p.x + p.w() - 1);
        z1 = one ? p.z + p.d() - 1 : Math.max(z1, p.z + p.d() - 1);
        rooms.add(p);
    }

    private boolean fits(Put p, int span) {
        if (Math.max(x1, p.x + p.w() - 1) - Math.min(x0, p.x) >= span || Math.max(z1, p.z + p.d() - 1) - Math.min(z0, p.z) >= span) return false;
        // Before the door of a hall nothing may stand.
        if (!buried && p.z + p.d() - 1 >= 1) return false;
        for (int x = 0; x < p.w(); x++) for (int z = 0; z < p.d(); z++) for (int f = 0; f <= (p.room.tall ? 1 : 0); f++) if (taken.containsKey(key(p.x + x, p.z + z, p.floor + f))) return false;
        return true;
    }

    /** How many doors from the entrance. */
    int[] steps() {
        int[] far = new int[rooms.size()];
        Arrays.fill(far, 999);
        far[0] = 0;
        for (int k = 0; k < rooms.size(); k++) for (Link l : links) {
            far[l.a] = Math.min(far[l.a], far[l.b] + 1);
            far[l.b] = Math.min(far[l.b], far[l.a] + 1);
        }
        return far;
    }

    private record Way(int room, Door door, double first) {}

    /** Hangs a room onto an open door of this floor. through: 1 when one comes in by its upper doors. last: as far from the entrance as it goes. */
    private boolean join(Room room, int floor, int through, int span, SplittableRandom r, boolean last) {
        int[] far = steps();
        List<Way> ways = new ArrayList<>();
        for (int i = 0; i < rooms.size(); i++) {
            if (i == 0 && links.size() >= (lock ? 1 : 2) && links.stream().filter(l -> l.a == 0 || l.b == 0).count() >= (lock ? 1 : 2)) continue;
            for (Door o : rooms.get(i).room.doors) if (rooms.get(i).floor + o.floor == floor && !used(i, o)) ways.add(new Way(i, o, last ? -far[i] + r.nextDouble() : r.nextDouble() * (i == 0 ? 1.5 : 1 + 3. / (1 + i))));
        }
        ways.sort(Comparator.comparingDouble(Way::first));
        List<Door> mine = shuffled(room.doors.stream().filter(o -> o.floor == through).toList(), r);
        Put best = null;
        Link with = null;
        int least = Integer.MAX_VALUE;
        for (Way way : ways) {
            Put from = rooms.get(way.room);
            int side = from.side(way.door);
            int[] c = from.cell(way.door);
            for (Door o : mine) {
                int turn = (side + 2 - o.side + 8) % 4;
                int[] own = new Put(room, 0, 0, 0, turn).cell(o);
                Put p = new Put(room, c[0] + DX[side] - own[0], c[1] + DZ[side] - own[1], floor - through, turn);
                if (!fits(p, span)) continue;
                int hang = hangs(p);
                if (hang >= least) continue;
                least = hang;
                best = p;
                with = new Link(way.room, way.door, rooms.size(), o);
            }
            if (least == 0) break;
        }
        if (best == null) return false;
        put(best);
        links.add(with);
        return true;
    }

    private int hangs(Put p) {
        if (buried || p.floor == 0) return 0;
        int n = 0;
        for (int x = 0; x < p.w(); x++) for (int z = 0; z < p.d(); z++) if (!taken.containsKey(key(p.x + x, p.z + z, p.floor - 1))) n++;
        return n;
    }

    /** Cells of upper floors of a hall with nothing below them: x, z, floor. */
    private List<int[]> hanging() {
        List<int[]> out = new ArrayList<>();
        if (!buried) for (Put p : rooms) if (p.floor > 0) for (int x = 0; x < p.w(); x++) for (int z = 0; z < p.d(); z++) if (!taken.containsKey(key(p.x + x, p.z + z, p.floor - 1))) out.add(new int[]{p.x + x, p.z + z, p.floor});
        return out;
    }

    // ------------------------------------------------------------ measures, from the base: the middle of the entrance, on the ground block

    int floorY(int floor) {
        return drop + floor * HIGH;
    }

    /** x0, y0, z0, x1, y1, z1 of the room with its walls. */
    int[] box(int room) {
        Put p = rooms.get(room);
        int x = p.x * CELL - 7, z = p.z * CELL - 7, y = floorY(p.floor);
        return new int[]{x, y, z, x + p.w() * CELL - 1, y + (p.room.tall ? 2 : 1) * HIGH - 1, z + p.d() * CELL - 1};
    }

    /** Around everything but the building outside. */
    int[] box() {
        int[] all = box(0);
        for (int i = 1; i < rooms.size(); i++) {
            int[] b = box(i);
            for (int k = 0; k < 3; k++) {
                all[k] = Math.min(all[k], b[k]);
                all[k + 3] = Math.max(all[k + 3], b[k + 3]);
            }
        }
        if (buried) all[4] = Math.max(all[4], 0);
        return all;
    }

    /** The room behind each lock. */
    private boolean locked(Link l) {
        return lock && (l.a == 0 || l.b == 0);
    }

    /** The middle of the first door behind the entrance, and the way out of the entrance through it: x, y, z, dx, dz. Null without one. */
    int[] first() {
        for (Link l : links) {
            if (l.a != 0 && l.b != 0) continue;
            Door o = l.a == 0 ? l.da : l.db;
            int[] c = rooms.getFirst().cell(o);
            int side = rooms.getFirst().side(o);
            return new int[]{c[0] * CELL + DX[side] * 7, floorY(0) + 2, c[1] * CELL + DZ[side] * 7, DX[side], DZ[side]};
        }
        return null;
    }

    /** The way into the room of the miniboss, which is always the last one. */
    private Link end() {
        return links.stream().filter(l -> l.b == rooms.size() - 1).findFirst().orElseThrow();
    }

    /** The middle of the gate before the miniboss: x, y, z. Null without one. */
    int[] gate() {
        if (text("gate").isEmpty()) return null;
        Put p = rooms.getLast();
        Door o = end().db;
        int[] c = p.cell(o);
        int side = p.side(o);
        return new int[]{c[0] * CELL + DX[side] * 7, floorY(c[2]) + 2, c[1] * CELL + DZ[side] * 7};
    }

    // ------------------------------------------------------------ the blocks

    static Raw read(InputStream file) throws IOException {
        DataInputStream in = new DataInputStream(new GZIPInputStream(file, 1 << 16));
        JsonObject head = JsonParser.parseString(new String(in.readNBytes(in.readInt()), StandardCharsets.UTF_8)).getAsJsonObject();
        JsonArray s = head.getAsJsonArray("size"), b = head.getAsJsonArray("base");
        int sx = s.get(0).getAsInt(), sy = s.get(1).getAsInt(), sz = s.get(2).getAsInt();
        byte[] all = in.readAllBytes();
        char[] cells = new char[sx * sy * sz];
        for (int i = 0; i < cells.length; i++) cells[i] = (char) (all[2 * i] & 255 | (all[2 * i + 1] & 255) << 8);
        List<String> palette = new ArrayList<>();
        head.getAsJsonArray("palette").forEach(e -> palette.add(e.getAsString()));
        List<Mark> marks = new ArrayList<>();
        for (JsonElement e : head.getAsJsonArray("marks")) {
            JsonArray p = e.getAsJsonObject().getAsJsonArray("p");
            marks.add(new Mark(0, e.getAsJsonObject().get("k").getAsString(), p.get(0).getAsInt(), p.get(1).getAsInt(), p.get(2).getAsInt()));
        }
        return new Raw(sx, sy, sz, b.get(0).getAsInt(), b.get(1).getAsInt(), b.get(2).getAsInt(), cells, List.copyOf(palette), marks);
    }

    private static final class Canvas {
        int x0, y0, z0, sx, sy, sz;
        char[] cells;
        final List<String> names = new ArrayList<>();
        final Map<String, Character> index = new HashMap<>();

        char id(String name) {
            return index.computeIfAbsent(name, k -> {
                names.add(k);
                return (char) names.size();
            });
        }

        int at(int x, int y, int z) {
            x -= x0;
            y -= y0;
            z -= z0;
            return x < 0 || y < 0 || z < 0 || x >= sx || y >= sy || z >= sz ? -1 : (y * sz + z) * sx + x;
        }

        void set(int x, int y, int z, char v) {
            int i = at(x, y, z);
            if (i >= 0) cells[i] = v;
        }

        String get(int x, int y, int z) {
            int i = at(x, y, z);
            return i < 0 || cells[i] == 0 ? "" : names.get(cells[i] - 1);
        }

        /** (ox, oy, oz) is where the corner of the turned box comes to lie. */
        void stamp(Raw r, int ox, int oy, int oz, int turn) {
            char[] map = new char[r.palette.size() + 1];
            for (int i = 0; i < r.palette.size(); i++) map[i + 1] = id(turn == 0 ? r.palette.get(i) : r.palette.get(i) + "\t" + turn);
            int i = 0;
            for (int y = 0; y < r.sy; y++) for (int z = 0; z < r.sz; z++) for (int x = 0; x < r.sx; x++, i++) {
                if (r.cells[i] == 0) continue;
                int[] p = turned(x, z, r.sx, r.sz, turn);
                set(ox + p[0], oy + y, oz + p[1], map[r.cells[i]]);
            }
        }
    }

    static int[] turned(int x, int z, int w, int d, int turn) {
        for (int i = 0; i < turn; i++) {
            int t = x;
            x = d - 1 - z;
            z = t;
            t = w;
            w = d;
            d = t;
        }
        return new int[]{x, z};
    }

    static String half(String id) {
        return id + "_dream";
    }

    private static boolean open(String name) {
        return name.isEmpty() || name.equals(AIR) || name.startsWith("minecraft:light[");
    }

    /** Free floor in a room where nobody drew a mark for its enemies: x, y, z from the base. */
    List<int[]> floor(Function<String, Raw> files, int room, int n) {
        Put p = rooms.get(room);
        Raw r = files.apply(p.room.id);
        List<int[]> all = new ArrayList<>();
        if (r == null) return all;
        int[] b = box(room);
        for (int x = 3; x < r.sx - 3; x++) for (int z = 3; z < r.sz - 3; z++) {
            int i = (r.sz + z) * r.sx + x, up = r.sx * r.sz;
            if (r.cells[i - up] == 0 || open(r.palette.get(r.cells[i - up] - 1)) || r.cells[i] != 0 && !open(r.palette.get(r.cells[i] - 1)) || r.cells[i + up] != 0 && !open(r.palette.get(r.cells[i + up] - 1))) continue;
            int[] q = turned(x, z, r.sx, r.sz, p.turn);
            all.add(new int[]{b[0] + q[0], b[1] + 1, b[2] + q[1]});
        }
        List<int[]> out = shuffled(all, new SplittableRandom(seed + room));
        return out.subList(0, Math.min(n, out.size()));
    }

    private int[] shift(Raw house) {
        Mark door = house.marks.stream().filter(m -> m.key.equals("door")).findFirst().orElse(new Mark(0, "door", house.sx / 2, 1, 0));
        return new int[]{-door.x, drop + 1 - door.y, 8 - door.z};
    }

    private Raw house(Function<String, Raw> files, boolean dream) {
        return buried ? null : file(files, text("outside"), dream);
    }

    private static Raw file(Function<String, Raw> files, String id, boolean dream) {
        if (id.isEmpty()) return null;
        Raw own = dream ? files.apply(half(id)) : null;
        return own != null ? own : files.apply(id);
    }

    /** Size and base alone. */
    Raw measure(Function<String, Raw> files) {
        int[] all = box();
        Raw house = house(files, false), top = file(files, text("roof"), false);
        if (top != null) all[4] += top.sy;
        Raw under = file(files, text("under"), false);
        if (under != null) {
            int wx = Math.max(0, under.sx / 2 - 7), wz = Math.max(0, under.sz / 2 - 7);
            all = new int[]{all[0] - wx, Math.min(all[1], drop - under.sy), all[2] - wz, all[3] + wx, all[4], all[5] + wz};
        }
        if (house != null) {
            int[] s = shift(house);
            all = new int[]{Math.min(all[0], s[0]), Math.min(all[1], s[1]), Math.min(all[2], s[2]), Math.max(all[3], s[0] + house.sx - 1), Math.max(all[4], s[1] + house.sy - 1), Math.max(all[5], s[2] + house.sz - 1)};
        }
        return new Raw(all[3] - all[0] + 1, all[4] - all[1] + 1, all[5] - all[2] + 1, -all[0], -all[1], -all[2], null, List.of(), List.of());
    }

    List<Mark> marks(Function<String, Raw> files, boolean dream) {
        List<Mark> out = new ArrayList<>();
        for (int i = 0; i < rooms.size(); i++) {
            Put p = rooms.get(i);
            Raw r = files.apply(dream ? half(p.room.id) : p.room.id);
            int[] b = box(i);
            if (r != null) for (Mark m : r.marks) {
                int[] q = turned(m.x, m.z, r.sx, r.sz, p.turn);
                out.add(new Mark(i, m.key, b[0] + q[0], b[1] + m.y, b[2] + q[1]));
            }
        }
        // The dream half has the marks of its own drawings only.
        Raw house = !dream ? house(files, false) : buried || text("outside").isEmpty() ? null : files.apply(half(text("outside")));
        if (house != null) for (Mark m : house.marks) if (!m.key.equals("door")) out.add(new Mark(-1, m.key, m.x + shift(house)[0], m.y + shift(house)[1], m.z + shift(house)[2]));
        return out;
    }

    /** All blocks and marks, measured from the base. files: a building by id, null when there is none. dream: the other half of a world with two. */
    Raw blocks(Function<String, Raw> files, boolean dream) {
        Raw size = measure(files), house = house(files, dream), top = file(files, text("roof"), dream);
        Canvas c = new Canvas();
        c.x0 = -size.bx;
        c.y0 = -size.by;
        c.z0 = -size.bz;
        c.sx = size.sx;
        c.sy = size.sy;
        c.sz = size.sz;
        c.cells = new char[c.sx * c.sy * c.sz];
        char air = c.id(AIR), wall = c.id(json.get("wall").getAsString());
        List<Mark> marks = marks(files, dream);
        if (house != null) c.stamp(house, shift(house)[0], shift(house)[1], shift(house)[2], 0);
        Raw under = file(files, text("under"), dream);
        if (under != null) for (Put p : rooms) if (p.floor == 0) for (int x = 0; x < p.w(); x++) for (int z = 0; z < p.d(); z++) c.stamp(under, (p.x + x) * CELL - under.sx / 2, drop - under.sy, (p.z + z) * CELL - under.sz / 2, 0);
        for (int[] h : hanging()) {
            int x = h[0] * CELL - 7, z = h[1] * CELL - 7;
            for (int a : new int[]{0, 1, 13, 14}) for (int b : new int[]{0, 1, 13, 14}) for (int y = floorY(h[2]) - 1; y >= Math.max(0, drop) && open(c.get(x + a, y, z + b)); y--) c.set(x + a, y, z + b, wall);
        }
        for (int i = 0; i < rooms.size(); i++) {
            Put p = rooms.get(i);
            Raw r = file(files, p.room.id, dream);
            int[] b = box(i);
            if (r != null) c.stamp(r, b[0], b[1], b[2], p.turn);
        }
        if (top != null) for (Map.Entry<Long, Integer> e : taken.entrySet()) {
            int x = (int) (e.getKey() >> 32) - 512, z = (int) (e.getKey() >> 16 & 0xffff) - 512, f = (int) (e.getKey() & 0xffff) - 512;
            // Not where another room hangs further up, a pointed roof would grow into it.
            boolean free = true;
            for (int g = f + 1; g < f + 8; g++) free &= !taken.containsKey(key(x, z, g));
            if (free) c.stamp(top, x * CELL - 7, floorY(f) + HIGH, z * CELL - 7, 0);
        }
        for (Link l : links) {
            cut(c, l.a, l.da, air);
            cut(c, l.b, l.db, air);
            if (locked(l)) gap(c, 0, l.a == 0 ? l.da : l.db, 0, c.id(LOCK));
        }
        if (out != null) cut(c, 0, out, air);
        Link end = end();
        if (!text("gate").isEmpty()) gap(c, end.b, end.db, 0, c.id(text("gate")));
        if (buried) shaft(c, air, wall);
        for (Mark m : marks) furnish(c, m);
        return new Raw(c.sx, c.sy, c.sz, -c.x0, -c.y0, -c.z0, c.cells, List.copyOf(c.names), marks);
    }

    String text(String key) {
        return json.has(key) && !json.get(key).isJsonNull() ? json.get(key).getAsString() : "";
    }

    /** The nine cells of a door, k blocks into the wall. */
    private void gap(Canvas c, int room, Door o, int k, char v) {
        Put p = rooms.get(room);
        int[] cell = p.cell(o);
        int side = p.side(o), x = cell[0] * CELL + DX[side] * (7 - k), z = cell[1] * CELL + DZ[side] * (7 - k), y = floorY(cell[2]);
        for (int w = -1; w <= 1; w++) for (int h = 1; h <= 3; h++) c.set(x + (DZ[side] != 0 ? w : 0), y + h, z + (DX[side] != 0 ? w : 0), v);
    }

    private void cut(Canvas c, int room, Door o, char air) {
        for (int k = 0; k < o.deep; k++) gap(c, room, o, k, air);
    }

    /** A round stair from the floor of the entrance up to the ground. */
    private void shaft(Canvas c, char air, char wall) {
        String slab = text("stairs");
        char low = slab.isEmpty() ? air : c.id(slab + "[type=bottom]"), high = slab.isEmpty() ? air : c.id(slab + "[type=top]"), light = c.id("minecraft:light[level=12]");
        for (int y = drop + 1; y <= top; y++) for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
            boolean in = Math.hypot(x, z) <= 2.3;
            if (in || y >= drop + HIGH - 1) c.set(x, y, z, in ? x == 0 && z == 0 && !slab.isEmpty() ? wall : y % 5 == 0 && z == 0 ? light : air : wall);
        }
        // Without steps somebody else brings the players down.
        if (!slab.isEmpty()) for (int k = 0; k <= 2 * (top - drop - 1) + 1; k++) for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            if (x == 0 && z == 0 || Math.hypot(x, z) > 2.3) continue;
            double off = Math.atan2(z, x) - k * Math.PI / 9;
            off = Math.abs(off - 2 * Math.PI * Math.rint(off / (2 * Math.PI)));
            if (off < Math.PI / 10) c.set(x, drop + 1 + Math.floorDiv(k, 2), z, k % 2 == 0 ? low : high);
        }
    }

    /** A chest where the author drew nothing, looking to where there is room. */
    private static void furnish(Canvas c, Mark m) {
        boolean chest = m.key.equals("chest") || m.key.startsWith("extra:");
        if (!chest && !m.key.equals("search") || !open(c.get(m.x, m.y, m.z))) return;
        int best = 2, most = -1;
        for (int s = 0; s < 4; s++) {
            int free = 0;
            while (free < 5 && open(c.get(m.x + DX[s] * (free + 1), m.y, m.z + DZ[s] * (free + 1)))) free++;
            if (free > most) {
                most = free;
                best = s;
            }
        }
        c.set(m.x, m.y, m.z, c.id(chest ? "minecraft:chest[facing=" + new String[]{"north", "east", "south", "west"}[best] + "]" : "minecraft:barrel[facing=up]"));
    }

    // ------------------------------------------------------------ without a game

    /** generated folder, world, dungeon, first seed, how many, output folder: writes each as JSON and blocks. tools/rooms.py walks through them. */
    public static void main(String[] a) throws IOException {
        Path gen = Path.of(a[0], "wk"), to = Path.of(a[5]);
        JsonObject world = JsonParser.parseString(Files.readString(gen.resolve(a[1] + ".json"))).getAsJsonObject();
        JsonObject json = null;
        for (JsonElement e : world.getAsJsonArray("dungeons")) if (e.getAsJsonObject().get("id").getAsString().equals(a[2])) json = e.getAsJsonObject();
        List<JsonObject> builds = new ArrayList<>();
        world.getAsJsonArray("builds").forEach(e -> builds.add(e.getAsJsonObject()));
        List<Room> pool = read(builds, a[2]);
        Map<String, Raw> files = new HashMap<>();
        Function<String, Raw> file = id -> files.computeIfAbsent(id, k -> {
            Path p = gen.resolve("builds/" + k.replace(':', '/') + ".wkb");
            try (InputStream in = Files.exists(p) ? Files.newInputStream(p) : null) {
                return in == null ? null : read(in);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
        for (int s = Integer.parseInt(a[3]), end = s + Integer.parseInt(a[4]); s < end; s++) {
            long start = System.nanoTime();
            Assembly d = make(json, pool, true, s);
            if (d == null) {
                System.out.println(s + " NOTHING FITS");
                continue;
            }
            long mid = System.nanoTime();
            Raw r = d.blocks(file, false);
            long done = System.nanoTime();
            Assembly back = load(json, pool, true, s, d.save());
            if (back == null || !Arrays.equals(back.blocks(file, false).cells, r.cells)) System.out.println(s + " NOTHING FITS after saving");
            try (DataOutputStream o = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(to.resolve(s + ".raw"))))) {
                JsonObject head = new JsonObject();
                JsonArray size = new JsonArray(), base = new JsonArray(), names = new JsonArray(), marks = new JsonArray(), rooms = new JsonArray();
                for (int v : new int[]{r.sx, r.sy, r.sz}) size.add(v);
                for (int v : new int[]{r.bx, r.by, r.bz}) base.add(v);
                r.palette.forEach(names::add);
                for (Mark m : r.marks) marks.add(m.key + " " + (m.x + r.bx) + " " + (m.y + r.by) + " " + (m.z + r.bz) + " " + m.room);
                int[] far = d.steps();
                for (int i = 0; i < d.rooms.size(); i++) {
                    int[] b = d.box(i);
                    Put p = d.rooms.get(i);
                    rooms.add(p.room.id + " " + p.room.kind + " " + (b[0] + r.bx) + " " + (b[1] + r.by) + " " + (b[2] + r.bz) + " " + (b[3] + r.bx) + " " + (b[4] + r.by) + " " + (b[5] + r.bz) + " " + far[i]);
                }
                head.add("size", size);
                head.add("base", base);
                head.add("palette", names);
                head.add("marks", marks);
                head.add("rooms", rooms);
                byte[] text = head.toString().getBytes(StandardCharsets.UTF_8);
                o.writeInt(text.length);
                o.write(text);
                for (char v : r.cells) o.writeShort(Short.reverseBytes((short) v));
            }
            System.out.println(s + " " + d.rooms.size() + " rooms " + r.sx + "x" + r.sy + "x" + r.sz + " plan " + (mid - start) / 1000 + " us blocks " + (done - mid) / 1000 + " us");
        }
    }
}
