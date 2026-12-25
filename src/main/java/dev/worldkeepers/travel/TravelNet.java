package dev.worldkeepers.travel;

import dev.worldkeepers.Worldkeepers;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class TravelNet {
    private TravelNet() {}

    /** To the client. what: lamps (all of them), open (choose one on the map), name (give the Home Lamp one). */
    public record News(String what, CompoundTag tag) implements CustomPacketPayload {
        public static final Type<News> TYPE = new Type<>(Worldkeepers.id("travel"));
        public static final StreamCodec<RegistryFriendlyByteBuf, News> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeUtf(p.what, 16);
            buf.writeNbt(p.tag);
        }, buf -> new News(buf.readUtf(16), buf.readNbt()));

        @Override
        public Type<News> type() {
            return TYPE;
        }
    }

    /** From the client. what: go, name, goal (navigate there), or pin, call, color, drop, share for a pin. */
    public record Ask(String what, CompoundTag tag) implements CustomPacketPayload {
        public static final Type<Ask> TYPE = new Type<>(Worldkeepers.id("travel_ask"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Ask> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeUtf(p.what, 16);
            buf.writeNbt(p.tag);
        }, buf -> {
            String what = buf.readUtf(16);
            CompoundTag tag = buf.readNbt();
            return new Ask(what, tag == null ? new CompoundTag() : tag);
        });

        @Override
        public Type<Ask> type() {
            return TYPE;
        }
    }

    static void init() {
        PayloadTypeRegistry.playS2C().register(News.TYPE, News.CODEC);
        PayloadTypeRegistry.playC2S().register(Ask.TYPE, Ask.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Ask.TYPE, (a, ctx) -> {
            if (a.what().equals("go") || a.what().equals("name")) Waystations.ask(ctx.player(), a.what(), a.tag());
            else Pins.ask(ctx.player(), a.what(), a.tag());
        });
    }
}
