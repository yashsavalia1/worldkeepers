package dev.worldkeepers.test;

import dev.worldkeepers.mob.Bout;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** Every boss, one world after the other, all of a world at the same time and far apart. The result is in build/bosses.txt. WK_BOSS=buried_sun plays one world. */
public final class BossTests implements FabricGameTest {
    /** Measures how hard the bosses are for people instead. Does nothing without WK_HUMAN, see docs/difficulty.md. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "a_human", timeoutTicks = 400000)
    public void human(GameTestHelper t) {
        dev.worldkeepers.mob.Human.play(t);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "bosses_worldkeepers", timeoutTicks = 30000)
    public void worldkeepers(GameTestHelper t) {
        Bout.world(t, "worldkeepers");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "bosses_firstmark", timeoutTicks = 30000)
    public void firstmark(GameTestHelper t) {
        Bout.world(t, "firstmark");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "bosses_museum", timeoutTicks = 30000)
    public void museum(GameTestHelper t) {
        Bout.world(t, "museum");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "bosses_workshop", timeoutTicks = 30000)
    public void workshop(GameTestHelper t) {
        Bout.world(t, "workshop");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "bosses_buried_sun", timeoutTicks = 30000)
    public void buriedSun(GameTestHelper t) {
        Bout.world(t, "buried_sun");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "bosses_last_migration", timeoutTicks = 30000)
    public void lastMigration(GameTestHelper t) {
        Bout.world(t, "last_migration");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "bosses_sleeping_kingdom", timeoutTicks = 30000)
    public void sleepingKingdom(GameTestHelper t) {
        Bout.world(t, "sleeping_kingdom");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "bosses_bone_orchard", timeoutTicks = 30000)
    public void boneOrchard(GameTestHelper t) {
        Bout.world(t, "bone_orchard");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "bosses_borrowed_moon", timeoutTicks = 30000)
    public void borrowedMoon(GameTestHelper t) {
        Bout.world(t, "borrowed_moon");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "bosses_seventh_expedition", timeoutTicks = 30000)
    public void seventhExpedition(GameTestHelper t) {
        Bout.world(t, "seventh_expedition");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "bosses_false_heaven", timeoutTicks = 30000)
    public void falseHeaven(GameTestHelper t) {
        Bout.world(t, "false_heaven");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "bosses_empty_throne", timeoutTicks = 30000)
    public void emptyThrone(GameTestHelper t) {
        Bout.world(t, "empty_throne");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "bosses_links", timeoutTicks = 30000)
    public void links(GameTestHelper t) {
        Bout.world(t, "links");
    }
}
