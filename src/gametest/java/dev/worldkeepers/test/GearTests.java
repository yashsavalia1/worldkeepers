package dev.worldkeepers.test;

import dev.worldkeepers.gear.GearProbe;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** The body is in the package of the tools, where nothing has to be public. */
public final class GearTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "gear_worn")
    public void everythingCanBeWorn(GameTestHelper t) {
        GearProbe.worn(t, GearProbe.player(t));
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400, batch = "gear_death")
    public void deathAndOldSaves(GameTestHelper t) {
        GearProbe.death(t, GearProbe.player(t));
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 6000, batch = "gear_dig")
    public void toolsBreakWhatTheyShould(GameTestHelper t) {
        GearProbe.dig(t, GearProbe.player(t));
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 3000, batch = "gear_tricks")
    public void everyTrick(GameTestHelper t) {
        GearProbe.tricks(t, GearProbe.player(t));
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 3000, batch = "gear_effects")
    public void everyArtifactEffect(GameTestHelper t) {
        GearProbe.effects(t, GearProbe.player(t));
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "gear_upgrades")
    public void upgradesGoOnAndStay(GameTestHelper t) {
        GearProbe.better(t, GearProbe.player(t));
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 3000, batch = "gear_odds")
    public void everyOdd(GameTestHelper t) {
        GearProbe.odds(t, GearProbe.player(t));
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "gear_buttons")
    public void everyButtonOfEveryWorld(GameTestHelper t) {
        GearProbe.buttons(t, GearProbe.player(t));
    }
}
