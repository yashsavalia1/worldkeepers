package dev.worldkeepers.test;

import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.worlds.SeventhExpedition;
import dev.worldkeepers.worlds.SeventhExpeditionExtra;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class SeventhExpeditionTests implements FabricGameTest {
    private static final String P = "seventh_expedition:";

    private static List<WkMob> marchers(ServerPlayer p) {
        return p.serverLevel().getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(60), e -> e.isAlive() && e.getTags().contains("wk_march"));
    }

    private static ServerPlayer player(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        for (int n = 1; n <= 6; n++) Facts.set(p.server, P + "standing_" + n, "welcome");
        return p;
    }

    private static void leave(ServerPlayer p) {
        for (int n = 1; n <= 6; n++) Facts.set(p.server, P + "standing_" + n, null);
        CombatTests.leave(p);
    }

    private static void chunks(ServerPlayer p, boolean keep) {
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) p.serverLevel().setChunkForced((p.getBlockX() >> 4) + x, (p.getBlockZ() >> 4) + z, keep);
    }

    /** All three waves, 30 on the field at once, the prize is paid, and nobody is left standing about afterwards. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 4000, batch = "seventh_march")
    public void march(GameTestHelper t) {
        ServerPlayer p = player(t);
        chunks(p, true);
        SeventhExpeditionExtra.ring(p);
        int[] most = {0, 0, 0};
        double[] slow = {0};
        for (int i = 1; i <= 180; i++) {
            int n = i;
            t.runAfterDelay(150 + i * 20L, () -> {
                if (most[2] > 0) return;
                p.setHealth(p.getMaxHealth());
                SeventhExpeditionExtra.second(p);
                int[] c = SeventhExpeditionExtra.count();
                if (c[1] + c[2] >= 28) slow[0] = Math.max(slow[0], p.server.getAverageTickTimeNanos() / 1e6);
                if (c[0] >= 1) most[0] = Math.max(most[0], c[1] + c[2]);
                if (c[0] > most[1]) System.out.println("MARCH wave " + c[0] + " after " + n + " seconds, " + c[1] + " against " + c[2]);
                most[1] = Math.max(most[1], c[0]);
                // The six can do it alone. Only if they take too long does somebody help.
                if (n >= 150) for (WkMob m : marchers(p)) if (m.contentId().matches(".*(chalk_hand|old_fault|eighth_fault)")) m.hurt(p.damageSources().playerAttack(p), 9999);
                boolean won = Feats.has(p, P + "leader");
                if (n < 180 && !(won && marchers(p).isEmpty())) return;
                most[2] = 1;
                System.out.println("MARCH over after " + n + " seconds, most " + most[0] + ", worst average tick " + slow[0] + " ms");
                int left = marchers(p).size(), paid = p.getInventory().countItem(BuiltInRegistries.ITEM.get(ResourceLocation.parse(P + "truce_token")));
                boolean all = Feats.has(p, P + "all_six");
                chunks(p, false);
                leave(p);
                t.assertTrue(won && all && most[1] == 3, "wave " + most[1] + ", won " + won + ", all six " + all);
                t.assertTrue(paid >= 18, "paid " + paid);
                t.assertTrue(most[0] >= 30, "fighters at once: " + most[0]);
                t.assertTrue(left == 0, "still here: " + left);
                t.succeed();
            });
        }
    }

    /** The leader walks away: everybody goes home and the bell works again. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 900, batch = "seventh_walk")
    public void marchLeft(GameTestHelper t) {
        ServerPlayer p = player(t);
        SeventhExpeditionExtra.ring(p);
        t.runAfterDelay(180, () -> {
            List<WkMob> all = marchers(p);
            p.moveTo(p.getX() + 200, p.getY(), p.getZ());
            for (int i = 0; i < 25; i++) SeventhExpeditionExtra.second(p);
            long left = all.stream().filter(Entity::isAlive).count();
            int after = SeventhExpeditionExtra.count()[0];
            SeventhExpeditionExtra.ring(p);
            int again = SeventhExpeditionExtra.count()[0];
            p.moveTo(p.getX() + 200, p.getY(), p.getZ());
            for (int i = 0; i < 25; i++) SeventhExpeditionExtra.second(p);
            leave(p);
            t.assertTrue(all.size() >= 18, "came: " + all.size());
            t.assertTrue(left == 0 && after == -2, "left behind: " + left + ", wave " + after);
            t.assertTrue(again == 0, "again: " + again);
            t.succeed();
        });
    }

    /** A better score is kept, the steps pay once a day. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "seventh_games")
    public void prizes(GameTestHelper t) {
        ServerPlayer p = player(t);
        var steel = BuiltInRegistries.ITEM.get(ResourceLocation.parse(P + "proofsteel"));
        SeventhExpeditionExtra.prizes(p, 100);
        t.assertTrue(p.getInventory().countItem(steel) == 0, "nothing for a hundred");
        SeventhExpeditionExtra.prizes(p, 320);
        SeventhExpeditionExtra.prizes(p, 460);
        t.assertTrue(p.getInventory().countItem(steel) == 2, "steel: " + p.getInventory().countItem(steel));
        t.assertTrue(Feats.has(p, P + "disciplined"), "feat");
        leave(p);
        t.succeed();
    }

    /** One basket finds the other. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "seventh_lift")
    public void lift(GameTestHelper t) {
        ServerPlayer p = player(t);
        var basket = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(P + "basket")).defaultBlockState();
        BlockPos low = t.absolutePos(new BlockPos(2, 1, 2)), high = low.offset(3, 40, 2);
        p.serverLevel().setBlockAndUpdate(low, basket);
        p.serverLevel().setBlockAndUpdate(high, basket);
        for (BlockPos[] go : List.of(new BlockPos[]{low, high}, new BlockPos[]{high, low})) {
            p.gameMode.useItemOn(p, p.serverLevel(), net.minecraft.world.item.ItemStack.EMPTY, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(go[0].getCenter(), net.minecraft.core.Direction.UP, go[0], false));
            t.assertTrue(p.blockPosition().distManhattan(go[1]) <= 1, "at " + p.blockPosition() + ", not " + go[1]);
        }
        p.serverLevel().setBlockAndUpdate(high, Blocks.AIR.defaultBlockState());
        leave(p);
        t.succeed();
    }

    /** The gap closes from what the world remembers, no scheduled task is needed: that is what a restart leaves. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "seventh_step")
    public void stepHoldsAfterRestart(GameTestHelper t) {
        BlockPos at = t.absolutePos(new BlockPos(2, 2, 2));
        t.getLevel().setBlockAndUpdate(at, BuiltInRegistries.BLOCK.get(ResourceLocation.parse(P + "second_step")).defaultBlockState());
        SeventhExpedition.crack(t.getLevel(), at);
        SeventhExpedition.mend(t.getLevel());
        t.assertTrue(t.getLevel().getBlockState(at).isAir() && Facts.get(t.getLevel().getServer(), P + "cracked").contains("" + at.asLong()), "not open, or not remembered");
        t.runAfterDelay(40, () -> {
            t.assertTrue(t.getLevel().getBlockState(at).isAir(), "something else closed it");
            SeventhExpedition.mend(t.getLevel());
            t.assertTrue(BuiltInRegistries.BLOCK.getKey(t.getLevel().getBlockState(at).getBlock()).toString().equals(P + "held_step"), "still " + t.getLevel().getBlockState(at));
            t.assertTrue(Facts.get(t.getLevel().getServer(), P + "cracked").equals(Facts.UNKNOWN), "still remembered");
            t.succeed();
        });
    }

    /** Whoever sits down later does not take the chairs of the first. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "seventh_sitting")
    public void twoAtTheTable(GameTestHelper t) {
        ServerPlayer a = player(t), b = player(t);
        Facts.set(a.server, P + "sitting", "called");
        Hooks.signal(a, P + "sit_start");
        for (int i = 0; i < 4; i++) Hooks.signal(a, P + "chair");
        Hooks.signal(b, P + "sit_start");
        for (int i = 0; i < 3; i++) Hooks.signal(b, P + "hat");
        Hooks.signal(b, P + "count_chairs");
        String between = Facts.get(a.server, P + "sitting");
        Hooks.signal(a, P + "count_chairs");
        String after = Facts.get(a.server, P + "sitting");
        for (String f : new String[]{"sitting", "wheels", "wheel_1", "wheel_2", "wheel_3", "wheel_4", "wheel_5", "wheel_6"}) Facts.set(a.server, P + f, null);
        leave(b);
        leave(a);
        t.assertTrue(between.equals("called") && after.equals("done"), "after three hats " + between + ", after four chairs " + after);
        t.succeed();
    }

    /** Whoever began it leaves. A friend who has fought finishes it. Somebody far away, or who only stands and looks, gets nothing and leads nobody. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "seventh_friend")
    public void starterLeaves(GameTestHelper t) {
        ServerPlayer b = player(t);
        BlockPos at = t.absolutePos(new BlockPos(5, 1, 5));
        t.getLevel().setBlockAndUpdate(at, BuiltInRegistries.BLOCK.get(ResourceLocation.parse(P + "post_flag")).defaultBlockState());
        Vec3 home = b.position();
        b.moveTo(home.add(200, 0, 0));
        int came = pullAndLeave(player(t), at, null), far = tokens(b);
        b.moveTo(home);
        int second = pullAndLeave(player(t), at, null), looked = tokens(b);
        int third = pullAndLeave(player(t), at, b), fought = tokens(b);

        int watched = marchAndLeave(player(t), null);
        int led = marchAndLeave(player(t), b);
        b.moveTo(home.add(200, 0, 0));
        seconds(b, 25);
        int gone = SeventhExpeditionExtra.count()[0];
        leave(b);
        t.assertTrue(came > 0 && far == 0, came + " came, somebody far away got " + far);
        t.assertTrue(second > 0 && looked == 0, second + " came, somebody who only looked got " + looked);
        t.assertTrue(third > 0 && fought == 4, third + " came, the friend got " + fought);
        t.assertTrue(watched == -2, "a march with somebody who only looks: wave " + watched);
        t.assertTrue(led >= 1 && gone == -2, "march with a friend: wave " + led + ", with nobody: " + gone);
        t.succeed();
    }

    /** Rings, waits for the first wave, lets the friend strike once and logs out. Returns the wave after 25 seconds more. */
    private static int marchAndLeave(ServerPlayer p, ServerPlayer friend) {
        SeventhExpeditionExtra.ring(p);
        seconds(p, 12);
        if (friend != null) marchers(p).stream().filter(m -> m.contentId().endsWith("chalk_hand")).findFirst().ifPresent(m -> m.hurt(p.damageSources().playerAttack(friend), 1));
        CombatTests.leave(p);
        seconds(p, 25);
        return SeventhExpeditionExtra.count()[0];
    }

    /** What the game does once a second for everybody in the world. */
    private static void seconds(ServerPlayer p, int n) {
        for (int i = 0; i < n; i++) for (ServerPlayer o : List.copyOf(p.serverLevel().players())) SeventhExpeditionExtra.second(o);
    }

    /** Whoever comes after the wheels were taken gets each of them once. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "seventh_wheels")
    public void wheelsForLatecomers(GameTestHelper t) {
        Facts.set(t.getLevel().getServer(), P + "wheel_1", "taken");
        Facts.set(t.getLevel().getServer(), P + "wheel_4", "table");
        ServerPlayer p = player(t);
        SeventhExpedition.wheels(p);
        SeventhExpedition.wheels(p);
        int one = has(p, "wheel_1"), two = has(p, "wheel_2"), four = has(p, "wheel_4");
        p.getInventory().clearContent();
        SeventhExpedition.wheels(p);
        int later = has(p, "wheel_1");
        for (int n : new int[]{1, 4}) Facts.set(p.server, P + "wheel_" + n, null);
        leave(p);
        t.assertTrue(one == 1 && two == 0 && four == 1 && later == 0, one + " " + two + " " + four + ", after putting them away " + later);
        t.succeed();
    }

    private static int has(ServerPlayer p, String item) {
        return p.getInventory().countItem(BuiltInRegistries.ITEM.get(ResourceLocation.parse(P + item)));
    }

    private static int tokens(ServerPlayer p) {
        return has(p, "truce_token");
    }

    /** Pulls the halyard, lets the friend strike once, sends home who minds, and logs out before the second is over. Returns how many minded. */
    private static int pullAndLeave(ServerPlayer p, BlockPos at, ServerPlayer friend) {
        pull(p, at);
        List<WkMob> minded = marchers(p);
        if (friend != null) minded.getFirst().hurt(p.damageSources().playerAttack(friend), 1);
        minded.forEach(Entity::discard);
        CombatTests.leave(p);
        seconds(p, 1);
        return minded.size();
    }

    private static void pull(ServerPlayer p, BlockPos at) {
        p.gameMode.useItemOn(p, p.serverLevel(), net.minecraft.world.item.ItemStack.EMPTY, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(at.getCenter(), net.minecraft.core.Direction.UP, at, false));
    }
}
