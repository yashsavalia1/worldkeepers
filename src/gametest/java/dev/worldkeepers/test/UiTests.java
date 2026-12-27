package dev.worldkeepers.test;

import dev.worldkeepers.boss.Bosses;
import dev.worldkeepers.combat.Forge;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.story.StorySystem;
import java.util.HashSet;
import java.util.Set;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.mob.Difficulty;
import dev.worldkeepers.ui.UiSystem;
import dev.worldkeepers.world.Spread;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.ServerOpListEntry;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class UiTests implements FabricGameTest {
    /** How far a save has come follows from the worlds somebody has reached. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void acts(GameTestHelper t) {
        t.assertValueEqual(UiSystem.act(Map.of()), 0, "at the beginning");
        t.assertValueEqual(UiSystem.act(Map.of("workshop:reached", "yes")), 0, "in the first three worlds");
        t.assertValueEqual(UiSystem.act(Map.of("workshop:reached", "yes", "last_migration:reached", "yes")), 1, "in one of worlds 4 to 6");
        t.assertValueEqual(UiSystem.act(Map.of("bone_orchard:reached", "yes")), 2, "in one of worlds 7 to 9");
        t.assertValueEqual(UiSystem.act(Map.of("false_heaven:reached", "yes")), 3, "in the Sky City");
        t.assertValueEqual(UiSystem.act(Map.of("empty_throne:reached", "yes")), 4, "in the palace");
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

    /** What the page "This world" and the map show: every place of the plan, once, and where the boss is. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void everyPlaceIsListed(GameTestHelper t) {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        List<String> want = Content.objects(Design.world("firstmark"), "places").stream().map(o -> Content.str(o, "id", "")).toList();
        JsonObject world = UiSystem.world(p);
        List<JsonObject> all = Content.objects(world, "places");
        t.assertTrue(want.size() > 5, "the plan has places");
        t.assertValueEqual(all.stream().map(o -> Content.str(o, "id", "")).toList(), want, "the places of the Overworld");
        t.assertFalse(Content.flag(world, "map", true), "no map yet");
        JsonObject fort = all.stream().filter(o -> Content.str(o, "id", "").equals("fort")).findFirst().orElseThrow();
        t.assertValueEqual(Content.integer(fort, "count", -1), 0, "no fort cleared yet");
        Keeper.of(p).sub("dungeons").putBoolean("done:firstmark/fort@3,4", true);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, StorySystem.stack("firstmark:world_map"));
        net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.invoker().interact(p, p.level(), net.minecraft.world.InteractionHand.MAIN_HAND);
        t.assertTrue(p.getMainHandItem().isEmpty(), "the map is used up");
        Keeper.of(p).sub("bosses").putInt(Bosses.last("firstmark").mobs().getFirst(), 1);
        world = UiSystem.world(p);
        t.assertTrue(Content.flag(world, "map", false), "the map counts");
        for (JsonObject o : Content.objects(world, "places")) {
            String id = Content.str(o, "id", "");
            t.assertValueEqual(Content.integer(o, "count", -1), id.equals("fort") ? 1 : 0, "cleared: " + id);
            t.assertValueEqual(Content.flag(o, "done", false), id.equals("giants_rest"), "done: " + id);
        }
        p.server.getPlayerList().remove(p);
        t.succeed();
    }

    /** The crafted map shows all dungeons around, not the next one of each kind, and everybody who gives a quest can be found. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void theMapKnowsEveryPlace(GameTestHelper t) {
        var level = t.getLevel();
        int[] sheet = Spread.sheet(level, t.absolutePos(net.minecraft.core.BlockPos.ZERO));
        t.assertTrue(sheet != null && sheet[2] - sheet[0] == 2400, "a sheet of 2400 blocks");
        List<Spread.Spot> all = Spread.all(level, sheet);
        for (String place : List.of("firstmark/fort", "firstmark/cellar", "firstmark/watchtower")) {
            List<Spread.Spot> some = all.stream().filter(s -> s.place().equals(place)).toList();
            t.assertTrue(some.size() > 8, some.size() + " of " + place);
            Spread.Spot next = Spread.nearest(level, place, new net.minecraft.core.BlockPos((sheet[0] + sheet[2]) / 2, 64, (sheet[1] + sheet[3]) / 2), s -> true);
            t.assertTrue(some.contains(next), "the next one is on it: " + place);
        }
        t.assertValueEqual((int) all.stream().map(Spread.Spot::key).distinct().count(), all.size(), "each one once");
        List<String> lost = new ArrayList<>();
        Content.all("quests").forEach((id, q) -> {
            String who = Content.str(q, "giver", "");
            if (!id.startsWith("test:") && !id.startsWith("zz:") && who.contains(":") && dev.worldkeepers.world.WorldSystem.locate(t.getLevel().getServer(), who) == null) lost.add(who);
        });
        System.out.println("GIVERS WITHOUT A PLACE " + new java.util.TreeSet<>(lost));
        t.assertTrue(lost.stream().noneMatch(w -> w.startsWith("firstmark:")), "nobody knows where they live: " + lost);
        t.succeed();
    }

    /** Nobody reads "get this" without a word about where it comes from. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void everythingAskedForIsExplained(GameTestHelper t) {
        Set<String> made = new HashSet<>();
        for (String section : new String[]{"worlds", "gates"}) Design.section(section).entrySet().forEach(w -> Content.objects(w.getValue().getAsJsonObject(), "recipes").forEach(r -> made.add(Content.str(r, "out", ""))));
        List<String> bad = new ArrayList<>();
        int[] seen = {0};
        Content.all("quests").forEach((id, q) -> {
            if (id.startsWith("test:") || id.startsWith("zz:")) return;
            for (JsonObject step : Content.objects(q, "steps")) for (String want : Content.strings(step, "want")) {
                if (!want.startsWith("got:")) continue;
                seen[0]++;
                String item = want.substring(4).split("[*|]")[0];
                if (Forge.where(item).isEmpty() && !made.contains(item)) bad.add(id + " " + item);
            }
        });
        t.assertTrue(seen[0] > 200, "only " + seen[0] + " things looked at");
        t.assertTrue(bad.isEmpty(), "nobody says where these come from: " + bad);
        t.succeed();
    }

    /** Every step of the main way leads to a place, or it is something one makes. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void everyStepLeadsSomewhere(GameTestHelper t) {
        List<String> lost = new ArrayList<>();
        Content.all("quests").forEach((id, q) -> {
            if (!Content.str(q, "cat", "").equals("main") || id.startsWith("test:") || id.startsWith("zz:")) return;
            for (JsonObject step : Content.objects(q, "steps")) if (Content.str(step, "pin", "").isEmpty() && Content.strings(step, "want").stream().noneMatch(w -> w.matches("(mapped|storage|got|weapon|armor|tools|portal|in|did|enchanted|bookshelf|trial).*"))) lost.add(id + "/" + Content.str(step, "id", "") + " " + Content.strings(step, "want"));
        });
        t.assertTrue(lost.isEmpty(), "steps without a place: " + lost);
        t.succeed();
    }
}
