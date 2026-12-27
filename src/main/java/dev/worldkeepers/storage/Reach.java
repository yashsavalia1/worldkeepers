package dev.worldkeepers.storage;

import com.tom.storagemod.Content;
import com.tom.storagemod.StorageTags;
import com.tom.storagemod.block.IInventoryCable;
import com.tom.storagemod.block.InventoryCableConnectorBlock;
import com.tom.storagemod.block.entity.IInventoryConnector;
import com.tom.storagemod.components.WorldPos;
import com.tom.storagemod.inventory.InventoryCableNetwork;
import com.tom.storagemod.item.AdvWirelessTerminalItem;
import com.tom.storagemod.menu.StorageTerminalMenu;
import com.tom.storagemod.util.BlockFace;
import com.tom.storagemod.util.PlayerInvUtil;
import com.tom.storagemod.util.TickerUtil;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** The Advanced Wireless Terminal opens a storage from anywhere, also when nobody is near it. Only touched when Tom's Simple Storage is there. */
public final class Reach {
    /** Runs out by itself after three seconds, so nothing stays loaded whatever happens to the player. */
    private static final TicketType<ChunkPos> TICKET = TicketType.create("worldkeepers_storage", Comparator.comparingLong(ChunkPos::toLong), 60);
    /** Two chunks around: what lies next to a loaded chunk works too. Connectors search 16 blocks around themselves. */
    private static final int AROUND = 2;
    private static final int MOST = 4096;
    private static final Map<UUID, View> OPEN = new HashMap<>();
    /** While this is set, connectors look for their chests at once and not only once a second. */
    public static boolean now;

    private record View(ServerLevel level, Set<ChunkPos> chunks, AbstractContainerMenu menu) {}

    private Reach() {}

    static void init() {
        Connections.init();
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> OPEN.clear());
        ServerTickEvents.END_SERVER_TICK.register(s -> OPEN.entrySet().removeIf(e -> {
            ServerPlayer p = s.getPlayerList().getPlayer(e.getKey());
            View v = e.getValue();
            if (p == null || p.containerMenu != v.menu) return true;
            v.level.resetEmptyTime(); // a world without players stands still after 15 seconds
            if (s.getTickCount() % 20 == 0) v.chunks.forEach(c -> hold(v.level, c));
            return false;
        }));
    }

    /** Takes the place of the item's own way, which wants the chunk loaded already. */
    public static InteractionResult open(ServerPlayer p, ItemStack item) {
        WorldPos at = item.get(Content.boundPosComponent.get());
        if (at == null) return say(p, "terminal_unbound");
        ServerLevel level = p.server.getLevel(at.dim());
        if (level == null) return say(p, "terminal_invalid_block");
        Set<ChunkPos> chunks = wake(level, at.pos());
        BlockState state = level.getBlockState(at.pos());
        if (!state.is(StorageTags.REMOTE_ACTIVATE)) return say(p, "terminal_invalid_block");
        state.useWithoutItem(level, p, new BlockHitResult(Vec3.atCenterOf(at.pos()), Direction.UP, at.pos(), true));
        if (p.containerMenu instanceof StorageTerminalMenu) {
            OPEN.put(p.getUUID(), new View(level, chunks, p.containerMenu));
            Connections.opened(p, level.getBlockEntity(at.pos()));
        }
        return InteractionResult.SUCCESS;
    }

    /** True for whoever carries the Advanced Wireless Terminal, however far away and in whatever world. */
    public static boolean anywhere(BlockEntity terminal, Player p) {
        return PlayerInvUtil.findItem(p, i -> i.getItem() instanceof AdvWirelessTerminalItem, false, i -> true) && terminal.getLevel().getBlockEntity(terminal.getBlockPos()) == terminal;
    }

    private static InteractionResult say(ServerPlayer p, String key) {
        p.displayClientMessage(Component.translatable("chat.toms_storage." + key), true);
        return InteractionResult.FAIL;
    }

    private static void hold(ServerLevel level, ChunkPos c) {
        level.getChunkSource().addRegionTicket(TICKET, c, AROUND, c);
    }

    /** Loads the terminal and follows its cables to every connector, so that the list is complete when the window opens. */
    private static Set<ChunkPos> wake(ServerLevel level, BlockPos terminal) {
        Set<ChunkPos> chunks = new LinkedHashSet<>();
        Set<BlockPos> seen = new HashSet<>();
        List<BlockEntity> parts = new ArrayList<>();
        Deque<BlockFace> next = new ArrayDeque<>(List.of(new BlockFace(terminal, null)));
        while (!next.isEmpty() && seen.size() < MOST) {
            BlockFace f = next.pop();
            BlockPos pos = f.pos();
            if (seen.contains(pos)) continue;
            ChunkPos c = new ChunkPos(pos);
            if (chunks.add(c)) {
                hold(level, c);
                level.getChunk(c.x, c.z);
            }
            BlockState s = level.getBlockState(pos);
            if (!(s.getBlock() instanceof IInventoryCable cable) || f.from() != null && !cable.canConnectFrom(s, f.from())) continue;
            seen.add(pos);
            next.addAll(cable.nextScan(level, s, pos));
            // The end of a cable may sit on another connector, that one leads on without a cable.
            if (s.getBlock() instanceof InventoryCableConnectorBlock) next.add(new BlockFace(pos.relative(s.getValue(InventoryCableConnectorBlock.FACING)), null));
            if (level.getBlockEntity(pos) instanceof IInventoryConnector part) parts.add((BlockEntity) part);
        }
        InventoryCableNetwork net = InventoryCableNetwork.getNetwork(level);
        seen.forEach(net::markNodeInvalid); // what it remembers may be from when half of it was not loaded
        now = true;
        try {
            for (BlockEntity b : parts) if (b instanceof TickerUtil.OnLoadListener l) l.onLoad();
            // Twice: a connector takes over what the ones linked to it have found.
            for (int i = 0; i < 2; i++) for (BlockEntity b : parts) if (b instanceof TickerUtil.TickableServer t) t.updateServer();
        } finally {
            now = false;
        }
        return chunks;
    }
}
