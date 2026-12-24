package dev.worldkeepers.boss;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Fx;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** See-through pictures of an item in the air: what an altar or a closed door wants. Not saved, whoever needs one says so again when somebody is near. */
public final class Pictures {
    /** A client forgets a picture this many ticks after it last heard of it. */
    public static final int STAYS = 30;
    private static final int EVERY = 10;
    private static final double FAR = 48;

    private record Shown(ResourceKey<Level> level, Vec3 at, ItemStack stack) {}

    /** An empty stack takes it away. */
    public record Picture(String id, Vec3 at, ItemStack stack) implements CustomPacketPayload {
        public Picture {
            if (stack == null) stack = ItemStack.EMPTY;
        }

        public static final Type<Picture> TYPE = new Type<>(Worldkeepers.id("picture"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Picture> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeUtf(p.id);
            buf.writeVec3(p.at);
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, p.stack);
        }, buf -> new Picture(buf.readUtf(), buf.readVec3(), ItemStack.OPTIONAL_STREAM_CODEC.decode(buf)));

        @Override
        public Type<Picture> type() {
            return TYPE;
        }
    }

    private static final Map<String, Shown> ALL = new HashMap<>();

    private Pictures() {}

    static void init() {
        PayloadTypeRegistry.playS2C().register(Picture.TYPE, Picture.CODEC);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ALL.clear());
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % EVERY != 0) return;
            for (ServerPlayer p : server.getPlayerList().getPlayers()) ALL.forEach((id, s) -> {
                if (s.level == p.level().dimension() && p.position().closerThan(s.at, FAR)) Fx.send(p, new Picture(id, s.at, s.stack));
            });
        });
    }

    /** Shows it until {@link #hide}. The same id again only moves it. */
    public static void show(ServerLevel level, String id, Vec3 at, ItemStack stack) {
        if (!stack.isEmpty()) ALL.put(id, new Shown(level.dimension(), at, stack.copyWithCount(1)));
    }

    public static void hide(ServerLevel level, String id) {
        Shown s = ALL.remove(id);
        if (s != null) Fx.near(level, s.at, FAR + 16, new Picture(id, s.at, ItemStack.EMPTY));
    }
}
