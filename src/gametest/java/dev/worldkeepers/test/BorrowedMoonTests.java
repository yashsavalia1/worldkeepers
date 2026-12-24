package dev.worldkeepers.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.progress.LoggerChunkProgressListener;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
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

/** World 8: light and heavy, the stones that lift, the anchors of the whale, and what the plan wants in the buildings. */
public final class BorrowedMoonTests implements FabricGameTest {
    private static final String NS = "borrowed_moon:";

    /** The game's test server only knows the three old dimensions. This adds ours. */
    private static ServerLevel world(MinecraftServer s) {
        ServerLevel known = Worldkeepers.level(s, "borrowed_moon");
        if (known != null) return known;
        try (var in = s.getResourceManager().open(Worldkeepers.dimension("borrowed_moon").location().withPath("dimension/world.json"))) {
            LevelStem stem = LevelStem.CODEC.parse(s.registryAccess().createSerializationContext(JsonOps.INSTANCE), JsonParser.parseReader(new InputStreamReader(in))).getOrThrow();
            ServerLevel old = s.overworld(), l = new ServerLevel(s, Util.backgroundExecutor(), (LevelStorageSource.LevelStorageAccess) field(s, "storageSource"), new DerivedLevelData(s.getWorldData(), s.getWorldData().overworldData()), Worldkeepers.dimension("borrowed_moon"), stem, LoggerChunkProgressListener.createFromGameruleRadius(0), false, 1851, List.of(), false, old.getRandomSequences());
            @SuppressWarnings("unchecked") var levels = (Map<ResourceKey<Level>, ServerLevel>) field(s, "levels");
            levels.put(l.dimension(), l);
            ServerWorldEvents.LOAD.invoker().onWorldLoad(s, l);
            var forget = Class.forName("dev.worldkeepers.world.Travel").getDeclaredMethod("forget");
            forget.setAccessible(true);
            forget.invoke(null);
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

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(NS + id));
    }

    private static List<String> marks(String build) {
        for (JsonObject b : Content.objects(Content.file("borrowed_moon"), "builds")) if (Content.str(b, "id", "").equals(NS + build)) return Content.objects(b, "marks").stream().map(m -> Content.str(m, "k", "")).toList();
        return List.of();
    }

    private static long count(String build, String mark) {
        return marks(build).stream().filter(mark::equals).count();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "moon_plan")
    public void everyClickAnswers(GameTestHelper t) {
        List<String> missing = new ArrayList<>();
        for (String section : List.of("blocks", "items")) for (var o : Content.objects(Content.file("borrowed_moon"), section)) {
            String use = Content.str(o, "use", "");
            if (!use.isEmpty() && !Hooks.USES.containsKey(use)) missing.add(Content.str(o, "id", "") + " wants " + use);
        }
        t.assertTrue(missing.isEmpty(), missing.toString());
        t.succeed();
    }

    /** Everything one needs in the town, the altar in the office, twelve loose plates, one hidden weapon. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "moon_plan")
    public void everythingOfThePlanStands(GameTestHelper t) {
        List<String> town = marks("town"), wrong = new ArrayList<>(Stream.of("spawn", "enchanting", "anvil", "waystation", "portal_back", "find:pims_roof", "npc:borrowed_moon:pim", "npc:borrowed_moon:corr", "npc:borrowed_moon:joss")
                .filter(m -> town.stream().noneMatch(c -> c.equals(m) || c.startsWith(m + ":"))).map(m -> "town without " + m).toList());
        if (count("tall_office", "altar") != 1 || count("tall_office", "npc:borrowed_moon:ines") != 1) wrong.add("office: " + marks("tall_office"));
        if (count("standing_sea_home", "npc:borrowed_moon:ster") != 1) wrong.add("nobody at the sea");
        if (count("ship_graveyard", "search") != 12) wrong.add(count("ship_graveyard", "search") + " loose plates");
        if (count("crack", "extra:borrowed_moon:pocket_moon") != 1) wrong.add("no weapon in the Crack");
        t.assertTrue(wrong.isEmpty(), wrong.toString());
        t.succeed();
    }

    /** Light, heavy, sprung, and what a Lift Stone does to each. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "moon_weight", timeoutTicks = 60000)
    public void lightAndHeavy(GameTestHelper t) {
        dev.worldkeepers.story.Play.nothingFinished(t.getLevel().getServer());
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        ServerLevel l = world(p.server);
        p.setGameMode(GameType.SURVIVAL);
        BlockPos at = new BlockPos(900, 180, 900);
        l.getChunk(at);
        for (BlockPos b : BlockPos.betweenClosed(at.offset(-3, -1, -3), at.offset(3, -1, 3))) l.setBlockAndUpdate(b.immutable(), block("lift_stone").defaultBlockState());
        p.teleportTo(l, at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        after(t, p, 20, () -> {
            double light = p.getAttributeValue(Attributes.JUMP_STRENGTH), slow = p.getAttributeValue(Attributes.GRAVITY);
            t.assertTrue(light > .49 && slow < .03, "not light: jump " + light + " gravity " + slow);
            t.assertTrue(p.hasEffect(MobEffects.LEVITATION), "a Lift Stone does not lift");
            StorySystem.give(p, StorySystem.stack(NS + "weighted_boots"));
            Hooks.USES.get(NS + "boots").use(p, l, null, StorySystem.stack(NS + "weighted_boots"));
            p.removeAllEffects();
            p.teleportTo(l, at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
            after(t, p, 20, () -> {
                double heavy = p.getAttributeValue(Attributes.JUMP_STRENGTH);
                t.assertTrue(Math.abs(heavy - .42) < .01 && p.getAttributeValue(Attributes.GRAVITY) > .07, "not heavy: jump " + heavy);
                t.assertTrue(!p.hasEffect(MobEffects.LEVITATION), "a Lift Stone lifts somebody heavy");
                p.getInventory().clearContent();
                p.getInventory().setItem(0, StorySystem.stack(NS + "moon_springs"));
                Hooks.USES.get(NS + "springs").use(p, l, null, p.getInventory().getItem(0));
                p.awardStat(Stats.ITEM_USED.get(StorySystem.stack(NS + "carp_pie").getItem()));
                after(t, p, 20, () -> {
                    double high = p.getAttributeValue(Attributes.JUMP_STRENGTH);
                    t.assertTrue(high > .83, "the springs do not spring: " + high);
                    t.assertTrue(p.getActiveEffects().stream().anyMatch(e -> e.getDuration() > 5000), "the pie does nothing: " + p.getActiveEffects());
                    Keeper.of(p).sub("moon").putBoolean("heavy", false);
                    t.succeed();
                });
            });
        });
    }

    /** The little water wheel beside the forge has to turn the mixer fast enough: 32 turns a minute. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "moon_mixer", timeoutTicks = 60000)
    public void theMixerTurns(GameTestHelper t) {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        ServerLevel l = world(p.server);
        BlockPos mixer = WorldSystem.site(p.server, NS + "town").center().offset(30, 4, -10);
        p.setInvulnerable(true);
        p.teleportTo(l, mixer.getX() - 5, mixer.getY() + 8, mixer.getZ(), 0, 0);
        after(t, p, 300, () -> {
            String block = BuiltInRegistries.BLOCK.getKey(l.getBlockState(mixer).getBlock()).toString();
            var be = l.getBlockEntity(mixer);
            float speed = be == null ? 0 : be.saveWithoutMetadata(l.registryAccess()).getFloat("Speed");
            t.assertTrue(block.equals("create:mechanical_mixer") && Math.abs(speed) >= 32, block + " turns " + speed);
            t.succeed();
        });
    }

    /** She only lets go of an anchor while she hangs and somebody jumps, and the fourth one ends it. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "moon_whale", timeoutTicks = 2400)
    public void fourAnchors(GameTestHelper t) {
        ServerLevel l = t.getLevel();
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        BlockPos at = t.absolutePos(new BlockPos(3, 2, 3));
        p.teleportTo(l, at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        WkMob whale = MobSystem.spawn(l, NS + "fathom", at);
        t.assertTrue(whale != null, "no whale");
        p.setOnGround(false);
        UseEntityCallback.EVENT.invoker().interact(p, l, InteractionHand.MAIN_HAND, whale, null);
        t.assertTrue(whale.getHealth() >= whale.getMaxHealth(), "an anchor came out while she swims");
        var breach = Hooks.ATTACKS.get(NS + "breach");
        p.setInvulnerable(true);
        whale.begin(p);
        // A boss that has just woken up cannot be hurt for a moment.
        after(t, p, 100, () -> {
            for (int n = 1; n <= 4; n++) {
                t.assertTrue(whale.isAlive(), "she is gone after " + (n - 1) + " anchors");
                p.teleportTo(l, whale.getX(), whale.getY(), whale.getZ(), 0, 0);
                for (int k = 0; k <= 24; k++) breach.tick(whale, p, new JsonObject(), k);
                p.setOnGround(true);
                UseEntityCallback.EVENT.invoker().interact(p, l, InteractionHand.MAIN_HAND, whale, null);
                float before = whale.getHealth();
                p.setOnGround(false);
                whale.invulnerableTime = 0;
                UseEntityCallback.EVENT.invoker().interact(p, l, InteractionHand.MAIN_HAND, whale, null);
                t.assertTrue(n > 1 || whale.getHealth() < before, "the first anchor does not hurt her");
            }
            t.assertTrue(whale.getHealth() <= 0 || !whale.isAlive() || whale.isRemoved(), "four anchors are out and she still fights: " + whale.getHealth());
            whale.discard();
            t.succeed();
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
}
