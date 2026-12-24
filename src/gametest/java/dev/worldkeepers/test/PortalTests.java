package dev.worldkeepers.test;

import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.portal.Portals;
import dev.worldkeepers.portal.Throne;
import dev.worldkeepers.world.Gate;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class PortalTests implements FabricGameTest {
    private static Portals.Frame frame(String id) {
        return Portals.FRAMES.stream().filter(f -> f.id().equals(id)).findFirst().orElseThrow();
    }

    private static List<BlockPos> build(ServerLevel level, Portals.Stand s) {
        List<BlockPos> all = List.copyOf(s.look(level).missing().keySet());
        s.look(level).missing().forEach((p, b) -> level.setBlockAndUpdate(p, Portals.block(b).defaultBlockState()));
        return all;
    }

    private static void click(ServerPlayer p, BlockPos at) {
        UseBlockCallback.EVENT.invoker().interact(p, p.level(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.SOUTH, at, false));
    }

    private static void hold(ServerPlayer p, String key) {
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(key))));
    }

    /** The light inside: how many blocks, all to the same world. */
    private static int light(GameTestHelper t, BlockPos middle, String to) {
        int n = 0;
        for (BlockPos q : BlockPos.betweenClosed(middle.offset(-6, -6, -6), middle.offset(6, 6, 6))) if (t.getLevel().getBlockEntity(q) instanceof Gate.Entry e) {
            t.assertTrue(e.to.equals(to), "leads to " + e.to + ", not " + to);
            n++;
        }
        return n;
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void everyPartOfThePlanExists(GameTestHelper t) {
        List<String> none = new ArrayList<>();
        t.assertTrue(Portals.FRAMES.size() == 6, "frames: " + Portals.FRAMES.size());
        for (Portals.Frame f : Portals.FRAMES) {
            f.blocks().values().stream().filter(b -> Portals.block(b) == Blocks.AIR).forEach(none::add);
            for (Portals.Key k : f.keys()) if (BuiltInRegistries.ITEM.get(ResourceLocation.parse(k.item())) == Items.AIR) none.add(k.item());
        }
        if (Portals.block(Throne.ID) == Blocks.AIR) none.add(Throne.ID);
        t.assertTrue(none.isEmpty(), "missing in the game: " + none);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void aKeyLeadsThereAndBack(GameTestHelper t) {
        Portals.Frame second = frame("gate4");
        Portals.Key moon = second.keys().stream().filter(k -> k.to().equals("borrowed_moon")).findFirst().orElseThrow();
        t.assertTrue("borrowed_moon".equals(Portals.leads(second, moon, "workshop")), "from the Workshop");
        t.assertTrue("workshop".equals(Portals.leads(second, moon, "borrowed_moon")), "back from the Moon");
        t.assertTrue("borrowed_moon".equals(Portals.leads(second, moon, "bone_orchard")), "from a neighbour");
        // A mark south of the town: the front looks north, on the same four blocks.
        Portals.Frame four = frame("firstmark");
        Portals.Stand turned = Portals.facing(four, new BlockPos(9, 0, 21), Direction.EAST, BlockPos.ZERO), plain = Portals.facing(four, new BlockPos(9, 0, -21), Direction.EAST, BlockPos.ZERO);
        t.assertTrue(turned.right() == Direction.WEST && turned.at().equals(new BlockPos(10, 0, 21)), "turned " + turned);
        t.assertTrue(plain.right() == Direction.EAST && plain.at().equals(new BlockPos(7, 0, -21)), "plain " + plain);
        t.assertTrue(Portals.leads(second, moon, "firstmark") == null && Portals.leads(second, moon, "") == null, "stands where it should not");
        t.succeed();
    }

    /** Along x and along z: a hole, a wrong block, the light, and out it goes. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "portals_build")
    public void builtBlockByBlock(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        ServerLevel level = t.getLevel();
        Portals.Frame f = frame("firstmark");
        for (Direction right : List.of(Direction.EAST, Direction.SOUTH)) {
            BlockPos at = t.absolutePos(new BlockPos(1, 1, 1));
            Portals.Stand s = new Portals.Stand(f, at, right);
            List<BlockPos> parts = build(level, s);
            hold(p, "firstmark:portal_key");
            BlockPos hole = at.above(2), lamp = at;
            level.removeBlock(hole, false);
            Portals.Look look = Portals.find(level, lamp, f, Direction.NORTH).look(level);
            t.assertTrue(look.missing().keySet().equals(java.util.Set.of(hole)) && look.wrong().isEmpty(), right + ": the hole is not found, " + look);
            click(p, lamp);
            t.assertTrue(light(t, at, "museum") == 0, right + ": lit with a hole");
            level.setBlockAndUpdate(hole, Blocks.DIRT.defaultBlockState());
            t.assertTrue(Portals.find(level, lamp, f, Direction.NORTH).look(level).wrong().equals(List.of(hole)), right + ": the wrong block is not found");
            level.setBlockAndUpdate(hole, Portals.block("firstmark:portal_stone").defaultBlockState());
            level.setBlockAndUpdate(at.relative(right).above(), Blocks.DIRT.defaultBlockState());
            click(p, lamp);
            t.assertTrue(light(t, at, "museum") == 0, right + ": lit with dirt inside");
            level.removeBlock(at.relative(right).above(), false);
            click(p, lamp);
            t.assertTrue(light(t, at, "museum") == 6, right + ": no light, " + light(t, at, "museum"));
            t.assertTrue(p.getMainHandItem().getCount() == 1, "the key is gone");
            t.assertTrue(!Facts.get(p.server, "firstmark:portal_firstmark").equals(Facts.UNKNOWN), "no place for the map");
            level.destroyBlock(hole, false);
            t.assertTrue(light(t, at, "museum") == 0, right + ": the light stays without a frame");
            t.assertTrue(Facts.get(p.server, "firstmark:portal_firstmark").equals(Facts.UNKNOWN), "still on the map");
            // A missing corner is noticed by whoever walks in.
            level.setBlockAndUpdate(hole, Portals.block("firstmark:portal_stone").defaultBlockState());
            click(p, lamp);
            level.destroyBlock(lamp, false);
            t.assertTrue(level.getBlockEntity(at.relative(right).above()) instanceof Gate.Entry, "the light does not reach the ground");
            Portals.enter(p, (Gate.Entry) level.getBlockEntity(at.relative(right).above()));
            t.assertTrue(light(t, at, "museum") == 0 && !WorldSystem.travels(p), right + ": a frame without a corner still works");
            parts.forEach(q -> level.removeBlock(q, false));
        }
        CombatTests.leave(p);
        t.succeed();
    }

    /** Its left and right side differ: found from the front and from behind. In the Overworld it stays dark. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "portals_shared")
    public void aSharedOneFromBothSides(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        ServerLevel level = t.getLevel();
        Portals.Frame f = frame("gate4");
        BlockPos at = t.absolutePos(new BlockPos(6, 1, 3));
        Portals.Stand s = new Portals.Stand(f, at, Direction.WEST);
        build(level, s);
        for (Direction look : Direction.Plane.HORIZONTAL) t.assertTrue(s.equals(Portals.find(level, at.above(3), f, look)), "not found by somebody who looks " + look);
        hold(p, "gate4:moon_key");
        click(p, at.above(3));
        t.assertTrue(light(t, at, "") == 0, "lit in the wrong world");
        Portals.light(level, s, "borrowed_moon");
        t.assertTrue(light(t, at, "borrowed_moon") == 9, "no light");
        Portals.light(level, s, "bone_orchard");
        t.assertTrue(light(t, at, "bone_orchard") == 9, "another key changes nothing");
        CombatTests.leave(p);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "portals_throne")
    public void theFirstTimeAndTheThrone(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        List<String> heard = new ArrayList<>();
        Hooks.onSignal((q, id, n) -> {
            if (q == p && id.startsWith("portal:")) heard.add(id);
        });
        String was = Facts.get(p.server, "museum:reached");
        BlockPos at = t.absolutePos(new BlockPos(4, 1, 4));
        t.getLevel().setBlockAndUpdate(at, Portals.block(Throne.ID).defaultBlockState());
        t.assertTrue(Throne.sit(p, at) && p.isPassenger(), "nobody sits");
        // Test players are creative, those may go everywhere, so only the memory is looked at.
        t.assertTrue(!Portals.been(p, "museum") && !Throne.go(p, "nowhere"), "knows a world nobody has seen");
        Portals.arrived(p, "museum");
        Portals.arrived(p, "museum");
        t.assertTrue(heard.equals(List.of("portal:museum")), "heard " + heard);
        t.assertTrue(Portals.been(p, "museum") && Portals.reached(p.server, "museum"), "nobody remembers");
        Facts.set(p.server, "museum:reached", was.equals(Facts.UNKNOWN) ? null : was);
        t.assertTrue(Throne.go(p, "firstmark") && !p.isPassenger(), "the throne does not work");
        CombatTests.leave(p);
        t.succeed();
    }

    /** What stands in the town from the first arrival on: on free ground, lit, and nobody gets its blocks. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "portals_back")
    public void theWorldKeepsAWayBack(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        ServerLevel level = t.getLevel();
        BlockPos spawn = t.absolutePos(new BlockPos(300, 1, 300));
        int cx = spawn.getX() >> 4, cz = spawn.getZ() >> 4;
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) level.setChunkForced(cx + x, cz + z, true);
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) level.getChunk(cx + x, cz + z);
        String way = Facts.get(p.server, "firstmark:way_back");
        Portals.Frame f = frame("workshop");
        t.runAfterDelay(5, () -> {
            Portals.Stand s = Portals.room(level, f, spawn, spawn, java.util.Set.of());
            t.assertTrue(s != null, "no room on free land");
            Portals.raise(level, s);
            t.assertTrue(s.fixed(level) && s.look(level).done(), "not the frame of the plan");
            BlockPos middle = s.at().relative(s.right(), 2).above(2);
            t.assertTrue(light(t, middle, "workshop") == 9, "no light home");
            t.assertTrue(middle.closerThan(spawn, 12) && !middle.closerThan(spawn, 4), "stands at " + middle + ", one arrives at " + spawn);
            Direction away = s.right().getCounterClockWise();
            t.assertTrue((middle.getX() - spawn.getX()) * away.getStepX() + (middle.getZ() - spawn.getZ()) * away.getStepZ() > 0, "looks away from the town");
            // The key for another world does not turn it, and no blast breaks it.
            Portals.use(p, s, f.keys().get(1), f.keys().get(1).to());
            level.explode(null, middle.getX() + .5, middle.getY() + .5, middle.getZ() + 2.5, 6, net.minecraft.world.level.Level.ExplosionInteraction.TNT);
            t.assertTrue(s.look(level).done() && light(t, middle, "workshop") == 9, "it broke or leads elsewhere");
            t.assertTrue(level.getBlockState(s.at()).getDestroyProgress(p, level, s.at()) == 0, "can be mined");
            Portals.Stand other = Portals.room(level, f, spawn, spawn, java.util.Set.of());
            t.assertTrue(other != null && !other.equals(s), "a second one in the same place");
            Facts.set(p.server, "firstmark:way_back", way.equals(Facts.UNKNOWN) ? null : way);
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) level.setChunkForced(cx + x, cz + z, false);
            CombatTests.leave(p);
            t.succeed();
        });
    }
}
