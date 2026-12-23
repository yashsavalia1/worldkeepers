package dev.worldkeepers.test;

import dev.worldkeepers.core.*;
import dev.worldkeepers.events.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Set;

/** Each event begins, can be refused, ends, takes everything with it and survives a restart. */
public final class EventsTests implements FabricGameTest {
    /** Events rightly wait while anybody is in a talk or in the last rooms. Players that earlier tests forgot on this server would hold them for ever. */
    static void alone(ServerPlayer... stay) {
        MinecraftServer s = stay[0].server;
        for (ServerPlayer p : List.copyOf(s.getPlayerList().getPlayers())) if (!List.of(stay).contains(p)) CombatTests.leave(p);
        Facts.set(s, "firstmark:night", null);
        // Nobody sends movement for a made-up player, so the ground around it would still be loaded where it was born, and raiders a few steps away would stand frozen.
        for (ServerPlayer p : stay) p.serverLevel().getChunkSource().move(p);
    }

    private static void quiet(MinecraftServer s) {
        Probes.end(s);
        Facts.set(s, EventsSystem.SWITCH, null);
    }

    private static void away(GameTestHelper t, ServerPlayer p) {
        MinecraftServer s = p.server;
        t.assertTrue(EventsSystem.what(s).isEmpty(), "still on: " + EventsSystem.what(s));
        t.assertTrue(Probes.staged(s) == 0, Probes.staged(s) + " things left behind");
        Probes.flat(null, null);
        CombatTests.leave(p);
        t.succeed();
    }

    /** Before the first boss is beaten the hour does not even begin, and Effie sends nobody after a beast. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "events_early")
    public void nothingBeforeTheFirstBoss(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        MinecraftServer s = p.server;
        alone(p);
        quiet(s);
        String gate = Facts.get(s, "museum:gate");
        Facts.set(s, "museum:gate", null);
        EventsSystem.peek(s).putLong("clock", 5);
        Hooks.signal(p, "events:hunt_yes");
        t.runAfterDelay(10, () -> {
            t.assertTrue(EventsSystem.what(s).isEmpty(), "a hunt begins before the first boss");
            t.assertTrue(EventsSystem.peek(s).getLong("clock") == 5, "the hour runs before the first boss");
            Facts.set(s, "museum:gate", "open");
            t.runAfterDelay(10, () -> {
                long clock = EventsSystem.peek(s).getLong("clock");
                Facts.set(s, "museum:gate", Facts.UNKNOWN.equals(gate) ? null : gate);
                t.assertTrue(clock > 5, "the hour does not begin with the open road");
                away(t, p);
            });
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400, batch = "events_rules")
    public void onlyOneThingAtATimeAndOnlyWhenWanted(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        MinecraftServer s = p.server;
        alone(p);
        quiet(s);
        Probes.flat(p, t.absolutePos(new BlockPos(3, 1, 2)));
        t.assertTrue(EventsSystem.force(s, "raid"), "a raid does not begin");
        t.assertTrue(Facts.get(s, EventsSystem.NOW).equals("raid_soon"), "nobody is told of the raid");
        for (String id : Set.of("fair", "hunt", "weather", "raid")) t.assertTrue(!EventsSystem.force(s, id), id + " begins during a raid");
        Hooks.signal(p, "events:raid_no");
        t.assertTrue(EventsSystem.what(s).isEmpty(), "a raid cannot be declined");
        t.assertTrue(EventsSystem.force(s, "raid"), "no second raid");
        Hooks.signal(p, "events:raid_later");
        t.assertTrue(EventsSystem.what(s).isEmpty(), "a raid cannot be postponed");
        t.assertTrue(Probes.wait(s, "raid") > 0, "a postponed raid is not planned");
        Facts.set(s, EventsSystem.SWITCH, "off");
        t.assertTrue(!EventsSystem.force(s, "raid"), "begins although switched off");
        Facts.set(s, EventsSystem.SWITCH, null);
        t.assertTrue(EventsSystem.force(s, "raid"), "does not begin after it was switched on again");
        Facts.set(s, EventsSystem.SWITCH, "off");
        t.runAfterDelay(5, () -> {
            t.assertTrue(EventsSystem.what(s).isEmpty(), "goes on although switched off");
            Facts.set(s, EventsSystem.SWITCH, null);
            // A new player plays less than an hour, so nothing comes by itself, however long the world exists.
            EventsSystem.peek(s).putLong("clock", 10_000_000);
            for (String id : Set.of("raid", "fair", "weather")) EventsSystem.peek(s).putLong("next_" + id, 0);
            t.runAfterDelay(60, () -> {
                t.assertTrue(EventsSystem.what(s).isEmpty(), "comes in the first hour");
                away(t, p);
            });
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1800, batch = "events_raid")
    public void aRaidIsFoughtAndCleansUp(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        MinecraftServer s = p.server;
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.setInvulnerable(true);
        alone(p);
        quiet(s);
        Probes.flat(p, t.absolutePos(new BlockPos(3, 1, 2)));
        t.assertTrue(EventsSystem.force(s, "raid"), "a raid does not begin");
        Hooks.signal(p, "events:raid_yes");
        Hooks.signal(p, "events:raid_ready");
        boolean[] again = {false};
        int[] most = {0};
        t.onEachTick(() -> {
            if (EventsSystem.what(s).isEmpty()) return;
            Probes.hurry(s);
            int n = Probes.fell(s, p);
            most[0] = Math.max(most[0], n);
            if (!again[0] && EventsSystem.peek(s).getCompound("raid").getInt("wave") == 2 && n > 0) {
                again[0] = true;
                EventsSystem.restart(s);
            }
        });
        t.succeedWhen(() -> {
            t.assertTrue(EventsSystem.what(s).isEmpty(), "wave " + EventsSystem.peek(s).getCompound("raid").getInt("wave") + (EventsSystem.what(s).isEmpty() ? "" : Probes.raidLeft(s)));
            t.assertTrue(most[0] > 0, "nobody came");
            t.assertTrue(again[0], "never restarted");
            t.assertTrue(!Facts.get(s, "events:raid").equals("lost"), "lost it: " + Facts.get(s, "events:raid"));
            t.assertTrue(p.getInventory().countItem(Probes.item("events:tenth_sack")) == 1, "no flail");
            t.assertTrue(Probes.staged(s) == 0, Probes.staged(s) + " things left behind");
            Probes.flat(null, null);
            CombatTests.leave(p);
        });
    }

    /** Every world has roads with dry ground beside them, however the dice fall. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 4000, batch = "events_dens")
    public void everyWorldHasLandForADen(GameTestHelper t) {
        MinecraftServer s = t.getLevel().getServer();
        List<String> all = List.of("buried_sun", "last_migration", "sleeping_kingdom", "bone_orchard", "borrowed_moon", "seventh_expedition", "false_heaven");
        int[] at = {0, 0};
        StringBuilder poor = new StringBuilder();
        t.onEachTick(() -> {
            if (at[0] >= all.size()) return;
            String ns = all.get(at[0]);
            boolean ours = at[1] == 0 && dev.worldkeepers.Worldkeepers.level(s, ns) == null;
            if (at[1] == 0) {
                at[1] = ours ? 1 : 2;
                EmptyThroneTests.open(s, ns);
                return;
            }
            if (dev.worldkeepers.world.WorldSystem.roads(s, ns).isEmpty() && (at[1] += 2) < 900) return;
            int found = 0;
            for (int i = 0; i < 10; i++) if (Probes.trail(s, ns).size() >= 20) found++;
            if (found < 10) poor.append(' ').append(ns).append(' ').append(found).append(" of 10, roads ").append(dev.worldkeepers.world.WorldSystem.roads(s, ns).size()).append(';');
            if (at[1] % 2 == 1) EmptyThroneTests.close(dev.worldkeepers.Worldkeepers.level(s, ns));
            at[0]++;
            at[1] = 0;
        });
        t.succeedWhen(() -> {
            t.assertTrue(at[0] >= all.size(), "still at world " + at[0]);
            t.assertTrue(poor.isEmpty(), "no place for a den:" + poor);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 3000, batch = "events_hunt")
    public void aTrailLeadsToADen(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        MinecraftServer s = p.server;
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.setInvulnerable(true);
        alone(p);
        quiet(s);
        Facts.set(s, "events:wanted", "old_jingle");
        t.assertTrue(EventsSystem.force(s, "hunt"), "no hunt");
        t.assertTrue(!EventsSystem.force(s, "raid"), "a raid during a hunt");
        // The test server simulates 0 chunks around a player, so a beast in the next chunk stood still. 5 is the least a real one offers.
        var chunks = p.serverLevel().getChunkSource();
        chunks.setSimulationDistance(5);
        // The den on the last block of a chunk, whoever comes to it stands in the next one.
        var hunt = EventsSystem.peek(s).getCompound("hunt");
        var nodes = hunt.getList("nodes", net.minecraft.nbt.Tag.TAG_LONG);
        int edge = 15 - (BlockPos.of(((net.minecraft.nbt.LongTag) nodes.getLast()).getAsLong()).getX() & 15);
        for (var all : List.of(nodes, hunt.getList("path", net.minecraft.nbt.Tag.TAG_LONG)))
            for (int i = 0; i < all.size(); i++) all.set(i, net.minecraft.nbt.LongTag.valueOf(BlockPos.of(((net.minecraft.nbt.LongTag) all.get(i)).getAsLong()).east(edge).asLong()));
        Hooks.signal(p, "events:trail");
        boolean[] again = {false};
        t.onEachTick(() -> {
            if (EventsSystem.what(s).isEmpty()) return;
            // Ground grows slower than this server ticks.
            java.util.concurrent.locks.LockSupport.parkNanos(4_000_000);
            int leg = EventsSystem.peek(s).getCompound("hunt").getInt("trail");
            if (leg == 2 && !again[0]) {
                again[0] = true;
                EventsSystem.restart(s);
            }
            Probes.follow(s, p);
        });
        t.succeedWhen(() -> {
            t.assertTrue(EventsSystem.what(s).isEmpty(), "at mark " + EventsSystem.peek(s).getCompound("hunt").getInt("trail") + Probes.huntLeft(s, p));
            t.assertTrue(again[0], "never restarted");
            t.assertTrue(p.getInventory().countItem(Probes.item("events:trophy_old_jingle")) == 1, "no trophy");
            t.assertTrue(Probes.staged(s) == 0, Probes.staged(s) + " things left behind");
            chunks.setSimulationDistance(s.getPlayerList().getSimulationDistance());
            CombatTests.leave(p);
        });
    }
}
