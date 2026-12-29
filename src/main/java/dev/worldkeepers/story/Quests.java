package dev.worldkeepers.story;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.boss.Bosses;
import dev.worldkeepers.combat.Extras;
import dev.worldkeepers.core.*;
import dev.worldkeepers.dungeon.Dungeons;
import dev.worldkeepers.economy.Income;
import dev.worldkeepers.economy.Marks;
import dev.worldkeepers.enchanting.Enchants;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.portal.Portals;
import dev.worldkeepers.skills.SkillSystem;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Stream;

import static dev.worldkeepers.core.Content.*;

/** The quests of the plan, made into data by tools/bridge_quests.py. Every player has a log of their own. Bosses, portals and lamps count for everybody, see {@link #shared}. */
public final class Quests {
    /** Things to do that can happen again and so are no quests, in the form of a {@link #journal} entry. */
    public static final List<Function<ServerPlayer, List<JsonObject>>> ALSO = new ArrayList<>();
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
    /** Whoever is this close to a kill gets it counted. */
    private static final int NEAR = 48;
    /** tick: of the reports in TICK. won: when a boss fell last. */
    private static int tick, won = -1;
    /** Where something died last, and in which tick. */
    private static ResourceKey<Level> where;
    private static Vec3 spot;
    private static int died = -1;
    private static boolean busy, again, lent;
    static String speaker = "";

    private Quests() {}

    /** Call after content changed. */
    public static void index() {
        WANTS.clear();
        WANTED.clear();
        all("quests").values().forEach(q -> objects(q, "steps").forEach(s -> wants(q, s).forEach(w -> WANTED.addAll(w.keys))));
        Summons.index();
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

    /** What one player does for all, for good. */
    static boolean shared(String key) {
        return key.startsWith("won:") || key.startsWith("portal:") || key.startsWith("lamp:");
    }

    static Save.Book book(ServerPlayer p, JsonObject quest) {
        return Save.of(p.server).own(p);
    }

    /** The state of a quest for this player, null before it has begun. */
    static Save.Quest get(ServerPlayer p, JsonObject quest) {
        return quest == null ? null : Save.of(p.server).own(p).quests.get(str(quest, "id", ""));
    }

    static boolean done(ServerPlayer p, String id) {
        Save.Quest q = get(p, Content.get("quests", id));
        return q != null && q.done;
    }

    /** All quests of this player that have begun and are not done. */
    static List<JsonObject> open(ServerPlayer p) {
        return Save.of(p.server).own(p).quests.entrySet().stream().filter(e -> !e.getValue().done).map(e -> Content.get("quests", e.getKey())).filter(Objects::nonNull).toList();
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
        if (quest.has("pulls") && (!dev.worldkeepers.storage.Storage.loaded("toms_storage") || !dev.worldkeepers.storage.Storage.loaded("reinfchest"))) return false;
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
    public static void start(ServerPlayer p, String id) {
        JsonObject json = Content.get("quests", id);
        if (json == null) {
            Worldkeepers.LOG.error("There is no quest {}", id);
            return;
        }
        if (get(p, json) != null || !available(p, json)) return;
        book(p, json).quests.put(id, new Save.Quest());
        Save.of(p.server).setDirty();
        ahead(p, json);
        String tracked = Keeper.of(p).tag().getString("tracked");
        JsonObject now = Content.get("quests", tracked);
        Save.Quest old = get(p, now);
        if (tracked.equals(NONE)) StorySystem.dirty();
        else if (old == null || old.done || main(json) && !main(now)) track(p, id);
        StorySystem.toast(p, "start", str(json, "name", id), "", rewards(p, json));
        check(p.server);
    }

    /** What somebody gets before a quest starts, once. */
    private static void ahead(ServerPlayer p, JsonObject json) {
        CompoundTag paid = Keeper.of(p).sub("paid");
        String key = str(json, "id", "") + "/before";
        if (paid.getBoolean(key) || p.isDeadOrDying() || list(json, "before").isEmpty()) return;
        paid.putBoolean(key, true);
        reward(p, strings(json, "before"));
    }

    /** Stands in place of a quest for somebody who wants to follow none. It stays until they pick one again. */
    public static final String NONE = "none";

    public static void track(ServerPlayer p, String id) {
        if (!id.equals(NONE) && !follows(p, id)) return;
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
        String now = Keeper.of(p).tag().getString("tracked"), next = now.equals(NONE) ? null : next(p);
        if (next != null && !follows(p, now)) track(p, next);
    }

    /** What this player should do next, or null. */
    static String next(ServerPlayer p) {
        String here = Worldkeepers.ns(p.level());
        List<JsonObject> open = open(p), offers = offers(p);
        return Stream.of(open.stream().filter(q -> main(q) && world(q).equals(here)), offers.stream().filter(Quests::main), open.stream().filter(Quests::main), open.stream(), offers.stream())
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

    static int value(Save.Book b, Save.Quest q, String step, String key) {
        if (fresh(key)) return q == null ? 0 : q.have.getOrDefault(step + " " + key, 0);
        if (shared(key)) return b.all.getOrDefault(key, 0);
        return names(key).stream().mapToInt(k -> b.seen.getOrDefault(k, 0)).max().orElse(0);
    }

    /** What counts for a key: crafted things are had, too. */
    static List<String> names(String key) {
        return key.startsWith("got:") ? List.of(key, "craft:" + key.substring(4), "made:" + key.substring(4)) : List.of(key);
    }

    static boolean met(Save.Book b, Save.Quest q, String step, Want w) {
        return w.keys.stream().anyMatch(k -> value(b, q, step, k) >= w.n || k.equals("bookshelf") && full(b));
    }

    /** No free spot is left at the table, so nobody can put a shelf there any more. */
    private static boolean full(Save.Book b) {
        return b.all.getOrDefault("bookshelf", 0) >= Enchants.shelves(1, 1) - integer(Design.section("enchants"), "town", 0);
    }

    /** A step with something that counts for everybody is over with that alone: whoever finds the portal open needs no key. */
    private static boolean over(JsonObject json, JsonObject s, Save.Book b, Save.Quest q) {
        List<Want> all = wants(json, s), some = all.stream().filter(w -> w.keys.stream().anyMatch(Quests::shared)).toList();
        return (some.isEmpty() ? all : some).stream().allMatch(w -> met(b, q, str(s, "id", ""), w));
    }

    /** "Ann beat the Road Giant" when somebody else did this for all, else "". */
    static String by(ServerPlayer p, String key) {
        Save save = Save.of(p.server);
        if (!shared(key) || !save.all.containsKey(key) || save.own(p).seen.containsKey(key) || save.own(p).seen.containsKey("fought:" + key.substring(key.indexOf(':') + 1))) return "";
        String who = save.own.values().stream().filter(b -> b.seen.containsKey(key)).map(b -> b.name).filter(n -> !n.isEmpty()).sorted().findFirst().orElse("A friend"), what = key.substring(key.indexOf(':') + 1);
        if (key.startsWith("portal:")) return who + " opened the portal to " + Portals.the(what);
        if (key.startsWith("lamp:")) return who + " lit the lamp";
        Bosses.Boss boss = Bosses.of(what);
        String name = boss == null ? "" : boss.name();
        return who + " beat " + (name.startsWith("The ") ? low(name) : name).replace(" and The ", " and the ");
    }

    public static boolean recorded(ServerPlayer p, String key) {
        return Save.of(p.server).own(p).seen.getOrDefault(key, 0) > 0;
    }

    static boolean wanted(String signal) {
        return WANTED.contains(signal);
    }

    /** The next reports of a kill are about this creature. */
    static void died(LivingEntity e) {
        TICK.keySet().removeIf(id -> id.startsWith("kill:"));
        where = e.level().dimension();
        spot = e.position();
        died = e.getServer().getTickCount();
    }

    static void signal(ServerPlayer p, String id, int count) {
        if (lent) return;
        if (id.startsWith("set:") || id.startsWith("tools:")) {
            int cut = id.lastIndexOf(':');
            String[] w = id.split(":");
            if (w.length < 3 || !w[w.length - 1].matches("\\d")) return;
            raise(p, w[0].equals("tools") ? id.substring(0, cut) : w[2] + ":" + w[1], Integer.parseInt(id.substring(cut + 1)));
            return;
        }
        String made = id.startsWith("craft:") || id.startsWith("made:") ? "got:" + id.substring(id.indexOf(':') + 1) : id;
        Summons.signal(p, made);
        if (!wanted(made) && !wanted(id) && !id.startsWith("boss:")) return;
        Save save = Save.of(p.server);
        if (id.startsWith("won:")) won = p.server.getTickCount();
        if (id.startsWith("kill:")) kill(save, p, id, count);
        else {
            count(save.own(p), id, count);
            if (shared(id) || id.startsWith("boss:") || id.equals("bookshelf")) save.all.merge(id, count, Integer::sum);
        }
        save.setDirty();
        check(p.server);
    }

    /** All who fought a creature report its death. It counts once for everybody who is near, and for whoever fought it from further away. */
    private static void kill(Save save, ServerPlayer p, String id, int count) {
        if (tick != p.server.getTickCount()) {
            tick = p.server.getTickCount();
            TICK.clear();
        }
        Map<UUID, Integer> reports = TICK.computeIfAbsent(id, k -> new HashMap<>());
        int before = reports.values().stream().mapToInt(i -> i).max().orElse(0), add = reports.merge(p.getUUID(), count, Integer::sum) - before;
        if (!near(p)) count(save.own(p), id, count);
        if (add > 0) for (ServerPlayer o : p.server.getPlayerList().getPlayers()) if (near(o)) count(save.own(o), id, add);
    }

    private static boolean near(ServerPlayer p) {
        return died == p.server.getTickCount() && p.level().dimension() == where && !p.isSpectator() && p.distanceToSqr(spot) <= NEAR * NEAR;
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
        if (save.own(p).seen.getOrDefault(key, 0) >= value) return;
        save.own(p).seen.put(key, value);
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
                for (ServerPlayer p : online) {
                    Save.Book b = save.own(p);
                    for (String id : List.copyOf(b.quests.keySet())) moved |= advance(p, save, b, id);
                    shares(p, b);
                }
            }
        } finally {
            busy = false;
        }
        if (moved) StorySystem.dirty();
    }

    private static boolean advance(ServerPlayer p, Save save, Save.Book b, String id) {
        JsonObject json = Content.get("quests", id);
        Save.Quest q = b.quests.get(id);
        if (json == null || q.done) return false;
        List<JsonObject> news = left(json, q).stream().filter(s -> over(json, s, b, q)).toList();
        if (news.isEmpty()) return false;
        for (JsonObject s : news) {
            q.steps.add(str(s, "id", ""));
            // A boss is told together with its parts, see share().
            String by = by(p, json, s);
            if (!by.isEmpty() && wants(json, s).stream().noneMatch(w -> w.keys.getFirst().startsWith("won:"))) StorySystem.toast(p, "friend", by, "That counts for you, too.", List.of());
        }
        save.setDirty();
        if (!left(json, q).isEmpty()) {
            StorySystem.sound(p, "sfx.quest_step", 1);
            return true;
        }
        q.done = again = true;
        q.have.clear();
        if (!pay(p, json) && p.isDeadOrDying()) OWED.add(p.getUUID());
        StorySystem.toast(p, "done", str(json, "name", id), "", rewards(p, json));
        if (Keeper.of(p).tag().getString("tracked").equals(id)) follow(p);
        return true;
    }

    private static String by(ServerPlayer p, JsonObject json, JsonObject step) {
        return wants(json, step).stream().flatMap(w -> w.keys.stream()).map(k -> by(p, k)).filter(s -> !s.isEmpty()).findFirst().orElse("");
    }

    /** Bosses somebody else has beaten and a quest of this player asks for, or asked for in a log that came from 0.4.1. */
    private static void shares(ServerPlayer p, Save.Book b) {
        // In the tick of the win not all who fought have been told yet.
        if (won == p.server.getTickCount() || p.isDeadOrDying()) return;
        for (String id : List.copyOf(b.quests.keySet())) {
            JsonObject json = Content.get("quests", id);
            if (json != null) for (JsonObject s : objects(json, "steps")) for (Want w : wants(json, s)) for (String k : w.keys) if (k.startsWith("won:") && b.all.containsKey(k)) share(p, b, k);
        }
    }

    /** All that a win brings, once, for somebody who was not there. */
    private static void share(ServerPlayer p, Save.Book b, String key) {
        String place = key.substring(4);
        Bosses.Boss boss = Bosses.of(place);
        CompoundTag paid = Keeper.of(p).sub("paid");
        if (boss == null || b.seen.containsKey(key) || b.seen.containsKey("fought:" + place) || Bosses.wins(p, place) > 0 || paid.getBoolean(key)) return;
        paid.putBoolean(key, true);
        List<ItemStack> parts = boss.drops();
        StorySystem.toast(p, "friend", by(p, key), "That counts for you, too. Your share is in your bag.", parts.stream().map(s -> BuiltInRegistries.ITEM.getKey(s.getItem()) + "*" + s.getCount()).toList());
        parts.forEach(s -> StorySystem.give(p, s));
        lent = true;
        try {
            Hooks.signal(p, key);
        } finally {
            lent = false;
        }
    }

    /** Whoever is dead or away when the boss falls gets their things later and no share. */
    static void fought(MinecraftServer server, UUID who, String place) {
        Save.of(server).own(who).seen.put("fought:" + place, 1);
        Save.of(server).setDirty();
    }

    /** What a note and the talk show: things, the special weapon of the own class, experience. */
    static List<String> rewards(ServerPlayer p, JsonObject json) {
        List<String> out = new ArrayList<>(strings(json, "reward").stream().filter(r -> r.contains(":") && !Hooks.DOERS.containsKey(r.substring(0, r.indexOf(':')))).toList());
        extras(json).stream().filter(x -> x.clazz().equals(Keeper.of(p).tag().getString("class"))).forEach(x -> out.add(x.id()));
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
        int pulls = integer(json, "pulls", 0);
        if (pulls > 0) dev.worldkeepers.economy.gacha.Gacha.free(p, pulls, "");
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
        for (var e : List.copyOf(Save.of(p.server).own(p).quests.entrySet())) {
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
                boolean over = main(q) && objects(q, "steps").stream().allMatch(s -> over(q, s, b, null));
                if (flag(q, "alone", false) || over) start(p, str(q, "id", ""));
            }
            follow(p);
            tell(p);
        }
        check(server);
    }

    /** Says once who has a new side quest. The client shows one after the other, when it is quiet. */
    private static void tell(ServerPlayer p) {
        CompoundTag told = Keeper.of(p).sub("told");
        Set<String> who = new LinkedHashSet<>();
        for (JsonObject q : offers(p)) if (!main(q) && !told.getBoolean(str(q, "id", ""))) {
            told.putBoolean(str(q, "id", ""), true);
            who.add(str(q, "giver", ""));
        }
        for (String id : who) StorySystem.toast(p, "offer", str(Content.get("npcs", id), "name", ""), offer(id), List.of());
    }

    /** "Hettie at The Old Farm has something for you." */
    static String offer(String giver) {
        JsonObject who = Content.get("npcs", giver);
        String at = str(who, "where", "").split(",")[0];
        boolean named = objects(Design.world(giver.substring(0, giver.indexOf(':'))), "places").stream().anyMatch(o -> str(o, "name", "").equals(at));
        return str(who, "name", "") + (at.isEmpty() ? "" : (at.startsWith("Under ") ? " " : " at ") + (named ? at : low(at))) + " has something for you.";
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
        for (JsonObject o : objects(Design.world(pin.substring(0, cut)), "places")) if (str(o, "kind", "").equals("town") && str(o, "id", "").equals(pin.substring(cut + 1))) return Ways.town(p.server, pin.substring(0, cut));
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

    private static void light(JsonObject t, Ways.Way way, String ns) {
        if (!way.label().isEmpty()) t.addProperty("label", way.label());
        if (!way.line().isEmpty()) t.addProperty("text", str(t, "text", "") + "\n" + way.line());
        GlobalPos there = way.at();
        String pin = way.pin().replace('/', ':');
        // The client reads the world from the pin. Without a place there is no pin either: it would look for a person of that name.
        if (there != null && (pin.isEmpty() || Worldkeepers.dimension(pin.substring(0, pin.indexOf(':'))) != there.dimension())) pin = ns(there) + ":" + pin.substring(pin.indexOf(':') + 1);
        t.addProperty("pin", there == null ? ns + ":" : pin);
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
            light(t, new Ways.Way(where(p, str(q, "giver", "")), str(q, "giver", ""), "", ""), world(q));
            JsonArray steps = new JsonArray();
            steps.add(t);
            o.add("steps", steps);
            out.add(o);
        }
        Save.Book b = save.own(p);
        b.quests.forEach((id, q) -> {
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
                String text = done ? str(s, "text", "") : Summons.text(p, s);
                JsonObject t = step(sid, text + (more.isEmpty() ? "" : " " + more), need, have, done, !done && first);
                String by = done ? by(p, json, s) : "";
                if (!by.isEmpty()) t.addProperty("by", by + ".");
                if (!done) {
                    JsonArray items = new JsonArray();
                    for (String item : strings(s, "items")) items.add(item);
                    if (wants.stream().anyMatch(w -> w.keys.getFirst().startsWith("mapped:"))) items.add(world(json) + ":world_map");
                    for (Want w : wants) if (w.keys.getFirst().startsWith("got:") && !met(b, q, sid, w)) items.add(w.keys.getFirst().substring(4));
                    if (!items.isEmpty()) t.add("items", items);
                    if (first) light(t, Ways.of(p, json, s), world(json));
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

    /** At which step of their open quests the others are: [{id, name, at: {quest: step}}], whoever is here first. */
    static JsonArray friends(ServerPlayer p) {
        JsonArray out = new JsonArray();
        Save.of(p.server).own.entrySet().stream().filter(e -> !e.getKey().equals(p.getUUID()) && !e.getValue().name.isEmpty())
                .sorted(Comparator.<Map.Entry<UUID, Save.Book>, Boolean>comparing(e -> p.server.getPlayerList().getPlayer(e.getKey()) == null).thenComparing(e -> e.getValue().name)).limit(8).forEach(e -> {
                    JsonObject o = new JsonObject(), at = new JsonObject();
                    o.addProperty("id", e.getKey().toString());
                    o.addProperty("name", e.getValue().name);
                    e.getValue().quests.forEach((id, q) -> {
                        JsonObject json = q.done ? null : Content.get("quests", id);
                        if (json != null && !left(json, q).isEmpty()) at.addProperty(id, str(left(json, q).getFirst(), "id", ""));
                    });
                    o.add("at", at);
                    out.add(o);
                });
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
