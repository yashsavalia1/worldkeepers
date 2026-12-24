package dev.worldkeepers.test;

import dev.worldkeepers.story.Play;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** The quests of the plan. The bodies stand in the package of what they test. */
public final class StoryTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE, batch = "story1")
    public void beginning(GameTestHelper t) {
        Play.beginning(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "story2")
    public void counting(GameTestHelper t) {
        Play.counting(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "story3")
    public void whole(GameTestHelper t) {
        Play.whole(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "story4")
    public void things(GameTestHelper t) {
        Play.things(t);
    }
}
