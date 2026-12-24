package dev.worldkeepers.world;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.world.WorldSystem.Site;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.*;

/** Decides where the landmarks of a world stand. Depends on nothing but its arguments. */
final class Layout {
    private Layout() {}

    /** The sites of a world as content lists them, with the arrival building at the centre. */
    static List<JsonObject> entries(String ns) {
        List<JsonObject> out = Content.objects(Content.file(ns), "sites");
        JsonObject world = Content.world(ns);
        String arrival = Content.str(world, "arrival", "");
        if (!arrival.isEmpty() && Build.get(arrival) != null && out.stream().noneMatch(s -> Content.str(s, "build", "").equals(arrival))) {
            JsonObject o = new JsonObject();
            o.addProperty("id", arrival);
            o.addProperty("build", arrival);
            o.addProperty("name", Content.str(world, "name", ns));
            o.addProperty("dist", 0);
            o.addProperty("y", "surface");
            o.addProperty("pad", 12);
            o.addProperty("icon", "home");
            o.addProperty("safe", true);
            o.addProperty("known", true);
            out.addFirst(o);
        }
        out.removeIf(s -> {
            boolean missing = Build.get(Content.str(s, "build", "")) == null;
            if (missing) Worldkeepers.LOG.error("Site {} has no building", s.get("id"));
            return missing;
        });
        return out;
    }

    static Site site(JsonObject json, BlockPos at, Rotation r) {
        String id = Content.str(json, "id", "");
        return new Site(id, id.substring(0, Math.max(0, id.indexOf(':'))), json, at, r, Build.get(Content.str(json, "build", "")).box(at, r));
    }

    static int gap(BoundingBox a, BoundingBox b) {
        return Math.max(Math.max(a.minX() - b.maxX(), b.minX() - a.maxX()), Math.max(a.minZ() - b.maxZ(), b.minZ() - a.maxZ()));
    }

    /** Sites already in {@code fixed} stay where they are. */
    static Map<String, Site> lay(List<JsonObject> entries, Land land, BlockPos hub, Map<String, Site> fixed) {
        Map<String, Site> out = new LinkedHashMap<>(fixed);
        List<JsonObject> order = new ArrayList<>(entries);
        order.sort(Comparator.<JsonObject>comparingInt(e -> e.has("at") ? -1 : Content.num(e, "dist", 0) == 0 ? 0 : e.has("bearing") && !e.get("bearing").isJsonNull() ? 1 : 2)
                .thenComparingInt(e -> -Build.get(Content.str(e, "build", "")).radius()));
        // Fixed places are measured from the arrival building, height included.
        JsonObject first = order.stream().filter(e -> !e.has("at") && Content.num(e, "dist", 0) == 0).findFirst().orElse(null);
        if (first != null && order.remove(first)) order.addFirst(first);
        for (JsonObject e : order) {
            String id = Content.str(e, "id", "");
            if (out.containsKey(id)) continue;
            if (e.has("at")) {
                JsonArray off = Content.list(e, "at");
                int x = hub.getX() + off.get(0).getAsInt(), z = hub.getZ() + off.get(1).getAsInt();
                Site home = first == null ? null : out.get(Content.str(first, "id", ""));
                int y = home == null || !grounded(e) && !e.has("rise") ? height(e, land, x, z, 0) : home.center().getY() + Content.integer(e, "rise", 0);
                out.put(id, site(e, new BlockPos(x, y, z), Rotation.NONE));
                continue;
            }
            Build build = Build.get(Content.str(e, "build", ""));
            double dist = Content.num(e, "dist", 0), bearing = Content.num(e, "bearing", -1);
            boolean ground = grounded(e);
            SplittableRandom rnd = new SplittableRandom(Rnd.mix(land.seed() ^ id.hashCode() * 7919L));
            Site best = null;
            double least = Double.MAX_VALUE;
            for (int k = 0, looks = 0; k < 300 && looks < 45; k++) {
                double grow = 1 + k / 25.;
                double d = dist == 0 ? 0 : Math.min(1000, dist + (rnd.nextDouble() - .5) * Math.min(dist * .08, 40) * grow);
                double deg = Math.toRadians(bearing < 0 ? rnd.nextDouble() * 360 : bearing + (rnd.nextDouble() - .5) * 8 * Math.min(6, grow));
                int x = hub.getX() + (int) Math.round(Math.sin(deg) * d), z = hub.getZ() - (int) Math.round(Math.cos(deg) * d);
                Rotation r = d == 0 ? Rotation.NONE : build.facing(hub.getX() - x, hub.getZ() - z);
                BoundingBox box = build.box(new BlockPos(x, 0, z), r);
                double bad = crowd(e, build, land, x, z, box, out.values());
                if (bad >= least) continue;
                if (ground && d > 0) {
                    bad += land.trouble(x, z, Math.min(70, Math.max(box.getXSpan(), box.getZSpan()) / 2));
                    looks++;
                }
                if (bad < least) {
                    least = bad;
                    best = site(e, new BlockPos(x, 0, z), r);
                }
                if (d == 0 || least < 1 + looks * .25) break;
            }
            if (least >= 1000) {
                Site free = nearest(e, build, hub, best.center(), out.values(), land);
                if (free != null) best = free;
                else Worldkeepers.LOG.warn("Site {} stands too close to another", id);
            }
            BlockPos at = best.center().atY(height(e, land, best.center().getX(), best.center().getZ(), Math.min(40, build.radius() / 2)));
            out.put(id, site(e, at, best.rotation()));
        }
        return out;
    }

    /** 0 where there is room, else 1000 and more for every neighbour that stands too close. */
    private static double crowd(JsonObject e, Build build, Land land, int x, int z, BoundingBox box, Collection<Site> others) {
        double bad = 0;
        for (Site s : others) {
            int need = 12 + (Content.integer(e, "pad", 10) + Content.integer(s.json(), "pad", 10)) / 2, gap = gap(box, s.box());
            if (gap < need && (grounded(e) && grounded(s.json()) || !stacked(e, build, land, x, z, s.box()))) bad += 1000 + 10 * (need - gap);
        }
        return bad;
    }

    /** The free place closest to the wanted one, however far around it takes. */
    private static Site nearest(JsonObject e, Build build, BlockPos hub, BlockPos wanted, Collection<Site> others, Land land) {
        for (int far = 16; far < 1600; far += 16) for (int i = 0, n = Math.max(8, far / 6); i < n; i++) {
            int x = wanted.getX() + (int) (Math.cos(i * Math.PI * 2 / n) * far), z = wanted.getZ() + (int) (Math.sin(i * Math.PI * 2 / n) * far);
            if (Math.hypot(x - hub.getX(), z - hub.getZ()) > 1000) continue;
            Rotation r = build.facing(hub.getX() - x, hub.getZ() - z);
            if (crowd(e, build, land, x, z, build.box(new BlockPos(x, 0, z), r), others) == 0) return site(e, new BlockPos(x, 0, z), r);
        }
        return null;
    }

    /** Rooms far below or above may share a place on the map. */
    private static boolean stacked(JsonObject e, Build b, Land land, int x, int z, BoundingBox other) {
        int y = grounded(e) ? land.ground(x, z) : height(e, land, x, z, 0), low = (y == Land.NONE ? land.level() : y) - b.by;
        return low > other.maxY() + 12 || low + b.sy < other.minY() - 12;
    }

    static boolean arrival(Site s) {
        String build = Content.str(s.json(), "build", "");
        return build.equals(Content.str(Content.world(s.ns()), "arrival", "?"));
    }

    static boolean grounded(JsonObject e) {
        JsonElement y = e.get("y");
        return y == null || y.isJsonNull() || y.getAsJsonPrimitive().isString() && !y.getAsString().equals("roof");
    }

    static int height(JsonObject e, Land land, int x, int z, int radius) {
        if (!grounded(e)) {
            if (e.getAsJsonPrimitive("y").isNumber()) return e.get("y").getAsInt();
            int roof = land.roof(x, z);
            return roof == Land.NONE ? land.level() : roof;
        }
        int[] h = {land.ground(x, z), land.ground(x + radius, z), land.ground(x - radius, z), land.ground(x, z + radius), land.ground(x, z - radius)};
        h = Arrays.stream(h).filter(v -> v != Land.NONE).sorted().toArray();
        int y = h.length == 0 ? land.level() : h[h.length / 2];
        return land.wet() == Land.NONE ? y : Math.max(y, land.wet() + 1);
    }

    private static volatile Map<String, List<String>> later;

    /** The building of a site, its mirror and all that the story may lay over it. */
    private static List<Build> stands(Site s) {
        if (later == null) {
            Map<String, List<String>> all = new HashMap<>();
            for (String ns : Content.namespaces()) for (JsonObject c : Content.objects(Content.file(ns), "changes")) for (JsonObject o : Content.objects(c, "ops")) {
                if (Content.str(o, "op", "").equals("put")) all.computeIfAbsent(Content.str(o, "site", ""), k -> new ArrayList<>()).add(Content.str(o, "build", ""));
            }
            later = all;
        }
        LinkedHashSet<String> ids = new LinkedHashSet<>(List.of(Content.str(s.json(), "build", ""), Content.str(s.json(), "mirror", "")));
        ids.addAll(later.getOrDefault(s.id(), List.of()));
        return ids.stream().map(Build::get).filter(Objects::nonNull).toList();
    }

    /** The level ground a building needs, or null where it hangs, floats or is buried. */
    static Pad pad(Site s, Land land) {
        return pad(s, land, null);
    }

    /** own: all that stands there, when content does not know it. */
    static Pad pad(Site s, Land land, List<Build> own) {
        BoundingBox b = s.box();
        int y = s.center().getY(), x = s.center().getX(), z = s.center().getZ(), wide = Content.integer(s.json(), "pad", 10);
        if (!grounded(s.json())) {
            if (s.json().getAsJsonPrimitive("y").isString()) return new Pad(b.minX(), b.minZ(), b.maxX(), b.maxZ(), y, Math.max(4, wide), y, true);
            int g = land.ground(x, z);
            // Among islands a neighbour would reach right through the building.
            if ((g == Land.NONE || Math.abs(g - y) > 24) && !(land instanceof Terrain t && t.kind.equals("islands"))) return null;
        }
        if (own == null && land.bare(x, z)) return null;
        int step = 0;
        for (int[] c : new int[][]{{b.minX(), b.minZ()}, {b.maxX(), b.minZ()}, {b.minX(), b.maxZ()}, {b.maxX(), b.maxZ()}}) {
            int g = land.ground(c[0], c[1]);
            if (g != Land.NONE) step = Math.max(step, Math.abs(g - y));
        }
        return new Pad(s, y, Math.max(Math.max(Math.min(14, 6 + wide), wide), Math.min(60, (int) (step * 2.4))), own == null ? stands(s) : own);
    }
}
