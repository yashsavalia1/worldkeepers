package dev.worldkeepers.core;

import dev.worldkeepers.Worldkeepers;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;

import java.util.EnumSet;
import java.util.List;

/** The player list (Tab) names the world of everybody who is in another one than you. */
public final class ListNames {
    private ListNames() {}

    public static void init() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> Sched.in(2, () -> send(server)));
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((p, from, to) -> send(p.server));
        ServerPlayerEvents.AFTER_RESPAWN.register((old, now, alive) -> Sched.in(1, () -> send(now.server)));
    }

    private static void send(MinecraftServer server) {
        List<ServerPlayer> all = server.getPlayerList().getPlayers();
        for (ServerPlayer viewer : all) viewer.connection.send(packet(viewer, all));
    }

    /** Written by hand: Minecraft's own constructor gives every viewer the same names. */
    static ClientboundPlayerInfoUpdatePacket packet(ServerPlayer viewer, List<ServerPlayer> all) {
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), viewer.registryAccess());
        buf.writeEnumSet(EnumSet.of(ClientboundPlayerInfoUpdatePacket.Action.UPDATE_DISPLAY_NAME), ClientboundPlayerInfoUpdatePacket.Action.class);
        buf.writeCollection(all, (b, p) -> {
            b.writeUUID(p.getUUID());
            FriendlyByteBuf.writeNullable(buf, name(viewer, p), ComponentSerialization.TRUSTED_STREAM_CODEC);
        });
        return ClientboundPlayerInfoUpdatePacket.STREAM_CODEC.decode(buf);
    }

    /** Null is the plain name. */
    static Component name(ServerPlayer viewer, ServerPlayer p) {
        if (p.level() == viewer.level()) return null;
        String ns = Worldkeepers.ns(p.level()), world = Content.str(Design.world(ns), "name", Content.str(Content.world(ns), "name", ""));
        return world.isEmpty() ? null : PlayerTeam.formatNameForTeam(p.getTeam(), p.getName()).append(Component.literal("  " + world).withStyle(ChatFormatting.GRAY));
    }
}
