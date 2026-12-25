package dev.worldkeepers.story;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.*;

import static dev.worldkeepers.core.Content.*;

/** Plays the quests of the plan by their signals. */
public final class Play {
    private Play() {}

    public static ServerPlayer fresh(GameTestHelper t) {
        MinecraftServer s = t.getLevel().getServer();
        List.copyOf(s.getPlayerList().getPlayers()).forEach(p -> s.getPlayerList().remove(p));
        clear(s);
        return t.makeMockServerPlayerInLevel();
    }

    private static void clear(MinecraftServer s) {
        Save save = Save.of(s);
        save.all.quests.clear();
        save.all.seen.clear();
        save.own.clear();
        save.found.clear();
    }

    /** Whoever joins a later test on this server must not be paid for the quests of this one. */
    private static void end(GameTestHelper t) {
        clear(t.getLevel().getServer());
        t.succeed();
    }

    private static void is(GameTestHelper t, ServerPlayer p, String quest, String state) {
        String now = Quests.state(p, quest);
        t.assertTrue(now.equals(state), quest + " should be " + state + " but is " + now);
    }

    private static void fulfil(ServerPlayer p, JsonObject quest) {
        for (JsonObject s : objects(quest, "steps")) for (Quests.Want w : Quests.wants(quest, s)) {
            String key = w.keys().getLast();
            if (key.matches("(weapon|armor|tools):.*") || key.equals("enchanted")) Quests.raise(p, key, w.n());
            else Hooks.signal(p, key, w.n());
        }
    }

    /** Takes and does all quests in the order of the plan. */
    public static void whole(GameTestHelper t) {
        ServerPlayer p = fresh(t);
        Set<String> done = new LinkedHashSet<>();
        for (boolean more = true; more; ) {
            more = false;
            for (var e : all("quests").entrySet()) {
                if (done.contains(e.getKey()) || !Quests.state(p, e.getKey()).equals("new")) continue;
                JsonObject q = e.getValue(), who = Content.get("npcs", str(q, "giver", ""));
                t.assertTrue(who != null && who.has("plan"), e.getKey() + " is asked by nobody");
                Quests.start(p, e.getKey());
                fulfil(p, q);
                is(t, p, e.getKey(), "done");
                done.add(e.getKey());
                more = true;
            }
        }
        int all = 0;
        for (String part : List.of("worlds", "gates")) for (var w : Design.section(part).entrySet()) for (JsonObject q : objects(w.getValue().getAsJsonObject(), "quests")) {
            all++;
            t.assertTrue(done.contains(w.getKey() + ":" + str(q, "id", "")), "never came up: " + w.getKey() + ":" + str(q, "id", ""));
        }
        t.assertTrue(all == done.size() && all > 180, all + " quests in the plan, " + done.size() + " in the game");
        end(t);
    }

    /** Everything a quest gives or asks for is there, as far as its mod is in this game. */
    public static void things(GameTestHelper t) {
        List<String> bad = new ArrayList<>();
        all("quests").forEach((id, q) -> {
            List<String> items = new ArrayList<>(strings(q, "before"));
            items.addAll(strings(q, "reward"));
            objects(q, "steps").forEach(s -> Quests.wants(q, s).forEach(w -> w.keys().stream().filter(k -> k.startsWith("got:")).forEach(k -> items.add(k.substring(4)))));
            for (String i : items) {
                String ns = i.substring(0, Math.max(0, i.indexOf(':')));
                if (!Hooks.DOERS.containsKey(i.split(":")[0]) && (ns.equals("minecraft") || Content.namespaces().contains(ns) || FabricLoader.getInstance().isModLoaded(ns)) && !StorySystem.known(StorySystem.id(i))) bad.add(id + " " + i);
            }
        });
        t.assertTrue(bad.isEmpty(), "no such thing: " + bad);
        end(t);
    }

    /** Every step says where to go, and none leads to somebody who has nothing to say. */
    public static void ways(GameTestHelper t) {
        ServerPlayer p = fresh(t);
        Keeper.of(p).tag().putString("class", "swordsman");
        List<String> bad = new ArrayList<>();
        int[] n = new int[2];
        all("quests").forEach((id, q) -> objects(q, "steps").forEach(s -> {
            String name = id + " " + str(s, "id", ""), text = str(s, "text", "");
            n[0]++;
            if (text.matches(".*Craft[^.]*at the forge.*")) bad.add(name + ": weapons and armor are crafted at a crafting table");
            for (boolean full : new boolean[]{false, true}) {
                p.getInventory().clearContent();
                if (full) for (Quests.Want w : Quests.wants(q, s)) Ways.parts(p, id.substring(0, id.indexOf(':')), w.keys().getFirst()).forEach((i, k) -> StorySystem.give(p, StorySystem.stack(i + "*" + k)));
                Ways.Way way = Ways.of(p, q, s);
                Worldkeepers.LOG.info("WAY {}{} | {} | {} | {}", name, full ? " full" : "", text, way.line(), way.at() == null ? "-" : way.pin() + way.label() + " " + way.at().pos().toShortString());
                String who = way.pin().isEmpty() ? str(s, "pin", "") : way.pin();
                if (Content.get("npcs", who) != null && !s.has("say")) bad.add(name + ": the marker stands on " + who + ", who has nothing to say");
                if (way.at() == null && way.line().isEmpty()) bad.add(name + ": nobody knows where to go");
                if (way.line().contains("null") || way.line().matches(".*: ?\\.?")) bad.add(name + ": no words: " + way.line());
                if (way.at() != null) n[1]++;
            }
        }));
        p.getInventory().clearContent();
        // Somebody who sells what is missing may have the marker, but only for a player who can pay.
        StorySystem.give(p, StorySystem.stack("firstmark:rut_hide*3"));
        dev.worldkeepers.economy.Marks.give(p, 100);
        JsonObject forge = Content.get("quests", "firstmark:forge");
        Ways.Way buy = Ways.of(p, forge, objects(forge, "steps").getFirst());
        if (!buy.line().contains("Joan sells it.")) bad.add("nobody says who sells String: " + buy);
        p.getInventory().clearContent();
        Worldkeepers.LOG.info("WAYS {} steps, {} markers", n[0], n[1]);
        t.assertTrue(bad.isEmpty(), bad.size() + " steps: " + bad);
        end(t);
    }

    /** The inn, the class, the forge, for the first player and for one who comes later. */
    public static void beginning(GameTestHelper t) {
        ServerPlayer a = fresh(t);
        Quests.second(a.server);
        is(t, a, "firstmark:food", "step:1");
        t.assertTrue(Quests.mark(a, "firstmark:bram").equals("!") && Keeper.of(a).tag().getString("tracked").equals("firstmark:food"), "nothing leads to Bram");
        JsonObject page = Talks.open(a, "firstmark:bram", -1);
        t.assertTrue(str(page, "text", "").startsWith("You look hungry!"), "Bram says " + page);
        Talks.answer(a, 0);
        is(t, a, "firstmark:food", "done");
        t.assertTrue(StorySystem.count(a, "minecraft:red_bed") == 1, "no bed");
        Quests.second(a.server);
        is(t, a, "firstmark:class", "step:1|step:2|step:3");
        for (String s : List.of("worldkeepers:class_chosen", "firstmark:first_spell", "firstmark:first_win")) Hooks.signal(a, s);
        is(t, a, "firstmark:class", "done");
        is(t, a, "firstmark:forge", "new");
        t.assertTrue(Keeper.of(a).tag().getString("tracked").equals("firstmark:forge"), "the light does not go on to Marta");
        String help = String.join(" ", Rescue.stuck(a));
        t.assertTrue(help.contains("Marta has something new for you."), "the button says " + help);
        page = Talks.open(a, "firstmark:marta", -1);
        t.assertTrue(str(page, "text", "").contains("You did well at the well.") && str(page, "text", "").contains("- Build a Millstone"), "Marta says " + page);
        Talks.answer(a, 0);
        is(t, a, "firstmark:forge", "step:1|step:2|step:3");
        Counts.second(a);
        StorySystem.give(a, StorySystem.stack("firstmark:firstmark_steel*2"));
        Counts.second(a);
        is(t, a, "firstmark:forge", "step:1|step:3");
        Hooks.signal(a, "made:firstmark:purse");
        Hooks.signal(a, "set:firstmark:weapon:1");
        is(t, a, "firstmark:forge", "done");
        is(t, a, "firstmark:map", "new");
        Quests.start(a, "firstmark:map");
        ServerPlayer b = t.makeMockServerPlayerInLevel();
        Quests.second(b.server);
        is(t, b, "firstmark:food", "step:1");
        is(t, b, "firstmark:map", "step:1|step:2|step:3");
        t.assertTrue(Keeper.of(b).tag().getString("tracked").equals("firstmark:food"), "whoever comes later starts with " + Keeper.of(b).tag().getString("tracked"));
        fulfil(a, Content.get("quests", "firstmark:map"));
        t.assertTrue(Keeper.of(b).sub("paid").getBoolean("firstmark:map"), "the friend got nothing");
        end(t);
    }

    /** Had before counts, bought does not, and somebody who comes back is paid. */
    public static void counting(GameTestHelper t) {
        ServerPlayer p = fresh(t);
        for (String q : List.of("food", "class", "forge", "map")) {
            Quests.start(p, "firstmark:" + q);
            fulfil(p, Content.get("quests", "firstmark:" + q));
        }
        for (String piece : List.of("helmet", "chest", "legs", "boots")) Hooks.signal(p, "made:firstmark:set_" + piece);
        Quests.start(p, "firstmark:ready");
        is(t, p, "firstmark:ready", "step:2|step:3");
        Counts.second(p);
        Hooks.signal(p, "tools:firstmark:1");
        Quests.bought(p, "firstmark:signal_crystal", 2);
        StorySystem.give(p, StorySystem.stack("firstmark:signal_crystal*2"));
        Counts.second(p);
        is(t, p, "firstmark:ready", "step:2|step:3");
        t.assertTrue(dev.worldkeepers.core.Keeper.of(p).sub("had").getInt("firstmark:signal_crystal") == 2, "bought things are not saved with the player");
        StorySystem.give(p, StorySystem.stack("firstmark:signal_crystal"));
        Counts.second(p);
        is(t, p, "firstmark:ready", "step:3");
        Hooks.signal(p, "won:firstmark/fort");
        Hooks.signal(p, "made:firstmark:return_stone");
        Quests.second(p.server);
        is(t, p, "firstmark:fort", "done");
        Quests.start(p, "firstmark:pie");
        fulfil(p, Content.get("quests", "firstmark:pie"));
        int had = StorySystem.count(p, "worldkeepers:long_table_stew");
        for (int i = 0; i < 2; i++) Hooks.run(p, List.of("ever:firstmark:pie"));
        t.assertTrue(StorySystem.count(p, "worldkeepers:long_table_stew") == had + 2, "free food is once a day");
        Hooks.signal(p, "won:firstmark/giants_rest");
        t.assertTrue(Facts.get(p.server, "firstmark:resolution").equals("other"), "the world is not finished");
        ServerPlayer other = t.makeMockServerPlayerInLevel();
        int rooms = Save.of(p.server).all.seen.getOrDefault("find:workshop/house_room", 0);
        for (ServerPlayer q : List.of(p, other)) Hooks.signal(q, "find:workshop/house_room");
        t.assertTrue(Save.of(p.server).all.seen.get("find:workshop/house_room") == rooms + 2, "two rooms in one tick count twice");
        end(t);
    }

    /** A test server is one long-lived world: whoever joins is paid for what earlier tests finished, and starts with a full bag. */
    public static void nothingFinished(net.minecraft.server.MinecraftServer s) {
        Save.of(s).all.quests.values().removeIf(q -> q.done);
    }
}
