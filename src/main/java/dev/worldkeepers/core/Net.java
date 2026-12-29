package dev.worldkeepers.core;

import dev.worldkeepers.Worldkeepers;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;
import java.util.Set;

/** Core server-to-client effects. Use {@link Fx} instead of sending these by hand. */
public final class Net {
    private Net() {}

    /** Never sent. Its name carries the version, so a server knows it before a game with other blocks breaks on them. */
    public record Pack() implements CustomPacketPayload {
        public static final String VERSION = FabricLoader.getInstance().getModContainer(Worldkeepers.ID).orElseThrow().getMetadata().getVersion().getFriendlyString().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "_");
        public static final Type<Pack> TYPE = new Type<>(Worldkeepers.id("pack/" + VERSION));
        public static final StreamCodec<FriendlyByteBuf, Pack> CODEC = StreamCodec.unit(new Pack());

        @Override
        public Type<Pack> type() {
            return TYPE;
        }
    }

    /** The oldest version with all the names of blocks, items and creatures of this one. Raise it to the new version when a name is added. */
    static final String SINCE = "0.4.4";

    /** What a player reads whose game is too old for this server. Null lets them in. heard: the channels of that game. */
    public static String refusal(Set<ResourceLocation> heard, String since) {
        // 0.2.4 was the last version that does not say which one it is.
        String theirs = heard.stream().filter(i -> i.getNamespace().equals(Worldkeepers.ID) && i.getPath().startsWith("pack/")).map(i -> i.getPath().substring(5)).findFirst().orElse("0.2.4");
        if (theirs.equals(Pack.VERSION)) return null;
        try {
            if (Version.parse(theirs).compareTo(Version.parse(since)) >= 0) return null;
        } catch (VersionParsingException e) {
            return null;
        }
        return "This server plays a newer Worldkeepers, version " + Pack.VERSION + ".\nYour game has " + (heard.contains(Worldkeepers.id("pack/" + theirs)) ? "version " + theirs : "version 0.2.4 or an older one") + ".\n\nUpdate Worldkeepers and join again.\nYour own worlds and your progress here are safe.";
    }

    public record Popup(Vec3 pos, String text, int color, float scale) implements CustomPacketPayload {
        public static final Type<Popup> TYPE = new Type<>(Worldkeepers.id("popup"));

        /** A packet that cannot be written throws the player out, so a missing word becomes an empty one. */
        public Popup {
            text = text == null ? "" : text;
        }

        public static final StreamCodec<RegistryFriendlyByteBuf, Popup> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeVec3(p.pos);
            buf.writeUtf(p.text);
            buf.writeInt(p.color);
            buf.writeFloat(p.scale);
        }, buf -> new Popup(buf.readVec3(), buf.readUtf(), buf.readInt(), buf.readFloat()));

        @Override
        public Type<Popup> type() {
            return TYPE;
        }
    }

    /** What one of the player's own hits took. small: burning, poison and the like. */
    public record Dealt(int entity, float amount, boolean small) implements CustomPacketPayload {
        public static final Type<Dealt> TYPE = new Type<>(Worldkeepers.id("dealt"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Dealt> CODEC = StreamCodec.of((buf, d) -> {
            buf.writeVarInt(d.entity);
            buf.writeFloat(d.amount);
            buf.writeBoolean(d.small);
        }, buf -> new Dealt(buf.readVarInt(), buf.readFloat(), buf.readBoolean()));

        @Override
        public Type<Dealt> type() {
            return TYPE;
        }
    }

    public record Shake(float intensity, int ticks) implements CustomPacketPayload {
        public static final Type<Shake> TYPE = new Type<>(Worldkeepers.id("shake"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Shake> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeFloat(p.intensity);
            buf.writeVarInt(p.ticks);
        }, buf -> new Shake(buf.readFloat(), buf.readVarInt()));

        @Override
        public Type<Shake> type() {
            return TYPE;
        }
    }

    public record Flash(int argb, int ticks) implements CustomPacketPayload {
        public static final Type<Flash> TYPE = new Type<>(Worldkeepers.id("flash"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Flash> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeInt(p.argb);
            buf.writeVarInt(p.ticks);
        }, buf -> new Flash(buf.readInt(), buf.readVarInt()));

        @Override
        public Type<Flash> type() {
            return TYPE;
        }
    }

    /** Empty id stops the music. */
    public record Music(String sound) implements CustomPacketPayload {
        public static final Type<Music> TYPE = new Type<>(Worldkeepers.id("music"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Music> CODEC = StreamCodec.of(
                (buf, p) -> buf.writeUtf(p.sound), buf -> new Music(buf.readUtf()));

        @Override
        public Type<Music> type() {
            return TYPE;
        }
    }

    public record Tint(int argb) implements CustomPacketPayload {
        public static final Type<Tint> TYPE = new Type<>(Worldkeepers.id("tint"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Tint> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeInt(p.argb);
        }, buf -> new Tint(buf.readInt()));

        @Override
        public Type<Tint> type() {
            return TYPE;
        }
    }

    public record Gauge(float value, String note) implements CustomPacketPayload {
        public static final Type<Gauge> TYPE = new Type<>(Worldkeepers.id("gauge"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Gauge> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeFloat(p.value);
            buf.writeUtf(p.note);
        }, buf -> new Gauge(buf.readFloat(), buf.readUtf()));

        @Override
        public Type<Gauge> type() {
            return TYPE;
        }
    }

    public record FactSync(java.util.Map<String, String> values) implements CustomPacketPayload {
        public static final Type<FactSync> TYPE = new Type<>(Worldkeepers.id("factsync"));
        public static final StreamCodec<RegistryFriendlyByteBuf, FactSync> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeMap(p.values, (b, s) -> b.writeUtf(s), (b, s) -> b.writeUtf(s));
        }, buf -> new FactSync(buf.readMap(b -> b.readUtf(), b -> b.readUtf())));

        @Override
        public Type<FactSync> type() {
            return TYPE;
        }
    }

    public record KeeperSync(net.minecraft.nbt.CompoundTag tag) implements CustomPacketPayload {
        public static final Type<KeeperSync> TYPE = new Type<>(Worldkeepers.id("keepersync"));
        public static final StreamCodec<RegistryFriendlyByteBuf, KeeperSync> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeNbt(p.tag);
        }, buf -> new KeeperSync(buf.readNbt()));

        @Override
        public Type<KeeperSync> type() {
            return TYPE;
        }
    }

    public static void init() {
        PayloadTypeRegistry.configurationS2C().register(Pack.TYPE, Pack.CODEC);
        // Before Fabric compares the blocks and throws the player out with a list of names.
        var first = Worldkeepers.id("pack");
        ServerConfigurationConnectionEvents.BEFORE_CONFIGURE.addPhaseOrdering(first, Event.DEFAULT_PHASE);
        ServerConfigurationConnectionEvents.BEFORE_CONFIGURE.register(first, (handler, server) -> {
            String no = refusal(ServerConfigurationNetworking.getSendable(handler), SINCE);
            if (no != null) handler.disconnect(Component.literal(no));
        });
        PayloadTypeRegistry.playS2C().register(Popup.TYPE, Popup.CODEC);
        PayloadTypeRegistry.playS2C().register(Dealt.TYPE, Dealt.CODEC);
        PayloadTypeRegistry.playS2C().register(Shake.TYPE, Shake.CODEC);
        PayloadTypeRegistry.playS2C().register(Flash.TYPE, Flash.CODEC);
        PayloadTypeRegistry.playS2C().register(Music.TYPE, Music.CODEC);
        PayloadTypeRegistry.playS2C().register(Tint.TYPE, Tint.CODEC);
        PayloadTypeRegistry.playS2C().register(Gauge.TYPE, Gauge.CODEC);
        PayloadTypeRegistry.playS2C().register(FactSync.TYPE, FactSync.CODEC);
        PayloadTypeRegistry.playS2C().register(KeeperSync.TYPE, KeeperSync.CODEC);
    }
}
