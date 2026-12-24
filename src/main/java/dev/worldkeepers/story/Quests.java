package dev.worldkeepers.story;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.skills.SkillSystem;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Stream;

import static dev.worldkeepers.core.Content.*;

/** Quests belong to the save, everybody online moves them forward, everybody gets the reward once. */
public final class Quests {
    /** Things to do that can happen again and so are no quests, in the form of a {@link #journal} entry. */
    public static final List<Function<ServerPlayer, List<JsonObject>>> ALSO = new ArrayList<>();
    /** World to a function that sends somebody to another place first, for example to a bridge that is not built yet. */
    public static final Map<String, BiFunction<ServerPlayer, GlobalPos, GlobalPos>> DETOUR = new HashMap<>();
    /** Where a step leads right now, for things that move, by "quest id step id". null: its pin. */
    public static final Map<String, Function<ServerPlayer, GlobalPos>> MOVES = new HashMap<>();

    /** extra: the person for {@code bring}, the value for {@code fact}. */
    public record Goal(String kind, String id, int n, String extra) {
        String signal() {
            return kind.equals("signal") ? id : kind + ":" + id;
        }
    }

    /** These go to everybody online when a step is done. Every other action happens once. */
    private static final Set<String> PERSONAL = Set.of("xp", "give", "flag", "effect", "say");
    private static final Map<String, Goal> GOALS = new HashMap<>();
    private static final Set<String> AUTO = new LinkedHashSet<>(), PLACES = new LinkedHashSet<>(), WANTED = new HashSet<>();
    private static final Map<String, Map<UUID, Integer>> TICK = new HashMap<>();
    /** Quests that only people hand out, with those people. */
    private static final Map<String, Set<String>> GIVERS = new LinkedHashMap<>();
    /** Signal of a step to what somebody takes for it in a talk. */
    private static final Map<String, Set<String>> TAKEN = new HashMap<>();
    /** "quest step" to {at, how} for steps that name no place, from tools/reach.py. */
    private static final JsonObject WHERE = where();
    private static Set<String> GONE;
    /** Players who were dead when a quest ended. Whoever leaves meanwhile is paid at the next login. */
    private static final Set<UUID> OWED = new HashSet<>();
    /** The step each player was last told to do for themselves, "" for none. */
    private static final Map<UUID, String> TOLD = new HashMap<>();
    private static int tick, depth;
    private static boolean busy, again;
    static String speaker = "";

    private Quests() {}

    /** Call after content changed. */
    public static void index() {
        AUTO.clear();
        PLACES.clear();
        WANTED.clear();
        GIVERS.clear();
        TAKEN.clear();
        all("npcs").values().forEach(npc -> objects(npc, "talk").forEach(node -> objects(node, "ask").forEach(o -> {
            List<String> acts = strings(o, "do"), takes = acts.stream().filter(a -> a.startsWith("take:")).map(a -> StorySystem.id(a.substring(5))).toList();
            if (!takes.isEmpty()) for (String a : acts) {
                String ends = a.startsWith("signal:") ? a.substring(7) : a.startsWith("set:") ? "fact:" + a.substring(4, a.indexOf('=')) : "";
                if (!ends.isEmpty()) TAKEN.computeIfAbsent(ends, k -> new LinkedHashSet<>()).addAll(takes);
            }
        })));
        Set<String> started = new HashSet<>(), other = new HashSet<>();
        actions((where, action) -> {
            if (!action.startsWith("start:")) return;
            started.add(action.substring(6));
            int says = where.indexOf(" says \"");
            if (says < 0) other.add(action.substring(6));
            else GIVERS.computeIfAbsent(action.substring(6), k -> new HashSet<>()).add(where.substring(0, says));
        });
        GIVERS.keySet().removeAll(other);
        all("quests").forEach((id, q) -> {
            if (str(q, "giver", "").isEmpty() && !started.contains(id)) AUTO.add(id);
            for (JsonObject s : objects(q, "steps")) {
                Goal g = goal(s);
                WANTED.add(g.signal());
                if (g.kind.equals("visit")) PLACES.add(g.id);
            }
        });
    }

    /** Everything a step asks for: by its goal, by what a talk or a building takes for it. */
    private static Set<String> items(String quest, JsonObject step) {
        Goal g = goal(step);
        Set<String> out = new LinkedHashSet<>(TAKEN.getOrDefault(g.signal(), Set.of()));
        if (Set.of("have", "bring", "use", "craft").contains(g.kind) && StorySystem.known(g.id)) out.add(g.id);
        if (!str(step, "part", "").isEmpty()) out.add(str(step, "part", ""));
        Shares.needs(quest, step).forEach(n -> out.add(n.item()));
        return out;
    }

    private static JsonObject where() {
        try (var in = Quests.class.getResourceAsStream("/wk_where.json")) {
            return in == null ? new JsonObject() : com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException e) {
            return new JsonObject();
        }
    }

    /** Every action any content can run, with a readable place. {@code then} counts as start. */
    public static void actions(BiConsumer<String, String> run) {
        all("npcs").forEach((id, npc) -> objects(npc, "talk").forEach(n -> objects(n, "ask").forEach(o -> strings(o, "do").forEach(a -> run.accept(id + " says \"" + str(o, "text", "") + "\"", a)))));
        all("quests").forEach((id, q) -> {
            objects(q, "steps").forEach(s -> strings(s, "done").forEach(a -> run.accept(id + " step " + str(s, "id", ""), a)));
            strings(q, "reward").forEach(a -> run.accept(id + " reward", a));
            strings(q, "then").forEach(a -> run.accept(id + " then", "start:" + a));
        });
        all("votes").forEach((id, v) -> obj(v, "do").entrySet().forEach(e -> strings(obj(v, "do"), e.getKey()).forEach(a -> run.accept(id + " choice " + e.getKey(), a))));
        all("collects").forEach((id, c) -> strings(c, "reward").forEach(a -> run.accept(id + " reward", a)));
    }

    public static Goal goal(JsonObject step) {
        return GOALS.computeIfAbsent(str(step, "goal", "signal:?"), text -> {
            int colon = text.indexOf(':'), n = 1;
            String kind = text.substring(0, colon), rest = text.substring(colon + 1), extra = "";
            int cut = kind.equals("bring") ? rest.indexOf('>') : kind.equals("fact") ? rest.indexOf('=') : -1;
            if (cut >= 0) {
                extra = rest.substring(cut + 1).trim();
                rest = rest.substring(0, cut);
            }
            int star = rest.lastIndexOf('*');
            if (star > 0) {
                n = Integer.parseInt(rest.substring(star + 1).trim());
                rest = rest.substring(0, star);
            }
            return new Goal(kind, rest.trim(), n, extra);
        });
    }

    /** new, locked (needs are not met yet), done, or the open steps: "step:a|step:b". */
    public static String state(ServerPlayer p, String id) {
        Save.Quest q = Save.of(p.server).quests.get(id);
        if (q != null) return q.done ? "done" : String.join("|", open(get("quests", id), q).stream().map(s -> "step:" + str(s, "id", "")).toList());
        JsonObject json = get("quests", id);
        return json != null && available(p, id, json) ? "new" : "locked";
    }

    private static boolean available(ServerPlayer p, String id, JsonObject json) {
        if (depth > 8) return false;
        depth++;
        try {
            Save save = Save.of(p.server);
            JsonElement after = json.get("after");
            List<String> before = after == null || after.isJsonNull() ? List.of() : after.isJsonArray() ? strings(json, "after") : List.of(after.getAsString());
            for (String b : before) {
                Save.Quest q = save.quests.get(b.contains(":") ? b : id.substring(0, id.indexOf(':') + 1) + b);
                if (q == null || !q.done) return false;
            }
            return Facts.test(obj(json, "needs"), p);
        } finally {
            depth--;
        }
    }

    /** The first step that is not done, together with its {@code any} neighbours. */
    static List<JsonObject> open(JsonObject json, Save.Quest q) {
        List<JsonObject> run = new ArrayList<>(), steps = json == null ? List.of() : objects(json, "steps");
        if (json == null || q.done) return run;
        // A step that joined the story in an update is not asked of a save that is already past it.
        int past = steps.size() - 1;
        while (past >= 0 && !q.steps.contains(str(steps.get(past), "id", ""))) past--;
        while (past > 0 && flag(steps.get(past), "any", false) && flag(steps.get(past - 1), "any", false)) past--;
        for (JsonObject s : steps.subList(Math.max(0, past), steps.size())) {
            boolean done = q.steps.contains(str(s, "id", ""));
            if (!flag(s, "any", false)) {
                if (!run.isEmpty()) break;
                if (!done) return List.of(s);
            } else if (!done) run.add(s);
        }
        return run;
    }

    /** The first step this player still has to do for themselves, although the quest has gone on. Null if there is none. */
    private static JsonObject owed(ServerPlayer p, JsonObject json, Save.Quest q) {
        if (json == null || q.done) return null;
        for (JsonObject s : objects(json, "steps")) {
            JsonObject each = obj(s, "each");
            if (!each.isEmpty() && !q.steps.contains(str(s, "until", "")) && !Facts.test(each, p)) return s;
        }
        return null;
    }

    /** What is open for this player: first what they owe, then what everybody works on. */
    private static List<JsonObject> open(ServerPlayer p, JsonObject json, Save.Quest q) {
        List<JsonObject> all = open(json, q);
        JsonObject mine = owed(p, json, q);
        if (mine == null || all.contains(mine)) return all;
        return Stream.concat(Stream.of(mine), all.stream()).toList();
    }

    /** Hands out a quest. Too early means it opens by itself later. */
    public static void start(ServerPlayer by, String id) {
        JsonObject json = get("quests", id);
        Save save = Save.of(by.server);
        if (json == null) {
            Worldkeepers.LOG.error("There is no quest {}", id);
            return;
        }
        if (save.quests.containsKey(id)) return;
        save.setDirty();
        if (!available(by, id, json)) {
            save.pending.add(id);
            return;
        }
        save.pending.remove(id);
        Save.Quest q = new Save.Quest();
        q.starter = by.getUUID();
        save.quests.put(id, q);
        boolean main = str(json, "cat", "").equals("main");
        for (ServerPlayer p : by.server.getPlayerList().getPlayers()) {
            String now = Keeper.of(p).tag().getString("tracked");
            Save.Quest old = save.quests.get(now);
            if (old == null || old.done || main && !str(get("quests", now) == null ? json : get("quests", now), "cat", "").equals("main")) track(p, id);
            // An errand never takes the light from the story.
            String story = Rescue.open(p, save);
            if (!main && Keeper.of(p).tag().getString("tracked").equals(id) && str(get("quests", story), "cat", "").equals("main")) track(p, story);
            // Up to nine signatures open in the same second. "Nine Lines" speaks for them, the journal lists them.
            if (!id.startsWith("empty_throne:sign_") && !Content.flag(json, "quiet", false)) StorySystem.toast(p, "start", str(json, "name", id), str(json, "why", ""), List.of());
        }
        check(by.server, by);
    }

    public static void track(ServerPlayer p, String id) {
        Save.Quest q = Save.of(p.server).quests.get(id);
        if (q == null ? !also(p).anyMatch(o -> str(o, "id", "").equals(id)) : q.done) return;
        Keeper.of(p).tag().putString("tracked", id);
        StorySystem.dirty();
    }

    private static Stream<JsonObject> also(ServerPlayer p) {
        return ALSO.stream().flatMap(f -> f.apply(p).stream());
    }

    /** The next reports of a kill are about another creature. */
    static void died() {
        TICK.keySet().removeIf(id -> id.startsWith("kill:"));
    }

    /** Several players may report the same event in one tick. It counts once. */
    static void signal(ServerPlayer p, String id, int count) {
        if (tick != p.server.getTickCount()) {
            tick = p.server.getTickCount();
            TICK.clear();
        }
        Map<UUID, Integer> reports = TICK.computeIfAbsent(id, k -> new HashMap<>());
        int before = reports.values().stream().mapToInt(i -> i).max().orElse(0), add = reports.merge(p.getUUID(), count, Integer::sum) - before;
        if (add <= 0) return;
        Save save = Save.of(p.server);
        boolean news = save.seen.merge(id, add, Integer::sum) == add;
        save.setDirty();
        for (var e : save.quests.entrySet()) for (JsonObject s : open(get("quests", e.getKey()), e.getValue())) {
            if (!goal(s).signal().equals(id)) continue;
            e.getValue().have.merge(str(s, "id", ""), add, Integer::sum);
            news = true;
        }
        // Whoever stands in a town says so every second.
        if (news) check(p.server, p);
    }

    static boolean wanted(String signal) {
        return WANTED.contains(signal);
    }

    /** What can only happen once counts from before the quest. What can be repeated has to be done again. */
    private static int have(MinecraftServer server, Save save, Save.Quest q, JsonObject step) {
        Goal g = goal(step);
        int fresh = q.have.getOrDefault(str(step, "id", ""), 0), ever = save.seen.getOrDefault(g.signal(), 0);
        return switch (g.kind) {
            case "have" -> server.getPlayerList().getPlayers().stream().mapToInt(p -> StorySystem.count(p, g.id)).sum();
            case "fact" -> {
                JsonObject when = new JsonObject();
                when.addProperty(g.id, g.extra);
                yield Facts.test(when, server) ? 1 : 0;
            }
            case "vote" -> save.votes.containsKey(g.id) ? 1 : 0;
            case "talk" -> gone(server, g.id) ? 1 : fresh;
            case "bring" -> gone(server, g.extra) ? g.n : fresh;
            case "kill" -> get("mobs", g.id) == null || str(get("mobs", g.id), "kind", "mob").equals("mob") ? fresh : ever;
            case "use" -> {
                JsonObject block = get("blocks", g.id) == null ? get("items", g.id) : get("blocks", g.id);
                yield block != null && Hooks.USES.containsKey(str(block, "use", "")) ? ever : fresh;
            }
            default -> ever;
        };
    }

    /** A person who left for good cannot hold up a quest. */
    static boolean gone(MinecraftServer server, String npc) {
        if (GONE == null) {
            Set<String> now = new HashSet<>();
            for (String ns : namespaces()) for (JsonObject c : objects(file(ns), "changes")) {
                if (!Facts.test(obj(c, "when"), server)) continue;
                for (JsonObject op : objects(c, "ops")) {
                    String who = str(op, "npc", "");
                    if (who.isEmpty()) continue;
                    if (str(op, "op", "").equals("gone")) now.add(who);
                    else now.remove(who);
                }
            }
            now.removeIf(who -> Facts.get(server, StorySystem.resident(who)).equals("yes"));
            GONE = now;
        }
        return GONE.contains(npc);
    }

    /** After every new fact. */
    static void forgetGone() {
        GONE = null;
    }

    /** Where a step leads: its pin, else what its goal names, else "". */
    static String pin(String quest, JsonObject step) {
        Goal g = goal(step);
        return str(step, "pin", switch (g.kind) {
            case "visit", "talk", "boss" -> g.id;
            case "bring" -> g.extra;
            default -> str(obj(WHERE, quest + " " + str(step, "id", "")), "at", "");
        });
    }

    /** For one player: a part that lies about comes first, for whoever has none. */
    static String pin(ServerPlayer p, String quest, JsonObject step) {
        String part = str(step, "part", "");
        return part.isEmpty() || StorySystem.count(p, part) > 0 ? pin(quest, step) : part;
    }

    /** Where somebody lives now, after a move, a journey or into the workshop. For everything else its mark. */
    static GlobalPos where(MinecraftServer server, String pin) {
        GlobalPos home = MobSystem.home(server, pin);
        return home != null ? home : WorldSystem.locate(server, pin);
    }

    /** Moves everything forward that can move. by is who gets asked, spoken to or warped; null picks somebody. */
    static void check(MinecraftServer server, ServerPlayer by) {
        List<ServerPlayer> online = server.getPlayerList().getPlayers();
        again = true;
        if (busy || online.isEmpty()) return;
        ServerPlayer who = by == null ? online.getFirst() : by;
        boolean moved = false;
        busy = true;
        try {
            while (again) {
                again = false;
                Save save = Save.of(server);
                for (String id : List.copyOf(save.quests.keySet())) if (advance(who, save, id)) moved = again = true;
            }
        } finally {
            busy = false;
        }
        if (moved || by != null) StorySystem.dirty();
    }

    private static boolean advance(ServerPlayer by, Save save, String id) {
        JsonObject json = get("quests", id);
        Save.Quest q = save.quests.get(id);
        if (json == null || q.done) return false;
        boolean moved = false;
        String old = speaker;
        JsonObject giver = get("npcs", str(json, "giver", ""));
        speaker = giver != null && StorySystem.near(by, str(json, "giver", "")) ? str(giver, "name", "") : "";
        for (JsonObject step : open(json, q)) {
            boolean skip = !Facts.test(obj(step, "when"), by);
            if (!skip && have(by.server, save, q, step) < goal(step).n) continue;
            q.steps.add(str(step, "id", ""));
            save.setDirty();
            moved = true;
            if (!skip) run(by, strings(step, "done"));
        }
        speaker = old;
        if (!moved) return false;
        List<JsonObject> next = open(json, q);
        if (next.isEmpty()) finish(by, save, id, json, q);
        else {
            // Steps that are already true pass without a word, and so do those that this story leaves out.
            next = next.stream().filter(s -> Facts.test(obj(s, "when"), by) && have(by.server, save, q, s) < goal(s).n).toList();
            String text = String.join("\n", next.stream().map(s -> str(s, "text", "")).toList());
            // Whoever owes a step hears about that one instead, see tell().
            if (!text.isEmpty()) for (ServerPlayer p : by.server.getPlayerList().getPlayers()) if (owed(p, json, q) == null) {
                TOLD.put(p.getUUID(), "");
                if (!Content.flag(json, "quiet", false)) StorySystem.toast(p, "step", str(json, "name", id), text, List.of());
            }
        }
        return true;
    }

    private static void run(ServerPlayer by, List<String> actions) {
        for (String a : actions) {
            List<ServerPlayer> who = PERSONAL.contains(a.split(":", 2)[0]) ? List.copyOf(by.server.getPlayerList().getPlayers()) : List.of(by);
            who.forEach(p -> Hooks.run(p, List.of(a)));
        }
    }

    private static void finish(ServerPlayer by, Save save, String id, JsonObject json, Save.Quest q) {
        q.done = true;
        q.have.clear();
        for (ServerPlayer p : List.copyOf(by.server.getPlayerList().getPlayers())) {
            if (!pay(p, id, json) && p.isDeadOrDying()) OWED.add(p.getUUID());
            StorySystem.toast(p, "done", str(json, "name", id), "", strings(json, "reward"));
        }
        StorySystem.word(by, str(json, "cat", "").equals("main") ? "WELL DONE!" : "DONE!", 0xF2C14E);
        for (String next : strings(json, "then")) start(by, next);
        // No next one yet: whoever followed this one goes on with the newest open main quest of the same world.
        String ns = id.substring(0, id.indexOf(':') + 1), open = "";
        for (var e : save.quests.entrySet()) {
            JsonObject other = get("quests", e.getKey());
            if (!e.getValue().done && e.getKey().startsWith(ns) && other != null && str(other, "cat", "").equals("main")) open = e.getKey();
        }
        if (open.isEmpty()) return;
        for (ServerPlayer p : by.server.getPlayerList().getPlayers()) if (Keeper.of(p).tag().getString("tracked").equals(id)) track(p, open);
    }

    private static boolean pay(ServerPlayer p, String id, JsonObject json) {
        CompoundTag paid = Keeper.of(p).sub("paid");
        // The bag of a dead body is thrown away. login() pays after the respawn.
        if (paid.getBoolean(id) || p.isDeadOrDying()) return false;
        paid.putBoolean(id, true);
        reward(p, strings(json, "reward"));
        if (id.startsWith("links:")) {
            CompoundTag tag = Keeper.of(p).tag();
            int n = tag.getInt("links") + 1;
            tag.putInt("links", n);
            if (n <= 5) SkillSystem.addPoint(p, "collect", "link" + n);
        }
        return true;
    }

    /** Items ("ns:x*8") and actions ("xp:200") mixed. */
    static void reward(ServerPlayer p, List<String> list) {
        for (String r : list) {
            if (Hooks.DOERS.containsKey(r.split(":", 2)[0])) Hooks.run(p, List.of(r));
            else StorySystem.give(p, StorySystem.stack(r));
        }
    }

    /** Tells each player when the step they have to do for themselves changes. */
    private static void tell(ServerPlayer p, Save save) {
        String now = "", name = "", text = "";
        for (var e : save.quests.entrySet()) {
            JsonObject json = get("quests", e.getKey()), mine = owed(p, json, e.getValue());
            if (mine == null) continue;
            now = e.getKey() + "/" + str(mine, "id", "");
            name = str(json, "name", "");
            text = Content.flag(json, "quiet", false) ? "" : str(mine, "text", "");
            break;
        }
        String before = TOLD.put(p.getUUID(), now);
        if (before != null && !text.isEmpty() && !now.equals(before)) StorySystem.toast(p, "step", name, text, List.of());
    }

    static void forget(UUID player) {
        TOLD.remove(player);
    }

    /** What was won while this player was away. */
    static void login(ServerPlayer p) {
        late(p);
        Save.of(p.server).votes.forEach((vote, choice) -> Votes.point(p, vote));
        follow(p, Save.of(p.server));
    }

    /** The light goes back to the story when what it was on is done, was taken out by an update or cannot go on. */
    private static void follow(ServerPlayer p, Save save) {
        String now = Keeper.of(p).tag().getString("tracked");
        Save.Quest q = save.quests.get(now);
        JsonObject json = get("quests", now);
        if (q == null ? also(p).anyMatch(o -> str(o, "id", "").equals(now)) : json != null && !q.done && !open(p, json, q).isEmpty()) return;
        String next = Rescue.open(p, save);
        if (next != null) track(p, next);
    }

    /** Pays every finished quest this player has no share of yet. */
    static void late(ServerPlayer p) {
        Save save = Save.of(p.server);
        int late = 0;
        for (var e : List.copyOf(save.quests.entrySet())) {
            JsonObject json = get("quests", e.getKey());
            if (json != null && e.getValue().done && pay(p, e.getKey(), json)) late++;
        }
        if (late > 0) StorySystem.toast(p, "late", "While you were away", late + (late == 1 ? " quest was" : " quests were") + " finished. Your share is in your bag.", List.of());
    }

    /** Takes what this person asked for, if the player has all of it. */
    static void deliver(ServerPlayer p, String npc) {
        Save save = Save.of(p.server);
        boolean any = false;
        for (var e : save.quests.entrySet()) {
            for (JsonObject s : open(get("quests", e.getKey()), e.getValue())) {
                Goal g = goal(s);
                if (!g.kind.equals("bring") || !g.extra.equals(npc) || StorySystem.count(p, g.id) < g.n) continue;
                StorySystem.take(p, g.id, g.n);
                e.getValue().have.put(str(s, "id", ""), g.n);
                StorySystem.sound(p, "sfx.pop", 1);
                any = true;
            }
        }
        if (!any) return;
        save.setDirty();
        check(p.server, p);
    }

    /** Open steps that a talk with this person finishes, as {quest, step}. */
    static List<String[]> waiting(MinecraftServer server, String npc) {
        List<String[]> out = new ArrayList<>();
        Save.of(server).quests.forEach((id, q) -> open(get("quests", id), q).forEach(s -> {
            if (goal(s).kind.equals("talk") && goal(s).id.equals(npc)) out.add(new String[]{id, str(s, "id", "")});
        }));
        return out;
    }

    /** Whether an open quest sends somebody to this person, to talk or with something in their hands. */
    public static boolean wanted(MinecraftServer server, String npc) {
        return Save.of(server).quests.entrySet().stream().anyMatch(e -> open(get("quests", e.getKey()), e.getValue()).stream().anyMatch(s -> {
            Goal g = goal(s);
            return g.kind.equals("talk") && g.id.equals(npc) || g.kind.equals("bring") && g.extra.equals(npc) || str(s, "pin", "").equals(npc.substring(npc.indexOf(':') + 1)) || str(s, "pin", "").equals(npc);
        }));
    }

    static void talked(ServerPlayer p, List<String[]> steps) {
        Save save = Save.of(p.server);
        for (String[] s : steps) if (save.quests.containsKey(s[0])) save.quests.get(s[0]).have.put(s[1], 1);
        if (!steps.isEmpty()) {
            save.setDirty();
            check(p.server, p);
        }
    }

    /** "?" for people who wait for this player, "!" for people with something new, else "". */
    static String mark(ServerPlayer p, String npc) {
        for (var e : Save.of(p.server).quests.entrySet()) {
            for (JsonObject s : open(p, get("quests", e.getKey()), e.getValue())) {
                Goal g = goal(s);
                if (g.kind.equals("talk") && g.id.equals(npc) || g.kind.equals("bring") && g.extra.equals(npc) && StorySystem.count(p, g.id) >= g.n) return "?";
            }
        }
        JsonObject json = get("npcs", npc);
        if (json == null) return "";
        JsonObject first = Talks.first(p, json);
        return waits(p, json, first) ? "?" : offer(p, json, first);
    }

    /** What a talk that begins with this node can lead to: "!" a new quest, "?" an open vote, "" neither. */
    static String offer(ServerPlayer p, JsonObject npc, JsonObject first) {
        String mark = "";
        for (String a : actionsFrom(p, npc, first)) {
            if (a.startsWith("start:") && state(p, a.substring(6)).equals("new")) mark = "!";
            if (a.startsWith("vote:") && !Save.of(p.server).votes.containsKey(a.substring(5))) return "?";
        }
        return mark;
    }

    /** True when a talk that begins with this node has an answer that moves an open step. */
    static boolean waits(ServerPlayer p, JsonObject npc, JsonObject first) {
        Set<String> wanted = new HashSet<>();
        Save.of(p.server).quests.forEach((id, q) -> open(p, get("quests", id), q).forEach(s -> {
            Goal g = goal(s);
            switch (g.kind) {
                case "signal" -> wanted.add(g.id.equals("worldkeepers:class_chosen") ? "class" : "signal:" + g.id);
                case "have", "bring" -> wanted.add("give:" + g.id);
                case "fact" -> wanted.add("set:" + g.id + "=" + g.extra);
                default -> {}
            }
        }));
        return actionsFrom(p, npc, first).stream().anyMatch(a -> wanted.contains(a.split("\\*", 2)[0]));
    }

    /** The actions of every answer that can be reached from this node. */
    private static List<String> actionsFrom(ServerPlayer p, JsonObject npc, JsonObject first) {
        Deque<JsonObject> todo = new ArrayDeque<>();
        Set<JsonObject> been = Collections.newSetFromMap(new IdentityHashMap<>());
        if (first != null) todo.add(first);
        List<String> actions = new ArrayList<>();
        while (!todo.isEmpty()) {
            JsonObject node = todo.poll();
            if (!been.add(node)) continue;
            for (JsonObject o : objects(node, "ask")) {
                if (!Facts.test(obj(o, "when"), p)) continue;
                actions.addAll(strings(o, "do"));
                JsonObject next = Talks.named(npc, str(o, "goto", ""));
                if (next != null) todo.add(next);
            }
        }
        return actions;
    }

    /** Once a second. */
    static void second(MinecraftServer server) {
        Save save = Save.of(server);
        List<ServerPlayer> online = List.copyOf(server.getPlayerList().getPlayers());
        for (ServerPlayer p : online) {
            if (!p.isDeadOrDying() && OWED.remove(p.getUUID())) late(p);
            follow(p, save);
            tell(p, save);
            for (String id : PLACES) if (!save.seen.containsKey("visit:" + id) && at(p, id)) signal(p, "visit:" + id, 1);
            for (String id : List.copyOf(save.pending)) if (available(p, id, get("quests", id))) start(p, id);
            for (String id : AUTO) {
                String ns = id.substring(0, id.indexOf(':'));
                boolean here = ns.equals("links") || ns.equals(Worldkeepers.ID) || Worldkeepers.dimension(ns) == p.level().dimension();
                if (here && !save.quests.containsKey(id) && available(p, id, get("quests", id))) start(p, id);
            }
            // Whoever leaves for good leaves their errands behind.
            GIVERS.forEach((id, who) -> {
                if (save.quests.containsKey(id) || Worldkeepers.dimension(id.substring(0, id.indexOf(':'))) != p.level().dimension() || !who.stream().allMatch(n -> gone(server, n)) || !available(p, id, get("quests", id))) return;
                StorySystem.toast(p, "late", str(get("npcs", who.iterator().next()), "name", "Somebody"), "They left you a note.", List.of());
                start(p, id);
            });
        }
        check(server, null);
    }

    private static boolean at(ServerPlayer p, String id) {
        if (p.isSpectator() || Worldkeepers.dimension(id.split(":")[0]) != p.level().dimension()) return false;
        WorldSystem.Site site = WorldSystem.site(p.server, id);
        if (site != null) return site.box() != null && site.box().inflatedBy(4).isInside(p.blockPosition());
        BlockPos pos = WorldSystem.find(p.server, id);
        return pos != null && pos.distSqr(p.blockPosition()) < 100;
    }

    /** Works for a world that is not loaded, too. */
    private static String ns(GlobalPos at) {
        var id = at.dimension().location();
        return id.getPath().equals("world") ? id.getNamespace() : at.dimension() == Level.OVERWORLD ? "firstmark" : "";
    }

    static JsonArray journal(ServerPlayer p) {
        Save save = Save.of(p.server);
        JsonArray out = new JsonArray();
        save.quests.forEach((id, q) -> {
            JsonObject json = get("quests", id);
            if (json == null) return;
            JsonObject o = new JsonObject();
            o.addProperty("id", id);
            o.addProperty("name", str(json, "name", id));
            o.addProperty("cat", str(json, "cat", "world"));
            o.addProperty("ns", id.substring(0, id.indexOf(':')));
            o.addProperty("why", str(json, "why", ""));
            o.addProperty("giver", str(json, "giver", ""));
            o.addProperty("state", q.done ? "done" : "active");
            JsonArray steps = new JsonArray();
            List<JsonObject> open = open(p, json, q);
            JsonObject mine = owed(p, json, q);
            for (JsonObject s : objects(json, "steps")) {
                boolean done = s != mine && q.steps.contains(str(s, "id", ""));
                if (!done && !open.contains(s)) continue;
                Goal g = goal(s);
                JsonObject t = new JsonObject();
                t.addProperty("id", str(s, "id", ""));
                int have = done ? g.n : s == mine ? 0 : Math.min(g.n, g.kind.equals("bring") ? StorySystem.count(p, g.id) : have(p.server, save, q, s));
                String more = done ? "" : Hooks.STEPS.getOrDefault(id + " " + str(s, "id", ""), x -> "").apply(p);
                t.addProperty("text", str(s, "text", "") + (more.isEmpty() ? "" : " " + more));
                t.addProperty("need", g.n);
                t.addProperty("have", have);
                t.addProperty("done", done);
                t.addProperty("open", !done);
                t.addProperty("goal", g.kind);
                JsonArray items = new JsonArray();
                if (!done) items(id, s).forEach(items::add);
                if (!items.isEmpty()) t.add("items", items);
                String pin = pin(p, id, s), how = str(obj(WHERE, id + " " + str(s, "id", "")), "how", "");
                if (!done && !how.isEmpty()) t.addProperty("how", how);
                GlobalPos there = done ? null : MOVES.getOrDefault(id + " " + str(s, "id", ""), x -> null).apply(p);
                if (there != null && pin.isEmpty()) pin = ns(there) + ":" + str(s, "id", "");
                if (there == null && !done && !pin.isEmpty()) there = where(p.server, pin);
                var detour = there == null ? null : DETOUR.get(ns(there));
                if (detour != null) there = detour.apply(p, there);
                // The client reads the world from the pin.
                if (there != null && Worldkeepers.dimension(pin.substring(0, pin.indexOf(':'))) != there.dimension()) pin = ns(there) + pin.substring(pin.indexOf(':'));
                t.addProperty("pin", pin);
                if (there != null) {
                    BlockPos at = there.pos();
                    JsonArray pos = new JsonArray();
                    pos.add(at.getX());
                    pos.add(at.getY());
                    pos.add(at.getZ());
                    t.add("at", pos);
                }
                steps.add(t);
            }
            o.add("steps", steps);
            out.add(o);
        });
        also(p).forEach(out::add);
        return out;
    }
}
