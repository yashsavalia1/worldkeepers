package dev.worldkeepers.world;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.List;

/** Lamps on arms over the roads out of Firstmark. With one every 12 blocks no step on the road has less than 4 light, tools/light.py has the sum. */
public final class RoadLamps {
    /** Beyond this the road is one nobody keeps: only every second post still burns. */
    private static final int KEPT = 680;

    private RoadLamps() {}

    /** Beside the post, or on it where the paver has put one of its small lamps. */
    static boolean hang(LevelAccessor level, LongSet placed, Roads.Post post, double far) {
        int i = Math.floorMod(post.index(), 8);
        if (far > KEPT && i % 2 == 1) return false;
        boolean old = far < 280 ? i % 2 == 0 && i != 0 : far < KEPT && i == 4;
        int by = old ? 0 : 3, x = post.at().getX() + (int) Math.round(post.dx() * by), z = post.at().getZ() + (int) Math.round(post.dz() * by);
        // Posts change sides, the first one stands on the left.
        int side = post.index() % 2 == 0 ? -1 : 1;
        Direction road = Direction.getNearest(post.dz() * side, 0, -post.dx() * side);
        // From above the road's own height down to the ground. Where something else stands in between, there is no lamp.
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(x, post.at().getY() + 4, z);
        while (at.getY() > post.at().getY() - 4 && free(level.getBlockState(at))) at.move(0, -1, 0);
        BlockState ground = level.getBlockState(at);
        BlockPos foot = at.above().immutable();
        for (BlockPos p : BlockPos.betweenClosed(foot.offset(-3, -1, -3), foot.offset(3, 5, 3))) if (placed.contains(p.asLong())) return false;   // somebody builds here
        return at.getY() < post.at().getY() + 3 && ground.canOcclude() && !ground.is(BlockTags.LOGS) && raise(level, foot, road);
    }

    /** A post of five with an arm of two; the lantern hangs over the edge of the road, high enough for a rider. */
    public static boolean raise(LevelAccessor level, BlockPos foot, Direction road) {
        for (int k = 0; k < 5; k++) if (!free(level.getBlockState(foot.above(k)))) return false;
        for (int k = 1; k < 3; k++) if (!free(level.getBlockState(foot.above(4).relative(road, k)))) return false;
        if (!free(level.getBlockState(foot.above(3).relative(road, 2)))) return false;
        String frame = "firstmark:oak_frame[axis=";
        level.setBlock(foot, Build.state("firstmark:road_cobble_wall"), 3);
        for (int k = 1; k < 5; k++) level.setBlock(foot.above(k), Build.state(frame + "y]"), 3);
        for (int k = 1; k < 3; k++) level.setBlock(foot.above(4).relative(road, k), Build.state(frame + road.getAxis().getName() + "]"), 3);
        level.setBlock(foot.above(3).relative(road, 2), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true), 3);
        return true;
    }

    /** Air, grass, wild leaves, or the old lamp post itself. Hedges and leaves that a hand has put there stay. */
    private static boolean free(BlockState s) {
        return s.isAir() || s.canBeReplaced() && s.getFluidState().isEmpty() || s.hasProperty(LeavesBlock.PERSISTENT) && !s.getValue(LeavesBlock.PERSISTENT) || s.equals(Build.state("firstmark:road_cobble_wall")) || s.is(Build.state("firstmark:oak_frame[axis=y]").getBlock()) || s.is(Build.state("firstmark:brass_lamp").getBlock());
    }

    /** A road gets its lamps once, when somebody comes near: new land and land from before there were such lamps alike. A lamp somebody takes away stays away. */
    static void tick(Plan plan) {
        if (!plan.ns.equals("firstmark") || plan.level.getGameTime() % 20 != 7) return;
        Done done = plan.level.getDataStorage().computeIfAbsent(FACTORY, "worldkeepers_road_lamps");
        for (ServerPlayer p : plan.level.players()) {
            ChunkPos here = p.chunkPosition();
            for (int cx = here.x - 8; cx <= here.x + 8; cx++) for (int cz = here.z - 8; cz <= here.z + 8; cz++) {
                long key = ChunkPos.asLong(cx, cz);
                if (done.chunks.contains(key)) continue;
                List<Roads.Post> posts = plan.roads().posts.get(key);
                // The arm may reach into the next chunk.
                if (posts != null && !whole(plan.level, cx, cz)) continue;
                if (posts != null) for (Roads.Post post : posts) hang(plan.level, plan.placed, post, Math.hypot(post.at().getX() - plan.hub.getX(), post.at().getZ() - plan.hub.getZ()));
                done.chunks.add(key);
                done.setDirty();
            }
        }
    }

    private static boolean whole(ServerLevel level, int cx, int cz) {
        for (int i = -1; i < 2; i++) for (int k = -1; k < 2; k++) if (!level.hasChunk(cx + i, cz + k)) return false;
        return true;
    }

    private static final SavedData.Factory<Done> FACTORY = new SavedData.Factory<>(Done::new, Done::read, null);

    private static final class Done extends SavedData {
        private final LongOpenHashSet chunks = new LongOpenHashSet();

        private static Done read(CompoundTag tag, HolderLookup.Provider lookup) {
            Done d = new Done();
            for (long c : tag.getLongArray("chunks")) d.chunks.add(c);
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
            tag.putLongArray("chunks", chunks.toLongArray());
            return tag;
        }
    }
}
