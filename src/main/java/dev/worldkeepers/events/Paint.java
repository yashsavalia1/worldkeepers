package dev.worldkeepers.events;

import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;

/** Trodden ground and lamp light that only the players' own games are told about. The world itself never changes, so nothing can be left behind. */
final class Paint {
    private record Look(BlockState real, BlockState seen) {}

    private final Map<BlockPos, Look> all = new HashMap<>();
    private ServerLevel level;

    Paint on(ServerLevel l) {
        level = l;
        return this;
    }

    /** top: the first free place above the ground. Only whole blocks for whole blocks: anything else and a walker would be pulled back. */
    void ground(BlockPos top, BlockState seen) {
        BlockPos p = top.below();
        BlockState real = level.getBlockState(p);
        if (real.is(BlockTags.DIRT) && real.isCollisionShapeFullBlock(level, p)) all.put(p, new Look(real, seen));
    }

    /** Grass and flowers are trodden down. */
    void tread(BlockPos p) {
        for (BlockPos q : new BlockPos[]{p, p.above()}) if (bush(level.getBlockState(q))) all.put(q, new Look(level.getBlockState(q), Blocks.AIR.defaultBlockState()));
    }

    void light(BlockPos p, int strength) {
        BlockState real = level.getBlockState(p);
        if (real.isAir() || bush(real)) all.put(p, new Look(real, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, strength)));
    }

    private static boolean bush(BlockState b) {
        return b.getBlock() instanceof BushBlock && b.getFluidState().isEmpty();
    }

    /** Again and again: whoever clicks the ground or walks up to it has been sent the real one. */
    void show(double far) {
        if (all.isEmpty()) return;
        BlockPos any = all.keySet().iterator().next();
        // Where somebody has dug or built meanwhile, the real thing counts.
        all.entrySet().removeIf(e -> level.isLoaded(e.getKey()) && level.getBlockState(e.getKey()) != e.getValue().real);
        for (ServerPlayer p : level.players()) if (p.blockPosition().closerThan(any, far)) all.forEach((q, x) -> p.connection.send(new ClientboundBlockUpdatePacket(q, x.seen)));
    }

    void drop() {
        if (level != null) for (ServerPlayer p : level.players()) all.keySet().forEach(q -> {
            if (level.isLoaded(q)) p.connection.send(new ClientboundBlockUpdatePacket(level, q));
        });
        all.clear();
    }

    void forget() {
        all.clear();
    }
}
