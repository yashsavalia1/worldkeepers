package dev.worldkeepers.test;

import dev.worldkeepers.combat.Shot;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.story.Quests;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.story.Talks;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.world.WorldSystem;
import dev.worldkeepers.worlds.SeventhExpedition;
import dev.worldkeepers.worlds.SeventhExpeditionExtra;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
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

    /** All three waves, eighteen friends against four at most, the prize is paid, and nobody is left standing about afterwards. */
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
                if (c[1] + c[2] >= 20) slow[0] = Math.max(slow[0], p.server.getAverageTickTimeNanos() / 1e6);
                if (c[0] >= 1) most[0] = Math.max(most[0], c[1] + c[2]);
                if (c[0] > most[1]) System.out.println("MARCH wave " + c[0] + " after " + n + " seconds, " + c[1] + " against " + c[2]);
                // As if a charge had carried it off: it has to come back by itself.
                if (c[0] == 3 && most[1] < 3) for (WkMob m : marchers(p)) if (m.contentId().endsWith("eighth_fault")) m.teleportTo(p.getX(), p.getY(), p.getZ() - 58);
                most[1] = Math.max(most[1], c[0]);
                // The six can do it alone. Only if they take too long does somebody help.
                if (n >= 150) for (WkMob m : marchers(p)) if (m.contentId().matches(".*(chalk_hand|old_fault|eighth_fault)")) m.hurt(p.damageSources().playerAttack(p), 9999);
                boolean won = Feats.has(p, P + "leader");
                if (n < 180 && !(won && marchers(p).isEmpty())) return;
                most[2] = 1;
                System.out.println("MARCH over after " + n + " seconds, most " + most[0] + ", worst average tick " + slow[0] + " ms");
                int left = marchers(p).size(), paid = p.getInventory().countItem(BuiltInRegistries.ITEM.get(ResourceLocation.parse(P + "truce_token")));
                boolean all = Feats.has(p, P + "all_six");
                List<String> foes = p.serverLevel().getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(120), e -> e.isAlive() && !e.contentId().contains("soldier_")).stream()
                        .map(e -> e.contentId().substring(P.length()) + " " + e.state() + " " + (int) e.getHealth() + "/" + (int) e.getMaxHealth() + " at " + e.blockPosition().subtract(p.blockPosition()).toShortString() + (e.getTags().contains("wk_march") ? "" : " drawn")).toList();
                chunks(p, false);
                leave(p);
                t.assertTrue(won && all && most[1] == 3, "wave " + most[1] + ", won " + won + ", all six " + all + ", " + java.util.Arrays.toString(SeventhExpeditionExtra.count()) + ", left " + foes);
                t.assertTrue(paid >= 18, "paid " + paid);
                t.assertTrue(most[0] >= 20 && most[0] <= 24, "fighters at once: " + most[0]);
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
        StorySystem.take(p, P + "wheel_1", 1);
        SeventhExpedition.wheels(p);
        int later = has(p, "wheel_1");
        for (int n : new int[]{1, 4}) Facts.set(p.server, P + "wheel_" + n, null);
        leave(p);
        t.assertTrue(one == 1 && two == 0 && four == 1 && later == 0, one + " " + two + " " + four + ", after putting them away " + later);
        t.succeed();
    }

    private static int has(ServerPlayer p, String item) {
        return StorySystem.count(p, P + item);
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

    /** Four blows, each of which arrives twice, and one real shot: that is five, and the post stays where it is. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "seventh_post")
    public void practicePost(GameTestHelper t) {
        ServerPlayer p = player(t);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        BlockPos at = t.absolutePos(new BlockPos(3, 1, 4));
        t.getLevel().setBlockAndUpdate(at, BuiltInRegistries.BLOCK.get(ResourceLocation.parse(P + "practice_post")).defaultBlockState());
        int[] done = {0};
        Hooks.onSignal((who, id, n) -> { if (who == p && id.equals(P + "practiced")) done[0]++; });
        InteractionResult[] said = {null};
        for (int i = 0; i < 4; i++) t.runAfterDelay(1 + i * 6L, () -> {
            for (int k = 0; k < 2; k++) said[0] = AttackBlockCallback.EVENT.invoker().interact(p, p.level(), InteractionHand.MAIN_HAND, at, Direction.NORTH);
        });
        t.runAfterDelay(30, () -> {
            t.assertTrue(done[0] == 0, "four were enough");
            Shot shot = new Shot(p, Shot.ARROW, 0xFFFFFF, .3f);
            shot.shoot(Vec3.atCenterOf(at).subtract(shot.position()), 1);
            t.getLevel().addFreshEntity(shot);
        });
        t.runAfterDelay(50, () -> {
            boolean stands = !t.getLevel().getBlockState(at).isAir();
            leave(p);
            t.assertTrue(done[0] == 1 && said[0] == InteractionResult.SUCCESS && stands, "four blows and a shot: " + done[0] + ", " + said[0] + ", still there " + stands);
            t.succeed();
        });
    }

    /** A deck with a wall and a roof: nobody is put over the edge, into the wall or on the roof, and nobody can hurt those who only sit. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "seventh_sitters")
    public void sittersStandOnTheFloor(GameTestHelper t) {
        ServerPlayer p = player(t);
        BlockPos mid = t.absolutePos(new BlockPos(4, 30, 4));
        var l = t.getLevel();
        for (BlockPos b : BlockPos.betweenClosed(mid.offset(-4, -1, -4), mid.offset(4, -1, 4))) l.setBlockAndUpdate(b, Blocks.STONE.defaultBlockState());
        for (BlockPos b : BlockPos.betweenClosed(mid.offset(-4, 4, -4), mid.offset(4, 4, 4))) l.setBlockAndUpdate(b, Blocks.STONE.defaultBlockState());
        for (BlockPos b : BlockPos.betweenClosed(mid.offset(3, 0, -4), mid.offset(3, 3, 4))) l.setBlockAndUpdate(b, Blocks.STONE.defaultBlockState());
        List<String> bad = new ArrayList<>();
        for (int a = 0; a < 360; a += 20) {
            BlockPos q = SeventhExpedition.floor(l, Vec3.atBottomCenterOf(mid), Vec3.atBottomCenterOf(mid).add(Math.sin(Math.toRadians(a)) * 9, 0, Math.cos(Math.toRadians(a)) * 9));
            if (q.getY() != mid.getY() || q.getX() >= mid.getX() + 3 || Math.abs(q.getX() - mid.getX()) > 4 || Math.abs(q.getZ() - mid.getZ()) > 4) bad.add(a + " " + q.subtract(mid).toShortString());
        }
        WkMob sitter = MobSystem.spawn(l, P + "sitter", mid);
        float before = sitter.getHealth();
        sitter.hurt(p.damageSources().playerAttack(p), 5);
        float after = sitter.getHealth();
        sitter.discard();
        for (BlockPos b : BlockPos.betweenClosed(mid.offset(-4, -1, -4), mid.offset(4, 4, 4))) l.setBlockAndUpdate(b, Blocks.AIR.defaultBlockState());
        leave(p);
        t.assertTrue(bad.isEmpty(), "put to " + bad);
        t.assertTrue(before == after, "a sitter was hurt: " + before + " to " + after);
        t.succeed();
    }

    /** The light leads to a person or a spot, never to the middle of a building. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "seventh_pins")
    public void pinsAreNoBuildings(GameTestHelper t) {
        List<String> bad = new ArrayList<>();
        Content.all("quests").forEach((id, q) -> {
            if (id.startsWith(P)) for (var s : Content.objects(q, "steps")) {
                String pin = Content.str(s, "pin", "");
                if (Content.get("builds", pin) != null) bad.add(id + " " + Content.str(s, "id", "") + ": " + pin);
            }
        });
        t.assertTrue(bad.isEmpty(), "" + bad);
        t.succeed();
    }

    /** Whoever has been heard is not asked for again, and three are enough in any order. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "seventh_three")
    public void threeAccounts(GameTestHelper t) {
        ServerPlayer p = player(t);
        String quest = P + "six_accounts";
        Quests.start(p, P + "seven_cups");
        for (String s : List.of("planted", "practiced")) Hooks.signal(p, P + s);
        Hooks.signal(p, "talk:" + P + "tib");
        for (int i = 0; i < 3; i++) Hooks.signal(p, "kill:" + P + "tryhound");
        Quests.start(p, quest);
        List<String> seen = new ArrayList<>(List.of(Quests.state(p, quest)));
        for (int n : new int[]{5, 1, 3}) { Hooks.signal(p, P + "heard_" + n); seen.add(Quests.state(p, quest)); }
        Facts.set(p.server, P + "argument", "settled");
        Facts.set(p.server, P + "door_in_wall", "no");
        Facts.set(p.server, P + "standing_4", "stranger");
        String brick = "" + Talks.open(p, P + "arkell", -1);
        Talks.close(p);
        for (String f : new String[]{"heard_1", "heard_3", "heard_5", "heard_three", "argument", "door_in_wall"}) Facts.set(p.server, P + f, null);
        marchers(p).forEach(Entity::discard);
        leave(p);
        t.assertTrue(seen.equals(List.of("step:three|step:three_2|step:three_3|step:three_4|step:three_5", "step:three|step:three_2|step:three_3|step:three_5", "step:three_2|step:three_3|step:three_5", "step:bout")), "steps " + seen);
        t.assertTrue(brick.contains("What did your people find?"), "with the wall bricked up she no longer tells her account: " + brick);
        t.succeed();
    }

    /** Every step leads somewhere, every boss with a trick says it, and each wheel has its own light that follows the errand. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "seventh_light")
    public void everyStepHasALight(GameTestHelper t) {
        List<String> bad = new ArrayList<>();
        Content.all("quests").forEach((id, q) -> {
            if (id.startsWith(P)) for (var s : Content.objects(q, "steps")) if (Content.str(s, "pin", "").isEmpty() && !Content.str(s, "goal", "").matches("(boss|talk|visit|bring):.*")) bad.add(id + " " + Content.str(s, "id", ""));
        });
        Content.all("mobs").forEach((id, m) -> { if (id.startsWith(P) && Content.str(m, "kind", "").contains("boss") && Content.str(m, "tip", "").isEmpty()) bad.add("no tip: " + id); });
        ServerPlayer p = player(t);
        String quest = P + "seven_wheels wheel_1";
        Facts.set(p.server, P + "heard_1", null);
        String first = Hooks.STEPS.get(quest).apply(p);
        Facts.set(p.server, P + "heard_1", "yes");
        String ask = Hooks.STEPS.get(quest).apply(p);
        Quests.start(p, P + "nothing_yet");
        String then = Hooks.STEPS.get(quest).apply(p);
        Facts.set(p.server, P + "heard_1", null);
        leave(p);
        t.assertTrue(bad.isEmpty(), "" + bad);
        t.assertTrue(first.contains("what happened") && ask.contains("stuck in the Door") && then.contains("Right-click the letter"), first + " / " + ask + " / " + then);
        t.succeed();
    }

    /** In the real Yard: both great lifts have a basket at each end, and each end leads to the other. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 2400, batch = "seventh_ropes")
    public void ropesHaveTwoEnds(GameTestHelper t) {
        ServerLevel yard = yard(t.getLevel().getServer());
        List<String> bad = new ArrayList<>();
        for (String[] rope : new String[][]{{"homefire_basket", "homefire_basket_top"}, {"arm_basket", "crown_basket"}}) for (int i = 0; i < 2; i++) {
            BlockPos at = WorldSystem.find(yard.getServer(), P + rope[i]), to = WorldSystem.find(yard.getServer(), P + rope[1 - i]);
            if (at == null || to == null) { bad.add(rope[i] + " has no place"); continue; }
            String there = BuiltInRegistries.BLOCK.getKey(yard.getBlockState(at).getBlock()).toString();
            if (!there.equals(P + "basket")) bad.add(rope[i] + " is " + there);
            if (!to.equals(SeventhExpeditionExtra.otherEnd(yard, at))) bad.add(rope[i] + " leads to " + SeventhExpeditionExtra.otherEnd(yard, at));
        }
        t.assertTrue(bad.isEmpty(), "" + bad);
        t.succeed();
    }

    /** In the real Yard: three Tryhounds are there, a lost one comes back, a beaten one does not, and none stay behind. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200, batch = "seventh_hounds")
    public void threeHounds(GameTestHelper t) throws ReflectiveOperationException {
        ServerPlayer p = player(t);
        p.setInvulnerable(true);
        ServerLevel yard = yard(p.server);
        BlockPos at = WorldSystem.find(p.server, P + "practice");
        forget(p.server, P + "seven_cups", "talk:" + P + "tib", P + "planted", P + "practiced");
        Facts.set(p.server, P + "hounds", null);
        Quests.start(p, P + "seven_cups");
        Hooks.signal(p, "talk:" + P + "tib");
        for (String s : List.of("planted", "practiced")) Hooks.signal(p, P + s);
        String state = Quests.state(p, P + "seven_cups");
        p.teleportTo(yard, at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        chunks(p, true);
        t.runAfterDelay(200, () -> {
            SeventhExpeditionExtra.second(p);
            List<WkMob> first = hounds(p);
            if (!first.isEmpty()) first.getFirst().discard();
            SeventhExpeditionExtra.second(p);
            int back = hounds(p).size();
            hounds(p).getFirst().discard();
            Hooks.signal(p, "kill:" + P + "tryhound");
            SeventhExpeditionExtra.second(p);
            int two = hounds(p).size();
            t.runAfterDelay(2, () -> Hooks.signal(p, "kill:" + P + "tryhound"));
            t.runAfterDelay(4, () -> Hooks.signal(p, "kill:" + P + "tryhound"));
            t.runAfterDelay(6, () -> {
                String after = Quests.state(p, P + "seven_cups");
                SeventhExpeditionExtra.second(p);
                int left = hounds(p).size();
                chunks(p, false);
                Facts.set(p.server, P + "hounds", null);
                leave(p);
                t.assertTrue(state.equals("step:pack") && after.equals("done"), state + ", then " + after);
                t.assertTrue(first.size() == 3 && back == 3 && two == 2 && left == 0, first.size() + ", one lost: " + back + ", one beaten: " + two + ", afterwards " + left);
                t.succeed();
            });
        });
    }

    private static void forget(net.minecraft.server.MinecraftServer server, String... quests) throws ReflectiveOperationException {
        Class<?> save = Class.forName("dev.worldkeepers.story.Save");
        var of = save.getDeclaredMethod("of", net.minecraft.server.MinecraftServer.class);
        of.setAccessible(true);
        for (String name : List.of("quests", "seen")) {
            var field = save.getDeclaredField(name);
            field.setAccessible(true);
            for (String q : quests) ((java.util.Map<?, ?>) field.get(of.invoke(null, server))).remove(q);
        }
    }

    private static ServerLevel yard(net.minecraft.server.MinecraftServer server) {
        ServerLevel yard = EmptyThroneTests.open(server, "seventh_expedition");
        yard.getChunkSource().setViewDistance(5);
        yard.getChunkSource().setSimulationDistance(5);
        return yard;
    }

    private static List<WkMob> hounds(ServerPlayer p) {
        return new ArrayList<>(p.serverLevel().getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(60), e -> e.isAlive() && e.getTags().contains("wk_yard_hound")));
    }

    private static void pull(ServerPlayer p, BlockPos at) {
        p.gameMode.useItemOn(p, p.serverLevel(), net.minecraft.world.item.ItemStack.EMPTY, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(at.getCenter(), net.minecraft.core.Direction.UP, at, false));
    }
}
