package dev.worldkeepers.test;

import com.google.gson.JsonObject;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.mob.Dummy;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.world.Spread;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** One visit in the real Sky City: places, stones, clouds, shut doors, the guests of the Party Host and the floors of the Bell Tower. */
public final class FalseHeavenTests implements FabricGameTest {
    private static final String NS = "false_heaven";

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(NS, id));
    }

    /** The land is made at once: a test server runs far ahead of it. The player has no client, so nothing pulls or carries them. */
    private static void go(ServerPlayer p, BlockPos at) {
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) p.serverLevel().getChunk((at.getX() >> 4) + x, (at.getZ() >> 4) + z);
        p.teleportTo(p.serverLevel(), at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        p.serverLevel().getChunkSource().move(p);
    }

    private static List<WkMob> all(ServerLevel level, BlockPos at, String id, double r) {
        return level.getEntitiesOfClass(WkMob.class, new AABB(at).inflate(r), m -> m.isAlive() && m.contentId().equals(NS + ":" + id));
    }

    private static long tiles(ServerLevel level, BoundingBox b) {
        return BlockPos.betweenClosedStream(b).filter(q -> level.getBlockState(q).is(block("tower_floor"))).count();
    }

    /** Can somebody on the lowest floor walk up to this height? One block up or down at a time. */
    private static boolean walk(ServerLevel level, BoundingBox b, BlockPos from, int y) {
        Deque<BlockPos> open = new ArrayDeque<>(List.of(from));
        Set<BlockPos> seen = new HashSet<>(open);
        while (!open.isEmpty()) {
            BlockPos q = open.poll();
            if (q.getY() == y && q.getZ() == from.getZ()) return true;
            for (Direction d : Direction.Plane.HORIZONTAL) for (int up = -1; up <= 1; up++) {
                BlockPos n = q.relative(d).above(up);
                var under = level.getBlockState(n.below()).getCollisionShape(level, n.below());
                if (b.isInside(n) && !under.isEmpty() && under.max(Direction.Axis.Y) <= 1 && free(level, n) && free(level, n.above()) && (up < 1 || free(level, q.above(2))) && seen.add(n)) open.add(n);
            }
        }
        return false;
    }

    private static boolean free(ServerLevel level, BlockPos q) {
        return level.getBlockState(q).getCollisionShape(level, q).isEmpty();
    }

    private static long tilesAt(ServerLevel level, BoundingBox b, int up) {
        return tiles(level, new BoundingBox(b.minX(), b.minY() + up, b.minZ(), b.maxX(), b.minY() + up, b.maxZ()));
    }

    private static JsonObject attack(String mob, String hook) {
        JsonObject j = Content.get("mobs", NS + ":" + mob);
        List<JsonObject> lists = new ArrayList<>(Content.objects(j, "phases"));
        lists.add(j);
        for (JsonObject l : lists) for (JsonObject a : Content.objects(l, "attacks")) if (Content.str(a, "hook", "").endsWith(hook)) return a;
        throw new IllegalStateException(mob + " has no " + hook);
    }

    /** Town, boss building and places have every mark the others look for. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void theWorldHasItsPlaces(GameTestHelper t) {
        Map<String, List<String>> wanted = Map.of("sky_town", List.of("spawn", "waystation", "enchanting", "anvil", "npc:worldkeepers:lucky_lola", "portal_place", "portal_back", "npc:" + NS + ":patience", "npc:" + NS + ":clement", "npc:" + NS + ":remember", "npc:" + NS + ":comfort", "npc:" + NS + ":verity"),
                "white_dome", List.of("altar", "boss:" + NS + ":iron_frame", "waystation"), "fountain_home", List.of("npc:" + NS + ":increase", "waystation"), "sewing_house", List.of("extra:" + NS + ":running_stitch", "find:attic_chest", "waystation"),
                "broken_stairs", List.of("own:wind", "waystation", "chest"), "gardens_1", List.of("waystation"), "banquet_front", List.of("door", "waystation"), "vault_house", List.of("down", "waystation"), "bell_tower_ledge", List.of("door", "waystation"));
        List<String> none = new ArrayList<>();
        wanted.forEach((build, marks) -> {
            List<String> have = Content.objects(Content.get("builds", NS + ":" + build), "marks").stream().map(m -> Content.str(m, "k", "")).toList();
            for (String m : marks) if (!have.contains(m)) none.add(build + " " + m);
        });
        t.assertTrue(none.isEmpty(), "missing: " + none);
        t.assertValueEqual((int) Content.objects(Content.get("builds", NS + ":sewing_house"), "marks").stream().filter(m -> Content.str(m, "k", "").equals("search")).count(), 8, "Unfinished Coats");
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 12000, batch = "fh_world")
    public void visit(GameTestHelper t) {
        ServerLevel level = EmptyThroneTests.open(t.getLevel().getServer(), NS);
        level.getChunkSource().setViewDistance(5);
        level.getChunkSource().setSimulationDistance(5);
        ServerPlayer p = Dummy.join(level, "Flyer");
        p.teleportTo(level, 0, 250, 0, 0, 0);
        p.setGameMode(GameType.SURVIVAL);
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 99999, 4));
        BlockPos town = WorldSystem.site(level.getServer(), NS + ":town").center();
        BlockPos spawn = town.offset(0, 2, 97);
        go(p, town.offset(0, 7, 9));
        Spread.Spot[] at = new Spread.Spot[2];
        WkMob[] m = new WkMob[1];
        BlockPos[] stone = new BlockPos[1];
        BoundingBox[] hall = new BoundingBox[1];
        GameTestSequence s = t.startSequence().thenWaitUntil(() -> t.assertTrue(level.isPositionEntityTicking(p.blockPosition()), "still loading the town")).thenIdle(40).thenExecute(() -> go(p, spawn)).thenWaitUntil(() -> t.assertTrue(level.isPositionEntityTicking(spawn), "still loading the gate")).thenIdle(40).thenExecute(() -> {
            stone[0] = spawn.offset(0, 8, 0);
            for (String who : List.of("patience", "clement", "remember", "comfort", "verity")) t.assertTrue(MobSystem.home(level.getServer(), NS + ":" + who) != null, who + " stands nowhere");
            for (String place : List.of("banquet", "vault", "bell_tower", "gardens", "fountain", "sewing_house", "broken_stairs")) t.assertTrue(Spread.nearest(level, NS + "/" + place, spawn, o -> true) != null, "nowhere: " + place);
            // --- a loose stone falls and comes back, the cloud throws one up ---
            level.setBlockAndUpdate(stone[0], block("loose_stone").defaultBlockState());
            go(p, stone[0].above());
        }).thenWaitUntil(() -> {
            p.setOnGround(true);
            t.assertTrue(level.getBlockState(stone[0]).isAir(), "the loose stone does not fall");
        }).thenExecute(() -> {
            p.setOnGround(false);
            go(p, spawn);
        }).thenIdle(230).thenExecute(() -> {
            t.assertTrue(level.getBlockState(stone[0]).is(block("loose_stone")), "the loose stone does not come back: " + level.getBlockState(stone[0]) + " at " + stone[0] + ", I am at " + p.position() + ", ticks " + level.getGameTime() + " and " + p.tickCount);
            level.removeBlock(stone[0], false);
            level.setBlockAndUpdate(spawn.below(), block("storm_cloud").defaultBlockState());
            go(p, spawn);
        }).thenWaitUntil(() -> t.assertTrue(p.getDeltaMovement().y > .5 || p.getY() > spawn.getY() + 3, "the cloud does not throw")).thenIdle(100).thenExecute(() -> {
            level.setBlockAndUpdate(spawn.below(), Blocks.STONE.defaultBlockState());
            // --- the vault: a Warder shuts the doors, and they open again ---
            at[0] = Spread.nearest(level, NS + "/vault", spawn, o -> true);
            hall[0] = at[0].rooms().stream().filter(r -> r.kind().equals("miniboss")).findFirst().orElseThrow().box();
            go(p, at[0].marks().stream().filter(o -> o.key().equals("miniboss")).findFirst().orElseThrow().at().offset(4, 0, 4));
        }).thenWaitUntil(() -> t.assertTrue(level.isPositionEntityTicking(p.blockPosition()), "still loading the vault")).thenIdle(20).thenExecute(() -> {
            m[0] = MobSystem.spawn(level, NS + ":warder", p.blockPosition().offset(2, 0, 0));
            m[0].perform(attack("warder", "shut"), p);
        }).thenWaitUntil(() -> t.assertTrue(BlockPos.betweenClosedStream(hall[0]).anyMatch(q -> level.getBlockState(q).is(block("vault_shutter"))), "no door is shut")).thenExecute(() -> m[0].hurt(p.damageSources().playerAttack(p), 1e6f)).thenIdle(5).thenExecute(() -> {
            t.assertTrue(BlockPos.betweenClosedStream(hall[0]).noneMatch(q -> level.getBlockState(q).is(block("vault_shutter"))), "the doors stay shut");
            // --- the Party Host: guests stand up again until his glass is hit ---
            all(level, p.blockPosition(), "strake", 40).forEach(WkMob::discard);
            m[0] = MobSystem.spawn(level, NS + ":host", p.blockPosition().offset(-5, 0, 0));
            m[0].begin(p);
        }).thenIdle(60).thenExecute(() -> m[0].perform(attack("host", "guests"), p)).thenWaitUntil(() -> t.assertTrue(all(level, m[0].blockPosition(), "banquet_guest", 30).size() >= 3, "no guests")).thenExecute(() -> {
            WkMob g = all(level, m[0].blockPosition(), "banquet_guest", 30).getFirst();
            g.hurt(p.damageSources().playerAttack(p), 1e6f);
            t.assertTrue(g.isAlive(), "a guest stays down");
            m[0].perform(attack("host", "toast"), p);
        }).thenIdle(30).thenExecute(() -> {
            m[0].invulnerableTime = 0;
            m[0].hurt(p.damageSources().playerAttack(p), 1);
            t.assertTrue(all(level, m[0].blockPosition(), "banquet_guest", 30).isEmpty(), "the guests still stand");
            m[0].discard();
            // --- the Bell Tower: whole floors, one breaks at two thirds, the next at one third, and they come back ---
            at[1] = Spread.nearest(level, NS + "/bell_tower", spawn, o -> true);
            hall[0] = at[1].rooms().stream().filter(r -> r.kind().equals("miniboss")).findFirst().orElseThrow().box();
            t.assertTrue(at[1].rooms().getFirst().box().minY() > at[1].at().getY() + 30, "the tower does not float");
            go(p, at[1].marks().stream().filter(o -> o.key().equals("miniboss")).findFirst().orElseThrow().at().offset(5, 0, 0));
        });
        long[] whole = new long[2];
        BlockPos[] mid = new BlockPos[1];
        s.thenWaitUntil(() -> t.assertTrue(level.isPositionEntityTicking(p.blockPosition()) && !all(level, p.blockPosition(), "bellkeeper", 30).isEmpty(), "still loading the tower")).thenIdle(80).thenExecute(() -> {
            m[0] = all(level, p.blockPosition(), "bellkeeper", 30).getFirst();
            whole[0] = tiles(level, hall[0]);
            whole[1] = tilesAt(level, hall[0], 5);
            t.assertTrue(whole[0] > 1000 && m[0].state() != WkMob.State.SLEEP, "floors " + whole[0] + ", he is " + m[0].state());
            BlockPos bed = at[1].marks().stream().filter(o -> o.key().equals("miniboss")).findFirst().orElseThrow().at();
            mid[0] = new BlockPos(bed.getX(), hall[0].minY() + 1, bed.getZ());
            t.assertTrue(walk(level, hall[0], mid[0], hall[0].minY() + 11), "no way up to the top floor");
            m[0].setHealth(m[0].getMaxHealth() * .6f);
        }).thenWaitUntil(() -> t.assertTrue(tilesAt(level, hall[0], 10) == 0, "the first floor holds")).thenIdle(80).thenExecute(() -> {
            t.assertValueEqual(tiles(level, hall[0]), whole[1], "tiles left after one floor broke");
            t.assertTrue(m[0].getY() > hall[0].minY() + 5 && m[0].getY() < hall[0].minY() + 8, "he is not on the second floor: " + (m[0].getY() - hall[0].minY()));
            // Whoever comes late, or back after dying, starts at the bottom: the fight goes on and the marble stair leads there.
            go(p, mid[0]);
            t.assertTrue(walk(level, hall[0], mid[0], hall[0].minY() + 6), "no way up to the second floor");
        }).thenIdle(60).thenExecute(() -> {
            t.assertTrue(tiles(level, hall[0]) == whole[1] && m[0].state() != WkMob.State.SLEEP, "the fight does not go on: " + tiles(level, hall[0]) + ", he is " + m[0].state());
            m[0].setHealth(m[0].getMaxHealth() * .3f);
        }).thenWaitUntil(() -> t.assertTrue(tiles(level, hall[0]) == 0, "the second floor holds")).thenIdle(60).thenExecute(() -> {
            t.assertTrue(m[0].getY() < hall[0].minY() + 4, "he is not on the last floor");
            // Nobody is left in the room: he goes back to sleep on top, and all floors are whole.
            go(p, new BlockPos(hall[0].getCenter().getX(), hall[0].maxY() + 8, hall[0].getCenter().getZ()));
        }).thenWaitUntil(() -> t.assertTrue(tiles(level, hall[0]) >= whole[0] - 30 && m[0].getY() > hall[0].minY() + 9, "the floors do not come back: " + tiles(level, hall[0]) + " of " + whole[0])).thenExecute(() -> p.server.getPlayerList().remove(p)).thenSucceed();
    }
}
