package dev.worldkeepers.world;

import com.google.gson.JsonParser;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.IdentityHashMap;
import java.util.Map;

/** Exchange list: a bare id matches every state of the block and keeps its direction. */
final class Swap {
    final Map<Block, BlockState> blocks = new IdentityHashMap<>();
    final Map<BlockState, BlockState> states = new IdentityHashMap<>();

    Swap(String json) {
        JsonParser.parseString(json).getAsJsonObject().entrySet().forEach(e -> {
            BlockState from = Build.state(e.getKey()), to = Build.state(e.getValue().getAsString());
            if (e.getKey().contains("[")) states.put(from, to);
            else blocks.put(from.getBlock(), to);
        });
    }

    BlockState of(BlockState is) {
        BlockState to = states.get(is);
        if (to != null) return to;
        to = blocks.get(is.getBlock());
        if (to != null) for (Property<?> p : is.getProperties()) to = copy(is, to, p);
        return to;
    }

    private static <T extends Comparable<T>> BlockState copy(BlockState from, BlockState to, Property<T> p) {
        return to.trySetValue(p, from.getValue(p));
    }
}
