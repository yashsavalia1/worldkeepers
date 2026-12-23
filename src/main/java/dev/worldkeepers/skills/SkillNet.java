package dev.worldkeepers.skills;

import dev.worldkeepers.Worldkeepers;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

public final class SkillNet {
    private SkillNet() {}

    /** Client to server. what: slot, buy, undo, reset, class, bar, ability, pick. */
    public record Act(String what, String arg, int n) implements CustomPacketPayload {
        public static final Type<Act> TYPE = new Type<>(Worldkeepers.id("skill_act"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Act> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeUtf(p.what, 16);
            buf.writeUtf(p.arg, 64);
            buf.writeVarInt(p.n);
        }, buf -> new Act(buf.readUtf(16), buf.readUtf(64), buf.readVarInt()));

        @Override
        public Type<Act> type() {
            return TYPE;
        }
    }

    /**
     * Something drawn into the world: circle, cage, dome, line, mark, text, box, road. The same id again replaces it, ticks 0 removes it.
     * entity 0 = none, else a and b are relative to its feet.
     */
    public record Shape(int id, String kind, int entity, Vec3 a, Vec3 b, float r, int color, int ticks, String text) implements CustomPacketPayload {
        public static final Type<Shape> TYPE = new Type<>(Worldkeepers.id("skill_shape"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Shape> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeVarInt(p.id);
            buf.writeUtf(p.kind);
            buf.writeVarInt(p.entity);
            buf.writeVec3(p.a);
            buf.writeVec3(p.b);
            buf.writeFloat(p.r);
            buf.writeInt(p.color);
            buf.writeVarInt(p.ticks);
            buf.writeUtf(p.text);
        }, buf -> new Shape(buf.readVarInt(), buf.readUtf(), buf.readVarInt(), buf.readVec3(), buf.readVec3(), buf.readFloat(), buf.readInt(), buf.readVarInt(), buf.readUtf()));

        @Override
        public Type<Shape> type() {
            return TYPE;
        }
    }

    /** kind: cool (id cannot be used), run (id is at work, a golden bar), slow (hit stop for ticks milliseconds), open (id is a screen). */
    public record Bar(String kind, String id, int ticks) implements CustomPacketPayload {
        public static final Type<Bar> TYPE = new Type<>(Worldkeepers.id("skill_bar"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Bar> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeUtf(p.kind);
            buf.writeUtf(p.id);
            buf.writeVarInt(p.ticks);
        }, buf -> new Bar(buf.readUtf(), buf.readUtf(), buf.readVarInt()));

        @Override
        public Type<Bar> type() {
            return TYPE;
        }
    }

    static void init() {
        PayloadTypeRegistry.playC2S().register(Act.TYPE, Act.CODEC);
        PayloadTypeRegistry.playS2C().register(Shape.TYPE, Shape.CODEC);
        PayloadTypeRegistry.playS2C().register(Bar.TYPE, Bar.CODEC);
    }
}
