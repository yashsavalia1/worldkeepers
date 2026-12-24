package dev.worldkeepers.dungeon;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.boss.Bosses;
import dev.worldkeepers.boss.Pictures;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.mob.MobDef;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.world.Spread;
import dev.worldkeepers.world.Spread.Mark;
import dev.worldkeepers.world.Spread.Spot;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Dungeons and places to search that spread over a world on a grid, each put together from rooms. place: "firstmark/cellar", as in design/worlds. Owner: dungeons. */
public final class Dungeons {
    private static final Map<UUID, String> IN = new HashMap<>();

    private Dungeons() {}

    public static void init() {
        WorldSystem.onMark("search", (level, arg, pos, site) -> {
            if (level.getBlockState(pos).canBeReplaced()) level.setBlockAndUpdate(pos, Blocks.BARREL.defaultBlockState());
        });
        WorldSystem.onMark("extra", (level, arg, pos, site) -> WorldSystem.MARKS.get("chest").place(level, "", pos, site));
        WorldSystem.onMark("foe", (level, arg, pos, site) -> {
            if (!MobDef.ALL.containsKey(arg)) return;
            WkMob m = MobSystem.spawn(level, arg, pos);
            if (m != null) m.home(pos);
        });
        WorldSystem.onMark("miniboss", (level, arg, pos, site) -> {
            Spot s = Spread.at(level, pos);
            Mark m = s == null ? null : s.mark(pos);
            if (m == null) return;
            // A small place may say with two corners where its fight stays.
            List<BlockPos> corners = marks(level, pos, "own:arena");
            Bosses.room(level, s.place(), pos, m.room() >= 0 ? s.rooms().get(m.room()).inside() : corners.size() == 2 ? BoundingBox.fromCorners(corners.get(0), corners.get(1)) : s.box());
        });
        Hooks.use("worldkeepers:dungeon_door", (p, level, pos, stack) -> pos != null && unlock(p, level, pos));
        Bosses.WON.add((server, who, place, at) -> {
            ServerPlayer p = server.getPlayerList().getPlayer(who);
            Spot s = p == null ? null : Spread.at(p.serverLevel(), at);
            if (s != null && s.place().equals(place)) finish(p, s);
        });
        PlayerBlockBreakEvents.BEFORE.register((level, p, pos, state, entity) -> {
            if (!(level instanceof ServerLevel l) || p.isCreative()) return true;
            Spot s = Spread.at(l, pos);
            if (s == null) return true;
            Mark m = s.mark(pos);
            boolean find = m != null && (Finds.chest(m.key()) || m.key().equals("search")), shut = !find && (s.rooms().stream().anyMatch(r -> r.box().isInside(Spread.awake(l, pos))) && closed(l, s) || gated(l, s) && s.rooms().getLast().box().isInside(Spread.awake(l, pos)));
            if (find || shut) p.displayClientMessage(Component.literal(find ? "It stays. Others will look inside too." : "The walls are too hard. Open the door first."), true);
            return !find && !shut;
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            IN.remove(handler.player.getUUID());
            Finds.forget(handler.player.getUUID());
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> IN.clear());
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 10 == 0) for (ServerPlayer p : server.getPlayerList().getPlayers()) if (!p.isSpectator()) tick(p);
        });
    }

    private static void tick(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Spread.warm(level, p.blockPosition());
        Spot in = Spread.at(level, p.blockPosition());
        String now = in == null ? zone(level, p.blockPosition()) : in.place(), old = IN.put(p.getUUID(), now);
        if (!now.isEmpty() && !now.equals(old)) {
            Hooks.signal(p, "place:" + now);
            JsonObject plan = Spread.design(now);
            int set = Content.integer(plan, "level", 0);
            if (Content.str(plan, "kind", "").equals("dungeon") && set > 0) p.displayClientMessage(Component.literal(Content.str(plan, "name", "") + "  ·  good with your set at level " + set), true);
        }
        for (Spot s : Spread.around(level, p.blockPosition(), 24)) {
            Finds.shimmer(p, s);
            pictures(level, s);
        }
    }

    /** Some places of the plan are a whole piece of land. */
    private static String zone(ServerLevel level, BlockPos pos) {
        JsonObject z = WorldSystem.zone(level, pos);
        String place = z == null ? "" : Content.str(z, "id", "").replace(':', '/');
        return Spread.design(place).size() == 0 ? "" : place;
    }

    // ------------------------------------------------------------ doors

    private static Block door() {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse("worldkeepers:dungeon_door"));
    }

    /** The door in the waking half, and in the dream of a world that has one. */
    private static List<BlockPos> sides(ServerLevel level, BlockPos pos) {
        int far = WorldSystem.mirror(Worldkeepers.ns(level));
        return far == 0 ? List.of(pos) : List.of(pos, pos.east(far));
    }

    /** Whether its door still needs a key. Before its chunk exists it does. */
    public static boolean closed(ServerLevel level, Spot s) {
        if (!s.lock()) return false;
        List<BlockPos> loaded = sides(level, s.door()).stream().filter(level::isLoaded).toList();
        return loaded.isEmpty() || loaded.stream().anyMatch(d -> level.getBlockState(d).is(door()));
    }

    /** Whether the block before the miniboss still stands. */
    public static boolean gated(ServerLevel level, Spot s) {
        if (s.gate() == null) return false;
        Block gate = WorldSystem.state(s.gateBlock()).getBlock();
        return sides(level, s.gate()).stream().filter(level::isLoaded).anyMatch(d -> level.getBlockState(d).is(gate));
    }

    /** Shows what one needs at the first door, on the side one comes from. */
    private static void pictures(ServerLevel level, Spot s) {
        if (s.door() == null) return;
        List<String> need = Content.strings(Spread.design(s.place()), "need"), keys = Spread.keys(s.place());
        boolean shut = closed(level, s);
        Direction out = s.out(), side = out.getClockWise();
        for (BlockPos d : sides(level, s.door())) for (int i = 0; i < need.size(); i++) {
            String id = "door:" + s.key() + ":" + d.getX() + ":" + i;
            if (keys.contains(need.get(i)) && !shut) Pictures.hide(level, id);
            else if (level.isLoaded(d)) Pictures.show(level, id, d.getCenter().add(new Vec3(out.step()).scale(-1.1)).add(new Vec3(side.step()).scale(i - (need.size() - 1) / 2.)).add(0, shut ? 0 : 1.9, 0), StorySystem.stack(need.get(i)));
        }
    }

    private static boolean unlock(ServerPlayer p, ServerLevel level, BlockPos pos) {
        Spot s = Spread.at(level, pos);
        if (s == null) return true;
        List<String> missing = Spread.keys(s.place()).stream().filter(k -> StorySystem.count(p, k) < 1).toList();
        if (missing.isEmpty()) return open(p, level, pos);
        p.displayClientMessage(Component.literal("You need: " + String.join(", ", missing.stream().map(k -> StorySystem.stack(k).getHoverName().getString()).toList())), true);
        Fx.sound(level, pos.getCenter(), SoundEvents.CHEST_LOCKED, 1, .8f);
        return true;
    }

    /** Opens the locked door of the place at this position for everybody, key or not. */
    public static boolean open(ServerPlayer p, ServerLevel level, BlockPos near) {
        Spot s = Spread.at(level, near);
        if (s == null || !closed(level, s)) return false;
        for (BlockPos d : sides(level, s.door())) {
            Deque<BlockPos> todo = new ArrayDeque<>(List.of(d));
            while (!todo.isEmpty()) {
                BlockPos q = todo.poll();
                if (!level.getBlockState(q).is(door())) continue;
                level.levelEvent(2001, q, Block.getId(level.getBlockState(q)));
                level.removeBlock(q, false);
                for (Direction o : Direction.values()) todo.add(q.relative(o));
            }
            Fx.sound(level, d.getCenter(), SoundEvents.IRON_DOOR_OPEN, 1, .7f);
            Fx.ring(level, ParticleTypes.WAX_ON, d.getCenter(), 1.5, 24);
        }
        pictures(level, s);
        Hooks.signal(p, "opened:" + s.place());
        return true;
    }

    // ------------------------------------------------------------ what others ask

    /** This player is through with this one. */
    static void finish(ServerPlayer p, Spot s) {
        Keeper.of(p).sub("dungeons").putBoolean("done:" + s.key(), true);
    }

    /** Beaten or emptied: nothing is left here for this player. */
    public static boolean done(ServerPlayer p, Spot s) {
        if (Keeper.of(p).sub("dungeons").getBoolean("done:" + s.key())) return true;
        for (Mark m : s.marks()) if (m.key().equals("miniboss") && Bosses.dead(p.serverLevel(), s.place(), m.at())) return true;
        return false;
    }

    /** The dungeon or place that holds this position, or null. */
    public static Spot at(ServerLevel level, BlockPos pos) {
        return Spread.at(level, pos);
    }

    /** All marks with this key, "own:beam", in the place that holds this position. */
    public static List<BlockPos> marks(ServerLevel level, BlockPos near, String key) {
        Spot s = at(level, near);
        return s == null ? List.of() : s.marks().stream().filter(m -> m.key().equals(key)).map(Mark::at).toList();
    }

    /** The nearest one of a kind, or null. Same answer before its chunks exist. */
    public static BlockPos nearest(ServerLevel level, String place, BlockPos from) {
        Spot s = Spread.nearest(level, place, from, x -> true);
        return s == null ? null : s.at();
    }

    /** The nearest one of a kind this player has not emptied yet, or null. */
    public static BlockPos next(ServerPlayer p, String place) {
        Spot s = Spread.nearest(p.serverLevel(), place, p.blockPosition(), x -> !done(p, x));
        return s == null ? null : s.at();
    }

    /** Whether this player has beaten the miniboss of that kind at least once. */
    public static boolean beaten(ServerPlayer p, String place) {
        return Bosses.wins(p, place) > 0;
    }
}
