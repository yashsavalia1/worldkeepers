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

    @GameTest(template = EMPTY_STRUCTURE, batch = "story6")
    public void apart(GameTestHelper t) {
        Play.apart(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "story7")
    public void carried(GameTestHelper t) {
        Play.carried(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "story8")
    public void real(GameTestHelper t) {
        Play.real(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "story3")
    public void whole(GameTestHelper t) {
        Play.whole(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "story4")
    public void things(GameTestHelper t) {
        Play.things(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "story5")
    public void ways(GameTestHelper t) {
        // Many steps lead into other worlds, so all of them have to be there.
        var s = t.getLevel().getServer();
        for (String ns : dev.worldkeepers.core.Design.section("worlds").keySet()) if (dev.worldkeepers.Worldkeepers.level(s, ns) == null) EmptyThroneTests.open(s, ns);
        Play.ways(t);
    }
}
