package dev.worldkeepers.test;

import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.combat.Probe;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.mob.MobDef;
import dev.worldkeepers.world.WorldSystem;
import dev.worldkeepers.worlds.MuseumExtra;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import dev.worldkeepers.core.Hooks;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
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
    @GameTest(template = EMPTY_STRUCTURE, batch = "museum_places")
    public void theHallHasItsPlaces(GameTestHelper t) {
        List<String> names = new ArrayList<>(List.of("orrery", "lantern", "race", "older", "strongbox", "letterbox", "whale_bell", "doormat", "hall_gate", "hall_gate_w", "hall_gate_e", "hall_bell_a", "hall_bell_b", "night_door", "night_board", "closed_mid", "fut_sun_mid", "fut_tea_mid", "fut_moon_mid"));
        for (int i = 0; i < MuseumExtra.ROOMS.size(); i++) for (int k = 0; k < 9; k++) names.addAll(List.of("trophy_" + i + "_" + k, "plate_" + i + "_" + k));
        var s = t.getLevel().getServer();
        // The test server has no museum of its own.
        boolean ours = dev.worldkeepers.Worldkeepers.level(s, "museum") == null;
        var hall = EmptyThroneTests.open(s, "museum");
        List<String> none = names.stream().filter(n -> WorldSystem.find(s, NS + n) == null).toList();
        if (ours) EmptyThroneTests.close(hall);
        t.assertTrue(none.isEmpty(), "no place for " + none);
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

    /** Whoever walked past earlier must still be told: a visit counts from before the quest, a signal that is only sent on time does not. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void theStoryIsNotSkipped(GameTestHelper t) {
        for (var step : Content.objects(Content.get("quests", NS + "mind_the_rope"), "steps"))
            t.assertTrue(!Content.str(step, "goal", "").startsWith("visit:"), "an old visit skips " + Content.str(step, "id", ""));
        t.succeed();
    }

    /** Six clicks on heaps that do not move once counted as six dug heaps. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void aHeapThatStaysDoesNotCount(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        List<String> heard = new ArrayList<>();
        Hooks.onSignal((who, id, n) -> {
            if (who == p) heard.add(id);
        });
        BlockPos at = t.absolutePos(new BlockPos(2, 2, 2));
        t.setBlock(2, 2, 2, BuiltInRegistries.BLOCK.get(ResourceLocation.parse(NS + "fallen_roof")));
        UseBlockCallback.EVENT.invoker().interact(p, p.level(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
        t.assertTrue(!heard.contains(NS + "dig"), "counted: " + heard);
        t.setBlock(2, 2, 2, net.minecraft.world.level.block.Blocks.AIR);
        CombatTests.leave(p);
        t.succeed();
    }

    /** Crouched, the Day Ticket travels to the Cloakroom, but not away from the bell somebody pulls with it in the hand. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void theTicketLeavesTheBellAlone(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        List<String> heard = new ArrayList<>();
        Hooks.onSignal((who, id, n) -> {
            if (who == p) heard.add(id);
        });
        BlockPos at = t.absolutePos(new BlockPos(2, 2, 2));
        t.setBlock(2, 2, 2, BuiltInRegistries.BLOCK.get(ResourceLocation.parse(NS + "bell_rope")));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(NS + "day_ticket"))));
        for (boolean crouched : new boolean[]{false, true}) {
            heard.clear();
            p.setShiftKeyDown(crouched);
            UseBlockCallback.EVENT.invoker().interact(p, p.level(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
            t.assertTrue(heard.contains(NS + "rope"), (crouched ? "crouched" : "standing") + " the bell does not ring: " + heard);
        }
        CombatTests.leave(p);
        t.succeed();
    }

    /** Every exhibit needs its way in, its way out and, for the small ones, a number the marker can lead to. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "museum_places")
    public void theExhibitsHaveTheirWays(GameTestHelper t) {
        List<String> names = new ArrayList<>();
        for (String room : List.of("ferry", "oven", "pond", "bees", "school", "fut_sun", "fut_tea", "fut_moon")) names.addAll(List.of("in_" + room, "sc_" + room, "out_" + room));
        for (String room : List.of("ferry", "oven", "pond", "bees")) names.add("one_" + room);
        for (String two : List.of("lh", "st", "beam")) names.addAll(List.of(two + "_a", two + "_b", two + "_gate"));
        List<String> marks = new ArrayList<>();
        Content.all("builds").forEach((id, b) -> Content.objects(b, "marks").forEach(m -> marks.add(Content.str(m, "k", ""))));
        names.removeIf(n -> marks.stream().anyMatch(m -> m.equals("point:" + n) || m.equals("point:" + NS + n)));
        t.assertTrue(names.isEmpty(), "no place for " + names);
        t.succeed();
    }
}
