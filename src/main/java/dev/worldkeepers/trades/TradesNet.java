package dev.worldkeepers.trades;

import dev.worldkeepers.Worldkeepers;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

public final class TradesNet {
    public static final int SHIVER = 1, RUN = 2, HEAVE = 4, BIG = 8, HELD = 16, TOW = 32;

    private TradesNet() {}

    /** Opens the smith's page for what is in the hand. */
    public record Open() implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(Worldkeepers.id("trades_open"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = StreamCodec.unit(new Open());

        @Override
        public Type<Open> type() {
            return TYPE;
        }
    }

    /** Somebody's line. state: ordinal of Fishing.State, 0 takes it away. word: what the cork says. */
    public record Line(int who, int state, Vec3 at, float dist, float start, float tension, int strands, int most, int flags, String word) implements CustomPacketPayload {
        public static final Type<Line> TYPE = new Type<>(Worldkeepers.id("trades_line"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Line> CODEC = StreamCodec.of((buf, l) -> {
            buf.writeVarInt(l.who);
            buf.writeByte(l.state);
            buf.writeVec3(l.at);
            buf.writeFloat(l.dist);
            buf.writeFloat(l.start);
            buf.writeFloat(l.tension);
            buf.writeByte(l.strands);
            buf.writeByte(l.most);
            buf.writeByte(l.flags);
            buf.writeUtf(l.word);
        }, buf -> new Line(buf.readVarInt(), buf.readByte(), buf.readVec3(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readByte(), buf.readByte(), buf.readByte(), buf.readUtf()));

        @Override
        public Type<Line> type() {
            return TYPE;
        }
    }

    public record Reel(boolean hold) implements CustomPacketPayload {
        public static final Type<Reel> TYPE = new Type<>(Worldkeepers.id("trades_reel"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Reel> CODEC = StreamCodec.of((buf, r) -> buf.writeBoolean(r.hold), buf -> new Reel(buf.readBoolean()));

        @Override
        public Type<Reel> type() {
            return TYPE;
        }
    }

    /** One piece of the smith's work. "flip" turns the handle over. */
    public record Work(String key) implements CustomPacketPayload {
        public static final Type<Work> TYPE = new Type<>(Worldkeepers.id("trades_work"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Work> CODEC = StreamCodec.of((buf, w) -> buf.writeUtf(w.key, 200), buf -> new Work(buf.readUtf(200)));

        @Override
        public Type<Work> type() {
            return TYPE;
        }
    }

    static void init() {
        PayloadTypeRegistry.playS2C().register(Open.TYPE, Open.CODEC);
        PayloadTypeRegistry.playS2C().register(Line.TYPE, Line.CODEC);
        PayloadTypeRegistry.playC2S().register(Reel.TYPE, Reel.CODEC);
        PayloadTypeRegistry.playC2S().register(Work.TYPE, Work.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Reel.TYPE, (r, ctx) -> Fishing.hold(ctx.player(), r.hold));
        ServerPlayNetworking.registerGlobalReceiver(Work.TYPE, (w, ctx) -> {
            if (w.key.equals("flip")) Smith.flip(ctx.player());
            else Smith.make(ctx.player(), w.key);
        });
    }
}
