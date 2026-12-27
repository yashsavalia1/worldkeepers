package dev.worldkeepers.storage;

import com.tom.storagemod.block.InventoryCableBlock;
import com.tom.storagemod.block.InventoryCableConnectorBlock;
import com.tom.storagemod.block.entity.BasicInventoryHopperBlockEntity;
import com.tom.storagemod.block.entity.InventoryCableConnectorBlockEntity;
import com.tom.storagemod.block.entity.InventoryConnectorBlockEntity;
import com.tom.storagemod.block.entity.StorageTerminalBlockEntity;
import com.tom.storagemod.inventory.InventoryCableNetwork;
import com.tom.storagemod.menu.StorageTerminalMenu;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.story.Quests;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;

import java.lang.reflect.Field;
import java.util.*;

final class Connections {
    private static final Set<BlockEntity> PARTS = new HashSet<>();
    private static final Set<BasicInventoryHopperBlockEntity> ACTIVE = new HashSet<>();

    private Connections() {}

    static void init() {
        ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((part, level) -> {
            if (part instanceof BasicInventoryHopperBlockEntity || part instanceof InventoryCableConnectorBlockEntity) PARTS.add(part);
        });
        ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((part, level) -> PARTS.remove(part));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            PARTS.clear();
            ACTIVE.clear();
        });
        ServerTickEvents.START_SERVER_TICK.register(server -> {
            for (BlockEntity part : PARTS) if (part instanceof BasicInventoryHopperBlockEntity hopper && cooldown(hopper) == 0) ACTIVE.add(hopper);
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (p.containerMenu instanceof StorageTerminalMenu menu && !menu.storageSlotList.isEmpty())
                    opened(p, (StorageTerminalBlockEntity) menu.storageSlotList.getFirst().inventory);
            }
            for (var hopper : ACTIVE) {
                if (hopper.isRemoved() || cooldown(hopper) <= 0 || hopper.waiting != 0 || !selected(hopper)) continue;
                nearby(hopper, "storage:hopper");
            }
            ACTIVE.clear();
            if (server.getTickCount() % 20 != 0) return;
            for (BlockEntity part : List.copyOf(PARTS)) if (part instanceof InventoryCableConnectorBlockEntity && !part.isRemoved()) {
                ServerLevel level = (ServerLevel) part.getLevel();
                for (ServerPlayer p : level.players()) if (near(p, part, "storage:cable")) network(p, level, part.getBlockPos(), false);
            }
        });
    }

    private static boolean near(ServerPlayer p, BlockEntity part, String key) {
        return !p.isSpectator() && part.getBlockPos().closerThan(p.blockPosition(), 16) && !Quests.recorded(p, key);
    }

    private static void nearby(BlockEntity part, String key) {
        for (ServerPlayer p : ((ServerLevel) part.getLevel()).players()) if (near(p, part, key)) Hooks.signal(p, key);
    }

    static void opened(ServerPlayer p, BlockEntity part) {
        if (!(part instanceof StorageTerminalBlockEntity terminal) || !(terminal.getLevel() instanceof ServerLevel level)) return;
        if (p.level() != level && !Quests.recorded(p, "storage:remote")) Hooks.signal(p, "storage:remote");
        if (terminal.getSlotCount() > 0 && (!Quests.recorded(p, "storage:terminal") || !Quests.recorded(p, "storage:cable"))) network(p, level, part.getBlockPos(), true);
    }

    private static void network(ServerPlayer p, ServerLevel level, BlockPos start, boolean open) {
        Set<BlockPos> local = new HashSet<>(), distant = new HashSet<>();
        for (BlockPos at : InventoryCableNetwork.getNetwork(level).getNetworkNodes(start)) {
            if (!level.isLoaded(at)) continue;
            BlockEntity part = level.getBlockEntity(at);
            if (part instanceof InventoryConnectorBlockEntity hub) {
                for (BlockPos pos : hub.getConnectedBlocks()) chest(level, pos, local);
            } else if (part instanceof InventoryCableConnectorBlockEntity end) {
                Direction facing = end.getBlockState().getValue(InventoryCableConnectorBlock.FACING);
                boolean cable = false;
                for (Direction d : Direction.values()) if (d != facing && level.isLoaded(at.relative(d)) && level.getBlockState(at.relative(d)).getBlock() instanceof InventoryCableBlock) cable = true;
                if (cable) chest(level, at.relative(facing), distant);
            }
        }
        distant.removeAll(local);
        if (!local.isEmpty() && !distant.isEmpty() && !Quests.recorded(p, "storage:cable")) Hooks.signal(p, "storage:cable");
        if (open && local.size() + distant.size() >= 2 && !Quests.recorded(p, "storage:terminal")) Hooks.signal(p, "storage:terminal");
    }

    private static void chest(ServerLevel level, BlockPos at, Set<BlockPos> chests) {
        if (!level.isLoaded(at)) return;
        var state = level.getBlockState(at);
        if (!(state.getBlock() instanceof ChestBlock)) return;
        chests.add(at);
        if (state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) chests.add(at.relative(ChestBlock.getConnectedDirection(state)));
    }

    // Tom's 2.4.2 starts a cooldown on both success and failure. Only success keeps a selected slot without waiting.
    private static final Field COOLDOWN = field("cooldown"), SLOT = field("topSlot");

    private static Field field(String name) {
        try {
            Field f = BasicInventoryHopperBlockEntity.class.getDeclaredField(name);
            if (f.trySetAccessible()) return f;
        } catch (NoSuchFieldException ignored) {}
        dev.worldkeepers.Worldkeepers.LOG.warn("Cannot read Tom's hopper {}", name);
        return null;
    }

    private static int cooldown(BasicInventoryHopperBlockEntity hopper) {
        try {
            if (COOLDOWN != null) return COOLDOWN.getInt(hopper);
        } catch (IllegalAccessException ignored) {}
        return -1;
    }

    private static boolean selected(BasicInventoryHopperBlockEntity hopper) {
        try {
            return SLOT != null && SLOT.get(hopper) != null;
        } catch (IllegalAccessException e) {
            return false;
        }
    }
}
