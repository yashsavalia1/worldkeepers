package dev.worldkeepers.core;

import dev.worldkeepers.Worldkeepers;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Game feel. All methods are server-side; clients get told. */
public final class Fx {
    private static final Set<ResourceLocation> BROKEN = new HashSet<>();

    private Fx() {}

    /** Comic-book word in the world: "BONK!", "HONK", "EVICTED". */
    public static void popup(ServerLevel level, Vec3 pos, String text, int rgb, float scale) {
        near(level, pos, 64, new Net.Popup(pos, text, rgb, scale));
    }

    public static void popup(ServerLevel level, Vec3 pos, String text, int rgb) {
        popup(level, pos, text, rgb, 1f);
    }

    /** Camera shake that fades with distance. Intensity 1 = solid hit, 3 = nuke. */
    public static void shake(ServerLevel level, Vec3 pos, double radius, float intensity, int ticks) {
        for (ServerPlayer p : PlayerLookup.around(level, pos, radius)) {
            float falloff = (float) (1 - p.position().distanceTo(pos) / radius);
            if (falloff > 0) send(p, new Net.Shake(intensity * falloff, ticks));
        }
    }

    /** Full-screen colour flash, ARGB. */
    public static void flash(ServerPlayer player, int argb, int ticks) {
        send(player, new Net.Flash(argb, ticks));
    }

    /** Loops a music sound event for one player; null stops it. */
    public static void music(ServerPlayer player, @Nullable SoundEvent music) {
        send(player, new Net.Music(music == null ? "" : music.getLocation().toString()));
    }

    public static void title(ServerPlayer player, Component title, Component subtitle, int fadeIn, int stay, int fadeOut) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(fadeIn, stay, fadeOut));
        player.connection.send(new ClientboundSetSubtitleTextPacket(subtitle == null ? Component.empty() : subtitle));
        player.connection.send(new ClientboundSetTitleTextPacket(title == null ? Component.empty() : title));
    }

    public static void sound(Level level, Vec3 pos, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.PLAYERS, volume, pitch);
    }


    public static void ring(ServerLevel level, ParticleOptions particle, Vec3 center, double radius, int count) {
        for (int i = 0; i < count; i++) {
            double a = Math.PI * 2 * i / count;
            level.sendParticles(particle, center.x + Math.cos(a) * radius, center.y, center.z + Math.sin(a) * radius, 1, 0, 0, 0, 0);
        }
    }

    public static void sphere(ServerLevel level, ParticleOptions particle, Vec3 center, double radius, int count) {
        for (int i = 0; i < count; i++) {
            double y = 1 - 2 * (i + 0.5) / count;
            double r = Math.sqrt(1 - y * y);
            double a = i * 2.399963229728653;
            level.sendParticles(particle, center.x + Math.cos(a) * r * radius, center.y + y * radius,
                    center.z + Math.sin(a) * r * radius, 1, 0, 0, 0, 0);
        }
    }

    public static void line(ServerLevel level, ParticleOptions particle, Vec3 from, Vec3 to, double step) {
        Vec3 delta = to.subtract(from);
        int n = Math.max(1, (int) (delta.length() / step));
        for (int i = 0; i <= n; i++) {
            Vec3 p = from.add(delta.scale((double) i / n));
            level.sendParticles(particle, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
    }

    /** Sets velocity and syncs it, players included. */
    public static void launch(Entity entity, Vec3 velocity) {
        entity.setDeltaMovement(velocity);
        entity.hasImpulse = true;
        entity.hurtMarked = true;
        entity.resetFallDistance();
    }

    public static void push(Entity entity, Vec3 delta) {
        launch(entity, entity.getDeltaMovement().add(delta));
    }

    /** Explosion that never breaks blocks. */
    public static void boom(ServerLevel level, @Nullable Entity source, Vec3 pos, float power) {
        level.explode(source, pos.x, pos.y, pos.z, power,
                Level.ExplosionInteraction.NONE);
    }

    /** Coloured veil over the whole screen until told otherwise, ARGB. 0 removes it. */
    public static void tint(ServerPlayer player, int argb) {
        send(player, new Net.Tint(argb));
    }

    /** The bar of the world's rule, and an optional word beside it. */
    public static void gauge(ServerPlayer player, float value, String note) {
        send(player, new Net.Gauge(value, note));
    }

    public static void gauge(ServerPlayer player, float value) {
        gauge(player, value, "");
    }

    public static void near(ServerLevel level, Vec3 pos, double radius, CustomPacketPayload payload) {
        send(PlayerLookup.around(level, pos, radius), payload);
    }

    /** Skips connections that cannot receive the payload, such as gametest mock players. */
    public static void send(ServerPlayer player, CustomPacketPayload payload) {
        send(List.of(player), payload);
    }

    private static void send(Collection<ServerPlayer> players, CustomPacketPayload payload) {
        boolean fits = false;
        for (ServerPlayer p : players) {
            if (!ServerPlayNetworking.canSend(p, payload.type())) continue;
            if (!fits && !(fits = fits(p.registryAccess(), payload))) return;
            ServerPlayNetworking.send(p, payload);
        }
    }

    /** The network throws a player out over a packet that cannot be written: a null, a text or a whole that is too long. Such a one stays here. */
    public static boolean fits(RegistryAccess registries, CustomPacketPayload payload) {
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
        try {
            ClientboundCustomPayloadPacket.GAMEPLAY_STREAM_CODEC.encode(buf, new ClientboundCustomPayloadPacket(payload));
            if (buf.readableBytes() > 1 << 20) throw new IllegalArgumentException(buf.readableBytes() + " bytes");
            return true;
        } catch (RuntimeException e) {
            if (BROKEN.add(payload.type().id())) Worldkeepers.LOG.error("{} cannot be sent", payload.type().id(), e);
            return false;
        } finally {
            buf.release();
        }
    }
}
