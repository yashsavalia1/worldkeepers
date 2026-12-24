package dev.worldkeepers.test;

import dev.worldkeepers.combat.Probe;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.mob.Dummy;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.ride.Ride;
import dev.worldkeepers.ride.RideNet;
import dev.worldkeepers.story.Quests;
import dev.worldkeepers.worlds.NightShift;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.pantry.PantrySystem;
import dev.worldkeepers.pantry.Quick;
import dev.worldkeepers.story.Rescue;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.story.Talks;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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

    @GameTest(template = EMPTY_STRUCTURE, batch = "astra")
    public void deathKeepsWholeStacks(GameTestHelper t) {
        ServerPlayer p = player(t);
        var toy = PantrySystem.whole("confetti");
        t.assertTrue(PantrySystem.finished(toy), "missing initial finish");
        var cage = StorySystem.stack("pantry:pocket_cage");
        var who = new net.minecraft.nbt.CompoundTag();
        who.putString("who", "type:minecraft:chicken");
        cage.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(who));
        p.getInventory().add(toy.copy());
        p.getInventory().add(cage.copy());
        p.getInventory().dropAll();
        t.runAfterDelay(25, () -> {
            var bag = p.getInventory().items;
            t.assertTrue(bag.stream().anyMatch(s -> ItemStack.isSameItemSameComponents(s, toy)), "the paid finish is gone");
            t.assertTrue(bag.stream().anyMatch(s -> ItemStack.isSameItemSameComponents(s, cage)), "the creature is gone from the cage");
            leave(t, p);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "astra")
    public void usedUpStockIsNotLostProperty(GameTestHelper t) {
        ServerPlayer p = player(t);
        String id = "pantry:lottery_ticket";
        StorySystem.give(p, StorySystem.stack(id));
        Quick.press(p, new Quick.Press("set", 0, id));
        Quick.press(p, new Quick.Press("use", 0, ""));
        var ticket = StorySystem.stack(id).getItem();
        t.assertTrue(p.getInventory().countItem(ticket) == 0, "ticket was not used");
        p.getInventory().clearContent();
        List<String> stock = List.of("night_shift:night_locker_key", "bone_orchard:rib_seed", "pantry:confetti");
        for (String s : stock) StorySystem.give(p, StorySystem.stack(s));
        StorySystem.give(p, StorySystem.stack("buried_sun:kings_crown"));
        p.getInventory().clearContent();
        var back = Rescue.lost(p);
        t.assertTrue(!back.contains(id) && stock.stream().noneMatch(back::contains), "used-up stock came back free: " + back);
        t.assertTrue(back.contains("buried_sun:kings_crown") || StorySystem.count(p, "buried_sun:kings_crown") > 0, "a thing there is one of is neither on the Papers page nor given back: " + back);
        leave(t, p);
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

    @SuppressWarnings("unchecked")
    private static java.util.Map<String, Object> quests(ServerPlayer p) throws ReflectiveOperationException {
        var of = Class.forName("dev.worldkeepers.story.Save").getDeclaredMethod("of", net.minecraft.server.MinecraftServer.class);
        of.setAccessible(true);
        Object save = of.invoke(null, p.server);
        var field = save.getClass().getDeclaredField("quests");
        field.setAccessible(true);
        return (java.util.Map<String, Object>) field.get(save);
    }

    private static void pay(ServerPlayer p, String quest) throws ReflectiveOperationException {
        var pay = Quests.class.getDeclaredMethod("pay", ServerPlayer.class, String.class, com.google.gson.JsonObject.class);
        pay.setAccessible(true);
        pay.invoke(null, p, quest, Content.get("quests", quest));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "astra_facts")
    public void lateShareKeepsTheAct(GameTestHelper t) throws ReflectiveOperationException {
        ServerPlayer p = player(t);
        String act = "worldkeepers:act", old = Facts.get(p.server, act);
        try {
            Facts.set(p.server, act, "5");
            pay(p, "false_heaven:the_ninth_room");
            t.assertTrue(Facts.get(p.server, act).equals("5"), "a late share turned the act back to " + Facts.get(p.server, act));
        } finally {
            Facts.set(p.server, act, old);
        }
        leave(t, p);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "astra_facts")
    public void lateShareKeepsTheStanding(GameTestHelper t) throws ReflectiveOperationException {
        ServerPlayer p = player(t);
        String standing = "seventh_expedition:standing_1", old = Facts.get(p.server, standing);
        try {
            Facts.set(p.server, standing, "war");
            pay(p, "seventh_expedition:nothing_yet");
            t.assertTrue(Facts.get(p.server, standing).equals("war"), "a late share changed the standing to " + Facts.get(p.server, standing));
            // It is the last step that swears you in, once.
            var steps = Content.list(Content.get("quests", "seventh_expedition:nothing_yet"), "steps");
            t.assertTrue(steps.get(steps.size() - 1).toString().contains("signal:seventh_expedition:sworn_1"), "nothing swears you in");
        } finally {
            Facts.set(p.server, standing, old);
        }
        leave(t, p);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "astra_facts")
    public void blankNightsAfterTheCredits(GameTestHelper t) throws ReflectiveOperationException {
        ServerPlayer p = player(t);
        String act = "worldkeepers:act", old = Facts.get(p.server, act);
        var quests = quests(p);
        var one = quests.remove("firstmark:blank_night_1");
        var two = quests.remove("firstmark:blank_night_2");
        try {
            Facts.set(p.server, act, "5");
            for (int n = 1; n <= 2; n++) {
                String id = "firstmark:blank_night_" + n;
                t.assertTrue(Quests.state(p, id).equals("new"), id + " is " + Quests.state(p, id) + " after the finale");
                Quests.start(p, id);
                t.assertTrue(Quests.state(p, id).equals("step:ring"), id + " cannot be taken after the finale");
            }
        } finally {
            quests.remove("firstmark:blank_night_1");
            quests.remove("firstmark:blank_night_2");
            if (one != null) quests.put("firstmark:blank_night_1", one);
            if (two != null) quests.put("firstmark:blank_night_2", two);
            Facts.set(p.server, act, old);
        }
        leave(t, p);
    }

    private static void fill(ServerPlayer p) {
        for (int i = 0; i < p.getInventory().items.size(); i++)
            if (p.getInventory().items.get(i).isEmpty()) p.getInventory().items.set(i, new ItemStack(Items.DIRT, 64));
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 3000, batch = "astra_relic")
    public void bossRelicOnAFullBag(GameTestHelper t) {
        ServerPlayer p = player(t);
        var relic = StorySystem.stack("night_shift:last_torch").getItem();
        t.assertTrue(NightShift.play(List.of(p), 10, false), "shift failed");
        int[] left = {0};
        t.onEachTick(() -> {
            if (left[0] != 0) return;
            var boss = NightShift.foes(p).stream().filter(m -> m.contentId().equals("night_shift:supervisor")).findFirst().orElse(null);
            if (boss == null) return;
            fill(p);
            boss.finish(p);
            ServerPlayConnectionEvents.DISCONNECT.invoker().onPlayDisconnect(p.connection, p.server);
            p.getInventory().clearContent();
            left[0] = (int) t.getTick();
        });
        t.succeedWhen(() -> {
            t.assertTrue(left[0] != 0 && t.getTick() > left[0] + 30, "still on shift");
            t.assertTrue(p.getInventory().countItem(relic) == 1, "the first-win relic is gone");
            Talks.close(p);
            p.server.getPlayerList().remove(p);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "astra")
    public void oneMakersMark(GameTestHelper t) {
        ServerPlayer p = player(t);
        Keeper.of(p).tag().putInt("forged", 9);
        p.getInventory().setItem(0, StorySystem.stack("worldkeepers:keeper_sword"));
        for (int i = 1; i < 6; i++) p.getInventory().setItem(i, StorySystem.stack("worldkeepers:coin*64"));
        fill(p);
        // The rerolls need a forge within reach.
        var forge = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("worldkeepers:forge"));
        var beside = p.blockPosition().east(2);
        var was = t.getLevel().getBlockState(beside);
        t.getLevel().setBlockAndUpdate(beside, forge.defaultBlockState());
        t.assertTrue(Probe.make(p, "q:0"), "first reroll failed");
        t.assertTrue(Probe.make(p, "q:0"), "second reroll failed");
        var mark = StorySystem.stack("worldkeepers:makers_mark").getItem();
        var around = t.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(16), e -> e.getItem().is(mark));
        int made = around.size() + p.getInventory().countItem(mark);
        around.forEach(net.minecraft.world.entity.Entity::discard);
        t.getLevel().setBlockAndUpdate(beside, was);
        t.assertTrue(made == 1, made + " marks for one milestone");
        leave(t, p);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "astra")
    public void rideNeedsSomethingThere(GameTestHelper t) {
        ServerPlayer p = player(t);
        List<String> earned = new java.util.ArrayList<>();
        dev.worldkeepers.core.Hooks.onSignal((who, id, n) -> {
            if (who == p && (id.equals("ride:walljump") || id.equals("ride:updraft"))) earned.add(id);
        });
        Ride.act(p, new RideNet.Do("mode", "hang", 0, Vec3.ZERO));
        t.runAfterDelay(12, () -> {
            t.assertTrue(!Ride.mode(p).equals("hang"), "still hanging on flat ground");
            aloft(t, p, earned);
        });
    }

    private static void aloft(GameTestHelper t, ServerPlayer p, List<String> earned) {
        var level = t.getLevel();
        var base = p.blockPosition().above(20);
        var air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        p.teleportTo(base.getX() + .5, base.getY(), base.getZ() + .5);
        p.setOnGround(false);
        Ride.act(p, new RideNet.Do("wall", "", 0, new Vec3(-1, 0, 0)));
        Ride.act(p, new RideNet.Do("updraft", "", 0, Vec3.ZERO));
        t.assertTrue(earned.isEmpty(), "credit with no wall and no heat: " + earned);
        for (int y = 0; y <= 1; y++) level.setBlockAndUpdate(base.east().above(y), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        p.setOnGround(false);
        Ride.act(p, new RideNet.Do("wall", "", 0, new Vec3(-1, 0, 0)));
        t.assertTrue(earned.equals(List.of("ride:walljump")), "a real wall jump was not counted: " + earned);
        Ride.act(p, new RideNet.Do("mode", "hang", 0, new Vec3(1, 0, 0)));
        t.assertTrue(Ride.mode(p).equals("hang"), "a real ledge was refused");
        t.runAfterDelay(10, () -> {
            t.assertTrue(Ride.mode(p).equals("hang"), "a real ledge let go");
            for (int y = 0; y <= 1; y++) level.setBlockAndUpdate(base.east().above(y), air);
            t.runAfterDelay(12, () -> {
                t.assertTrue(!Ride.mode(p).equals("hang"), "still hanging where the wall is gone");
                leave(t, p);
            });
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "astra_boss")
    public void downgradeActiveEncore(GameTestHelper t) {
        ServerPlayer a = player(t), b = player(t);
        String id = "firstmark:mother_rut";
        Keeper.of(a).sub("bosses").putInt(id, 1);
        var boss = MobSystem.spawn(t.getLevel(), id, a.blockPosition());
        t.assertTrue(boss != null && MobSystem.encore(a, id), "no encore");
        MobSystem.wake(b, id);
        boss.finish(a);
        t.assertTrue(Keeper.of(a).sub("bosses").getInt(id) == 2, "win missing");
        t.assertTrue(Keeper.of(a).sub("encores").getInt(id) == 1, "a second player turned the encore into an ordinary fight");
        boss.discard();
        // And the other way round: an ordinary fight stays one.
        var again = MobSystem.spawn(t.getLevel(), id, a.blockPosition());
        MobSystem.wake(b, id);
        MobSystem.encore(a, id);
        again.finish(a);
        t.assertTrue(Keeper.of(a).sub("encores").getInt(id) == 1, "an ordinary fight was turned into an encore");
        again.discard();
        b.server.getPlayerList().remove(b);
        leave(t, a);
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
}
