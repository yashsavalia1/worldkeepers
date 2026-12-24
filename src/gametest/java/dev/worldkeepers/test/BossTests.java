package dev.worldkeepers.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.boss.Bosses;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.mob.Dummy;
import dev.worldkeepers.mob.MobDef;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.io.InputStreamReader;
import java.util.*;
import java.util.concurrent.locks.LockSupport;

/** The bosses of the plan: the table, the altar, the room of a dungeon. */
public final class BossTests implements FabricGameTest {
    private static final String GIANT = "firstmark:lost_mile", CHIEF = "firstmark:bandit_chief";

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    private static int has(ServerPlayer p, String id) {
        return p.getInventory().countItem(item(id));
    }

    private static ServerPlayer player(GameTestHelper t, BlockPos at) {
        ServerPlayer p = Dummy.join(t.getLevel(), "boss" + t.getLevel().random.nextInt(100000));
        go(p, t.absolutePos(at));
        return p;
    }

    private static void go(ServerPlayer p, BlockPos at) {
        p.teleportTo(at.getX() + .5, at.getY(), at.getZ() + .5);
    }

    /** The test server's view distance is 0: only the chunk of a player ticks. */
    private static void ready(GameTestHelper t, ServerPlayer p, Runnable act) {
        var chunks = t.getLevel().getChunkSource();
        chunks.setViewDistance(5);
        chunks.setSimulationDistance(5);
        t.onEachTick(() -> {
            if (!p.isRemoved() && !p.hasDisconnected()) chunks.move(p);
        });
        t.startSequence().thenWaitUntil(() -> {
            LockSupport.parkNanos(10_000_000);
            t.assertTrue(BlockPos.betweenClosedStream(p.blockPosition().offset(-24, 0, -24), p.blockPosition().offset(24, 0, 24)).allMatch(t.getLevel()::isPositionEntityTicking), "still loading");
        }).thenExecute(act);
    }

    private static void end(GameTestHelper t, ServerPlayer... all) {
        t.getLevel().getEntitiesOfClass(WkMob.class, all[0].getBoundingBox().inflate(80)).forEach(e -> e.discard());
        for (ServerPlayer p : all) p.server.getPlayerList().remove(p);
        var chunks = t.getLevel().getChunkSource();
        chunks.setViewDistance(t.getLevel().getServer().getPlayerList().getViewDistance());
        chunks.setSimulationDistance(t.getLevel().getServer().getPlayerList().getSimulationDistance());
        t.succeed();
    }

    /** How many of an item the table for EMI names, see tools/boss_drops.py. */
    private static int shown(String mob, String item) {
        try (var in = BossTests.class.getResourceAsStream("/data/" + mob.replace(":", "/loot_table/entities/") + ".json")) {
            if (in == null) return -1;
            for (JsonObject pool : Content.objects(JsonParser.parseReader(new InputStreamReader(in)).getAsJsonObject(), "pools")) for (JsonObject e : Content.objects(pool, "entries")) if (Content.str(e, "name", "").equals(item)) {
                for (JsonObject f : Content.objects(e, "functions")) if (f.has("count")) return f.get("count").isJsonObject() ? Content.integer(Content.obj(f, "count"), "min", 1) : f.get("count").getAsInt();
                return 1;
            }
            return 0;
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Everybody in the plan is played by a creature, has the plan's name and tip, and every drop is an item of the game. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void everyBossOfThePlan(GameTestHelper t) {
        List<String> bad = new ArrayList<>();
        int last = 0, all = 0;
        for (String ns : Design.section("worlds").keySet()) for (JsonObject place : Content.objects(Design.world(ns), "places")) {
            if (Content.str(place, "boss", "").isEmpty()) continue;
            all++;
            String id = Content.str(place, "id", "");
            Bosses.Boss b = Bosses.of(ns + "/" + id);
            if (b == null || b.mobs().isEmpty()) {
                bad.add(ns + "/" + id + ": nobody plays it");
                continue;
            }
            for (String m : b.mobs()) {
                MobDef d = MobDef.of(m);
                if (!d.boss() || !d.name.equals(b.name(m)) || !Content.str(d.json, "tip", "").equals(b.trick()) || d.kind.equals("boss") != b.last()) bad.add(m + " is " + d.name + ", " + d.kind);
                Worldkeepers.LOG.info("BOSS {} {} level {} health {} hit {}", b.place(), d.name, b.level(), Math.round(d.health), String.format(Locale.ROOT, "%.1f", d.damage));
            }
            Set<String> want = new HashSet<>();
            for (JsonObject r : Content.objects(Design.world(ns), "raws")) if (Content.str(r, "where", "").equals(id) && Content.str(r, "kind", "").matches("miniboss|boss|loot")) want.add(Content.str(r, "id", ""));
            var spoils = Content.list(Content.obj(Design.section("spoils"), ns), id);
            if (spoils.size() > 1) want.addAll(spoils.get(1).getAsJsonObject().keySet());
            if (b.drops().size() != want.size() || want.isEmpty()) bad.add(b.place() + " drops " + b.drops() + ", not " + want);
            for (String m : b.mobs()) for (var s : b.drops()) if (shown(m, BuiltInRegistries.ITEM.getKey(s.getItem()).toString()) != s.getCount()) bad.add(m + ": EMI does not show " + s);
            if (b.last()) last++;
            if (b.last() == b.summon().isEmpty()) bad.add(b.place() + " is called with " + b.summon());
        }
        t.assertTrue(bad.isEmpty(), String.join("; ", bad));
        t.assertTrue(last == 11 && Bosses.all().size() == all, last + " final bosses, " + Bosses.all().size() + " of " + all);
        t.succeed();
    }

    /** Nothing comes without the horn. With it he comes, pays what the plan says, and comes again with the next one. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200, batch = "altar")
    public void theAltarCallsHim(GameTestHelper t) {
        ServerPlayer p = player(t, new BlockPos(2, 1, 2));
        ServerLevel level = t.getLevel();
        List<String> heard = new ArrayList<>();
        Hooks.onSignal((who, id, n) -> {
            if (who == p && (id.startsWith("won:") || id.startsWith("summon:"))) heard.add(id);
        });
        BlockPos altar = p.blockPosition().offset(4, 0, 0);
        Runnable click = () -> UseBlockCallback.EVENT.invoker().interact(p, level, InteractionHand.MAIN_HAND, new BlockHitResult(altar.getCenter(), Direction.UP, altar, false));
        ready(t, p, () -> {
            WorldSystem.MARKS.get("altar").place(level, "", altar, new WorldSystem.Site("test", "firstmark", new JsonObject(), altar, Rotation.NONE, new BoundingBox(altar)));
            t.assertTrue(!level.getBlockState(altar).isAir(), "no altar");
            click.run();
            MobSystem.wake(p, GIANT);
            t.assertTrue(MobSystem.find(level, GIANT) == null, "he came without the horn");
            p.getInventory().setItem(p.getInventory().selected, Bosses.last("firstmark").summon().copyWithCount(2));
            click.run();
            WkMob one = MobSystem.find(level, GIANT);
            t.assertTrue(one != null && !one.resting() && has(p, "firstmark:road_horn") == 1, "the horn does not call him: " + one + ", horns left " + has(p, "firstmark:road_horn"));
            click.run();
            t.assertTrue(has(p, "firstmark:road_horn") == 1, "a second horn is gone while he is there");
            t.runAfterDelay(60, () -> {
                one.finish(p);
                t.assertTrue(has(p, "firstmark:waystone_chip") == 4 && has(p, "firstmark:giant_stone") == 12, "drops: " + has(p, "firstmark:waystone_chip") + " cores, " + has(p, "firstmark:giant_stone") + " stones");
                t.assertTrue(Bosses.wins(p, "firstmark/giants_rest") == 1 && Bosses.beaten(p.server, "firstmark/giants_rest"), "win not counted");
                t.assertTrue(heard.equals(List.of("summon:firstmark", "won:firstmark/giants_rest")), "signals: " + heard);
            });
            t.runAfterDelay(200, () -> {
                t.assertTrue(MobSystem.find(level, GIANT) == null, "he came back by himself");
                click.run();
                WkMob two = MobSystem.find(level, GIANT);
                t.assertTrue(two != null && has(p, "firstmark:road_horn") == 0, "he does not come again");
                two.finish(p);
                t.assertTrue(Bosses.wins(p, "firstmark/giants_rest") == 2 && has(p, "firstmark:waystone_chip") == 8, "the second win pays differently");
                end(t, p);
            });
        });
    }

    /** He sleeps until somebody walks into the room, pays everybody who fought and stays dead there. The next dungeon has another one. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200, batch = "room")
    public void theRoomWakesHim(GameTestHelper t) {
        ServerPlayer p = player(t, new BlockPos(2, 1, 2)), q = player(t, new BlockPos(3, 1, 2));
        ServerLevel level = t.getLevel();
        BlockPos start = p.blockPosition(), bed = start.offset(16, 0, 0), next = start.offset(-16, 0, 0);
        BoundingBox room = new BoundingBox(bed.getX() - 7, bed.getY(), bed.getZ() - 7, bed.getX() + 7, bed.getY() + 6, bed.getZ() + 7);
        List<UUID> told = new ArrayList<>();
        Bosses.WON.add((server, who, place, at) -> {
            if (place.equals("firstmark/fort") && at.equals(bed)) told.add(who);
        });
        ready(t, p, () -> {
            Bosses.room(level, "firstmark/fort", bed, room);
            Bosses.room(level, "firstmark/fort", bed, room);
            WkMob[] one = new WkMob[1];
            t.runAfterDelay(60, () -> {
                List<WkMob> there = level.getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(60), m -> m.contentId().equals(CHIEF));
                t.assertTrue(there.size() == 1 && there.getFirst().resting(), "asleep in his room: " + there);
                one[0] = there.getFirst();
                go(p, bed.offset(5, 0, 5));
                go(q, bed.offset(-5, 0, 5));
            });
            t.runAfterDelay(100, () -> {
                t.assertTrue(!one[0].resting(), "nobody wakes him");
                go(p, start);
            });
            t.runAfterDelay(130, () -> {
                t.assertTrue(!one[0].resting(), "he gave up although somebody is there");
                one[0].finish(q);
                for (ServerPlayer x : List.of(p, q)) t.assertTrue(has(x, "firstmark:chiefs_keys") == 2 && has(x, "firstmark:firstmark_steel") == 4 && has(x, "firstmark:signal_crystal") == 3, "not everybody was paid: " + has(x, "firstmark:chiefs_keys") + " keys");
                t.assertTrue(Bosses.dead(level, "firstmark/fort", bed) && told.size() == 2, "the dungeon does not know, told " + told.size());
                Bosses.room(level, "firstmark/fort", next, null);
            });
            t.runAfterDelay(260, () -> {
                List<WkMob> there = level.getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(60), m -> m.contentId().equals(CHIEF));
                t.assertTrue(there.size() == 1 && there.getFirst().position().distanceTo(Vec3.atBottomCenterOf(next)) < 20, "one here and none there expected: " + there);
                end(t, p, q);
            });
        });
    }
}
