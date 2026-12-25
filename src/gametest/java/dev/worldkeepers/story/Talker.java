package dev.worldkeepers.story;

import com.google.gson.JsonObject;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Hooks;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** What PlayThroughTests has to know of the quests. */
public final class Talker {
    private Talker() {}

    /** How far this is counted for the quests of this player, after the count that runs every second. */
    public static int seen(ServerPlayer p, String key) {
        Counts.second(p);
        return Save.of(p.server).own(p).seen.getOrDefault(key, 0);
    }

    /** One thing a step waits for. */
    public record Want(String key, int n) {}

    /** What is still open in a quest that has begun. */
    public static List<Want> open(ServerPlayer p, JsonObject quest) {
        List<Want> out = new ArrayList<>();
        Save.Quest q = Quests.get(p, quest);
        if (q != null && !q.done) for (JsonObject s : Quests.left(quest, q)) for (Quests.Want w : Quests.wants(quest, s)) out.add(new Want(w.keys().getLast(), w.n()));
        return out;
    }

    /** Whether the open step has words of its own, which one answers. */
    public static boolean words(ServerPlayer p, String npc) {
        return Talks.words(p, npc) != null;
    }

    public static JsonObject answer(ServerPlayer p, int i) {
        return Talks.answer(p, i);
    }

    /** What the player sees of the followed quest: the open step, the line under it, and where the marker stands. */
    public static String marker(ServerPlayer p) {
        String now = dev.worldkeepers.core.Keeper.of(p).tag().getString("tracked");
        for (var e : Quests.journal(p)) {
            JsonObject q = e.getAsJsonObject();
            if (Content.str(q, "id", "").equals(now)) for (JsonObject s : Content.objects(q, "steps")) if (Content.flag(s, "open", false)) {
                var at = Content.list(s, "at");
                return now + " | " + Content.str(s, "text", "").replace("\n", " // ") + " | " + (at.isEmpty() ? "no marker" : (Content.str(s, "label", "") + " " + Content.str(s, "pin", "") + " at " + at).trim());
            }
        }
        return now.isEmpty() ? "" : now + " | nothing open";
    }

    /** Only to go on after something was found broken. */
    public static void force(ServerPlayer p, JsonObject quest) {
        Quests.start(p, id(quest));
        for (Want w : open(p, quest)) {
            if (w.key.matches("(weapon|armor|tools):.*") || w.key.equals("enchanted")) Quests.raise(p, w.key, w.n);
            else Hooks.signal(p, w.key, w.n);
        }
    }

    /** Places to find that nobody has found yet, as far as the land is there. */
    public static List<net.minecraft.core.BlockPos> finds(ServerPlayer p, String ns, String arg) {
        Save save = Save.of(p.server);
        Set<String> found = save.own(p).found;
        return save.spots.stream().filter(s -> s.kind().equals("find") && s.ns().equals(ns) && s.arg().equals(arg) && !found.contains(s.key())).map(Save.Spot::pos).toList();
    }

    /** As if somebody had done it before. */
    public static void finish(ServerPlayer p, String quest) {
        Save.of(p.server).own(p).quests.computeIfAbsent(quest, k -> new Save.Quest()).done = true;
        Save.of(p.server).setDirty();
    }

    private static String id(JsonObject quest) {
        return quest.get("id").getAsString();
    }
}
