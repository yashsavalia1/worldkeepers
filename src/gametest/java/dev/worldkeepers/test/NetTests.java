package dev.worldkeepers.test;

import com.google.gson.JsonObject;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.story.Quests;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.phys.Vec3;
import dev.worldkeepers.ride.RideNet;
import dev.worldkeepers.ride.Ride;
import dev.worldkeepers.combat.CombatSystem;
import java.util.Map;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import dev.worldkeepers.story.Talks;
import dev.worldkeepers.core.Hooks;

import java.util.ArrayList;
import java.util.List;

/** Server, client and story branches. */
public final class NetTests implements FabricGameTest {
    /** Whoever comes with a game that is too old reads which version is needed. Whoever has one that fits comes in. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void anOldGameIsTold(GameTestHelper t) throws ReflectiveOperationException {
        var since = dev.worldkeepers.core.Net.class.getDeclaredField("SINCE");
        since.setAccessible(true);
        var fits = java.util.Set.of(ResourceLocation.parse("worldkeepers:pack/0.3.0"));
        java.util.Set<ResourceLocation> silent = java.util.Set.of();
        String old = dev.worldkeepers.core.Net.refusal(silent, "0.3.0"), known = dev.worldkeepers.core.Net.refusal(fits, "0.3.1");
        t.assertTrue(dev.worldkeepers.core.Net.refusal(fits, "0.3.0") == null, "a game that fits is turned away");
        t.assertTrue(dev.worldkeepers.core.Net.refusal(silent, "0.2.4") == null, "0.2.4 is turned away although it fits");
        t.assertTrue(dev.worldkeepers.core.Net.refusal(fits, (String) since.get(null)) == null, "a newer game is turned away");
        t.assertTrue(old != null && old.contains("0.2.4 or an older one"), "an old game reads: " + old);
        t.assertTrue(known != null && known.contains("Your game has version 0.3.0."), "another version reads: " + known);
        t.succeed();
    }

    /** After a crash the game still says that it runs. Land that is still being made must not keep it from ending. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void aCrashedGameCanEnd(GameTestHelper t) throws ReflectiveOperationException {
        MinecraftServer s = t.getLevel().getServer();
        var map = t.getLevel().getChunkSource().chunkMap;
        var patience = java.util.Arrays.stream(map.getClass().getDeclaredMethods()).filter(m -> m.getName().endsWith("worldkeepers$patience")).findFirst().orElseThrow();
        patience.setAccessible(true);
        var stopped = java.util.Arrays.stream(MinecraftServer.class.getDeclaredFields()).filter(f -> f.getName().equals("stopped")).findFirst().orElseThrow();
        stopped.setAccessible(true);
        java.util.function.BooleanSupplier endless = () -> true, given;
        t.assertTrue(patience.invoke(map, endless) == endless, "a running game gets less time to put land away");
        stopped.setBoolean(s, true);
        try {
            given = (java.util.function.BooleanSupplier) patience.invoke(map, endless);
        } finally {
            stopped.setBoolean(s, false);
        }
        long end = System.currentTimeMillis() + 2000;
        while (given.getAsBoolean() && System.currentTimeMillis() < end) Thread.onSpinWait();
        t.assertTrue(!given.getAsBoolean(), "a crashed game puts land away for ever");
        t.succeed();
    }

    /** A step that only exists on one branch must not ask for somebody who has left on that branch: it would pass by itself. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void branchStepsAskSomebodyWhoIsThere(GameTestHelper t) throws ReflectiveOperationException {
        MinecraftServer server = t.getLevel().getServer();
        var gone = Quests.class.getDeclaredMethod("gone", MinecraftServer.class, String.class);
        gone.setAccessible(true);
        List<String> wrong = new ArrayList<>();
        for (var e : Content.all("quests").entrySet()) {
            for (JsonObject step : Content.objects(e.getValue(), "steps")) {
                String goal = Content.str(step, "goal", "");
                JsonObject when = Content.obj(step, "when");
                String npc = goal.startsWith("talk:") ? goal.substring(5) : goal.startsWith("bring:") ? goal.substring(goal.indexOf('>') + 1) : "";
                if (npc.isEmpty() || when.size() == 0 || when.entrySet().stream().anyMatch(w -> !w.getValue().isJsonPrimitive())) continue;
                if (Content.get("npcs", npc) == null) continue;
                when.entrySet().forEach(w -> Facts.set(server, w.getKey(), w.getValue().getAsString()));
                if ((boolean) gone.invoke(null, server, npc)) wrong.add(e.getKey() + " " + Content.str(step, "id", "") + ": " + npc);
                when.entrySet().forEach(w -> Facts.set(server, w.getKey(), Facts.UNKNOWN));
            }
        }
        t.assertTrue(wrong.isEmpty(), "asks for people who are gone: " + wrong);
        t.succeed();
    }

    /** After a world is decided people talk about the outcome. What an open quest still waits for has to stay askable. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void outcomeTalkKeepsTheAnswerAQuestWaitsFor(GameTestHelper t) throws ReflectiveOperationException {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        // Scraps are for people who are welcome at the gate.
        Facts.set(p.server, "seventh_expedition:standing_1", "welcome");
        for (String ending : List.of("keep", "share", "free")) {
            Facts.set(p.server, "seventh_expedition:resolution", ending);
            forget(p.server, "seventh_expedition:out_of_tune", "seventh_expedition:tibs_hat", "seventh_expedition:anthem");
            String plain = Talks.open(p, "seventh_expedition:wat", -1).toString();
            Quests.start(p, "seventh_expedition:out_of_tune");
            String song = Talks.open(p, "seventh_expedition:wat", -1).toString();
            Quests.start(p, "seventh_expedition:tibs_hat");
            forget(p.server, "seventh_expedition:out_of_tune");
            String scrap = Talks.open(p, "seventh_expedition:wat", -1).toString();
            Talks.close(p);
            t.assertTrue(!plain.contains("anthem"), "nothing is open yet: " + plain);
            t.assertTrue(song.contains("sing me your anthem"), ending + " hides the anthem: " + song);
            t.assertTrue(scrap.contains("scrap of cloth"), ending + " hides the scrap: " + scrap);
        }
        Facts.set(p.server, "seventh_expedition:standing_1", Facts.UNKNOWN);
        done(t, p, "seventh_expedition:resolution", "seventh_expedition:tibs_hat");
    }

    /** Free sends some people away. What only they could give must not be asked for any more. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void freedWorldsLeaveNoQuestWaitingForTheDeparted(GameTestHelper t) throws ReflectiveOperationException {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        String[] quests = {"seventh_expedition:out_of_tune", "seventh_expedition:tibs_hat", "sleeping_kingdom:ivys_bed"};
        forget(p.server, quests);
        forget(p.server, "seventh_expedition:anthem");
        Facts.set(p.server, "seventh_expedition:resolution", "free");
        Facts.set(p.server, "sleeping_kingdom:resolution", "free");
        for (String q : quests) Quests.start(p, q);
        // Wat, Pike and Sandy stayed.
        for (int scrap : new int[]{1, 3, 6}) p.getInventory().add(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("seventh_expedition:scrap_" + scrap))));
        Hooks.signal(p, "seventh_expedition:anthem", 3);
        Hooks.signal(p, "seventh_expedition:rang");
        Hooks.signal(p, "sleeping_kingdom:asked_barnaby");
        Hooks.signal(p, "visit:sleeping_kingdom:second_bed");
        String song = Quests.state(p, quests[0]), hat = Quests.state(p, quests[1]), bed = Quests.state(p, quests[2]);
        Facts.set(p.server, "sleeping_kingdom:resolution", Facts.UNKNOWN);
        Facts.set(p.server, "seventh_expedition:resolution", Facts.UNKNOWN);
        forget(p.server, quests);
        p.server.getPlayerList().remove(p);
        t.assertTrue(song.equals("done") && hat.equals("step:back") && bed.equals("done"), "stuck: anthems " + song + ", hat " + hat + ", bed " + bed);
        t.succeed();
    }

    /** {person, quest, facts, the answer that has to be there}. Each fact stays for the rest of the game once it is set. */
    private static final String[][] LASTING = {
            {"last_migration:joss", "last_migration:news", "last_migration:resolution=keep", "I will tell him."},
            {"last_migration:perrin", "last_migration:news", "last_migration:resolution=free", "I will tell him."},
            {"workshop:half_past", "", "workshop:nearly_arm=clock_hand workshop:forge=lit", "You want me to wind it."},
            {"sleeping_kingdom:percy", "", "sleeping_kingdom:noon=open", "I will find nine."},
            {"sleeping_kingdom:ivy", "", "sleeping_kingdom:cuthbert=awake", "I will look."},
            {"buried_sun:nils", "", "buried_sun:breach=open", "What is down in the gorge?"},
            {"empty_throne:arthur", "", "empty_throne:ending=release", "I will look for the other half."},
    };

    /** A line about something that has happened must not take away a quest for good. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void lastingNewsDoesNotTakeQuestsAway(GameTestHelper t) throws ReflectiveOperationException {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        List<String> wrong = new ArrayList<>();
        for (String[] c : LASTING) {
            for (String id : Content.all("quests").keySet()) if (id.startsWith(c[0].substring(0, c[0].indexOf(':') + 1))) forget(p.server, id);
            for (String f : c[2].split(" ")) Facts.set(p.server, f.split("=")[0], f.split("=")[1]);
            if (!c[1].isEmpty()) Quests.start(p, c[1]);
            String page = Talks.open(p, c[0], -1).toString();
            Talks.close(p);
            if (!page.contains(c[3])) wrong.add(c[0] + " after " + c[2]);
            for (String f : c[2].split(" ")) Facts.set(p.server, f.split("=")[0], Facts.UNKNOWN);
            if (!c[1].isEmpty()) forget(p.server, c[1]);
        }
        p.server.getPlayerList().remove(p);
        t.assertTrue(wrong.isEmpty(), "the answer is gone: " + wrong);
        t.succeed();
    }

    /** The direction of a dodge comes from the client. It must not set how far the dash reaches. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void dodgeReachesNoFartherThanADodge(GameTestHelper t) {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        double[] reach = {0};
        CombatSystem.Listener seen = new CombatSystem.Listener() {
            @Override
            public void dashed(ServerPlayer who, Vec3 from, Vec3 to) {
                if (who == p) reach[0] = from.distanceTo(to);
            }
        };
        CombatSystem.LISTENERS.add(seen);
        Ride.act(p, new RideNet.Do("dodge", "", 0, new Vec3(1000, 0, 0)));
        CombatSystem.LISTENERS.remove(seen);
        p.server.getPlayerList().remove(p);
        t.assertTrue(reach[0] > 0 && reach[0] < 3.1, "the dash reaches " + reach[0]);
        t.succeed();
    }

    private static void done(GameTestHelper t, ServerPlayer p, String fact, String... quests) throws ReflectiveOperationException {
        Facts.set(p.server, fact, Facts.UNKNOWN);
        forget(p.server, quests);
        p.server.getPlayerList().remove(p);
        t.succeed();
    }

    /** Takes quests and counted signals out of the save again, which the other tests share. */
    private static void forget(MinecraftServer server, String... quests) throws ReflectiveOperationException {
        Class<?> save = Class.forName("dev.worldkeepers.story.Save");
        var of = save.getDeclaredMethod("of", MinecraftServer.class);
        of.setAccessible(true);
        for (String name : List.of("quests", "seen")) {
            var field = save.getDeclaredField(name);
            field.setAccessible(true);
            for (String q : quests) ((Map<?, ?>) field.get(of.invoke(null, server))).remove(q);
        }
    }
}
