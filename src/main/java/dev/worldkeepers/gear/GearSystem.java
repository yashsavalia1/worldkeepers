package dev.worldkeepers.gear;

import com.mojang.serialization.Codec;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.world.Spread;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;

/** Tools, artifacts and useful things. */
public final class GearSystem {
    private static final Set<UUID> CAREFUL = new HashSet<>();
    /** Set by the client from what the server says. */
    public static boolean carefulHere;

    private GearSystem() {}

    static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("toolbox", path);
    }

    static <T> DataComponentType<T> component(String name, Codec<T> codec, StreamCodec<? super RegistryFriendlyByteBuf, T> stream) {
        return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Worldkeepers.id(name), DataComponentType.<T>builder().persistent(codec).networkSynchronized(stream).build());
    }

    static void say(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }

    public static void init() {
        GearNet.init();
        Artifacts.init();
        Odds.init();
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                Powers.tick(p);
                if (p.tickCount % 10 != 0 || ToolSteps.Kind.of(p.getMainHandItem()) == null) continue;
                boolean on = careful(p, p.blockPosition());
                if (on ? CAREFUL.add(p.getUUID()) : CAREFUL.remove(p.getUUID())) Fx.send(p, new GearNet.Careful(on));
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            CAREFUL.remove(handler.player.getUUID());
            Artifacts.leave(handler.player);
            Odds.leave(handler.player);
            Powers.leave(handler.player);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> CAREFUL.clear());
    }

    /** Inside a place of the story and in a dungeon tools take one block at a time, so that nobody tears down a wall by accident. Ore is ore everywhere. */
    static boolean careful(Player p, BlockPos pos) {
        if (Shape.ore(p.level().getBlockState(pos))) return false;
        return p.level() instanceof ServerLevel l ? WorldSystem.siteAt(l, pos, 1) != null || Spread.at(l, pos) != null : carefulHere;
    }

    /** What breaks with a block, for the outline. */
    public static Collection<BlockPos> preview(Player p, ItemStack s, BlockPos pos, net.minecraft.core.Direction face) {
        return Dig.plan(p, s, pos, face);
    }

    /** A real ore block, of the game or of one of our worlds. */
    public static boolean ore(BlockState s) {
        return Shape.ore(s);
    }

    public static boolean chest(BlockState s) {
        return Shape.chest(s);
    }

    /** From the mixin on Block.getDrops. */
    public static List<ItemStack> drops(ServerPlayer p, ItemStack tool, BlockState state, BlockPos pos, List<ItemStack> drops) {
        return Powers.drops(p, tool, state, pos, drops);
    }

    /** From the mixin on Player.getDestroySpeed: whether this one digs as if standing on the ground. */
    public static boolean steady(Player p) {
        ItemStack s = p.getMainHandItem();
        return ToolSteps.has(s, "false_heaven", 3) || p.isPassenger() && ToolSteps.has(s, "last_migration", 2);
    }

    /** Whether somebody stands in a hole two deep, where cannonballs fly over. */
    public static boolean sheltered(net.minecraft.world.entity.LivingEntity e) {
        return Powers.sheltered(e);
    }
}
