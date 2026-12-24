package dev.worldkeepers.portal;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** The Throne of All Worlds: sit down, choose a world, be there. */
public final class Throne {
    public static final String ID = "empty_throne:world_throne";
    private static final String SEAT = "wk_throne_seat";

    private record Sitting(ServerPlayer player, BlockPos throne, Vec3 before) {}

    private static final Map<Entity, Sitting> SEATS = new HashMap<>();

    /** Set by the client. */
    public static Runnable screen = () -> {};

    private Throne() {}

    public record Go(String ns) implements CustomPacketPayload {
        public static final Type<Go> TYPE = new Type<>(Worldkeepers.id("throne_go"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Go> CODEC = StreamCodec.of((buf, g) -> buf.writeUtf(g.ns, 64), buf -> new Go(buf.readUtf(64)));

        @Override
        public Type<Go> type() {
            return TYPE;
        }
    }

    public static boolean is(Level level, BlockPos pos) {
        return BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).toString().equals(ID);
    }

    public static boolean sit(ServerPlayer p, BlockPos pos) {
        if (p.isPassenger() || SEATS.values().stream().anyMatch(s -> s.throne.equals(pos) && s.player.level() == p.level())) return false;
        Entity seat = new Display.BlockDisplay(EntityType.BLOCK_DISPLAY, p.serverLevel());
        var state = p.level().getBlockState(pos);
        float yaw = state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? state.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot() : p.getYRot() + 180;
        seat.moveTo(pos.getX() + .5, pos.getY() + .55, pos.getZ() + .5, yaw, 0);
        seat.addTag(SEAT);
        SEATS.put(seat, new Sitting(p, pos, p.position()));
        p.serverLevel().addFreshEntity(seat);
        p.connection.teleport(seat.getX(), seat.getY(), seat.getZ(), yaw, 0);
        return p.startRiding(seat, true);
    }

    public static boolean go(ServerPlayer p, String ns) {
        Entity seat = p.getVehicle();
        if (seat == null || !SEATS.containsKey(seat) || !Design.section("worlds").has(ns) || !p.isCreative() && !Portals.been(p, ns)) return false;
        SEATS.remove(seat);
        p.stopRiding();
        seat.discard();
        WorldSystem.warp(p, ns);
        return true;
    }

    static void init() {
        PayloadTypeRegistry.playC2S().register(Go.TYPE, Go.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Go.TYPE, (g, ctx) -> go(ctx.player(), g.ns));
        UseBlockCallback.EVENT.register(Portals.FIRST, (player, level, hand, hit) -> {
            if (hand != InteractionHand.MAIN_HAND || player.isSpectator() || player.isSecondaryUseActive() || !is(level, hit.getBlockPos())) return InteractionResult.PASS;
            if (player instanceof ServerPlayer p) sit(p, hit.getBlockPos());
            else if (!player.isPassenger()) screen.run();
            return InteractionResult.SUCCESS;
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> SEATS.entrySet().removeIf(e -> {
            Entity seat = e.getKey();
            Sitting s = e.getValue();
            if (seat.isVehicle() && is(seat.level(), s.throne)) return false;
            s.player.stopRiding();
            seat.discard();
            if (s.player.level() == seat.level() && s.player.isAlive() && s.player.position().closerThan(seat.position(), 3)) s.player.teleportTo(s.before.x, s.before.y, s.before.z);
            return true;
        }));
        // One that was saved together with its player.
        ServerEntityEvents.ENTITY_LOAD.register((e, level) -> {
            if (e.getTags().contains(SEAT) && !SEATS.containsKey(e)) e.discard();
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> SEATS.clear());
    }
}
