package dev.worldkeepers.test;

import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.mob.Dummy;
import dev.worldkeepers.ride.Ride;
import dev.worldkeepers.ride.RideNet;
import dev.worldkeepers.worlds.NightShift;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.story.Talks;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class AstraTests implements FabricGameTest {
    private static ServerPlayer player(GameTestHelper t) {
        ServerPlayer p = Dummy.join(t.getLevel(), "astra" + t.getLevel().random.nextInt(1000000));
        p.getInventory().clearContent();
        return p;
    }

    private static void leave(GameTestHelper t, ServerPlayer p) {
        Talks.close(p);
        p.server.getPlayerList().remove(p);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "astra")
    public void pellSellsForMarks(GameTestHelper t) {
        t.runAfterDelay(25, () -> {
            var rows = Content.list(Content.get("npcs", "pantry:pell"), "shop");
            t.assertTrue(!rows.isEmpty(), "Pell has no stock");
            for (var row : rows) t.assertTrue(row.getAsJsonArray().get(0).getAsString().startsWith("worldkeepers:coin*") && row.getAsJsonArray().get(1).getAsString().startsWith("pantry:"), "not a sale: " + row);
            t.succeed();
        });
    }

    /** Keys and summons come along through death, the whole stack with all that was done to it. The rest waits in the grave. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "astra")
    public void deathKeepsKeysAndSummons(GameTestHelper t) {
        ServerPlayer p = player(t);
        var key = StorySystem.stack("firstmark:cellar_key*3");
        key.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Mine"));
        var summon = StorySystem.stack("firstmark:road_horn");
        p.getInventory().add(key.copy());
        p.getInventory().add(summon.copy());
        p.getInventory().dropAll();
        t.runAfterDelay(25, () -> {
            var bag = p.getInventory().items;
            t.assertTrue(bag.stream().filter(s -> ItemStack.isSameItemSameComponents(s, key)).mapToInt(ItemStack::getCount).sum() == 3, "the keys are gone or changed");
            t.assertTrue(bag.stream().anyMatch(s -> ItemStack.matches(s, summon)), "the summon is gone");
            leave(t, p);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "astra")
    public void noPerkWithoutTheSlips(GameTestHelper t) {
        ServerPlayer p = player(t);
        offer(t, p);
        p.getInventory().dropAll();
        t.assertTrue(p.getInventory().isEmpty(), "slips still present");
        Talks.answer(p, 0);
        t.assertTrue(!Keeper.of(p).flag("night_shift:night_flask"), "a perk for nothing");
        offer(t, p);
        Talks.answer(p, 0);
        t.assertTrue(Keeper.of(p).flag("night_shift:night_flask") && p.getInventory().countItem(StorySystem.stack("night_shift:overtime").getItem()) == 0, "a paid perk was not handed over");
        leave(t, p);
    }

    private static void offer(GameTestHelper t, ServerPlayer p) {
        Talks.close(p);
        StorySystem.give(p, StorySystem.stack("night_shift:overtime*12"));
        Talks.open(p, "night_shift:tidy", -1);
        Talks.answer(p, 1);
        var page = Talks.answer(p, 0);
        t.assertTrue(page != null && page.toString().contains("Here you are"), "missing offer");
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "astra")
    public void rideNeedsSomethingThere(GameTestHelper t) {
        ServerPlayer p = player(t);
        List<String> earned = new java.util.ArrayList<>();
        dev.worldkeepers.core.Hooks.onSignal((who, id, n) -> {
            if (who == p && id.equals("ride:updraft")) earned.add(id);
        });
        for (String gone : List.of("hang", "slide")) {
            Ride.act(p, new RideNet.Do("mode", gone, 0, new Vec3(1, 0, 0)));
            t.assertTrue(Ride.mode(p).isEmpty(), gone + " is a move again");
        }
        aloft(t, p, earned);
    }

    private static void aloft(GameTestHelper t, ServerPlayer p, List<String> earned) {
        var base = p.blockPosition().above(20);
        p.teleportTo(base.getX() + .5, base.getY(), base.getZ() + .5);
        p.setOnGround(false);
        Ride.act(p, new RideNet.Do("updraft", "", 0, Vec3.ZERO));
        t.assertTrue(earned.isEmpty(), "credit with no heat: " + earned);
        leave(t, p);
    }

    private static void unplug(ServerPlayer p) {
        ServerPlayConnectionEvents.DISCONNECT.invoker().onPlayDisconnect(p.connection, p.server);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "astra_pay")
    public void allOvertimeArrives(GameTestHelper t) throws ReflectiveOperationException {
        ServerPlayer p = player(t);
        t.assertTrue(NightShift.play(List.of(p), 1, false), "shift failed");
        var of = NightShift.class.getDeclaredMethod("of", net.minecraft.world.entity.player.Player.class);
        of.setAccessible(true);
        Object run = of.invoke(null, p);
        var slips = run.getClass().getDeclaredField("slips");
        slips.setAccessible(true);
        slips.setInt(run, 200);
        unplug(p);
        int got = p.getInventory().countItem(StorySystem.stack("night_shift:overtime").getItem());
        t.assertTrue(got == 200, got + " of 200 overtime arrived");
        leave(t, p);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 3000, batch = "astra_round")
    public void leavingBetweenHallsCountsOnce(GameTestHelper t) {
        ServerPlayer p = player(t);
        String key = "night_shift:best_round", old = Facts.get(p.server, key);
        Facts.set(p.server, key, "0");
        t.assertTrue(NightShift.play(List.of(p), 1, false), "shift failed");
        boolean[] done = {false};
        t.onEachTick(() -> {
            if (done[0] || NightShift.status(p).equals("building")) return;
            done[0] = true;
            NightShift.win(p);
            NightShift.jump(p, "FIGHT", "", "");
            unplug(p);
            String best = Facts.get(p.server, key);
            Facts.set(p.server, key, old);
            t.assertTrue(best.equals("1"), "one hall cleared, " + best + " recorded");
            leave(t, p);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 3000, batch = "astra_shift")
    public void deathWhileFirstHallBuilds(GameTestHelper t) {
        ServerPlayer a = player(t), b = player(t);
        t.assertTrue(NightShift.play(List.of(a, b), 1, false), "shift failed");
        t.assertTrue(NightShift.status(a).equals("building"), "expected initial build");
        a.invulnerableTime = 0;
        a.hurt(a.serverLevel().damageSources().genericKill(), 1e6f);
        t.assertTrue(NightShift.working(a) && a.isAlive() && a.isInvisible(), "the fallen player is not sitting it out");
        t.succeedWhen(() -> {
            t.assertTrue(!NightShift.status(a).equals("building"), "building");
            t.assertTrue(NightShift.working(a) && NightShift.working(b) && !a.isInvisible(), "not back on their feet in the first hall");
            a.server.getPlayerList().remove(a);
            b.server.getPlayerList().remove(b);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "astra")
    public void keysChangePlacesOnce(GameTestHelper t) throws java.io.IOException {
        String bag = "key_key.travelersbackpack.inventory:key.keyboard.", ability = "key_Travel ability (hold to choose):key.keyboard.", rest = "fov:0.0\nkey_key.jump:key.keyboard.space\n";
        String old = rest + bag + "h\n" + ability + "b\n", now = rest + bag + "b\n" + ability + "h\n";
        for (String[] c : new String[][]{{old, now}, {now, now}, {rest + bag + "home\n" + ability + "b\n", null}, {rest + bag + "h\n" + ability + "j\n", null}, {rest, null}}) {
            var dir = java.nio.file.Files.createTempDirectory("wk_keys");
            var file = dir.resolve("options.txt");
            java.nio.file.Files.writeString(file, c[0]);
            dev.worldkeepers.core.OldSettings.swapKeys(dir, dir);
            String is = java.nio.file.Files.readString(file), want = c[1] == null ? c[0] : c[1];
            t.assertTrue(is.equals(want), "keys are " + is + " and not " + want);
            // Somebody who sets the old keys again keeps them.
            java.nio.file.Files.writeString(file, old);
            dev.worldkeepers.core.OldSettings.swapKeys(dir, dir);
            t.assertTrue(java.nio.file.Files.readString(file).equals(old), "changed a second time");
        }
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "astra")
    public void zoomAndTerminalKeys(GameTestHelper t) throws java.io.IOException {
        String mouse = "key_key.attack:key.mouse.left\nkey_key.use:key.mouse.right\n", term = "key_key.toms_storage.open_terminal:key.", zoom = "key_zoomify.key.zoom:key.keyboard.", good = mouse + term + "keyboard.grave.accent\n" + zoom + "z\n";
        for (String[] c : new String[][]{
                {mouse + zoom + "unknown\n" + term + "keyboard.z\n", good}, {mouse + zoom + "unknown\n" + term + "mouse.left\n", good}, {mouse + zoom + "unknown\n" + term + "keyboard.unknown\n", good}, {mouse, good}, {good, good},
                {mouse + term + "keyboard.p\n" + zoom + "f\n", mouse + term + "keyboard.p\n" + zoom + "f\n"},
                {mouse + "key_Own: key:key.keyboard.z\n" + zoom + "unknown\n" + term + "keyboard.z\n", mouse + "key_Own: key:key.keyboard.z\n" + zoom + "unknown\n" + term + "keyboard.grave.accent\n"}}) {
            var dir = java.nio.file.Files.createTempDirectory("wk_zoom");
            var file = dir.resolve("options.txt");
            java.nio.file.Files.writeString(file, c[0]);
            dev.worldkeepers.core.OldSettings.zoomKey(dir, dir);
            String is = java.nio.file.Files.readString(file);
            t.assertTrue(is.equals(c[1]), "keys are " + is + " and not " + c[1]);
        }
        // Later, by accident: the terminal on the left button, jump on the right one. A free button may be used.
        var dir = java.nio.file.Files.createTempDirectory("wk_mouse");
        var file = dir.resolve("options.txt");
        java.nio.file.Files.createDirectories(dir.resolve("yosbr"));
        java.nio.file.Files.writeString(dir.resolve("yosbr/options.txt"), term + "keyboard.grave.accent\n");
        java.nio.file.Files.writeString(file, "fov:0.0\n" + mouse + term + "mouse.left\nkey_key.jump:key.mouse.right\nkey_key.pickItem:key.mouse.middle\n");
        dev.worldkeepers.core.OldSettings.mouseKeys(dir, dir);
        String is = java.nio.file.Files.readString(file), want = "fov:0.0\n" + mouse + term + "keyboard.grave.accent\nkey_key.pickItem:key.mouse.middle\n";
        t.assertTrue(is.equals(want), "keys are " + is + " and not " + want);
        t.succeed();
    }
}
