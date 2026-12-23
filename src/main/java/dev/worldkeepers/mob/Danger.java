package dev.worldkeepers.mob;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Fx;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/** Shapes on the ground that fill up until the hit lands. Free for every custom attack. All methods return an id for {@link #clear}. */
public final class Danger {
    public static final int RING = 0, LINE = 1, CONE = 2, SPOTS = 3, SAFE = 4, WAVE = 5, BEAM = 6;
    static int next;
    /** Tests see here what players see. */
    static BiConsumer<ServerLevel, Shape> watch = (level, shape) -> {};

    private Danger() {}

    /** attach: an entity the shape follows (its yaw too, except rings), or -1. a, b: radius or length, and width, angle or speed. hold: ticks it stays after it is full. */
    public record Shape(int id, int kind, int attach, List<Vec3> at, float yaw, float a, float b, int color, int total, int hold, String look) implements CustomPacketPayload {
        public static final Type<Shape> TYPE = new Type<>(Worldkeepers.id("danger"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Shape> CODEC = StreamCodec.of((buf, s) -> {
            buf.writeVarInt(s.id);
            buf.writeByte(s.kind);
            buf.writeVarInt(s.attach + 1);
            buf.writeCollection(s.at, (b, v) -> b.writeVec3(v));
            buf.writeFloat(s.yaw);
            buf.writeFloat(s.a);
            buf.writeFloat(s.b);
            buf.writeInt(s.color);
            buf.writeVarInt(s.total);
            buf.writeVarInt(s.hold);
            buf.writeUtf(s.look);
        }, buf -> new Shape(buf.readVarInt(), buf.readByte(), buf.readVarInt() - 1, buf.readCollection(ArrayList::new, b -> b.readVec3()), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readInt(), buf.readVarInt(), buf.readVarInt(), buf.readUtf()));

        @Override
        public Type<Shape> type() {
            return TYPE;
        }
    }

    /** A line of speech above a head. */
    public record Speech(int entity, String text, int ticks) implements CustomPacketPayload {
        public static final Type<Speech> TYPE = new Type<>(Worldkeepers.id("speech"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Speech> CODEC = StreamCodec.of((buf, s) -> {
            buf.writeVarInt(s.entity);
            buf.writeUtf(s.text);
            buf.writeVarInt(s.ticks);
        }, buf -> new Speech(buf.readVarInt(), buf.readUtf(), buf.readVarInt()));

        @Override
        public Type<Speech> type() {
            return TYPE;
        }
    }

    static int show(ServerLevel level, int id, int kind, Entity attach, List<Vec3> at, double yaw, double a, double b, int color, int total, int hold, String look) {
        int use = id >= 0 ? id : (next = next + 1 & 0xFFFFFFF);
        send(level, at.getFirst(), 72, new Shape(use, kind, attach == null ? -1 : attach.getId(), at, (float) yaw, (float) a, (float) b, color, total, hold, look));
        return use;
    }

    public static int ring(ServerLevel level, Vec3 center, double radius, int ticks, int color) {
        return show(level, -1, RING, null, List.of(center), 0, radius, 0, color, ticks, 0, "");
    }

    public static int line(ServerLevel level, Vec3 from, double yaw, double length, double width, int ticks, int color) {
        return show(level, -1, LINE, null, List.of(from), yaw, length, width, color, ticks, 0, "");
    }

    public static int cone(ServerLevel level, Vec3 from, double yaw, double length, double angle, int ticks, int color) {
        return show(level, -1, CONE, null, List.of(from), yaw, length, angle, color, ticks, 0, "");
    }

    public static int spots(ServerLevel level, List<Vec3> spots, double radius, int ticks, int color) {
        return show(level, -1, SPOTS, null, spots, 0, radius, 0, color, ticks, 0, "");
    }

    /** A ring that runs outward at speed blocks per tick. Only the picture. */
    public static int wave(ServerLevel level, Vec3 center, double radius, double speed, int color) {
        return show(level, -1, WAVE, null, List.of(center), 0, radius, speed, color, (int) (radius / speed), 0, "");
    }

    public static void clear(ServerLevel level, Vec3 near, int id) {
        send(level, near, 96, new Shape(id, 0, -1, List.of(near), 0, 0, 0, 0, 0, 0, ""));
    }

    private static void send(ServerLevel level, Vec3 near, double r, Shape s) {
        Fx.near(level, near, r, s);
        watch.accept(level, s);
    }
}
