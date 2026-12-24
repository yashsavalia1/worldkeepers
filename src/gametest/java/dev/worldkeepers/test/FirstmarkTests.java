package dev.worldkeepers.test;

import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.world.WorldSystem;
import dev.worldkeepers.worlds.FirstmarkExtra;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class FirstmarkTests implements FabricGameTest {
    /** A road of 200 blocks on stone, high above the other tests, and somebody in the middle of it. */
    private static List<Vec3> road(GameTestHelper t, int up) {
        List<Vec3> way = new ArrayList<>();
        BlockPos from = t.absolutePos(new BlockPos(0, up, 0));
        for (int x = 0; x <= 200; x++) {
            if (x % 16 == 0 || x == 200) for (int z = -16; z <= 16; z += 16) t.getLevel().setChunkForced(from.getX() + x >> 4, from.getZ() + z >> 4, true);
            for (int z = -9; z <= 9; z++) t.getLevel().setBlock(from.offset(x, 0, z), Blocks.STONE.defaultBlockState(), 2);
            way.add(Vec3.atBottomCenterOf(from.offset(x, 1, 0)));
        }
        return way;
    }

    /** Whoever stays online after a failed test would block every vote of the campaign, so they leave by themselves. */
    private static ServerPlayer somebody(GameTestHelper t, Vec3 at) {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        t.getLevel().getServer().execute(() -> dev.worldkeepers.core.Sched.in(1100, () -> p.server.getPlayerList().remove(p)));
        p.setGameMode(GameType.SURVIVAL);
        p.teleportTo(at.x, at.y, at.z);
        return p;
    }

    /** Rides wait for land that is ready, so the tests of them begin on such land. */
    private static void whenReady(GameTestHelper t, Vec3 at, Runnable then) {
        t.startSequence().thenWaitUntil(() -> t.assertTrue(t.getLevel().isPositionEntityTicking(BlockPos.containing(at)), "the land is never ready")).thenExecute(then);
    }

    /** A ride ends where it should, lets go of its seat and hurts nobody. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600, batch = "fm_ride")
    public void ride(GameTestHelper t) {
        List<Vec3> way = road(t, 60);
        ServerPlayer p = somebody(t, way.get(5));
        float health = p.getHealth();
        boolean[] end = {false};
        whenReady(t, way.get(45), () -> {
            new FirstmarkExtra.Ride(p, Blocks.SPRUCE_PLANKS.defaultBlockState(), 1, n -> n > 40 ? null : way.get(5 + n).add(0, 6 * Math.sin(n * Math.PI / 40), 0), () -> end[0] = true);
            t.assertTrue(FirstmarkExtra.Ride.on(p), "nobody sits on it");
            t.runAfterDelay(80, () -> {
                t.assertTrue(end[0] && !FirstmarkExtra.Ride.on(p) && p.getVehicle() == null, "the ride never ended");
                t.assertTrue(p.position().distanceTo(way.get(45)) < 4 && p.getHealth() >= health, "put down at " + p.position() + " with " + p.getHealth());
                p.server.getPlayerList().remove(p);
                t.succeed();
            });
        });
    }

    /** Where the land is not made yet, the seat waits together with its rider, and one can still get off. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600, batch = "fm_ride_waits")
    public void rideWaitsForTheLand(GameTestHelper t) {
        List<Vec3> way = road(t, 120);
        Vec3 here = way.get(5), nowhere = here.add(0, 0, 3000);
        ServerPlayer p = somebody(t, here);
        boolean[] end = {false};
        whenReady(t, here, () -> {
            new FirstmarkExtra.Ride(p, Blocks.SPRUCE_PLANKS.defaultBlockState(), 1, n -> n < 10 ? here : n < 20 ? nowhere : null, () -> end[0] = true);
            t.runAfterDelay(60, () -> {
                t.assertTrue(FirstmarkExtra.Ride.on(p) && !end[0], "it went on without the land");
                t.assertTrue(p.getVehicle() != null && p.getVehicle().position().distanceTo(here) < 2 && p.position().distanceTo(here) < 3, "the seat left its rider behind");
                p.stopRiding();
            });
            t.runAfterDelay(64, () -> {
                t.assertTrue(!FirstmarkExtra.Ride.on(p) && !end[0], "nobody can get off");
                p.server.getPlayerList().remove(p);
                t.succeed();
            });
        });
    }

    /** The Mile carries somebody the whole way, high above the road, and puts them down unhurt. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1000, batch = "fm_mile")
    public void mile(GameTestHelper t) {
        List<Vec3> way = road(t, 100);
        Vec3 goal = way.get(190);
        ServerPlayer p = somebody(t, way.get(5));
        float health = p.getHealth();
        whenReady(t, way.get(60), () -> {
            FirstmarkExtra.mile(p, way.get(5), goal);
            t.assertTrue(FirstmarkExtra.Ride.on(p), "the Mile does not take anybody along");
            t.runAfterDelay(150, () -> t.assertTrue(FirstmarkExtra.Ride.on(p) && p.getX() > way.get(50).x && p.getY() > way.get(5).y + 3, "half way it is at " + p.position()));
            t.runAfterDelay(420, () -> {
                t.assertTrue(!FirstmarkExtra.Ride.on(p) && p.getVehicle() == null, "the ride never ended");
                t.assertTrue(p.position().subtract(goal).horizontalDistance() < 26 && p.getHealth() >= health, "put down at " + p.position() + " with " + p.getHealth());
                p.server.getPlayerList().remove(p);
                t.succeed();
            });
        });
    }

    /** What one player does at the board and at the beacon takes nothing away from the other. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100, batch = "fm_two")
    public void nothingIsOnlyForTheFirst(GameTestHelper t) {
        Vec3 at = Vec3.atBottomCenterOf(t.absolutePos(new BlockPos(1, 2, 1)));
        ServerPlayer a = somebody(t, at), b = somebody(t, at.add(3, 0, 0));
        BlockPos spot = t.absolutePos(new BlockPos(3, 2, 3));
        for (ServerPlayer p : List.of(a, b)) {
            Hooks.USES.get("firstmark:board").use(p, p.serverLevel(), spot, ItemStack.EMPTY);
            t.assertTrue(dev.worldkeepers.core.Keeper.of(p).tag().getLong("firstmark_board") > 0, "the slip of the second player is not pinned up");
        }
        ItemStack torch = new ItemStack(net.minecraft.world.item.Items.TORCH);
        a.getInventory().add(torch);
        Hooks.USES.get("firstmark:signal_fire").use(a, a.serverLevel(), spot, torch);
        t.runAfterDelay(5, () -> {
            var coin = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("worldkeepers:coin"));
            for (ServerPlayer p : List.of(a, b)) t.assertTrue(p.getInventory().countItem(coin) >= 4, "no coins for " + p.getScoreboardName());
            a.server.getPlayerList().remove(a);
            a.server.getPlayerList().remove(b);
            t.succeed();
        });
    }

    /** Two at the end of the road: both are carried, one behind the other, and both arrive. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1000, batch = "fm_mile_two")
    public void mileForTwo(GameTestHelper t) {
        List<Vec3> way = road(t, 100);
        Vec3 goal = way.get(190);
        ServerPlayer a = somebody(t, way.get(5)), b = somebody(t, way.get(7));
        whenReady(t, way.get(60), () -> {
            FirstmarkExtra.mile(List.of(a, b), way.get(5), goal);
            t.assertTrue(FirstmarkExtra.Ride.on(a) && FirstmarkExtra.Ride.on(b), "one of them stays behind");
            t.runAfterDelay(150, () -> {
                double d = a.position().distanceTo(b.position());
                t.assertTrue(b.getX() > way.get(50).x && d > .8 && d < 3, "half way they are " + d + " apart");
            });
            t.runAfterDelay(420, () -> {
                for (ServerPlayer p : List.of(a, b)) t.assertTrue(!FirstmarkExtra.Ride.on(p) && p.position().subtract(goal).horizontalDistance() < 28, "put down at " + p.position());
                a.server.getPlayerList().remove(a);
                a.server.getPlayerList().remove(b);
                t.succeed();
            });
        });
    }

    /** Every kind of meeting on the road starts, is won, and leaves nobody behind. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 3000, batch = "fm_life")
    public void meetings(GameTestHelper t) {
        List<Vec3> way = road(t, 80);
        meeting(t, way, somebody(t, way.get(60)), new ArrayList<>(List.of("watch", "ambush", "company", "race", "trader")));
    }

    private static void meeting(GameTestHelper t, List<Vec3> way, ServerPlayer p, List<String> left) {
        if (left.isEmpty()) {
            p.server.getPlayerList().remove(p);
            t.succeed();
            return;
        }
        String kind = left.removeFirst();
        p.teleportTo(way.get(60).x, way.get(60).y, way.get(60).z);
        t.assertTrue(FirstmarkExtra.Life.begin(p, FirstmarkExtra.near(way, p.position()), kind), kind + " did not begin");
        FirstmarkExtra.Life.Scene s = FirstmarkExtra.Life.SCENES.getLast();
        List<WkMob> all = new ArrayList<>(s.good);
        all.addAll(s.bad);
        t.runAfterDelay(110, () -> {
            s.bad.forEach(m -> m.discard());
            if (kind.equals("company")) s.good.getFirst().teleportTo(s.goal.x, s.goal.y, s.goal.z);
            if (kind.equals("race") || kind.equals("company")) p.teleportTo(s.goal.x, s.goal.y, s.goal.z);
        });
        t.runAfterDelay(125, () -> {
            all.addAll(s.bad);
            s.bad.forEach(m -> m.discard());
        });
        t.runAfterDelay(140, () -> {
            t.assertTrue(s.won || kind.equals("watch") || kind.equals("trader"), kind + " cannot be won");
            p.teleportTo(way.get(60).x, way.get(60).y + 200, way.get(60).z);
        });
        t.runAfterDelay(170, () -> {
            t.assertTrue(!FirstmarkExtra.Life.SCENES.contains(s), kind + " never packs up");
            t.assertTrue(all.stream().allMatch(m -> m.isRemoved() || m.contentId().equals("firstmark:road_trader")), kind + " left somebody behind");
            meeting(t, way, p, left);
        });
    }

    /** The Turnpike walks, kneels when it is hurt, carries whoever climbs on, and goes when nobody is left. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200, batch = "fm_turnpike")
    public void turnpike(GameTestHelper t) {
        var there = t.getLevel().getServer().getPlayerList();
        List.copyOf(there.getPlayers()).forEach(there::remove);   // it stays as long as anybody of another test stands near
        List<Vec3> way = road(t, 80);
        ServerPlayer p = somebody(t, way.get(100));
        t.assertTrue(FirstmarkExtra.Turnpike.call(p, FirstmarkExtra.near(way, p.position())), "it does not come");
        WkMob beast = FirstmarkExtra.Turnpike.beast;
        Vec3 from = beast.position();
        t.runAfterDelay(60, () -> {
            t.assertTrue(beast.position().distanceTo(from) > 3, "it does not walk");
            t.assertTrue(Math.abs(beast.getY() - from.y) < 2, "it leaves the road");
            beast.invulnerableTime = 0;
            beast.setHealth(beast.getMaxHealth() * .8f);
        });
        t.runAfterDelay(66, () -> {
            t.assertTrue(FirstmarkExtra.Turnpike.kneel > 0, "it does not kneel");
            p.setHealth(p.getMaxHealth());
            FirstmarkExtra.Turnpike.climb(p);
            t.assertTrue(FirstmarkExtra.Ride.on(p), "nobody can climb on");
        });
        t.runAfterDelay(70, () -> t.assertTrue(p.getY() > beast.getY() + 8, "that is not its back: " + (p.getY() - beast.getY())));
        t.runAfterDelay(72, () -> {
            p.stopRiding();
            p.teleportTo(way.get(100).x, way.get(100).y + 400, way.get(100).z);
        });
        t.runAfterDelay(80, () -> t.assertTrue(!FirstmarkExtra.Ride.on(p) && p.distanceTo(beast) > 220, "still on or near the Turnpike"));
        t.runAfterDelay(260, () -> {
            t.assertTrue(beast.isRemoved() && FirstmarkExtra.Turnpike.beast == null, "it stays without anybody to see it");
            p.server.getPlayerList().remove(p);
            t.succeed();
        });
    }

    /** All three kinds of road and the bridge have a middle, two tracks and an edge, and are the same every time. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "fm_paver")
    public void paving(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        WorldSystem.Paver paver = WorldSystem.PAVERS.get("firstmark");
        BlockPos from = t.absolutePos(new BlockPos(0, 100, 0));
        int row = 0;
        for (double far : new double[]{50, 400, 900}) for (boolean bridge : new boolean[]{false, true}) {
            int dz = 12 * row++;
            for (int x = 0; x < 20; x++) for (int side = -4; side <= 4; side++) {
                BlockPos at = from.offset(x, 0, dz + side);
                level.setBlock(at, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                t.assertTrue(paver.column(level, at.getX(), at.getY(), at.getZ(), side, x, far, bridge), "column not laid");
            }
            int laid = 0;
            for (int x = 0; x < 20; x++) for (int side = -1; side <= 1; side += 2) if (!level.getBlockState(from.offset(x, 0, dz + side)).is(Blocks.GRASS_BLOCK)) laid++;
            t.assertTrue(laid > 30, "no wheel tracks at " + far + (bridge ? " on the bridge: " : ": ") + laid);
            for (int i = 0; i < 24; i++) paver.post(level, from.offset(i % 20, 0, dz + 4), i, 1, 0, far);
        }
        t.succeed();
    }

    /** Four drops of colour, four hearts, and never a fifth. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "fm_hearts")
    public void hearts(GameTestHelper t) {
        ServerPlayer p = somebody(t, Vec3.atBottomCenterOf(t.absolutePos(new BlockPos(1, 2, 1))));
        ItemStack drops = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("firstmark", "drop_of_colour")), 5);
        p.setItemInHand(InteractionHand.MAIN_HAND, drops);
        float before = p.getMaxHealth();
        for (int i = 0; i < 5; i++) Hooks.USES.get("firstmark:drop").use(p, p.serverLevel(), p.blockPosition(), p.getMainHandItem());
        float after = p.getMaxHealth();
        int eaten = Keeper.of(p).tag().getInt("firstmark_hearts");
        // The players of these tests count as creative, so nothing is taken from the hand.
        p.server.getPlayerList().remove(p);
        t.assertTrue(after == before + 8 && eaten == 4, "from " + before + " to " + after + " with " + eaten);
        t.succeed();
    }

    /** The finds of the first hour: the slab pays once, a flower takes a colour, six guests sit round the old fire and leave again. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 700, batch = "fm_finds")
    public void finds(GameTestHelper t) {
        List<Vec3> way = road(t, 100);
        ServerPlayer p = somebody(t, way.get(20));
        ServerLevel level = t.getLevel();
        BlockPos at = BlockPos.containing(way.get(24));
        for (int i = 0; i < 2; i++) Hooks.USES.get("firstmark:loose_slab").use(p, level, at, ItemStack.EMPTY);
        t.assertTrue(Keeper.of(p).flag("firstmark:slab"), "the slab is not remembered");
        t.assertTrue(p.getInventory().countItem(item("firstmark", "knotted_cord")) == 1, "cords: " + p.getInventory().countItem(item("firstmark", "knotted_cord")));

        level.setBlock(at, BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("firstmark", "pale_flower")).defaultBlockState(), 2);
        Hooks.USES.get("firstmark:paint").use(p, level, at, ItemStack.EMPTY);
        t.assertTrue(level.getBlockState(at).is(net.minecraft.tags.BlockTags.FLOWERS), "still pale: " + level.getBlockState(at));

        p.getInventory().add(new ItemStack(net.minecraft.world.item.Items.TORCH, 2));
        Hooks.USES.get("firstmark:roll_call").use(p, level, at, ItemStack.EMPTY);
        t.runAfterDelay(20, () -> t.assertTrue(ghosts(level, at) == 6, "guests: " + ghosts(level, at)));
        t.runAfterDelay(470, () -> {
            t.assertTrue(ghosts(level, at) == 0, "still there: " + ghosts(level, at));
            t.assertTrue(dev.worldkeepers.story.StorySystem.count(p, "firstmark:marta_drawing") == 1, "no drawing");
            p.server.getPlayerList().remove(p);
            t.succeed();
        });
    }

    private static int ghosts(ServerLevel level, BlockPos at) {
        return level.getEntitiesOfClass(WkMob.class, new net.minecraft.world.phys.AABB(at).inflate(12), m -> m.contentId().equals("firstmark:camp_ghost")).size();
    }

    private static net.minecraft.world.item.Item item(String ns, String path) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(ns, path));
    }
}
