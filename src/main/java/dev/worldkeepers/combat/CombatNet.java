package dev.worldkeepers.combat;

import dev.worldkeepers.Worldkeepers;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

public final class CombatNet {
    private CombatNet() {}

    /** The player swings the weapon in the main hand. */
    public record Swing() implements CustomPacketPayload {
        public static final Type<Swing> TYPE = new Type<>(Worldkeepers.id("swing"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Swing> CODEC = StreamCodec.unit(new Swing());

        @Override
        public Type<Swing> type() {
            return TYPE;
        }
    }

    /** The skill of the relic in the main hand. */
    public record Skill() implements CustomPacketPayload {
        public static final Type<Skill> TYPE = new Type<>(Worldkeepers.id("relic_skill"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Skill> CODEC = StreamCodec.unit(new Skill());

        @Override
        public Type<Skill> type() {
            return TYPE;
        }
    }

    /** A jump in the air, see client/combat/Jumps. */
    public record AirJump() implements CustomPacketPayload {
        public static final Type<AirJump> TYPE = new Type<>(Worldkeepers.id("air_jump"));
        public static final StreamCodec<RegistryFriendlyByteBuf, AirJump> CODEC = StreamCodec.unit(new AirJump());

        @Override
        public Type<AirJump> type() {
            return TYPE;
        }
    }

    /** How long a relic (family id) still rests. */
    public record Cool(String relic, int left, int all) implements CustomPacketPayload {
        public static final Type<Cool> TYPE = new Type<>(Worldkeepers.id("relic_cool"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Cool> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeUtf(p.relic);
            buf.writeVarInt(p.left);
            buf.writeVarInt(p.all);
        }, buf -> new Cool(buf.readUtf(), buf.readVarInt(), buf.readVarInt()));

        @Override
        public Type<Cool> type() {
            return TYPE;
        }
    }

    /** Forge work by option key, see {@link Forge}. */
    public record Make(String key) implements CustomPacketPayload {
        public static final Type<Make> TYPE = new Type<>(Worldkeepers.id("make"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Make> CODEC = StreamCodec.of((buf, p) -> buf.writeUtf(p.key), buf -> new Make(buf.readUtf()));

        @Override
        public Type<Make> type() {
            return TYPE;
        }
    }

    /** Accessories from the character screen. from: inventory slot to wear, or -1 to take off. slot -1: first free one. */
    public record Wear(int from, int slot) implements CustomPacketPayload {
        public static final Type<Wear> TYPE = new Type<>(Worldkeepers.id("wear"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Wear> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeVarInt(p.from + 1);
            buf.writeVarInt(p.slot + 1);
        }, buf -> new Wear(buf.readVarInt() - 1, buf.readVarInt() - 1));

        @Override
        public Type<Wear> type() {
            return TYPE;
        }
    }

    public record OpenForge() implements CustomPacketPayload {
        public static final Type<OpenForge> TYPE = new Type<>(Worldkeepers.id("open_forge"));
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenForge> CODEC = StreamCodec.unit(new OpenForge());

        @Override
        public Type<OpenForge> type() {
            return TYPE;
        }
    }

    /** The hit stop: the attacker's picture stands still for a moment. */
    public record Stop(int millis) implements CustomPacketPayload {
        public static final Type<Stop> TYPE = new Type<>(Worldkeepers.id("stop"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Stop> CODEC = StreamCodec.of((buf, p) -> buf.writeVarInt(p.millis), buf -> new Stop(buf.readVarInt()));

        @Override
        public Type<Stop> type() {
            return TYPE;
        }
    }

    /** A player looks like a creature for some ticks. Empty look ends it. */
    public record Shape(int entity, String look, int ticks) implements CustomPacketPayload {
        public static final Type<Shape> TYPE = new Type<>(Worldkeepers.id("shape"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Shape> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeVarInt(p.entity);
            buf.writeUtf(p.look);
            buf.writeVarInt(p.ticks);
        }, buf -> new Shape(buf.readVarInt(), buf.readUtf(), buf.readVarInt()));

        @Override
        public Type<Shape> type() {
            return TYPE;
        }
    }

    /** A drawn shape of light in the world, see {@link Vis}. */
    public record Draw(int kind, Vec3 pos, float yaw, float pitch, float roll, float size, float width, int color, int life) implements CustomPacketPayload {
        public static final Type<Draw> TYPE = new Type<>(Worldkeepers.id("draw"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Draw> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeByte(p.kind);
            buf.writeVec3(p.pos);
            buf.writeFloat(p.yaw);
            buf.writeFloat(p.pitch);
            buf.writeFloat(p.roll);
            buf.writeFloat(p.size);
            buf.writeFloat(p.width);
            buf.writeInt(p.color);
            buf.writeVarInt(p.life);
        }, buf -> new Draw(buf.readByte(), buf.readVec3(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readInt(), buf.readVarInt()));

        @Override
        public Type<Draw> type() {
            return TYPE;
        }
    }

    static void init() {
        PayloadTypeRegistry.playC2S().register(Swing.TYPE, Swing.CODEC);
        PayloadTypeRegistry.playC2S().register(Make.TYPE, Make.CODEC);
        PayloadTypeRegistry.playC2S().register(Skill.TYPE, Skill.CODEC);
        PayloadTypeRegistry.playS2C().register(Cool.TYPE, Cool.CODEC);
        PayloadTypeRegistry.playC2S().register(AirJump.TYPE, AirJump.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(AirJump.TYPE, (j, ctx) -> {
            ServerPlayer p = ctx.player();
            if (!Sets.wears(p, "workshop", 1) && !Sets.wears(p, "borrowed_moon", 4)) return;
            p.fallDistance = 0;
            Strike.puff(p, p.position(), net.minecraft.core.particles.ParticleTypes.CLOUD, 6, .2, .02);
        });
        ServerPlayNetworking.registerGlobalReceiver(Skill.TYPE, (p, ctx) -> Relic.use(ctx.player()));
        PayloadTypeRegistry.playC2S().register(Wear.TYPE, Wear.CODEC);
        PayloadTypeRegistry.playS2C().register(OpenForge.TYPE, OpenForge.CODEC);
        PayloadTypeRegistry.playS2C().register(Stop.TYPE, Stop.CODEC);
        PayloadTypeRegistry.playS2C().register(Shape.TYPE, Shape.CODEC);
        PayloadTypeRegistry.playS2C().register(Draw.TYPE, Draw.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Swing.TYPE, (p, ctx) -> Moves.swing(ctx.player()));
        ServerPlayNetworking.registerGlobalReceiver(Make.TYPE, (p, ctx) -> Forge.make(ctx.player(), p.key));
        ServerPlayNetworking.registerGlobalReceiver(Wear.TYPE, (p, ctx) -> {
            if (p.from < 0) Accessories.unequip(ctx.player(), p.slot);
            else Accessories.equip(ctx.player(), p.from, p.slot);
        });
    }
}
