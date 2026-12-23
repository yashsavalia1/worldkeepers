package dev.worldkeepers.mob;

import dev.worldkeepers.Worldkeepers;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;

/** A moment of a boss fight as the screen shows it: the entrance with its name card, a new phase, the win. */
public record Show(int kind, int entity, String title, String line, String note, int color, int ticks) implements CustomPacketPayload {
    /** ENTER moves the camera too, NAME is only the card. */
    public static final int ENTER = 0, NAME = 1, PHASE = 2, WIN = 3;
    public static final Type<Show> TYPE = new Type<>(Worldkeepers.id("show"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Show> CODEC = StreamCodec.of((buf, s) -> {
        buf.writeByte(s.kind);
        buf.writeVarInt(s.entity);
        buf.writeUtf(s.title);
        buf.writeUtf(s.line);
        buf.writeUtf(s.note);
        buf.writeInt(s.color);
        buf.writeVarInt(s.ticks);
    }, buf -> new Show(buf.readByte(), buf.readVarInt(), buf.readUtf(), buf.readUtf(), buf.readUtf(), buf.readInt(), buf.readVarInt()));

    private static int slow;
    private static float normal = 20;

    @Override
    public Type<Show> type() {
        return TYPE;
    }

    /** The whole game runs slower for about a second and a half. Only when everybody on the server is part of it. */
    static void slow(MinecraftServer server) {
        if (slow == 0) normal = server.tickRateManager().tickrate();
        slow = 16;
        server.tickRateManager().setTickRate(6);
    }

    static void tick(MinecraftServer server) {
        if (slow <= 0) return;
        if (--slow == 8) server.tickRateManager().setTickRate(Math.min(normal, 12));
        if (slow == 0) server.tickRateManager().setTickRate(normal);
    }

    /** A server that stops in the middle of it must not hand the slow pace to the next save. */
    static void reset() {
        slow = 0;
    }
}
