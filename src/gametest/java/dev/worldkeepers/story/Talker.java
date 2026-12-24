package dev.worldkeepers.story;

import com.google.gson.JsonObject;
import dev.worldkeepers.core.Hooks;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/** What PlayThroughTests has to know of the quests. */
public final class Talker {
    private Talker() {}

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
        return save.spots.stream().filter(s -> s.kind().equals("find") && s.ns().equals(ns) && s.arg().equals(arg) && !save.found.contains(s.key())).map(Save.Spot::pos).toList();
    }

    /** As if somebody had done it before. */
    public static void finish(ServerPlayer p, String quest) {
        Save.of(p.server).all.quests.computeIfAbsent(quest, k -> new Save.Quest()).done = true;
        Save.of(p.server).setDirty();
    }

    private static String id(JsonObject quest) {
        return quest.get("id").getAsString();
    }
}
