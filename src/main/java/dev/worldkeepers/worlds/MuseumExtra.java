package dev.worldkeepers.worlds;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.dungeon.Dungeons;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Large things that turn in the Clock Museum: the light on top of the lighthouse and the clock hand of the Museum Guard. */
public final class MuseumExtra {
    private static final String TAG = "museum_prop";
    /** Ticks between two steps of the big light, and how far it turns in one. */
    private static final int STEP = 10;
    private static final float SWING = .16f;

    /** Every display by name, with the time until which somebody wants it. */
    private static final Map<String, Display> PROPS = new HashMap<>();
    private static final Map<String, Long> WANTED = new HashMap<>();

    private MuseumExtra() {}

    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            ServerLevel level = Worldkeepers.level(server, "museum");
            if (level == null || level.getGameTime() % 5 != 0) return;
            long now = level.getGameTime();
            if (now % STEP == 0) for (ServerPlayer p : level.players()) shine(level, p, now);
            PROPS.entrySet().removeIf(e -> {
                if (WANTED.getOrDefault(e.getKey(), 0L) > now && !e.getValue().isRemoved()) return false;
                e.getValue().discard();
                WANTED.remove(e.getKey());
                return true;
            });
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            PROPS.clear();
            WANTED.clear();
        });
        // One that was saved with its chunk belongs to nobody.
        ServerEntityEvents.ENTITY_LOAD.register((e, level) -> {
            if (e.getTags().contains(TAG) && !PROPS.containsValue(e)) e.discard();
        });
    }

    /** The light of the next lighthouse turns all day. One sees it from the lawns. */
    private static void shine(ServerLevel level, ServerPlayer p, long now) {
        BlockPos door = Dungeons.nearest(level, "museum/lighthouse", p.blockPosition());
        if (door == null || door.distSqr(p.blockPosition()) > 300 * 300 || !level.isLoaded(door)) return;
        List<BlockPos> lamps = Dungeons.marks(level, door, "own:lamp");
        if (lamps.isEmpty()) return;
        // Four marks stand around the lamp, nine blocks below its middle.
        Vec3 c = lamps.stream().map(BlockPos::getCenter).reduce(Vec3.ZERO, Vec3::add).scale(1.0 / lamps.size()).add(0, 9, 0);
        prop(level, "light" + door.toShortString(), c, "minecraft:yellow_stained_glass", Vec3.ZERO, new Quaternionf().rotateY(now / (float) STEP * SWING), new Vector3f(110, 1.6f, 1.6f), STEP);
    }

    /** One arm of the clock hand, from the middle outwards. */
    static void hand(ServerLevel level, String key, Vec3 mid, Vec3 way) {
        prop(level, key, mid, "museum:gilded_panel", way.scale(12.5).add(0, .4, 0), new Quaternionf().rotationTo(new Vector3f(1, 0, 0), way.toVector3f()), new Vector3f(21, .35f, .9f), 5);
    }

    /**
     * A block as a display. The entity stays at its place, only its transformation changes, and the client fills in the time between.
     * mid: middle of the box, seen from there.
     */
    private static void prop(ServerLevel level, String key, Vec3 at, String block, Vec3 mid, Quaternionf turn, Vector3f size, int ticks) {
        Display d = PROPS.get(key);
        boolean fresh = d == null || d.isRemoved();
        if (fresh) {
            if (!level.isLoaded(BlockPos.containing(at)) || (d = EntityType.BLOCK_DISPLAY.create(level)) == null) return;
            d.addTag(TAG);
            PROPS.put(key, d);
        }
        WANTED.put(key, level.getGameTime() + ticks + 10);
        Vector3f corner = new Vector3f(size).mul(-.5f).rotate(turn).add((float) mid.x, (float) mid.y, (float) mid.z);
        CompoundTag t = d.saveWithoutId(new CompoundTag()), look = new CompoundTag(), bright = new CompoundTag();
        t.put("Pos", doubles(at.x, at.y, at.z));
        t.put("block_state", NbtUtils.writeBlockState(BuiltInRegistries.BLOCK.get(ResourceLocation.parse(block)).defaultBlockState()));
        look.put("translation", floats(corner.x, corner.y, corner.z));
        look.put("left_rotation", floats(turn.x, turn.y, turn.z, turn.w));
        look.put("scale", floats(size.x, size.y, size.z));
        look.put("right_rotation", floats(0, 0, 0, 1));
        t.put("transformation", look);
        t.putInt("interpolation_duration", fresh ? 0 : ticks);
        t.putInt("start_interpolation", 0);
        t.putFloat("view_range", 6);
        bright.putInt("block", 15);
        bright.putInt("sky", 15);
        t.put("brightness", bright);
        d.load(t);
        if (fresh) level.addFreshEntity(d);
    }

    private static ListTag floats(float... all) {
        ListTag t = new ListTag();
        for (float f : all) t.add(FloatTag.valueOf(f));
        return t;
    }

    private static ListTag doubles(double... all) {
        ListTag t = new ListTag();
        for (double f : all) t.add(DoubleTag.valueOf(f));
        return t;
    }
}
