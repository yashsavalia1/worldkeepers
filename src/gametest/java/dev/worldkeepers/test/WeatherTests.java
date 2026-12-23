package dev.worldkeepers.test;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.events.*;
import dev.worldkeepers.mob.MobSystem;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Every rare weather begins, gives its thing to two players, survives a restart, ends and leaves nothing behind. */
public final class WeatherTests implements FabricGameTest {
    private static final int HIGH = 220;

    /** Two players on a bare floor high up in this world. */
    private static ServerPlayer[] stage(GameTestHelper t, String ns) {
        MinecraftServer s = t.getLevel().getServer();
        Probes.end(s);
        Facts.set(s, EventsSystem.SWITCH, null);
        if (!ns.equals("firstmark")) Facts.set(s, ns + ":resolution", "keep");
        ServerLevel level = ns.equals("firstmark") ? s.overworld() : EmptyThroneTests.open(s, ns);
        BlockPos mid = new BlockPos(600, HIGH, 600);
        for (int x = -18; x <= 18; x++) for (int z = -18; z <= 18; z++) {
            level.setBlock(mid.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 2);
            for (int y = 0; y < 12; y++) level.setBlock(mid.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
        }
        ServerPlayer[] two = {CombatTests.player(t), CombatTests.player(t)};
        EventsTests.alone(two);
        for (int i = 0; i < 2; i++) {
            two[i].setGameMode(GameType.SURVIVAL);
            two[i].setInvulnerable(true);
            two[i].teleportTo(level, mid.getX() + .5 + i * 3, mid.getY(), mid.getZ() + .5, 0, 0);
            // Nobody sends movement for a made-up player: within one world its chunks would stay where it was born, and the neighbour would unload.
            level.getChunkSource().move(two[i]);
            two[i].setOnGround(true);
        }
        return two;
    }

    private static void run(GameTestHelper t, String ns, String thing) {
        boolean ours = !ns.equals("firstmark") && Worldkeepers.level(t.getLevel().getServer(), ns) == null;
        ServerPlayer[] two = stage(t, ns);
        ServerPlayer p = two[0], q = two[1];
        MinecraftServer s = p.server;
        Item item = Probes.item("events:" + thing);
        t.assertTrue(Weather.force(s, ns), "no weather in " + ns);
        t.assertTrue(ns.equals(Facts.get(s, "events:weather")) && "sign".equals(Facts.get(s, "events:sky")), "no sign: " + Facts.get(s, "events:sky"));
        t.assertTrue(!Weather.force(s, ns) && !EventsSystem.force(s, "raid"), "two things at once");
        // The second asked for a still picture.
        Weather.steady(q, true);
        t.assertTrue(Weather.journal(p) != null && Weather.journal(q) != null, "not in the journal");
        ServerLevel there = p.serverLevel();
        var neighbour = MobSystem.spawn(there, "events:linus", p.blockPosition().offset(2, 0, 3));
        Weather.hurry(s, false);
        int[] step = {0};
        boolean[] heard = {false}, odd = {false};
        t.onEachTick(() -> {
            if (step[0] == 3 || !Facts.get(s, "events:sky").equals("on")) return;
            if (step[0] == 0 && p.getInventory().countItem(item) == 0) Weather.grab(p);
            else if (step[0] == 0) {
                step[0] = 1;
                EventsSystem.restart(s);
            } else if (q.getInventory().countItem(item) == 0) Weather.grab(q);
            else if (step[0] == 1) step[0] = 2;
            heard[0] |= Weather.heard(p);
            odd[0] |= switch (ns) {
                case "sleeping_kingdom" -> p.hasEffect(MobEffects.LEVITATION);
                case "last_migration" -> p.getDeltaMovement().horizontalDistance() > .4;
                case "false_heaven" -> p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN);
                default -> true;
            };
            t.assertTrue(!q.hasEffect(MobEffects.LEVITATION) && q.getDeltaMovement().horizontalDistance() < .4, "moved although they asked for stillness");
            if (step[0] == 2 && odd[0] && heard[0]) {
                ItemStack held = p.getInventory().getItem(p.getInventory().findSlotMatchingItem(new ItemStack(item)));
                int had = held.getCount();
                var foe = ns.equals("sleeping_kingdom") ? MobSystem.spawn(there, "firstmark:bandit", p.blockPosition().offset(3, 0, -2)) : null;
                t.assertTrue(Hooks.USES.get("events:" + thing).use(p, p.serverLevel(), null, held) && held.getCount() == had - 1, "cannot be used");
                t.assertTrue(foe == null || foe.hasEffect(MobEffects.WEAKNESS), "nobody near gets drowsy");
                if (foe != null) foe.discard();
                step[0] = 3;
                Weather.hurry(s, true);
            }
            // Standing on the spot is not moving.
            p.setOnGround(true);
        });
        t.succeedWhen(() -> {
            t.assertTrue(step[0] == 3, "stuck at step " + step[0] + ", odd " + odd[0] + ", heard " + heard[0] + ", sky " + Facts.get(s, "events:sky") + ", on " + EventsSystem.what(s));
            t.assertTrue(EventsSystem.what(s).isEmpty(), "still on");
            t.assertTrue(Probes.staged(s) == 0, Probes.staged(s) + " things left behind");
            t.assertTrue("none".equals(Facts.get(s, "events:weather")) && Facts.get(s, "events:sky").equals(Facts.UNKNOWN), "the sky stayed");
            if (!ns.equals("firstmark")) Facts.set(s, ns + ":resolution", null);
            CombatTests.leave(p);
            CombatTests.leave(q);
            if (neighbour != null) neighbour.discard();
            if (ours) EmptyThroneTests.close(Worldkeepers.level(s, ns));
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100, batch = "weather_no")
    public void itCanBeSentAwayAndKeepsToSettledWorlds(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        MinecraftServer s = p.server;
        Probes.end(s);
        Facts.set(s, EventsSystem.SWITCH, null);
        Facts.set(s, "buried_sun:resolution", null);
        t.assertTrue(!Weather.force(s, "buried_sun"), "weather in a world that is not settled");
        t.assertTrue(Weather.force(s, "firstmark"), "no weather in Firstmark");
        Hooks.signal(p, "events:weather_no");
        t.assertTrue(EventsSystem.what(s).isEmpty() && Probes.wait(s, "weather") > 0, "cannot be declined");
        CombatTests.leave(p);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1500, batch = "weather_buried_sun")
    public void warmSnow(GameTestHelper t) {
        run(t, "buried_sun", "warm_flake");
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 3000, batch = "weather_last_migration")
    public void theLongTailwind(GameTestHelper t) {
        run(t, "last_migration", "lost_ribbon");
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1500, batch = "weather_firstmark")
    public void theNinefoldBow(GameTestHelper t) {
        run(t, "firstmark", "ninth_colour");
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 3000, batch = "weather_sleeping_kingdom")
    public void theFeatherTide(GameTestHelper t) {
        run(t, "sleeping_kingdom", "up_feather");
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 2500, batch = "weather_bone_orchard")
    public void theWalkingHour(GameTestHelper t) {
        run(t, "bone_orchard", "heel_flower");
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1500, batch = "weather_borrowed_moon")
    public void rainUpwards(GameTestHelper t) {
        run(t, "borrowed_moon", "dry_raindrop");
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 2500, batch = "weather_seventh_expedition")
    public void politeLightning(GameTestHelper t) {
        run(t, "seventh_expedition", "quiet_glass");
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 3000, batch = "weather_false_heaven")
    public void theFirstEvening(GameTestHelper t) {
        run(t, "false_heaven", "evening_bloom");
    }
}
