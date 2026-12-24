package dev.worldkeepers.test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.story.Quests;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.story.Talks;
import dev.worldkeepers.story.Votes;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

import static dev.worldkeepers.core.Content.*;

/** Plays the whole story without a body: real talks, votes, facts and quests, pretended fights and walks. */
public final class CampaignTests implements FabricGameTest {
    private static final String ENDING = "empty_throne:ending";
    private static final Map<String, String> ENDS = Map.of("keep", "inherit", "free", "release", "share", "destroy", "other", "complete");

    private static final int BATCHES = 4;
    /** 12 already finish every quest and give every answer: WK_ROUTES=12 ./check test Campaign on a busy machine. */
    private static final int ROUTES = Math.max(12, Integer.parseInt(System.getenv().getOrDefault("WK_ROUTES", "24")));
    /** Over all batches: finished quests, answers given, and what stayed open with its last state. */
    private static final Set<String> DONE = new TreeSet<>(), ANSWERS = new TreeSet<>();
    private static final Map<String, String> OPEN = new TreeMap<>();
    private static final List<String> OUT = new ArrayList<>();
    /**
     * The only facts this test writes itself, because a walk or a fight does it in the game: the class and the line that
     * writes each. What content or a vote sets has to come from there.
     */
    private static final Map<String, String> CODE = new TreeMap<>();
    static {
        for (String isle : List.of("wet", "cold", "road", "night", "bone", "tide", "proof")) CODE.put("workshop:isle_" + isle, "Workshop|Facts.set(p.server, \"workshop:isle_\" + k, \"done\")");
        for (String camp : List.of("toll", "bend", "heel", "turn")) CODE.put("last_migration:reached_" + camp, "LastMigration|Facts.set(s, REACHED.get(CAMPS.indexOf(to)), \"yes\")");
        for (String n : List.of("first", "second", "third")) {
            CODE.put("empty_throne:" + n + "_court", "EmptyThrone|for (String f : List.of(\"first_court\", \"second_court\", \"third_court\"))");
            CODE.put("empty_throne:" + n + "_hour", "EmptyThrone|List.of(\"first_hour\", \"second_hour\", \"third_hour\").get((int) won)");
        }
        for (String b : List.of("isle_wet", "isle_cold", "isle_road", "isle_night", "isle_bone", "isle_tide", "isle_proof", "yard")) CODE.put("workshop:bridge_" + b, "Workshop|Facts.set(level.getServer(), built(id), \"done\")");
        CODE.put("firstmark:museum_seen", "Firstmark|Facts.set(p.server, \"firstmark:museum_seen\", \"yes\")");
        CODE.put("museum:act2", "Museum|Facts.set(s, NS + \"act2\", \"open\")");
        CODE.put("last_migration:loaded", "LastMigration|set(s, \"loaded\", String.valueOf(loaded + (on ? -1 : 1)))");
        CODE.put("last_migration:line", "LastMigration|set(s, \"line\", \"walking\")");
        CODE.put("last_migration:lid", "LastMigration|set(s, \"lid\", \"open\")");
        CODE.put("sleeping_kingdom:noon", "SleepingKingdom|Facts.set(server, NS + \":noon\", \"open\")");
        for (int i = 0; i < 6; i++) CODE.put("bone_orchard:wick" + i, "BoneOrchardExtra|Facts.set(p.server, id(WICKS[i]), \"lit\")");
        CODE.put("bone_orchard:eyes", "BoneOrchardExtra|Facts.set(p.server, id(\"eyes\"), \"lit\")");
        CODE.put("seventh_expedition:heard_three", "SeventhExpedition|set(s, \"heard_three\", \"yes\")");
        CODE.put("seventh_expedition:wheels", "SeventhExpedition|set(p.server, \"wheels\", \"\" + have)");
        CODE.put("seventh_expedition:coupling", "SeventhExpedition|set(p.server, \"coupling\", \"open\")");
        CODE.put("empty_throne:draft", "EmptyThrone|Facts.set(l.getServer(), NS + \":draft\", \"seen\")");
    }
    private static final Set<String> WROTE = new TreeSet<>();
    /** What content and votes set. The test waits for these. */
    private final Set<String> told = new HashSet<>();
    /** The game picks the order of the batches. */
    private static int ran;

    /**
     * shift: the stance of each vote, turned one further for every route. skip: worlds this player never visits.
     * relay: again and again the player leaves for good and a new one goes on alone, with an empty bag.
     */
    private record Plan(String name, int shift, String ending, Set<String> skip, boolean relay) {}

    private final Set<String> arrival = new TreeSet<>();
    private final Map<String, String> crashes = new TreeMap<>();
    private final Map<String, Integer> used = new HashMap<>();
    private Random random;
    private ServerPlayer p;
    private Plan plan;
    private boolean last, curious;
    private GameTestHelper game;

    @GameTest(template = EMPTY_STRUCTURE, batch = "zz_campaign1", timeoutTicks = 200)
    public void routes1(GameTestHelper t) throws Exception {
        routes(t, 0);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "zz_campaign2", timeoutTicks = 200)
    public void routes2(GameTestHelper t) throws Exception {
        routes(t, 1);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "zz_campaign3", timeoutTicks = 200)
    public void routes3(GameTestHelper t) throws Exception {
        routes(t, 2);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "zz_campaign4", timeoutTicks = 200)
    public void routes4(GameTestHelper t) throws Exception {
        routes(t, 3);
    }

    /** Every fourth route visits all worlds, the others leave out one of each act. Every vote gets every answer. */
    private static Plan plan(int i) {
        String[] ends = {"keep", "free", "share", "other"};
        List<String> one = List.of("buried_sun", "last_migration", "sleeping_kingdom"), two = List.of("bone_orchard", "borrowed_moon", "seventh_expedition");
        Set<String> skip = i % 4 == 3 ? Set.of() : Set.of(one.get(i % 3), two.get((i / 3 + i) % 3));
        return new Plan("run " + i, i, i % 4 == 3 ? "other" : ends[i / 2 % 4], skip, i / BATCHES % 2 == 1);
    }

    private void routes(GameTestHelper t, int batch) throws Exception {
        MinecraftServer server = t.getLevel().getServer();
        Map<String, Hooks.Doer> before = new HashMap<>(Hooks.DOERS);
        for (String verb : List.of("warp", "spawn", "wake")) Hooks.DOERS.put(verb, (player, arg) -> {});
        int bad = 0;
        game = t;
        Quests.actions((where, a) -> {
            if (a.startsWith("set:")) told.add(a.substring(4, a.indexOf('=')));
        });
        all("votes").forEach((id, v) -> told.add(str(v, "fact", id.substring(0, id.indexOf(':')) + ":resolution")));
        CODE.forEach((fact, at) -> safe("source of " + fact, () -> {
            String[] a = at.split("\\|", 2);
            if (!Files.readString(Path.of("../../src/main/java/dev/worldkeepers/worlds/" + a[0] + ".java")).contains(a[1])) throw new IllegalStateException(a[0] + " no longer writes " + fact);
        }));
        try {
            for (int i = batch; i < ROUTES; i += BATCHES) {
                plan = plan(i);
                random = new Random(plan.name.hashCode());
                used.clear();
                last = curious = false;
                reset(server);
                p = t.makeMockServerPlayerInLevel();
                int rounds = play(server);
                List<String> open = new ArrayList<>();
                for (var q : all("quests").entrySet()) {
                    String id = q.getKey(), state = Quests.state(p, id);
                    if (fake(id)) continue;
                    if (state.equals("done")) DONE.add(id);
                    else {
                        OPEN.put(id, state);
                        if (str(q.getValue(), "cat", "").equals("main") && !plan.skip.contains(id.substring(0, id.indexOf(':')))) open.add(id + " is " + state);
                    }
                }
                String end = Facts.get(server, ENDING), act = Facts.get(server, "worldkeepers:act");
                // Without all nine signatures the fourth ending is refused, and the keeper takes the chair.
                String wanted = plan.ending.equals("other") && !plan.skip.isEmpty() ? "keep" : plan.ending;
                boolean ok = open.isEmpty() && end.equals(ENDS.get(wanted));
                if (!ok) bad++;
                OUT.add((ok ? "OK   " : "STUCK ") + plan.name + ", without " + plan.skip + ": act " + act + ", ending " + end + " (wanted " + wanted + (wanted.equals(plan.ending) ? "" : ", asked for " + plan.ending) + "), " + rounds + " rounds" + (plan.relay ? ", in relay" : ""));
                open.forEach(o -> OUT.add("     " + o));
                server.getPlayerList().remove(p);
            }
        } finally {
            Hooks.DOERS.putAll(before);
            reset(server);
        }
        crashes.forEach((k, v) -> OUT.add("CRASH " + k + " <- " + v));
        List<String> never = new ArrayList<>();
        if (++ran == BATCHES) {
            all("quests").keySet().stream().filter(id -> !fake(id) && !DONE.contains(id)).forEach(id -> never.add("never finished: " + id + " " + OPEN.get(id)));
            all("votes").forEach((id, v) -> {
                for (String key : ENDS.keySet()) if (!fake(id) && v.has(key) && v.get(key).isJsonObject() && !ANSWERS.contains(id + "=" + key)) never.add("never answered: " + id + "=" + key);
            });
            OUT.addAll(never);
            OUT.add("only Java can start these: " + arrival);
            OUT.add("facts this test wrote itself: " + WROTE);
        }
        Files.write(Path.of(System.getProperty("wk.out", "../campaign.txt")), OUT);
        t.assertTrue(bad == 0 && crashes.isEmpty() && never.isEmpty(), bad + " routes got stuck, " + crashes.size() + " crashes, " + never.size() + " things never happened, see build/campaign.txt");
        t.succeed();
    }

    private static boolean fake(String id) {
        return id.startsWith("test:") || id.startsWith("zz:") || id.startsWith("links:test");
    }

    private <T> List<T> mixed(Collection<T> all) {
        List<T> out = new ArrayList<>(all);
        Collections.shuffle(out, random);
        return out;
    }

    private int play(MinecraftServer server) throws Exception {
        Set<String> auto = new LinkedHashSet<>(CampaignTests.<Set<String>>field(Quests.class, "AUTO")), started = new HashSet<>();
        Quests.actions((where, a) -> {
            if (a.startsWith("start:")) started.add(a.substring(6));
        });
        // A world's first quest may be started by its Java when the player arrives.
        all("quests").forEach((id, q) -> {
            if (!started.contains(id) && auto.add(id)) arrival.add(id);
        });
        Method second = Quests.class.getDeclaredMethod("second", MinecraftServer.class);
        second.setAccessible(true);
        for (int round = 1; round < 600; round++) {
            if (plan.relay && random.nextInt(12) == 0) relay(server);
            String now = snapshot(server);
            safe("second", () -> second.invoke(null, server));
            for (String id : mixed(auto)) if (open(id) && Quests.state(p, id).equals("new")) safe("start " + id, () -> Quests.start(p, id));
            for (String id : mixed(all("quests").keySet())) {
                if (!open(id) || !Quests.state(p, id).startsWith("step:")) continue;
                for (String s : Quests.state(p, id).split("\\|")) {
                    for (JsonObject step : objects(get("quests", id), "steps")) if (("step:" + str(step, "id", "")).equals(s)) safe(id + " step " + str(step, "id", ""), () -> act(id, step));
                }
            }
            if (!now.equals(snapshot(server))) continue;
            int met = 0;
            boolean news = false;
            for (String npc : mixed(all("npcs").keySet())) {
                if (!open(npc)) continue;
                safe("talk " + npc, () -> talk(npc));
                // The next round sees everybody again, so there is no need to finish this one.
                if (++met % 20 == 0 && (news = !now.equals(snapshot(server)))) break;
            }
            if (news || !now.equals(snapshot(server))) continue;
            if (!curious) {
                curious = true;
                // What a walk through the place does: Java sets these, no line of content.
                if (open("last_migration:")) {
                    Facts.set(server, "last_migration:lid", "open");
                    WROTE.add("last_migration:lid");
                }
                for (String npc : mixed(all("npcs").keySet())) if (open(npc)) safe("curious " + npc, () -> bring(npc));
                continue;
            }
            if (last) return round;
            last = true;
        }
        return 600;
    }

    private interface Act {
        void run() throws Exception;
    }

    private void safe(String what, Act act) {
        try {
            act.run();
        } catch (Exception e) {
            Throwable c = e.getCause() == null ? e : e.getCause();
            // Test games have no other dimensions.
            if (String.valueOf(c.getMessage()).contains("because \"level\" is null")) return;
            String at = Arrays.stream(c.getStackTrace()).filter(f -> f.getClassName().startsWith("dev.worldkeepers") && !f.getClassName().contains(".test.")).limit(3).map(f -> f.getFileName() + ":" + f.getLineNumber()).toList().toString();
            crashes.merge(at + " " + c, what, (a, b) -> a.length() > 90 || a.contains(b) ? a : a + ", " + b);
        }
    }

    private boolean open(String id) {
        String ns = id.substring(0, id.indexOf(':'));
        if (plan.skip.contains(ns) || fake(id)) return false;
        return ns.equals("firstmark") || ns.equals("links") || ns.equals(Worldkeepers.ID) || Facts.get(p.server, ns + ":gate").equals("open");
    }

    private void relay(MinecraftServer server) throws Exception {
        server.getPlayerList().remove(p);
        p = game.makeMockServerPlayerInLevel();
        call(Quests.class, "login", new Class[]{ServerPlayer.class}, p);
    }

    private static Object call(Class<?> in, String name, Class<?>[] types, Object... with) throws Exception {
        Method m = in.getDeclaredMethod(name, types);
        m.setAccessible(true);
        return m.invoke(null, with);
    }

    /** A full bag is emptied into a chest at home. */
    private void room() {
        int free = p.getInventory().getFreeSlot();
        if (free >= 0 && free <= 24) return;
        p.getInventory().clearContent();
        Keeper.of(p).tag().remove("lent");
    }

    /** What the step asks for has to be in the bag of whoever plays now, if the story had it before. */
    private void lent(String quest, JsonObject step) throws Exception {
        Class<?> shares = Class.forName("dev.worldkeepers.story.Shares");
        room();
        call(shares, "check", new Class[]{ServerPlayer.class, boolean.class}, p, true);
        Class<?> saves = Class.forName("dev.worldkeepers.story.Save");
        Object save = call(saves, "of", new Class[]{MinecraftServer.class}, p.server);
        for (Object need : (List<?>) call(shares, "needs", new Class[]{String.class, JsonObject.class}, quest, step)) {
            String item = (String) value(need, "item");
            if (!(boolean) call(shares, "known", new Class[]{saves, need.getClass()}, save, need)) continue;
            int have = StorySystem.count(p, item);
            if (have < (int) value(need, "n")) crashes.merge("nobody has " + item, quest + " step " + str(step, "id", "") + " in " + plan.name, (a, b) -> a);
        }
    }

    private static Object value(Object of, String name) throws Exception {
        Field f = of.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(of);
    }

    private void act(String quest, JsonObject step) throws Exception {
        lent(quest, step);
        Quests.Goal g = Quests.goal(step);
        switch (g.kind()) {
            case "talk" -> talk(g.id());
            case "have" -> StorySystem.give(p, StorySystem.stack(g.id() + "*" + g.n()));
            case "bring" -> {
                StorySystem.give(p, StorySystem.stack(g.id() + "*" + g.n()));
                talk(g.extra());
            }
            case "fact" -> {
                if (CODE.containsKey(g.id())) {
                    Facts.set(p.server, g.id(), g.extra().split("\\|")[0].replaceAll("[<>=]", ""));
                    WROTE.add(g.id());
                } else if (!told.contains(g.id())) throw new IllegalStateException("nothing in the game writes " + g.id());
            }
            case "vote" -> {
                if (g.id().equals(ENDING) && !last) return;
                Votes.open(p, g.id(), List.of(p));
                ballot();
            }
            case "boss" -> {
                String ns = g.id().substring(0, g.id().indexOf(':'));
                Facts.set(p.server, ns + ":boss_" + g.id().substring(ns.length() + 1), "beaten");
                for (JsonElement e : list(get("mobs", g.id()), "first")) {
                    String item = e.isJsonArray() ? e.getAsJsonArray().get(0).getAsString() : e.isJsonObject() ? str(e.getAsJsonObject(), "item", "") : e.getAsString();
                    if (item.contains(":")) StorySystem.give(p, StorySystem.stack(item));
                }
                Hooks.signal(p, "boss:" + g.id());
            }
            default -> {
                // The order book writes the class down before it tells anybody.
                if (g.id().equals("worldkeepers:class_chosen")) Keeper.of(p).tag().putString("class", "swordsman");
                // Firstmark.learned writes these down before it tells anybody, too.
                if (g.id().startsWith("firstmark:first_")) Keeper.of(p).sub("flags").putBoolean(g.id(), true);
                Hooks.signal(p, g.kind().equals("signal") ? g.id() : g.kind() + ":" + g.id(), g.n());
            }
        }
        call(Quests.class, "check", new Class[]{MinecraftServer.class, ServerPlayer.class}, p.server, p);
        room();
    }

    /** Shows somebody the things they would only start a quest for. */
    private void bring(String npc) throws Exception {
        for (JsonObject n : objects(get("npcs", npc), "talk")) for (JsonObject a : objects(n, "ask")) {
            if (strings(a, "do").stream().noneMatch(d -> d.startsWith("start:")) && str(a, "goto", "").isEmpty()) continue;
            boolean held = false;
            for (String key : obj(a, "when").keySet()) {
                if (!key.startsWith("item:")) continue;
                StorySystem.give(p, StorySystem.stack(key.substring(5) + "*1"));
                held = true;
            }
            if (held) talk(npc);
        }
    }

    private void talk(String npc) throws Exception {
        for (int i = 0; i < 2; i++) {
            JsonObject page = Talks.open(p, npc, -1);
            for (int n = 0; n < 12 && page != null; n++) {
                List<JsonObject> ask = objects(page, "ask");
                if (ask.isEmpty()) break;
                String where = npc + "|" + str(page, "text", "") + "|";
                int best = 0;
                double least = Double.MAX_VALUE;
                for (int k = 0; k < ask.size(); k++) {
                    double u = used.getOrDefault(where + str(ask.get(k), "text", ""), 0) + random.nextDouble() * .9;
                    if (str(ask.get(k), "icon", "").equals("!")) u -= 99;
                    if (u < least) {
                        least = u;
                        best = k;
                    }
                }
                used.merge(where + str(ask.get(best), "text", ""), 1, Integer::sum);
                page = Talks.answer(p, best);
                ballot();
            }
            Talks.close(p);
        }
    }

    private void ballot() throws Exception {
        Object now = field(Votes.class, "now");
        if (now == null) return;
        Field f = now.getClass().getDeclaredField("id");
        f.setAccessible(true);
        String id = (String) f.get(now);
        if (id.equals(ENDING)) {
            Votes.pick(p, last ? plan.ending : "");
            if (last && field(Votes.class, "now") != null) Votes.pick(p, "keep");
        } else {
            String[] ways = get("votes", id).get("other") instanceof JsonObject ? new String[]{"keep", "free", "share", "other"} : new String[]{"keep", "free", "share"};
            Votes.pick(p, ways[Math.floorMod(id.hashCode() + plan.shift, ways.length)]);
        }
        ANSWERS.add(id + "=" + ENDS.entrySet().stream().filter(e -> id.equals(ENDING) && e.getValue().equals(Facts.get(p.server, ENDING))).map(Map.Entry::getKey).findFirst().orElse(Facts.get(p.server, str(get("votes", id), "fact", ""))));
    }

    private String snapshot(MinecraftServer server) {
        StringBuilder s = new StringBuilder();
        for (String id : all("quests").keySet()) s.append(Quests.state(p, id)).append(';');
        return s + new TreeMap<>(Facts.all(server)).toString();
    }

    @SuppressWarnings("unchecked")
    private static <T> T field(Class<?> in, String name) throws Exception {
        Field f = in.getDeclaredField(name);
        f.setAccessible(true);
        return (T) f.get(null);
    }

    /** An empty story and no facts, as in a new save. */
    private static void reset(MinecraftServer server) throws Exception {
        Class<?> save = Class.forName("dev.worldkeepers.story.Save");
        Method of = save.getDeclaredMethod("of", MinecraftServer.class);
        of.setAccessible(true);
        Object s = of.invoke(null, server);
        for (String name : List.of("quests", "seen", "votes")) {
            Field f = save.getDeclaredField(name);
            f.setAccessible(true);
            ((Map<?, ?>) f.get(s)).clear();
        }
        for (String name : List.of("pending", "had")) {
            Field f = save.getDeclaredField(name);
            f.setAccessible(true);
            ((Set<?>) f.get(s)).clear();
        }
        CampaignTests.<Map<?, ?>>field(Quests.class, "TICK").clear();
        for (String key : List.copyOf(Facts.all(server).keySet())) Facts.set(server, key, Facts.UNKNOWN);
    }
}
