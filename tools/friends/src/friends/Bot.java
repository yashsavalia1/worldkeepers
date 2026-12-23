package friends;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.impl.networking.server.ServerNetworkingImpl;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;

import java.util.*;

/** A player without a game: a real login and a real save file, but nobody looks. Remembers what the server told it. */
final class Bot {
    static final Map<String, Bot> ALL = new LinkedHashMap<>();
    /** Channel path to the last message, and how many came. */
    final Map<String, CustomPacketPayload> last = new TreeMap<>();
    final Map<String, Integer> count = new TreeMap<>();
    final List<String> chat = new ArrayList<>();
    final EmbeddedChannel channel;
    final Connection connection = new Connection(PacketFlow.SERVERBOUND);
    final String name;

    Bot(MinecraftServer server, String name) {
        this.name = name;
        GameProfile profile = UUIDUtil.createOfflineProfile(name);
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(profile, false);
        ServerPlayer p = server.getPlayerList().getPlayerForLogin(profile, cookie.clientInformation());
        channel = new EmbeddedChannel(connection);
        ALL.put(name, this);
        OPEN = this;
        server.getPlayerList().placeNewPlayer(connection, p, cookie);
        OPEN = null;
        server.getConnection().getConnections().add(connection);
    }

    /** The one that is logging in right now, so that join messages reach it too. */
    static Bot OPEN;

    static void listen(ServerPlayer p) {
        Bot b = ALL.get(p.getScoreboardName());
        if (b == null) return;
        Set<ResourceLocation> can = ServerNetworkingImpl.getAddon(p.connection).getSendableChannels();
        try {
            var f = Class.forName("net.fabricmc.fabric.impl.networking.AbstractChanneledNetworkAddon").getDeclaredField("sendableChannels");
            f.setAccessible(true);
            @SuppressWarnings("unchecked") Set<ResourceLocation> live = (Set<ResourceLocation>) f.get(ServerNetworkingImpl.getAddon(p.connection));
            var types = Class.forName("net.fabricmc.fabric.impl.networking.PayloadTypeRegistryImpl").getField("PLAY_S2C").get(null);
            var map = types.getClass().getDeclaredField("packetTypes");
            map.setAccessible(true);
            ((Map<?, ?>) map.get(types)).keySet().forEach(k -> live.add((ResourceLocation) k));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("cannot listen, had " + can.size(), e);
        }
    }

    ServerPlayer player() {
        return Stage.server.getPlayerList().getPlayerByName(name);
    }

    void leave() {
        connection.disconnect(Component.literal("bye"));
        channel.close();
        connection.handleDisconnection();
        ALL.remove(name);
    }

    /** What a player answers arrives a tick later at the earliest. Within the same tick the server calls it too quick and asks again, for ever. */
    private static final List<Runnable> ANSWERS = new ArrayList<>();

    static void tick() {
        List<Runnable> now = List.copyOf(ANSWERS);
        ANSWERS.clear();
        now.forEach(Runnable::run);
        List.copyOf(ALL.values()).forEach(Bot::drain);
    }

    private void drain() {
        for (Object o; (o = channel.outboundMessages().poll()) != null; ) one(o);
        ServerPlayer p = player();
        if (p == null) ALL.remove(name);
    }

    private void one(Object o) {
        ServerPlayer p = player();
        switch (o) {
            case ClientboundBundlePacket b -> b.subPackets().forEach(this::one);
            case ClientboundKeepAlivePacket k when p != null -> p.connection.handleKeepAlive(new ServerboundKeepAlivePacket(k.getId()));
            case ClientboundPlayerPositionPacket t when p != null -> ANSWERS.add(() -> {
                ServerPlayer q = player();
                if (q == null || q.hasDisconnected()) return;
                q.connection.handleAcceptTeleportPacket(new ServerboundAcceptTeleportationPacket(t.getId()));
                // Without it the server keeps the old chunks awake instead of the new ones.
                q.connection.handleMovePlayer(new ServerboundMovePlayerPacket.PosRot(q.getX(), q.getY(), q.getZ(), q.getYRot(), q.getXRot(), true));
            });
            case ClientboundCustomPayloadPacket c -> {
                String k = c.payload().type().id().getPath();
                last.put(k, c.payload());
                count.merge(k, 1, Integer::sum);
            }
            case ClientboundSystemChatPacket c -> chat.add(c.content().getString());
            case ClientboundSetTitleTextPacket t -> chat.add("TITLE " + t.text().getString());
            case ClientboundDisconnectPacket d -> Stage.OUT.println("FRIENDS kicked " + Stage.GSON.toJson(name + ": " + d.reason().getString()));
            default -> {}
        }
    }
}
