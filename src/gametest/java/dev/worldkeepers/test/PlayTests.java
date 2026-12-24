package dev.worldkeepers.test;

import com.google.gson.JsonObject;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import net.minecraft.resources.ResourceLocation;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.ride.*;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Defects a player would meet in fights, worlds, travel, rides and skills. */
public final class PlayTests implements FabricGameTest {
    private static ServerPlayer player(GameTestHelper t, double x, double z) {
        for (int i = 0; i < 8; i++) for (int k = 0; k < 8; k++) t.setBlock(i, 1, k, Blocks.STONE);
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        Vec3 at = t.absoluteVec(new Vec3(x, 2, z));
        p.teleportTo(t.getLevel(), at.x, at.y, at.z, 0, 0);
        p.getAbilities().invulnerable = true;
        return p;
    }

    private static void leave(ServerPlayer p) {
        p.server.getPlayerList().remove(p);
    }

    private static int count(GameTestHelper t, BlockPos at, String id) {
        return t.getLevel().getEntitiesOfClass(WkMob.class, new AABB(at).inflate(30), m -> m.isAlive() && m.contentId().equals(id)).size();
    }

    /** Pretends that a building of the story stands in this box. Returns what takes it away again. */
    private static Runnable building(GameTestHelper t, BlockPos from, BlockPos to) {
        try {
            Class<?> plan = Class.forName("dev.worldkeepers.world.Plan"), place = Class.forName("dev.worldkeepers.world.Plan$Place");
            Field live = plan.getDeclaredField("LIVE"), places = plan.getDeclaredField("places");
            live.setAccessible(true);
            places.setAccessible(true);
            @SuppressWarnings("unchecked") Map<Object, Object> all = (Map<Object, Object>) live.get(null);
            Object key = t.getLevel().dimension(), had = all.get(key), here = had;
            if (here == null) {
                Constructor<?> make = plan.getDeclaredConstructor();
                make.setAccessible(true);
                all.put(key, here = make.newInstance());
            }
            Object before = places.get(here), in = here;
            Constructor<?> make = place.getDeclaredConstructors()[0];
            make.setAccessible(true);
            var site = new WorldSystem.Site("play:house", "play", new JsonObject(), from, Rotation.NONE, BoundingBox.fromCorners(from, to));
            places.set(here, List.of(make.newInstance(site, null, null, null)));
            return () -> {
                try {
                    places.set(in, before);
                    if (had == null) all.remove(key);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            };
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean use(ServerPlayer p, ItemStack s, String hook, BlockPos at) {
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        return Hooks.USES.get(hook).use(p, p.serverLevel(), at, s);
    }

    /** The bucket drinks a pond that runs into a building. What is inside stays. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100, batch = "play_bucket")
    public void bucketSparesBuildings(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        ServerPlayer p = player(t, 6, 6);
        BlockPos o = t.absolutePos(new BlockPos(1, 2, 1));
        for (int x = -1; x <= 6; x++) for (int z = -1; z <= 1; z++) level.setBlock(o.offset(x, 0, z), (z == 0 && x >= 0 && x < 6 ? Blocks.WATER : Blocks.STONE).defaultBlockState(), 2);
        Runnable gone = building(t, o.offset(4, -1, -1), o.offset(6, 2, 1));
        p.teleportTo(level, o.getX() + .5, o.getY() + 1.2, o.getZ() + .5, 0, 90);
        boolean took = use(p, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("toolbox:bottomless_bucket"))), "toolbox:bottomless_bucket", null);
        // Before water from the building can run back into the hole.
        t.runAfterDelay(3, () -> {
            boolean outside = level.getBlockState(o).isAir(), inside = level.getBlockState(o.offset(4, 0, 0)).is(Blocks.WATER);
            gone.run();
            leave(p);
            t.assertTrue(took && outside, "the bucket did not drink");
            t.assertTrue(inside, "it drank the water of a building");
            t.succeed();
        });
    }

    /** Three by three, aimed at a bank just outside a building. It reaches into the wall. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100, batch = "play_dig")
    public void diggingSparesBuildings(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        ServerPlayer p = player(t, 3, 0);
        BlockPos o = t.absolutePos(new BlockPos(3, 3, 3));
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) level.setBlock(o.offset(x, y, 0), Blocks.COBBLESTONE.defaultBlockState(), 2);
        Runnable gone = building(t, o.offset(2, -1, 0), o.offset(4, 1, 0));
        ItemStack s = new ItemStack(net.minecraft.world.item.Items.STONE_PICKAXE);
        s.set(dev.worldkeepers.gear.ToolSteps.STEPS, List.of("workshop:2"));
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, o.getCenter());
        p.gameMode.destroyAndAck(o, 1, "test");
        boolean outside = level.getBlockState(o).isAir() && level.getBlockState(o.offset(-1, 0, 0)).isAir(), inside = level.getBlockState(o.offset(1, 0, 0)).is(Blocks.COBBLESTONE);
        gone.run();
        leave(p);
        t.assertTrue(outside, "three by three dug nothing");
        t.assertTrue(inside, "it took the wall of a building");
        t.succeed();
    }

    /** A boss has grabbed or swallowed somebody who then quits. The boss stays in the world. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "play_grab", timeoutTicks = 200)
    public void grabbedPlayerDoesNotTakeTheBoss(GameTestHelper t) {
        String id = "firstmark:the_landlord";
        ServerPlayer p = player(t, 6, 6);
        BlockPos at = t.absolutePos(new BlockPos(2, 2, 2));
        WkMob m = MobSystem.spawn(t.getLevel(), id, at);
        t.runAfterDelay(2, () -> t.assertTrue(p.startRiding(m, true), "not grabbed"));
        t.runAfterDelay(10, () -> {
            leave(p);
            boolean stays = !m.isRemoved() && m.shouldBeSaved();
            t.getLevel().getEntitiesOfClass(WkMob.class, new AABB(at).inflate(30)).forEach(Entity::discard);
            t.assertTrue(stays, "the boss left the world with the player: " + m.getRemovalReason());
            t.succeed();
        });
    }

    /** A friend behind on the mount goes home. The owner did not ask to. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "play_ride")
    public void passengerWarpsAlone(GameTestHelper t) {
        ServerPlayer owner = player(t, 4, 4), friend = player(t, 6, 6);
        Vec3 start = owner.position();
        Ride.learn(owner, Kind.STOVE);
        Ride.act(owner, new RideNet.Do("whistle", "", 0, Vec3.ZERO));
        t.runAfterDelay(3, () -> {
            t.assertTrue(owner.getVehicle() == Ride.mount(owner) && friend.startRiding(Ride.mount(owner)), "both sit on it");
            WorldSystem.warp(friend, "firstmark");
        });
        t.runAfterDelay(60, () -> {
            double moved = owner.position().distanceTo(start), gone = friend.position().distanceTo(start);
            Keeper.of(owner).sub("ride").remove("mounts");
            if (Ride.mount(owner) != null) Ride.mount(owner).discard();
            leave(owner);
            leave(friend);
            t.assertTrue(gone > 100, "the friend did not get home: " + gone);
            t.assertTrue(moved < 10, "the owner was dragged along: " + (int) moved + " blocks");
            t.succeed();
        });
    }

    /** Two bosses that share one fight. One falls, the chunk of the other one unloads and comes back. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300, batch = "play_pair")
    public void partnerIsNotDoubled(GameTestHelper t) {
        String a = "empty_throne:ruler_hanne", b = "empty_throne:ruler_edmund";
        ServerPlayer p = player(t, 6, 6);
        BlockPos at = t.absolutePos(new BlockPos(2, 2, 2));
        MobSystem.remove(p.server, a);
        MobSystem.remove(p.server, b);
        MobSystem.place(t.getLevel(), a, at);
        MobSystem.place(t.getLevel(), b, at.offset(2, 0, 0));
        t.runAfterDelay(5, () -> MobSystem.wake(p, a));
        t.runAfterDelay(80, () -> MobSystem.find(t.getLevel(), b).kill());
        t.runAfterDelay(120, () -> {
            // What an unloading chunk does to the one still standing: a fresh fight from the saved data.
            WkMob m = MobSystem.find(t.getLevel(), a);
            CompoundTag saved = new CompoundTag();
            m.save(saved);
            m.setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK);
            t.runAfterDelay(5, () -> t.getLevel().addFreshEntity(EntityType.create(saved, t.getLevel()).orElseThrow()));
        });
        t.runAfterDelay(140, () -> MobSystem.wake(p, a));
        t.runAfterDelay(200, () -> {
            int n = count(t, at, b);
            MobSystem.remove(p.server, a);
            MobSystem.remove(p.server, b);
            t.getLevel().getEntitiesOfClass(WkMob.class, new AABB(at).inflate(30)).forEach(Entity::discard);
            leave(p);
            t.assertTrue(n == 1, n + " of the partner stand in the arena");
            t.succeed();
        });
    }
}
