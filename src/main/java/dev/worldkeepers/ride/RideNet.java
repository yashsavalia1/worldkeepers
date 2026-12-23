package dev.worldkeepers.ride;

import dev.worldkeepers.Worldkeepers;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

public final class RideNet {
    private RideNet() {}

    /** What the player's own client did. It moves the body, the server knows the rules and tells everybody else. */
    public record Do(String what, String arg, int n, Vec3 at) implements CustomPacketPayload {
        public static final Type<Do> TYPE = new Type<>(Worldkeepers.id("ride_do"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Do> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeUtf(p.what, 16);
            buf.writeUtf(p.arg, 32);
            buf.writeVarInt(p.n);
            buf.writeVec3(p.at);
        }, buf -> new Do(buf.readUtf(16), buf.readUtf(32), buf.readVarInt(), buf.readVec3()));

        @Override
        public Type<Do> type() {
            return TYPE;
        }
    }

    /** How somebody moves right now. target: the creature on the hook, or 0 when it holds a block at {@code at}. */
    public record Pose(int entity, String mode, int level, int tint, int target, Vec3 at) implements CustomPacketPayload {
        public static final Type<Pose> TYPE = new Type<>(Worldkeepers.id("ride_pose"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Pose> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeVarInt(p.entity);
            buf.writeUtf(p.mode, 16);
            buf.writeVarInt(p.level);
            buf.writeInt(p.tint);
            buf.writeVarInt(p.target);
            buf.writeVec3(p.at);
        }, buf -> new Pose(buf.readVarInt(), buf.readUtf(16), buf.readVarInt(), buf.readInt(), buf.readVarInt(), buf.readVec3()));

        @Override
        public Type<Pose> type() {
            return TYPE;
        }
    }

    static void init() {
        PayloadTypeRegistry.playC2S().register(Do.TYPE, Do.CODEC);
        PayloadTypeRegistry.playS2C().register(Pose.TYPE, Pose.CODEC);
    }
}
