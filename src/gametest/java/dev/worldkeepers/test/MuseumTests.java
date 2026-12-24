package dev.worldkeepers.test;

import com.google.gson.JsonObject;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.combat.Probe;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.mob.Dummy;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class MuseumTests implements FabricGameTest {
    private static final String NS = "museum:";

    /** The town, the dungeons and the boss building have every mark the others look for. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void theWorldHasItsPlaces(GameTestHelper t) {
        Map<String, List<String>> wanted = Map.of("rotunda", List.of("spawn", "waystation", "enchanting", "anvil", "npc:worldkeepers:lucky_lena", "portal_place", "npc:museum:winnie", "npc:museum:dora", "npc:museum:otto", "gate:night_shift"),
                "closed_wing", List.of("altar", "waystation"), "yards", List.of("search", "npc:museum:rob", "waystation"), "ferry", List.of("search", "npc:museum:lew", "extra:museum:left_umbrella", "waystation"),
                "stores_gate", List.of("door", "waystation"), "lighthouse_rocks", List.of("door", "waystation"), "gallery_88_gate", List.of("door", "waystation"), "lighthouse_lamp_room", List.of("miniboss", "own:lamp"));
        List<String> none = new ArrayList<>();
        wanted.forEach((build, marks) -> {
            List<String> have = Content.objects(Content.get("builds", NS + build), "marks").stream().map(m -> Content.str(m, "k", "")).toList();
            for (String m : marks) if (!have.contains(m)) none.add(build + " " + m);
        });
        t.assertTrue(none.isEmpty(), "missing: " + none);
        long clocks = Content.objects(Content.get("builds", NS + "yards"), "marks").stream().filter(m -> Content.str(m, "k", "").equals("search")).count();
        t.assertTrue(clocks == 8, "8 Broken Clocks in the Storage Yards, not " + clocks);
        t.succeed();
    }

    /** The Stop Watch: who stands near does not move, and the guard stops healing. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300, batch = "museum_watch")
    public void theWatchStopsThem(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        LivingEntity zombie = Probe.zombie(t, p, 3);
        WkMob guard = MobSystem.spawn(t.getLevel(), NS + "attendant", t.absolutePos(new BlockPos(5, 2, 5)));
        t.assertTrue(guard != null, "no guard");
        ItemStack watch = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(NS + "stop_watch")));
        p.setItemInHand(InteractionHand.MAIN_HAND, watch);
        guard.setHealth(guard.getMaxHealth() / 2);
        float low = guard.getHealth();
        for (int i = 0; i <= 40; i++) Hooks.ATTACKS.get(NS + "heal").tick(guard, p, new JsonObject(), i);
        float more = guard.getHealth();
        t.assertTrue(more > low, "he does not heal: " + low + " " + more);
        Hooks.USES.get(NS + "stop_watch").use(p, t.getLevel(), null, watch);
        t.assertTrue(Hooks.ATTACKS.get(NS + "heal").tick(guard, p, new JsonObject(), 41), "he goes on healing");
        t.assertTrue(guard.getHealth() <= low, "he keeps what he healed: " + low + " " + guard.getHealth());
        t.assertTrue(p.getCooldowns().isOnCooldown(watch.getItem()), "the watch does not rest");
        double x = zombie.getX(), z = zombie.getZ();
        t.runAfterDelay(30, () -> {
            t.assertTrue(Math.hypot(zombie.getX() - x, zombie.getZ() - z) < 1.5, "the zombie walks on");
            zombie.discard();
            guard.discard();
            CombatTests.leave(p);
            t.succeed();
        });
    }

    /** After a Pear Soup nothing slows, and the clock hand on the floor hits whoever stands still, once a turn and not in the air. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300, batch = "museum_soup")
    public void theSoupAndTheClockHand(GameTestHelper t) {
        BlockPos at = t.absolutePos(new BlockPos(4, 2, 4));
        ServerPlayer p = Dummy.join(t.getLevel(), "soup");
        p.setNoGravity(true);
        p.teleportTo(at.getX() + 4.5, at.getY(), at.getZ() + .5);
        WkMob guard = MobSystem.spawn(t.getLevel(), NS + "attendant", at);
        t.assertTrue(guard != null, "no guard");
        guard.setNoAi(true);
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 6000, 3));
        t.runAfterDelay(20, () -> {
            t.assertTrue(p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the slowness is gone before the soup");
            new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(NS + "wednesday_soup"))).finishUsingItem(t.getLevel(), p);
        });
        t.runAfterDelay(50, () -> t.assertTrue(!p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "still slow after the soup"));
        // Whoever has just joined cannot be hurt for three seconds.
        t.runAfterDelay(100, () -> {
            p.teleportTo(guard.getX() + 4, guard.getY(), guard.getZ());
            float whole = p.getHealth();
            boolean over = false;
            for (int i = 0; i <= 160 && !over; i++) over = Hooks.ATTACKS.get(NS + "hand").tick(guard, p, new JsonObject(), i);
            t.assertTrue(over, "the hand turns for ever");
            t.assertTrue(p.getHealth() < whole, "the hand does not hit: " + p.getHealth());
            guard.discard();
            CombatTests.leave(p);
            t.succeed();
        });
    }

    /** One Valley: small for three seconds, then whole again, even when the collector has left. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400, batch = "collected")
    public void theCollectedComeBack(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        net.minecraft.world.entity.monster.Zombie first = Probe.zombie(t, p, 3), second = Probe.zombie(t, p, 4);
        // Other tests leave players far away, and a zombie nobody is near goes.
        first.setPersistenceRequired();
        second.setPersistenceRequired();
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
