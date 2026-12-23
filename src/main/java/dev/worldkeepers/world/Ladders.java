package dev.worldkeepers.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The houses under the roof of the Buried Sun hang at any height. Their plan holds the upper end of a pipe with a ladder on it, here it grows down to the ground. */
public final class Ladders {
    private static final String HOUSE = "buried_sun:hanging_house", PIPE = "buried_sun:riveted_pipe[axis=y]";

    private Ladders() {}

    static void tick(Plan plan) {
        if (!plan.ns.equals("buried_sun") || plan.level.getGameTime() % 20 != 11) return;
        for (ServerPlayer p : plan.level.players()) {
            int x = p.getBlockX(), z = p.getBlockZ();
            for (Plan.Place h : plan.near(x - 80, z - 80, x + 80, z + 80)) if (h.build() != null && h.build().id.equals(HOUSE)) {
                BlockPos pipe = pipe(h);
                if (plan.level.hasChunk(pipe.getX() >> 4, pipe.getZ() >> 4)) grow(plan.level, pipe, h.site().rotation().rotate(Direction.NORTH));
            }
        }
    }

    /** The lowest cell of the pipe that belongs to the plan. */
    private static BlockPos pipe(Plan.Place h) {
        return h.site().center().offset(Build.turn(0, -h.build().by, 11, h.site().rotation()));
    }

    /** Nothing happens while the pipe is not there yet or not there any more, or once it goes on. Whatever stands in the way ends it. */
    public static int grow(LevelAccessor level, BlockPos pipe, Direction out) {
        BlockState p = Build.state(PIPE), l = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, out);
        if (!level.getBlockState(pipe).is(p.getBlock())) return 0;
        int n = 0;
        boolean ladder = true;
        for (BlockPos at = pipe.below(); at.getY() > level.getMinBuildHeight() && free(level.getBlockState(at)); at = at.below(), n++) {
            level.setBlock(at, p, 2);
            ladder &= free(level.getBlockState(at.relative(out)));
            if (ladder) level.setBlock(at.relative(out), l, 2);
        }
        return n;
    }

    private static boolean free(BlockState s) {
        return s.isAir() || s.canBeReplaced() && s.getFluidState().isEmpty();
    }

    /** The pipe of a house near here, for the tests. */
    public static BlockPos near(ServerLevel level, BlockPos at, int r) {
        Plan plan = Plan.of(level);
        return plan.near(at.getX() - r, at.getZ() - r, at.getX() + r, at.getZ() + r).stream().filter(h -> h.build() != null && h.build().id.equals(HOUSE)).map(Ladders::pipe).findFirst().orElse(null);
    }
}
