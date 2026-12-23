package dev.worldkeepers.gear;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** The one thing the tools of a world can do. All on the server, except {@link #more} and {@link #word}. */
class Mechanic {
    final int color;

    Mechanic(int color) {
        this.color = color;
    }

    /** What breaks together with this block. Client and server ask the same question, so the outline never lies. */
    List<BlockPos> more(Player p, ItemStack s, BlockPos pos, Direction face, int tier) {
        return Shape.plain(p, s, pos, face, tier);
    }

    /** What a block gives. */
    List<ItemStack> drops(ServerPlayer p, ItemStack s, BlockState state, BlockPos pos, List<ItemStack> drops) {
        return drops;
    }

    /** After a block broke. first: the one the player hit. */
    void broke(ServerPlayer p, ItemStack s, BlockState state, BlockPos pos, boolean first) {}

    /** Right click, pos null in the air. */
    boolean use(ServerPlayer p, ItemStack s, BlockPos pos, Direction face) {
        return false;
    }

    /** Every tick in the main hand. */
    void held(ServerPlayer p, ItemStack s) {}

    boolean eternal() {
        return false;
    }

    /** What grows with the level besides the size of the hole, for the tooltip. */
    String step(int tier) {
        return "";
    }

    /** What it is set to right now, for the tooltip. */
    String word(ItemStack s) {
        return "";
    }
}
