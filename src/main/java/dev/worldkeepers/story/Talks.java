package dev.worldkeepers.story;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.economy.Shops;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.*;

import static dev.worldkeepers.core.Content.*;

/** Conversations. Each player talks alone, the world goes on. People of the plan say what their quests say, everybody else has written pages. */
public final class Talks {
    private static final class Session {
        final String npc;
        final int entity;
        List<JsonObject> shown = List.of();
        /** The conditions under which this page was reached. */
        List<JsonObject> needs = List.of();

        Session(String npc, int entity) {
            this.npc = npc;
            this.entity = entity;
        }
    }

    private static final Map<UUID, Session> TALK = new HashMap<>();
    private static final int MAX_ANSWERS = 4;

    private Talks() {}

    /** Returns the page the player sees, or null if nobody is there. entity -1: talk without a body. */
    public static JsonObject open(ServerPlayer p, String npcId, int entity) {
        JsonObject npc = get("npcs", npcId);
        if (npc == null) return null;
        close(p);
        Keeper.of(p).sub("met").putBoolean(npcId, true);
        Session s = new Session(npcId, entity);
        TALK.put(p.getUUID(), s);
        StorySystem.dirty();
        JsonObject node = npc.has("plan") ? page(p, npc) : first(p, npc);
        s.needs = node == null || !Facts.test(obj(node, "when"), p) ? List.of() : List.of(obj(node, "when"));
        return show(p, s, npc, node);
    }

    // ------------------------------------------------------------ people of the plan

    /** "ns/person", as in the plan. */
    private static String person(JsonObject npc) {
        String id = str(npc, "id", "");
        return npc.has("plan") ? id.substring(0, id.indexOf(':')) + "/" + str(npc, "plan", "") : id;
    }

    /** The open task that this person has words or gifts of its own for, or null. */
    static JsonObject words(ServerPlayer p, String npc) {
        for (JsonObject q : Quests.open(p)) if (str(q, "giver", "").equals(npc)) {
            List<JsonObject> left = Quests.left(q, Quests.get(p, q));
            if (!left.isEmpty() && left.getFirst().has("say")) return left.getFirst();
        }
        return null;
    }

    private static List<JsonObject> by(List<JsonObject> quests, String npc) {
        return quests.stream().filter(q -> str(q, "giver", "").equals(npc)).toList();
    }

    /** Thanks for what is done, then the first of: a gift for an open task, a new quest, what is still to do, a word about the day. */
    private static JsonObject page(ServerPlayer p, JsonObject npc) {
        String id = str(npc, "id", "");
        List<String> text = new ArrayList<>();
        List<JsonObject> ask = new ArrayList<>();
        CompoundTag thanked = Keeper.of(p).sub("thanked");
        String thanks = "";
        for (JsonObject q : all("quests").values()) if (str(q, "giver", "").equals(id) && Quests.done(p, str(q, "id", ""))) {
            if (!thanked.getBoolean(str(q, "id", ""))) thanks = str(q, "thanks", "");
            thanked.putBoolean(str(q, "id", ""), true);
            JsonObject ever = obj(q, "ever");
            if (!ever.isEmpty()) ask.add(answer(str(ever, "text", ""), "ever:" + str(q, "id", "")));
        }
        if (!thanks.isEmpty()) text.add(thanks);
        JsonObject words = words(p, id);
        List<JsonObject> news = by(Quests.offers(p), id), open = by(Quests.open(p), id);
        if (words != null) {
            text.add(str(words, "say", ""));
            ask.addAll(0, objects(words, "ask"));
        } else if (!news.isEmpty()) {
            JsonObject q = news.getFirst();
            text.add(str(q, "why", "") + "\n" + tasks(p, objects(q, "steps")) + gives(p, q));
            ask.add(0, answer("I will do it.", "start:" + str(q, "id", "")));
            ask.add(1, answer("Not now."));
        } else if (!open.isEmpty()) {
            JsonObject q = open.getFirst();
            text.add((thanks.isEmpty() ? str(q, "why", "") + "\n" : "") + tasks(p, Quests.left(q, Quests.get(p, q))));
        } else if (thanks.isEmpty()) text.add(strings(npc, "idle").isEmpty() ? "Hello!" : strings(npc, "idle").getFirst());
        // Whoever lives outside the town is mentioned as long as they have something new.
        if (words == null && news.isEmpty()) strings(npc, "tips").stream().filter(t -> Quests.offers(p).stream().anyMatch(q -> t.contains(str(get("npcs", str(q, "giver", "")), "name", "?")))).findFirst().ifPresent(text::add);
        if (Shops.has(p, person(npc))) ask.add(answer("What do you have for sale?", "shop"));
        // Lessons of the trades, see TradesSystem.lines().
        for (JsonObject n : objects(npc, "talk")) if (str(n, "name", "").isEmpty()) for (JsonObject a : objects(n, "ask")) if (Facts.test(obj(a, "when"), p)) ask.add(a);
        if (words == null && news.isEmpty()) ask.add(answer("Bye."));
        JsonObject node = new JsonObject();
        JsonArray t = new JsonArray(), a = new JsonArray();
        t.add(String.join("\n", text));
        ask.forEach(a::add);
        node.add("text", t);
        node.add("ask", a);
        return node;
    }

    private static String tasks(ServerPlayer p, List<JsonObject> steps) {
        return String.join("\n", steps.stream().map(s -> "- " + Summons.text(p, s)).toList());
    }

    private static String gives(ServerPlayer p, JsonObject quest) {
        String more = String.join(" and ", Quests.extras(quest).stream().map(x -> x.clazz().equals(dev.worldkeepers.core.Keeper.of(p).tag().getString("class")) ? x.name() : "a free pull on the Weapon Banner").toList()), gives = str(quest, "gives", "");
        if (gives.isEmpty() && more.isEmpty()) return "";
        return "\nFor you: " + (gives.isEmpty() || more.isEmpty() ? gives + more : gives + ", and " + more) + (gives.endsWith(".") ? "" : ".");
    }

    /** What somebody has for you since their quest is done: once a day, or for something in return. */
    static void ever(ServerPlayer p, String quest) {
        JsonObject ever = obj(get("quests", quest), "ever");
        if (ever.isEmpty() || !Quests.done(p, quest)) return;
        String cost = str(ever, "cost", ""), item = str(ever, "item", ""), name = Quests.speaker;
        long day = p.server.overworld().getDayTime() / 24000 + 1;
        CompoundTag given = Keeper.of(p).sub("ever");
        String no = !cost.isEmpty() ? StorySystem.count(p, cost) > 0 ? "" : "You have no " + Quests.low(StorySystem.stack(cost).getHoverName().getString()) + " with you."
                : given.getLong(quest) != day ? "" : "You had yours today. Come back tomorrow.";
        if (no.isEmpty()) {
            if (cost.isEmpty()) given.putLong(quest, day);
            else StorySystem.take(p, cost, 1);
            Quests.reward(p, List.of(item));
        }
        Hooks.run(p, List.of("say:" + (no.isEmpty() ? "Here you are!" : no)));
    }

    // ------------------------------------------------------------ written pages

    /** The first unnamed node whose condition holds. */
    private static JsonObject first(ServerPlayer p, JsonObject npc) {
        return objects(npc, "talk").stream().filter(n -> str(n, "name", "").isEmpty() && Facts.test(obj(n, "when"), p)).findFirst().orElse(null);
    }

    private static JsonObject named(JsonObject npc, String name) {
        if (!name.isEmpty()) for (JsonObject n : objects(npc, "talk")) if (str(n, "name", "").equals(name)) return n;
        return null;
    }

    private static JsonObject show(ServerPlayer p, Session s, JsonObject npc, JsonObject node) {
        List<String> text = node == null ? strings(npc, "idle") : strings(node, "text");
        if (node == null) text = List.of(text.isEmpty() ? "..." : text.get(p.getRandom().nextInt(text.size())));
        List<JsonObject> shown = new ArrayList<>();
        if (node != null) for (JsonObject o : objects(node, "ask")) if (shown.size() < MAX_ANSWERS && Facts.test(obj(o, "when"), p)) shown.add(o);
        if (!npc.has("plan") && (node == null || str(node, "name", "").isEmpty()) && shown.size() < MAX_ANSWERS && Shops.has(p, person(npc)) && !list(npc, "talk").toString().contains("\"shop\"")) {
            shown.add(answer("What do you have for sale?", "shop"));
            if (shown.size() == 1) shown.add(answer("Goodbye."));
        }
        s.shown = shown;
        JsonObject page = new JsonObject();
        page.addProperty("npc", s.npc);
        page.addProperty("entity", s.entity);
        page.addProperty("name", str(npc, "name", ""));
        page.addProperty("job", str(npc, "job", ""));
        page.addProperty("voice", num(npc, "voice", 1));
        page.addProperty("text", String.join(" ", text));
        JsonArray ask = new JsonArray();
        for (JsonObject o : shown) {
            JsonObject a = new JsonObject();
            a.addProperty("text", str(o, "text", ""));
            String icon = "";
            for (String d : strings(o, "do")) icon = d.startsWith("start:") ? "!" : d.equals("shop") ? "$" : icon;
            a.addProperty("icon", icon);
            ask.add(a);
        }
        page.add("ask", ask);
        StoryNet.send(p, "talk", page);
        return page;
    }

    private static JsonObject answer(String text, String... actions) {
        JsonObject o = new JsonObject();
        o.addProperty("text", text);
        JsonArray run = new JsonArray();
        for (String a : actions) run.add(a);
        o.add("do", run);
        return o;
    }

    /** Returns the next page, or null when the talk is over. */
    public static JsonObject answer(ServerPlayer p, int i) {
        Session s = TALK.get(p.getUUID());
        if (s == null) return null;
        if (i < 0 || i >= s.shown.size() || far(p, s)) {
            close(p);
            return null;
        }
        JsonObject o = s.shown.get(i), npc = get("npcs", s.npc);
        List<String> actions = strings(o, "do");
        // The page may be old: what was true when it was shown has to be true still.
        boolean pays = actions.stream().anyMatch(a -> a.startsWith("take:"));
        if (!p.isAlive() || !Facts.test(obj(o, "when"), p) || pays && !(s.needs.stream().allMatch(w -> Facts.test(w, p)) && affords(p, actions))) {
            close(p);
            return null;
        }
        s.shown = List.of();
        String old = Quests.speaker;
        Quests.speaker = str(npc, "name", "");
        Hooks.run(p, actions);
        Quests.speaker = old;
        // Whoever has two things to ask for asks for the second one right away.
        if (actions.stream().anyMatch(a -> a.startsWith("start:")) && npc.has("plan") && !by(Quests.offers(p), s.npc).isEmpty()) return show(p, s, npc, page(p, npc));
        JsonObject next = named(npc, str(o, "goto", ""));
        // What an action was paid with is gone on purpose, so only a plain step on carries its condition along.
        if (next != null) {
            s.needs = actions.isEmpty() ? List.of(obj(o, "when"), obj(next, "when")) : List.of(obj(next, "when"));
            return show(p, s, npc, next);
        }
        close(p);
        return null;
    }

    public static boolean busy(ServerPlayer p) {
        return TALK.containsKey(p.getUUID());
    }

    /** Whoever gets something for it pays all of it. A plain hand-in may be shared between friends. */
    private static boolean affords(ServerPlayer p, List<String> actions) {
        if (actions.stream().noneMatch(a -> a.startsWith("flag:") || a.startsWith("give:"))) return true;
        Map<String, Integer> costs = new HashMap<>();
        for (String a : actions) if (a.startsWith("take:")) costs.merge(StorySystem.id(a.substring(5)), StorySystem.amount(a.substring(5)), Integer::sum);
        return costs.entrySet().stream().allMatch(c -> StorySystem.count(p, c.getKey()) >= c.getValue());
    }

    public static void close(ServerPlayer p) {
        if (TALK.remove(p.getUUID()) != null) StoryNet.send(p, "talkend", new JsonObject());
    }

    static void shop(ServerPlayer p) {
        Session s = TALK.get(p.getUUID());
        if (s == null) return;
        String who = person(get("npcs", s.npc));
        close(p);
        Shops.open(p, who);
    }

    private static boolean far(ServerPlayer p, Session s) {
        Entity e = s.entity < 0 ? p : p.level().getEntity(s.entity);
        return e == null || e.distanceToSqr(p) > 144;
    }

    /** Whether this player is talking to this person. */
    public static boolean with(Player p, Entity who) {
        Session s = TALK.get(p.getUUID());
        return s != null && s.entity == who.getId();
    }

    static void forget(UUID player) {
        TALK.remove(player);
    }

    static void clear() {
        TALK.clear();
    }
}
