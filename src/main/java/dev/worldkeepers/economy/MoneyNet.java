package dev.worldkeepers.economy;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Fx;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Purse and shops, one message each way. */
public final class MoneyNet {
    private MoneyNet() {}

    /** sum {all, purse}, purse (the same, and the Purse opens), shop. */
    public record Out(String kind, String json) implements CustomPacketPayload {
        public static final Type<Out> TYPE = new Type<>(Worldkeepers.id("money"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Out> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeUtf(p.kind);
            buf.writeUtf(p.json);
        }, buf -> new Out(buf.readUtf(), buf.readUtf()));

        @Override
        public Type<Out> type() {
            return TYPE;
        }
    }

    /** buy, sell: i is the row, n how often. trade: the same for a swap. out: i is the kind of mark, n how many. in: all marks into the Purse. close: the shop. */
    public record In(String kind, int i, int n) implements CustomPacketPayload {
        public static final Type<In> TYPE = new Type<>(Worldkeepers.id("money_in"));
        public static final StreamCodec<RegistryFriendlyByteBuf, In> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeUtf(p.kind, 16);
            buf.writeVarInt(p.i);
            buf.writeVarInt(p.n);
        }, buf -> new In(buf.readUtf(16), buf.readVarInt(), buf.readVarInt()));

        @Override
        public Type<In> type() {
            return TYPE;
        }
    }

    static void init() {
        PayloadTypeRegistry.playS2C().register(Out.TYPE, Out.CODEC);
        PayloadTypeRegistry.playC2S().register(In.TYPE, In.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(In.TYPE, (m, ctx) -> {
            ServerPlayer p = ctx.player();
            if (!p.isAlive() || p.isSpectator()) return;
            switch (m.kind) {
                case "buy" -> Shops.buy(p, m.i, m.n);
                case "sell" -> Shops.sell(p, m.i, m.n);
                case "trade" -> Shops.trade(p, m.i, m.n);
                case "out" -> Purse.takeOut(p, m.i, m.n);
                case "in" -> Purse.putIn(p);
                case "close" -> Shops.close(p);
                default -> {}
            }
        });
    }

    static void send(ServerPlayer p, String kind, JsonObject o) {
        Fx.send(p, new Out(kind, o.toString()));
    }
}
