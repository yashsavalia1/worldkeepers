package dev.worldkeepers.gear;

import dev.worldkeepers.Worldkeepers;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

public final class GearNet {
    private GearNet() {}

    /** Shows blocks through walls for a while. */
    public record Glimpse(List<BlockPos> at, int color, int ticks) implements CustomPacketPayload {
        public static final Type<Glimpse> TYPE = new Type<>(Worldkeepers.id("glimpse"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Glimpse> CODEC = StreamCodec.of((buf, g) -> {
            buf.writeCollection(g.at, (b, p) -> b.writeBlockPos(p));
            buf.writeInt(g.color);
            buf.writeVarInt(g.ticks);
        }, buf -> new Glimpse(buf.readList(b -> b.readBlockPos()), buf.readInt(), buf.readVarInt()));

        @Override
        public Type<Glimpse> type() {
            return TYPE;
        }
    }

    /** Whether the player stands where tools only take one block at a time. */
    public record Careful(boolean on) implements CustomPacketPayload {
        public static final Type<Careful> TYPE = new Type<>(Worldkeepers.id("careful"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Careful> CODEC = StreamCodec.of((buf, c) -> buf.writeBoolean(c.on), buf -> new Careful(buf.readBoolean()));

        @Override
        public Type<Careful> type() {
            return TYPE;
        }
    }

    static void init() {
        PayloadTypeRegistry.playS2C().register(Glimpse.TYPE, Glimpse.CODEC);
        PayloadTypeRegistry.playS2C().register(Careful.TYPE, Careful.CODEC);
    }
}
