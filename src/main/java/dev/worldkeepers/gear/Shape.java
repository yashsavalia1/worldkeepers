package dev.worldkeepers.gear;

import com.google.gson.JsonObject;
import dev.worldkeepers.block.BlockSystem;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.core.Content;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Which blocks go together. */
final class Shape {
    /** Width, height, depth per tier. */
    private static final int[][] SIZE = {{1, 1, 1}, {1, 2, 1}, {3, 3, 1}, {3, 3, 2}, {5, 5, 1}, {5, 5, 2}, {7, 7, 2}};
    static final int[] LOGS = {1, 40, 90, 160, 260, 400, 600};
    private static final int[] VEIN = {1, 12, 24, 40, 64, 96, 128};

    private Shape() {}

    /** How far a hoe reaches to each side. */
    static int field(int tier) {
        return SIZE[Math.clamp(tier, 1, 6)][0] / 2 + 1;
    }

    // ---- what a block is

    static JsonObject def(BlockState s) {
        return BlockSystem.DEFS.get(s.getBlock());
    }

    static boolean ore(BlockState s) {
        JsonObject d = def(s);
        return s.is(ConventionalBlockTags.ORES) || d != null && !Content.list(d, "ore").isEmpty();
    }

    static boolean log(BlockState s) {
        JsonObject d = def(s);
        return s.is(BlockTags.LOGS) || d != null && Content.str(d, "look", "").equals("log");
    }

    static boolean leaves(BlockState s) {
        return s.getBlock() instanceof LeavesBlock || s.is(BlockTags.LEAVES);
    }

    /** Things with a job in the story, and things with something inside, only break when they are hit themselves. */
    static boolean plainBlock(Level level, BlockPos pos, BlockState s) {
        if (s.isAir() || s.hasBlockEntity() || s.getDestroySpeed(level, pos) < 0) return false;
        JsonObject d = def(s);
        return d == null || Content.str(d, "use", "").isEmpty() && Content.str(d, "text", "").isEmpty();
    }

    static boolean fits(Player p, ItemStack tool, BlockPos pos, float hardest) {
        BlockState s = p.level().getBlockState(pos);
        ToolItem t = ToolItem.of(tool);
        return t != null && plainBlock(p.level(), pos, s) && t.isCorrectToolForDrops(tool, s) && s.getDestroySpeed(p.level(), pos) <= hardest;
    }

    // ---- where one is looking

    static Direction face(Player p, BlockPos pos) {
        HitResult hit = p.pick(p.blockInteractionRange() + 1, 1, false);
        if (hit instanceof BlockHitResult b && b.getBlockPos().equals(pos) && b.getType() != HitResult.Type.MISS) return b.getDirection();
        Vec3 look = p.getLookAngle();
        return Direction.getNearest(look.x, look.y, look.z).getOpposite();
    }

    /** right, up and into the wall, as seen by the player. */
    static Vec3i[] basis(Player p, Direction face) {
        Direction front = p.getDirection(), up = face.getAxis().isVertical() ? front : Direction.UP, right = face.getAxis().isVertical() ? front.getClockWise() : face.getCounterClockWise();
        return new Vec3i[]{right.getNormal(), up.getNormal(), face.getOpposite().getNormal()};
    }

    static BlockPos at(BlockPos pos, Vec3i[] b, int right, int up, int deep) {
        return pos.offset(b[0].multiply(right)).offset(b[1].multiply(up)).offset(b[2].multiply(deep));
    }

    // ---- shapes

    static List<BlockPos> plain(Player p, ItemStack s, BlockPos pos, Direction face, int tier) {
        BlockState state = p.level().getBlockState(pos);
        ToolItem t = ToolItem.of(s);
        if (t.kind == ToolItem.Kind.AXE || t.kind == ToolItem.Kind.MULTI && log(state)) return log(state) ? tree(p.level(), pos, LOGS[tier]) : List.of();
        if ((t.kind == ToolItem.Kind.PICKAXE || t.kind == ToolItem.Kind.MULTI) && ore(state)) return vein(p.level(), pos, VEIN[Math.max(0, tier - 1)] / 2);
        return area(p, s, pos, face, tier);
    }

    /** A flat piece of the wall. The floor one stands on stays. */
    static List<BlockPos> area(Player p, ItemStack s, BlockPos pos, Direction face, int tier) {
        int[] size = SIZE[Math.clamp(tier, 0, 6)];
        List<BlockPos> out = new ArrayList<>();
        BlockState state = p.level().getBlockState(pos);
        if (!ToolItem.of(s).kind.digs(state)) return out;
        float hardest = state.getDestroySpeed(p.level(), pos) + 1.6f;
        Vec3i[] b = basis(p, face);
        int low = -(size[1] - 1) / 2, feet = p.blockPosition().getY() - pos.getY();
        if (face.getAxis().isHorizontal()) {
            if (size[1] == 2) low = feet < 0 ? -1 : 0;
            else if (feet <= 0 && low < feet) low = feet;
        }
        for (int d = 0; d < size[2]; d++) for (int u = low; u < low + size[1]; u++) for (int r = -(size[0] / 2); r <= size[0] / 2; r++) {
            BlockPos at = at(pos, b, r, u, d);
            if (!at.equals(pos) && fits(p, s, at, hardest)) out.add(at);
        }
        return out;
    }

    static List<BlockPos> vein(Level level, BlockPos pos, int most) {
        BlockState first = level.getBlockState(pos);
        return flood(pos, most, at -> {
            BlockState s = level.getBlockState(at);
            return s.is(first.getBlock()) || ore(s) && ore(first) && twin(s, first);
        });
    }

    /** Iron and deepslate iron are one vein. */
    private static boolean twin(BlockState a, BlockState b) {
        return a.getBlock().getDescriptionId().replace("deepslate_", "").equals(b.getBlock().getDescriptionId().replace("deepslate_", ""));
    }

    /** Only something with leaves on it is a tree. A beam in a house is not. */
    static List<BlockPos> tree(Level level, BlockPos pos, int most) {
        BlockState first = level.getBlockState(pos);
        int[] green = {0};
        List<BlockPos> logs = flood(pos, most, at -> {
            BlockState s = level.getBlockState(at);
            if (leaves(s) && !(s.hasProperty(LeavesBlock.PERSISTENT) && s.getValue(LeavesBlock.PERSISTENT) && def(s) == null)) green[0]++;
            return at.getY() >= pos.getY() && log(s) && (s.is(first.getBlock()) || log(first));
        });
        return green[0] >= 4 ? logs : List.of();
    }

    private static List<BlockPos> flood(BlockPos from, int most, java.util.function.Predicate<BlockPos> same) {
        List<BlockPos> out = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>(Set.of(from));
        Deque<BlockPos> next = new ArrayDeque<>(List.of(from));
        while (!next.isEmpty() && out.size() < most) {
            BlockPos at = next.poll();
            for (BlockPos n : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
                BlockPos k = n.immutable();
                if (!seen.add(k) || !same.test(k)) continue;
                if (out.size() < most) out.add(k);
                next.add(k);
            }
        }
        return out;
    }

    // ---- fields

    static void till(ServerPlayer p, ItemStack s, UseOnContext c) {
        int r = field(CombatSystem.tier(s));
        BlockPos mid = c.getClickedPos();
        for (BlockPos at : BlockPos.betweenClosed(mid.offset(-r, 0, -r), mid.offset(r, 0, r))) {
            if (at.equals(mid) || ToolItem.blunt(s) || !p.serverLevel().mayInteract(p, at) || GearSystem.careful(p, at)) continue;
            ToolItem.Kind.HOE.twin.useOn(new UseOnContext(p.level(), p, InteractionHand.MAIN_HAND, s, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at.immutable(), false)));
        }
    }

    /** Ripe crops around come off and are sown again. */
    static boolean harvest(Player p, ItemStack s, BlockPos mid) {
        if (!(p.level().getBlockState(mid).getBlock() instanceof CropBlock)) return false;
        if (!(p instanceof ServerPlayer sp)) return false;
        int r = field(CombatSystem.tier(s)), n = 0;
        for (BlockPos at : BlockPos.betweenClosed(mid.offset(-r, 0, -r), mid.offset(r, 0, r))) {
            BlockState state = p.level().getBlockState(at);
            if (!(state.getBlock() instanceof CropBlock crop) || !crop.isMaxAge(state)) continue;
            BlockPos pos = at.immutable();
            if (!Dig.one(sp, s, pos, false)) continue;
            sp.serverLevel().setBlock(pos, crop.getStateForAge(0), 3);
            n++;
        }
        if (n > 0) ToolItem.wear(sp, s, 1 + n / 6);
        return n > 0;
    }
}
