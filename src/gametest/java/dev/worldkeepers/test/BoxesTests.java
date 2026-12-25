package dev.worldkeepers.test;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.world.BoxesCheck;
import dev.worldkeepers.world.Spread;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.*;

/** Small finds in the chests of our buildings, and the Sugar Cane in town. */
public final class BoxesTests implements FabricGameTest {
    private static final String NEVER = ".*(steel|_key|keys|diamond|emerald|netherite|enchanted|gold_ingot|silver_mark|gold_mark|core|root_heart|kiln_heart|giant_pumpkin|marrowfat|loose_star|harp_ray|crown|jewel).*";

    private static void none(GameTestHelper t, List<String> wrong) {
        wrong.forEach(w -> Worldkeepers.LOG.error("GAME TESTS boxes: {}", w));
        if (!wrong.isEmpty()) t.fail(wrong.size() + " wrong: " + wrong.subList(0, Math.min(8, wrong.size())));
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 24000)
    public void finds(GameTestHelper t) {
        List<String> wrong = new ArrayList<>();
        for (long seed = 1; seed < 6; seed++) {
            Map<String, Integer> town = BoxesCheck.all("firstmark:town", "firstmark", seed);
            Worldkeepers.LOG.info("GAME TESTS boxes: all of Firstmark Town, world {}: {}", seed, town);
            int filled = town.getOrDefault(" filled", 0);
            if (filled < 10 || filled > 40) wrong.add(filled + " finds in Firstmark Town");
            if (town.getOrDefault("worldkeepers:coin", 0) > 30) wrong.add("too many marks: " + town);
            if (!town.equals(BoxesCheck.all("firstmark:town", "firstmark", seed))) wrong.add("not the same twice");
        }
        for (String ns : List.of("firstmark", "museum", "workshop", "buried_sun", "last_migration", "sleeping_kingdom", "bone_orchard", "borrowed_moon", "seventh_expedition", "false_heaven", "empty_throne")) {
            Map<String, Integer> sum = new TreeMap<>();
            for (String b : BoxesCheck.builds(ns)) BoxesCheck.all(b, ns, 7).forEach((k, n) -> sum.merge(k, n, Integer::sum));
            Worldkeepers.LOG.info("GAME TESTS boxes: all drawings of {}: {}", ns, sum);
            sum.keySet().stream().filter(k -> k.matches(NEVER)).forEach(k -> wrong.add(k + " in a box of " + ns));
            if (sum.getOrDefault(" filled", 0) == 0) wrong.add("nothing in " + ns);
        }
        none(t, wrong);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 24000)
    public void open(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos at = t.absolutePos(new BlockPos(5000, 90, 3000));
        for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) level.setChunkForced((at.getX() >> 4) + x, (at.getZ() >> 4) + z, true);
        Spread.Spot spot = Spread.test(level, "firstmark/fort", 5, at);
        ServerPlayer p = t.makeMockServerPlayerInLevel();
        StringBuilder says = new StringBuilder();
        List<String> wrong = BoxesCheck.open(level, p, spot, says);
        Worldkeepers.LOG.info("GAME TESTS boxes: Bandit Fort, {}", says);
        p.server.getPlayerList().remove(p);
        none(t, wrong);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200)
    public void garden(GameTestHelper t) {
        BlockPos at = t.absolutePos(new BlockPos(7000, 0, 0)).atY(100);
        for (int x = -3; x <= 0; x++) for (int z = 0; z <= 3; z++) t.getLevel().setChunkForced((at.getX() >> 4) + x, (at.getZ() >> 4) + z, true);
        t.runAfterDelay(40, () -> none(t, BoxesCheck.garden(t.getLevel(), at)));
    }
}
