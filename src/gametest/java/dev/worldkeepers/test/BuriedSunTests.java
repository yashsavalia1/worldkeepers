package dev.worldkeepers.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.world.Spread;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.progress.LoggerChunkProgressListener;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.LevelStorageSource;

import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** World 4: the air of its places, the soup, the lantern, the ice door, and what stands in the city. */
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

    private static List<String> marks(String build) {
        for (JsonObject b : Content.objects(Content.file("buried_sun"), "builds")) if (Content.str(b, "id", "").equals(NS + build)) return Content.objects(b, "marks").stream().map(m -> Content.str(m, "k", "")).toList();
        return List.of();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "sun_plan")
    public void everyClickAnswers(GameTestHelper t) {
        List<String> missing = new ArrayList<>();
        for (String section : List.of("blocks", "items")) for (var o : Content.objects(Content.file("buried_sun"), section)) {
            String use = Content.str(o, "use", "");
            if (!use.isEmpty() && !Hooks.USES.containsKey(use)) missing.add(Content.str(o, "id", "") + " wants " + use);
        }
        t.assertTrue(missing.isEmpty(), missing.toString());
        t.succeed();
    }

    /** The plan: everything one needs around the market, an altar in the temple, four chests in the Winter Garden, 14 places to search in every mine. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "sun_plan")
    public void everythingOfThePlanStands(GameTestHelper t) {
        List<String> city = marks("city"), wrong = new ArrayList<>(Stream.of("spawn", "enchanting", "anvil", "waystation", "portal_back", "npc:buried_sun:oda", "npc:buried_sun:ruth", "npc:buried_sun:marn", "npc:buried_sun:tam", "npc:buried_sun:wim")
                .filter(m -> city.stream().noneMatch(c -> c.equals(m) || c.startsWith(m + ":"))).map(m -> "city without " + m).toList());
        if (!marks("temple").contains("altar")) wrong.add("temple without altar");
        if (!marks("mines_headframe").contains("npc:buried_sun:lodd")) wrong.add("nobody at the mines");
        if (marks("winter_garden").stream().filter("chest"::equals).count() != 4) wrong.add("winter garden: " + marks("winter_garden"));
        long search = Content.objects(Content.file("buried_sun"), "builds").stream().filter(b -> b.has("room") && b.getAsJsonObject("room").get("dungeon").getAsString().equals("mines") && b.getAsJsonObject("room").get("always").getAsBoolean())
                .mapToLong(b -> marks(Content.str(b, "id", "").replace(NS, "")).stream().filter("search"::equals).count()).sum();
        if (search != 14) wrong.add(search + " places to search in the mines");
        t.assertTrue(wrong.isEmpty(), wrong.toString());
        t.succeed();
    }

    /** Snow hurts, soup and lantern help, a burning lake hurts. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "sun_air", timeoutTicks = 60000)
    public void theAirOfThePlaces(GameTestHelper t) {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        ServerLevel l = world(p.server);
        BlockPos ice = Spread.nearest(l, "buried_sun/ice_edge", BlockPos.ZERO, s -> true).at(), slag = Spread.nearest(l, "buried_sun/slag_fields", BlockPos.ZERO, s -> true).at();
        p.setGameMode(GameType.SURVIVAL);
        stand(l, p, ice.offset(0, 14, 0));
        after(t, p, 260, () -> {
            float cold = p.getHealth();
            t.assertTrue(cold < p.getMaxHealth(), "the Ice Edge is warm, zone " + WorldSystem.zone(l, p.blockPosition()));
            p.setHealth(p.getMaxHealth());
            p.awardStat(Stats.ITEM_USED.get(StorySystem.stack(NS + "pipe_soup").getItem()));
            after(t, p, 200, () -> {
                t.assertTrue(p.getHealth() >= p.getMaxHealth() && p.getActiveEffects().stream().anyMatch(e -> e.getDuration() > 5000 && e.getEffect().is(net.minecraft.resources.ResourceLocation.parse(NS + "sunwort_soup"))), "the soup does not help: " + p.getHealth() + " " + p.getActiveEffects());
                p.removeAllEffects();
                p.setHealth(p.getMaxHealth());
                StorySystem.give(p, StorySystem.stack(NS + "sun_lantern"));
                after(t, p, 260, () -> {
                    t.assertTrue(p.getHealth() >= p.getMaxHealth(), "one freezes with the lantern");
                    p.getInventory().clearContent();
                    BlockPos at = stand(l, p, slag.offset(0, 14, 0));
                    for (int x = 2; x <= 3; x++) for (int z = -2; z <= 2; z++) l.setBlockAndUpdate(at.offset(x, -1, z), Blocks.LAVA.defaultBlockState());
                    p.setHealth(p.getMaxHealth());
                    after(t, p, 200, () -> {
                        t.assertTrue(p.getHealth() < p.getMaxHealth(), "a lake of slag is cool, zone " + WorldSystem.zone(l, p.blockPosition()));
                        t.succeed();
                    });
                });
            });
        });
    }

    /** The little fall of water turns the pump in the city workshop, and both spots are empty. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "sun_pipes", timeoutTicks = 60000)
    public void thePumpOfTheCityTurns(GameTestHelper t) {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        ServerLevel l = world(p.server);
        BlockPos drain = WorldSystem.find(p.server, NS + "spot_drain"), spout = WorldSystem.find(p.server, NS + "spot_spout");
        l.getChunk(drain);
        BlockPos gap = WorldSystem.find(p.server, NS + "fit_mechanical_pump");
        t.assertTrue(l.getBlockState(gap).isAir(), "a pump stands there already");
        l.setBlockAndUpdate(gap, BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("create:mechanical_pump")).defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING, net.minecraft.core.Direction.EAST));
        WorldSystem.placed(l, gap);
        p.teleportTo(l, drain.getX() + .5, drain.getY(), drain.getZ() + 3.5, 180, 0);
        after(t, p, 200, () -> {
            t.assertTrue(l.getBlockState(drain).isAir() && l.getBlockState(spout).isAir(), "the spots are not empty: " + l.getBlockState(drain) + " " + l.getBlockState(spout));
            for (BlockPos b : BlockPos.betweenClosed(drain.offset(-5, -1, -5), drain.offset(5, 2, 5))) {
                if (!BuiltInRegistries.BLOCK.getKey(l.getBlockState(b).getBlock()).toString().equals("create:mechanical_pump")) continue;
                try {
                    var be = l.getBlockEntity(b);
                    float speed = (float) be.getClass().getMethod("getSpeed").invoke(be);
                    t.assertTrue(speed != 0, "the pump stands still");
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
                t.succeed();
                return;
            }
            t.fail("no pump beside the drain");
        });
    }

    /** Counts the ticks the player has lived: a test server runs far ahead of the land that is still being made. */
    private static void after(GameTestHelper t, ServerPlayer p, int ticks, Runnable then) {
        until(t, p, p.tickCount + ticks, then);
    }

    private static void until(GameTestHelper t, ServerPlayer p, int tick, Runnable then) {
        t.runAfterDelay(1, () -> {
            if (p.tickCount < tick) until(t, p, tick, then);
            else then.run();
        });
    }

    /** On a little stage of stone, away from everything. */
    private static BlockPos stand(ServerLevel l, ServerPlayer p, BlockPos at) {
        l.getChunk(at);
        for (BlockPos b : BlockPos.betweenClosed(at.offset(-4, -1, -4), at.offset(4, -1, 4))) l.setBlockAndUpdate(b.immutable(), Blocks.STONE.defaultBlockState());
        for (BlockPos b : BlockPos.betweenClosed(at.offset(-4, 0, -4), at.offset(4, 3, 4))) l.setBlockAndUpdate(b.immutable(), Blocks.AIR.defaultBlockState());
        p.teleportTo(l, at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        // The answer of a real client. Until it comes nothing can hurt somebody who has just changed worlds.
        p.hasChangedDimension();
        // Without a client nobody tells the land that they have moved, and time stands still around them.
        l.getChunkSource().move(p);
        return at;
    }

    /** The King's Stair is shut until somebody clicks the lantern before the ice, and the king stands still for a moment. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "sun_ice", timeoutTicks = 2400)
    public void theLanternMeltsTheIceDoor(GameTestHelper t) {
        ServerLevel l = t.getLevel();
        var ice = BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse(NS + "ice_door"));
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        BlockPos at = t.absolutePos(new BlockPos(3, 2, 3));
        for (int x = -1; x <= 1; x++) for (int y = 0; y < 3; y++) l.setBlockAndUpdate(at.offset(x, y, 4), ice.defaultBlockState());
        p.teleportTo(l, at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        Hooks.USES.get(NS + "ice_door").use(p, l, at.offset(0, 1, 4), ItemStack.EMPTY);
        t.assertTrue(l.getBlockState(at.offset(0, 1, 4)).is(ice), "it melts without the lantern");
        StorySystem.give(p, StorySystem.stack(NS + "sun_lantern"));
        WkMob king = MobSystem.spawn(l, NS + "king_upstairs", at.offset(2, 0, 0));
        king.begin(p);
        p.setInvulnerable(true);
        // Nobody can do anything to a boss while he says his first words.
        t.runAfterDelay(100, () -> {
            king.teleportTo(p.getX() + 2, p.getY(), p.getZ());
            Hooks.USES.get(NS + "ice_door").use(p, l, at.offset(0, 1, 4), ItemStack.EMPTY);
            for (int x = -1; x <= 1; x++) for (int y = 0; y < 3; y++) t.assertTrue(l.getBlockState(at.offset(x, y, 4)).isAir(), "ice is left");
            t.assertTrue(king.state() == WkMob.State.STUN, "the king does not stop, he is " + king.state());
            king.discard();
            t.succeed();
        });
    }
}
