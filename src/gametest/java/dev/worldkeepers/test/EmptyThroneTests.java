package dev.worldkeepers.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.Helper;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.mob.Dummy;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.world.Spread;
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
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.LevelStorageSource;

import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** World 11: what stands at the Palace Gate, cold, doors and sleep in the three courts, the Helper Bell, the rulers and the Chalk King. */
public final class EmptyThroneTests implements FabricGameTest {
    private static final String NS = "empty_throne:";

    private static String block(ServerLevel l, BlockPos at) {
        return BuiltInRegistries.BLOCK.getKey(l.getBlockState(at).getBlock()).getPath();
    }

    private static final Map<ResourceKey<Level>, ServerLevel> LEFT = new java.util.HashMap<>();

    /** The game-test server only has the three vanilla dimensions. This opens a real one of ours, with its plan and its terrain. */
    @SuppressWarnings("unchecked")
    public static ServerLevel open(MinecraftServer s, String ns) {
        ServerLevel there = Worldkeepers.level(s, ns);
        if (there != null) return there;
        // Two that are open write into the same files. Not closed any earlier: a block change that still waits for its turn would then wait for ever.
        try {
            ServerLevel old = LEFT.remove(Worldkeepers.dimension(ns));
            if (old != null) {
                int[] n = {0};
                s.managedBlock(() -> ++n[0] > 500 && s.getPendingTasksCount() == 0 || n[0] > 1000000);
                old.close();
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        try (var in = EmptyThroneTests.class.getResourceAsStream("/data/" + ns + "/dimension/world.json")) {
            var json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            LevelStem stem = LevelStem.CODEC.parse(s.registryAccess().createSerializationContext(JsonOps.INSTANCE), json).getOrThrow();
            ServerLevel l = new ServerLevel(s, Util.backgroundExecutor(), (LevelStorageSource.LevelStorageAccess) field(MinecraftServer.class, "storageSource").get(s), new DerivedLevelData(s.getWorldData(), s.getWorldData().overworldData()),
                    Worldkeepers.dimension(ns), stem, LoggerChunkProgressListener.create(0), false, 0, List.of(), false, null);
            ((Map<ResourceKey<Level>, ServerLevel>) field(MinecraftServer.class, "levels").get(s)).put(l.dimension(), l);
            ServerWorldEvents.LOAD.invoker().onWorldLoad(s, l);
            field(Class.forName("dev.worldkeepers.world.Travel"), "index").set(null, Map.of());
            return l;
        } catch (IOException | ReflectiveOperationException e) {
            throw new IllegalStateException("cannot open " + ns, e);
        }
    }

    /** Takes it out again, so that the tests after this one find the server as they expect it. */
    public static void close(ServerLevel l) {
        try {
            for (ServerPlayer p : List.copyOf(l.players())) l.getServer().getPlayerList().remove(p);
            ((Map<?, ?>) field(MinecraftServer.class, "levels").get(l.getServer())).remove(l.dimension());
            ((Map<?, ?>) field(Class.forName("dev.worldkeepers.world.Plan"), "LIVE").get(null)).remove(l.dimension());
            field(Class.forName("dev.worldkeepers.world.Travel"), "index").set(null, Map.of());
            LEFT.put(l.dimension(), l);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Field field(Class<?> c, String name) throws ReflectiveOperationException {
        Field f = c.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }

    private static List<String> marks(String build) {
        for (JsonObject b : Content.objects(Content.file("empty_throne"), "builds")) if (Content.str(b, "id", "").equals(NS + build)) return Content.objects(b, "marks").stream().map(m -> Content.str(m, "k", "")).toList();
        return List.of();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "throne_plan")
    public void everyClickAnswers(GameTestHelper t) {
        List<String> missing = new ArrayList<>();
        for (String section : List.of("blocks", "items")) for (var o : Content.objects(Content.file("empty_throne"), section)) {
            String use = Content.str(o, "use", "");
            if (!use.isEmpty() && !Hooks.USES.containsKey(use)) missing.add(Content.str(o, "id", "") + " wants " + use);
        }
        String all = Content.file("empty_throne").toString();
        for (var m = java.util.regex.Pattern.compile("\"hook\": ?\"([^\"]+)\"").matcher(all); m.find(); ) if (!Hooks.ATTACKS.containsKey(m.group(1))) missing.add("no attack " + m.group(1));
        t.assertTrue(missing.isEmpty(), missing.toString());
        t.succeed();
    }

    /** The plan: everything one needs at the gate, 12 handles in the Coach House, 10 costumes in the theatre, the altar on the throne. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "throne_plan")
    public void everythingOfThePlanStands(GameTestHelper t) {
        List<String> gate = marks("gatehouse"), wrong = new ArrayList<>(Stream.of("spawn", "enchanting", "anvil", "waystation", "npc:worldkeepers:lucky", "portal_back", "npc:empty_throne:bess", "npc:empty_throne:marta", "npc:empty_throne:guest_tolly")
                .filter(m -> gate.stream().noneMatch(c -> c.startsWith(m))).map(m -> "gate without " + m).toList());
        for (String m : List.of("altar", "boss:empty_throne:first_draft", "npc:empty_throne:nora", "npc:empty_throne:phyllis")) if (!marks("chair_hall").contains(m)) wrong.add("throne without " + m);
        for (String m : List.of("npc:empty_throne:basil", "find:pond")) if (!marks("garden").contains(m)) wrong.add("garden without " + m + ": " + marks("garden"));
        for (var e : Map.of("coach_house", 12, "puppet_theatre", 10).entrySet()) {
            List<String> m = marks(e.getKey());
            if (m.stream().filter("search"::equals).count() != e.getValue() || !m.contains("miniboss") || !m.contains("waystation") || !m.contains("chest")) wrong.add(e.getKey() + ": " + m);
        }
        t.assertTrue(wrong.isEmpty(), wrong.toString());
        t.succeed();
    }

    private static Spread.Spot court(ServerLevel l, String place) {
        return Spread.nearest(l, "empty_throne/" + place, BlockPos.ZERO, s -> true);
    }

    /** All its chunks, for real. */
    private static void load(ServerLevel l, BoundingBox b, boolean on) {
        for (int x = b.minX() >> 4; x <= b.maxX() >> 4; x++) for (int z = b.minZ() >> 4; z <= b.maxZ() >> 4; z++) {
            l.setChunkForced(x, z, on);
            if (on) l.getChunk(x, z);
        }
    }

    /** Peaceful, awake, out of reach of the miniboss: into the first room of its kind that has such a block, two steps beside it or as far away as it goes. */
    private static BlockPos find(ServerLevel l, Spread.Spot s, String block, boolean near) {
        for (Spread.Room r : s.rooms()) {
            if (r.kind().equals("miniboss") || r.kind().equals("entrance")) continue;
            BoundingBox b = r.inside();
            for (BlockPos q : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.minY(), b.maxZ())) {
                boolean free = l.getBlockState(q).isAir() && l.getBlockState(q.above()).isAir() && l.getBlockState(q.below()).isSolidRender(l, q.below());
                if (free && BlockPos.betweenClosedStream(q.offset(-6, 0, -6), q.offset(6, 3, 6)).anyMatch(x -> block(l, x).equals(block)) == near) return q.immutable();
            }
        }
        return null;
    }

    private static void put(ServerLevel l, ServerPlayer p, BlockPos at) {
        l.getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(80)).forEach(Entity::discard);
        p.setGameMode(GameType.SURVIVAL);
        p.setHealth(p.getMaxHealth());
        p.teleportTo(l, at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        // No client is there to say that it has arrived, and until then nothing hurts.
        p.hasChangedDimension();
    }

    /** The cold hurts, a lit fire and the Palace Soup help. In the Court of Roads lamps burn over real doors only, in the Court of Night one falls asleep in the dark. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "throne_courts", timeoutTicks = 6000)
    public void theThreeCourts(GameTestHelper t) {
        ServerLevel l = open(t.getLevel().getServer(), "empty_throne");
        ServerPlayer p = Dummy.join(l, "cold");
        Spread.Spot sky = court(l, "court_sky"), roads = court(l, "court_roads"), night = court(l, "court_night");
        for (Spread.Spot s : List.of(sky, roads, night)) load(l, s.box(), true);
        Hooks.Rule rule = Hooks.RULES.get("empty_throne");
        BlockPos fire = find(l, sky, "cold_fire", true);
        t.assertTrue(fire != null, "no fireplace in the Court of Sky");
        put(l, p, fire);
        // Nothing hurts a new player for three seconds.
        for (int i = 0; i < 70; i++) p.tick();
        t.runAfterDelay(20, () -> {
            put(l, p, fire);
            for (int i = 0; i < 26; i++) {
                p.tickCount += 20;
                p.invulnerableTime = 0;
                rule.second(p);
            }
            t.assertTrue(p.getHealth() < p.getMaxHealth(), "the Court of Sky is warm at " + fire + ", fire beside it: " + BlockPos.betweenClosedStream(fire.offset(-5, -2, -5), fire.offset(5, 2, 5)).anyMatch(x -> block(l, x).equals("lit_fire")) + ", in " + (Spread.at(l, p.blockPosition()) == null ? "nothing" : Spread.at(l, p.blockPosition()).place()));
            BlockPos cold = BlockPos.betweenClosedStream(fire.offset(-6, 0, -6), fire.offset(6, 3, 6)).filter(x -> block(l, x).equals("cold_fire")).findFirst().orElseThrow().immutable();
            Hooks.USES.get(NS + "light_fire").use(p, l, cold, ItemStack.EMPTY);
            t.assertTrue(block(l, cold).equals("lit_fire"), "the fire does not burn");
            p.teleportTo(cold.getX() + .5, cold.getY() + 1, cold.getZ() + .5);
            p.setHealth(p.getMaxHealth());
            for (int i = 0; i < 40; i++) {
                p.tickCount += 20;
                p.invulnerableTime = 0;
                rule.second(p);
            }
            t.assertTrue(p.getHealth() >= p.getMaxHealth(), "one freezes beside the fire");
            p.awardStat(Stats.ITEM_USED.get(StorySystem.stack(NS + "dock_soup").getItem()));
            rule.second(p);
            t.assertTrue(p.getActiveEffects().stream().anyMatch(e -> e.getDuration() > 11000), "the soup does nothing: " + p.getActiveEffects());
            p.removeAllEffects();
            // doors
            put(l, p, roads.rooms().getFirst().inside().getCenter().atY(roads.rooms().getFirst().inside().minY()));
            rule.second(p);
            int lit = 0, out = 0;
            for (Spread.Room r : roads.rooms()) {
                BoundingBox b = r.box();
                for (int x = b.minX() + 7; x < b.maxX(); x += 15) for (int z : new int[]{b.minZ(), b.maxZ()}) {
                    BlockPos lamp = new BlockPos(x, b.minY() + 4, z);
                    boolean open = l.getBlockState(lamp.below(2)).getCollisionShape(l, lamp.below(2)).isEmpty();
                    if (block(l, lamp).equals("hall_light")) lit++;
                    if (block(l, lamp).equals("hall_light_out")) out++;
                    t.assertTrue(!open || !block(l, lamp).equals("hall_light_out"), "no light over the open door at " + lamp);
                }
            }
            t.assertTrue(lit > 3 && out > 3, lit + " lamps burn and " + out + " do not");
            // sleep
            BlockPos dark = null;
            for (Spread.Room r : night.rooms()) if (dark == null && !r.kind().equals("miniboss")) for (BlockPos q : BlockPos.betweenClosed(r.inside().minX(), r.inside().minY(), r.inside().minZ(), r.inside().maxX(), r.inside().minY(), r.inside().maxZ()))
                if (l.getBlockState(q).isAir() && l.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, q) < 5) {
                    dark = q.immutable();
                    break;
                }
            t.assertTrue(dark != null, "nowhere is it dark in the Court of Night");
            put(l, p, dark);
            for (int i = 0; i < 8; i++) rule.second(p);
            t.assertTrue(p.hasEffect(MobEffects.BLINDNESS), "nobody falls asleep in the dark");
            for (Spread.Spot s : List.of(sky, roads, night)) load(l, s.box(), false);
            close(l);
            t.succeed();
        });
    }

    /** All six rulers in their own halls: both wake up, and thirty seconds of their attacks break nothing. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "throne_rulers", timeoutTicks = 6000)
    public void theRulersFight(GameTestHelper t) {
        ServerLevel l = open(t.getLevel().getServer(), "empty_throne");
        l.getChunkSource().setViewDistance(5);
        l.getChunkSource().setSimulationDistance(5);
        ServerPlayer p = Dummy.join(l, "guest");
        List<String> courts = List.of("court_sky", "court_roads", "court_night");
        int[] at = {0, 0, 0};
        BoundingBox[] box = {null};
        t.onEachTick(() -> {
            if (at[0] >= courts.size()) return;
            if (box[0] == null) {
                Spread.Spot s = court(l, courts.get(at[0]));
                load(l, box[0] = s.box(), true);
                BlockPos b = s.marks().stream().filter(m -> m.key().equals("miniboss")).findFirst().orElseThrow().at();
                p.teleportTo(l, b.getX() + 4.5, b.getY(), b.getZ() + 2.5, 0, 0);
            }
            p.setHealth(p.getMaxHealth());
            l.getChunkSource().move(p);
            List<WkMob> two = l.getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(50, 14, 50), m -> m.contentId().contains("ruler_") && m.state() != WkMob.State.SLEEP);
            if (two.size() == 2) at[2]++;
            t.assertTrue(WkMob.BROKEN.stream().noneMatch(b -> b.startsWith(NS)), "broken: " + WkMob.BROKEN);
            t.assertTrue(++at[1] < 1900, courts.get(at[0]) + ": " + two.size() + " rulers are awake");
            if (at[2] < 600) return;
            two.forEach(Entity::discard);
            load(l, box[0], false);
            box[0] = null;
            at[1] = at[2] = 0;
            if (++at[0] < courts.size()) return;
            close(l);
            t.succeed();
        });
    }

    /** The bell brings the last beaten miniboss, for twenty seconds, and rests a minute. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "throne_bell")
    public void theHelperBell(GameTestHelper t) {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        BlockPos at = t.absolutePos(new BlockPos(3, 2, 3));
        p.teleportTo(at.getX() + .5, at.getY(), at.getZ() + .5);
        Hooks.signal(p, "won:empty_throne/court_sky");
        for (int i = 0; i < 2; i++) Hooks.USES.get(NS + "helper_bell").use(p, p.serverLevel(), null, StorySystem.stack(NS + "helper_bell"));
        List<Helper> h = p.serverLevel().getEntitiesOfClass(Helper.class, p.getBoundingBox().inflate(12));
        t.assertTrue(h.size() == 1 && h.getFirst().look().equals("mob:" + NS + "ruler_hanne") && h.getFirst().life == 400, "helpers: " + h.stream().map(Helper::look).toList());
        h.forEach(Entity::discard);
        t.succeed();
    }

    /** He draws two old bosses. While one stands nothing hurts him, then he draws again. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "throne_king", timeoutTicks = 2400)
    public void theChalkKingDraws(GameTestHelper t) {
        ServerLevel l = t.getLevel();
        ServerPlayer p = Dummy.join(l, "guest");
        l.getChunkSource().setViewDistance(5);
        l.getChunkSource().setSimulationDistance(5);
        BlockPos at = t.absolutePos(new BlockPos(3, 2, 3));
        for (BlockPos b : BlockPos.betweenClosed(at.offset(-20, -1, -14), at.offset(20, 8, 20))) l.setBlock(b, (b.getY() < at.getY() ? net.minecraft.world.level.block.Blocks.STONE : net.minecraft.world.level.block.Blocks.AIR).defaultBlockState(), 2);
        p.teleportTo(at.getX() + .5, at.getY(), at.getZ() + 6.5);
        WkMob king = MobSystem.spawn(l, NS + "first_draft", at);
        king.home(at);
        king.begin(p);
        List<String> drawn = new ArrayList<>();
        int[] round = {0};
        boolean[] over = {false};
        t.onEachTick(() -> {
            if (over[0]) return;
            p.setHealth(p.getMaxHealth());
            l.getChunkSource().move(p);
            List<WkMob> copies = l.getEntitiesOfClass(WkMob.class, king.getBoundingBox().inflate(60), m -> m.guest && m.isAlive());
            if (copies.isEmpty()) return;
            over[0] = round[0] == 1;
            t.assertTrue(copies.size() == 2, copies.size() + " copies");
            copies.forEach(c -> drawn.add(c.contentId()));
            t.assertTrue(king.isInvulnerable(), "the king can be hurt beside " + drawn);
            float before = king.getHealth();
            king.hurt(p.damageSources().playerAttack(p), 50);
            t.assertTrue(king.getHealth() == before, "a blow counts");
            copies.forEach(Entity::discard);
            round[0]++;
            if (!over[0]) return;
            t.assertTrue(drawn.stream().distinct().count() == 4, "twice the same: " + drawn);
            t.assertTrue(WkMob.BROKEN.isEmpty(), "broken: " + WkMob.BROKEN);
            king.discard();
            p.server.getPlayerList().remove(p);
            t.succeed();
        });
    }
}
