package dev.worldkeepers.mob;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;

import java.util.UUID;

/** A survival player without a client. */
public final class Dummy {
    private Dummy() {}

    /** Libraries that miss their half on the client throw players out. This one stays. */
    private static final class Line extends Connection {
        Line() {
            super(PacketFlow.SERVERBOUND);
        }

        @Override
        public void disconnect(Component reason) {}

        @Override
        public void disconnect(DisconnectionDetails details) {}

        @Override
        public void setReadOnly() {}
    }

    /** With 1000 health. Leaves by {@code p.server.getPlayerList().remove(p)}. */
    public static ServerPlayer join(ServerLevel level, String name) {
        return join(level, name, new EmbeddedChannel[1]);
    }

    /** channel[0] is what would go to the client. */
    static ServerPlayer join(ServerLevel level, String name, EmbeddedChannel[] channel) {
        var profile = new GameProfile(UUID.randomUUID(), name);
        ServerPlayer p = new ServerPlayer(level.getServer(), level, profile, ClientInformation.createDefault());
        Connection c = new Line();
        channel[0] = new EmbeddedChannel(c);
        level.getServer().getPlayerList().placeNewPlayer(c, p, CommonListenerCookie.createInitial(profile, false));
        p.setGameMode(GameType.SURVIVAL);
        p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        p.setHealth(1000);
        return p;
    }
}
