package dev.worldkeepers.test;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.story.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.SavedData;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;

import static dev.worldkeepers.core.Content.*;

public final class StoryTests implements FabricGameTest {
    private static final String TEST = """
            {'npcs':[{'id':'test:oda','name':'Oda','job':'Tester','voice':1,'idle':['Hm.'],'shop':[['minecraft:coal*2','minecraft:lantern*1']],'talk':[
                {'name':'','when':{'quest:test:all':'step:first'},'text':['You came back.'],'ask':[]},
                {'name':'','when':{'quest:test:all':'done'},'text':['Thank you.'],'ask':[]},
                {'name':'','when':{'quest:test:all':'new'},'text':['Help me?'],'ask':[{'text':'Yes','do':['start:test:all'],'goto':null,'when':{}},{'text':'Who?','do':[],'goto':'who','when':{}},{'text':'Secret','do':[],'goto':null,'when':{'item:minecraft:nether_star':1}}]},
                {'name':'who','when':{},'text':['Oda.'],'ask':[{'text':'Ah','do':['flag:test:asked'],'goto':null,'when':{}}]},
                {'name':'','when':{},'text':['Nice day.'],'ask':[]}]}],
             'quests':[
              {'id':'test:all','name':'Everything','cat':'side','giver':'test:oda','why':'','steps':[
                {'id':'first','text':'a','goal':'talk:test:oda'},{'id':'b','text':'b','goal':'kill:minecraft:zombie*2'},{'id':'c','text':'c','goal':'boss:test:king'},
                {'id':'d','text':'d','goal':'have:minecraft:coal*3'},{'id':'e','text':'e','goal':'bring:minecraft:coal*3>test:oda','done':['set:test:fed=yes']},
                {'id':'f','text':'f','goal':'craft:minecraft:stick*4'},{'id':'g','text':'g','goal':'visit:test:place'},
                {'id':'h','text':'h','goal':'use:minecraft:bell','any':true},{'id':'i','text':'i','goal':'signal:test:vented*3','any':true},
                {'id':'never','text':'n','goal':'signal:test:never','when':{'test:fed':'no'}},
                {'id':'j','text':'j','goal':'fact:test:door=open'},{'id':'k','text':'k','goal':'vote:test:egg'}],
               'reward':['minecraft:emerald*5','xp:10','set:test:rewarded=yes'],'then':['test:next'],'needs':{},'after':null},
              {'id':'test:next','name':'Next','cat':'world','giver':null,'steps':[{'id':'z','text':'z','goal':'signal:test:end'}],'reward':[],'then':[],'needs':{'test:gate':'open'}},
              {'id':'test:early','name':'Early','cat':'world','giver':'test:oda','steps':[{'id':'a','text':'a','goal':'boss:test:queen'},{'id':'b','text':'b','goal':'visit:test:hill'},{'id':'c','text':'c','goal':'signal:test:bell'},{'id':'d','text':'d','goal':'have:minecraft:emerald*1'}],'reward':['minecraft:diamond*1'],'then':[]},
              {'id':'links:test','name':'Link','cat':'world','giver':'test:oda','steps':[{'id':'a','text':'a','goal':'signal:links:test_found*2'}],'reward':['minecraft:clay_ball*3'],'then':[]}],
             'votes':[
              {'id':'test:egg','question':'?','keep':{'label':'K','what':'','pays':''},'free':{'label':'F','what':'','pays':''},'share':{'label':'S','what':'','pays':''},'fact':'test:resolution','do':{'free':['set:test:sky=open']}},
              {'id':'test:group','question':'?','keep':{'label':'K','what':'','pays':''},'free':{'label':'F','what':'','pays':''},'share':{'label':'S','what':'','pays':''},'fact':'test:group','do':{}}],
             'collects':[{'id':'test:buttons','name':'Buttons','texts':['one','two'],'n':3,'reward':['minecraft:gold_ingot*2'],'text':''}]}""";
    private static boolean loaded;

    /** Puts the small world above into the content of this run. */
    @SuppressWarnings("unchecked")
    private static void load() {
        if (loaded) return;
        loaded = true;
        try {
            var field = Content.class.getDeclaredField("INDEX");
            field.setAccessible(true);
            var index = (Map<String, Map<String, JsonObject>>) field.get(null);
            JsonParser.parseString(TEST).getAsJsonObject().entrySet().forEach(e -> e.getValue().getAsJsonArray().forEach(x ->
                    index.computeIfAbsent(e.getKey(), k -> new LinkedHashMap<>()).put(x.getAsJsonObject().get("id").getAsString(), x.getAsJsonObject())));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        StorySystem.index();
    }

    private static void is(GameTestHelper t, ServerPlayer p, String quest, String state) {
        String now = Quests.state(p, quest);
        t.assertTrue(now.equals(state), quest + " should be " + state + " but is " + now);
    }

    private static void leave(ServerPlayer... players) {
        for (ServerPlayer p : players) p.server.getPlayerList().remove(p);
    }

    /** The signpost of a world without a quest is sent like a quest, but there is no quest of this name. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void theSignpostHasNoSteps(GameTestHelper t) {
        t.assertTrue(Content.objects(Content.get("quests", "lead"), "steps").isEmpty(), "steps of nothing");
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "story_quest")
    public void everyGoal(GameTestHelper t) {
        load();
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        String q = "test:all";
        is(t, p, q, "new");
        JsonObject page = Talks.open(p, "test:oda", -1);
        t.assertTrue(str(page, "text", "").equals("Help me?") && objects(page, "ask").size() == 3, "two answers and the shop, not the secret: " + page);
        page = Talks.answer(p, 1);
        t.assertTrue(page != null && str(page, "text", "").equals("Oda."), "goto");
        Talks.answer(p, 0);
        t.assertTrue(Keeper.of(p).flag("test:asked"), "flag");
        Talks.open(p, "test:oda", -1);
        Talks.answer(p, 0);
        is(t, p, q, "step:first");
        t.assertTrue(str(Talks.open(p, "test:oda", -1), "text", "").equals("You came back."), "line of the open step");
        is(t, p, q, "step:first");
        Talks.close(p);
        is(t, p, q, "step:b");
        Hooks.signal(p, "kill:minecraft:zombie", 2);
        is(t, p, q, "step:c");
        Hooks.signal(p, "boss:test:king");
        is(t, p, q, "step:d");
        StorySystem.give(p, StorySystem.stack("minecraft:coal*7"));
        Hooks.signal(p, "test:tick");
        is(t, p, q, "step:e");
        Talks.open(p, "test:oda", -1);
        Hooks.run(p, List.of("shop"));
        t.assertTrue(p.getInventory().countItem(Items.COAL) == 4, "three coal handed over");
        t.assertTrue(Facts.get(p.server, "test:fed").equals("yes"), "done action");
        t.assertTrue(Talks.buy(p, 0, 9) == 2 && p.getInventory().countItem(Items.LANTERN) == 2 && p.getInventory().countItem(Items.COAL) == 0, "shop trades what the player can pay");
        Talks.close(p);
        is(t, p, q, "step:f");
        new ItemStack(Items.STICK, 4).onCraftedBy(p.level(), p, 4);
        is(t, p, q, "step:g");
        Hooks.signal(p, "visit:test:place");
        is(t, p, q, "step:h|step:i");
        t.assertTrue(Facts.test(JsonParser.parseString("{'quest:test:all':'step:i'}").getAsJsonObject(), p) && Facts.test(JsonParser.parseString("{'quest:test:all':'active'}").getAsJsonObject(), p), "conditions on parallel steps");
        Hooks.signal(p, "test:vented", 3);
        is(t, p, q, "step:h");
        Hooks.signal(p, "use:minecraft:bell");
        is(t, p, q, "step:j");
        Facts.set(p.server, "test:door", "open");
        is(t, p, q, "step:k");
        Votes.open(p, "test:egg", List.of(p));
        Votes.pick(p, "nonsense");
        is(t, p, q, "step:k");
        Votes.pick(p, "free");
        is(t, p, q, "done");
        t.assertTrue(Facts.get(p.server, "test:resolution").equals("free") && Facts.get(p.server, "test:sky").equals("open"), "vote sets the fact and runs its actions");
        t.assertTrue(p.getInventory().countItem(Items.EMERALD) == 5 && Facts.get(p.server, "test:rewarded").equals("yes"), "reward");
        is(t, p, "test:next", "locked");
        Facts.set(p.server, "test:gate", "open");
        t.runAfterDelay(25, () -> {
            is(t, p, "test:next", "step:z");
            ServerPlayer late = t.makeMockServerPlayerInLevel();
            t.assertTrue(late.getInventory().countItem(Items.EMERALD) == 5, "whoever comes later gets the reward too");
            t.assertTrue(p.getInventory().countItem(Items.EMERALD) == 5, "nobody gets it twice");
            leave(p, late);
            t.succeed();
        });
    }

    /** Somebody who explores first is never stuck. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "story_early")
    public void everythingBefore(GameTestHelper t) {
        load();
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        for (String s : List.of("test:bell", "visit:test:hill", "boss:test:queen")) Hooks.signal(p, s);
        p.getInventory().add(new ItemStack(Items.EMERALD));
        Quests.start(p, "test:early");
        is(t, p, "test:early", "done");
        t.assertTrue(p.getInventory().countItem(Items.DIAMOND) == 1, "reward");
        leave(p);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "story_group", timeoutTicks = 200)
    public void groupVote(GameTestHelper t) {
        load();
        ServerPlayer a = t.makeMockServerPlayerInLevel(), b = t.makeMockServerPlayerInLevel();
        Votes.open(a, "test:group", List.of(a, b));
        Votes.pick(b, "free");
        Votes.pick(a, "keep");
        t.assertTrue(Facts.get(a.server, "test:group").equals("unknown"), "time to change your mind");
        t.runAfterDelay(90, () -> {
            t.assertTrue(Facts.get(a.server, "test:group").equals("keep"), "a tie goes to whoever began it");
            leave(a, b);
            t.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "story_set")
    public void collect(GameTestHelper t) {
        load();
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        Spots.add(p.serverLevel(), "collect", "test:buttons:1", p.blockPosition());
        Spots.add(p.serverLevel(), "item", "minecraft:clock", p.blockPosition().above());
        t.runAfterDelay(50, () -> {
            var have = Keeper.of(p).sub("collects").getIntArray("test:buttons");
            t.assertTrue(have.length == 1 && have[0] == 1, "one piece, once: " + Arrays.toString(have));
            t.assertTrue(p.getInventory().countItem(Items.CLOCK) == 1, "lying item taken once");
            Spots.piece(p, "test:buttons", -1);
            Spots.piece(p, "test:buttons", -1);
            Spots.piece(p, "test:buttons", -1);
            t.assertTrue(p.getInventory().countItem(Items.GOLD_INGOT) == 2, "reward for the set, once");
            leave(p);
            t.succeed();
        });
    }

    /** Two players see the same thing: it counts once, both are paid once, and the save keeps it. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "story_link")
    public void linkTogether(GameTestHelper t) throws ReflectiveOperationException {
        load();
        ServerPlayer a = t.makeMockServerPlayerInLevel(), b = t.makeMockServerPlayerInLevel();
        Quests.start(a, "links:test");
        Hooks.signal(a, "links:test_found");
        Hooks.signal(b, "links:test_found");
        is(t, a, "links:test", "step:a");
        Class<?> type = Class.forName("dev.worldkeepers.story.Save");
        var of = type.getDeclaredMethod("of", net.minecraft.server.MinecraftServer.class);
        var read = type.getDeclaredMethod("read", CompoundTag.class, HolderLookup.Provider.class);
        of.setAccessible(true);
        read.setAccessible(true);
        CompoundTag before = ((SavedData) of.invoke(null, a.server)).save(new CompoundTag(), a.registryAccess());
        t.assertTrue(before.getCompound("quests").contains("links:test") && before.equals(((SavedData) read.invoke(null, before, a.registryAccess())).save(new CompoundTag(), a.registryAccess())), "the save reads back what it wrote");
        t.runAfterDelay(2, () -> {
            Hooks.signal(b, "links:test_found");
            is(t, a, "links:test", "done");
            for (ServerPlayer p : List.of(a, b)) t.assertTrue(p.getInventory().countItem(Items.CLAY_BALL) == 3 && Keeper.of(p).tag().getInt("links") == 1, "reward and one link for each player");
            leave(a, b);
            t.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void numbers(GameTestHelper t) {
        var server = t.getLevel().getServer();
        var when = JsonParser.parseString("{'test:count':['>=2']}").getAsJsonObject();
        t.assertFalse(Facts.test(when, server), "missing is 0");
        Facts.set(server, "test:count", "10");
        t.assertTrue(Facts.test(when, server), "10 >= 2");
        t.assertFalse(Facts.test(JsonParser.parseString("{'test:count':'<10'}").getAsJsonObject(), server), "10 < 10");
        t.succeed();
    }

    /** Walks every quest of every world and says what its author forgot. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void content(GameTestHelper t) {
        Map<String, JsonObject> files = new LinkedHashMap<>();
        Content.namespaces().forEach(ns -> files.put(ns, Content.file(ns)));
        Check check = new Check(files);
        Map<String, List<String>> byWorld = new TreeMap<>();
        for (String x : check.problems) byWorld.computeIfAbsent(world(x, files.keySet()), k -> new ArrayList<>()).add(x);
        List<String> all = new ArrayList<>();
        byWorld.forEach((ns, list) -> {
            list.forEach(x -> all.add(ns + " | " + x));
            list.stream().limit(6).forEach(x -> Worldkeepers.LOG.error("STORY {} | {}", ns, x));
            if (list.size() > 6) Worldkeepers.LOG.error("STORY {} | and {} more: grep '^{}' build/story.txt", ns, list.size() - 6, ns);
        });
        check.hints.forEach(x -> all.add(world(x, files.keySet()) + " | hint | " + x));
        try {
            Files.write(Path.of("../story.txt"), all);
        } catch (IOException e) {
            Worldkeepers.LOG.warn("build/story.txt was not written", e);
        }
        t.assertTrue(check.problems.isEmpty(), check.problems.size() + " story problems. All of them, and hints: build/story.txt");
        t.succeed();
    }

    private static String world(String text, Set<String> known) {
        var m = java.util.regex.Pattern.compile("([a-z_]+)(?=:[a-z])|^[a-z_]+(?=:? )").matcher(text);
        while (m.find()) if (known.contains(m.group())) return m.group();
        return "worldkeepers";
    }

    /** The check itself finds what is broken and leaves alone what is fine. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void contentCheck(GameTestHelper t) {
        JsonObject bad = JsonParser.parseString("""
                {'world':{'act':1,'arrival':'zz:gate','zones':[]},'builds':[{'id':'zz:gate','marks':[{'k':'npc:zz:ann'}]}],
                 'npcs':[{'id':'zz:ann','at':'mark','talk':[{'name':'','when':{'quest:zz:one':'step:nope'},'text':['x'],'ask':[{'text':'go','do':['start:zz:one','start:zz:ghost'],'goto':'gone'}]}]},{'id':'zz:qqqlost','at':'mark','talk':[]}],
                 'mobs':[{'id':'zz:qqqking','kind':'boss','drops':[]},{'id':'zz:rat','kind':'mob','drops':[]}],
                 'quests':[{'id':'zz:one','cat':'main','giver':'zz:ann','steps':[{'id':'a','goal':'boss:zz:qqqking'},{'id':'b','goal':'kill:zz:rat*3'},{'id':'c','goal':'talk:zz:qqqlost'},{'id':'d','goal':'signal:zz:nobody_sends_this'},{'id':'e','goal':'visit:zz:nowhere'},{'id':'f','goal':'have:zz:thing'}]},
                           {'id':'zz:two','cat':'main','giver':'zz:ann','steps':[{'id':'a','goal':'vote:zz:end'}]}],
                 'votes':[{'id':'zz:end','fact':'zz:resolution','do':{}}]}""").getAsJsonObject();
        String all = String.join("\n", new Check(Map.of("zz", bad)).problems);
        for (String s : List.of("zz:ghost", "\"gone\"", "step \"nope\"", "zz:qqqking has no mark", "zz:rat never appears", "zz:qqqlost stands nowhere", "zz:nobody_sends_this", "zz:nowhere", "zz:thing", "nothing starts zz:two", "nothing opens the vote zz:end"))
            t.assertTrue(all.contains(s), "the check misses " + s + " in\n" + all);
        t.assertFalse(all.contains("zz:ann stands nowhere"), all);
        t.succeed();
    }

    private static final class Check {
        final Set<String> problems = new LinkedHashSet<>(), hints = new LinkedHashSet<>();
        private final Map<String, JsonObject> files;
        private final Map<String, Map<String, JsonObject>> index = new HashMap<>();
        private final Map<String, List<String>> marks = new HashMap<>();
        private final Set<String> placed = new HashSet<>(), items = new HashSet<>(), sites = new HashSet<>(), begun = new HashSet<>();
        private final List<String[]> actions = new ArrayList<>();
        private final String java = java();

        Check(Map<String, JsonObject> files) {
            this.files = files;
            files.forEach((ns, f) -> f.entrySet().forEach(s -> {
                if (s.getValue().isJsonArray()) for (JsonElement e : s.getValue().getAsJsonArray()) {
                    if (e.isJsonObject() && e.getAsJsonObject().has("id")) index.computeIfAbsent(s.getKey(), k -> new LinkedHashMap<>()).put(str(e.getAsJsonObject(), "id", ""), e.getAsJsonObject());
                }
            }));
            files.forEach(this::builds);
            collectActions();
            obtainable();
            actions.forEach(a -> action(a[0], a[1]));
            section("npcs").forEach(this::npc);
            section("quests").forEach(this::quest);
            section("votes").forEach(this::vote);
            section("collects").forEach(this::set);
            files.forEach(this::world);
        }

        private Map<String, JsonObject> section(String name) {
            return index.getOrDefault(name, Map.of());
        }

        private void problem(boolean bad, String text) {
            if (bad) problems.add(text);
        }

        /** Every text constant in the Java part, to find signals, items and facts that code hands out. */
        private static String java() {
            StringBuilder out = new StringBuilder();
            Path root = FabricLoader.getInstance().getModContainer(Worldkeepers.ID).orElseThrow().findPath("dev/worldkeepers").orElseThrow();
            try (Stream<Path> all = Files.walk(root)) {
                for (Path p : all.filter(x -> x.toString().endsWith(".class") && !x.toString().contains("/story/") && !x.toString().contains("/test/")).toList()) out.append(Files.readString(p, StandardCharsets.ISO_8859_1));
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
            return out.toString();
        }

        private boolean code(String id) {
            String path = id.substring(id.indexOf(':') + 1);
            return java.contains(id) || path.length() > 3 && java.contains(path);
        }

        /** Marks and blocks of every building that the world really uses. */
        private void builds(String ns, JsonObject file) {
            JsonObject rest = file.deepCopy();
            rest.remove("builds");
            String text = rest.toString(), everywhere = files.values().toString();
            objects(file, "sites").forEach(s -> sites.add(str(s, "id", "")));
            for (String s : List.of("world", "repeats", "changes")) if (file.has(s)) placed.addAll(quoted(file.get(s)));
            for (JsonObject b : objects(file, "builds")) {
                String id = str(b, "id", "");
                if (!text.contains("\"" + id + "\"") && everywhere.split("\"" + id + "\"", -1).length < 3) {
                    hints.add("building " + id + " is not used by any site, repeat, scatter or arrival");
                    continue;
                }
                JsonObject head = b;
                try (InputStream in = Content.build(id)) {
                    if (in != null) {
                        DataInputStream data = new DataInputStream(new GZIPInputStream(in));
                        head = JsonParser.parseString(new String(data.readNBytes(data.readInt()), StandardCharsets.UTF_8)).getAsJsonObject();
                    }
                } catch (IOException e) {
                    problems.add("building " + id + " cannot be read: " + e);
                }
                strings(head, "palette").forEach(s -> placed.add(s.replaceFirst("\\[.*", "")));
                for (JsonObject m : objects(head, "marks")) {
                    String[] k = str(m, "k", "").split(":", 2);
                    if (k.length == 2) marks.computeIfAbsent(k[0], x -> new ArrayList<>()).add(k[1]);
                }
            }
        }

        private static Set<String> quoted(JsonElement e) {
            Set<String> out = new HashSet<>();
            if (e.isJsonArray()) e.getAsJsonArray().forEach(x -> out.addAll(quoted(x)));
            else if (e.isJsonObject()) e.getAsJsonObject().entrySet().forEach(x -> {
                out.add(x.getKey());
                out.addAll(quoted(x.getValue()));
            });
            else if (e.isJsonPrimitive()) out.add(e.getAsString().replaceFirst("\\[.*", ""));
            return out;
        }

        private boolean mark(String kind, String id) {
            return marks.getOrDefault(kind, List.of()).stream().anyMatch(m -> m.equals(id) || m.replaceFirst(":\\d+$", "").equals(id));
        }

        private void act(String where, JsonObject o, String key) {
            strings(o, key).forEach(a -> actions.add(new String[]{where, a}));
        }

        private void collectActions() {
            section("npcs").forEach((id, n) -> objects(n, "talk").forEach(k -> objects(k, "ask").forEach(o -> act(id + ", answer \"" + str(o, "text", "") + "\"", o, "do"))));
            section("quests").forEach((id, q) -> {
                objects(q, "steps").forEach(s -> act("quest " + id + ", step " + str(s, "id", ""), s, "done"));
                act("quest " + id + ", reward", q, "reward");
                strings(q, "then").forEach(x -> actions.add(new String[]{"quest " + id + ", then", "start:" + x}));
            });
            section("votes").forEach((id, v) -> obj(v, "do").keySet().forEach(k -> act("vote " + id + ", " + k, obj(v, "do"), k)));
            section("collects").forEach((id, c) -> act("set " + id + ", reward", c, "reward"));
        }

        private boolean does(String action) {
            return actions.stream().anyMatch(a -> a[1].equals(action));
        }

        private static String id(String spec) {
            return spec.replaceFirst("\\*.*", "").trim();
        }

        private void obtainable() {
            Predicate<JsonElement> add = e -> items.add(id(e.isJsonArray() ? e.getAsJsonArray().get(0).getAsString() : e.getAsString()));
            for (JsonObject m : section("mobs").values()) for (String k : List.of("drops", "first")) list(m, k).forEach(add::test);
            files.forEach((ns, f) -> obj(f, "loot").entrySet().forEach(l -> {
                if (mark("chest", l.getKey())) l.getValue().getAsJsonArray().forEach(add::test);
                else hints.add("loot " + l.getKey() + " is in no chest, no used building has mark('chest:" + l.getKey().split(":")[1] + "')");
            }));
            section("npcs").values().forEach(n -> list(n, "shop").forEach(s -> items.add(id(s.getAsJsonArray().get(1).getAsString()))));
            actions.forEach(a -> items.add(id(a[1].startsWith("give:") ? a[1].substring(5) : a[1])));
            items.addAll(marks.getOrDefault("item", List.of()));
            section("blocks").forEach((id, b) -> {
                JsonArray ore = list(b, "ore");
                if (!placed.contains(id) && ore.isEmpty()) return;
                String drops = str(b, "drops", "");
                if (!drops.isEmpty()) items.add(drops.equals("self") ? id : drops);
                if (!ore.isEmpty()) items.add(ore.get(0).getAsString());
            });
            for (String s : List.of("families", "armours")) section(s).keySet().forEach(id -> BuiltInRegistries.ITEM.keySet().forEach(k -> {
                if (k.toString().startsWith(id + "_")) items.add(k.toString());
            }));
            boolean more = true;
            while (more) {
                more = false;
                for (JsonObject r : section("recipes").values()) if (strings(r, "in").stream().allMatch(i -> has(id(i)))) more |= items.add(id(str(r, "out", "")));
            }
        }

        private boolean has(String item) {
            return item.startsWith("minecraft:") || items.contains(item) || code(item);
        }

        private static boolean real(String item) {
            return BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(item));
        }

        private void action(String where, String a) {
            String verb = a.split(":", 2)[0], arg = a.contains(":") ? a.substring(a.indexOf(':') + 1) : "";
            if (!Hooks.DOERS.containsKey(verb)) {
                problem(!real(id(a)), where + ": there is no item or action \"" + a + "\"");
                return;
            }
            switch (verb) {
                case "start" -> {
                    begun.add(arg);
                    problem(!section("quests").containsKey(arg), where + ": there is no quest " + arg);
                }
                case "give", "take" -> problem(!real(id(arg)), where + ": there is no item " + arg);
                case "vote" -> problem(!section("votes").containsKey(arg), where + ": there is no vote " + arg);
                case "wake" -> problem(!mark("boss", arg), where + ": boss " + arg + " has no mark('boss:...') in a used building, nothing to wake");
                case "spawn" -> problem(!section("mobs").containsKey(id(arg)) && !section("npcs").containsKey(id(arg)), where + ": there is no creature " + arg);
                case "resident" -> problem(!mark("point", "workshop:resident_" + arg.substring(arg.indexOf(':') + 1)), where + ": the workshop has no mark('point:resident_" + arg.substring(arg.indexOf(':') + 1) + "')");
                case "warp" -> problem(!files.containsKey(arg) && !sites.contains(arg) && !mark("point", arg), where + ": there is no place " + arg);
                default -> {}
            }
        }

        private boolean stands(String npc) {
            JsonObject n = section("npcs").get(npc);
            if (n == null) return false;
            String at = str(n, "at", "mark");
            return mark("npc", npc) || at.startsWith("point:") && mark("point", at.substring(6)) || does("resident:" + npc) || does("spawn:" + npc) || code(npc)
                    || lent(npc) || npc.startsWith("events:")
                    || files.values().stream().anyMatch(f -> objects(f, "changes").stream().anyMatch(c -> objects(c, "ops").stream().anyMatch(o -> str(o, "npc", "").equals(npc) && !str(o, "op", "").equals("gone"))));
        }

        /** Talk copied onto a person the player does meet: Links at__world__name, trades lines_name. */
        private String hostOf(String id) {
            if (id.startsWith("links:at__")) return id.substring("links:at__".length()).replace("__", ":");
            if (id.startsWith("trades:lines_")) return "firstmark:" + id.substring("trades:lines_".length());
            return "";
        }

        private boolean lent(String id) {
            String host = hostOf(id);
            return !host.isEmpty() && section("npcs").containsKey(host);
        }

        private void condition(String where, JsonObject when) {
            when.entrySet().forEach(e -> {
                if (e.getKey().startsWith("item:")) problem(!real(e.getKey().substring(5)), where + ": there is no item " + e.getKey().substring(5));
                if (!e.getKey().startsWith("quest:")) return;
                String id = e.getKey().substring(6);
                JsonObject q = section("quests").get(id);
                problem(q == null, where + ": when asks for quest " + id + ", which does not exist");
                if (q == null) return;
                for (JsonElement v : e.getValue().isJsonArray() ? e.getValue().getAsJsonArray() : List.of(e.getValue())) {
                    String s = v.getAsString();
                    if (s.startsWith("step:")) problem(objects(q, "steps").stream().noneMatch(x -> str(x, "id", "").equals(s.substring(5))), where + ": quest " + id + " has no step \"" + s.substring(5) + "\"");
                }
            });
        }

        private void npc(String id, JsonObject n) {
            problem(!stands(id), id + " stands nowhere, no used building has mark('npc:" + id.split(":")[1] + "')");
            Set<String> names = new HashSet<>();
            objects(n, "talk").forEach(k -> names.add(str(k, "name", "")));
            // Links and TradesSystem copy every donor of one host onto that person, lesson nodes included.
            String host = hostOf(id);
            if (!host.isEmpty()) section("npcs").forEach((other, o) -> {
                if (other.equals(host) || host.equals(hostOf(other))) objects(o, "talk").forEach(k -> names.add(str(k, "name", "")));
            });
            for (JsonObject k : objects(n, "talk")) {
                condition("talk of " + id, obj(k, "when"));
                problem(objects(k, "ask").size() > 4 && objects(k, "ask").stream().filter(o -> obj(o, "when").size() == 0).count() > 4, "talk of " + id + ": more than four answers at \"" + String.join(" ", strings(k, "text")) + "\"");
                for (JsonObject o : objects(k, "ask")) {
                    condition("answer \"" + str(o, "text", "") + "\" of " + id, obj(o, "when"));
                    String go = str(o, "goto", "");
                    problem(!go.isEmpty() && !names.contains(go), "answer \"" + str(o, "text", "") + "\" of " + id + " goes to \"" + go + "\", which is no node");
                }
            }
            for (JsonElement s : list(n, "shop")) for (JsonElement x : s.getAsJsonArray()) problem(!real(id(x.getAsString())), "shop of " + id + ": there is no item " + x.getAsString());
        }

        private void quest(String id, JsonObject q) {
            String giver = str(q, "giver", "");
            problem(!giver.isEmpty() && !section("npcs").containsKey(giver), "quest " + id + ": there is no person " + giver);
            problem(!giver.isEmpty() && !begun.contains(id) && !java.contains("start:" + id), "nothing starts " + id + ". " + giver + " needs an answer with do=['start:" + id.split(":")[1] + "'], or another quest then='" + id.split(":")[1] + "'");
            condition("needs of quest " + id, obj(q, "needs"));
            for (JsonObject s : objects(q, "steps")) {
                String where = "quest " + id + ", step " + str(s, "id", "") + ": ";
                condition(where, obj(s, "when"));
                goal(id, s, where, Quests.goal(s));
                String pin = str(s, "pin", "");
                if (!pin.isEmpty() && !sites.contains(pin) && !mark("point", pin) && !section("npcs").containsKey(pin) && !files.values().toString().contains("\"" + pin + "\"")) problems.add(where + "the pin " + pin + " is no site, point or person");
            }
        }

        private void goal(String quest, JsonObject step, String where, Quests.Goal g) {
            String id = g.id();
            switch (g.kind()) {
                case "talk" -> {
                    problem(!stands(id), where + "nobody can talk to " + id + ", the person stands nowhere");
                    String step1 = "step:" + str(step, "id", "");
                    boolean line = section("npcs").containsKey(id) && objects(section("npcs").get(id), "talk").stream().anyMatch(n -> {
                        String w = obj(n, "when").has("quest:" + quest) ? obj(n, "when").get("quest:" + quest).toString() : "";
                        return w.contains("\"" + step1 + "\"") || w.contains("\"active\"");
                    });
                    if (!line) hints.add(where + id + " has no line for it. Add node(when={'quest:" + quest.split(":")[1] + "': '" + step1 + "'}, ...)");
                }
                case "bring", "have" -> {
                    problem(g.kind().equals("bring") && !stands(g.extra()), where + g.extra() + " stands nowhere");
                    problem(!real(id), where + "there is no item " + id);
                    problem(!has(id), where + id + " cannot be found: no recipe, drop, chest, shop, reward, give: or mark('item:...')");
                }
                case "craft" -> problem(!id.startsWith("minecraft:") && !code(id) && section("recipes").values().stream().noneMatch(r -> id(str(r, "out", "")).equals(id)) && !items.contains(id), where + id + " has no recipe");
                case "kill" -> problem(!id.startsWith("minecraft:") && !appears(id), where + id + " never appears: no spawn in a zone, no mark('mob:...'), no spawn: action, no summon");
                case "boss" -> problem(!mark("boss", id) && !does("spawn:" + id) && !code(id), where + id + " has no mark('boss:...') in a used building");
                case "visit" -> problem(!sites.contains(id) && !mark("point", id), where + "there is no site and no mark('point:...') called " + id);
                case "use" -> problem(!id.startsWith("minecraft:") && !placed.contains(id) && !has(id), where + id + " is in no used building and cannot be made");
                case "signal" -> problem(!does("signal:" + id) && !code(id) && Stream.of("blocks", "items").flatMap(x -> section(x).values().stream()).noneMatch(b -> str(b, "use", "").equals(id)), where + "nothing sends the signal " + id + ". Hooks.signal in Java, a block with use=, or do=['signal:...']");
                case "fact" -> problem(actions.stream().noneMatch(a -> a[1].startsWith("set:" + id + "=")) && section("votes").values().stream().noneMatch(v -> str(v, "fact", "").equals(id)) && !code(id), where + "nothing sets the fact " + id);
                case "vote" -> problem(!section("votes").containsKey(id), where + "there is no vote " + id);
                default -> problems.add(where + "unknown goal " + str(step, "goal", ""));
            }
        }

        private boolean appears(String mob) {
            if (mark("mob", mob) || mark("boss", mob) || code(mob)) return true;
            if (actions.stream().anyMatch(a -> a[1].startsWith("spawn:") && id(a[1].substring(6)).equals(mob))) return true;
            for (JsonObject f : files.values()) for (String s : List.of("world", "changes")) if (f.has(s) && f.get(s).toString().contains("\"" + mob + "\"")) return true;
            return section("mobs").values().stream().anyMatch(m -> !str(m, "id", "").equals(mob) && m.toString().contains(mob));
        }

        private void vote(String id, JsonObject v) {
            problem(!does("vote:" + id) && !java.contains("vote:" + id), "nothing opens the vote " + id + ". It needs do=['vote:" + id.split(":")[1] + "'] in an answer or done=[...] of a step");
            problem(section("quests").values().stream().noneMatch(q -> objects(q, "steps").stream().anyMatch(s -> str(s, "goal", "").equals("vote:" + id))), "no quest ends in vote " + id);
        }

        private void set(String id, JsonObject c) {
            long lying = Stream.of("point", "item", "collect").flatMap(k -> marks.getOrDefault(k, List.of()).stream()).filter(m -> m.replaceFirst(":\\d+$", "").equals(id)).count();
            boolean endless = section("mobs").values().stream().anyMatch(m -> list(m, "drops").toString().contains("\"" + id + "\"")) || code(id)
                    || files.values().stream().anyMatch(f -> obj(f, "loot").entrySet().stream().anyMatch(l -> mark("chest", l.getKey()) && l.getValue().toString().contains("\"" + id + "\"")))
                    || section("npcs").values().stream().anyMatch(n -> list(n, "shop").toString().contains("\"" + id));
            problem(!endless && lying < integer(c, "n", 24), "set " + id + ": only " + lying + " of " + integer(c, "n", 24) + " pieces can be found. Put mark('item:" + id.split(":")[1] + "') into used buildings, or the item into a chest or a drop");
        }

        /** From what a player can start to the vote. */
        private void world(String ns, JsonObject file) {
            Map<String, JsonObject> main = new LinkedHashMap<>();
            objects(file, "quests").forEach(q -> {
                if (str(q, "cat", "").equals("main")) main.put(str(q, "id", ""), q);
            });
            boolean settled = objects(file, "votes").stream().anyMatch(v -> str(v, "fact", "").equals(ns + ":resolution"));
            if (integer(obj(file, "world"), "act", 0) > 0 && !ns.equals("night_shift")) {
                problem(main.isEmpty(), ns + " has no main quest");
                problem(!settled, ns + " has no vote with fact='resolution'");
            }
            Set<String> reached = new HashSet<>();
            Deque<String> todo = new ArrayDeque<>();
            main.keySet().forEach(id -> {
                if (str(main.get(id), "giver", "").isEmpty() && !begun.contains(id) || java.contains("start:" + id)) todo.add(id);
            });
            actions.stream().filter(a -> a[1].startsWith("start:") && !a[0].startsWith("quest ")).forEach(a -> todo.add(a[1].substring(6)));
            while (!todo.isEmpty()) {
                String id = todo.poll();
                if (!reached.add(id)) continue;
                actions.stream().filter(a -> a[0].startsWith("quest " + id + ",") && a[1].startsWith("start:")).forEach(a -> todo.add(a[1].substring(6)));
            }
            // One missing start would otherwise be told once more for every quest behind it.
            if (problems.stream().anyMatch(x -> x.startsWith("nothing starts " + ns + ":"))) return;
            main.keySet().forEach(id -> problem(!reached.contains(id), "main quest " + id + " can never begin, no chain of start: and then= leads to it"));
            if (settled && !main.isEmpty()) problem(main.entrySet().stream().noneMatch(e -> reached.contains(e.getKey()) && objects(e.getValue(), "steps").stream().anyMatch(s -> str(s, "goal", "").startsWith("vote:" + ns))), ns + ": no main quest that can be reached ends in the vote");
        }
    }
}
