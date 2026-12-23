package dev.worldkeepers.gear;

import dev.worldkeepers.combat.Blows;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Sounds;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Breaks many blocks as one swing: spread over ticks, asked for one by one, so that every protection still counts. */
final class Dig {
    private record Job(UUID who, ServerLevel level, ItemStack tool, Deque<BlockPos> left, int each, BlockPos from, int[] done, boolean tree) {}

    private static final List<Job> JOBS = new ArrayList<>();
    private static final Map<UUID, List<BlockPos>> PLANS = new HashMap<>();
    /** True while a block breaks because of another one. */
    private static boolean busy;

    private Dig() {}

    static void init() {
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, be) -> {
            ItemStack s = player.getMainHandItem();
            if (busy || !(player instanceof ServerPlayer p) || !(s.getItem() instanceof ToolItem t)) return true;
            int tier = Math.clamp(CombatSystem.tier(s), 0, 6);
            boolean one = p.isShiftKeyDown() || ToolItem.blunt(s) || GearSystem.careful(p, pos);
            List<BlockPos> more = one ? List.of() : t.mechanic.more(p, s, pos, Shape.face(p, pos), tier);
            if (p.isShiftKeyDown() && (t.mechanic instanceof Mechanics.Every e ? e.now(s) : t.mechanic) instanceof Mechanics.Plate plate) plate.learn(p, s, pos, Shape.face(p, pos), tier);
            PLANS.put(p.getUUID(), more);
            return true;
        });
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, be) -> {
            ItemStack s = player.getMainHandItem();
            if (busy || !(player instanceof ServerPlayer p) || !(s.getItem() instanceof ToolItem t)) return;
            List<BlockPos> more = PLANS.remove(p.getUUID());
            t.mechanic.broke(p, s, state, pos, true);
            if (more != null && !more.isEmpty()) start(p, s, pos, more, Shape.log(state) && t.kind != ToolItem.Kind.PICKAXE);
        });
    }

    static void start(ServerPlayer p, ItemStack tool, BlockPos from, List<BlockPos> blocks, boolean tree) {
        List<BlockPos> sorted = new ArrayList<>(blocks);
        sorted.sort(Comparator.comparingDouble(b -> b.distSqr(from) + (tree ? (b.getY() - from.getY()) * 40 : 0)));
        JOBS.add(new Job(p.getUUID(), p.serverLevel(), tool, new ArrayDeque<>(sorted), Math.clamp(sorted.size() / 7, 2, 20), from, new int[1], tree));
    }

    static void tick(net.minecraft.server.MinecraftServer server) {
        for (Job j : List.copyOf(JOBS)) {
            ServerPlayer p = server.getPlayerList().getPlayer(j.who);
            if (p == null || !p.isAlive() || p.serverLevel() != j.level) {
                JOBS.remove(j);
                continue;
            }
            for (int i = 0; i < j.each && !j.left.isEmpty(); i++) if (one(p, j.tool, j.left.poll(), false)) {
                if (++j.done[0] % 4 == 0) ToolItem.wear(p, j.tool, 1);
            }
            if (!j.left.isEmpty()) continue;
            JOBS.remove(j);
            if (j.done[0] == 0) continue;
            Vec3 at = Vec3.atCenterOf(j.from);
            Fx.shake(j.level, at, 14, Math.min(1.1f, .12f + j.done[0] * .02f), 6);
            if (j.done[0] >= 6) Fx.sound(j.level, at, Sounds.get("sfx.dig"), .7f, 1);
            if (!j.tree) continue;
            if (j.done[0] >= 12) Fx.popup(j.level, at.add(0, 2, 0), "TIMBER!", 0xE8C48A, 1.1f);
            crown(p, j.from, j.done[0]);
        }
    }

    static boolean idle(ServerPlayer p) {
        return JOBS.stream().noneMatch(j -> j.who.equals(p.getUUID()));
    }

    static void clear() {
        JOBS.clear();
        PLANS.clear();
    }

    /** Breaks one block for a player with this tool, wherever the tool is by now. first: counts as their own swing. */
    static boolean one(ServerPlayer p, ItemStack tool, BlockPos pos, boolean first) {
        ServerLevel level = p.serverLevel();
        BlockState state = level.getBlockState(pos);
        if (!level.isLoaded(pos) || !Shape.plainBlock(level, pos, state) || !level.mayInteract(p, pos) || !p.mayBuild()) return false;
        BlockEntity be = level.getBlockEntity(pos);
        Block block = state.getBlock();
        boolean before = busy;
        busy = true;
        try {
            if (!PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level, p, pos, state, be)) {
                PlayerBlockBreakEvents.CANCELED.invoker().onBlockBreakCanceled(level, p, pos, state, be);
                return false;
            }
            BlockState gone = block.playerWillDestroy(level, pos, state, p);
            // The game leaves out the one who digs, because their own client has already shown it. Not this time.
            p.connection.send(new ClientboundLevelEventPacket(2001, pos, Block.getId(state), false));
            if (!level.removeBlock(pos, false)) return false;
            block.destroy(level, pos, gone);
            if (!p.isCreative() && (!state.requiresCorrectToolForDrops() || tool.isCorrectToolForDrops(state))) block.playerDestroy(level, p, pos, gone, be, tool.copy());
            PlayerBlockBreakEvents.AFTER.invoker().afterBlockBreak(level, p, pos, state, be);
        } finally {
            busy = before;
        }
        if (tool.getItem() instanceof ToolItem t) t.mechanic.broke(p, tool, state, pos, first);
        return true;
    }

    /** Leaves that no longer hang on anything come down soon after, instead of ten minutes later. */
    private static void crown(ServerPlayer p, BlockPos from, int logs) {
        int r = 6, h = Math.min(40, 8 + logs);
        List<BlockPos> wood = new ArrayList<>(), green = new ArrayList<>();
        ServerLevel level = p.serverLevel();
        for (BlockPos b : BlockPos.betweenClosed(from.offset(-r, 0, -r), from.offset(r, h, r))) {
            BlockState s = level.getBlockState(b);
            if (Shape.log(s)) wood.add(b.immutable());
            else if (Shape.leaves(s) && !(Shape.def(s) == null && s.hasProperty(net.minecraft.world.level.block.LeavesBlock.PERSISTENT) && s.getValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT))) green.add(b.immutable());
        }
        green.removeIf(g -> wood.stream().anyMatch(w -> w.distManhattan(g) <= 4));
        Collections.shuffle(green);
        int n = Math.min(900, green.size());
        for (int i = 0; i < n; i++) {
            BlockPos g = green.get(i);
            Blows.later(p, 8 + i / 9, now -> {
                if (now.serverLevel() == level && Shape.leaves(level.getBlockState(g)) && level.mayInteract(now, g)) level.destroyBlock(g, true, now);
            });
        }
    }
}
