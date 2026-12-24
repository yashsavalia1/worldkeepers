package dev.worldkeepers.world;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.world.WorldSystem.Site;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntSupplier;

/** Everything one dimension remembers about its buildings. Sites are fixed on first load; worker threads only read. */
final class Plan extends SavedData {
    /** mirror is the building that stands at the same spot in the mirrored half, or null. */
    record Place(Site site, Build build, Build mirror, Pad pad) {}

    /** A later layer of a site: a building laid over it ("put") or a list of exchanged blocks ("swap"). */
    record Step(int seq, String kind, String arg) {}

    /** A mark of a small or repeated building, noted when its chunk was made. */
    record Loose(String key, String build, Rotation rotation) {}

    private record Repeat(JsonObject json, Build build, Build mirror, int size, double chance, Set<String> zones) {}

    private static final Map<ResourceKey<Level>, Plan> LIVE = new ConcurrentHashMap<>();
    private static final Factory<Plan> FACTORY = new Factory<>(Plan::new, Plan::read, null);

    ServerLevel level;
    String ns;
    Land land;
    ChunkGenerator generator;
    /** The Overworld, or anything else that is not made by our own generator. */
    boolean wild;
    /** Test worlds: sites are known, but nothing is built and nobody arrives. */
    boolean flat;
    List<Place> places = List.of();
    BlockPos hub = BlockPos.ZERO;
    private List<Repeat> repeats = List.of();
    private volatile Roads roads;
    /** Null in test worlds until a test asks for it. */
    volatile Spread spread;
    private final Map<Long, Optional<Place>> cells = new ConcurrentHashMap<>();
    final Map<Long, List<Place>> byChunk = new ConcurrentHashMap<>();

    private final Map<String, int[]> spots = new LinkedHashMap<>();
    private volatile List<int[]> ways = List.of();
    final Set<String> done = new HashSet<>();
    final Set<String> on = new HashSet<>();
    /** Repairs of buildings this world has or never needed: "site|build#state", "*" for the small places in the wild. */
    final Set<String> mended = new HashSet<>();
    /** Set when a small place in the wild has repairs this world did not get when it was made, and the chunks where they are done or not needed. */
    boolean worn;
    final LongOpenHashSet looked = new LongOpenHashSet();
    final LongOpenHashSet placed = new LongOpenHashSet();
    final Map<String, List<Step>> logs = new LinkedHashMap<>();
    final Map<String, Long2IntOpenHashMap> applied = new HashMap<>();
    final Map<BlockPos, Loose> loose = new ConcurrentHashMap<>();
    /** Dungeons and small places of which this world has at least one chunk, as they were built. */
    final Map<String, String> fixed = new ConcurrentHashMap<>();

    static Plan of(Level level) {
        return LIVE.get(level.dimension());
    }

    static Collection<Plan> all() {
        return LIVE.values();
    }

    static void forget() {
        LIVE.clear();
    }

    static Plan load(ServerLevel level) {
        String ns = Worldkeepers.ns(level);
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        boolean own = generator instanceof WorldGen;
        if (!own && level.dimension() != Level.OVERWORLD) return null;
        Plan p = level.getDataStorage().computeIfAbsent(FACTORY, "worldkeepers_plan");
        p.level = level;
        p.ns = ns;
        p.generator = generator;
        p.wild = !own;
        p.flat = generator instanceof FlatLevelSource;
        long start = System.nanoTime();
        p.lay();
        if (own) ((WorldGen) generator).plan = p;
        LIVE.put(level.dimension(), p);
        Spread.warm(level, p.hub);
        Travel.forget();
        Worldkeepers.LOG.info("{}: {} sites in {} ms", ns, p.places.size(), (System.nanoTime() - start) / 1000000);
        return p;
    }

    private void lay() {
        List<JsonObject> entries = new ArrayList<>();
        List<JsonObject> again = new ArrayList<>();
        for (String n : wild ? List.of("firstmark", "links", Worldkeepers.ID) : List.of(ns)) {
            entries.addAll(Layout.entries(n));
            again.addAll(Content.objects(Content.file(n), "repeats"));
        }
        Map<String, Site> known = new LinkedHashMap<>();
        BlockPos hub = BlockPos.ZERO;
        for (JsonObject e : entries) {
            int[] s = spots.get(Content.str(e, "id", ""));
            if (s != null) known.put(Content.str(e, "id", ""), Layout.site(e, new BlockPos(s[0], s[1], s[2]), Rotation.values()[s[3]]));
        }
        if (wild) {
            Wild w = new Wild(level);
            land = w;
            for (JsonObject e : entries) {
                if (!Content.str(e, "build", "").equals(Content.str(Content.world("firstmark"), "arrival", ""))) continue;
                Site s = known.get(Content.str(e, "id", ""));
                hub = s != null ? s.center() : flat ? BlockPos.ZERO : w.hub(Build.get(Content.str(e, "build", "")).radius());
                break;
            }
            w.center(hub);
        } else {
            land = ((WorldGen) generator).terrain();
        }
        this.hub = hub;
        Map<String, Site> all = Layout.lay(entries, land, hub, known);
        List<Place> out = new ArrayList<>();
        for (JsonObject e : entries) {
            Site s = all.get(Content.str(e, "id", ""));
            out.add(new Place(s, Build.get(Content.str(e, "build", "")), Build.get(Content.str(e, "mirror", "")), Layout.pad(s, land)));
            spots.put(s.id(), new int[]{s.center().getX(), s.center().getY(), s.center().getZ(), s.rotation().ordinal()});
        }
        setDirty();
        places = List.copyOf(out);
        if (land instanceof Terrain t) t.plan(this);
        spread = new Spread(this, land);
        // The Overworld asks for them at once, the others when somebody first goes there.
        if (wild && !flat) new Thread(this::roads, "worldkeepers-roads").start();
        List<Repeat> r = new ArrayList<>();
        for (JsonObject e : again) {
            Build b = Build.get(Content.str(e, "build", ""));
            if (b == null) continue;
            int size = Math.max(Content.integer(e, "every", 14) * 16, 2 * b.radius() + 32);
            r.add(new Repeat(e, b, Build.get(Content.str(e, "mirror", "")), size, Content.num(e, "chance", .6), e.has("zones") && e.get("zones").isJsonArray() ? new HashSet<>(Content.strings(e, "zones")) : null));
        }
        repeats = List.copyOf(r);
        if (!flat) repairs(known.keySet());
    }

    /** Buildings that were repaired since this world was made get another layer. old: the sites this world had before today. */
    void repairs(Set<String> old) {
        for (Place p : places) {
            String site = p.site.id();
            boolean late = old.contains(site);
            repair(site, "", p.build, late);
            repair(site, "~", p.mirror, late);
            for (Step s : List.copyOf(logs.getOrDefault(site, List.of()))) if (s.kind.equals("put")) repair(site, "", Build.get(s.arg), late);
        }
        for (Repeat r : repeats) for (Build b : new Build[]{r.build, r.mirror}) if (b != null) {
            String now = "#" + Mend.hash(b.id);
            applied.keySet().removeIf(k -> k.startsWith(b.id + "#") && !k.startsWith(b.id + now + "@"));
            if (now.length() < 2) continue;
            if (old.isEmpty()) mended.add("*|" + b.id + now);
            worn |= !mended.contains("*|" + b.id + now);
        }
    }

    private void repair(String site, String half, Build b, boolean late) {
        if (b == null) return;
        String hash = Mend.hash(b.id), name = half + b.id + "#";
        mended.removeIf(m -> m.startsWith(site + "|" + name) && !m.equals(site + "|" + name + hash));
        List<Step> log = logs.get(site);
        if (log != null && log.removeIf(s -> s.kind.equals("mend") && s.arg.startsWith(name) && !s.arg.equals(name + hash)) && log.isEmpty()) logs.remove(site);
        if (hash.isEmpty() || !mended.add(site + "|" + name + hash) || !late) return;
        Mend m = Mend.get(b.id);
        if (m == null) return;
        BlockPos c = place(site).site.center().east(half.isEmpty() ? 0 : ((Terrain) land).mirror);
        Rotation r = place(site).site.rotation();
        // Whatever a mark brought into the world stays where it is.
        for (Map.Entry<String, BlockPos[]> e : m.moved) if (done.contains(e.getKey() + "@" + c.offset(Build.turn(e.getValue()[0].getX(), e.getValue()[0].getY(), e.getValue()[0].getZ(), r)).asLong())) done.add(e.getKey() + "@" + c.offset(Build.turn(e.getValue()[1].getX(), e.getValue()[1].getY(), e.getValue()[1].getZ(), r)).asLong());
        add(site, "mend", name + hash);
    }

    Roads roads() {
        Roads r = roads;
        if (r != null) return r;
        synchronized (logs) {
            if (roads != null) return roads;
            if (flat || !land.roads()) return roads = Roads.NONE;
            long start = System.nanoTime();
            boolean paved = WorldSystem.PAVERS.containsKey(ns);
            try {
                r = ways.isEmpty() ? new Roads(land, places, wild, paved) : new Roads(land, places, ways, paved);
            } catch (RuntimeException e) {
                Worldkeepers.LOG.error("{} has no roads", ns, e);
                return roads = Roads.NONE;
            }
            if (ways.isEmpty()) {
                ways = List.copyOf(r.saved);
                setDirty();
            }
            Worldkeepers.LOG.info("{}: {} blocks of road in {} ms", ns, r.length, (System.nanoTime() - start) / 1000000);
            return roads = r;
        }
    }

    /** Set when a building has changed, for those who see it from far away. */
    boolean redraw;
    private final Map<BlockPos, WorldSystem.Far> far = new LinkedHashMap<>();

    /** The middle of the piece of land that is drawn for somebody standing here. */
    BlockPos middle(BlockPos at) {
        int half = land instanceof Terrain t && t.mirrored(at.getX()) ? t.mirror : 0;
        if (land.limit() < 1500) return new BlockPos(half, 0, 0);
        return new BlockPos(Math.round((at.getX() - half) / 512f) * 512 + half, 0, Math.round(at.getZ() / 512f) * 512);
    }

    /** The land as one sees it from far away. Takes a second or two. */
    synchronized WorldSystem.Far far(BlockPos middle) {
        if (land instanceof Terrain t && (t.kind.equals("cavern") || t.kind.equals("void"))) return null;
        WorldSystem.Far known = far.get(middle);
        if (known != null) return known;
        long start = System.nanoTime();
        int step = WorldSystem.Far.STEP, reach = (int) Math.min(1200, land.limit() + 60) / step * step, n = 2 * reach / step + 1, x0 = middle.getX() - reach, z0 = middle.getZ() - reach;
        List<Pad> pads = pads(places);
        Roads.Near around = new Roads.Near(pads, List.of());
        short[] y = new short[n * n];
        byte[] zone = new byte[n * n];
        List<String> biomes = new ArrayList<>();
        for (int i = 0; i < n; i++) for (int k = 0; k < n; k++) {
            int x = x0 + i * step, z = z0 + k * step, o = i * n + k;
            if (land instanceof Terrain t) {
                Terrain.Column c = t.plain(x, z, around);
                boolean wet = t.wet(c);
                y[o] = (short) (c.ground == Land.NONE ? 0 : wet ? t.fluidLevel : c.ground);
                zone[o] = (byte) (c.ground == Land.NONE ? -1 : (c.zone & 63) + (wet ? 64 : 0));
            } else if (land instanceof Wild w) {
                double g = Terrain.level(pads, x, z, w.about(x, z));
                String biome = w.biome(x, z);
                int at = biomes.indexOf(biome);
                if (at < 0) {
                    at = Math.min(63, biomes.size());
                    if (at == biomes.size()) biomes.add(biome);
                }
                boolean wet = g < w.wet();
                y[o] = (short) (wet ? w.wet() : g);
                zone[o] = (byte) (at + (wet ? 64 : 0));
            }
        }
        if (far.size() > 11) far.remove(far.keySet().iterator().next());
        WorldSystem.Far f = new WorldSystem.Far(ns, biomes, x0, z0, n, y, zone);
        far.put(middle, f);
        Worldkeepers.LOG.info("{}: far land in {} ms", ns, (System.nanoTime() - start) / 1000000);
        return f;
    }

    /** The one copy of a repeated building in a cell of its grid, or null. Same answer on every thread. */
    private Place repeat(int i, int cx, int cz) {
        long key = Rnd.mix((long) cx << 32 ^ cz & 0xffffffffL) + i;
        Optional<Place> hit = cells.get(key);
        if (hit != null) return hit.orElse(null);
        Place p = find(i, cx, cz);
        if (cells.size() > 20000) cells.clear();
        cells.put(key, Optional.ofNullable(p));
        return p;
    }

    private Place find(int i, int cx, int cz) {
        Repeat r = repeats.get(i);
        long h = Rnd.hash(land.seed(), cx, cz, 900 + i);
        if (Rnd.unit(h) > r.chance) return null;
        int margin = r.build.radius() + 4, free = Math.max(1, r.size - 2 * margin);
        int x = cx * r.size + margin + (int) (Rnd.unit(Rnd.mix(h + 1)) * free), z = cz * r.size + margin + (int) (Rnd.unit(Rnd.mix(h + 2)) * free);
        if (Math.hypot(x, z) > land.limit() - margin && !wild) return null;
        Rotation rot = Rotation.values()[(int) (Rnd.mix(h + 3) & 3)];
        BoundingBox box = r.build.box(new BlockPos(x, 0, z), rot);
        for (Place p : places) if (p.pad != null && Layout.gap(p.site.box(), box) < 14) return null;
        if (Layout.grounded(r.json) && roads().near(x, z, Math.max(r.build.sx, r.build.sz) / 2. + 6)) return null;
        if (spread.near(box.minX() - 8, box.minZ() - 8, box.maxX() + 8, box.maxZ() + 8).stream().anyMatch(p -> (p.pad() != null || !Layout.grounded(r.json)) && Layout.gap(p.site.box(), box) < 8)) return null;
        for (int j = 0; j < i; j++) for (Place p : around(j, box.minX() - 8, box.minZ() - 8, box.maxX() + 8, box.maxZ() + 8)) if (Layout.gap(p.site.box(), box) < 8) return null;
        if (Layout.grounded(r.json)) {
            int g = land.ground(x, z);
            if (g == Land.NONE || g < land.wet() || land.trouble(x, z, Math.min(40, margin / 2)) > 10) return null;
        }
        int y = Layout.height(r.json, land, x, z, margin / 2);
        if (r.zones != null) {
            JsonObject zone = land.zone(x, y, z);
            if (zone == null || !r.zones.contains(Content.str(zone, "id", ""))) return null;
        }
        JsonObject json = r.json.deepCopy();
        if (!json.has("id")) json.addProperty("id", r.build.id);
        if (!json.has("pad")) json.addProperty("pad", 5);
        Site site = Layout.site(json, new BlockPos(x, y, z), rot);
        return new Place(site, r.build, r.mirror, Layout.pad(site, land));
    }

    private List<Place> around(int i, int x0, int z0, int x1, int z1) {
        List<Place> out = new ArrayList<>();
        Repeat r = repeats.get(i);
        for (int cx = Math.floorDiv(x0 - 48, r.size); cx <= Math.floorDiv(x1 + 48, r.size); cx++) for (int cz = Math.floorDiv(z0 - 48, r.size); cz <= Math.floorDiv(z1 + 48, r.size); cz++) {
            Place p = repeat(i, cx, cz);
            if (p != null && touches(p, x0, z0, x1, z1)) out.add(p);
        }
        return out;
    }

    static boolean touches(Place p, int x0, int z0, int x1, int z1) {
        BoundingBox b = p.site.box();
        return p.pad != null && p.pad.touches(x0, z0, x1, z1) || b.minX() <= x1 && b.maxX() >= x0 && b.minZ() <= z1 && b.maxZ() >= z0;
    }

    /** Every building whose blocks or level ground reach into this area. Coordinates of the normal half. */
    List<Place> near(int x0, int z0, int x1, int z1) {
        List<Place> out = new ArrayList<>();
        for (Place p : places) if (touches(p, x0, z0, x1, z1)) out.add(p);
        for (int i = 0; i < repeats.size(); i++) out.addAll(around(i, x0, z0, x1, z1));
        if (!flat) out.addAll(spread.near(x0, z0, x1, z1));
        return out;
    }

    List<Place> chunk(int cx, int cz) {
        long key = ChunkPos.asLong(cx, cz);
        List<Place> hit = byChunk.get(key);
        if (hit != null) return hit;
        if (byChunk.size() > 4096) byChunk.clear();
        hit = List.copyOf(near(cx << 4, cz << 4, (cx << 4) + 15, (cz << 4) + 15));
        byChunk.put(key, hit);
        return hit;
    }

    /** True in the box, widened by margin, of a site, a repeated building or its mirror. */
    boolean inside(BlockPos p, int margin) {
        int off = land instanceof Terrain t && t.mirrored(p.getX()) ? t.mirror : 0, x = p.getX() - off;
        BlockPos at = new BlockPos(x, p.getY(), p.getZ());
        for (Place q : places) if (q.site.box().inflatedBy(margin).isInside(at)) return true;
        for (Place q : chunk(x >> 4, p.getZ() >> 4)) if (q.site.box().inflatedBy(margin).isInside(at)) return true;
        return false;
    }

    List<List<Vec3>> lines() {
        return ways.stream().map(w -> {
            List<Vec3> line = new ArrayList<>();
            for (int i = 0; i < w.length; i += 4) line.add(new Vec3(w[i] / 16., Math.floor(w[i + 1] / 16.) + 1, w[i + 2] / 16.));
            return line;
        }).toList();
    }

    static List<Pad> pads(List<Place> near) {
        return near.stream().map(Place::pad).filter(Objects::nonNull).toList();
    }

    /** True where the Overworld's own trees, lakes and ruins have to stay away: on buildings, on roads, and where the ground will still move. */
    boolean guarded(BlockPos p, IntSupplier ground) {
        int x = p.getX(), z = p.getZ();
        for (Place q : chunk(x >> 4, z >> 4)) {
            if (q.pad == null || p.getY() <= q.pad.y - 24) continue;
            double d = q.pad.distance(x, z);
            if (d >= q.pad.blend) continue;
            if (d < 3 || Math.abs(Terrain.level(List.of(q.pad), x, z, ground.getAsInt()) - ground.getAsInt()) > 1.4) return true;
        }
        Roads.Hit h = Roads.hit(roads().chunk(x >> 4, z >> 4), x, z);
        return h != null && Math.abs(p.getY() - h.y()) < 12 && (h.d() < Roads.HALF + 2 || !h.bridge() && Math.abs(h.y() - ground.getAsInt()) * Terrain.road(h.d()) > 1.4);
    }

    Place place(String siteId) {
        for (Place p : places) if (p.site.id().equals(siteId)) return p;
        return null;
    }

    static BlockPos at(Site s, Build.Mark m) {
        return s.center().offset(Build.turn(m.at().getX(), m.at().getY(), m.at().getZ(), s.rotation()));
    }

    /** The building of a site as it is today: the last one of the same size that was laid over it, else the first. */
    private Build now(Place p) {
        Build b = p.build;
        for (Step s : logs.getOrDefault(p.site.id(), List.of())) {
            Build put = s.kind.equals("put") ? Build.get(s.arg) : null;
            if (put != null && put.sx == b.sx && put.sy == b.sy && put.sz == b.sz) b = put;
        }
        return b;
    }

    /** Where players arrive: the spawn mark, best one of the building in the middle. Null when there is none. */
    BlockPos spawn() {
        BlockPos any = null;
        for (Place p : places) for (Build.Mark m : now(p).marks) {
            if (!m.key().equals("spawn")) continue;
            if (Layout.arrival(p.site)) return at(p.site, m);
            if (any == null) any = at(p.site, m);
        }
        return any;
    }

    // ------------------------------------------------------------ layers

    void add(String site, String kind, String arg) {
        List<Step> log = logs.computeIfAbsent(site, k -> new ArrayList<>());
        int seq = log.stream().mapToInt(Step::seq).max().orElse(0) + 1;
        log.removeIf(s -> s.kind.equals(kind) && s.arg.equals(arg));
        log.add(new Step(seq, kind, arg));
        if (kind.equals("put") && !Mend.hash(arg).isEmpty()) mended.add(site + "|" + arg + "#" + Mend.hash(arg));
        redraw = true;
        setDirty();
    }

    int applied(String site, long chunk) {
        Long2IntOpenHashMap m = applied.get(site);
        return m == null ? 0 : m.get(chunk);
    }

    void applied(String site, long chunk, int seq) {
        applied.computeIfAbsent(site, k -> new Long2IntOpenHashMap()).put(chunk, seq);
        setDirty();
    }

    // ------------------------------------------------------------ saving

    static Plan read(CompoundTag tag, HolderLookup.Provider lookup) {
        Plan p = new Plan();
        CompoundTag spots = tag.getCompound("sites");
        for (String id : spots.getAllKeys()) p.spots.put(id, spots.getIntArray(id));
        for (Tag t : tag.getList("done", Tag.TAG_STRING)) p.done.add(t.getAsString());
        for (Tag t : tag.getList("on", Tag.TAG_STRING)) p.on.add(t.getAsString());
        for (Tag t : tag.getList("mended", Tag.TAG_STRING)) p.mended.add(t.getAsString());
        for (long l : tag.getLongArray("placed")) p.placed.add(l);
        p.ways = tag.getList("roads", Tag.TAG_INT_ARRAY).stream().map(t -> ((IntArrayTag) t).getAsIntArray()).toList();
        CompoundTag logs = tag.getCompound("logs");
        for (String id : logs.getAllKeys()) {
            List<Step> log = new ArrayList<>();
            for (Tag t : logs.getList(id, Tag.TAG_COMPOUND)) log.add(new Step(((CompoundTag) t).getInt("n"), ((CompoundTag) t).getString("k"), ((CompoundTag) t).getString("a")));
            p.logs.put(id, log);
        }
        CompoundTag applied = tag.getCompound("applied");
        for (String id : applied.getAllKeys()) {
            CompoundTag c = applied.getCompound(id);
            p.applied.put(id, new Long2IntOpenHashMap(c.getLongArray("c"), c.getIntArray("n")));
        }
        CompoundTag fixed = tag.getCompound("spread");
        for (String k : fixed.getAllKeys()) p.fixed.put(k, fixed.getString(k));
        for (Tag t : tag.getList("loose", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            p.loose.put(BlockPos.of(c.getLong("p")), new Loose(c.getString("k"), c.getString("b"), Rotation.values()[c.getByte("r")]));
        }
        return p;
    }

    private static ListTag strings(Set<String> set) {
        ListTag out = new ListTag();
        set.forEach(s -> out.add(StringTag.valueOf(s)));
        return out;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        CompoundTag sites = new CompoundTag(), steps = new CompoundTag(), chunks = new CompoundTag();
        spots.forEach(sites::putIntArray);
        logs.forEach((id, log) -> {
            ListTag l = new ListTag();
            for (Step s : log) {
                CompoundTag c = new CompoundTag();
                c.putInt("n", s.seq);
                c.putString("k", s.kind);
                c.putString("a", s.arg);
                l.add(c);
            }
            steps.put(id, l);
        });
        applied.forEach((id, m) -> {
            CompoundTag c = new CompoundTag();
            c.putLongArray("c", m.keySet().toLongArray());
            c.putIntArray("n", m.values().toIntArray());
            chunks.put(id, c);
        });
        ListTag marks = new ListTag();
        loose.forEach((at, m) -> {
            CompoundTag c = new CompoundTag();
            c.putLong("p", at.asLong());
            c.putString("k", m.key);
            c.putString("b", m.build);
            c.putByte("r", (byte) m.rotation.ordinal());
            marks.add(c);
        });
        ListTag roads = new ListTag();
        ways.forEach(w -> roads.add(new IntArrayTag(w)));
        tag.put("roads", roads);
        tag.put("sites", sites);
        tag.put("done", strings(done));
        tag.put("on", strings(on));
        tag.put("mended", strings(mended));
        tag.putLongArray("placed", placed.toLongArray());
        tag.put("logs", steps);
        tag.put("applied", chunks);
        tag.put("loose", marks);
        CompoundTag spread = new CompoundTag();
        fixed.forEach(spread::putString);
        tag.put("spread", spread);
        return tag;
    }
}
