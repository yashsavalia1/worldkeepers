package dev.worldkeepers.gear;

import dev.worldkeepers.Worldkeepers;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class GearNet {
    private GearNet() {}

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
        PayloadTypeRegistry.playS2C().register(Careful.TYPE, Careful.CODEC);
    }
}
