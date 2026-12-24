package dev.worldkeepers.test;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.world.Ladders;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.progress.LoggerChunkProgressListener;
import net.minecraft.world.entity.Display;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The rides of The Buried Sun, driven by somebody who looks where they are going, and by somebody who does not. */
public final class BuriedSunTests implements FabricGameTest {
    private static final String NS = "buried_sun:";

    /** The game's test server only knows the three old dimensions. This adds ours, with its real ground and its real sites. */
    static ServerLevel world(MinecraftServer s) {
        ServerLevel known = Worldkeepers.level(s, "buried_sun");
        if (known != null) {
            known.getChunkSource().setViewDistance(5);
            known.getChunkSource().setSimulationDistance(5);
            return known;
        }
        try (var in = s.getResourceManager().open(Worldkeepers.dimension("buried_sun").location().withPath("dimension/world.json"))) {
            LevelStem stem = LevelStem.CODEC.parse(s.registryAccess().createSerializationContext(JsonOps.INSTANCE), JsonParser.parseReader(new InputStreamReader(in))).getOrThrow();
            ServerLevel old = s.overworld(), l = new ServerLevel(s, Util.backgroundExecutor(), (LevelStorageSource.LevelStorageAccess) field(s, "storageSource"), new DerivedLevelData(s.getWorldData(), s.getWorldData().overworldData()), Worldkeepers.dimension("buried_sun"), stem, LoggerChunkProgressListener.createFromGameruleRadius(0), false, 1851, List.of(), false, old.getRandomSequences());
            @SuppressWarnings("unchecked") var levels = (Map<ResourceKey<Level>, ServerLevel>) field(s, "levels");
            levels.put(l.dimension(), l);
            ServerWorldEvents.LOAD.invoker().onWorldLoad(s, l);
            // The list of places was made when only the Overworld was there.
            var forget = Class.forName("dev.worldkeepers.world.Travel").getDeclaredMethod("forget");
            forget.setAccessible(true);
            forget.invoke(null);
            // The test server leaves both at 0, so only the chunk a player stands in would tick. 5 is the lowest a client offers.
            l.getChunkSource().setViewDistance(5);
            l.getChunkSource().setSimulationDistance(5);
            return l;
        } catch (IOException | ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Object field(MinecraftServer s, String name) throws ReflectiveOperationException {
        var f = MinecraftServer.class.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(s);
    }

    private static ServerPlayer at(GameTestHelper t, String point) {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        ServerLevel l = world(p.server);
        BlockPos b = WorldSystem.find(p.server, NS + point);
        t.assertTrue(b != null, "no point " + point);
        p.teleportTo(l, b.getX() + .5, b.getY(), b.getZ() + .5, 0, 0);
        p.setGameMode(GameType.SURVIVAL);
        Keeper.of(p).sub("buried_sun").putFloat("heat", 90);
        return p;
    }

    private static void use(ServerPlayer p, String what) {
        Hooks.USES.get(NS + what).use(p, p.serverLevel(), p.blockPosition(), ItemStack.EMPTY);
    }

    private static int cars(ServerPlayer p) {
        return p.serverLevel().getEntitiesOfClass(Display.class, p.getBoundingBox().inflate(60), e -> e.getTags().contains("wk_kettle_line")).size();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "sun_points")
    public void everyStationIsThere(GameTestHelper t) {
        world(t.getLevel().getServer());
        for (String s : List.of("stoke", "kings_stair", "forbidden_archives", "the_tap", "sunkeepers_temple", "first_furnace", "royal_mines", "winter_garden")) t.assertTrue(WorldSystem.find(t.getLevel().getServer(), NS + "station_" + s) != null, "no station at " + s);
        for (String s : List.of("engine", "pump_nest", "yard", "forecourt", "north_track", "north_track_end", "drift_1", "drift_1_end", "drift_2", "drift_2_end", "drift_3", "drift_3_end", "crown", "long_way", "shut_door_p", "cradle", "tree_top", "window_seat")) t.assertTrue(WorldSystem.find(t.getLevel().getServer(), NS + s) != null, "no point " + s);
        t.succeed();
    }

    /** Looks ten blocks ahead on all three tracks, like people do. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "sun_chase", timeoutTicks = 12000)
    public void shiftNineGetsOut(GameTestHelper t) {
        ServerPlayer p = at(t, "engine");
        ServerLevel l = p.serverLevel();
        use(p, "engine");
        int[] n = {0};
        t.onEachTick(() -> {
            if (Feats.has(p, NS + "ran_the_shift") || !p.isPassenger()) return;
            n[0]++;
            Vec3 d = Vec3.directionFromRotation(0, p.getYRot()), left = new Vec3(d.z, 0, -d.x);
            d = new Vec3(Math.round(d.x), 0, Math.round(d.z));
            left = new Vec3(Math.round(left.x), 0, Math.round(left.z));
            float heat = Keeper.of(p).sub("buried_sun").getFloat("heat");
            p.zza = heat < 88 ? 1 : 0;
            if (heat > 80) use(p, "vent");
            boolean[] shut = new boolean[3];
            double side = number(p, "side"), rock = number(p, "rock"), off = number(p, "s");
            for (int k = -1; k <= 1; k++) shut[k + 1] = blocked(l, p.position().add(left.scale(k * 4 - side)), d) || rock >= 0 && rock - off < 24 && Math.round(number(p, "rockSide")) == k;
            int lane = (int) Math.round(number(p, "lane"));
            p.xxa = 0;
            if (shut[lane + 1]) p.xxa = lane == 0 ? shut[2] ? -1 : 1 : -lane;
            if (n[0] % 100 == 0) Worldkeepers.LOG.info("GAME TESTS chase: tick {} leg {} at {} of {}, gap {}, wagons {}, heat {}", n[0], number(p, "leg"), Math.round(off), Math.round(number(p, "len")), Math.round(number(p, "gap")), number(p, "cars"), Math.round(heat));
        });
        t.succeedWhen(() -> {
            t.assertTrue(Feats.has(p, NS + "ran_the_shift"), "not out yet, at " + p.blockPosition() + " riding " + p.isPassenger() + " health " + p.getHealth());
            t.assertTrue(Facts.get(p.server, NS + "breach").equals("open"), "the wall stands");
            t.assertTrue(!p.isPassenger() && cars(p) == 0, "cars left behind");
            Worldkeepers.LOG.info("GAME TESTS shift nine took {} ticks, best {}", n[0], Keeper.of(p).sub("records").getDouble(NS + "shift_nine"));
            p.server.getPlayerList().remove(p);
        });
    }

    /** What somebody sees who sits in the first wagon. */
    @SuppressWarnings("unchecked")
    private static double number(ServerPlayer p, String name) {
        try {
            var trips = Class.forName("dev.worldkeepers.worlds.BuriedSunExtra").getDeclaredField("TRIPS");
            trips.setAccessible(true);
            Object trip = ((Map<UUID, Object>) trips.get(null)).get(p.getUUID());
            if (trip == null) return -1;
            var f = trip.getClass().getDeclaredField(name);
            f.setAccessible(true);
            return ((Number) f.get(trip)).doubleValue();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean blocked(ServerLevel l, Vec3 at, Vec3 d) {
        for (int i = 2; i < 13; i++) for (int y = 0; y < 2; y++) {
            BlockPos b = BlockPos.containing(at.add(d.scale(i)).add(0, y + .3, 0));
            if (!l.getBlockState(b).getCollisionShape(l, b).isEmpty()) return true;
        }
        return false;
    }

    /** Whoever only sits there loses the train and is back at the engine, alive. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "sun_lose", timeoutTicks = 12000)
    public void sleeperLosesTheTrain(GameTestHelper t) {
        ServerPlayer p = at(t, "engine");
        use(p, "engine");
        BlockPos engine = WorldSystem.find(p.server, NS + "engine");
        boolean[] rode = {false};
        t.onEachTick(() -> rode[0] |= p.isPassenger());
        t.succeedWhen(() -> {
            t.assertTrue(rode[0] && !p.isPassenger(), "still riding at " + p.blockPosition());
            t.assertTrue(p.isAlive() && p.blockPosition().closerThan(engine, 8), "not back at the engine: " + p.blockPosition());
            t.assertTrue(cars(p) == 0, "cars left behind");
            p.server.getPlayerList().remove(p);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "sun_line", timeoutTicks = 12000)
    public void theLineArrives(GameTestHelper t) {
        ServerPlayer p = at(t, "station_stoke");
        use(p, "ticket");
        BlockPos to = WorldSystem.find(p.server, NS + "station_kings_stair");
        t.succeedWhen(() -> {
            t.assertTrue(!p.isPassenger() && p.blockPosition().closerThan(to, 8), "at " + p.blockPosition() + ", going to " + to);
            p.server.getPlayerList().remove(p);
        });
    }

    /** The slide is the same curve in Python and in Java: everywhere on it there is something to slide on. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "sun_slide", timeoutTicks = 4000)
    public void theLongWayDown(GameTestHelper t) {
        ServerPlayer p = at(t, "long_way");
        BlockPos hub = WorldSystem.site(p.server, NS + "stoke").center();
        // One step off the platform, onto the first piece of the slide.
        for (int d = 0; d < 9; d++) for (BlockPos b : BlockPos.betweenClosed(p.blockPosition().offset(-d, -2, -d), p.blockPosition().offset(d, 0, d))) {
            if (!p.level().getBlockState(b).getBlock().getDescriptionId().contains("sunstream")) continue;
            p.teleportTo(p.serverLevel(), b.getX() + .5, b.getY() + 1, b.getZ() + .5, 0, 0);
            d = 9;
            break;
        }
        int[] n = {0};
        // Nobody moves this player but us: walk it along its own velocity, as its client would.
        t.onEachTick(() -> {
            // What its movement packets would do: the chunks that tick come along.
            p.serverLevel().getChunkSource().move(p);
            n[0]++;
            Vec3 v = p.getDeltaMovement().add(0, -.08, 0);
            p.zza = 1;
            p.move(net.minecraft.world.entity.MoverType.SELF, v);
            p.setDeltaMovement(v.multiply(.91, p.onGround() ? 0 : .98, .91));
        });
        t.succeedWhen(() -> {
            t.assertTrue(Feats.has(p, NS + "long_way_down"), "after " + n[0] + " ticks at " + p.position().subtract(hub.getCenter()) + " on " + p.level().getBlockState(p.getOnPos()) + " moving " + p.getDeltaMovement());
            Worldkeepers.LOG.info("GAME TESTS the long way down: {} s", Keeper.of(p).sub("records").getDouble(NS + "long_way"));
            p.server.getPlayerList().remove(p);
        });
    }

    /** Old Forty swims from pipe to pipe for a minute and a half and never through stone. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "sun_eel", timeoutTicks = 4000)
    public void oldFortyKeepsToTheOpen(GameTestHelper t) {
        ServerLevel l = world(t.getLevel().getServer());
        BlockPos b = WorldSystem.find(l.getServer(), NS + "gorge");
        // Mock players are always creative, and nothing fights those.
        ServerPlayer p = dev.worldkeepers.mob.Dummy.join(l, "gorge_guest");
        t.assertTrue(p.canBeSeenAsEnemy() && !p.isCreative(), "Old Forty needs a survival target");
        p.teleportTo(l, b.getX() + .5, b.getY(), b.getZ() + .5, 0, 0);
        List<BlockPos> mouths = java.util.stream.IntStream.rangeClosed(1, 6).mapToObj(i -> WorldSystem.find(p.server, NS + "mouth_" + i)).toList();
        double[] way = {0, 0};
        Vec3[] last = {null};
        int[] n = {0};
        t.onEachTick(() -> {
            p.setHealth(p.getMaxHealth());
            if (++n[0] == 40) MobSystem.wake(p, NS + "old_forty");
            WkMob eel = MobSystem.find(l, NS + "old_forty");
            if (eel == null || n[0] < 60) return;
            Vec3 at = eel.position();
            if (last[0] != null) way[0] += at.distanceTo(last[0]);
            last[0] = at;
            if (mouths.stream().noneMatch(m -> m.getCenter().distanceTo(at) < 9) && !l.noBlockCollision(null, AABB.ofSize(at.add(0, 1.7, 0), 1.2, 1, 1.2))) way[1]++;
        });
        t.runAtTickTime(1900, () -> {
            Worldkeepers.LOG.info("GAME TESTS old forty swam {} blocks, {} ticks inside something", Math.round(way[0]), way[1]);
            t.assertTrue(way[0] > 300, "it hardly swims: " + way[0]);
            t.assertTrue(way[1] == 0, "in the wall for " + way[1] + " ticks");
            p.server.getPlayerList().remove(p);
            t.succeed();
        });
    }

    /** The server dies during a ride: the next login is at the station, but only for those who were still on the train. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "sun_crash", timeoutTicks = 1200)
    public void nobodyWakesInTheAir(GameTestHelper t) {
        ServerPlayer p = at(t, "station_stoke");
        ServerLevel sun = p.serverLevel();
        BlockPos home = WorldSystem.find(p.server, NS + "station_stoke");
        var mine = Keeper.of(p).sub("buried_sun");
        use(p, "ticket");
        t.assertTrue(mine.getBoolean("trip"), "nobody remembers where the ride began");
        t.runAtTickTime(60, () -> p.teleportTo(t.getLevel(), 0, 100, 0, 0, 0));
        t.runAtTickTime(120, () -> {
            t.assertTrue(!mine.getBoolean("trip"), "still marked as a rider in another world");
            mine.putBoolean("trip", true);
            stranded(p);
            t.assertTrue(p.level() == t.getLevel() && !mine.getBoolean("trip"), "warped out of another world");
            p.teleportTo(sun, home.getX() + 30, home.getY() + 40, home.getZ(), 0, 0);
            mine.putBoolean("trip", true);
            stranded(p);
        });
        t.runAtTickTime(200, () -> t.succeedWhen(() -> {
            t.assertTrue(p.level() == sun && p.blockPosition().closerThan(home, 8), "woke at " + p.blockPosition() + ", the station is at " + home);
            p.server.getPlayerList().remove(p);
        }));
    }

    /** A chase that is given up leaves nothing behind, brings the Behemoth back to its pump, and can be started again. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "sun_given_up", timeoutTicks = 1200)
    public void aGivenUpChaseStartsAgain(GameTestHelper t) {
        ServerPlayer p = at(t, "engine");
        // What a client answers after a change of world. Until then nothing can kill a player.
        p.hasChangedDimension();
        BlockPos yard = WorldSystem.find(p.server, NS + "yard"), pump = WorldSystem.find(p.server, NS + "pump_nest");
        dev.worldkeepers.core.Facts.set(p.server, NS + "pump", null);
        use(p, "engine");
        t.assertTrue(lives(p).equals(yard), "the Behemoth does not come along: " + lives(p));
        t.runAtTickTime(150, () -> {
            t.assertTrue(p.isPassenger(), "the train does not go");
            net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.invoker().onPlayDisconnect(p.connection, p.server);
            t.assertTrue(!p.isPassenger() && cars(p) == 0, "cars left behind by somebody who quit");
            t.assertTrue(lives(p).equals(pump), "after quitting the Behemoth lives at " + lives(p));
            Keeper.of(p).sub("buried_sun").putFloat("heat", 90);
            use(p, "engine");
        });
        t.runAtTickTime(300, () -> {
            t.assertTrue(p.isPassenger() && lives(p).equals(yard), "it does not start a second time");
            dev.worldkeepers.core.Facts.set(p.server, NS + "pump", "running");
            p.kill();
        });
        t.runAtTickTime(320, () -> {
            t.assertTrue(!p.isAlive(), "nobody died");
            t.assertTrue(cars(p) == 0, "cars left behind by the dead");
            t.assertTrue(lives(p).equals(yard), "a beaten Behemoth was put back on the pump");
            dev.worldkeepers.core.Facts.set(p.server, NS + "pump", null);
            p.server.getPlayerList().remove(p);
            t.succeed();
        });
    }

    /** Where the Behemoth is at home now. */
    private static BlockPos lives(ServerPlayer p) {
        try {
            Class<?> c = Class.forName("dev.worldkeepers.mob.MobData");
            var of = c.getDeclaredMethod("of", net.minecraft.server.MinecraftServer.class);
            var places = c.getDeclaredField("places");
            of.setAccessible(true);
            places.setAccessible(true);
            Object place = ((java.util.Map<?, ?>) places.get(of.invoke(null, p.server))).get(NS + "molten_behemoth");
            var at = place.getClass().getDeclaredField("at");
            at.setAccessible(true);
            return ((net.minecraft.core.GlobalPos) at.get(place)).pos();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void stranded(ServerPlayer p) {
        try {
            var m = Class.forName("dev.worldkeepers.worlds.BuriedSunExtra").getDeclaredMethod("stranded", ServerPlayer.class);
            m.setAccessible(true);
            m.invoke(null, p);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Moves a player along its own velocity, as its client would. */
    private static void drift(ServerPlayer p) {
        p.serverLevel().getChunkSource().move(p);
        p.move(net.minecraft.world.entity.MoverType.SELF, p.getDeltaMovement());
        Vec3 v = p.getDeltaMovement();
        p.setDeltaMovement(v.x * .91, (v.y - .08) * .98, v.z * .91);
    }

    /** Whoever steps on a grate under a stone egg stands beside the chest in it, without touching a key. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "sun_eggs", timeoutTicks = 2400)
    public void theGratesThrowYouIntoTheEggs(GameTestHelper t) {
        ServerPlayer p = at(t, "temple_court");
        ServerLevel l = p.serverLevel();
        BlockPos c = WorldSystem.site(p.server, NS + "sunkeepers_temple").center();
        List<BlockPos> grates = new ArrayList<>();
        for (BlockPos b : BlockPos.betweenClosed(c.offset(-45, 0, -45), c.offset(45, 0, 45))) if (l.getBlockState(b).getBlock().getDescriptionId().endsWith("buried_sun.geyser")) grates.add(b.immutable());
        t.assertTrue(grates.size() == 4, grates.size() + " grates under four eggs");
        int[] n = {0};
        t.onEachTick(() -> {
            int turn = n[0] / 120, in = n[0]++ % 120;
            if (turn >= 4) return;
            BlockPos g = grates.get(turn);
            if (in == 0) {
                p.setDeltaMovement(Vec3.ZERO);
                p.teleportTo(l, g.getX() + .2, g.getY() + 1, g.getZ() + .7, 0, 0);
            }
            drift(p);
            if (in < 119) return;
            boolean chest = BlockPos.betweenClosedStream(p.blockPosition().offset(-4, -2, -4), p.blockPosition().offset(4, 2, 4)).anyMatch(b -> l.getBlockEntity(b) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity);
            Worldkeepers.LOG.info("GAME TESTS grate {}: {} blocks up, chest beside it {}", turn + 1, p.getY() - g.getY(), chest);
            t.assertTrue(p.onGround() && p.getY() - g.getY() > 50 && chest, "grate " + (turn + 1) + " leaves one at " + p.position().subtract(g.getCenter()) + ", chest " + chest);
        });
        t.runAtTickTime(500, () -> {
            p.server.getPlayerList().remove(p);
            t.succeed();
        });
    }

    /** Taken out of a chest, the Royal Blueprint opens the greatsword at the forge and brings its metal, once. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "sun_blueprint", timeoutTicks = 400)
    public void theBlueprintIsWorthSomething(GameTestHelper t) {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        String id = NS + "greatsword_blueprint", metal = NS + "embersteel";
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(id));
        t.assertTrue(sword(p) == null, "the forge knows the greatsword before the blueprint");
        // A new player first gets a share of the quests other tests have finished.
        int[] had = {0};
        t.runAtTickTime(60, () -> {
            had[0] = dev.worldkeepers.story.StorySystem.count(p, metal);
            t.assertTrue(sword(p) == null, "the forge knows the greatsword before the blueprint");
            p.getInventory().add(new ItemStack(item));
        });
        t.runAtTickTime(120, () -> {
            var made = sword(p);
            t.assertTrue(made != null && made.lock() == null, "the forge does not offer the greatsword");
            StringBuilder cost = new StringBuilder();
            made.cost().forEach(c -> cost.append(c.need()).append(' ').append(c.item()).append(' '));
            t.assertTrue(cost.toString().equals("2 buried_sun:solar_core 8 buried_sun:embersteel 1 buried_sun:living_flame "), "the text is wrong, the forge asks " + cost);
            int got = dev.worldkeepers.story.StorySystem.count(p, metal) - had[0];
            t.assertTrue(got == 8, got + " embersteel came with it");
            Worldkeepers.LOG.info("GAME TESTS blueprint: in the bag {}, seen by quests {}, embersteel {}", p.getInventory().countItem(item), dev.worldkeepers.story.StorySystem.count(p, id), got);
            // Lost and handed back: the drawing again, the metal not.
            dev.worldkeepers.story.StorySystem.take(p, id, 1);
            Hooks.run(p, List.of("give:" + id));
        });
        t.runAtTickTime(180, () -> {
            t.assertTrue(dev.worldkeepers.story.StorySystem.count(p, id) == 1 && dev.worldkeepers.story.StorySystem.count(p, metal) == had[0] + 8, "a second blueprint pays again");
            p.server.getPlayerList().remove(p);
            t.succeed();
        });
    }

    private static dev.worldkeepers.combat.Forge.Option sword(ServerPlayer p) {
        return dev.worldkeepers.combat.Forge.options(p, Keeper.of(p).tag(), k -> Facts.get(p.server, k)).stream().filter(o -> o.key().equals("w:" + NS + "solheart_greatsword")).findFirst().orElse(null);
    }

    private static BlockPos block(GameTestHelper t, ServerPlayer p, String what, int r) {
        for (BlockPos b : BlockPos.withinManhattan(p.blockPosition(), r, 5, r)) if (p.serverLevel().getBlockState(b).getBlock().getDescriptionId().equals("block.buried_sun." + what)) return b.immutable();
        throw new net.minecraft.gametest.framework.GameTestAssertException("no " + what + " near " + p.blockPosition());
    }

    private static void go(ServerPlayer p, String point, float heat) {
        BlockPos b = WorldSystem.find(p.server, NS + point);
        p.teleportTo(p.serverLevel(), b.getX() + .5, b.getY(), b.getZ() + .5, 0, 0);
        Keeper.of(p).sub("buried_sun").putFloat("heat", heat);
    }

    private static void step(GameTestHelper t, ServerPlayer p, String quest, String want) {
        String is = Facts.questState.apply(p, NS + quest);
        t.assertTrue(is.equals(want), quest + " is at " + is + ", not at " + want);
    }

    /** The Cold Line with the hands a player has: every step in its order, each at the place its marker shows. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "sun_story", timeoutTicks = 1200)
    public void theColdLine(GameTestHelper t) {
        ServerPlayer p = at(t, "lift_engine");
        ServerLevel l = p.serverLevel();
        for (var q : Content.objects(Content.file("buried_sun"), "quests")) for (var s : Content.objects(q, "steps")) {
            String goal = Content.str(s, "goal", ""), pin = goal.startsWith("boss:") ? goal.substring(5) : Content.str(s, "pin", "");
            boolean person = !pin.isEmpty() && Content.get("npcs", pin) != null, zone = pin.equals(NS + "hollow") || pin.equals(NS + "lampwood");
            t.assertTrue(person || zone || pin.isEmpty() && Content.str(s, "id", "").equals("valve") || !pin.isEmpty() && WorldSystem.find(p.server, pin) != null, Content.str(q, "id", "") + " " + Content.str(s, "id", "") + " leads nowhere: " + pin);
        }
        Hooks.run(p, List.of("start:" + NS + "cold_line", "signal:" + NS + "heatglass_given"));
        step(t, p, "cold_line", "step:lift");
        Keeper.of(p).sub("buried_sun").putFloat("heat", 45);
        t.runAtTickTime(60, () -> {
            float heat = Keeper.of(p).sub("buried_sun").getFloat("heat");
            t.assertTrue(heat > 50, "the boiler does not warm anybody who stands at the marker: " + heat);
            use(p, "vent");
            step(t, p, "cold_line", "step:ride|step:down");
            t.assertTrue(Facts.get(p.server, NS + "lift").equals("running"), "the lift stands");
            go(p, "lift_stop", 48);
            BlockPos panel = block(t, p, "lift_down", 4);
            t.assertTrue(panel.closerThan(p.blockPosition(), 4.5), "the marker is not at the panel");
            go(p, "west_furnace", 48);
        });
        t.runAtTickTime(120, () -> {
            step(t, p, "cold_line", "step:stones");
            go(p, "warm_stones", 48);
            Hooks.USES.get(NS + "warm_stone").use(p, l, block(t, p, "warm_stone_full", 3), ItemStack.EMPTY);
            step(t, p, "cold_line", "step:pilot");
            float heat = Keeper.of(p).sub("buried_sun").getFloat("heat");
            t.assertTrue(heat >= 85, "one stone leaves " + heat);
            go(p, "pilot", heat);
            use(p, "vent");
            step(t, p, "cold_line", "step:valve_ore|step:valve_smelt|step:valve");
            t.assertTrue(p.getInventory().countItem(net.minecraft.world.item.Items.IRON_PICKAXE) == 1, "no pickaxe for the ore");
            go(p, "west_seam", 48);
            block(t, p, "embersteel_ore", 6);
            block(t, p, "slag_glass", 6);
            Hooks.run(p, List.of("give:" + NS + "relief_valve"));
            Hooks.signal(p, "craft:" + NS + "relief_valve");
            step(t, p, "cold_line", "step:fit");
            go(p, "west_break", 48);
            Hooks.USES.get(NS + "west_line").use(p, l, block(t, p, "west_line", 5), ItemStack.EMPTY);
            step(t, p, "cold_line", "step:knock");
            Hooks.signal(p, NS + "heard_knock");
            step(t, p, "cold_line", "done");
            step(t, p, "two_leads", "step:pump|step:charts");
            p.server.getPlayerList().remove(p);
            t.succeed();
        });
    }

    /** Somebody slow, with five seconds between two clicks, lights the First Furnace in the order the steps give. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "sun_fires", timeoutTicks = 2400)
    public void threeFiresCanBeLit(GameTestHelper t) {
        ServerPlayer p = at(t, "chamber_3");
        ServerLevel l = p.serverLevel();
        Hooks.run(p, List.of("start:" + NS + "three_fires"));
        Hooks.signal(p, "boss:" + NS + "mother_soot");
        step(t, p, "three_fires", "step:hot|step:steady|step:light");
        String[] order = {"chamber_3", "chamber_3", "chamber_2", "chamber_1"};
        for (int i = 0; i < 4; i++) {
            int k = i;
            t.runAtTickTime(40 + i * 100, () -> {
                go(p, order[k], 88);
                Hooks.USES.get(NS + "chamber").use(p, l, block(t, p, "chamber_gauge", 5), ItemStack.EMPTY);
            });
        }
        t.runAtTickTime(700, () -> {
            step(t, p, "three_fires", "done");
            p.server.getPlayerList().remove(p);
            t.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "sun_words")
    public void everybodyHasAnEncore(GameTestHelper t) {
        Content.objects(Content.file("buried_sun"), "mobs").stream().filter(m -> Content.str(m, "kind", "").matches("boss|miniboss")).forEach(m -> t.assertTrue(Content.objects(m, "encore").size() > 1, Content.str(m, "id", "") + " has nothing new for an encore"));
        t.succeed();
    }

    /** The sign asks for a Vent, so a Vent has to do it, for its normal price. And whoever rides sits on something. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "sun_seats", timeoutTicks = 1200)
    public void aVentStartsTheEngineAndRidersSit(GameTestHelper t) {
        ServerPlayer p = at(t, "engine");
        use(p, "vent");
        float left = Keeper.of(p).sub("buried_sun").getFloat("heat");
        t.assertTrue(left > 45 && left < 55, "one Vent left " + left + " heat of 90");
        t.runAtTickTime(150, () -> {
            t.assertTrue(p.isPassenger(), "a Vent beside the engine cup starts nothing");
            benches(t, p, "Shift Nine");
            quit(p);
            BlockPos b = WorldSystem.find(p.server, NS + "station_stoke");
            p.teleportTo(p.serverLevel(), b.getX() + .5, b.getY(), b.getZ() + .5, 0, 0);
            use(p, "ticket");
        });
        t.runAtTickTime(200, () -> {
            t.assertTrue(p.isPassenger(), "no ride on the Kettle Line");
            benches(t, p, "the Kettle Line");
            quit(p);
            p.server.getPlayerList().remove(p);
            t.succeed();
        });
    }

    private static void quit(ServerPlayer p) {
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.invoker().onPlayDisconnect(p.connection, p.server);
    }

    /** Under every seat a part of the train ends at the height one sits on. */
    @SuppressWarnings("unchecked")
    private static void benches(GameTestHelper t, ServerPlayer p, String what) {
        try {
            Object train = field(field(Class.forName("dev.worldkeepers.worlds.BuriedSunExtra"), null, "TRIPS") instanceof Map<?, ?> m ? m.get(p.getUUID()) : null, "train");
            Vec3 dir = (Vec3) field(train, "dir"), left = (Vec3) field(train, "left");
            for (Vec3 seat : (List<Vec3>) field(train, "chairs")) {
                boolean held = false;
                for (var part : (List<net.minecraft.world.entity.Entity>) field(train, "parts")) {
                    var look = part.saveWithoutId(new net.minecraft.nbt.CompoundTag()).getCompound("transformation");
                    var c = look.getList("translation", 5);
                    var size = look.getList("scale", 5);
                    Vec3 d = seat.subtract(c.getFloat(0), c.getFloat(1), c.getFloat(2));
                    double x = d.dot(left), z = d.dot(dir);
                    held |= x > 0 && x < size.getFloat(0) && z > 0 && z < size.getFloat(2) && Math.abs(d.y - size.getFloat(1)) < .1;
                }
                t.assertTrue(held, "nothing to sit on at " + seat + " on " + what);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Object field(Object of, String name) throws ReflectiveOperationException {
        return field(of.getClass(), of, name);
    }

    private static Object field(Class<?> type, Object of, String name) throws ReflectiveOperationException {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) for (var f : c.getDeclaredFields()) {
            if (!f.getName().equals(name)) continue;
            f.setAccessible(true);
            return f.get(of);
        }
        throw new NoSuchFieldException(name);
    }

    /** Everything that is used and never hit says so to whoever hits it with a weapon. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "sun_words")
    public void whatIsUsedAnswersABlow(GameTestHelper t) {
        for (var b : Content.objects(Content.file("buried_sun"), "blocks")) {
            String id = Content.str(b, "id", "");
            if (Content.str(b, "use", "").isEmpty()) continue;
            t.assertTrue(dev.worldkeepers.combat.CombatSystem.ANSWERS.contains(id), id + " keeps quiet when somebody hits it");
        }
        t.succeed();
    }

    /** A turned mirror no longer has the light, the next one has. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "sun_mirrors")
    public void theLightLeavesATurnedMirror(GameTestHelper t) {
        ServerPlayer p = at(t, "mirror_1");
        dev.worldkeepers.story.Quests.start(p, NS + "just_before_noon");
        for (int i = 1; i <= 4; i++) {
            BlockPos b = WorldSystem.find(p.server, NS + "mirror_" + i);
            p.teleportTo(p.serverLevel(), b.getX() + .5, b.getY(), b.getZ() + .5, 0, 0);
            Hooks.USES.get(NS + "mirror").use(p, p.serverLevel(), b, new ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD));
            t.assertTrue(Facts.get(p.server, NS + "mirror_" + i).equals("turned"), "mirror " + i + " does not turn");
        }
        t.succeedWhen(() -> {
            String now = dev.worldkeepers.story.Quests.state(p, NS + "just_before_noon");
            t.assertTrue(now.equals("step:nan"), "all four are turned and the quest is at " + now);
            p.server.getPlayerList().remove(p);
        });
        var steps = Content.objects(Content.get("quests", NS + "just_before_noon"), "steps");
        for (int i = 1; i <= 4; i++) t.assertTrue(Content.str(steps.get(i - 1), "pin", "").endsWith("mirror_" + i), "step " + i + " points at " + Content.str(steps.get(i - 1), "pin", ""));
    }

    /** The only way down from the four eggs is the shaft with the geyser. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "sun_geyser", timeoutTicks = 400)
    public void aGeyserShaftIsAWayDown(GameTestHelper t) {
        ServerPlayer p = at(t, "temple_court");
        p.hasChangedDimension();
        BlockPos c = WorldSystem.site(p.server, NS + "sunkeepers_temple").center(), found = null;
        for (BlockPos b : BlockPos.betweenClosed(c.offset(34, -4, 34), c.offset(46, 4, 46))) if (p.level().getBlockState(b).getBlock().getDescriptionId().endsWith("geyser")) found = b.immutable();
        t.assertTrue(found != null, "no geyser under the south-east egg of " + c);
        p.teleportTo(p.serverLevel(), found.getX() + 2.5, found.getY() + 1, found.getZ() + .5, 0, 0);
        t.runAtTickTime(80, () -> {
            float before = p.getHealth();
            p.hurt(p.damageSources().fall(), 12);
            t.assertTrue(p.getHealth() == before, "falling down the shaft hurts");
            t.succeed();
            p.server.getPlayerList().remove(p);
        });
    }

    /** The chests in the four eggs lie 55 blocks above the court. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "sun_geyser_up", timeoutTicks = 400)
    public void aGeyserThrowsUpToTheEggs(GameTestHelper t) {
        ServerPlayer p = at(t, "temple_court");
        p.hasChangedDimension();
        BlockPos c = WorldSystem.site(p.server, NS + "sunkeepers_temple").center();
        List<BlockPos> geysers = new ArrayList<>();
        for (BlockPos b : BlockPos.betweenClosed(c.offset(-46, -4, -46), c.offset(46, 4, 46))) if (p.level().getBlockState(b).getBlock().getDescriptionId().endsWith(".geyser")) geysers.add(b.immutable());
        t.assertTrue(geysers.size() == 4, "geysers: " + geysers);
        BlockPos g = geysers.getFirst();
        p.teleportTo(p.serverLevel(), g.getX() + .5, g.getY() + 1, g.getZ() + .5, 0, 0);
        double[] best = {0};
        t.onEachTick(() -> {
            p.setOnGround(true);
            best[0] = Math.max(best[0], p.getDeltaMovement().y);
        });
        t.succeedWhen(() -> {
            double y = 1;
            for (double v = best[0]; v > 0; v = (v - .08) * .98) y += v;
            t.assertTrue(y > 57, "thrown only to " + y);
            p.server.getPlayerList().remove(p);
        });
    }

    /** Under the roof hang houses with a chest. The pipe with the ladder ends on the ground, however high they hang. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "sun_ladder", timeoutTicks = 1200)
    public void aLadderLeadsToTheHangingHouse(GameTestHelper t) {
        ServerPlayer p = at(t, "temple_court");
        p.hasChangedDimension();
        ServerLevel l = p.serverLevel();
        BlockPos hub = WorldSystem.site(p.server, NS + "stoke").center(), pipe = null;
        for (int r = 100; pipe == null && r < 1000; r += 100) pipe = Ladders.near(l, hub, r);
        t.assertTrue(pipe != null, "no hanging house");
        BlockPos top = pipe;
        p.teleportTo(l, top.getX() + .5, top.getY() + 20, top.getZ() + .5, 0, 0);
        p.setGameMode(GameType.SPECTATOR);
        t.succeedWhen(() -> {
            BlockPos b = top.above(5);
            int n = 0;
            while (l.getBlockState(b).getBlock().getDescriptionId().endsWith("riveted_pipe")) {
                boolean ladder = false;
                for (Direction d : Direction.Plane.HORIZONTAL) ladder |= l.getBlockState(b.relative(d)).is(Blocks.LADDER) && l.getBlockState(b.relative(d)).getValue(LadderBlock.FACING) == d;
                BlockPos at = b;
                int k = n;
                BlockState under = l.getBlockState(b.below());
                t.assertTrue(ladder || !under.isAir() && !under.getBlock().getDescriptionId().endsWith("riveted_pipe") || k > 20, "no ladder at " + at);
                n++;
                b = b.below();
            }
            t.assertTrue(n > 20 && !l.getBlockState(b).isAir(), "the pipe ends in the air after " + n + " at " + b);
            Worldkeepers.LOG.info("GAME TESTS hanging house: {} blocks of ladder down to {}", n, l.getBlockState(b));
            p.server.getPlayerList().remove(p);
        });
    }

    /** The first boss is measured with a Rare weapon of this world, so the way there has to hand out one. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "sun_words")
    public void aRareWeaponIsPaidForBeforeTheBehemoth(GameTestHelper t) {
        List<String> gifts = Content.strings(Content.get("quests", NS + "cold_line"), "reward");
        for (var need : Map.of("solar_core", 2, "embersteel", 8, "living_flame", 1).entrySet()) {
            int n = gifts.stream().map(g -> g.replace(NS, "").split("\\*")).filter(g -> g[0].equals(need.getKey())).mapToInt(g -> g.length > 1 ? Integer.parseInt(g[1]) : 1).sum();
            t.assertTrue(n >= need.getValue(), "The Cold Line gives " + n + " " + need.getKey() + ", the forge asks for " + need.getValue());
        }
        t.succeed();
    }

    /** No lamp without a hook, nothing standing on air, no table without legs. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "sun_words")
    public void nothingHangsInTheAir(GameTestHelper t) {
        for (var b : Content.objects(Content.file("buried_sun"), "builds")) {
            String id = Content.str(b, "id", "");
            // Drawn over another build.
            if (id.matches("buried_sun:(stoke|hall|temple|yard|gorge)_.*")) continue;
            try (var in = new java.io.DataInputStream(new java.io.BufferedInputStream(new java.util.zip.GZIPInputStream(Content.build(id))))) {
                var head = JsonParser.parseString(new String(in.readNBytes(in.readInt()), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
                int[] n = new int[3];
                for (int i = 0; i < 3; i++) n[i] = head.getAsJsonArray("size").get(i).getAsInt();
                int ground = head.getAsJsonArray("base").get(1).getAsInt();
                List<String> names = Content.strings(head, "palette");
                byte[] a = in.readAllBytes();
                java.util.function.Function<BlockPos, String> at = q -> {
                    if (q.getX() < 0 || q.getY() < 0 || q.getZ() < 0 || q.getX() >= n[0] || q.getY() >= n[1] || q.getZ() >= n[2]) return "edge";
                    int k = 2 * ((q.getY() * n[2] + q.getZ()) * n[0] + q.getX()), v = (a[k] & 255) | (a[k + 1] & 255) << 8;
                    String name = v == 0 ? q.getY() <= ground ? "ground" : "" : names.get(v - 1).replaceFirst("^.*?:(?=[a-z])", "");
                    return name.equals("air") || name.startsWith("light[") ? "" : name;
                };
                for (BlockPos q : BlockPos.betweenClosed(0, 0, 0, n[0] - 1, n[1] - 1, n[2] - 1)) {
                    String s = at.apply(q);
                    if (s.isEmpty() || s.equals("ground")) continue;
                    if (s.matches("(barrel|decorated_pot).*")) t.assertTrue(!at.apply(q.below()).isEmpty(), id + ": " + s + " on nothing at " + q);
                    else if (s.contains("lantern")) t.assertTrue(BlockPos.betweenClosedStream(q.offset(-1, -1, -1), q.offset(1, 1, 1)).anyMatch(o -> !o.equals(q) && !at.apply(o).isEmpty()), id + ": " + s + " holds on to nothing at " + q);
                    else if (s.startsWith("spruce_slab[type=top")) t.assertTrue(at.apply(q.below()).isEmpty() || net.minecraft.core.Direction.Plane.HORIZONTAL.stream().anyMatch(d -> !at.apply(q.relative(d)).isEmpty() && !at.apply(q.relative(d)).contains("chair")), id + ": a table without legs at " + q);
                }
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }
        t.succeed();
    }
}
