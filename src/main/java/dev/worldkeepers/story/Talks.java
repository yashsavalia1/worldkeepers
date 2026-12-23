package dev.worldkeepers.story;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.*;

import static dev.worldkeepers.core.Content.*;

/** Conversations and shops. Each player talks alone, the world goes on. */
public final class Talks {
    /** waiting: quest steps that this talk finishes when it ends. */
    private static final class Session {
        final String npc;
        final int entity;
        final List<String[]> waiting;
        List<JsonObject> shown = List.of();
        /** The conditions under which this page was reached. */
        List<JsonObject> needs = List.of();
        final Set<String> read = new HashSet<>();

        Session(String npc, int entity, List<String[]> waiting) {
            this.npc = npc;
            this.entity = entity;
            this.waiting = waiting;
        }
    }

    private static final Map<UUID, Session> TALK = new HashMap<>(), SHOP = new HashMap<>();
    private static final int MAX_ANSWERS = 4;

    private Talks() {}

    /** Returns the page the player sees, or null if nobody is there. entity -1: talk without a body. */
    public static JsonObject open(ServerPlayer p, String npcId, int entity) {
        JsonObject npc = get("npcs", npcId);
        if (npc == null) return null;
        close(p);
        Keeper.of(p).sub("met").putBoolean(npcId, true);
        // A page about something the player brings comes before the hands are empty.
        JsonObject brought = first(p, npc);
        if (brought != null && !obj(brought, "when").toString().contains("\"item:")) brought = null;
        Quests.deliver(p, npcId);
        Session s = new Session(npcId, entity, Quests.waiting(p.server, npcId));
        TALK.put(p.getUUID(), s);
        StorySystem.dirty();
        JsonObject node = brought == null ? first(p, npc) : brought;
        s.needs = node == null || !Facts.test(obj(node, "when"), p) ? List.of() : List.of(obj(node, "when"));
        return show(p, s, npc, node);
    }

    /** The first unnamed node whose condition holds. Only talk about how a world or the story ended, or about a quest that is over, gives way to a later node that offers something or that an open quest waits for. */
    static JsonObject first(ServerPlayer p, JsonObject npc) {
        for (var e : Save.of(p.server).quests.entrySet()) for (JsonObject s : Quests.open(get("quests", e.getKey()), e.getValue())) {
            var g = Quests.goal(s);
            String who = str(npc, "id", "");
            boolean brings = g.kind().equals("bring") && g.extra().equals(who) && StorySystem.count(p, g.id()) >= g.n();
            if (!s.has("words") || !brings && !g.signal().equals("talk:" + who)) continue;
            JsonObject own = new JsonObject(), has = new JsonObject();
            if (brings) has.addProperty("item:" + g.id(), g.n());
            own.add("when", has);
            own.add("text", s.get("words"));
            return own;
        }
        JsonObject found = null;
        for (JsonObject n : objects(npc, "talk")) {
            if (!str(n, "name", "").isEmpty() || !Facts.test(obj(n, "when"), p)) continue;
            if (found == null && !obj(n, "when").isEmpty() && !ended(n)) return n;
            if (!Quests.offer(p, npc, n).isEmpty() || Quests.waits(p, npc, n) || obj(n, "when").toString().contains("\"step:")) return n;
            if (found == null) found = n;
        }
        // Behind talk about the end may be the only way to a thing an open step needs.
        if (found != null && ended(found) && giftNeeded(p, npc)) {
            for (JsonObject n : objects(npc, "talk")) {
                if (!str(n, "name", "").isEmpty() || !Facts.test(obj(n, "when"), p) || ended(n)) continue;
                return n;
            }
        }
        return found;
    }

    private static boolean ended(JsonObject node) {
        return obj(node, "when").toString().matches("\\{\"([a-z_]+:(resolution|ending)\":(\\[[^]]*]|[^,{]*)|quest:[a-z0-9_:]+\":\"done\")}");
    }

    /** True when an open have or bring still wants an item this person can hand over. */
    private static boolean giftNeeded(ServerPlayer p, JsonObject npc) {
        Set<String> gifts = new HashSet<>();
        for (JsonObject n : objects(npc, "talk")) for (JsonObject o : objects(n, "ask")) {
            if (!Facts.test(obj(o, "when"), p)) continue;
            for (String a : strings(o, "do")) if (a.startsWith("give:")) gifts.add(StorySystem.id(a.substring(5)));
        }
        if (gifts.isEmpty()) return false;
        for (var e : Save.of(p.server).quests.entrySet()) {
            for (JsonObject s : Quests.open(get("quests", e.getKey()), e.getValue())) {
                Quests.Goal g = Quests.goal(s);
                if ((g.kind().equals("have") || g.kind().equals("bring")) && gifts.contains(g.id()) && StorySystem.count(p, g.id()) < g.n()) return true;
            }
        }
        return false;
    }

    static JsonObject named(JsonObject npc, String name) {
        if (!name.isEmpty()) for (JsonObject n : objects(npc, "talk")) if (str(n, "name", "").equals(name)) return n;
        return null;
    }

    private static JsonObject show(ServerPlayer p, Session s, JsonObject npc, JsonObject node) {
        List<String> text = node == null ? strings(npc, "idle") : strings(node, "text");
        if (node == null) text = List.of(text.isEmpty() ? "..." : text.get(p.getRandom().nextInt(text.size())));
        List<JsonObject> shown = new ArrayList<>();
        if (node != null) for (JsonObject o : objects(node, "ask")) if (shown.size() < MAX_ANSWERS && Facts.test(obj(o, "when"), p)) shown.add(o);
        boolean opening = node == null || str(node, "name", "").isEmpty();
        if (opening && shown.size() < MAX_ANSWERS && !list(npc, "shop").isEmpty() && !list(npc, "talk").toString().contains("\"shop\"")) {
            shown.add(answer("What do you have for sale?", "shop"));
            if (shown.size() == 1) shown.add(answer("Goodbye."));
        }
        s.shown = shown;
        if (!opening) s.read.add(str(node, "name", ""));
        JsonObject page = person(s, npc);
        page.addProperty("text", String.join(" ", text));
        JsonArray ask = new JsonArray();
        for (JsonObject o : shown) {
            JsonObject a = new JsonObject();
            a.addProperty("text", str(o, "text", ""));
            String icon = "";
            for (String d : strings(o, "do")) icon = d.startsWith("start:") ? "!" : d.equals("shop") ? "$" : d.startsWith("vote:") ? "?" : icon;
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

    private static JsonObject person(Session s, JsonObject npc) {
        JsonObject o = new JsonObject();
        o.addProperty("npc", s.npc);
        o.addProperty("entity", s.entity);
        o.addProperty("name", str(npc, "name", ""));
        o.addProperty("job", str(npc, "job", ""));
        o.addProperty("voice", num(npc, "voice", 1));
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
        JsonObject next = named(npc, str(o, "goto", ""));
        // What an action was paid with is gone on purpose, so only a plain step on carries its condition along.
        if (next != null) {
            s.needs = actions.isEmpty() ? List.of(obj(o, "when"), obj(next, "when")) : List.of(obj(next, "when"));
            return show(p, s, npc, next);
        }
        close(p);
        return null;
    }

    /** Talking or voting. */
    public static boolean busy(ServerPlayer p) {
        return TALK.containsKey(p.getUUID()) || Votes.voting(p);
    }

    /** Whoever gets something for it pays all of it. A plain hand-in may be shared between friends. */
    private static boolean affords(ServerPlayer p, List<String> actions) {
        if (actions.stream().noneMatch(a -> a.startsWith("flag:") || a.startsWith("give:"))) return true;
        Map<String, Integer> costs = new HashMap<>();
        for (String a : actions) if (a.startsWith("take:")) costs.merge(StorySystem.id(a.substring(5)), StorySystem.amount(a.substring(5)), Integer::sum);
        return costs.entrySet().stream().allMatch(c -> StorySystem.count(p, c.getKey()) >= c.getValue());
    }

    /** A talk counts for the story when it came to its end. Whoever leaves in the middle can have it again. */
    public static void close(ServerPlayer p) {
        Session s = TALK.remove(p.getUUID());
        if (s == null) return;
        StoryNet.send(p, "talkend", new JsonObject());
        if (s.shown.stream().noneMatch(o -> matters(s, o, new HashSet<>(s.read)))) Quests.talked(p, s.waiting);
    }

    /** An answer that does something, or leads to an unread page where one does. Questions that only bring more words may stay unasked. */
    private static boolean matters(Session s, JsonObject answer, Set<String> seen) {
        if (strings(answer, "do").stream().anyMatch(a -> !a.equals("shop"))) return true;
        String next = str(answer, "goto", "");
        if (next.isEmpty() || !seen.add(next)) return false;
        return objects(get("npcs", s.npc), "talk").stream().filter(n -> str(n, "name", "").equals(next)).flatMap(n -> objects(n, "ask").stream()).anyMatch(o -> matters(s, o, seen));
    }

    static void shop(ServerPlayer p) {
        Session s = TALK.get(p.getUUID());
        JsonObject npc = s == null ? null : get("npcs", s.npc);
        if (npc == null || list(npc, "shop").isEmpty()) return;
        SHOP.put(p.getUUID(), s);
        JsonObject o = person(s, npc);
        o.add("trades", list(npc, "shop"));
        StoryNet.send(p, "shop", o);
    }

    /** Returns how often the trade was made. */
    public static int buy(ServerPlayer p, int i, int times) {
        Session s = SHOP.get(p.getUUID());
        if (s == null || far(p, s)) return 0;
        JsonArray trades = list(get("npcs", s.npc), "shop");
        if (i < 0 || i >= trades.size()) return 0;
        String pay = trades.get(i).getAsJsonArray().get(0).getAsString(), get = trades.get(i).getAsJsonArray().get(1).getAsString();
        String id = StorySystem.id(pay);
        int price = StorySystem.amount(pay), done = Math.min(Math.clamp(times, 0, 64), StorySystem.count(p, id) / price);
        if (done == 0) return 0;
        StorySystem.take(p, id, price * done);
        for (int k = 0; k < done; k++) StorySystem.give(p, StorySystem.stack(get));
        StorySystem.sound(p, "sfx.coin", 1);
        return done;
    }

    private static boolean far(ServerPlayer p, Session s) {
        Entity e = s.entity < 0 ? p : p.level().getEntity(s.entity);
        return e == null || e.distanceToSqr(p) > 144;
    }

    /** Whether this player has the talk or the shop of this person open. */
    public static boolean with(Player p, Entity who) {
        return java.util.stream.Stream.of(TALK, SHOP).map(m -> m.get(p.getUUID())).anyMatch(s -> s != null && s.entity == who.getId());
    }

    static void forget(UUID player) {
        TALK.remove(player);
        SHOP.remove(player);
    }

    static void clear() {
        TALK.clear();
        SHOP.clear();
    }
}
