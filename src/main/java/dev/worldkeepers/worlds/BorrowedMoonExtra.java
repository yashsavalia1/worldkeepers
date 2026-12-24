package dev.worldkeepers.worlds;

import com.mojang.math.Transformation;
import dev.worldkeepers.core.Sched;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;

/** Pictures of blocks that move, for the extra weapons of the Moon. */
public final class BorrowedMoonExtra {
    private static final Set<UUID> SCENERY = new HashSet<>();

    private BorrowedMoonExtra() {}

    static void init() {
        // Made anew every time. One that loads a second time comes from the disk.
        ServerEntityEvents.ENTITY_LOAD.register((e, level) -> {
            if (e.getTags().contains("wk_moon_scenery") && !SCENERY.remove(e.getUUID())) Sched.in(1, e::discard);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> SCENERY.clear());
    }

    /** A block without substance. It stands at "at" and is drawn moved, turned and scaled from there. */
    public static Entity display(ServerLevel level, Vec3 at, BlockState state, Vector3f move, Quaternionf turn, Vector3f scale, float range) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:block_display");
        tag.put("block_state", NbtUtils.writeBlockState(state));
        tag.put("transformation", Transformation.EXTENDED_CODEC.encodeStart(NbtOps.INSTANCE, new Transformation(move, turn, scale, null)).getOrThrow());
        tag.putFloat("view_range", range);
        tag.putInt("teleport_duration", 2);
        CompoundTag light = new CompoundTag();
        light.putInt("sky", 15);
        light.putInt("block", 9);
        tag.put("brightness", light);
        Entity e = EntityType.loadEntityRecursive(tag, level, x -> {
            x.moveTo(at.x, at.y, at.z, 0, 0);
            return x;
        });
        if (e == null) return null;
        e.addTag("wk_moon_scenery");
        SCENERY.add(e.getUUID());
        level.addFreshEntity(e);
        return e;
    }

    static void drop(Entity e) {
        SCENERY.remove(e.getUUID());
        e.discard();
    }

    /** Lifts a picture of the ground, for as long as it takes to be sorry. */
    static void square(ServerLevel level, Vec3 at, int r, int ticks) {
        List<Entity> all = new ArrayList<>();
        BlockPos c = BlockPos.containing(at.x, at.y - .5, at.z);
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            BlockState s = level.getBlockState(c.offset(x, 0, z));
            if (s.isAir() || !s.getFluidState().isEmpty()) continue;
            Entity e = display(level, Vec3.atLowerCornerOf(c.offset(x, 0, z)), s, new Vector3f(), new Quaternionf(), new Vector3f(1.001f), 1);
            if (e != null) all.add(e);
        }
        Sched.repeat(ticks, 1, i -> {
            double y = Math.sin(Math.PI * Math.min(1, i / (ticks - 4.0)));
            for (Entity e : all) e.setPos(e.getX(), c.getY() + .02 + y * 4, e.getZ());
            if (i == ticks - 1) all.forEach(BorrowedMoonExtra::drop);
        });
    }
}
