package dev.worldkeepers.gear;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.block.BlockSystem;
import dev.worldkeepers.core.Content;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** What a block is, and which blocks go together. */
final class Shape {
    /** Every real ore block. Bones, floating marble and the like are left out. */
    private static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK, Worldkeepers.id("vein_ores"));

    private Shape() {}

    // ---- what a block is

    static JsonObject def(BlockState s) {
        return BlockSystem.DEFS.get(s.getBlock());
    }

    static boolean ore(BlockState s) {
        return s.is(ORES) || s.is(ConventionalBlockTags.ORES);
    }

    static boolean leaves(BlockState s) {
        return s.getBlock() instanceof LeavesBlock || s.is(BlockTags.LEAVES);
    }

    static boolean chest(BlockState s) {
        return s.getBlock() instanceof AbstractChestBlock<?> || s.getBlock() instanceof BarrelBlock;
    }

    /** Things with a job in the story, and things with something inside, only break when they are hit themselves. */
    static boolean plainBlock(Level level, BlockPos pos, BlockState s) {
        if (s.isAir() || s.hasBlockEntity() || s.getDestroySpeed(level, pos) < 0) return false;
        JsonObject d = def(s);
        return d == null || Content.str(d, "use", "").isEmpty() && Content.str(d, "text", "").isEmpty();
    }

    // ---- where one is looking

    static Direction face(Player p, BlockPos pos) {
        HitResult hit = p.pick(p.blockInteractionRange() + 1, 1, false);
        if (hit instanceof BlockHitResult b && b.getBlockPos().equals(pos) && b.getType() != HitResult.Type.MISS) return b.getDirection();
        Vec3 look = p.getLookAngle();
        return Direction.getNearest(look.x, look.y, look.z).getOpposite();
    }

    /** right, up and into the wall, as seen by the player. */
    private static Vec3i[] basis(Player p, Direction face) {
        Direction front = p.getDirection(), up = face.getAxis().isVertical() ? front : Direction.UP, right = face.getAxis().isVertical() ? front.getClockWise() : face.getCounterClockWise();
        return new Vec3i[]{right.getNormal(), up.getNormal(), face.getOpposite().getNormal()};
    }

    // ---- shapes

    /** A piece of the wall. The floor one stands on stays. */
    static List<BlockPos> area(Player p, ItemStack s, BlockPos pos, Direction face, int wide, int high, int deep) {
        List<BlockPos> out = new ArrayList<>();
        Level level = p.level();
        float hardest = level.getBlockState(pos).getDestroySpeed(level, pos) + 1.6f;
        Vec3i[] b = basis(p, face);
        int low = -(high - 1) / 2, feet = p.blockPosition().getY() - pos.getY();
        if (face.getAxis().isHorizontal()) {
            if (high == 2) low = feet < 0 ? -1 : 0;
            else if (feet <= 0 && low < feet) low = feet;
        }
        for (int d = 0; d < deep; d++) for (int u = low; u < low + high; u++) for (int r = -(wide / 2); r <= wide / 2; r++) {
            BlockPos at = pos.offset(b[0].multiply(r)).offset(b[1].multiply(u)).offset(b[2].multiply(d));
            BlockState there = level.getBlockState(at);
            if (!at.equals(pos) && plainBlock(level, at, there) && s.isCorrectToolForDrops(there) && there.getDestroySpeed(level, at) <= hardest && !GearSystem.careful(p, at)) out.add(at);
        }
        return out;
    }

    /** Connected ore of the same kind, corners count. The first one is not in the list. */
    static List<BlockPos> vein(Level level, BlockPos from, int most) {
        BlockState first = level.getBlockState(from);
        List<BlockPos> out = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>(Set.of(from));
        Deque<BlockPos> next = new ArrayDeque<>(List.of(from));
        while (!next.isEmpty()) for (BlockPos n : BlockPos.betweenClosed(next.peek().offset(-1, -1, -1), next.poll().offset(1, 1, 1))) {
            BlockPos at = n.immutable();
            if (!seen.add(at) || !twin(level.getBlockState(at), first)) continue;
            out.add(at);
            if (out.size() >= most) return out;
            next.add(at);
        }
        return out;
    }

    /** Iron and deepslate iron are one vein. */
    private static boolean twin(BlockState a, BlockState b) {
        return a.is(b.getBlock()) || ore(a) && a.getBlock().getDescriptionId().replace("deepslate_", "").equals(b.getBlock().getDescriptionId().replace("deepslate_", ""));
    }
}
