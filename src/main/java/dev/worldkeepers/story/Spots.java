package dev.worldkeepers.story;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.skills.SkillSystem;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.*;

import static dev.worldkeepers.core.Content.*;

/** Collectibles, quest items and signs. No entities: every player sees and takes their own, and nothing can be lost. */
public final class Spots {
    private static final int SEE = 48, QUEST_BACK = 20 * 30, OTHER_BACK = 20 * 600;
    private static final Map<UUID, List<Save.Spot>> NEAR = new HashMap<>();
    private static final Map<UUID, String> SENT = new HashMap<>();
    /** When a player may see a taken item again. */
    private static final Map<String, Integer> BACK = new HashMap<>();
    /** Item to the quests that need it, with the amount. */
    private static final Map<String, Map<String, Integer>> NEEDED = new HashMap<>();

    private Spots() {}

    static void init() {
        for (String kind : List.of("collect", "item", "sign")) WorldSystem.onMark(kind, (level, arg, pos, site) -> add(level, kind.equals("item") && get("collects", set(arg)) != null ? "collect" : kind, arg, pos));
        WorldSystem.onMark("point", (level, arg, pos, site) -> {
            if (get("collects", set(arg)) != null) add(level, "collect", arg, pos);
        });
    }

    static void index() {
        NEEDED.clear();
        all("quests").forEach((id, q) -> objects(q, "steps").forEach(s -> {
            Quests.Goal g = Quests.goal(s);
            if (g.kind().equals("have") || g.kind().equals("bring")) NEEDED.computeIfAbsent(g.id(), k -> new HashMap<>()).merge(id, g.n(), Math::max);
            // The thing a step is done with, like the stove door.
            String part = str(s, "part", "");
            if (!part.isEmpty()) NEEDED.computeIfAbsent(StorySystem.id(part), k -> new HashMap<>()).merge(id, 1, Math::max);
        }));
    }

    public static void add(ServerLevel level, String kind, String arg, BlockPos pos) {
        Save save = Save.of(level.getServer());
        Save.Spot spot = new Save.Spot(kind, arg, Worldkeepers.ns(level), pos.immutable());
        if (save.spots.contains(spot)) return;
        save.spots.add(spot);
        save.setDirty();
    }

    /** "ns:buttons:3" is piece 3 of ns:buttons. */
    private static String set(String arg) {
        return arg.replaceFirst(":\\d+$", "");
    }

    private static boolean visible(ServerPlayer p, Save save, Save.Spot s) {
        switch (s.kind()) {
            case "sign" -> {
                return true;
            }
            case "collect" -> {
                JsonObject json = get("collects", set(s.arg()));
                return json != null && !Keeper.of(p).sub("spots").getBoolean(s.key()) && owned(p, set(s.arg())).length < integer(json, "n", 24);
            }
            default -> {
                if (BACK.getOrDefault(p.getUUID() + s.key(), 0) > p.server.getTickCount()) return false;
                String item = StorySystem.id(s.arg());
                Map<String, Integer> quests = NEEDED.getOrDefault(item, Map.of());
                int need = quests.isEmpty() ? 1 : quests.entrySet().stream().filter(e -> !save.quests.containsKey(e.getKey()) || !save.quests.get(e.getKey()).done).mapToInt(Map.Entry::getValue).max().orElse(0);
                return StorySystem.count(p, item) < need;
            }
        }
    }

    /** Once a second for each player. */
    static void second(ServerPlayer p) {
        Save save = Save.of(p.server);
        String ns = Worldkeepers.ns(p.level());
        List<Save.Spot> near = new ArrayList<>();
        JsonArray out = new JsonArray();
        if (!p.isSpectator()) for (Save.Spot s : save.spots) {
            if (!s.ns().equals(ns) || s.pos().distSqr(p.blockPosition()) > SEE * SEE || !visible(p, save, s)) continue;
            near.add(s);
            JsonObject o = new JsonObject();
            o.addProperty("kind", s.kind());
            o.addProperty("arg", s.kind().equals("collect") ? set(s.arg()) : s.arg());
            o.addProperty("x", s.pos().getX());
            o.addProperty("y", s.pos().getY());
            o.addProperty("z", s.pos().getZ());
            out.add(o);
        }
        NEAR.put(p.getUUID(), near);
        String json = out.toString();
        if (!json.equals(SENT.put(p.getUUID(), json))) StoryNet.send(p, "spots", json);
        for (String id : all("collects").keySet()) {
            if (StorySystem.known(id) && StorySystem.count(p, id) > 0 && owned(p, id).length < integer(get("collects", id), "n", 24)) {
                StorySystem.take(p, id, 1);
                piece(p, id, -1);
            }
        }
    }

    /** Often, so that walking over something takes it. */
    static void touch(ServerPlayer p) {
        for (Save.Spot s : NEAR.getOrDefault(p.getUUID(), List.of())) {
            if (s.kind().equals("sign") || p.isSpectator() || !p.isAlive() || p.getBoundingBox().inflate(.9).distanceToSqr(Vec3.atCenterOf(s.pos())) > .25) continue;
            if (!visible(p, Save.of(p.server), s) || !Worldkeepers.ns(p.level()).equals(s.ns())) continue;
            take(p, s);
            second(p);
            return;
        }
    }

    private static void take(ServerPlayer p, Save.Spot s) {
        if (s.kind().equals("collect")) {
            Keeper.of(p).sub("spots").putBoolean(s.key(), true);
            String[] tail = s.arg().substring(set(s.arg()).length()).split(":");
            piece(p, set(s.arg()), tail.length > 1 ? Integer.parseInt(tail[1]) : -1);
            return;
        }
        BACK.put(p.getUUID() + s.key(), p.server.getTickCount() + (NEEDED.containsKey(StorySystem.id(s.arg())) ? QUEST_BACK : OTHER_BACK));
        StorySystem.give(p, StorySystem.stack(s.arg()));
        StorySystem.sound(p, "sfx.pickup", 1);
    }

    static int[] owned(ServerPlayer p, String set) {
        return Keeper.of(p).sub("collects").getIntArray(set);
    }

    /** Adds a piece of a set. index -1: the next one that is missing. */
    public static void piece(ServerPlayer p, String id, int index) {
        JsonObject json = get("collects", id);
        int need = integer(json, "n", 24);
        int[] old = owned(p, id);
        if (json == null || old.length >= need) return;
        Set<Integer> has = new LinkedHashSet<>();
        for (int i : old) has.add(i);
        if (index < 0 || index >= need || has.contains(index)) for (index = 0; has.contains(index); ) index++;
        has.add(index);
        CompoundTag sets = Keeper.of(p).sub("collects");
        sets.putIntArray(id, has.stream().mapToInt(i -> i).toArray());
        Keeper.of(p).sync();
        StorySystem.dirty();
        List<String> texts = strings(json, "texts");
        StorySystem.toast(p, "collect", str(json, "name", id) + " " + has.size() + "/" + need, index < texts.size() ? texts.get(index) : str(json, "text", ""), List.of(id));
        if (has.size() < need) return;
        Quests.reward(p, strings(json, "reward"));
        // The Overworld's set gives none, see "Agreed exceptions" in docs/world/01-region-template.md.
        if (!id.startsWith("firstmark:")) SkillSystem.addPoint(p, "collect", id);
        StorySystem.toast(p, "done", str(json, "name", id), "The set is complete.", strings(json, "reward"));
        StorySystem.word(p, "ALL OF THEM!", 0xF2C14E);
    }

    static JsonArray journal(ServerPlayer p) {
        JsonArray out = new JsonArray();
        all("collects").forEach((id, json) -> {
            int[] has = owned(p, id);
            if (has.length == 0) return;
            JsonObject o = new JsonObject();
            o.addProperty("id", id);
            o.addProperty("name", str(json, "name", id));
            o.addProperty("have", has.length);
            o.addProperty("need", integer(json, "n", 24));
            JsonArray texts = new JsonArray();
            List<String> all = strings(json, "texts");
            for (int i : has) if (i < all.size()) texts.add(all.get(i));
            o.add("texts", texts);
            out.add(o);
        });
        return out;
    }

    static void forget(UUID player) {
        NEAR.remove(player);
        SENT.remove(player);
    }

    static void clear() {
        NEAR.clear();
        SENT.clear();
        BACK.clear();
    }
}
