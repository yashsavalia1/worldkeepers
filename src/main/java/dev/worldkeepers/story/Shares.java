package dev.worldkeepers.story;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

import java.util.*;

import static dev.worldkeepers.core.Content.*;

/**
 * The story belongs to everybody, so nobody may need the one who left. What a step or a vote hands out reaches every
 * player once, later ones too. While an open step needs a thing the story gave before, whoever has none is lent one.
 */
final class Shares {
    /** proof: one of these is behind the player, so the thing was in the story already. null: always. */
    record Need(String item, int n, Set<String> proof) {}

    /** at: "quest/step" or "vote:id=choice". when: a step this story leaves out hands out nothing. item is empty for a flag. */
    private record Gift(String at, JsonObject when, String action, String item) {}

    /** Steps that end in Java, with what is asked for there. */
    private static final Map<String, Need> JAVA = Map.of(
            "bone_orchard:heel/plant", new Need("bone_orchard:jawbone", 1, null),
            "bone_orchard:still_walking/ear", new Need("bone_orchard:ear_bone", 1, null),
            // No proof: Medlar, the bell and LAST BUT ONE have another one for whoever comes without.
            "workshop:one_short/wet", new Need("workshop:cutting", 1, Set.of()),
            "bone_orchard:mulch/plant", new Need("bone_orchard:small_pip", 1, Set.of()),
            "buried_sun:cold_line/fit", new Need("buried_sun:relief_valve", 1, null),
            "false_heaven:whose_account/hang", new Need("false_heaven:great_clapper", 1, Set.of()),
            "last_migration:holes/fit", new Need("last_migration:cutting", 3, null),
            "museum:nobody_made/post", new Need("museum:nobodys_key", 1, null),
            "seventh_expedition:seven_wheels/fit", new Need("seventh_expedition:wheel_7", 1, null),
            "sleeping_kingdom:the_minnow/pillow", new Need("sleeping_kingdom:minnow_jar", 1, null));

    private static final Map<String, List<Need>> NEEDS = new HashMap<>();
    private static final Set<Gift> GIFTS = new LinkedHashSet<>();

    private Shares() {}

    static void index() {
        NEEDS.clear();
        GIFTS.clear();
        JAVA.forEach((at, need) -> NEEDS.computeIfAbsent(at, k -> new ArrayList<>()).add(need));
        Map<String, Set<String>> ends = new HashMap<>(), begun = new HashMap<>();
        all("quests").forEach((id, q) -> objects(q, "steps").forEach(s -> {
            String at = id + "/" + str(s, "id", "");
            Quests.Goal g = Quests.goal(s);
            if (g.kind().equals("have") || g.kind().equals("bring")) need(at, g.id(), g.n());
            if (g.kind().equals("signal")) ends.computeIfAbsent("signal:" + g.id(), k -> new HashSet<>()).add(at);
            strings(s, "done").forEach(a -> gift(at, obj(s, "when"), a, true));
        }));
        all("npcs").forEach((id, npc) -> objects(npc, "talk").forEach(node -> objects(node, "ask").forEach(o -> {
            List<String> acts = strings(o, "do");
            Set<String> done = new HashSet<>();
            acts.forEach(a -> done.addAll(ends.getOrDefault(a, Set.of())));
            for (String a : acts) if (a.startsWith("start:")) for (String b : acts) if (b.startsWith("give:")) begun.computeIfAbsent(StorySystem.id(b.substring(5)), k -> new HashSet<>()).add(a.substring(6) + "/");
            for (String at : done) {
                for (String a : acts) if (a.startsWith("take:")) need(at, StorySystem.id(a.substring(5)), StorySystem.amount(a.substring(5)));
                for (JsonObject when : List.of(obj(node, "when"), obj(o, "when")))
                    for (String k : when.keySet()) if (k.startsWith("item:") && integer(when, k, 0) > 0) need(at, k.substring(5), integer(when, k, 1));
            }
            Set<String> tied = new HashSet<>(done);
            steps(npc, node, tied, new HashSet<>());
            for (String at : tied) acts.forEach(a -> gift(at, new JsonObject(), a, false));
        })));
        // What is used up on the way is lent, not given.
        Set<String> lent = new HashSet<>();
        NEEDS.forEach((at, l) -> l.replaceAll(n -> {
            lent.add(n.item);
            if (n.proof == null || begun.getOrDefault(n.item, Set.of()).contains(at.substring(0, at.indexOf('/') + 1))) return new Need(n.item, n.n, null);
            if (JAVA.get(at) == n) return n;
            Set<String> proof = new HashSet<>(n.proof);
            for (Gift g : GIFTS) if (g.item.equals(n.item) && !g.at.equals(at)) proof.add(g.at);
            return new Need(n.item, n.n, proof);
        }));
        GIFTS.removeIf(g -> lent.contains(g.item));
        for (int i = 1; i < 7; i++) gift("seventh_expedition:seven_wheels/six", new JsonObject(), "give:seventh_expedition:wheel_" + i + "*1", true);
        all("votes").forEach((id, v) -> obj(v, "do").keySet().forEach(key -> strings(obj(v, "do"), key).forEach(a -> {
            if (personal(a)) GIFTS.add(new Gift("vote:" + id + "=" + key, new JsonObject(), a, a.startsWith("give:") ? StorySystem.id(a.substring(5)) : ""));
        })));
    }

    /** Steps of the same quest before this one that had the thing in hand. */
    private static Set<String> had(String at, String item, int n) {
        Set<String> out = new HashSet<>();
        String quest = at.substring(0, at.indexOf('/'));
        for (JsonObject s : objects(get("quests", quest), "steps")) {
            if (at.equals(quest + "/" + str(s, "id", ""))) break;
            Quests.Goal g = Quests.goal(s);
            if ((g.kind().equals("have") || g.kind().equals("bring")) && g.id().equals(item) && g.n() >= n) out.add(quest + "/" + str(s, "id", ""));
        }
        return out;
    }

    private static void need(String at, String item, int n) {
        if (!Rescue.unique(item)) return;
        List<Need> l = NEEDS.computeIfAbsent(at, k -> new ArrayList<>());
        if (l.stream().noneMatch(x -> x.item.equals(item))) l.add(new Need(item, n, had(at, item, n)));
    }

    static boolean personal(String action) {
        return action.startsWith("give:") || action.startsWith("flag:");
    }

    private static void gift(String at, JsonObject when, String action, boolean step) {
        if (action.startsWith("flag:") && (step || action.startsWith("flag:ability_"))) GIFTS.add(new Gift(at, when, action, ""));
        if (!action.startsWith("give:")) return;
        String item = StorySystem.id(action.substring(5));
        if (Rescue.unique(item)) GIFTS.add(new Gift(at, when, action, item));
    }

    /** The quest steps during which a talk can come to this page. */
    private static void steps(JsonObject npc, JsonObject node, Set<String> out, Set<String> been) {
        String name = str(node, "name", "");
        obj(node, "when").entrySet().forEach(e -> {
            if (e.getKey().startsWith("quest:") && e.getValue().isJsonPrimitive() && e.getValue().getAsString().startsWith("step:")) out.add(e.getKey().substring(6) + "/" + e.getValue().getAsString().substring(5));
        });
        if (name.isEmpty() || !been.add(name)) return;
        for (JsonObject from : objects(npc, "talk")) if (objects(from, "ask").stream().anyMatch(o -> str(o, "goto", "").equals(name))) steps(npc, from, out, been);
    }

    static List<Need> needs(String quest, JsonObject step) {
        return NEEDS.getOrDefault(quest + "/" + str(step, "id", ""), List.of());
    }

    static boolean known(Save save, Need need) {
        return need.proof == null || need.proof.stream().anyMatch(at -> done(save, at));
    }

    private static boolean done(Save save, String at) {
        if (at.startsWith("vote:")) return at.substring(at.indexOf('=') + 1).equals(save.votes.get(at.substring(5, at.indexOf('='))));
        int cut = at.indexOf('/');
        Save.Quest q = save.quests.get(at.substring(0, cut));
        return q != null && q.steps.contains(at.substring(cut + 1));
    }

    static void second(ServerPlayer p) {
        check(p, false);
    }

    /** anywhere: also when the player is in another world than the open step. */
    static void check(ServerPlayer p, boolean anywhere) {
        if (!p.isAlive() || p.isSpectator() || Worldkeepers.ns(p.level()).equals("night_shift")) return;
        Save save = Save.of(p.server);
        Map<String, List<Need>> open = new HashMap<>();
        save.quests.forEach((id, q) -> Quests.open(get("quests", id), q).forEach(s -> open.put(id + "/" + str(s, "id", ""), needs(id, s))));
        CompoundTag lent = Keeper.of(p).sub("lent");
        for (String item : List.copyOf(lent.getAllKeys())) {
            CompoundTag t = lent.getCompound(item);
            if (open.containsKey(t.getString("at"))) continue;
            lent.remove(item);
            StorySystem.take(p, item, Math.min(t.getInt("n"), StorySystem.count(p, item)));
        }
        List<String> loan = new ArrayList<>(), got = new ArrayList<>();
        open.forEach((at, needs) -> {
            String ns = at.substring(0, at.indexOf(':'));
            if (anywhere || ns.equals("links") || Worldkeepers.dimension(ns) == p.level().dimension()) for (Need n : needs) lend(p, save, lent, at, n, loan);
        });
        for (Gift g : GIFTS) if (done(save, g.at) && Facts.test(g.when, p)) share(p, g, got);
        if (!loan.isEmpty()) StorySystem.toast(p, "late", "On loan", "The next step needs this. Somebody had a spare.", loan);
        if (!got.isEmpty()) StorySystem.toast(p, "late", "Your share", "The others had theirs before you came.", got);
    }

    private static void lend(ServerPlayer p, Save save, CompoundTag lent, String at, Need need, List<String> loan) {
        // One loan for a step. Whoever loses that too has the button "I am stuck".
        if (lent.contains(need.item) || !known(save, need)) return;
        int miss = Rescue.missing(p, need);
        if (miss <= 0) return;
        CompoundTag t = new CompoundTag();
        t.putString("at", at);
        t.putInt("n", miss);
        lent.put(need.item, t);
        StorySystem.give(p, StorySystem.stack(need.item + "*" + miss));
        loan.add(need.item);
    }

    /** What a vote brings, to everybody who is there. */
    static void voted(ServerPlayer p, String vote, String choice) {
        for (Gift g : GIFTS) if (g.at.equals("vote:" + vote + "=" + choice)) share(p, g, new ArrayList<>());
    }

    private static void share(ServerPlayer p, Gift g, List<String> got) {
        CompoundTag paid = Keeper.of(p).sub("paid");
        String key = "share|" + g.at + "|" + g.action;
        if (paid.contains(key)) return;
        paid.putBoolean(key, true);
        if (g.item.isEmpty()) {
            if (!Keeper.of(p).flag(g.action.substring(5))) Hooks.run(p, List.of(g.action));
            return;
        }
        boolean vote = g.at.startsWith("vote:");
        // Keys open nothing any more once the story of their world is over.
        boolean over = !vote && str(get("items", g.item), "kind", "").equals("key") && !Facts.get(p.server, g.at.substring(0, g.at.indexOf(':')) + ":resolution").equals(Facts.UNKNOWN);
        if (over || Rescue.unique(g.item) && (Keeper.of(p).sub("had").contains(g.item) || Rescue.owns(p, g.item))) return;
        Hooks.run(p, List.of(g.action));
        got.add(g.item);
    }
}
