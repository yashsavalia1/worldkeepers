package dev.worldkeepers.events;

import dev.worldkeepers.Worldkeepers;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** The stretch of a trail that is open now, or no points for none. Every client finds the ground under the prints itself. shape: 0 hoof, 1 boot, 2 post, 3 paw, 4 bird, 5 puddle, 6 leaf. */
public record Tracks(String ns, int color, int shape, List<Vec3> path) implements CustomPacketPayload {
    public static final Type<Tracks> TYPE = new Type<>(Worldkeepers.id("event_tracks"));
    static final Tracks NONE = new Tracks("", 0, 0, List.of());
    public static final StreamCodec<RegistryFriendlyByteBuf, Tracks> CODEC = StreamCodec.of((buf, t) -> {
        buf.writeUtf(t.ns);
        buf.writeInt(t.color);
        buf.writeVarInt(t.shape);
        buf.writeVarInt(t.path.size());
        t.path.forEach(buf::writeVec3);
    }, buf -> {
        String ns = buf.readUtf();
        int color = buf.readInt(), shape = buf.readVarInt(), n = Math.min(512, buf.readVarInt());
        List<Vec3> path = new ArrayList<>();
        for (int i = 0; i < n; i++) path.add(buf.readVec3());
        return new Tracks(ns, color, shape, path);
    });

    static void init() {
        PayloadTypeRegistry.playS2C().register(TYPE, CODEC);
    }

    @Override
    public Type<Tracks> type() {
        return TYPE;
    }
}
