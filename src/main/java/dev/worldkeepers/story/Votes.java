package dev.worldkeepers.story;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.skills.SkillSystem;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.*;

import static dev.worldkeepers.core.Content.*;

/** The choice that settles a world: keep, free, share, sometimes a fourth. */
public final class Votes {
    private static final List<String> STANCES = List.of("keep", "free", "share", "other");
    private static final int SECONDS = 60, LAST_CALL = 3;

    private static final class Ballot {
        String id;
        JsonObject json;
        UUID host;
        final List<String> options = new ArrayList<>();
        final Map<UUID, String> voters = new LinkedHashMap<>(), picks = new HashMap<>();
        int left = SECONDS;
    }

    private static Ballot now;

    private Votes() {}

    static boolean voting(ServerPlayer p) {
        return now != null && now.voters.containsKey(p.getUUID());
    }

    /** Asks these players. One ballot at a time. */
    public static void open(ServerPlayer host, String id, Collection<ServerPlayer> voters) {
        JsonObject json = get("votes", id);
        if (json == null) return;
        String done = Save.of(host.server).votes.get(id);
        if (done != null) {
            StorySystem.toast(host, "vote", "Already decided", str(obj(json, done), "label", done), List.of());
            return;
        }
        if (now != null) present(host.server);
        // A ballot that one player put away does not block the next one.
        if (now != null && !now.id.equals(id) && now.voters.size() == 1 && now.voters.containsKey(host.getUUID())) now = null;
        if (now == null) {
            now = new Ballot();
            now.id = id;
            now.json = json;
            now.host = host.getUUID();
            for (String s : STANCES) if (json.has(s) && json.get(s).isJsonObject() && Facts.test(obj(obj(json, s), "when"), host)) now.options.add(s);
            voters.forEach(p -> now.voters.put(p.getUUID(), p.getScoreboardName()));
        } else if (!now.id.equals(id)) {
            StorySystem.toast(host, "vote", "One thing at a time", "Another vote is still open.", List.of());
            return;
        }
        now.voters.put(host.getUUID(), host.getScoreboardName());
        show(host.server, host);
    }

    /** Alone the first pick counts. With others it can change until time is up. An empty key takes it back. */
    public static void pick(ServerPlayer p, String key) {
        if (now == null || !now.voters.containsKey(p.getUUID())) return;
        if (key.isEmpty()) {
            if (now.voters.size() == 1) now = null;
            return;
        }
        if (!now.options.contains(key)) return;
        now.picks.put(p.getUUID(), key);
        if (now.voters.size() == 1) {
            decide(p.server);
            return;
        }
        if (now.picks.size() == now.voters.size()) now.left = Math.min(now.left, LAST_CALL);
        show(p.server);
    }

    static void second(MinecraftServer server) {
        if (now == null) return;
        boolean left = present(server);
        if (now == null) return;
        if (left && !now.picks.isEmpty() && now.picks.size() == now.voters.size()) {
            // Time to come back before the rest decide.
            now.left = Math.min(now.left, 10);
            show(server);
        } else if (now.voters.size() == 1 && now.picks.isEmpty()) {
            if (left) show(server);
        } else if (--now.left <= 0) decide(server);
        else show(server);
    }

    /** Whoever is gone has no vote. True if somebody was. */
    private static boolean present(MinecraftServer server) {
        boolean left = now.voters.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
        now.picks.keySet().retainAll(now.voters.keySet());
        if (now.voters.isEmpty()) now = null;
        return left;
    }

    static void join(ServerPlayer p) {
        if (now == null) return;
        now.voters.put(p.getUUID(), p.getScoreboardName());
        show(p.server);
    }

    private static void decide(MinecraftServer server) {
        Ballot b = now;
        now = null;
        Map<String, Integer> count = new HashMap<>();
        b.picks.values().forEach(k -> count.merge(k, 1, Integer::sum));
        int most = count.values().stream().mapToInt(i -> i).max().orElse(0);
        List<String> top = b.options.stream().filter(k -> most > 0 && count.getOrDefault(k, 0) == most).toList();
        String key = top.size() == 1 ? top.getFirst() : "";
        if (top.size() > 1 && !b.id.startsWith("empty_throne:")) {
            key = b.picks.getOrDefault(starter(server, b.id), "");
            if (!top.contains(key)) key = b.picks.getOrDefault(b.host, "");
            if (!top.contains(key)) key = top.getFirst();
        }
        JsonObject result = new JsonObject();
        result.addProperty("id", b.id);
        result.addProperty("key", key);
        result.addProperty("why", top.isEmpty() ? "Nobody chose. Ask again when you are ready." : key.isEmpty() ? "A tie decides nothing here. Talk about it." : top.size() > 1 ? "A tie. It goes to whoever began this." : "");
        List<ServerPlayer> voters = b.voters.keySet().stream().map(server.getPlayerList()::getPlayer).filter(Objects::nonNull).toList();
        voters.forEach(p -> StoryNet.send(p, "voted", result));
        if (key.isEmpty() || voters.isEmpty()) return;
        ServerPlayer host = server.getPlayerList().getPlayer(b.host);
        apply(host == null ? voters.getFirst() : host, b.id, key);
    }

    /** Settles it for good. */
    private static void apply(ServerPlayer host, String id, String key) {
        JsonObject json = get("votes", id);
        Save save = Save.of(host.server);
        save.votes.put(id, key);
        save.setDirty();
        Facts.set(host.server, fact(id, json), key);
        // What a player keeps is a share, so that those who come later get it too.
        List<String> acts = strings(obj(json, "do"), key).stream().filter(a -> !Shares.personal(a)).toList();
        for (String a : acts) {
            boolean all = Set.of("say", "popup", "sound", "xp", "effect").contains(a.split(":", 2)[0]);
            for (ServerPlayer p : all ? List.copyOf(host.server.getPlayerList().getPlayers()) : List.of(host)) Hooks.run(p, List.of(a));
        }
        for (ServerPlayer p : host.server.getPlayerList().getPlayers()) {
            Shares.voted(p, id, key);
            point(p, id);
            StorySystem.sound(p, "sfx.vote_stamp", 1);
        }
        StorySystem.word(host, "DECIDED!", 0x2F5D8C);
        Quests.check(host.server, host);
    }

    private static String fact(String id, JsonObject json) {
        return str(json, "fact", id.substring(0, id.indexOf(':')) + ":resolution");
    }

    /** One story point for a settled world. The skill system gives each only once. */
    static void point(ServerPlayer p, String id) {
        JsonObject json = get("votes", id);
        if (json != null && fact(id, json).endsWith(":resolution")) SkillSystem.addPoint(p, "story", fact(id, json).replace(":resolution", ""));
    }

    private static UUID starter(MinecraftServer server, String vote) {
        for (var e : Save.of(server).quests.entrySet()) {
            JsonObject q = get("quests", e.getKey());
            if (q != null) for (JsonObject s : objects(q, "steps")) if (Quests.goal(s).signal().equals("vote:" + vote)) return e.getValue().starter;
        }
        return null;
    }

    private static void show(MinecraftServer server) {
        show(server, null);
    }

    /** opener sees the ballot again even after putting it away. */
    private static void show(MinecraftServer server, ServerPlayer opener) {
        JsonObject o = new JsonObject();
        o.addProperty("id", now.id);
        o.addProperty("question", str(now.json, "question", ""));
        o.addProperty("seconds", now.left);
        o.addProperty("alone", now.voters.size() == 1);
        JsonArray options = new JsonArray();
        for (String key : now.options) {
            JsonObject c = obj(now.json, key).deepCopy();
            c.addProperty("key", key);
            JsonArray by = new JsonArray();
            now.voters.forEach((id, name) -> {
                if (key.equals(now.picks.get(id))) by.add(name);
            });
            c.add("by", by);
            options.add(c);
        }
        o.add("options", options);
        o.addProperty("missing", now.voters.size() - now.picks.size());
        for (UUID id : now.voters.keySet()) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p == null) continue;
            o.addProperty("mine", now.picks.getOrDefault(id, ""));
            o.addProperty("open", p == opener);
            StoryNet.send(p, "vote", o);
        }
    }

    static void clear() {
        now = null;
    }
}
