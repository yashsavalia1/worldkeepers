package dev.worldkeepers.world;

import com.google.gson.JsonObject;

/** What the planner has to know about the ground of a world. Pure functions, callable from any thread. */
interface Land {
    int NONE = Integer.MIN_VALUE;

    /** y of the block one stands on, before any building, or NONE. */
    int ground(int x, int z);

    /** Like ground, without what only stands in the way. */
    default int plain(int x, int z) {
        return ground(x, z);
    }

    /** y of the lowest block of the ceiling, or NONE. */
    default int roof(int x, int z) {
        return NONE;
    }

    /** 0 is a perfect place for something this wide. */
    double trouble(int x, int z, int radius);

    /** True where a building hangs in the air and gets no ground of its own. */
    default boolean bare(int x, int z) {
        return false;
    }

    /** y of the top fluid block, or NONE. */
    int wet();

    /** Nothing is placed further out than this. */
    default double limit() {
        return Double.MAX_VALUE;
    }

    /** False where the ground is in pieces. */
    default boolean roads() {
        return true;
    }

    /** Height to use where there is no ground. */
    int level();

    JsonObject zone(int x, int y, int z);

    long seed();
}
