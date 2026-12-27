package dev.worldkeepers.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.boss.Bosses;
import dev.worldkeepers.dungeon.Dungeons;
import dev.worldkeepers.portal.Portals;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.mob.WkNpc;
import dev.worldkeepers.story.Quests;
import dev.worldkeepers.world.Gate;
import dev.worldkeepers.world.Spread;
import dev.worldkeepers.world.WorldSystem;
import dev.worldkeepers.worlds.LastMigration;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.Util;
import net.minecraft.world.InteractionResultHolder;

import java.io.DataInputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.zip.GZIPInputStream;

/** Who has been where, what the map may show, and the visit signals. */
final class Places {
    /** What a player was last told, so nothing is sent twice. */
    private static final class Told {
        String map = "", site = "", zone = "", ns = "", world = "";
        Atlas atlas;
        final Map<String, Long> names = new HashMap<>();
    }

    /** Everything on one sheet of a crafted map. json is what the client gets, once. */
    private record Atlas(List<Spread.Spot> spots, JsonObject json) {}

    /** By world and sheet. Worked out once, on another thread. */
    private static final Map<String, CompletableFuture<Atlas>> ATLAS = new HashMap<>();

    private record Points(long made, Map<String, BlockPos> at) {}

    static final int RUMOUR = 56;
    private static final Map<String, String> ICONS = Map.of("town", "city", "dungeon", "door", "boss", "crown");
    private static final Map<UUID, Told> TOLD = new HashMap<>();
    private static final Map<String, List<String>> MARKS = new HashMap<>();
    private static final Map<String, Points> POINTS = new HashMap<>();

    private Places() {}

    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            var players = server.getPlayerList().getPlayers();
            for (ServerPlayer p : List.copyOf(players)) {
                if ((p.tickCount + p.getId()) % 20 == 0) look(p);
                if ((p.tickCount + p.getId()) % 40 == 7) {
                    tellMap(p);
                    if (!Design.world(ns(p)).isEmpty()) tellAtlas(p);
                }
                if ((p.tickCount + p.getId()) % 100 == 31) tellWorld(p);
            }
            if (players.size() > 1 && server.getTickCount() % 10 == 0) tellOthers(players);
        });
        UseItemCallback.EVENT.register((player, level, hand) -> {
            var stack = player.getItemInHand(hand);
            var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            String ns = id.getNamespace();
            if (player.isSpectator() || !id.getPath().equals("world_map") || Design.world(ns).isEmpty()) return InteractionResultHolder.pass(stack);
            if (player instanceof ServerPlayer p) {
                stack.shrink(1);
                level.playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, 1);
                learn(p, ns);
            }
            return InteractionResultHolder.success(stack);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> TOLD.remove(handler.player.getUUID()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            TOLD.clear();
            ATLAS.clear();
            POINTS.clear();
        });
    }

    private static String ns(ServerPlayer p) {
        return Worldkeepers.ns(p.level());
    }

    // ---------------------------------------------------------------- where am I

    private static void look(ServerPlayer p) {
        String ns = ns(p);
        if (ns.isEmpty() || p.isSpectator()) return;
        Keeper keeper = Keeper.of(p);
        CompoundTag found = keeper.sub("ui_found"), seen = keeper.sub("ui_seen"), worlds = keeper.sub("ui_worlds");
        boolean news = false;
        Told told = TOLD.computeIfAbsent(p.getUUID(), k -> new Told());
        if (!told.ns.equals(ns)) {
            JsonObject world = Content.world(ns);
            boolean first = !worlds.contains(ns);
            worlds.putBoolean(ns, true);
            news = first;
            if (!told.ns.isEmpty() || first) name(p, told, ns, Content.str(world, "name", ""), Content.str(world, "subtitle", ""), first);
            told.ns = ns;
            told.site = told.zone = "";
        }
        BlockPos pos = p.blockPosition();
        String inside = "";
        for (WorldSystem.Site site : WorldSystem.sites(p.server, ns)) {
            if (!site.box().inflatedBy(4, 24, 4).isInside(pos)) continue;
            Hooks.signal(p, "visit:" + site.id());
            boolean first = !found.contains(site.id());
            if (first) {
                found.putBoolean(site.id(), true);
                news = true;
            }
            if (inside.isEmpty() || first) {
                inside = site.id();
                if (first || !told.site.equals(inside)) name(p, told, site.id(), Content.str(site.json(), "name", ""), first ? "Now on your map" : "", first);
            }
        }
        if (inside.isEmpty() && !told.site.isEmpty()) UiSystem.send(p, "area", new JsonObject());
        told.site = inside;
        points(p.server, ns).forEach((id, at) -> {
            if (at.closerThan(pos, 8)) Hooks.signal(p, "visit:" + id);
        });
        JsonObject zone = WorldSystem.zone(p.serverLevel(), pos);
        String zoneId = zone == null ? "" : Content.str(zone, "id", "");
        if (!zoneId.isEmpty() && !zoneId.equals(told.zone)) {
            told.zone = zoneId;
            if (inside.isEmpty()) name(p, told, "zone:" + zoneId, Content.str(zone, "name", ""), "", false);
        }
        for (WkMob mob : p.serverLevel().getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(24), m -> !(m instanceof WkNpc))) {
            String id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
            if (!seen.contains(id) && Content.get("mobs", id) != null && p.hasLineOfSight(mob)) {
                seen.putBoolean(id, true);
                news = true;
            }
        }
        if (news) {
            keeper.sync();
            tellMap(p);
        }
    }

    /** The name of a place across the top of the screen. Not again within three minutes. */
    private static void name(ServerPlayer p, Told told, String key, String name, String line, boolean first) {
        long now = p.server.getTickCount();
        if (name.isEmpty() || !first && now - told.names.getOrDefault(key, -9999L) < 3600) return;
        told.names.put(key, now);
        JsonObject o = new JsonObject();
        o.addProperty("name", name);
        o.addProperty("line", line);
        o.addProperty("first", first);
        o.addProperty("world", Worldkeepers.ns(p.level()).equals(key));
        UiSystem.send(p, "area", o);
    }

    // ---------------------------------------------------------------- points and marks

    /** The marks of a building, "npc:buried_sun:oda", without where they are. */
    static List<String> marks(String build) {
        return MARKS.computeIfAbsent(build, id -> {
            List<String> out = new ArrayList<>();
            if (!id.contains(":")) return out;
            try (var raw = Content.build(id)) {
                if (raw == null) return out;
                DataInputStream in = new DataInputStream(new GZIPInputStream(raw));
                byte[] head = in.readNBytes(in.readInt());
                for (JsonObject m : Content.objects(JsonParser.parseString(new String(head, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject(), "marks")) out.add(Content.str(m, "k", ""));
            } catch (Exception e) {
                Worldkeepers.LOG.warn("Cannot read the marks of {}: {}", id, e.toString());
            }
            return out;
        });
    }

    private static List<String> marks(WorldSystem.Site site, String kind) {
        String build = Content.str(site.json(), "build", site.id());
        List<String> out = new ArrayList<>();
        for (String k : marks(build.contains(":") ? build : site.ns() + ":" + build)) {
            if (k.startsWith(kind + ":")) out.add(full(site.ns(), k.substring(kind.length() + 1)));
        }
        return out;
    }

    private static String full(String ns, String id) {
        return id.contains(":") ? id : ns + ":" + id;
    }

    /** Every named point that somebody can visit. Looked up again after a while, because buildings may be placed later. */
    private static Map<String, BlockPos> points(MinecraftServer server, String ns) {
        long now = server.getTickCount();
        Points old = POINTS.get(ns);
        if (old != null && now - old.made < 1200) return old.at;
        Map<String, BlockPos> at = new HashMap<>();
        List<String> ids = new ArrayList<>();
        for (WorldSystem.Site site : WorldSystem.sites(server, ns)) ids.addAll(marks(site, "point"));
        Content.each("quests", (q, quest) -> {
            for (JsonObject step : Content.objects(quest, "steps")) {
                String goal = Content.str(step, "goal", "");
                if (goal.startsWith("visit:")) ids.add(goal.substring(6));
            }
        });
        for (String id : ids) {
            if (!id.startsWith(ns + ":") || at.containsKey(id) || WorldSystem.site(server, id) != null) continue;
            BlockPos pos = WorldSystem.find(server, id);
            if (pos != null) at.put(id, pos);
        }
        POINTS.put(ns, new Points(now, at));
        return at;
    }

    /** The places of the plan in this world: where the next one of each kind is, and how many are done. */
    static JsonObject world(ServerPlayer p) {
        String ns = ns(p);
        JsonObject out = new JsonObject();
        JsonArray all = new JsonArray();
        CompoundTag cleared = Keeper.of(p).sub("dungeons");
        for (JsonObject place : Content.objects(Design.world(ns), "places")) {
            String id = Content.str(place, "id", ""), full = ns + "/" + id;
            JsonObject o = new JsonObject();
            for (String k : List.of("id", "name", "kind")) o.addProperty(k, Content.str(place, k, ""));
            o.addProperty("level", Content.integer(place, "level", 0));
            Bosses.Boss boss = Bosses.of(full);
            o.addProperty("done", boss != null && boss.last() && Bosses.wins(p, full) > 0);
            o.addProperty("count", (int) cleared.getAllKeys().stream().filter(k -> (k + "@").startsWith("done:" + full + "@") && cleared.getBoolean(k)).count());
            // The Walking Town walks.
            var town = full.equals("last_migration/yonder") ? LastMigration.here(p.server) : null;
            GlobalPos at = town == null ? Quests.where(p, full) : GlobalPos.of(p.level().dimension(), town.center());
            if (at != null && at.dimension() == p.level().dimension()) {
                o.addProperty("x", at.pos().getX());
                o.addProperty("y", at.pos().getY());
                o.addProperty("z", at.pos().getZ());
            }
            all.add(o);
        }
        out.addProperty("ns", ns);
        boolean map = Keeper.of(p).sub("ui_maps").getBoolean(ns);
        out.addProperty("map", map);
        Told told = TOLD.get(p.getUUID());
        if (map && told != null && told.atlas != null) {
            JsonArray gone = new JsonArray();
            for (Spread.Spot s : told.atlas.spots) if (Dungeons.done(p, s)) gone.add(s.key());
            out.add("cleared", gone);
        }
        out.add("places", all);
        return out;
    }

    private static void learn(ServerPlayer p, String ns) {
        Keeper.of(p).sub("ui_maps").putBoolean(ns, true);
        Hooks.signal(p, "mapped:" + ns);
        tellMap(p);
        if (ns.equals(ns(p))) {
            tellWorld(p);
            tellAtlas(p);
        }
        JsonObject o = new JsonObject();
        o.addProperty("ns", ns);
        UiSystem.send(p, "unroll", o);
    }

    /** The sheet for where this player is, as soon as it is ready. */
    private static void tellAtlas(ServerPlayer p) {
        String ns = ns(p);
        ServerLevel level = p.serverLevel();
        int[] sheet = Spread.sheet(level, p.blockPosition());
        if (sheet == null) return;
        CompletableFuture<Atlas> made = ATLAS.computeIfAbsent(ns + " " + sheet[0] + " " + sheet[1], k -> {
            // Marks of buildings are read here, the rest may take a while.
            JsonArray portals = new JsonArray();
            Gate.marks(level, "portal_place").forEach((at, what) -> {
                String id = what.getKey().contains(":") ? what.getKey().substring(13) : ns;
                Portals.FRAMES.stream().filter(f -> f.id().equals(id)).findFirst().ifPresent(f -> portals.add(row(f.name(), at)));
            });
            return CompletableFuture.supplyAsync(() -> atlas(level, ns, sheet, portals), Util.backgroundExecutor()).exceptionally(e -> {
                Worldkeepers.LOG.error("No sheet of {}", ns, e);
                return new Atlas(List.of(), new JsonObject());
            });
        });
        Told told = TOLD.computeIfAbsent(p.getUUID(), k -> new Told());
        if (!made.isDone() || !Keeper.of(p).sub("ui_maps").getBoolean(ns)) return;
        Atlas a = made.join();
        if (told.atlas != a) {
            told.atlas = a;
            UiSystem.send(p, "atlas", a.json);
            tellWorld(p);
        }
    }

    private static JsonArray row(String name, BlockPos at) {
        JsonArray out = new JsonArray();
        out.add(name);
        for (int i : new int[]{at.getX(), at.getY(), at.getZ()}) out.add(i);
        return out;
    }

    private static Atlas atlas(ServerLevel level, String ns, int[] sheet, JsonArray portals) {
        long start = System.nanoTime();
        List<Spread.Spot> spots = Spread.all(level, sheet);
        JsonObject out = new JsonObject();
        JsonArray places = new JsonArray(), fields = new JsonArray(), roads = new JsonArray();
        for (Spread.Spot s : spots) {
            // The town is told apart, one of them walks.
            if (Content.str(Spread.design(s.place()), "kind", "").equals("town")) continue;
            JsonArray r = row(s.place().substring(s.place().indexOf('/') + 1), s.at());
            r.add(s.key());
            places.add(r);
        }
        for (Spread.Field f : Spread.fields(level, sheet)) {
            JsonArray r = row(f.ore(), f.at());
            r.add(f.rocks());
            fields.add(r);
        }
        for (var line : WorldSystem.roads(level.getServer(), ns)) {
            JsonArray r = new JsonArray();
            for (int i = 0; i < line.size(); i++) {
                if (i % 6 != 0 && i != line.size() - 1) continue;
                r.add((int) line.get(i).x);
                r.add((int) line.get(i).z);
            }
            roads.add(r);
        }
        out.addProperty("ns", ns);
        out.add("places", places);
        out.add("fields", fields);
        out.add("roads", roads);
        out.add("portals", portals);
        String cave = Spread.cave(level, sheet);
        if (!cave.isEmpty()) out.addProperty("land", cave);
        Worldkeepers.LOG.info("{}: a sheet with {} places and {} fields, {} characters, in {} ms", ns, places.size(), fields.size(), out.toString().length(), (System.nanoTime() - start) / 1000000);
        return new Atlas(spots, out);
    }

    private static void tellWorld(ServerPlayer p) {
        if (Design.world(ns(p)).isEmpty()) return;
        String json = world(p).toString();
        Told told = TOLD.computeIfAbsent(p.getUUID(), k -> new Told());
        if (json.equals(told.world)) return;
        told.world = json;
        UiSystem.send(p, "world", JsonParser.parseString(json).getAsJsonObject());
    }

    // ---------------------------------------------------------------- the map

    private static void tellMap(ServerPlayer p) {
        String json = map(p).toString();
        Told told = TOLD.computeIfAbsent(p.getUUID(), k -> new Told());
        if (json.equals(told.map)) return;
        told.map = json;
        UiSystem.send(p, "map", JsonParser.parseString(json).getAsJsonObject());
    }

    /** Everything this player may see. Unknown landmarks are left out, so nobody can read them from the traffic. */
    static JsonObject map(ServerPlayer p) {
        MinecraftServer server = p.server;
        Keeper keeper = Keeper.of(p);
        CompoundTag found = keeper.sub("ui_found"), worlds = keeper.sub("ui_worlds");
        JsonObject out = new JsonObject(), maps = new JsonObject();
        long seed = server.getWorldData().worldGenOptions().seed();
        out.addProperty("save", Long.toHexString((seed ^ 0x5DEECE66DL) * 0x9E3779B97F4A7C15L >>> 16));
        Set<String> wanted = new HashSet<>();
        for (var e : Content.all("quests").entrySet()) {
            String state = Facts.questState.apply(p, e.getKey());
            if (!state.equals("active") && !state.startsWith("step:")) continue;
            String home = e.getKey().substring(0, e.getKey().indexOf(':'));
            for (JsonObject step : Content.objects(e.getValue(), "steps")) {
                String target = target(server, home, step);
                WorldSystem.Site site = target == null ? null : WorldSystem.site(server, target);
                if (site != null) wanted.add(site.id());
            }
        }
        Set<String> sheets = new HashSet<>(worlds.getAllKeys());
        sheets.addAll(keeper.sub("ui_maps").getAllKeys());
        for (String ns : sheets) {
            JsonObject world = Content.world(ns), m = new JsonObject();
            m.addProperty("name", Content.str(world, "name", ns));
            BlockPos start = arrival(server, ns);
            m.addProperty("x", start.getX());
            m.addProperty("z", start.getZ());
            boolean drawn = keeper.sub("ui_maps").getBoolean(ns);
            Map<String, String> planned = new HashMap<>();
            for (JsonObject o : Content.objects(Design.world(ns), "places")) planned.put(ns + ":" + Content.str(o, "id", ""), ICONS.getOrDefault(Content.str(o, "kind", ""), "eye"));
            JsonArray sites = new JsonArray();
            for (WorldSystem.Site site : WorldSystem.sites(server, ns)) {
                // The crafted map of a world shows its places as if one had been there.
                boolean known = found.contains(site.id()) || drawn && planned.containsKey(site.id());
                if (!known && !Content.flag(site.json(), "known", false) && !wanted.contains(site.id())) continue;
                JsonObject s = new JsonObject();
                BlockPos c = known ? site.center() : rumour(site.id(), site.center());
                s.addProperty("id", site.id());
                s.addProperty("name", Content.str(site.json(), "name", ""));
                s.addProperty("icon", planned.getOrDefault(site.id(), Content.str(site.json(), "icon", "tower")));
                s.addProperty("hint", Content.str(site.json(), "hint", ""));
                s.addProperty("found", known);
                s.addProperty("safe", Content.flag(site.json(), "safe", false));
                s.addProperty("x", c.getX());
                s.addProperty("y", c.getY());
                s.addProperty("z", c.getZ());
                JsonArray bosses = new JsonArray();
                marks(site, "boss").forEach(bosses::add);
                if (known) s.add("bosses", bosses);
                sites.add(s);
            }
            m.add("sites", sites);
            maps.add(ns, m);
        }
        out.add("maps", maps);
        return out;
    }

    /** The site or point a step is about: its pin, else what its goal names. */
    private static String target(MinecraftServer server, String ns, JsonObject step) {
        String pin = Content.str(step, "pin", ""), goal = Content.str(step, "goal", "");
        if (!pin.isEmpty()) return full(ns, pin);
        if (goal.startsWith("visit:")) return full(ns, goal.substring(6));
        String kind = goal.startsWith("talk:") || goal.contains(">") ? "npc" : goal.startsWith("boss:") ? "boss" : null;
        if (kind == null) return null;
        String who = full(ns, goal.contains(">") ? goal.substring(goal.indexOf('>') + 1) : goal.substring(5));
        for (WorldSystem.Site site : WorldSystem.sites(server, who.substring(0, who.indexOf(':')))) if (marks(site, kind).contains(who)) return site.id();
        return null;
    }

    private static BlockPos arrival(MinecraftServer server, String ns) {
        String build = Content.str(Content.world(ns), "arrival", "");
        if (!build.isEmpty()) {
            for (WorldSystem.Site site : WorldSystem.sites(server, ns)) if (site.id().equals(full(ns, build)) || Content.str(site.json(), "build", "").equals(full(ns, build))) return site.center();
        }
        return ns.equals("firstmark") ? server.overworld().getSharedSpawnPos() : BlockPos.ZERO;
    }

    /** The middle of the circle for something only heard of. Always the same, and the place always lies inside. */
    static BlockPos rumour(String id, BlockPos at) {
        int h = id.hashCode() * 0x9E3779B1;
        double angle = (h & 0xFFFF) / 65536.0 * Math.PI * 2, far = (h >>> 16 & 0xFF) / 255.0 * RUMOUR * .7;
        return at.offset((int) (Math.cos(angle) * far), 0, (int) (Math.sin(angle) * far));
    }

    private static void tellOthers(List<ServerPlayer> players) {
        JsonObject o = new JsonObject();
        JsonArray all = new JsonArray();
        for (ServerPlayer p : players) {
            if (p.isSpectator()) continue;
            JsonObject e = new JsonObject();
            e.addProperty("name", p.getGameProfile().getName());
            e.addProperty("id", p.getUUID().toString());
            e.addProperty("ns", ns(p));
            e.addProperty("x", p.getBlockX());
            e.addProperty("z", p.getBlockZ());
            all.add(e);
        }
        o.add("all", all);
        for (ServerPlayer p : players) UiSystem.send(p, "others", o);
    }
}
