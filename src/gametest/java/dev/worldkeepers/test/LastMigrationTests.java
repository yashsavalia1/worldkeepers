package dev.worldkeepers.test;

import dev.worldkeepers.block.BlockSystem;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.combat.Family;
import dev.worldkeepers.combat.Relic;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.world.WorldSystem;
import dev.worldkeepers.worlds.LastMigrationExtra;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

public final class LastMigrationTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void yonderKeepsItsPlacesWhereverSheStands(GameTestHelper t) {
        BlockPos c = new BlockPos(500, 70, -300);
        for (Rotation r : Rotation.values()) {
            Vec3 deck = new Vec3(62, 68, 20), w = LastMigrationExtra.world(c, r, deck);
            t.assertTrue(LastMigrationExtra.local(c, r, w).distanceTo(deck) < 1e-6, "there and back with " + r);
            t.assertTrue(BlockPos.containing(w).equals(c.offset(new BlockPos(62 - 88, 66, 20 - 38).rotate(r))), "same block as the building with " + r);
        }
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void everyRelicHasItsPower(GameTestHelper t) {
        int n = 0;
        for (Family f : CombatSystem.FAMILIES.values()) if (f instanceof Relic r && r.effect.startsWith("last_migration:")) {
            n++;
            t.assertTrue(r.power().getClass().getName().contains("LastMigrationRelics"), r.effect + " does nothing");
        }
        t.assertTrue(n == 7, "7 relics, not " + n);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void theRaceEndsAndIsNotAlwaysTheSame(GameTestHelper t) {
        List<Vec3> corners = new ArrayList<>();
        for (int i = 0; i < LastMigrationExtra.POINTS; i++) {
            double a = i * 2 * Math.PI / LastMigrationExtra.POINTS;
            corners.add(new Vec3(100 + 46 * Math.cos(a), 5, 100 + 31 * Math.sin(a)));
        }
        List<String> names = List.of("thursday", "gravy", "second_wind", "auntie", "landslide");
        java.util.Map<String, Integer> wins = new java.util.TreeMap<>();
        int best = 9999;
        for (int seed = 0; seed < 1000; seed++) {
            LastMigrationExtra.Race r = LastMigrationExtra.course(corners);
            Random rnd = new Random(seed);
            String first = null;
            List<LastMigrationExtra.Runner> all = names.stream().map(n -> new LastMigrationExtra.Runner(n, names.indexOf(n) * 1.9 - 4.8)).toList();
            for (int tick = 1; tick < 2600 && first == null; tick++) for (int i = 0; i < 5; i++) {
                LastMigrationExtra.think(r, all.get(i), rnd);
                if (first == null && all.get(i).s >= 2 * r.length) {
                    first = names.get(i);
                    best = Math.min(best, tick);
                }
            }
            t.assertTrue(first != null, "nobody arrived");
            wins.merge(first, 1, Integer::sum);
        }
        Worldkeepers.LOG.info("Stakes: {}, fastest {} s", wins, best / 20.);
        t.assertTrue(wins.size() == 5, "only ever " + wins);
        wins.forEach((who, n) -> t.assertTrue(n * LastMigrationExtra.PAYS.get(who) < 5400, "Bettany goes broke on " + who + ": " + n + " wins in 1000"));
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void theTentGoesBackIntoItsPegs(GameTestHelper t) {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) t.setBlock(x, 1, z, Blocks.STONE);
        p.setPos(Vec3.atBottomCenterOf(t.absolutePos(new BlockPos(1, 2, 4))));
        p.setYRot(-90);
        Item pegs = item("camp_pegs");
        ItemStack stack = new ItemStack(pegs);
        p.getInventory().clearContent();
        p.getInventory().setItem(0, stack);
        Hooks.USES.get("last_migration:pitch").use(p, t.getLevel(), null, stack);
        t.assertTrue(p.getInventory().countItem(pegs) == 0, "the pegs are in the ground");
        t.assertTrue(t.getBlockState(new BlockPos(6, 2, 4)).is(((BlockItem) item("tent_pole")).getBlock()), "a pole at the back");
        Hooks.USES.get("last_migration:unpitch").use(p, t.getLevel(), t.absolutePos(new BlockPos(6, 2, 4)), ItemStack.EMPTY);
        t.assertTrue(p.getInventory().countItem(pegs) == 1, "and back");
        for (BlockPos q : BlockPos.betweenClosed(0, 2, 0, 7, 6, 7)) t.assertTrue(t.getBlockState(q).isAir(), "nothing stays behind");
        // Two tents that touch would come down together, so there is always a gap.
        t.setBlock(2, 2, 4, ((BlockItem) item("tent_cloth")).getBlock());
        Hooks.USES.get("last_migration:pitch").use(p, t.getLevel(), null, new ItemStack(pegs));
        p.getCooldowns().removeCooldown(pegs);
        Hooks.USES.get("last_migration:pitch").use(p, t.getLevel(), null, new ItemStack(pegs));
        t.assertTrue(!t.getBlockState(new BlockPos(6, 2, 4)).is(((BlockItem) item("tent_pole")).getBlock()), "a tent wall to wall with another");
        t.setBlock(2, 2, 4, Blocks.AIR);
        t.getLevel().getServer().getPlayerList().remove(p);
        t.succeed();
    }

    /** Yonder walked on while somebody was logged out on her back. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "last_migration_aboard", timeoutTicks = 200)
    public void whoeverSleptOnBoardComesAlong(GameTestHelper t) {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        boolean ours = Worldkeepers.level(p.server, "last_migration") == null;
        ServerLevel l = EmptyThroneTests.open(p.server, "last_migration");
        String was = Facts.get(p.server, "last_migration:yonder");
        var old = WorldSystem.site(p.server, "last_migration:yonder");
        var now = WorldSystem.site(p.server, "last_migration:yonder_lake");
        Vec3 bed = new Vec3(80, 68, 40), before = LastMigrationExtra.world(old.center(), old.rotation(), bed);
        p.teleportTo(l, before.x, before.y, before.z, 0, 0);
        Facts.set(p.server, "last_migration:yonder", "yonder");
        LastMigrationExtra.catchUp(p);
        double stayed = p.position().distanceTo(before);
        Facts.set(p.server, "last_migration:yonder", "yonder_lake");
        LastMigrationExtra.catchUp(p);
        double off = LastMigrationExtra.local(now.center(), now.rotation(), p.position()).distanceTo(bed);
        Facts.set(p.server, "last_migration:yonder", was.equals(Facts.UNKNOWN) ? null : was);
        p.server.getPlayerList().remove(p);
        if (ours) EmptyThroneTests.close(l);
        t.assertTrue(stayed < .5, "moved although she still stood there");
        t.assertTrue(off < .5, "not on her deck but " + off + " blocks off");
        t.succeed();
    }

    /** Crane comes to the Heath with the caravan, but not after he has gone for good. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "last_migration_crane", timeoutTicks = 200)
    public void craneStaysAwayOnceHeIsGone(GameTestHelper t) {
        MinecraftServer s = t.getLevel().getServer();
        boolean ours = Worldkeepers.level(s, "last_migration") == null;
        ServerLevel l = EmptyThroneTests.open(s, "last_migration");
        List<String> facts = List.of("last_migration:camp", "last_migration:six", "false_heaven:crane"), was = facts.stream().map(f -> Facts.get(s, f)).toList();
        boolean[] there = new boolean[2];
        Facts.set(s, "last_migration:camp", "home");
        for (int i = 0; i < 2; i++) {
            MobSystem.remove(s, "last_migration:crane");
            Facts.set(s, "false_heaven:crane", i == 0 ? null : "gone");
            // Any news of Number Six sends everybody to where they belong.
            Facts.set(s, "last_migration:six", "test_" + i);
            there[i] = !gone(s, "last_migration:crane");
        }
        for (int i = 0; i < 3; i++) Facts.set(s, facts.get(i), was.get(i));
        if (ours) EmptyThroneTests.close(l);
        t.assertTrue(there[0], "he never came to the Heath");
        t.assertTrue(!there[1], "he is back although he is gone");
        t.succeed();
    }

    /** The planks wait for whoever still stands on them. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "last_migration_bridge", timeoutTicks = 500)
    public void theBridgeWaitsForTheLastOne(GameTestHelper t) {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        p.setPos(Vec3.atBottomCenterOf(t.absolutePos(new BlockPos(0, 3, 4))));
        p.setYRot(-90);
        Hooks.USES.get("last_migration:bridge").use(p, t.getLevel(), null, new ItemStack(item("rolled_bridge")));
        BlockPos plank = new BlockPos(5, 2, 4);
        Vec3 on = Vec3.atBottomCenterOf(t.absolutePos(plank.above()));
        t.onEachTick(() -> p.setPos(t.getTick() < 330 ? on : on.add(0, 5, 0)));
        t.runAfterDelay(325, () -> t.assertBlockPresent(Blocks.SPRUCE_PLANKS, plank));
        t.runAfterDelay(400, () -> {
            t.assertBlockPresent(Blocks.AIR, plank);
            t.getLevel().getServer().getPlayerList().remove(p);
            t.succeed();
        });
    }

    /** The travellers of the main story have a place to stand here, all six. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "last_migration_stands")
    public void everyTravellerFindsAPlace(GameTestHelper t) throws ReflectiveOperationException {
        MinecraftServer s = t.getLevel().getServer();
        boolean ours = Worldkeepers.level(s, "last_migration") == null;
        ServerLevel l = EmptyThroneTests.open(s, "last_migration");
        var stands = Class.forName("dev.worldkeepers.worlds.Links").getDeclaredField("STANDS");
        stands.setAccessible(true);
        List<?> six = (List<?>) ((java.util.Map<?, ?>) stands.get(null)).get("last_migration");
        List<?> none = six.stream().filter(at -> WorldSystem.find(s, "last_migration:" + at) == null).toList();
        if (ours) EmptyThroneTests.close(l);
        t.assertTrue(six.size() == 6 && none.isEmpty(), "nowhere to stand: " + none);
        t.succeed();
    }

    /** Every third slam of the Toll Bar costs a coin. The next kill pays what is owed and one more, and only once. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void theTollIsPaidBack(GameTestHelper t) {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        Item coin = BuiltInRegistries.ITEM.get(ResourceLocation.parse("worldkeepers:coin"));
        p.getInventory().clearContent();
        p.getInventory().add(new ItemStack(coin, 3));
        var bar = CombatSystem.FAMILIES.values().stream().filter(f -> f instanceof Relic r && r.effect.equals("last_migration:toll_bar")).map(f -> ((Relic) f).power()).findFirst().orElseThrow();
        var pig = t.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.PIG, new BlockPos(4, 2, 4));
        for (int i = 0; i < 3; i++) bar.slam(p, ItemStack.EMPTY, p.position().add(0, 40, 0), 1, 0);
        int paid = p.getInventory().countItem(coin);
        bar.kill(p, ItemStack.EMPTY, pig);
        bar.kill(p, ItemStack.EMPTY, pig);
        int back = p.getInventory().countItem(coin);
        pig.discard();
        t.getLevel().getServer().getPlayerList().remove(p);
        t.assertTrue(paid == 2 && back == 4, "3 coins, then " + paid + ", then " + back);
        t.succeed();
    }

    /** Pretends that the quests of this world stand like this. Everything else asks the real story. */
    private static Runnable quests(java.util.Map<String, String> as) {
        var real = Facts.questState;
        Facts.questState = (p, id) -> as.containsKey(id) ? as.get(id) : real.apply(p, id);
        return () -> Facts.questState = real;
    }

    /** At Kettle Ford the drum waits for the walk with Marl, or she would be out of reach. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "last_migration_drum", timeoutTicks = 200)
    public void theLineWaitsForMarl(GameTestHelper t) {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        MinecraftServer s = p.server;
        boolean ours = Worldkeepers.level(s, "last_migration") == null;
        ServerLevel l = EmptyThroneTests.open(s, "last_migration");
        List<String> facts = List.of("last_migration:camp", "last_migration:line", "last_migration:resolution", "last_migration:road", "last_migration:lost"), was = facts.stream().map(f -> Facts.get(s, f)).toList();
        facts.forEach(f -> Facts.set(s, f, null));
        java.util.Map<String, String> as = new java.util.HashMap<>();
        Runnable real = quests(as);
        List<String> left = new ArrayList<>();
        for (String at : List.of("step:follow", "step:dob", "step:marl", "step:board", "done")) {
            as.put("last_migration:seven_lamps", at);
            Hooks.signal(p, "last_migration:depart");
            if (Facts.get(s, "last_migration:line").equals("walking")) left.add(at);
            Facts.set(s, "last_migration:line", null);
        }
        real.run();
        for (int i = 0; i < facts.size(); i++) Facts.set(s, facts.get(i), was.get(i));
        s.getPlayerList().remove(p);
        if (ours) EmptyThroneTests.close(l);
        t.assertTrue(left.equals(List.of("step:board", "done")), "the line left at " + left);
        t.succeed();
    }

    /** And while it waits, the walk can be done: once round the fire beside her. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "last_migration_marl", timeoutTicks = 4000)
    public void marlWalksWhileTheLineWaits(GameTestHelper t) {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        MinecraftServer s = p.server;
        boolean ours = Worldkeepers.level(s, "last_migration") == null;
        ServerLevel l = EmptyThroneTests.open(s, "last_migration");
        List<String> facts = List.of("last_migration:camp", "last_migration:line", "last_migration:resolution", "last_migration:marl", "last_migration:six"), was = facts.stream().map(f -> Facts.get(s, f)).toList();
        facts.forEach(f -> Facts.set(s, f, null));
        BlockPos fire = WorldSystem.site(s, "last_migration:kettle_ford").center();
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) l.setChunkForced((fire.getX() >> 4) + x, (fire.getZ() >> 4) + z, true);
        p.teleportTo(l, fire.getX() + .5, fire.getY() + 1, fire.getZ() + .5, 0, 0);
        // Any news of Number Six sends everybody to where they belong.
        Facts.set(s, "last_migration:six", "test");
        Runnable real = quests(java.util.Map.of("last_migration:seven_lamps", "step:marl"));
        boolean[] done = {false};
        Hooks.onSignal((q, id, n) -> done[0] |= q == p && id.equals("last_migration:beside_marl"));
        Runnable back = () -> {
            real.run();
            for (int i = 0; i < facts.size(); i++) Facts.set(s, facts.get(i), was.get(i));
            for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) l.setChunkForced((fire.getX() >> 4) + x, (fire.getZ() >> 4) + z, false);
            s.getPlayerList().remove(p);
            if (ours) EmptyThroneTests.close(l);
        };
        t.onEachTick(() -> {
            if (done[0]) {
                back.run();
                t.succeed();
            } else if (t.getTick() == 3900) {
                back.run();
                t.fail("once round the fire and nothing happened");
            } else {
                var marl = MobSystem.find(l, "last_migration:marl");
                if (marl != null) p.teleportTo(l, marl.getX() + 2, marl.getY(), marl.getZ(), 0, 0);
            }
        });
    }

    /** The marker of "walk with the houses" goes with the first house, and every moving marker belongs to a step that exists. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "last_migration_marker", timeoutTicks = 1200)
    public void theMarkerWalksWithTheLine(GameTestHelper t) {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        MinecraftServer s = p.server;
        boolean ours = Worldkeepers.level(s, "last_migration") == null;
        ServerLevel l = EmptyThroneTests.open(s, "last_migration");
        var moves = dev.worldkeepers.story.Quests.MOVES;
        List<String> lost = new ArrayList<>();
        int mine = 0;
        for (String key : moves.keySet()) if (key.startsWith("last_migration:")) {
            mine++;
            String[] q = key.split(" ");
            var quest = Content.get("quests", q[0]);
            if (quest == null || Content.objects(quest, "steps").stream().noneMatch(x -> Content.str(x, "id", "").equals(q[1]))) lost.add(key);
        }
        List<String> facts = List.of("camp", "line", "resolution", "road", "lost", "way", "white", "pace").stream().map(f -> "last_migration:" + f).toList(), was = facts.stream().map(f -> Facts.get(s, f)).toList();
        facts.forEach(f -> Facts.set(s, f, null));
        BlockPos fire = WorldSystem.site(s, "last_migration:kettle_ford").center();
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) l.setChunkForced((fire.getX() >> 4) + x, (fire.getZ() >> 4) + z, true);
        p.teleportTo(l, fire.getX() + .5, fire.getY() + 1, fire.getZ() + .5, 0, 0);
        var go = moves.get("last_migration:first_road arrive");
        boolean still = go != null && java.util.Objects.equals(go.apply(p), MobSystem.home(s, "last_migration:board"));
        int found = mine;
        Hooks.signal(p, "last_migration:road_high");
        Hooks.signal(p, "last_migration:depart");
        net.minecraft.core.GlobalPos[] first = {null};
        t.onEachTick(() -> {
            p.teleportTo(l, fire.getX() + .5, fire.getY() + 1, fire.getZ() + .5, 0, 0);
            if (go == null) return;
            var now = go.apply(p);
            if (first[0] == null) first[0] = now;
            boolean walked = now != null && first[0] != null && now.pos().distManhattan(first[0].pos()) > 8;
            if (!walked && t.getTick() < 1100) return;
            String clicks = walked ? clicks(t, p, l) : "";
            for (int i = 0; i < facts.size(); i++) Facts.set(s, facts.get(i), was.get(i));
            for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) l.setChunkForced((fire.getX() >> 4) + x, (fire.getZ() >> 4) + z, false);
            s.getPlayerList().remove(p);
            if (ours) EmptyThroneTests.close(l);
            t.assertTrue(lost.isEmpty() && found > 10, found + " moving markers, without a step: " + lost);
            t.assertTrue(still, "while the town stands the marker is not at the Road Board");
            t.assertTrue(walked, "the marker stayed at " + first[0] + ", now " + now);
            t.assertTrue(clicks.isEmpty(), clicks);
            t.succeed();
        });
    }

    /** One click on a house is one click, and the player's own game keeps what is in the hand out of it. "" when all is well. */
    private static String clicks(GameTestHelper t, ServerPlayer p, ServerLevel l) {
        var event = net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.invoker();
        var own = t.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        List<String> bad = new ArrayList<>();
        for (String house : List.of("drum", "kitchen", "wright", "stores", "school", "map", "sick", "lamp")) {
            var m = MobSystem.spawn(l, "last_migration:line_" + house, p.blockPosition());
            m.addTag("lm_line");
            var hit = new net.minecraft.world.phys.EntityHitResult(m);
            if (event.interact(own, l, InteractionHand.MAIN_HAND, m, hit) != net.minecraft.world.InteractionResult.SUCCESS) bad.add(house + ": the hand is used too");
            event.interact(p, l, InteractionHand.MAIN_HAND, m, hit);
            boolean rides = p.getVehicle() == m;
            if (rides == house.equals("drum")) bad.add(house + (rides ? " is ridden" : " is not ridden"));
            p.stopRiding();
            event.interact(p, l, InteractionHand.MAIN_HAND, m, null);
            if (p.getVehicle() == m) bad.add(house + ": one click counts twice");
            p.stopRiding();
            m.discard();
        }
        String pace = Facts.get(p.server, "last_migration:pace");
        if (!pace.equals("slow")) bad.add("one click on the drum house made the pace " + pace);
        var beast = MobSystem.spawn(l, "last_migration:hurrybeast", p.blockPosition());
        for (boolean herd : new boolean[]{false, true}) {
            beast.setNoAi(herd);
            boolean taken = event.interact(own, l, InteractionHand.MAIN_HAND, beast, new net.minecraft.world.phys.EntityHitResult(beast)) == net.minecraft.world.InteractionResult.SUCCESS;
            if (taken != herd) bad.add("a hurrybeast " + (herd ? "of the herd lets the hand through" : "in the wild swallows the click"));
        }
        beast.discard();
        return String.join(", ", bad);
    }

    /** Before every road the quest shows the drum, however often the line has left before, after a new login and with a friend. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "last_migration_roads", timeoutTicks = 200)
    public void everyRoadBeginsAtTheBoard(GameTestHelper t) throws ReflectiveOperationException {
        ServerPlayer p = t.makeMockServerPlayerInLevel(), friend = t.makeMockServerPlayerInLevel();
        MinecraftServer s = p.server;
        Runnable before = EmptyThroneTests.story(s);
        EmptyThroneTests.forget(s, p);
        for (String f : List.copyOf(Facts.all(s).keySet())) if (f.startsWith("last_migration:")) Facts.set(s, f, null);
        List<String> wrong = new ArrayList<>();
        java.util.Set<String> bad = new java.util.TreeSet<>();
        Map<String, String> fromTo = new java.util.LinkedHashMap<>();
        fromTo.put("went_ahead", "toll bend");
        fromTo.put("stop_her", "bend heel");
        fromTo.put("one_sentence", "heel turn");
        // What has to be true before the line may leave these camps.
        for (String f : List.of("book=taken", "marl=laydown", "six=home")) Facts.set(s, "last_migration:" + f.split("=")[0], f.split("=")[1]);
        for (var road : fromTo.entrySet()) {
            String quest = "last_migration:" + road.getKey(), from = road.getValue().split(" ")[0], to = road.getValue().split(" ")[1];
            Facts.set(s, "last_migration:camp", from);
            Facts.set(s, "last_migration:line", "pitched");
            for (ServerPlayer q : List.of(p, friend)) Hooks.signal(q, "last_migration:departed");
            dev.worldkeepers.story.Quests.start(p, quest);
            if (road.getKey().equals("one_sentence")) {
                EmptyThroneTests.talk(p, "last_migration:halla", bad);
                Hooks.signal(p, "last_migration:night_drive");
            }
            if (!state(p, quest).equals("step:drum")) wrong.add(from + ": " + state(p, quest));
            s.getPlayerList().remove(friend);
            friend = t.makeMockServerPlayerInLevel();
            Hooks.signal(friend, "last_migration:departed");
            if (!state(friend, quest).equals("step:drum")) wrong.add(from + ", a new login: " + state(friend, quest));
            // What the drum writes, see theMarkerWalksWithTheLine. The drum itself also clears the camp, block by block, long after this test.
            Facts.set(s, "last_migration:line", "walking");
            if (!state(p, quest).equals("step:go")) wrong.add(from + ", after the drum: " + state(p, quest));
            Facts.set(s, "last_migration:line", "pitched");
            Facts.set(s, "last_migration:reached_" + to, "yes");
            if (state(p, quest).contains("drum") || state(p, quest).contains("go")) wrong.add(to + ", arrived: " + state(p, quest));
        }
        before.run();
        for (ServerPlayer q : List.of(p, friend)) s.getPlayerList().remove(q);
        t.assertTrue(wrong.isEmpty() && bad.isEmpty(), wrong + " " + bad);
        t.succeed();
    }

    /** After the vote to stay the line never leaves again, so five clean camps are taken as given. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "last_migration_lap", timeoutTicks = 200)
    public void stayingDoesNotLeaveOneLapOpen(GameTestHelper t) {
        ServerPlayer first = t.makeMockServerPlayerInLevel(), p = t.makeMockServerPlayerInLevel();
        MinecraftServer s = p.server;
        boolean ours = Worldkeepers.level(s, "last_migration") == null;
        ServerLevel l = EmptyThroneTests.open(s, "last_migration");
        List<String> facts = List.of("last_migration:camp", "last_migration:line", "last_migration:loaded", "last_migration:ottoline_moved", "last_migration:resolution"), was = facts.stream().map(f -> Facts.get(s, f)).toList();
        Runnable real = quests(java.util.Map.of("last_migration:one_lap", "step:lap"));
        int[] clean = {0};
        List<ServerPlayer> who = new ArrayList<>();
        // Quests belong to the server, so the camps go to one player for all, whoever stands first in the list. Two are here: they must not count twice.
        Hooks.onSignal((q, id, n) -> {
            if (!id.equals("last_migration:clean_road")) return;
            clean[0] += n;
            who.add(q);
        });
        Facts.set(s, "last_migration:resolution", null);
        Facts.set(s, "last_migration:resolution", "share");
        int walking = clean[0];
        Facts.set(s, "last_migration:resolution", null);
        Facts.set(s, "last_migration:resolution", "free");
        real.run();
        for (int i = 0; i < facts.size(); i++) Facts.set(s, facts.get(i), was.get(i));
        int at = who.isEmpty() ? -1 : s.getPlayerList().getPlayers().indexOf(who.getFirst()), all = s.getPlayerList().getPlayerCount();
        s.getPlayerList().remove(p);
        s.getPlayerList().remove(first);
        if (ours) EmptyThroneTests.close(l);
        dev.worldkeepers.Worldkeepers.LOG.info("clean camps paid to number {} of {} online, the last one is not paid", at, all);
        t.assertTrue(walking == 0 && clean[0] == 5 && who.size() == 1, "clean camps after share " + walking + ", after stay " + clean[0] + " in " + who.size() + " payments, to number " + at + " of " + all + " online");
        t.succeed();
    }

    /** Every side quest can be finished, whether it is taken before the end of this world or after it, and whatever that end is. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "last_migration_sides", timeoutTicks = 400)
    public void everySideQuestCanBeFinished(GameTestHelper t) throws ReflectiveOperationException {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        MinecraftServer s = p.server;
        boolean ours = Worldkeepers.level(s, "last_migration") == null;
        ServerLevel l = EmptyThroneTests.open(s, "last_migration");
        Runnable before = EmptyThroneTests.story(s);
        var all = Content.all("quests").entrySet().stream().filter(e -> e.getKey().startsWith("last_migration:")).toList();
        List<String> main = all.stream().filter(e -> Content.str(e.getValue(), "cat", "main").equals("main")).map(Map.Entry::getKey).toList();
        var sides = all.stream().filter(e -> !main.contains(e.getKey())).toList();
        java.util.Set<String> bad = new java.util.TreeSet<>();
        for (String when : List.of("no end", "keep early", "free early", "share early", "keep late", "free late", "share late")) {
            String how = when.split(" ")[0];
            java.util.Set<String> wrong = new java.util.TreeSet<>(), said = new java.util.HashSet<>();
            EmptyThroneTests.forget(s, p);
            for (String f : List.copyOf(Facts.all(s).keySet())) if (f.startsWith("last_migration:")) Facts.set(s, f, null);
            for (String f : List.of("reached_toll", "reached_bend", "reached_heel", "reached_turn")) Facts.set(s, "last_migration:" + f, "yes");
            EmptyThroneTests.finished(s, main);
            if (when.endsWith("late")) Facts.set(s, "last_migration:resolution", how);
            for (int round = 0; round < 6 && !when.endsWith("late"); round++) for (var q : sides) if (state(p, q.getKey()).equals("new")) EmptyThroneTests.talk(p, Content.str(q.getValue(), "giver", ""), wrong, said);
            Hooks.run(p, List.of("start:last_migration:eat_with_dob"));   // comes by itself after the vote
            said.clear();
            if (when.endsWith("early")) Facts.set(s, "last_migration:resolution", how);
            for (int round = 0; round < 12; round++) for (var q : sides) {
                if (state(p, q.getKey()).equals("new")) EmptyThroneTests.talk(p, Content.str(q.getValue(), "giver", ""), wrong, said);
                for (var step : Content.objects(q.getValue(), "steps")) if (List.of(state(p, q.getKey()).split("\\|")).contains("step:" + Content.str(step, "id", ""))) side(p, how, q.getKey(), step, wrong);
            }
            // Pim cannot sleep where the floor stands still, and after "free" the line never goes round again.
            List<String> never = when.equals("no end") || how.equals("keep") ? List.of("last_migration:still_floor") : when.equals("free late") ? List.of("last_migration:one_lap") : List.of();
            for (var q : sides) if (!state(p, q.getKey()).equals(never.contains(q.getKey()) ? "new" : "done")) wrong.add(q.getKey() + " is " + state(p, q.getKey()));
            wrong.forEach(w -> bad.add(when + ": " + w));
        }
        before.run();
        s.getPlayerList().remove(p);
        if (ours) EmptyThroneTests.close(l);
        t.assertTrue(bad.isEmpty(), String.join("; ", bad));
        t.succeed();
    }

    private static String state(ServerPlayer p, String quest) {
        return Facts.questState.apply(p, quest);
    }

    /** Does what the step asks for, if it is there in this end of the world. */
    private static void side(ServerPlayer p, String how, String quest, com.google.gson.JsonObject step, java.util.Set<String> bad) {
        var g = dev.worldkeepers.story.Quests.goal(step);
        String pin = Content.str(step, "pin", ""), what = quest + ", \"" + Content.str(step, "text", "") + "\": ";
        if (!pin.isEmpty() && WorldSystem.find(p.server, pin) == null) bad.add(what + "the light leads nowhere, " + pin);
        switch (g.kind()) {
            case "talk" -> EmptyThroneTests.talk(p, g.id(), bad);
            case "bring" -> {
                p.getInventory().add(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(g.id())), g.n()));
                EmptyThroneTests.talk(p, g.extra(), bad);
            }
            case "visit", "boss" -> {
                if (WorldSystem.find(p.server, g.kind().equals("boss") ? "boss:" + g.id() : g.id()) == null) bad.add(what + "there is no " + g.id());
                Hooks.signal(p, g.kind() + ":" + g.id());
            }
            default -> {
                String npc = pin.substring(pin.indexOf("npc:") < 0 ? 0 : 4);
                if (Content.get("npcs", npc) != null && Content.list(Content.get("npcs", npc), "talk").toString().contains("signal:" + g.id())) EmptyThroneTests.talk(p, npc, bad);
                else if (!g.id().endsWith(":clean_road") || !how.equals("free")) Hooks.signal(p, g.id(), g.n());   // after "free" the line stays
            }
        }
    }

    private static final List<String> STOPS = List.of("yonder", "yonder_lake", "yonder_shelf");

    /** Lets her walk from one stop to another, without the night in between. */
    private static void walk(ServerLevel l, int from, int to) throws ReflectiveOperationException {
        var old = WorldSystem.site(l.getServer(), "last_migration:" + STOPS.get(from));
        var next = WorldSystem.site(l.getServer(), "last_migration:" + STOPS.get(to));
        for (var at : List.of(old, next)) for (int x = at.box().minX() >> 4; x <= at.box().maxX() >> 4; x++) for (int z = at.box().minZ() >> 4; z <= at.box().maxZ() >> 4; z++) l.getChunk(x, z);
        Class<?> drive = Class.forName("dev.worldkeepers.worlds.LastMigrationExtra$Drive");
        var make = drive.getDeclaredConstructor(int.class, old.getClass(), int.class, old.getClass());
        make.setAccessible(true);
        Object d = make.newInstance(from, old, to, next);
        var chests = LastMigrationExtra.class.getDeclaredMethod("moveChests", ServerLevel.class, drive);
        var settle = LastMigrationExtra.class.getDeclaredMethod("settle", MinecraftServer.class, ServerLevel.class, drive);
        chests.setAccessible(true);
        settle.setAccessible(true);
        chests.invoke(null, l, d);
        settle.invoke(null, l.getServer(), l, d);
    }

    private static List<String> open(ServerPlayer p, ServerLevel l, BlockPos chest, ItemStack in) {
        p.teleportTo(l, chest.getX() + .5, chest.getY() + 1, chest.getZ() + .5, 0, 0);
        UseBlockCallback.EVENT.invoker().interact(p, l, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(chest), Direction.UP, chest, false));
        if (!(p.containerMenu instanceof ChestMenu m)) return List.of("closed");
        for (int i = 0; i < 27 && !in.isEmpty(); i++) if (m.getContainer().getItem(i).isEmpty()) {
            m.getContainer().setItem(i, in);
            break;
        }
        List<String> found = new ArrayList<>();
        for (int i = 0; i < 27; i++) if (!m.getContainer().getItem(i).isEmpty()) found.add(i + " " + m.getContainer().getItem(i));
        p.closeContainer();
        return found;
    }

    /** Somebody leaves a thing in a chest on her back and is away while she walks four times, so one stop comes twice. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "last_migration_chests", timeoutTicks = 400)
    public void whatIsLeftOnBoardTravelsWithHer(GameTestHelper t) throws ReflectiveOperationException {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        MinecraftServer s = p.server;
        boolean ours = Worldkeepers.level(s, "last_migration") == null;
        ServerLevel l = EmptyThroneTests.open(s, "last_migration");
        String was = Facts.get(s, "last_migration:yonder");
        Facts.set(s, "last_migration:yonder", "yonder");
        var first = WorldSystem.site(s, "last_migration:yonder");
        Vec3 shelf = new Vec3(100, 100, 8);
        BlockPos chest = BlockPos.containing(LastMigrationExtra.world(first.center(), first.rotation(), shelf));
        l.getChunk(chest);
        BlockSystem.chest(l, chest, Direction.NORTH, "last_migration:yonder");
        List<String> left = open(p, l, chest, new ItemStack(Items.NETHER_STAR));
        CompoundTag file = Keeper.of(p).tag().copy();
        s.getPlayerList().remove(p);
        List<String> wrong = new ArrayList<>();
        int[] way = {0, 1, 2, 0, 1};
        for (int i = 1; i < way.length; i++) {
            walk(l, way[i - 1], way[i]);
            if (l.getBlockState(chest).is(Blocks.CHEST)) wrong.add("a chest hangs in the air after walk " + i);
            var now = WorldSystem.site(s, "last_migration:" + STOPS.get(way[i]));
            chest = BlockPos.containing(LastMigrationExtra.world(now.center(), now.rotation(), shelf));
            if (!l.getBlockState(chest).is(Blocks.CHEST)) wrong.add("no chest after walk " + i);
            ServerPlayer back = t.makeMockServerPlayerInLevel();
            Keeper.of(back).tag().merge(file.copy());
            LastMigrationExtra.catchUp(back);
            List<String> found = open(back, l, chest, ItemStack.EMPTY);
            if (!found.equals(left)) wrong.add("after walk " + i + " " + found + " and not " + left);
            s.getPlayerList().remove(back);
        }
        l.removeBlock(chest, false);
        Facts.set(s, "last_migration:yonder", was.equals(Facts.UNKNOWN) ? null : was);
        if (ours) EmptyThroneTests.close(l);
        t.assertTrue(left.stream().anyMatch(x -> x.contains("nether_star")), "nothing left in it: " + left);
        t.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        t.succeed();
    }

    /** Coins on a race that is never decided come back, once. Coins on a loser do not. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "last_migration_stake", timeoutTicks = 400)
    public void aStakeWithoutARaceComesBack(GameTestHelper t) throws ReflectiveOperationException {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        MinecraftServer s = p.server;
        boolean ours = Worldkeepers.level(s, "last_migration") == null;
        ServerLevel l = EmptyThroneTests.open(s, "last_migration");
        var course = WorldSystem.site(s, "last_migration:racecourse");
        for (int x = course.box().minX() >> 4; x <= course.box().maxX() >> 4; x++) for (int z = course.box().minZ() >> 4; z <= course.box().maxZ() >> 4; z++) l.getChunk(x, z);
        p.teleportTo(l, course.center().getX() + .5, course.center().getY() + 2, course.center().getZ() + .5, 0, 0);
        Item coin = BuiltInRegistries.ITEM.get(ResourceLocation.parse("worldkeepers:coin"));
        p.getInventory().clearContent();
        p.getInventory().add(new ItemStack(coin, 10));
        int[] had = new int[6];
        for (int round = 0; round < 3; round++) {
            Hooks.signal(p, "last_migration:bet_gravy");
            Hooks.USES.get("last_migration:derby").use(p, l, course.center(), ItemStack.EMPTY);
            had[round * 2] = p.getInventory().countItem(coin);
            Object race = field("race").get(null);
            if (race == null) break;
            List<?> all = (List<?>) of(race, "field");
            if (round > 0) {
                // The last time the bet wins, and whoever made it is not there to see it.
                boolean win = round == 2;
                if (win) s.getPlayerList().remove(p);
                Object first = null;
                for (Object x : all) if (of(x, "name").equals("gravy") == win) first = x;
                var done = first.getClass().getDeclaredField("done");
                done.setAccessible(true);
                done.setInt(first, 1);
                var finish = LastMigrationExtra.class.getDeclaredMethod("finish", ServerLevel.class, race.getClass(), first.getClass());
                finish.setAccessible(true);
                finish.invoke(null, l, race, first);
            }
            for (Object x : all) ((Entity) of(x, "mob")).discard();
            field("race").set(null, null);
            ((java.util.Map<?, ?>) field("BETS").get(null)).clear();
            LastMigrationExtra.catchUp(p);
            LastMigrationExtra.catchUp(p);
            had[round * 2 + 1] = p.getInventory().countItem(coin);
        }
        Facts.set(s, "last_migration:race", null);
        if (s.getPlayerList().getPlayer(p.getUUID()) != null) s.getPlayerList().remove(p);
        if (ours) EmptyThroneTests.close(l);
        int win = (Integer) ((java.util.Map<?, ?>) field("PAYS").get(null)).get("gravy");
        t.assertTrue(java.util.Arrays.equals(had, new int[]{5, 10, 5, 5, 0, win}), "a win is " + win + ", coins " + java.util.Arrays.toString(had));
        t.succeed();
    }

    /** A build file as it is shipped: cells by x, y, z, 0 where the land stays. */
    private record Cells(int[] size, int[] base, String[] names, char[] at, Map<String, BlockPos> marks) {
        static Cells of(String id) throws java.io.IOException {
            try (var in = new java.util.zip.GZIPInputStream(LastMigrationTests.class.getResourceAsStream("/wk/builds/last_migration/" + id + ".wkb"))) {
                var all = java.nio.ByteBuffer.wrap(in.readAllBytes());
                byte[] head = new byte[all.getInt()];
                all.get(head);
                var json = com.google.gson.JsonParser.parseString(new String(head, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
                int[] size = ints(json.getAsJsonArray("size")), base = ints(json.getAsJsonArray("base"));
                char[] at = new char[size[0] * size[1] * size[2]];
                all.order(java.nio.ByteOrder.LITTLE_ENDIAN).asCharBuffer().get(at);
                List<String> names = new ArrayList<>(List.of(""));
                json.getAsJsonArray("palette").forEach(e -> names.add(e.getAsString()));
                Map<String, BlockPos> marks = new java.util.HashMap<>();
                json.getAsJsonArray("marks").forEach(e -> {
                    int[] p = ints(e.getAsJsonObject().getAsJsonArray("p"));
                    marks.put(e.getAsJsonObject().get("k").getAsString(), new BlockPos(p[0], p[1], p[2]));
                });
                return new Cells(size, base, names.toArray(String[]::new), at, marks);
            }
        }

        private static int[] ints(com.google.gson.JsonArray a) {
            return new int[]{a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt()};
        }

        int cell(int x, int y, int z) {
            return x < 0 || y < 0 || z < 0 || x >= size[0] || y >= size[1] || z >= size[2] ? -1 : (y * size[2] + z) * size[0] + x;
        }

        String name(int x, int y, int z) {
            int i = cell(x, y, z);
            return i < 0 ? "" : names[at[i]];
        }

        boolean free(int x, int y, int z) {
            String n = name(x, y, z);
            return n.isEmpty() ? y > base[1] : n.startsWith("minecraft:air") || n.startsWith("minecraft:light[");
        }

        /** Blocks that touch neither the ground nor anything that stands on it. Strings of lamps may have a gap. */
        List<String> hanging() {
            java.util.BitSet held = new java.util.BitSet(at.length);
            java.util.ArrayDeque<int[]> next = new java.util.ArrayDeque<>();
            for (int y = 0; y <= base[1] + 1; y++) for (int z = 0; z < size[2]; z++) for (int x = 0; x < size[0]; x++) if (at[cell(x, y, z)] != 0 && !free(x, y, z)) {
                held.set(cell(x, y, z));
                next.add(new int[]{x, y, z});
            }
            while (!next.isEmpty()) {
                int[] p = next.poll();
                for (int k = 0; k < 27; k++) {
                    int x = p[0] + k % 3 - 1, y = p[1] + k / 3 % 3 - 1, z = p[2] + k / 9 - 1, i = cell(x, y, z);
                    if (i < 0 || at[i] == 0 || held.get(i) || free(x, y, z)) continue;
                    held.set(i);
                    next.add(new int[]{x, y, z});
                }
            }
            List<String> out = new ArrayList<>();
            for (int y = base[1] + 2; y < size[1]; y++) for (int z = 0; z < size[2]; z++) for (int x = 0; x < size[0]; x++) {
                int i = cell(x, y, z);
                if (at[i] != 0 && !held.get(i) && !free(x, y, z) && !names[at[i]].matches(".*(chain|amber_lamp).*")) out.add(names[at[i]] + " at " + x + " " + y + " " + z);
            }
            return out;
        }

        /** Places on boards and stairs, up to this height, from where one more step is a fall of five or more. */
        List<String> edges(int top) {
            List<String> out = new ArrayList<>();
            for (int y = base[1] + 6; y <= Math.min(top, size[1] - 2); y++) for (int z = 0; z < size[2]; z++) for (int x = 0; x < size[0]; x++) {
                if (!free(x, y, z) || !free(x, y + 1, z) || !name(x, y - 1, z).matches(".*(board_\\w+_stairs|spruce_planks|spruce_stairs).*")) continue;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    boolean open = cell(x + d.getStepX(), y, z + d.getStepZ()) >= 0;
                    for (int k = -5; open && k < 2; k++) open = free(x + d.getStepX(), y + k, z + d.getStepZ());
                    if (open) out.add(name(x, y - 1, z) + " under " + x + " " + y + " " + z + " to the " + d);
                }
            }
            return out;
        }
    }

    /** The camps are pitched again and again from these files: what hangs in one of them hangs in every world. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void nothingHangsInTheAir(GameTestHelper t) throws java.io.IOException {
        List<String> bad = new ArrayList<>();
        for (String id : List.of("kettle_town8", "toll_town8", "bend_town8", "heel_town8", "turn_town", "kettle_cold", "turn_cold", "turn_land", "yonder", "racecourse", "lamp_causeway", "goat_hill", "laydown", "broken_bridge")) {
            List<String> loose = Cells.of(id).hanging();
            if (!loose.isEmpty()) bad.add(id + ": " + loose.size() + ", " + loose.getFirst());
        }
        t.assertTrue(bad.isEmpty(), "in the air: " + bad);
        t.succeed();
    }

    /** The stairs up to the houses are thirteen high, the deck of Yonder is sixty-five. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void highStairsAndDecksHaveARail(GameTestHelper t) throws java.io.IOException {
        List<String> bad = new ArrayList<>();
        for (String id : List.of("kettle_town8", "toll_town8", "bend_town8", "heel_town8", "turn_town")) {
            Cells c = Cells.of(id);
            bad.addAll(c.edges(c.base[1] + 15));
        }
        bad.addAll(Cells.of("yonder").edges(69));
        t.assertTrue(bad.isEmpty(), bad.size() + " open edges: " + bad.stream().limit(4).toList());
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void nobodyStandsInAWall(GameTestHelper t) throws java.io.IOException {
        for (String id : List.of("kettle_land", "broken_bridge", "quarry", "lost_property", "toll_house", "laydown", "yonder", "racecourse")) {
            Cells c = Cells.of(id);
            c.marks.forEach((k, p) -> {
                if (!k.startsWith("npc:")) return;
                for (int y = 0; y < 2; y++) {
                    String n = c.name(p.getX(), p.getY() + y, p.getZ());
                    var block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(n.isEmpty() ? "minecraft:air" : n.replaceAll("\\[.*", "")));
                    t.assertTrue(!block.defaultBlockState().blocksMotion(), k + " of " + id + " stands in " + n);
                }
            });
        }
        t.succeed();
    }

    /** The Map House is laid later, so the light of the quest can only know a mark in the land under it: the first step of its stairs. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void theLightOfTheMapsIsAtTheStairs(GameTestHelper t) throws java.io.IOException {
        Cells land = Cells.of("heel_land"), town = Cells.of("heel_town8");
        BlockPos p = land.marks.get("point:last_migration:heel_maps").offset(town.base[0] - land.base[0], town.base[1] - land.base[1], town.base[2] - land.base[2]);
        BlockPos table = town.marks.get("point:last_migration:map_table");
        t.assertTrue(town.free(p.getX(), p.getY(), p.getZ()) && Direction.Plane.HORIZONTAL.stream().anyMatch(d -> town.name(p.getX() + d.getStepX(), p.getY(), p.getZ() + d.getStepZ()).contains("_stairs")), "no step beside " + p);
        t.assertTrue(p.distManhattan(table) < 40, "the light is " + p.distManhattan(table) + " blocks from the table");
        t.succeed();
    }

    /** What used to be silent: the hoist with an item that rests, a bell too far away, the door that nobody reaches. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "last_migration_answers", timeoutTicks = 400)
    public void everythingAnswers(GameTestHelper t) throws ReflectiveOperationException {
        ServerPlayer p = t.makeMockServerPlayerInLevel(), far = t.makeMockServerPlayerInLevel();
        MinecraftServer s = p.server;
        boolean ours = Worldkeepers.level(s, "last_migration") == null;
        ServerLevel l = EmptyThroneTests.open(s, "last_migration");
        List<String> bad = new ArrayList<>();
        var hill = WorldSystem.site(s, "last_migration:yonder");
        Vec3 hoist = LastMigrationExtra.world(hill.center(), hill.rotation(), new Vec3(58, 3, 66));
        p.teleportTo(l, hoist.x + 1.5, hoist.y, hoist.z, 0, 0);
        ItemStack whistle = new ItemStack(item("caravan_whistle"));
        p.getCooldowns().addCooldown(whistle.getItem(), 200);
        Hooks.USES.get("last_migration:hoist").use(p, l, BlockPos.containing(hoist), whistle);
        // The way up begins at once and ends when the chunks are there.
        var moving = Class.forName("dev.worldkeepers.world.Travel").getDeclaredField("MOVING");
        moving.setAccessible(true);
        if (((Map<?, ?>) moving.get(null)).remove(p.getUUID()) == null) bad.add("the hoist does not pull while the whistle rests");

        var course = WorldSystem.site(s, "last_migration:racecourse");
        for (int x = course.box().minX() >> 4; x <= course.box().maxX() >> 4; x++) for (int z = course.box().minZ() >> 4; z <= course.box().maxZ() >> 4; z++) l.getChunk(x, z);
        p.teleportTo(l, course.center().getX() + .5, course.center().getY() + 2, course.center().getZ() + .5, 0, 0);
        far.teleportTo(l, p.getX() + 55, p.getY(), p.getZ(), 0, 0);
        Hooks.signal(far, "last_migration:race_ride");
        Hooks.USES.get("last_migration:derby").use(p, l, course.center(), ItemStack.EMPTY);
        Object race = field("race").get(null);
        if (race == null) bad.add("the bell starts no race");
        else for (Object x : (List<?>) of(race, "field")) ((Entity) of(x, "mob")).discard();
        if (!((java.util.Set<?>) field("RIDERS").get(null)).remove(far.getUUID())) bad.add("whoever was too far away has lost the place in the race");
        field("race").set(null, null);
        Facts.set(s, "last_migration:race", null);

        BlockPos in = WorldSystem.find(s, "last_migration:four_in"), door = WorldSystem.find(s, "last_migration:four_out");
        Vec3 from = in.getBottomCenter(), to = door.getBottomCenter().subtract(from).normalize(), at = from.add(to.scale(15));
        p.teleportTo(l, at.x, at.y, at.z, (float) Math.toDegrees(Math.atan2(-to.x, to.z)), 0);
        p.tickCount = 1002;
        Class<?> line = Class.forName("dev.worldkeepers.worlds.LastMigration");
        var bide = line.getDeclaredMethod("bide", ServerPlayer.class);
        bide.setAccessible(true);
        bide.invoke(null, p);
        var said = line.getDeclaredField("DOOR");
        said.setAccessible(true);
        if (!((Map<?, ?>) said.get(null)).containsKey(p)) bad.add("the door four steps away says nothing");

        for (ServerPlayer q : List.of(p, far)) s.getPlayerList().remove(q);
        if (ours) EmptyThroneTests.close(l);
        t.assertTrue(bad.isEmpty(), bad.toString());
        t.succeed();
    }

    private static java.lang.reflect.Field field(String name) throws ReflectiveOperationException {
        var f = LastMigrationExtra.class.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }

    private static Object of(Object x, String name) throws ReflectiveOperationException {
        var f = x.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(x);
    }

    private static boolean gone(MinecraftServer s, String id) {
        try {
            Class<?> c = Class.forName("dev.worldkeepers.mob.MobData");
            var of = c.getDeclaredMethod("of", MinecraftServer.class);
            var places = c.getDeclaredField("places");
            of.setAccessible(true);
            places.setAccessible(true);
            Object place = ((java.util.Map<?, ?>) places.get(of.invoke(null, s))).get(id);
            var gone = place.getClass().getDeclaredField("gone");
            gone.setAccessible(true);
            return gone.getBoolean(place);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("last_migration", id));
    }
}
