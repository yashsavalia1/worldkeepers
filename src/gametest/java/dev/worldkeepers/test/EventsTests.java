package dev.worldkeepers.test;

import dev.worldkeepers.core.*;
import dev.worldkeepers.economy.Income;
import dev.worldkeepers.economy.Marks;
import dev.worldkeepers.events.*;
import dev.worldkeepers.mob.MobDef;
import dev.worldkeepers.mob.WkMob;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Each event begins, can be refused, ends, takes everything with it and survives a restart. */
public final class EventsTests implements FabricGameTest {
    /** Events rightly wait while anybody is in a talk or in the last rooms. Players that earlier tests forgot on this server would hold them for ever. */
    static void alone(ServerPlayer... stay) {
        MinecraftServer s = stay[0].server;
        for (ServerPlayer p : List.copyOf(s.getPlayerList().getPlayers())) if (!List.of(stay).contains(p)) CombatTests.leave(p);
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

    /** Before somebody was in the museum the hour does not even begin. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "events_early")
    public void nothingBeforeTheFirstBoss(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        MinecraftServer s = p.server;
        alone(p);
        quiet(s);
        String gate = Facts.get(s, "museum:reached");
        Facts.set(s, "museum:reached", null);
        EventsSystem.peek(s).putLong("clock", 5);
        t.runAfterDelay(10, () -> {
            t.assertTrue(EventsSystem.peek(s).getLong("clock") == 5, "the hour runs before the first boss");
            Facts.set(s, "museum:reached", "yes");
            t.runAfterDelay(10, () -> {
                long clock = EventsSystem.peek(s).getLong("clock");
                Facts.set(s, "museum:reached", Facts.UNKNOWN.equals(gate) ? null : gate);
                t.assertTrue(clock > 5, "the hour does not begin when somebody was in the museum");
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
        Probes.end(s);
        t.assertTrue(EventsSystem.what(s).isEmpty() && Probes.wait(s, "raid") > 0, "no next time");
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
        long marks = Marks.has(p);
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
            t.assertTrue(Facts.get(s, "events:raid").equals("all"), "not all sacks: " + Facts.get(s, "events:raid"));
            t.assertTrue(Marks.has(p) - marks == Income.of("firstmark", "mini_again"), "paid " + (Marks.has(p) - marks));
            t.assertTrue(p.getInventory().countItem(Probes.item("firstmark:firstmark_steel")) > 0, "no steel");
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
        StringBuilder poor = new StringBuilder(), rooms = new StringBuilder();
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
            if (Probes.creatures().keySet().stream().noneMatch(id -> id.startsWith(ns + ":"))) poor.append(' ').append(ns).append(" has no creatures;");
            if (found < 10) poor.append(' ').append(ns).append(' ').append(found).append(" of 10, roads ").append(dev.worldkeepers.world.WorldSystem.roads(s, ns).size()).append(';');
            // Room for a raid near somebody beside a trail, on real ground.
            ServerPlayer p = CombatTests.player(t);
            var level = dev.worldkeepers.Worldkeepers.level(s, ns);
            BlockPos place = null;
            for (int i = 0; i < 6 && place == null; i++) {
                var trail = Probes.trail(s, ns);
                if (trail.isEmpty()) continue;
                BlockPos on = BlockPos.containing(trail.get(i * 4));
                for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) level.getChunk((on.getX() >> 4) + x, (on.getZ() >> 4) + z);
                on = Probes.floor(level, on);
                p.teleportTo(level, on.getX() + .5, on.getY(), on.getZ() + .5, 0, 0);
                alone(p);
                place = Probes.raidPlace(s);
                rooms.append(' ').append(ns).append(' ').append(place == null ? "none" : "after " + (i + 1)).append(';');
            }
            if (place == null) poor.append(' ').append(ns).append(" no room for a raid;");
            else if (dev.worldkeepers.world.WorldSystem.siteAt(level, place, 24) != null) poor.append(' ').append(ns).append(" a raid in a town;");
            CombatTests.leave(p);
            if (at[1] % 2 == 1) EmptyThroneTests.close(dev.worldkeepers.Worldkeepers.level(s, ns));
            at[0]++;
            at[1] = 0;
        });
        t.succeedWhen(() -> {
            t.assertTrue(at[0] >= all.size(), "still at world " + at[0]);
            dev.worldkeepers.Worldkeepers.LOG.info("Room for raids:{}", rooms);
            t.assertTrue(poor.isEmpty(), "no place:" + poor + " raids:" + rooms);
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
            t.assertTrue(p.getInventory().countItem(Probes.item("events:trophy_rutback")) == 1, "no trophy");
            t.assertTrue(Probes.staged(s) == 0, Probes.staged(s) + " things left behind");
            chunks.setSimulationDistance(s.getPlayerList().getSimulationDistance());
            CombatTests.leave(p);
        });
    }

    /** Fails when anything in the events or the Night Shift names a creature, a thing or a place that is not in the game: every name in the compiled classes and in what the generator made of their content. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100, batch = "events_names")
    public void everyNameIsInTheGame(GameTestHelper t) throws java.io.IOException {
        Pattern name = Pattern.compile("(" + String.join("|", Design.section("worlds").keySet()) + "):[a-z0-9_]+");
        Set<String> places = new HashSet<>(), gone = new TreeSet<>();
        for (String ns : Design.section("worlds").keySet()) for (var x : Content.objects(Design.world(ns), "places")) places.add(ns + ":" + Content.str(x, "id", ""));
        var mod = FabricLoader.getInstance().getModContainer("worldkeepers").orElseThrow();
        List<Path> files = new ArrayList<>(List.of(mod.findPath("wk/events.json").orElseThrow(), mod.findPath("wk/night_shift.json").orElseThrow()));
        for (String dir : List.of("events", "worlds")) try (var all = Files.list(mod.findPath("dev/worldkeepers/" + dir).orElseThrow())) {
            all.filter(f -> dir.equals("events") || f.getFileName().toString().startsWith("Night")).forEach(files::add);
        }
        int seen = 0;
        for (Path f : files) for (Matcher m = name.matcher(Files.readString(f, StandardCharsets.ISO_8859_1)); m.find(); seen++) {
            String id = m.group();
            // Facts are not things.
            if (id.matches(".*:(resolution|reached|ending)")) continue;
            // Half a name, as in startsWith.
            boolean half = id.endsWith("_") && MobDef.ALL.keySet().stream().anyMatch(x -> x.startsWith(id));
            if (!half && !known(id) && !places.contains(id)) gone.add(f.getFileName() + " " + id);
        }
        for (String id : Probes.things()) if (!known(id)) gone.add(id);
        for (String id : Probes.creatures().keySet()) if (MobDef.of(id) == MobDef.NONE) gone.add(id);
        t.assertTrue(gone.isEmpty(), "not in the game: " + gone);
        t.assertTrue(files.size() > 20 && seen > 40 && !known("last_migration:kite_thief"), "looked at " + files.size() + " files and " + seen + " names");
        t.succeed();
    }

    private static boolean known(String id) {
        ResourceLocation key = ResourceLocation.parse(id);
        return MobDef.ALL.containsKey(id) || BuiltInRegistries.ITEM.containsKey(key) || BuiltInRegistries.BLOCK.containsKey(key);
    }

    /** Whoever comes in a raid or a hunt stands up, can be beaten, and counts for no dungeon. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 2400, batch = "events_creatures")
    public void everyCreatureCanBeBeaten(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.setInvulnerable(true);
        Mock.land(p.serverLevel(), p.blockPosition());
        alone(p);
        quiet(p.server);
        List<String> all = List.copyOf(Probes.creatures().keySet()), won = new ArrayList<>();
        Hooks.onSignal((who, id, n) -> {
            if (who == p && id.startsWith("won:")) won.add(id);
        });
        int[] at = {0};
        WkMob[] now = {null};
        t.onEachTick(() -> {
            if (now[0] != null && now[0].tickCount > 40) {
                now[0].invulnerableTime = 0;
                now[0].hurt(p.damageSources().playerAttack(p), now[0].getMaxHealth() * 40);
            }
            if (now[0] != null && now[0].isAlive() && !now[0].isRemoved() || at[0] >= all.size()) return;
            String id = all.get(at[0]++);
            now[0] = Probes.guest(p.serverLevel(), id, p.blockPosition().offset(4, 0, 2));
            t.assertTrue(now[0] != null && now[0].contentId().equals(id), "does not come: " + id);
            if (Probes.creatures().get(id)) now[0].begin(p);
        });
        t.succeedWhen(() -> {
            t.assertTrue(now[0] != null, "nobody came");
            t.assertTrue(at[0] >= all.size() && !now[0].isAlive(), "still at " + now[0].contentId() + " " + now[0].state() + " " + now[0].getHealth());
            t.assertTrue(won.isEmpty(), "counts for a dungeon: " + won);
            CombatTests.leave(p);
        });
    }
}
