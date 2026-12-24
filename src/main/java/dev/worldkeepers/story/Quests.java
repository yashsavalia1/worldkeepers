package dev.worldkeepers.story;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.Extras;
import dev.worldkeepers.core.*;
import dev.worldkeepers.dungeon.Dungeons;
import dev.worldkeepers.economy.Income;
import dev.worldkeepers.economy.Marks;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.skills.SkillSystem;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.*;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Stream;

import static dev.worldkeepers.core.Content.*;

/** The quests of the plan, made into data by tools/bridge_quests.py. They belong to the save: everybody online moves them forward, everybody gets the reward once. */
public final class Quests {
    /** Things to do that can happen again and so are no quests, in the form of a {@link #journal} entry. */
    public static final List<Function<ServerPlayer, List<JsonObject>>> ALSO = new ArrayList<>();
    /** World to a function that sends somebody to another place first, for example to a bridge that is not built yet. */
    public static final Map<String, BiFunction<ServerPlayer, GlobalPos, GlobalPos>> DETOUR = new HashMap<>();
    /** Where a step leads right now, for things that move, by "quest id step id". null: its pin. */
    public static final Map<String, Function<ServerPlayer, GlobalPos>> MOVES = new HashMap<>();

    /** The first thing a step waits for, for pages that name items. kind: have or signal. extra is always empty and goes with LastMigrationTests. */
    public record Goal(String kind, String id, int n, String extra) {}

    /** One thing a step waits for. One of keys is enough. See tools/bridge_quests.py for the kinds. */
    record Want(List<String> keys, int n) {}

    private static final Map<String, List<Want>> WANTS = new HashMap<>();
    /** Everything any quest waits for. */
    static final Set<String> WANTED = new HashSet<>();
    private static final Map<String, Map<UUID, Integer>> TICK = new HashMap<>();
    /** Players who were dead when a quest ended. Whoever leaves meanwhile is paid at the next login. */
    private static final Set<UUID> OWED = new HashSet<>();
    private static int tick;
    private static boolean busy, again;
    static String speaker = "";

    private Quests() {}

    /** Call after content changed. */
    public static void index() {
        WANTS.clear();
        WANTED.clear();
        all("quests").values().forEach(q -> objects(q, "steps").forEach(s -> wants(q, s).forEach(w -> WANTED.addAll(w.keys))));
        Counts.index();
    }

    static List<Want> wants(JsonObject quest, JsonObject step) {
        return WANTS.computeIfAbsent(str(quest, "id", "") + " " + str(step, "id", ""), k -> strings(step, "want").stream().map(w -> {
            int star = w.lastIndexOf('*');
            return new Want(List.of((star < 0 ? w : w.substring(0, star)).split("\\|")), star < 0 ? 1 : Integer.parseInt(w.substring(star + 1)));
        }).toList());
    }

    public static Goal goal(JsonObject step) {
        String text = str(step, "goal", "signal:?"), id = text.substring(text.indexOf(':') + 1);
        return new Goal(text.substring(0, text.indexOf(':')), StorySystem.id(id), StorySystem.amount(id), "");
    }

    // ------------------------------------------------------------ what is open for whom

    private static boolean own(JsonObject quest) {
        return flag(quest, "own", false);
    }

    private static Save.Book book(ServerPlayer p, JsonObject quest) {
        Save save = Save.of(p.server);
        return own(quest) ? save.own(p) : save.all;
    }

    /** The state of a quest for this player, null before it has begun. */
    static Save.Quest get(ServerPlayer p, JsonObject quest) {
        return quest == null ? null : book(p, quest).quests.get(str(quest, "id", ""));
    }

    static boolean done(ServerPlayer p, String id) {
        Save.Quest q = get(p, Content.get("quests", id));
        return q != null && q.done;
    }

    /** All quests that have begun and are not done, for this player: first what they have to do alone. */
    static List<JsonObject> open(ServerPlayer p) {
        Save save = Save.of(p.server);
        return Stream.of(save.own(p), save.all).flatMap(b -> b.quests.entrySet().stream()).filter(e -> !e.getValue().done).map(e -> Content.get("quests", e.getKey())).filter(Objects::nonNull).toList();
    }

    /** Quests of the world this player is in that nobody has taken yet, main quests first. */
    public static List<JsonObject> offers(ServerPlayer p) {
        String ns = Worldkeepers.ns(p.level());
        return objects(file(ns), "quests").stream().filter(q -> get(p, q) == null && available(p, q)).sorted(Comparator.comparing(q -> !main(q))).toList();
    }

    private static boolean main(JsonObject quest) {
        return str(quest, "cat", "").equals("main");
    }

    private static boolean available(ServerPlayer p, JsonObject quest) {
        return strings(quest, "after").stream().allMatch(b -> done(p, b));
    }

    /** new, locked (something else comes first), done, or the open steps: "step:1|step:2". */
    public static String state(ServerPlayer p, String id) {
        JsonObject json = Content.get("quests", id);
        if (json == null) return "locked";
        Save.Quest q = get(p, json);
        if (q != null) return q.done ? "done" : String.join("|", left(json, q).stream().map(s -> "step:" + str(s, "id", "")).toList());
        return available(p, json) ? "new" : "locked";
    }

    static List<JsonObject> left(JsonObject json, Save.Quest q) {
        return objects(json, "steps").stream().filter(s -> !q.steps.contains(str(s, "id", ""))).toList();
    }

    // ------------------------------------------------------------ taking a quest

    /** Hands out a quest. Nothing happens when it is not its turn. */
    public static void start(ServerPlayer by, String id) {
        JsonObject json = Content.get("quests", id);
        if (json == null) {
            Worldkeepers.LOG.error("There is no quest {}", id);
            return;
        }
        if (get(by, json) != null || !available(by, json)) return;
        book(by, json).quests.put(id, new Save.Quest());
        Save.of(by.server).setDirty();
        for (ServerPlayer p : own(json) ? List.of(by) : List.copyOf(by.server.getPlayerList().getPlayers())) {
            ahead(p, json);
            JsonObject now = Content.get("quests", Keeper.of(p).tag().getString("tracked"));
            Save.Quest old = get(p, now);
            if (old == null || old.done || main(json) && !main(now)) track(p, id);
            StorySystem.toast(p, "start", str(json, "name", id), "", rewards(json));
        }
        check(by.server);
    }

    /** What somebody gets before a quest starts, once. */
    private static void ahead(ServerPlayer p, JsonObject json) {
        CompoundTag paid = Keeper.of(p).sub("paid");
        String key = str(json, "id", "") + "/before";
        if (paid.getBoolean(key) || p.isDeadOrDying() || list(json, "before").isEmpty()) return;
        paid.putBoolean(key, true);
        reward(p, strings(json, "before"));
    }

    public static void track(ServerPlayer p, String id) {
        if (!follows(p, id)) return;
        Keeper.of(p).tag().putString("tracked", id);
        StorySystem.dirty();
    }

    private static boolean follows(ServerPlayer p, String id) {
        JsonObject json = Content.get("quests", id);
        if (json == null) return also(p).anyMatch(o -> str(o, "id", "").equals(id));
        Save.Quest q = get(p, json);
        return q == null ? available(p, json) : !q.done;
    }

    private static Stream<JsonObject> also(ServerPlayer p) {
        return ALSO.stream().flatMap(f -> f.apply(p).stream());
    }

    /** The light goes on to what comes next when the old one is done or gone: main before side, this world before others. */
    static void follow(ServerPlayer p) {
        String now = Keeper.of(p).tag().getString("tracked"), next = next(p);
        if (next != null && !follows(p, now)) track(p, next);
    }

    /** What this player should do next, or null. */
    static String next(ServerPlayer p) {
        String here = Worldkeepers.ns(p.level());
        List<JsonObject> open = open(p), offers = offers(p);
        return Stream.of(open.stream().filter(q -> own(q) && main(q)), open.stream().filter(q -> main(q) && world(q).equals(here)), offers.stream().filter(Quests::main), open.stream().filter(Quests::main), open.stream(), offers.stream())
                .flatMap(s -> s).map(q -> str(q, "id", "")).findFirst().orElse(null);
    }

    /** The world a quest belongs to. The portals between two groups of worlds stand in the Workshop. */
    static String world(JsonObject quest) {
        String giver = str(quest, "giver", ":");
        return giver.substring(0, giver.indexOf(':'));
    }

    // ------------------------------------------------------------ counting

    /** Only these start at zero when the quest begins. Everything else counts from before. */
    private static boolean fresh(String key) {
        return key.startsWith("kill:") || key.startsWith("did:") || key.startsWith("in:");
    }

    private static int value(Save.Book b, Save.Quest q, String step, String key) {
        if (fresh(key)) return q == null ? 0 : q.have.getOrDefault(step + " " + key, 0);
        int n = b.seen.getOrDefault(key, 0);
        if (key.startsWith("got:")) for (String made : List.of("craft:", "made:")) n = Math.max(n, b.seen.getOrDefault(made + key.substring(4), 0));
        return n;
    }

    private static boolean met(Save.Book b, Save.Quest q, String step, Want w) {
        return w.keys.stream().anyMatch(k -> value(b, q, step, k) >= w.n);
    }

    static boolean wanted(String signal) {
        return WANTED.contains(signal);
    }

    /** The next reports of a kill are about another creature. */
    static void died() {
        TICK.keySet().removeIf(id -> id.startsWith("kill:"));
    }

    static void signal(ServerPlayer p, String id, int count) {
        if (id.startsWith("set:") || id.startsWith("tools:")) {
            int cut = id.lastIndexOf(':');
            String[] w = id.split(":");
            if (w.length < 3 || !w[w.length - 1].matches("\\d")) return;
            raise(p, w[0].equals("tools") ? id.substring(0, cut) : w[2] + ":" + w[1], Integer.parseInt(id.substring(cut + 1)));
            return;
        }
        String made = id.startsWith("craft:") || id.startsWith("made:") ? "got:" + id.substring(id.indexOf(':') + 1) : id;
        if (!wanted(made) && !id.startsWith("boss:")) return;
        // All who fought a creature report its death. For the save it counts once. Everything else is each player's own.
        if (tick != p.server.getTickCount()) {
            tick = p.server.getTickCount();
            TICK.clear();
        }
        Map<UUID, Integer> reports = TICK.computeIfAbsent(id, k -> new HashMap<>());
        int before = reports.values().stream().mapToInt(i -> i).max().orElse(0), add = reports.merge(p.getUUID(), count, Integer::sum) - before;
        if (!id.startsWith("kill:")) add = count;
        Save save = Save.of(p.server);
        count(save.own(p), id, count);
        if (add > 0) count(save.all, id, add);
        save.setDirty();
        check(p.server);
    }

    private static void count(Save.Book b, String id, int n) {
        b.seen.merge(id, n, Integer::sum);
        if (fresh(id)) b.quests.forEach((quest, q) -> {
            JsonObject json = Content.get("quests", quest);
            if (json == null || q.done) return;
            for (JsonObject s : left(json, q)) if (wants(json, s).stream().anyMatch(w -> w.keys.contains(id))) q.have.merge(str(s, "id", "") + " " + id, n, Integer::sum);
        });
    }

    /** For levels and the like: the highest one counts. */
    static void raise(ServerPlayer p, String key, int value) {
        if (value <= 0 || !wanted(key)) return;
        Save save = Save.of(p.server);
        boolean news = false;
        for (Save.Book b : List.of(save.own(p), save.all)) if (b.seen.getOrDefault(key, 0) < value) {
            b.seen.put(key, value);
            news = true;
        }
        if (!news) return;
        save.setDirty();
        check(p.server);
    }

    /** Bought things do not count for "mine three". Call before they come into the bag. */
    public static void bought(ServerPlayer p, String item, int n) {
        Counts.bought(p, item, n);
    }

    // ------------------------------------------------------------ moving on

    /** Moves everything forward that can move. */
    static void check(MinecraftServer server) {
        again = true;
        List<ServerPlayer> online = List.copyOf(server.getPlayerList().getPlayers());
        if (busy || online.isEmpty()) return;
        boolean moved = false;
        busy = true;
        try {
            while (again) {
                again = false;
                Save save = Save.of(server);
                for (String id : List.copyOf(save.all.quests.keySet())) moved |= advance(online, save, save.all, id);
                for (ServerPlayer p : online) for (String id : List.copyOf(save.own(p).quests.keySet())) moved |= advance(List.of(p), save, save.own(p), id);
            }
        } finally {
            busy = false;
        }
        if (moved) StorySystem.dirty();
    }

    private static boolean advance(List<ServerPlayer> who, Save save, Save.Book b, String id) {
        JsonObject json = Content.get("quests", id);
        Save.Quest q = b.quests.get(id);
        if (json == null || q.done) return false;
        boolean moved = false;
        for (JsonObject s : left(json, q)) {
            String step = str(s, "id", "");
            if (!wants(json, s).stream().allMatch(w -> met(b, q, step, w))) continue;
            q.steps.add(step);
            moved = true;
        }
        if (!moved) return false;
        save.setDirty();
        if (!left(json, q).isEmpty()) {
            who.forEach(p -> StorySystem.sound(p, "sfx.quest_step", 1));
            return true;
        }
        q.done = again = true;
        q.have.clear();
        for (ServerPlayer p : who) {
            if (!pay(p, json) && p.isDeadOrDying()) OWED.add(p.getUUID());
            StorySystem.toast(p, "done", str(json, "name", id), "", rewards(json));
            if (Keeper.of(p).tag().getString("tracked").equals(id)) follow(p);
        }
        return true;
    }

    /** What a note and the talk show: things, the extra weapon, experience. */
    static List<String> rewards(JsonObject json) {
        List<String> out = new ArrayList<>(strings(json, "reward").stream().filter(r -> r.contains(":") && !Hooks.DOERS.containsKey(r.substring(0, r.indexOf(':')))).toList());
        extras(json).forEach(x -> out.add(x.id()));
        if (integer(json, "xp", 0) > 0) out.add("xp:" + integer(json, "xp", 0));
        return out;
    }

    static List<Extras.Extra> extras(JsonObject json) {
        return Extras.at("quest", str(json, "id", "").replace(':', '/'));
    }

    private static boolean pay(ServerPlayer p, JsonObject json) {
        CompoundTag paid = Keeper.of(p).sub("paid");
        String id = str(json, "id", "");
        // The bag of a dead body is thrown away. login() pays after the respawn.
        if (paid.getBoolean(id) || p.isDeadOrDying()) return false;
        paid.putBoolean(id, true);
        reward(p, strings(json, "reward"));
        Extras.from(p, "quest", id.replace(':', '/'));
        String[] w = id.split(":");
        if (Design.world(w[0]).isEmpty()) return true;
        Marks.give(p, Income.quest(w[0], w[1]));
        SkillSystem.quest(p, w[0], w[1]);
        return true;
    }

    /** Items ("ns:x*8") and actions ("signal:...") mixed. */
    static void reward(ServerPlayer p, List<String> list) {
        for (String r : list) {
            if (Hooks.DOERS.containsKey(r.split(":", 2)[0])) Hooks.run(p, List.of(r));
            else if (StorySystem.known(StorySystem.id(r))) StorySystem.give(p, StorySystem.stack(r));
        }
    }

    /** Pays every finished quest this player has no share of yet. */
    static void late(ServerPlayer p) {
        int late = 0;
        for (var e : List.copyOf(Save.of(p.server).all.quests.entrySet())) {
            JsonObject json = Content.get("quests", e.getKey());
            if (json != null && e.getValue().done && pay(p, json)) late++;
        }
        if (late > 0) StorySystem.toast(p, "late", "While you were away", late + (late == 1 ? " quest was" : " quests were") + " finished. Your share is in your bag.", List.of());
    }

    /** Whether somebody has a quest that is open or new. */
    public static boolean wanted(MinecraftServer server, String npc) {
        return server.getPlayerList().getPlayers().stream().anyMatch(p -> Stream.concat(open(p).stream(), offers(p).stream()).anyMatch(q -> str(q, "giver", "").equals(npc)));
    }

    /** "!" for people with something new or something to give, else "". */
    static String mark(ServerPlayer p, String npc) {
        return offers(p).stream().anyMatch(q -> str(q, "giver", "").equals(npc)) || Talks.words(p, npc) != null ? "!" : "";
    }

    /** Once a second. */
    static void second(MinecraftServer server) {
        for (ServerPlayer p : List.copyOf(server.getPlayerList().getPlayers())) {
            if (!p.isDeadOrDying() && OWED.remove(p.getUUID())) late(p);
            open(p).forEach(q -> ahead(p, q));
            for (JsonObject q : offers(p)) {
                Save.Book b = book(p, q);
                // Whoever has done all of it already does not have to ask for it any more.
                boolean over = main(q) && objects(q, "steps").stream().allMatch(s -> wants(q, s).stream().allMatch(w -> met(b, null, str(s, "id", ""), w)));
                if (flag(q, "alone", false) || over) start(p, str(q, "id", ""));
            }
            follow(p);
        }
        check(server);
    }

    // ------------------------------------------------------------ places

    /** Where a pin lies for this player: a person, "world/place" of the plan, or a point. */
    public static GlobalPos where(ServerPlayer p, String pin) {
        if (pin.isEmpty()) return null;
        int cut = pin.indexOf('/');
        if (cut < 0) {
            GlobalPos home = MobSystem.home(p.server, pin);
            return home != null ? home : WorldSystem.locate(p.server, pin);
        }
        ResourceKey<Level> world = Worldkeepers.dimension(pin.substring(0, cut));
        ServerLevel level = p.server.getLevel(world);
        BlockPos at = level == null ? null : p.level() == level ? Dungeons.next(p, pin) : null;
        if (at == null && level != null) at = Dungeons.nearest(level, pin, p.level() == level ? p.blockPosition() : BlockPos.ZERO);
        return at != null ? GlobalPos.of(world, at) : WorldSystem.locate(p.server, pin.replace('/', ':'));
    }

    /** Works for a world that is not loaded, too. */
    private static String ns(GlobalPos at) {
        var id = at.dimension().location();
        return id.getPath().equals("world") ? id.getNamespace() : at.dimension() == Level.OVERWORLD ? "firstmark" : "";
    }

    private static void light(ServerPlayer p, JsonObject t, String key, String pin) {
        GlobalPos there = MOVES.getOrDefault(key, x -> null).apply(p);
        if (there == null) there = where(p, pin);
        pin = pin.replace('/', ':');
        var detour = there == null ? null : DETOUR.get(ns(there));
        if (detour != null) there = detour.apply(p, there);
        // The client reads the world from the pin.
        if (there != null && (pin.isEmpty() || Worldkeepers.dimension(pin.substring(0, pin.indexOf(':'))) != there.dimension())) pin = ns(there) + ":" + pin.substring(pin.indexOf(':') + 1);
        t.addProperty("pin", pin);
        if (there == null) return;
        JsonArray pos = new JsonArray();
        for (int i : new int[]{there.pos().getX(), there.pos().getY(), there.pos().getZ()}) pos.add(i);
        t.add("at", pos);
    }

    // ------------------------------------------------------------ for the client

    /** offer: nobody has taken it yet, its only step leads to the person. open: the task the light leads to. */
    static JsonArray journal(ServerPlayer p) {
        Save save = Save.of(p.server);
        JsonArray out = new JsonArray();
        for (JsonObject q : offers(p)) {
            JsonObject who = Content.get("npcs", str(q, "giver", "")), o = entry(q, "active"), t = step("0", "Right-click " + str(who, "name", "") + ", " + low(str(who, "job", "")) + ". " + str(who, "where", "") + ".", 1, 0, false, true);
            o.addProperty("offer", true);
            o.addProperty("why", str(who, "name", "") + " has something new for you.");
            light(p, t, "", str(q, "giver", ""));
            JsonArray steps = new JsonArray();
            steps.add(t);
            o.add("steps", steps);
            out.add(o);
        }
        for (Save.Book b : List.of(save.own(p), save.all)) b.quests.forEach((id, q) -> {
            JsonObject json = Content.get("quests", id);
            if (json == null) return;
            JsonObject o = entry(json, q.done ? "done" : "active");
            JsonArray steps = new JsonArray();
            boolean first = true;
            for (JsonObject s : objects(json, "steps")) {
                String sid = str(s, "id", "");
                boolean done = q.steps.contains(sid);
                List<Want> wants = wants(json, s);
                boolean one = wants.size() == 1;
                int need = one ? wants.getFirst().n : wants.size();
                int have = done ? need : one ? Math.min(need, wants.getFirst().keys.stream().mapToInt(k -> value(b, q, sid, k)).max().orElse(0)) : (int) wants.stream().filter(w -> met(b, q, sid, w)).count();
                String more = done ? "" : Hooks.STEPS.getOrDefault(id + " " + sid, x -> "").apply(p);
                JsonObject t = step(sid, str(s, "text", "") + (more.isEmpty() ? "" : " " + more), need, have, done, !done && first);
                if (!done) {
                    JsonArray items = new JsonArray();
                    for (Want w : wants) if (w.keys.getFirst().startsWith("got:") && !met(b, q, sid, w)) items.add(w.keys.getFirst().substring(4));
                    if (!items.isEmpty()) t.add("items", items);
                    if (first) light(p, t, id + " " + sid, str(s, "pin", ""));
                    first = false;
                }
                steps.add(t);
            }
            o.add("steps", steps);
            out.add(o);
        });
        also(p).forEach(out::add);
        return out;
    }

    private static JsonObject entry(JsonObject json, String state) {
        JsonObject o = new JsonObject();
        for (String k : List.of("id", "name", "cat", "why", "giver")) o.addProperty(k, str(json, k, ""));
        o.addProperty("ns", world(json));
        o.addProperty("state", state);
        return o;
    }

    private static JsonObject step(String id, String text, int need, int have, boolean done, boolean open) {
        JsonObject t = new JsonObject();
        t.addProperty("id", id);
        t.addProperty("text", text);
        t.addProperty("need", need);
        t.addProperty("have", have);
        t.addProperty("done", done);
        t.addProperty("open", open);
        return t;
    }

    static String low(String s) {
        return s.isEmpty() ? s : s.substring(0, 1).toLowerCase(Locale.ROOT) + s.substring(1);
    }
}
