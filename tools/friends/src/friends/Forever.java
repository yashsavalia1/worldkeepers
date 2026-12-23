package friends;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** Keeps the game-test server alive until the driver says quit. */
public final class Forever implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = Integer.MAX_VALUE)
    public void stay(GameTestHelper t) {}
}
