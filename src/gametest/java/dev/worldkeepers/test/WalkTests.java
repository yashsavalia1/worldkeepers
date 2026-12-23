package dev.worldkeepers.test;

import dev.worldkeepers.mob.Walks;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** The first hour on foot. WK_LAND=1 WK_WALK=day:20 (or night:20, night:10:2 for ten pairs) plays the way from the city gate to the first boss. */
public final class WalkTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE, batch = "walk_hits", timeoutTicks = 40000)
    public void hits(GameTestHelper t) {
        Walks.hits(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "walk_geese")
    public void geese(GameTestHelper t) {
        Walks.geese(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "walk_road", timeoutTicks = 4000000)
    public void walk(GameTestHelper t) {
        Walks.walk(t);
    }
}
