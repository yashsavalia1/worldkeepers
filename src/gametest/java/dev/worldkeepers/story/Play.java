package dev.worldkeepers.story;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.boss.Bosses;
import dev.worldkeepers.core.*;
import dev.worldkeepers.economy.Marks;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.nio.file.Files;
import java.nio.file.Path;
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
        save.all.clear();
        save.own.clear();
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

    /** Every step says where to go, and none leads to somebody who has nothing to say. Whoever and whatever a hint names can be found: by the marker, or by words. */
    public static void ways(GameTestHelper t) {
        ServerPlayer p = fresh(t);
        Keeper.of(p).tag().putString("class", "swordsman");
        List<String> bad = new ArrayList<>();
        int[] n = new int[2];
        net.minecraft.world.phys.Vec3 was = p.position();
        all("quests").forEach((id, q) -> objects(q, "steps").forEach(s -> {
            String name = id + " " + str(s, "id", ""), text = str(s, "text", ""), ns = id.substring(0, id.indexOf(':')), home = ns.startsWith("gate") ? "workshop" : ns;
            if (Worldkeepers.level(p.server, home) != null) p.setServerLevel(Worldkeepers.level(p.server, home));
            net.minecraft.core.GlobalPos town = Ways.town(p.server, home);
            if (town != null) p.setPos(town.pos().getCenter());
            n[0]++;
            if (text.matches(".*Craft[^.]*at the forge.*")) bad.add(name + ": weapons and armor are crafted at a crafting table");
            for (boolean full : new boolean[]{false, true}) {
                p.getInventory().clearContent();
                if (full) for (Quests.Want w : Quests.wants(q, s)) Ways.parts(p, ns, w.keys().getFirst()).forEach((i, k) -> StorySystem.give(p, StorySystem.stack(i + "*" + k)));
                Ways.Way way = Ways.of(p, q, s);
                Worldkeepers.LOG.info("WAY {}{} | {} | {} | {}", name, full ? " full" : "", text, way.line(), way.at() == null ? "-" : way.pin() + way.label() + " " + way.at().pos().toShortString());
                String who = way.pin().isEmpty() ? str(s, "pin", "") : way.pin();
                JsonObject npc = Content.get("npcs", who);
                if (npc != null && !s.has("say") && !way.line().contains(str(npc, "name", "") + ", ")) bad.add(name + ": the marker stands on " + who + ", who has nothing to say");
                if (way.at() == null && way.line().isEmpty()) bad.add(name + ": nobody knows where to go");
                if (way.line().contains("null") || way.line().matches(".*: ?\\.?")) bad.add(name + ": no words: " + way.line());
                if (way.at() != null) n[1]++;
                lost(way, home).forEach(x -> bad.add(name + ": " + x + ": " + way.line()));
            }
        }));
        p.setServerLevel(t.getLevel());
        p.setPos(was);
        p.getInventory().clearContent();
        // Somebody who sells what is missing may have the marker, but only for a player who can pay.
        StorySystem.give(p, StorySystem.stack("firstmark:rut_hide*3"));
        dev.worldkeepers.economy.Marks.give(p, 100);
        JsonObject forge = Content.get("quests", "firstmark:forge");
        Ways.Way buy = Ways.of(p, forge, objects(forge, "steps").getFirst());
        if (!buy.line().contains("Joan, the town guard at the town gate, sells it.") || !buy.pin().equals("firstmark:joan")) bad.add("nobody says who sells String: " + buy);
        p.getInventory().clearContent();
        Worldkeepers.LOG.info("WAYS {} steps, {} markers", n[0], n[1]);
        t.assertTrue(bad.isEmpty(), bad.size() + " steps: " + bad);
        end(t);
    }

    /** Whom, which place and which world a hint names without a way there. */
    private static List<String> lost(Ways.Way way, String home) {
        List<String> out = new ArrayList<>();
        String line = way.line();
        for (JsonObject npc : objects(Content.file(home), "npcs")) {
            String who = str(npc, "name", "");
            if (npc.has("plan") && line.matches(".*\\b" + who + "\\b.*") && !line.matches(".*\\b" + who + ", [^.]* (at|on|in|under|beside) [^.]*, sells it\\..*")) out.add("nobody says who and where " + who + " is");
        }
        for (var w : Design.section("worlds").entrySet()) {
            boolean away = !w.getKey().equals(home) && line.contains(dev.worldkeepers.portal.Portals.the(w.getKey()));
            if (away && way.at() == null && !line.contains("sells it.")) out.add("no way to " + w.getKey());
            if (way.at() == null && !line.matches(".*(You are in the right place|Go right outside)\\.")) for (JsonObject o : objects(w.getValue().getAsJsonObject(), "places")) if (line.contains(str(o, "name", "?").replaceFirst("^The ", ""))) out.add("no marker for " + str(o, "name", ""));
        }
        return out;
    }

    /** Whoever follows no quest is left alone until they pick one: not after a finished quest, not by the clock, not by the button for the stuck. */
    public static void unfollowed(GameTestHelper t) {
        ServerPlayer p = fresh(t);
        Quests.second(p.server);
        java.util.function.Supplier<String> now = () -> Keeper.of(p).tag().getString("tracked");
        t.assertTrue(now.get().equals("firstmark:food"), "starts with " + now.get());
        Quests.track(p, Quests.NONE);
        t.assertTrue(now.get().equals(Quests.NONE), "still follows " + now.get());
        Talks.open(p, "firstmark:bram", -1);
        Talks.answer(p, 0);
        is(t, p, "firstmark:food", "done");
        Quests.second(p.server);
        String help = String.join(" ", Rescue.stuck(p));
        t.assertTrue(now.get().equals(Quests.NONE) && !help.isBlank(), "the game picked " + now.get() + ", help: " + help);
        Quests.track(p, "firstmark:class");
        t.assertTrue(now.get().equals("firstmark:class"), "can't follow again: " + now.get());
        for (String s : List.of("worldkeepers:class_chosen", "firstmark:first_spell", "firstmark:first_win")) Hooks.signal(p, s);
        t.assertTrue(now.get().equals("firstmark:forge"), "does not go on: " + now.get());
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
        is(t, b, "firstmark:map", "locked");
        t.assertTrue(Keeper.of(b).tag().getString("tracked").equals("firstmark:food"), "whoever comes later starts with " + Keeper.of(b).tag().getString("tracked"));
        fulfil(a, Content.get("quests", "firstmark:map"));
        is(t, a, "firstmark:map", "done");
        t.assertTrue(!Keeper.of(b).sub("paid").getBoolean("firstmark:map"), "the friend was paid for a quest of somebody else");
        t.assertTrue(Quests.offer("firstmark:hettie").equals("Hettie at The Old Farm has something for you."), Quests.offer("firstmark:hettie"));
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
        for (ServerPlayer q : List.of(p, other)) Hooks.signal(q, "find:workshop/house_room");
        for (ServerPlayer q : List.of(p, other)) t.assertTrue(Save.of(p.server).own(q).seen.get("find:workshop/house_room") == 1, "everybody finds rooms for themselves");
        end(t);
    }

    private static void through(ServerPlayer p, String... quests) {
        for (String q : quests) {
            Quests.start(p, "firstmark:" + q);
            fulfil(p, Content.get("quests", "firstmark:" + q));
        }
    }

    private static int has(ServerPlayer p, List<ItemStack> things) {
        return things.stream().mapToInt(s -> StorySystem.count(p, BuiltInRegistries.ITEM.getKey(s.getItem()).toString())).sum();
    }

    /** One is far ahead and beats the bosses. The other makes their own things and never has to fight, and both are paid once. */
    public static void apart(GameTestHelper t) {
        ServerPlayer a = fresh(t), b = t.makeMockServerPlayerInLevel();
        for (ServerPlayer p : List.of(a, b)) {
            Save.of(p.server).own(p).name = p == a ? "Ann" : "Ben";
            through(p, "food", "class", "forge");
        }
        Quests.start(b, "firstmark:map");
        Quests.start(a, "firstmark:map");
        Hooks.signal(a, "made:firstmark:world_map");
        is(t, a, "firstmark:map", "step:1|step:2|step:3");
        Hooks.signal(a, "mapped:firstmark");
        is(t, a, "firstmark:map", "step:2|step:3");
        is(t, b, "firstmark:map", "step:1|step:2|step:3");
        Hooks.signal(a, "lamp:firstmark");
        is(t, b, "firstmark:map", "step:1|step:2");
        through(a, "map", "ready", "fort", "gears", "cellar", "maxed", "horn", "giant");
        is(t, a, "firstmark:giant", "done");
        is(t, b, "firstmark:map", "step:1|step:2");
        t.assertTrue(Quests.by(b, "won:firstmark/giants_rest").equals("Ann beat the Road Giant"), Quests.by(b, "won:firstmark/giants_rest"));
        t.assertTrue(Quests.by(a, "won:firstmark/giants_rest").isEmpty(), "Ann is told about herself");
        List<ItemStack> chief = Bosses.of("firstmark/fort").drops(), giant = Bosses.of("firstmark/giants_rest").drops();
        t.runAfterDelay(2, () -> {
            for (ServerPlayer p : List.of(a, b)) p.getInventory().clearContent();
            Quests.second(a.server);
            t.assertTrue(has(b, chief) == 0, "a share before the quest");
            through(b, "map", "ready");
            Quests.second(b.server);
            is(t, b, "firstmark:fort", "done");
            Quests.second(b.server);
            int parts = chief.stream().mapToInt(ItemStack::getCount).sum();
            t.assertTrue(has(b, chief) == parts, "Ben has " + has(b, chief) + " of " + parts + " parts of the Bandit Chief");
            t.assertTrue(Keeper.of(b).sub("paid").getBoolean("firstmark:fort"), "no reward for the fort");
            t.assertTrue(Quests.journal(b).toString().contains("Ann beat the Bandit Chief."), "the page does not say who did it");
            t.assertTrue(Quests.friends(a).toString().contains("\"name\":\"Ben\""), "no friend on the page");
            through(b, "gears");
            for (String own : List.of("cellar", "maxed", "horn")) {
                Quests.start(b, "firstmark:" + own);
                JsonObject q = Content.get("quests", "firstmark:" + own);
                for (JsonObject s : objects(q, "steps")) for (Quests.Want w : Quests.wants(q, s)) if (!Quests.shared(w.keys().getLast())) {
                    String key = w.keys().getLast();
                    if (key.matches("(weapon|armor|tools):.*")) Quests.raise(b, key, w.n());
                    else Hooks.signal(b, key, w.n());
                }
                is(t, b, "firstmark:" + own, "done");
            }
            b.getInventory().clearContent();
            for (int i = 0; i < 3; i++) Quests.second(b.server);
            is(t, b, "firstmark:giant", "done");
            parts = giant.stream().mapToInt(ItemStack::getCount).sum();
            t.assertTrue(has(b, giant) == parts, "Ben has " + has(b, giant) + " of " + parts + " parts of the Road Giant");
            t.assertTrue(has(a, giant) == 0 && has(a, chief) == 0, "Ann was paid a second time");
            long marks = Marks.has(a) + Marks.has(b);
            for (int i = 0; i < 3; i++) {
                Quests.late(a);
                Quests.late(b);
                Quests.second(b.server);
            }
            t.assertTrue(has(b, giant) == parts && Marks.has(a) + Marks.has(b) == marks, "paid again");
            // An open portal is open for both.
            Quests.start(b, "firstmark:portal");
            Hooks.signal(a, "portal:museum");
            is(t, b, "firstmark:portal", "done");
            // One creature, both fought it: one each. Who is far away gets nothing.
            ServerPlayer c = t.makeMockServerPlayerInLevel();
            for (ServerPlayer p : List.of(a, b, c)) {
                Save.of(p.server).own(p).quests.put("firstmark:birds", new Save.Quest());
                p.setPos(t.absoluteVec(new net.minecraft.world.phys.Vec3(p == c ? 60 : 1, 2, 1)));
            }
            var bird = net.minecraft.world.entity.EntityType.CHICKEN.create(t.getLevel());
            bird.setPos(a.position());
            Quests.died(bird);
            Hooks.signal(a, "kill:firstmark:tattler");
            for (ServerPlayer p : List.of(a, b, c)) {
                int n = Quests.get(p, Content.get("quests", "firstmark:birds")).have.getOrDefault("1 kill:firstmark:tattler", 0);
                t.assertTrue(n == (p == c ? 0 : 1), "a kill counted " + n + " times");
            }
            Hooks.signal(b, "kill:firstmark:tattler");
            t.assertTrue(Quests.get(b, Content.get("quests", "firstmark:birds")).have.get("1 kill:firstmark:tattler") == 1, "two who fought one creature count it twice");
            end(t);
        });
    }

    private static CompoundTag ints(Object... pairs) {
        CompoundTag out = new CompoundTag();
        for (int i = 0; i < pairs.length; i += 2) out.putInt((String) pairs[i], (int) pairs[i + 1]);
        return out;
    }

    /** quests: {name, done, steps "1,2", have} */
    private static CompoundTag oldBook(CompoundTag seen, Object[]... quests) {
        CompoundTag out = new CompoundTag(), all = new CompoundTag();
        ListTag order = new ListTag();
        for (Object[] q : quests) {
            CompoundTag one = new CompoundTag();
            ListTag steps = new ListTag();
            for (String s : ((String) q[2]).split(",")) if (!s.isEmpty()) steps.add(StringTag.valueOf(s));
            one.putBoolean("done", (boolean) q[1]);
            one.put("steps", steps);
            one.put("have", (CompoundTag) q[3]);
            all.put("firstmark:" + q[0], one);
            order.add(StringTag.valueOf("firstmark:" + q[0]));
        }
        out.put("quests", all);
        out.put("order", order);
        out.put("seen", seen);
        return out;
    }

    /** The save of 0.4.1 with its one shared book. */
    public static void carried(GameTestHelper t) {
        ServerPlayer a = fresh(t), b = t.makeMockServerPlayerInLevel(), late = t.makeMockServerPlayerInLevel();
        Object[] food = {"food", true, "1", ints()}, trial = {"trial", false, "", ints()};
        CompoundTag old = oldBook(ints("won:firstmark/fort", 1, "lamp:firstmark", 2, "boss:firstmark:bandit_chief", 1, "got:firstmark:rut_hide", 9, "craft:firstmark:set_helmet", 2, "craft:firstmark:set_chest", 1, "weapon:firstmark", 1),
                new Object[]{"map", true, "1,2,3", ints()}, new Object[]{"ready", false, "2", ints()}, new Object[]{"birds", false, "", ints("1 kill:firstmark:tattler", 3)}, new Object[]{"fort", true, "1", ints()});
        CompoundTag own = new CompoundTag();
        own.put(a.getUUID().toString(), oldBook(ints("won:firstmark/fort", 1, "craft:firstmark:set_helmet", 1, "craft:firstmark:set_chest", 1), food, trial));
        own.put(b.getUUID().toString(), oldBook(ints("craft:firstmark:set_helmet", 1), food));
        old.put("own", own);
        old.put("found", new ListTag());
        old.put("spots", new ListTag());
        Save s = Save.read(old, a.registryAccess());
        a.server.overworld().getDataStorage().set("worldkeepers_story", s);
        t.assertTrue(s.isDirty() && s.own.size() == 2, "carried over but not written");
        // Ann has been paid for all, Ben was away when the fort fell.
        for (String q : List.of("food", "map", "fort")) Keeper.of(a).sub("paid").putBoolean("firstmark:" + q, true);
        for (String q : List.of("food", "map")) Keeper.of(b).sub("paid").putBoolean("firstmark:" + q, true);
        for (ServerPlayer p : List.of(a, b)) {
            is(t, p, "firstmark:food", "done");
            is(t, p, "firstmark:map", "done");
            is(t, p, "firstmark:fort", "done");
            is(t, p, "firstmark:ready", "step:1|step:3");
            t.assertTrue(Quests.get(p, Content.get("quests", "firstmark:birds")).have.get("1 kill:firstmark:tattler") == 3, "the birds are lost");
            t.assertTrue(s.own(p).seen.get("craft:firstmark:set_chest") == 1, "the count of an open step is lost");
            t.assertTrue(!s.own(p).seen.containsKey("got:firstmark:rut_hide"), "something nobody asks for was carried over");
        }
        is(t, a, "firstmark:trial", "step:1");
        t.assertTrue(Quests.get(b, Content.get("quests", "firstmark:trial")) == null, "Ben has the trial of Ann");
        is(t, late, "firstmark:map", "locked");
        t.assertTrue(s.all.get("won:firstmark/fort") == 1 && s.all.get("lamp:firstmark") == 2 && !s.all.containsKey("weapon:firstmark"), "for all: " + s.all);
        List<ItemStack> chief = Bosses.of("firstmark/fort").drops();
        long[] had = {Marks.has(a), Marks.has(b)};
        for (ServerPlayer p : List.of(a, b)) p.getInventory().clearContent();
        for (int i = 0; i < 3; i++) {
            Quests.late(a);
            Quests.late(b);
            Quests.second(a.server);
        }
        long once = Marks.has(b);
        t.assertTrue(Marks.has(a) == had[0] && has(a, chief) == 0, "Ann was paid twice");
        t.assertTrue(once > had[1] && Keeper.of(b).sub("paid").getBoolean("firstmark:fort") && has(b, chief) == chief.stream().mapToInt(ItemStack::getCount).sum(), "Ben lost what he had not got yet");
        // Written in the new form and read again it is the same, and nothing is carried over a second time.
        CompoundTag now = s.save(new CompoundTag(), a.registryAccess());
        t.assertTrue(!now.contains("order"), "still the old form");
        Quests.start(b, "firstmark:trial");
        Save again = Save.read(now, a.registryAccess());
        t.assertTrue(again.save(new CompoundTag(), a.registryAccess()).equals(now) && !again.isDirty(), "it changes from one start to the next");
        end(t);
    }

    /** The server of the owner, where a copy of it lies on this computer. Only read. */
    public static void real(GameTestHelper t) {
        Path dir = Path.of(System.getProperty("user.home"), "wk-backups/world-1224-1940");
        ServerPlayer first = fresh(t);
        if (!Files.exists(dir)) {
            Worldkeepers.LOG.info("REAL no copy of the server here");
            end(t);
            return;
        }
        try {
            CompoundTag old = NbtIo.readCompressed(dir.resolve("data/worldkeepers_story.dat"), NbtAccounter.unlimitedHeap()).getCompound("data"), shared = old.getCompound("quests");
            Save s = Save.read(old, first.registryAccess());
            first.server.overworld().getDataStorage().set("worldkeepers_story", s);
            for (UUID who : List.copyOf(s.own.keySet())) {
                ServerPlayer p = t.makeMockServerPlayerInLevel();
                CompoundTag data = NbtIo.readCompressed(dir.resolve("playerdata/" + who + ".dat"), NbtAccounter.unlimitedHeap());
                for (String k : List.of("UUID", "Pos", "Dimension")) data.remove(k);
                p.load(data);
                CompoundTag before = old.getCompound("own").getCompound(who.toString()).getCompound("quests");
                s.own.put(p.getUUID(), s.own.remove(who));
                for (CompoundTag quests : List.of(shared, before)) for (String id : quests.getAllKeys()) {
                    Save.Quest q = s.own(p).quests.get(id);
                    CompoundTag was = quests.getCompound(id);
                    t.assertTrue(q != null && q.done == was.getBoolean("done") && was.getList("steps", 8).stream().allMatch(x -> q.steps.contains(x.getAsString())), who + " lost " + id);
                }
                t.assertTrue(s.own(p).quests.size() == shared.size() + before.size(), "too many quests");
                Set<String> paid = Set.copyOf(Keeper.of(p).sub("paid").getAllKeys());
                List<String> owed = s.own(p).quests.entrySet().stream().filter(e -> e.getValue().done && !paid.contains(e.getKey())).map(Map.Entry::getKey).toList();
                String bag = bag(p);
                long marks = Marks.has(p);
                t.assertTrue(!paid.isEmpty(), "the data of the player was not read");
                for (int i = 0; i < 3; i++) {
                    Quests.late(p);
                    Quests.second(p.server);
                }
                Worldkeepers.LOG.info("REAL {} paid {} owed {} open {} tracked {}", who, paid, owed, Quests.open(p).stream().map(q -> str(q, "id", "") + " " + Quests.state(p, str(q, "id", ""))).toList(), Keeper.of(p).tag().getString("tracked"));
                if (owed.isEmpty()) t.assertTrue(bag(p).equals(bag) && Marks.has(p) == marks, who + " was paid twice: " + bag + " now " + bag(p));
            }
        } catch (java.io.IOException e) {
            t.fail("the copy of the server cannot be read: " + e);
        }
        end(t);
    }

    private static String bag(ServerPlayer p) {
        return StorySystem.bag(p).toString();
    }

    /** What an earlier test did for everybody counts no more. */
    public static void nothingFinished(net.minecraft.server.MinecraftServer s) {
        Save.of(s).all.clear();
    }

    public static void callers(GameTestHelper t) {
        ServerPlayer p = fresh(t);
        int tested = 0;
        var data = dev.worldkeepers.mob.MobData.of(p.server);
        for (var boss : Bosses.all()) if (boss.last()) {
            String ns = boss.ns(), id = boss.mobs().getFirst(), item = strings(boss.json(), "need").getFirst();
            JsonObject quest = all("quests").values().stream().filter(q -> objects(q, "steps").stream().anyMatch(s -> strings(s, "want").contains("won:" + boss.place()))).findFirst().orElseThrow();
            JsonObject step = objects(quest, "steps").stream().filter(s -> strings(s, "want").contains("won:" + boss.place())).findFirst().orElseThrow();
            String missing = Summons.text(p, step), take = str(step, "text", "");
            t.assertTrue(missing.startsWith("Craft ") && !Ways.of(p, quest, step).line().isBlank(), ns + " needs no parts: " + missing);
            p.getEnderChestInventory().setItem(0, boss.summon());
            t.assertTrue(Summons.text(p, step).equals(take) && Ways.of(p, quest, step).line().isEmpty(), ns + " ender chest");
            p.getEnderChestInventory().clearContent();
            t.assertTrue(Summons.text(p, step).equals(take), ns + " forgotten");
            Hooks.signal(p, "summon:" + ns);
            t.assertTrue(Summons.text(p, step).equals(missing), ns + " used up");
            Hooks.signal(p, "made:" + item);
            t.assertTrue(Summons.text(p, step).equals(take), ns + " made");
            Hooks.signal(p, "summon:" + ns);
            p.getInventory().setItem(0, boss.summon());
            t.assertTrue(Summons.text(p, step).equals(take), ns + " inventory");
            p.getInventory().clearContent();
            Hooks.signal(p, "summon:" + ns);
            ItemStack bag = StorySystem.stack("travelersbackpack:standard");
            var contents = net.minecraft.core.NonNullList.withSize(27, ItemStack.EMPTY);
            contents.set(26, boss.summon());
            bag.set(com.tiviacz.travelersbackpack.init.ModDataComponents.BACKPACK_CONTAINER,
                    com.tiviacz.travelersbackpack.components.BackpackContainerContents.fromItems(27, contents));
            p.getInventory().setItem(0, bag);
            t.assertTrue(dev.worldkeepers.combat.Forge.carried(p, item) == 0 && Summons.text(p, step).equals(take), ns + " packed");
            p.getInventory().clearContent();
            Hooks.signal(p, "summon:" + ns);
            data.settle(t.getLevel(), id, p.blockPosition().above(6));
            t.assertTrue(Summons.text(p, step).equals("Beat " + Quests.low(boss.name()) + ".") && Ways.of(p, quest, step).line().isEmpty(), ns + " already there");
            dev.worldkeepers.mob.MobSystem.remove(p.server, id);
            t.assertTrue(Summons.text(p, step).equals(missing), ns + " gone");
            if (ns.equals("firstmark")) {
                t.assertTrue(take.equals("Blow the horn at the Giant's Rest. Beat the Road Giant."), take);
                t.assertTrue(dev.emi.trinkets.api.TrinketItem.equipItem(p, bag) && Summons.text(p, step).equals(take), "worn backpack");
            }
            tested++;
        }
        t.assertTrue(tested == 11, "only " + tested + " bosses");
        end(t);
    }

    public static void storage(GameTestHelper t) {
        ServerPlayer p = fresh(t);
        int pulls = Keeper.of(p).sub("gacha").getInt("free");
        for (String ns : List.of("firstmark", "museum", "workshop")) {
            String id = ns + ":storage";
            JsonObject q = Content.get("quests", id);
            is(t, p, id, "locked");
            for (String prior : strings(q, "after")) {
                var old = new Save.Quest();
                old.done = true;
                Save.of(p.server).own(p).quests.put(prior, old);
            }
            is(t, p, id, "new");
            if (ns.equals("firstmark")) {
                Quests.start(p, id);
                Hooks.signal(p, "got:firstmark:steel_chest");
                is(t, p, id, "step:1|step:2");
                Hooks.signal(p, "craft:firstmark:steel_chest");
                is(t, p, id, "step:2");
                t.assertTrue(Quests.journal(p).toString().contains("\"items\":[\"toms_storage:inventory_connector\",\"toms_storage:storage_terminal\"]"), "no pictures for the first terminal");
            }
            fulfil(p, q);
            Quests.start(p, id);
            is(t, p, id, "done");
            Quests.start(p, id);
            t.assertTrue(Keeper.of(p).sub("gacha").getInt("free") == ++pulls, id + " wrong number of free pulls");
            for (String spec : strings(q, "reward")) t.assertTrue(StorySystem.count(p, StorySystem.id(spec)) == StorySystem.amount(spec), id + " " + spec);
        }
        end(t);
    }
}
