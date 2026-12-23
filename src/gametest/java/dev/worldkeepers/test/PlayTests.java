package dev.worldkeepers.test;

import com.google.gson.JsonObject;
import dev.worldkeepers.worlds.FirstmarkExtra;
import java.lang.reflect.Method;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import dev.worldkeepers.combat.CombatSystem;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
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
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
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

    /** The scoop is aimed at a bank just outside a building. Its lump reaches into the wall. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100, batch = "play_scoop")
    public void scoopSparesBuildings(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        ServerPlayer p = player(t, 6, 6);
        BlockPos o = t.absolutePos(new BlockPos(2, 3, 2));
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) level.setBlock(o.offset(x + 1, y, z), Blocks.COBBLESTONE.defaultBlockState(), 2);
        Runnable gone = building(t, o.offset(3, -1, -1), o.offset(5, 1, 1));
        ItemStack s = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("toolbox:staple_iron_pickaxe")));
        s.set(CombatSystem.TIER, 3);
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        boolean took = s.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(o), Direction.WEST, o, false))).consumesAction();
        boolean outside = level.getBlockState(o).isAir(), inside = level.getBlockState(o.offset(2, 0, 0)).is(Blocks.COBBLESTONE);
        gone.run();
        leave(p);
        t.assertTrue(took && outside, "the scoop took nothing");
        t.assertTrue(inside, "it took the wall of a building");
        t.succeed();
    }

    /** Logging out on the Kettle Line. The cars are thrown away when they load again, so the rider must not be left up there. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "play_line", timeoutTicks = 2000)
    public void quittingOnTheLine(GameTestHelper t) {
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        ServerLevel l = BuriedSunTests.world(p.server);
        BlockPos from = WorldSystem.find(p.server, "buried_sun:station_stoke");
        p.teleportTo(l, from.getX() + .5, from.getY(), from.getZ() + .5, 0, 0);
        Hooks.USES.get("buried_sun:ticket").use(p, l, from, ItemStack.EMPTY);
        boolean[] done = {false};
        t.onEachTick(() -> {
            // This server ticks faster than the ground grows, and the train waits for it: make it for real.
            ChunkPos c = p.chunkPosition();
            for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) l.getChunk(c.x + x, c.z + z);
            double far = p.position().distanceTo(Vec3.atBottomCenterOf(from));
            if (done[0] || !p.isPassenger() || far < 25) return;
            done[0] = true;
            ServerPlayConnectionEvents.DISCONNECT.invoker().onPlayDisconnect(p.connection, p.server);
            boolean seated = p.isPassenger();
            double left = p.position().distanceTo(Vec3.atBottomCenterOf(from));
            leave(p);
            t.assertTrue(!seated && left < 8, "left " + (int) left + " blocks out on the line");
            t.succeed();
        });
    }

    /** Halfway up, the player logs out. Says how high above the boarding place they are left. */
    private static void quitHalfway(GameTestHelper t, Consumer<ServerPlayer> board) {
        ServerPlayer p = player(t, 4, 4);
        Vec3 from = p.position();
        t.runAfterDelay(2, () -> board.accept(p));
        t.runAfterDelay(30, () -> {
            double high = p.getY() - from.y;
            ServerPlayConnectionEvents.DISCONNECT.invoker().onPlayDisconnect(p.connection, p.server);
            boolean seated = p.isPassenger();
            double left = p.position().distanceTo(from);
            leave(p);
            t.assertTrue(high > 5, "not under way: " + high);
            t.assertTrue(!seated && left < 3, "left " + (int) left + " blocks from where they boarded");
            t.succeed();
        });
    }

    /** The baskets, the plane and the rocket of the Workshop. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "play_carrier", timeoutTicks = 100)
    public void quittingInTheBasket(GameTestHelper t) {
        quitHalfway(t, p -> {
            try {
                Method go = Class.forName("dev.worldkeepers.worlds.Carrier").getDeclaredMethod("go", ServerPlayer.class, String.class, IntFunction.class, Consumer.class);
                go.setAccessible(true);
                Vec3 a = p.position();
                IntFunction<Vec3> up = i -> a.add(0, i * .5, 0);
                Consumer<ServerPlayer> end = q -> {};
                go.invoke(null, p, "basket", up, end);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    /** The baskets and kerbs of Firstmark. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "play_basket", timeoutTicks = 100)
    public void quittingOnTheFirstmarkRide(GameTestHelper t) {
        quitHalfway(t, p -> {
            Vec3 a = p.position();
            new FirstmarkExtra.Ride(p, Blocks.SPRUCE_PLANKS.defaultBlockState(), 1.6f, i -> a.add(0, i * .5, 0), () -> {});
        });
    }

    /** The drift crate of the Borrowed Moon goes where its rider looks, here straight up. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "play_crate", timeoutTicks = 100)
    public void quittingInTheCrate(GameTestHelper t) {
        quitHalfway(t, p -> {
            p.setXRot(-90);
            Hooks.USES.get("borrowed_moon:crate").use(p, p.serverLevel(), p.blockPosition(), ItemStack.EMPTY);
        });
    }

    /** The bones of the whale swim high over the Museum. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "play_whale", timeoutTicks = 100)
    public void quittingOnTheWhale(GameTestHelper t) {
        quitHalfway(t, p -> {
            try {
                Class<?> ride = Class.forName("dev.worldkeepers.worlds.MuseumExtra$Ride");
                Method start = ride.getDeclaredMethod("start", ServerPlayer.class, ServerLevel.class);
                start.setAccessible(true);
                Field rides = Class.forName("dev.worldkeepers.worlds.MuseumExtra").getDeclaredField("RIDES");
                rides.setAccessible(true);
                Vec3 from = p.position();
                @SuppressWarnings("unchecked") Map<Object, Object> all = (Map<Object, Object>) rides.get(null);
                all.put(p.getUUID(), start.invoke(null, p, p.serverLevel()));
                // Where the whale would have carried them.
                p.stopRiding();
                p.teleportTo(from.x, from.y + 12, from.z);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    /** A boss has grabbed or swallowed somebody who then quits. The boss stays in the world. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "play_grab", timeoutTicks = 200)
    public void grabbedPlayerDoesNotTakeTheBoss(GameTestHelper t) {
        String id = "firstmark:toll_tall";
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
        String a = "firstmark:toll_tall", b = "firstmark:toll_short";
        ServerPlayer p = player(t, 6, 6);
        BlockPos at = t.absolutePos(new BlockPos(2, 2, 2));
        MobSystem.remove(p.server, a);
        MobSystem.remove(p.server, b);
        MobSystem.place(t.getLevel(), a, at);
        MobSystem.place(t.getLevel(), b, at.offset(2, 0, 0));
        t.runAfterDelay(5, () -> MobSystem.wake(p, a));
        // Without mercy, so that it really falls.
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
