package dev.worldkeepers.core;

import dev.worldkeepers.Worldkeepers;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/** Core server-to-client effects. Use {@link Fx} instead of sending these by hand. */
public final class Net {
    private Net() {}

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
        PayloadTypeRegistry.playS2C().register(Popup.TYPE, Popup.CODEC);
        PayloadTypeRegistry.playS2C().register(Shake.TYPE, Shake.CODEC);
        PayloadTypeRegistry.playS2C().register(Flash.TYPE, Flash.CODEC);
        PayloadTypeRegistry.playS2C().register(Music.TYPE, Music.CODEC);
        PayloadTypeRegistry.playS2C().register(Tint.TYPE, Tint.CODEC);
        PayloadTypeRegistry.playS2C().register(Gauge.TYPE, Gauge.CODEC);
        PayloadTypeRegistry.playS2C().register(FactSync.TYPE, FactSync.CODEC);
        PayloadTypeRegistry.playS2C().register(KeeperSync.TYPE, KeeperSync.CODEC);
    }
}
