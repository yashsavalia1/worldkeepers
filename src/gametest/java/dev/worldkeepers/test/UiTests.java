package dev.worldkeepers.test;

import com.mojang.serialization.JsonOps;
import net.minecraft.Util;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.progress.LoggerChunkProgressListener;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.LevelStorageSource;
import java.io.InputStreamReader;
import dev.worldkeepers.Worldkeepers;
import com.google.gson.JsonElement;
import dev.worldkeepers.world.WorldSystem;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.mob.Difficulty;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.ui.UiSystem;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.ServerOpListEntry;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class UiTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void acts(GameTestHelper t) {
        t.assertValueEqual(UiSystem.act(Map.of()), 0, "prologue");
        t.assertValueEqual(UiSystem.act(Map.of("workshop:resolution", "keep")), 1, "after the workshop");
        t.assertValueEqual(UiSystem.act(Map.of("buried_sun:resolution", "keep", "sleeping_kingdom:resolution", "free")), 2, "two worlds of act I");
        t.assertValueEqual(UiSystem.act(Map.of("bone_orchard:resolution", "keep", "borrowed_moon:resolution", "free")), 3, "two worlds of act II");
        t.assertValueEqual(UiSystem.act(Map.of("false_heaven:resolution", "share")), 4, "after the False Heaven");
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void summary(GameTestHelper t) throws Exception {
        var server = t.getLevel().getServer();
        server.saveEverything(true, false, true);
        var file = server.getWorldPath(LevelResource.ROOT).resolve(UiSystem.SUMMARY);
        t.assertTrue(Files.exists(file), "summary next to level.dat");
        t.assertTrue(JsonParser.parseString(Files.readString(file)).getAsJsonObject().has("act"), "summary has the act");
        t.succeed();
    }

    /** Only the host or an operator decides, nonsense changes nothing, and nobody having decided means Fair. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "difficulty")
    public void difficulty(GameTestHelper t) {
        var server = t.getLevel().getServer();
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        String before = Facts.get(server, Difficulty.FACT), visitors = Facts.get(server, UiSystem.EVENTS);
        UiSystem.ask(p, "events", "off");
        t.assertValueEqual(Facts.get(server, UiSystem.EVENTS), visitors, "a guest does not send the visitors away");
        Facts.set(server, Difficulty.FACT, Facts.UNKNOWN);
        t.assertValueEqual(Difficulty.of(server), Difficulty.FAIR, "nobody decided");
        UiSystem.ask(p, "difficulty", "cruel");
        t.assertValueEqual(Difficulty.of(server), Difficulty.FAIR, "a guest may not decide");
        // The test server gives op() its own level, so the level is named here.
        var ops = server.getPlayerList().getOps();
        ops.add(new ServerOpListEntry(p.getGameProfile(), 1, false));
        UiSystem.ask(p, "difficulty", "cruel");
        t.assertValueEqual(Difficulty.of(server), Difficulty.FAIR, "level 1 is not enough");
        ops.add(new ServerOpListEntry(p.getGameProfile(), 2, false));
        UiSystem.ask(p, "difficulty", "impossible");
        t.assertValueEqual(Difficulty.of(server), Difficulty.FAIR, "nonsense");
        UiSystem.ask(p, "difficulty", "cruel");
        t.assertValueEqual(Difficulty.of(server), Difficulty.CRUEL, "an operator decides");
        UiSystem.ask(p, "difficulty", "gentle");
        t.assertValueEqual(Difficulty.of(server), Difficulty.GENTLE, "and may change it later");
        UiSystem.ask(p, "events", "off");
        t.assertValueEqual(Facts.get(server, UiSystem.EVENTS), "off", "an operator does");
        Facts.set(server, UiSystem.EVENTS, visitors);
        ops.remove(p.getGameProfile());
        Facts.set(server, Difficulty.FACT, before);
        server.getPlayerList().remove(p);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void featsAndTitles(GameTestHelper t) {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        JsonObject many = Content.all("feats").values().stream().filter(f -> Content.integer(f, "count", 1) >= 5 && !Content.str(f, "title", "").isEmpty()).findFirst().orElse(null);
        if (many == null) {
            // No world has handed in feats yet.
            t.succeed();
            return;
        }
        String id = Content.str(many, "id", ""), title = Content.str(many, "title", "");
        int need = Content.integer(many, "count", 1);
        t.assertFalse(Feats.count(p, id, need - 1), "not complete yet");
        UiSystem.ask(p, "title", id);
        t.assertTrue(Feats.behind(p.getUUID()).isEmpty(), "no title before the feat");
        t.assertFalse(Feats.reach(p, id, 1), "progress never goes down");
        t.assertTrue(Feats.count(p, id, 5), "complete");
        t.assertFalse(Feats.count(p, id, 5), "only once");
        t.assertValueEqual(Keeper.of(p).sub("feats").getInt(id), need, "never above the count");
        UiSystem.ask(p, "title", id);
        t.assertTrue(p.getDisplayName().getString().endsWith(title), "the title is behind the name: " + p.getDisplayName().getString());
        UiSystem.ask(p, "title", "");
        t.assertFalse(p.getDisplayName().getString().contains(title), "and comes off");
        p.server.getPlayerList().remove(p);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void records(GameTestHelper t) {
        JsonObject time = JsonParser.parseString("{unit:'seconds',low:true}").getAsJsonObject(), points = JsonParser.parseString("{unit:'points'}").getAsJsonObject();
        t.assertValueEqual(Feats.format(time, 67.44), "1:07.4", "a minute");
        t.assertValueEqual(Feats.format(time, 119.99), "1:59.9", "never 1:60.0");
        t.assertValueEqual(Feats.format(time, 9), "9.0 s", "seconds");
        t.assertValueEqual(Feats.format(points, 42), "42 points", "points");
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        Content.all("records").forEach((id, r) -> {
            boolean low = Content.flag(r, "low", false);
            t.assertTrue(Feats.record(p, id, 50), "the first is a best: " + id);
            t.assertFalse(Feats.record(p, id, low ? 60 : 40), "worse: " + id);
            t.assertTrue(Feats.record(p, id, low ? 40 : 60), "better: " + id);
        });
        p.server.getPlayerList().remove(p);
        t.succeed();
    }

    /** Kills and gear find their way into the logbook. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void logbook(GameTestHelper t) {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        String mob = Content.all("mobs").keySet().iterator().next(), sword = Content.str(Content.objects(Content.all("families").values().iterator().next(), "weapons").getFirst(), "item", "");
        Hooks.signal(p, "kill:" + mob);
        Hooks.signal(p, "kill:" + mob);
        p.getInventory().add(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(sword))));
        for (String id : new String[]{Content.all("npcs").keySet().iterator().next(), mob}) Keeper.of(p).sub("met").putBoolean(id, true);
        UiSystem.look(p);
        t.assertValueEqual(Keeper.of(p).sub("feats").getInt("worldkeepers:good_with_names"), 1, "whoever was fought is not somebody talked to");
        var log = Keeper.of(p).sub("log");
        t.assertValueEqual(log.getCompound("kills").getInt(mob), 2, "two kills");
        t.assertTrue(log.getCompound("own").getBoolean(sword), "the sword was owned");
        p.server.getPlayerList().remove(p);
        t.succeed();
    }

    /** Nobody is asked for more than the worlds hold. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void reachable(GameTestHelper t) {
        long great = Content.all("mobs").values().stream().filter(m -> Content.str(m, "kind", "").contains("boss")).count();
        long relics = Content.all("families").values().stream().filter(f -> f.has("relic")).count();
        Map<String, Long> there = Map.of("great_and_down", great, "nothing_left_standing", great, "bestiary", (long) Content.all("mobs").size(), "odd_collection", relics, "needs_a_bigger_wall", relics,
                "good_boots", (long) Content.all("sites").size(), "better_boots", (long) Content.all("sites").size(), "good_with_names", (long) Content.all("npcs").size(), "own_handwriting", (long) Content.all("records").size());
        there.forEach((id, most) -> {
            JsonObject f = Content.get("feats", "worldkeepers:" + id);
            t.assertTrue(f != null, "missing feat: " + id);
            t.assertTrue(Content.integer(f, "count", 1) <= most, id + " asks for " + Content.integer(f, "count", 1) + ", there are " + most);
        });
        t.succeed();
    }

    /** Quests that other tests have made up. */
    private static boolean made(String id) {
        return id.startsWith("test:") || id.startsWith("zz:");
    }

    /** In every world the first step of the story is known: it begins by itself, or somebody can be named who begins it. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void firstStep(GameTestHelper t) {
        t.assertValueEqual(UiSystem.head("bone_orchard"), "bone_orchard:heel", "the gardener begins it");
        t.assertValueEqual(UiSystem.head("museum"), "", "begins by itself");
        for (String ns : Content.namespaces()) {
            String quest = UiSystem.head(ns);
            if (quest.isEmpty()) continue;
            JsonObject who = Content.get("npcs", Content.str(Content.get("quests", quest), "giver", ""));
            t.assertTrue(who != null && !Content.str(who, "name", "").isEmpty(), quest + " begins with nobody");
        }
        t.succeed();
    }

    /** Every open step of the main story says where to go: a pin, or somebody or something the journal can find. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void everyStepLeadsSomewhere(GameTestHelper t) {
        List<String> lost = new ArrayList<>();
        Content.all("quests").forEach((id, q) -> {
            if (!Content.str(q, "cat", "").equals("main") || made(id)) return;
            for (JsonObject step : Content.objects(q, "steps")) {
                String goal = Content.str(step, "goal", "");
                // Waking up happens in bed and crafting in the hand, wherever that is.
                if (Content.str(step, "pin", "").isEmpty() && !goal.startsWith("talk:") && !goal.startsWith("boss:") && !goal.startsWith("craft:") && !goal.equals("signal:sleeping_kingdom:awake") && !goal.equals("signal:sleeping_kingdom:back_in_bed")) lost.add(id + "/" + Content.str(step, "id", ""));
            }
        });
        t.assertTrue(lost.isEmpty(), "steps without a place: " + lost);
        t.succeed();
    }

    /** Words of people and signs, and the place they speak of: "place", or "place@seen from" if that is not the middle of the world. Empty: no place is meant. The first that fits counts. */
    private static final String[][] SPOKEN = {
            {"north wind", ""}, {"true north", ""}, {"west half", ""}, {"swell from the west", ""}, {"west road", ""}, {"arch in the east. or the west", ""}, {"in the east foot", ""}, {"causeway drain in the east", ""},
            {"west furnace", "buried_sun:west_furnace"}, {"west line", "buried_sun:west_furnace"}, {"fifth street, west side", "buried_sun:west_furnace"}, {"west side of stoke", "buried_sun:west_furnace"},
            {"by the west gate", "buried_sun:west_seam"}, {"west of the shaft", "buried_sun:west_break"}, {"mines are north-west", "buried_sun:royal_mines"}, {"hot in the west", "buried_sun:first_furnace"},
            {"cold in the north", "buried_sun:winter_garden"}, {"stair in the north", "buried_sun:kings_stair"}, {"south, past the white hills", "buried_sun:sunkeepers_temple"}, {"lift in the south", "buried_sun:sunkeepers_temple"},
            {"pipe out south-east", "buried_sun:the_tap"}, {"pipe in the south-east", "buried_sun:the_tap"}, {"on the way east", "buried_sun:forbidden_archives"}, {"wood is in the east", "buried_sun:forbidden_archives"},
            {"west gate", "firstmark:gate_west"}, {"east arch", "firstmark:arch"}, {"noise on the east side", "firstmark:marta"}, {"smith on the east side", "firstmark:marta"},
            {"map shop on the west side", "firstmark:tolly"}, {"royal mines, north-west", "buried_sun:royal_mines"}, {"view at the north edge", "false_heaven:the_view"},
            {"south lawn", "museum:ferry"}, {"north end", "museum:last_exhibit"}, {"north-west lawn", "museum:unfinished_door"}, {"north-east, across the snow", "museum:closed_wing"}, {"closed wing, north-east", "museum:closed_wing"},
            {"window's to the west", "museum:lighthouse"}, {"third gallery, north side", "museum:whale_bell"}, {"biggest bed, east", "bone_orchard:mulch"}, {"shut gate is south-east", "sleeping_kingdom:shut_gate"},
            {"miller sleeps in the south", "sleeping_kingdom:mill"}, {"lull in the north", "sleeping_kingdom:lull"}, {"maze in the east", "sleeping_kingdom:maze"},
            {"pine in the north-east", "sleeping_kingdom:pine"}, {"viaduct far in the north", "sleeping_kingdom:viaduct"},
            {"footbridge to the west", "sleeping_kingdom:far_side@sleeping_kingdom:footbridge"}, {"south end of the yard", "borrowed_moon:loose@borrowed_moon:cutting_yard"},
            {"sky east", "empty_throne:court_sky@empty_throne:chair_hall"}, {"roads west", "empty_throne:court_roads@empty_throne:chair_hall"}};
    private static final Pattern WIND = Pattern.compile("\\b(north|south)(?:-?(east|west))?\\b|\\b(east|west)\\b", Pattern.CASE_INSENSITIVE);

    /** Whoever says "north-west" is right: every direction in a quest, a talk or on a sign is compared with where the place lies. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "ui_directions", timeoutTicks = 2400)
    public void directions(GameTestHelper t) throws Exception {
        List<String> lies = new ArrayList<>();
        for (String ns : Content.namespaces()) if (!made(ns + ":") && !ns.equals("firstmark") && Content.obj(Content.world(ns), "gen").size() > 0) world(t.getLevel().getServer(), ns);
        for (String ns : Content.namespaces()) if (!made(ns + ":")) directions(t.getLevel().getServer(), Content.file(ns), "", "", "", lies);
        t.assertTrue(lies.isEmpty(), lies.size() + " texts send the player the wrong way: " + String.join(" ;; ", lies));
        t.succeed();
    }

    /** The test server only knows the three old dimensions. This adds one of ours, with its real sites. */
    private static void world(MinecraftServer s, String ns) throws Exception {
        if (Worldkeepers.level(s, ns) != null) return;
        try (var in = s.getResourceManager().open(Worldkeepers.dimension(ns).location().withPath("dimension/world.json"))) {
            LevelStem stem = LevelStem.CODEC.parse(s.registryAccess().createSerializationContext(JsonOps.INSTANCE), JsonParser.parseReader(new InputStreamReader(in))).getOrThrow();
            ServerLevel l = new ServerLevel(s, Util.backgroundExecutor(), (LevelStorageSource.LevelStorageAccess) field(s, "storageSource"), new DerivedLevelData(s.getWorldData(), s.getWorldData().overworldData()), Worldkeepers.dimension(ns), stem, LoggerChunkProgressListener.createFromGameruleRadius(0), false, 1851, List.of(), false, s.overworld().getRandomSequences());
            @SuppressWarnings("unchecked") var levels = (Map<ResourceKey<Level>, ServerLevel>) field(s, "levels");
            levels.put(l.dimension(), l);
            ServerWorldEvents.LOAD.invoker().onWorldLoad(s, l);
            var forget = Class.forName("dev.worldkeepers.world.Travel").getDeclaredMethod("forget");
            forget.setAccessible(true);
            forget.invoke(null);
        }
    }

    private static Object field(MinecraftServer s, String name) throws ReflectiveOperationException {
        var f = MinecraftServer.class.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(s);
    }

    private static void directions(MinecraftServer server, JsonElement e, String key, String place, String speaker, List<String> lies) {
        if (e.isJsonArray()) for (JsonElement x : e.getAsJsonArray()) directions(server, x, key, place, speaker, lies);
        else if (e.isJsonObject()) {
            JsonObject o = e.getAsJsonObject();
            String id = Content.str(o, "id", ""), goal = Content.str(o, "goal", ""), pin = Content.str(o, "pin", "");
            if (key.equals("npcs")) speaker = id;
            if (key.equals("sites")) place = id;
            if (key.equals("steps")) place = !pin.isEmpty() ? pin : goal.startsWith("talk:") ? goal.substring(5) : "";
            for (var m : o.entrySet()) if (!m.getKey().equals("body")) directions(server, m.getValue(), m.getKey(), place, speaker, lies);
        } else if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isString()) {
            String text = e.getAsString().toLowerCase(Locale.ROOT);
            if (WIND.matcher(text).matches()) return;
            for (String[] said : SPOKEN) while (text.contains(said[0])) {
                if (!said[1].isEmpty()) lie(server, said[0], said[1], speaker, lies);
                text = text.replaceFirst(Pattern.quote(said[0]), "");
            }
            if (!WIND.matcher(text).find()) return;
            if (place.isEmpty()) lies.add("\"" + e.getAsString() + "\" names a direction, but no place. Add the words to UiTests.SPOKEN");
            else lie(server, text, place, speaker, lies);
        }
    }

    private static void lie(MinecraftServer server, String text, String place, String speaker, List<String> lies) {
        String target = place.split("@")[0], ns = target.substring(0, target.indexOf(':'));
        BlockPos to = WorldSystem.find(server, target);
        var hub = WorldSystem.sites(server, ns).stream().findFirst();
        if (to == null || hub.isEmpty()) {
            lies.add(target + " is nowhere, for \"" + text + "\"");
            return;
        }
        List<BlockPos> from = new ArrayList<>(List.of(place.contains("@") ? WorldSystem.find(server, place.split("@")[1]) : hub.get().center()));
        if (speaker.startsWith(ns + ":") && WorldSystem.find(server, speaker) != null) from.add(WorldSystem.find(server, speaker));
        Matcher m = WIND.matcher(text);
        if (!m.find()) return;
        String wind = m.group().replace("-", "");
        double want = List.of("north", "northeast", "east", "southeast", "south", "southwest", "west", "northwest").indexOf(wind) * 45;
        List<Long> is = from.stream().map(f -> Math.round(Math.toDegrees(Math.atan2(to.getX() - f.getX(), f.getZ() - to.getZ())))).toList();
        if (is.stream().noneMatch(a -> Math.abs(Mth.wrapDegrees(a - want)) <= 50)) lies.add("\"" + text + "\" but " + target + " lies at " + is + " degrees, north is 0, east is 90");
    }

    /** What the pages show has to fit: titles stay short, every feat says how. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void words(GameTestHelper t) {
        List<String> bad = new ArrayList<>();
        Content.all("feats").forEach((id, f) -> {
            if (Content.str(f, "title", "").length() > 28) bad.add(id + ": the title is longer than 28 letters");
            if (Content.str(f, "name", "").length() > 34) bad.add(id + ": the name is longer than 34 letters");
            if (Content.str(f, "how", "").isBlank()) bad.add(id + ": how?");
        });
        t.assertTrue(bad.isEmpty(), String.join("\n", bad));
        t.succeed();
    }
}
