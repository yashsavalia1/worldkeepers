package dev.worldkeepers.test;

import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.combat.Probe;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.mob.MobDef;
import dev.worldkeepers.world.WorldSystem;
import dev.worldkeepers.worlds.MuseumExtra;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public final class MuseumTests implements FabricGameTest {
    private static final String NS = "museum:";

    @GameTest(template = EMPTY_STRUCTURE)
    public void everyBossHasAPlinth(GameTestHelper t) {
        List<String> all = new ArrayList<>(MuseumExtra.places());
        all.removeIf(java.util.Objects::isNull);
        t.assertTrue(new HashSet<>(all).size() == all.size(), "two plinths for one boss");
        for (String id : Content.all("mobs").keySet()) if (MobDef.of(id).kind.endsWith("boss")) t.assertTrue(all.contains(id), "no plinth for " + id);
        t.succeed();
    }

    /** What the Java side looks up by name has to stand somewhere in the hall. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void theHallHasItsPlaces(GameTestHelper t) {
        List<String> names = new ArrayList<>(List.of("orrery", "lantern", "race", "older", "strongbox", "letterbox", "whale_bell", "doormat", "hall_gate", "hall_gate_w", "hall_gate_e", "hall_bell_a", "hall_bell_b", "night_door", "night_board", "closed_mid", "fut_sun_mid", "fut_tea_mid", "fut_moon_mid"));
        for (int i = 0; i < MuseumExtra.ROOMS.size(); i++) for (int k = 0; k < 9; k++) names.addAll(List.of("trophy_" + i + "_" + k, "plate_" + i + "_" + k));
        if (WorldSystem.sites(t.getLevel().getServer(), "museum").isEmpty()) {
            t.succeed();
            return;
        }
        for (String n : names) t.assertTrue(WorldSystem.find(t.getLevel().getServer(), NS + n) != null, "no place " + n);
        t.succeed();
    }

    /** One Valley: small for three seconds, then whole again, even when the collector has left. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400, batch = "collected")
    public void theCollectedComeBack(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        LivingEntity first = Probe.zombie(t, p, 3), second = Probe.zombie(t, p, 4);
        Probe.use(p, new ItemStack(CombatSystem.WEAPONS.get("museum:one_valley")), 1);
        t.assertTrue(Probe.skill(p), "the skill did nothing");
        t.runAfterDelay(20, () -> {
            t.assertTrue(first.getScale() < .5f && second.getScale() < .5f, "not small: " + first.getScale() + ", " + second.getScale());
            CombatTests.leave(p);
        });
        t.runAfterDelay(80, () -> {
            for (LivingEntity e : List.of(first, second)) t.assertTrue(!e.isRemoved() && e.getScale() == 1, "did not come back: " + e.getScale());
            first.discard();
            second.discard();
            t.succeed();
        });
    }
}
