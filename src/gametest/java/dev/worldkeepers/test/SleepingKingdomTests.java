package dev.worldkeepers.test;

import com.google.gson.JsonObject;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.core.Balance;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.story.Quests;
import dev.worldkeepers.world.WorldSystem;
import dev.worldkeepers.worlds.SleepingKingdomExtra;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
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
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class SleepingKingdomTests implements FabricGameTest {
    private static final int M = 8192;

    /** An arena that turns over twice is the arena it was: same blocks in both layers, chest and contents untouched, nothing dropped. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "sk_flip")
    public void arenaTurnsBack(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        // Everything beyond x = M / 2 counts as the dream, and tests lie anywhere.
        BlockPos mid = new BlockPos(200, 40, t.absolutePos(BlockPos.ZERO).getZ()), chest = mid.offset(4, 1, 0);
        for (int x = -9; x <= 9; x++) for (int z = -9; z <= 9; z++) {
            level.setBlock(mid.offset(x, 0, z), Blocks.STONE.defaultBlockState(), 2);
            level.setBlock(mid.offset(M + x, 0, z), Blocks.PINK_WOOL.defaultBlockState(), 2);
            if ((x * 3 + z) % 7 == 0) level.setBlock(mid.offset(x, 2, z), Blocks.OAK_LOG.defaultBlockState(), 2);
        }
        level.setBlock(mid.offset(2, 1, 2), Blocks.TORCH.defaultBlockState(), 2);
        level.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, net.minecraft.core.Direction.EAST), 2);
        ((ChestBlockEntity) level.getBlockEntity(chest)).setItem(0, new ItemStack(Items.DIAMOND, 3));
        Map<BlockPos, BlockState> was = snapshot(level, mid);
        SleepingKingdomExtra.turn(level, mid);
        t.runAfterDelay(25, () -> {
            t.assertTrue(level.getBlockState(mid).is(Blocks.PINK_WOOL) && level.getBlockState(mid.offset(M, 0, 0)).is(Blocks.STONE), "the layers did not change places");
            t.assertTrue(!Facts.get(level.getServer(), "sleeping_kingdom.flip").equals("unknown"), "a restart would forget that the arena is upside down");
            SleepingKingdomExtra.turn(level, null);
        });
        t.runAfterDelay(50, () -> {
            Map<BlockPos, BlockState> is = snapshot(level, mid);
            was.forEach((at, s) -> t.assertTrue(is.get(at) == s, at + " was " + s + " and is " + is.get(at)));
            t.assertTrue(((ChestBlockEntity) level.getBlockEntity(chest)).getItem(0).getCount() == 3, "the chest lost something");
            t.assertTrue(level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(mid).inflate(20)).isEmpty(), "something was dropped");
            t.assertValueEqual(Facts.get(level.getServer(), "sleeping_kingdom.flip"), "unknown", "flip");
            t.succeed();
        });
    }

    /** A boss falls asleep in the middle of the fight and turns the arena over. Its lamps out, or the boss gone: the arena is itself again. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 4000, batch = "sk_doze")
    public void bossDozes(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos mid = new BlockPos(200, 40, t.absolutePos(BlockPos.ZERO).getZ());
        for (int side : new int[]{0, M}) for (int x = -20; x <= 20; x++) for (int z = -20; z <= 20; z++) level.setBlock(mid.offset(side + x, -1, z), (side == 0 ? Blocks.STONE : Blocks.PINK_WOOL).defaultBlockState(), 2);
        ticking(level, mid, true);
        // The mock player counts as a creative one, whom no boss waits for.
        ServerPlayer p = dev.worldkeepers.mob.Dummy.join(level, "Sleeper");
        p.setGameMode(GameType.SURVIVAL);
        p.setInvulnerable(true);
        p.teleportTo(mid.getX() + 4.5, mid.getY(), mid.getZ() + .5);
        level.getChunkSource().move(p);
        WkMob[] boss = new WkMob[1];
        Vec3[] last = new Vec3[1];
        double[] jump = new double[1];
        List<java.util.function.Predicate<WkMob>> riddles = List.copyOf(WkMob.RIDDLES);
        Runnable watch = () -> {
            jump[0] = Math.max(jump[0], boss[0].position().distanceTo(last[0]));
            last[0] = boss[0].position();
        };
        t.startSequence().thenWaitUntil(() -> t.assertTrue(level.isPositionEntityTicking(mid), "still loading the arena"))
                .thenExecute(() -> {
                    boss[0] = MobSystem.spawn(level, "sleeping_kingdom:osbert", mid);
                    boss[0].begin(p);
                }).thenIdle(90).thenExecute(() -> {
                    t.assertTrue(boss[0].tickCount >= 80, "the boss only ticked " + boss[0].tickCount + " times");
                    hit(boss[0], p, .77f);
                    t.assertTrue(boss[0].getHealth() <= boss[0].getMaxHealth() * .8f, "did not reach the sleep threshold");
                }).thenIdle(25).thenExecute(() -> {
                    t.assertTrue(boss[0].state() == WkMob.State.SIT && lamps(level, mid).size() == 3, "it does not fall asleep: " + boss[0].state() + ", health " + boss[0].getHealth() / boss[0].getMaxHealth() + ", age " + boss[0].tickCount + ", lamps " + lamps(level, mid).size());
                    t.assertTrue(level.getBlockState(mid.offset(10, -1, 0)).is(Blocks.PINK_WOOL), "the arena does not turn over");
                    float was = boss[0].getHealth();
                    boss[0].hurt(level.damageSources().playerAttack(p), 500);
                    t.assertTrue(boss[0].getHealth() == was, "a dream can be hurt");
                    lamps(level, mid).forEach(m -> m.hurt(level.damageSources().playerAttack(p), 500));
                }).thenIdle(55).thenExecute(() -> {
                    t.assertTrue(boss[0].isAlive() && boss[0].state() != WkMob.State.SIT && lamps(level, mid).isEmpty(), "it does not wake up: " + boss[0].state());
                    t.assertTrue(level.getBlockState(mid.offset(10, -1, 0)).is(Blocks.STONE), "the arena stays upside down after the lamps");
                    hit(boss[0], p, .6f);
                }).thenIdle(60).thenExecute(() -> {
                    // Now blows do not count and nobody is hurt. First as if he were an ordinary boss: that looks like hanging, and he is carried back to the middle.
                    t.assertTrue(boss[0].phase() == 1, "not in his second phase: " + boss[0].phase());
                    p.setInvulnerable(false);
                    p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 9999, 4));
                    p.teleportTo(mid.getX() + 14.5, mid.getY(), mid.getZ() + .5);
                    WkMob.RIDDLES.clear();
                    boss[0].teleportTo(mid.getX() + 12.5, mid.getY(), mid.getZ() + .5);
                    last[0] = boss[0].position();
                }).thenExecuteFor(1000, watch).thenExecute(() -> {
                    WkMob.RIDDLES.addAll(riddles);
                    t.assertTrue(jump[0] > 5, "the test sees nothing: " + jump[0] + ", " + boss[0].state() + " in phase " + boss[0].phase());
                    boss[0].teleportTo(mid.getX() + 12.5, mid.getY(), mid.getZ() + .5);
                    last[0] = boss[0].position();
                    jump[0] = 0;
                }).thenExecuteFor(1000, watch).thenExecute(() -> {
                    t.assertTrue(boss[0].phase() == 1 && jump[0] < 5, "he was carried off, " + jump[0] + " blocks, phase " + boss[0].phase());
                    p.setInvulnerable(true);
                    SleepingKingdomExtra.doze(boss[0]);
                }).thenIdle(30).thenExecute(() -> {
                    t.assertTrue(boss[0].state() == WkMob.State.SIT && level.getBlockState(mid.offset(10, -1, 0)).is(Blocks.PINK_WOOL), "no second dream");
                    boss[0].discard();
                }).thenIdle(45).thenExecute(() -> {
                    t.assertTrue(level.getBlockState(mid.offset(10, -1, 0)).is(Blocks.STONE) && lamps(level, mid).isEmpty(), "the boss is gone and the arena stays upside down");
                    t.assertValueEqual(Facts.get(level.getServer(), "sleeping_kingdom.flip"), "unknown", "flip");
                    p.server.getPlayerList().remove(p);
                    ticking(level, mid, false);
                }).thenSucceed();
    }

    /** This far from the tests chunks are loaded, but nothing in them moves by itself. */
    private static void ticking(ServerLevel level, BlockPos mid, boolean on) {
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) level.setChunkForced((mid.getX() >> 4) + x, (mid.getZ() >> 4) + z, on);
    }

    private static void hit(WkMob boss, ServerPlayer p, float to) {
        float damage = (float) Balance.weapon(Balance.tier(boss.def().act));
        for (int i = 0; i < 300 && boss.getHealth() > boss.getMaxHealth() * to; i++) {
            boss.invulnerableTime = 0;
            boss.hurt(p.damageSources().playerAttack(p), damage);
        }
    }

    private static List<WkMob> lamps(ServerLevel level, BlockPos mid) {
        return level.getEntitiesOfClass(WkMob.class, new AABB(mid).inflate(20), m -> m.isAlive() && m.contentId().equals("sleeping_kingdom:night_light"));
    }

    private static Map<BlockPos, BlockState> snapshot(ServerLevel level, BlockPos mid) {
        Map<BlockPos, BlockState> all = new HashMap<>();
        for (int side : new int[]{0, M}) for (BlockPos at : BlockPos.betweenClosed(mid.offset(side - 16, -2, -16), mid.offset(side + 16, 14, 16))) all.put(at.immutable(), level.getBlockState(at));
        return all;
    }

    /** The King's belly goes up and comes down again, and does not grow from night to night. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100, batch = "sk_breath")
    public void breathesOut(GameTestHelper t) {
        ServerLevel level = t.getLevel();
        BlockPos mid = t.absolutePos(new BlockPos(3, 60, 3));
        Block breath = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("sleeping_kingdom", "breath_quilt"));
        for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) level.setBlock(mid.offset(x, -1, z), Blocks.WHITE_WOOL.defaultBlockState(), 2);
        // Left over from a game that was closed while he held his breath.
        level.setBlock(mid.offset(1, 0, 1), breath.defaultBlockState(), 2);
        int most = 0;
        for (long now = 0; now < 180; now++) {
            SleepingKingdomExtra.breathe(level, mid, now);
            int n = count(level, mid, breath);
            most = Math.max(most, n);
            if (now % 90 == 80) t.assertTrue(n == 0, n + " blocks of breath left over");
        }
        t.assertTrue(most > 400, "he hardly breathes: " + most);
        t.succeed();
    }

    private static int count(ServerLevel level, BlockPos mid, Block what) {
        int n = 0;
        for (BlockPos at : BlockPos.betweenClosed(mid.offset(-13, -3, -13), mid.offset(13, 8, 13))) if (level.getBlockState(at).is(what)) n++;
        return n;
    }

    // --- somebody who knows nothing plays this world ---

    private static final String NS = "sleeping_kingdom";

    /** A survival player in the real world, wide awake, with an iron sword in hand. */
    private static ServerPlayer visitor(ServerLevel level, String name) {
        ServerPlayer p = dev.worldkeepers.mob.Dummy.join(level, name);
        p.setInvulnerable(true);
        home(level, p);
        p.getInventory().setItem(p.getInventory().selected, new ItemStack(Items.IRON_SWORD));
        return p;
    }

    private static void home(ServerLevel level, ServerPlayer p) {
        BlockPos at = WorldSystem.site(level.getServer(), NS + ":nightgate").center().above(1);
        p.teleportTo(level, at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        level.getChunkSource().move(p);
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(NS, id));
    }

    private static boolean asleep(ServerPlayer p) {
        return Keeper.of(p).sub("eider").getBoolean("asleep");
    }

    private static InteractionResult use(ServerPlayer p, BlockPos at) {
        return UseBlockCallback.EVENT.invoker().interact(p, p.level(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> quests(ServerPlayer p) throws ReflectiveOperationException {
        var of = Class.forName("dev.worldkeepers.story.Save").getDeclaredMethod("of", net.minecraft.server.MinecraftServer.class);
        of.setAccessible(true);
        Object save = of.invoke(null, p.server);
        var field = save.getClass().getDeclaredField("quests");
        field.setAccessible(true);
        return (Map<String, Object>) field.get(save);
    }

    private static String pin(String quest, String step) {
        for (JsonObject s : Content.objects(Content.get("quests", NS + ":" + quest), "steps")) if (Content.str(s, "id", "").equals(step)) return Content.str(s, "pin", "");
        return "";
    }

    /** The real world, opened once for all three, because one that is put away half loaded hangs whoever opens the next. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 5000, batch = "sk_world")
    public void aStrangerFindsTheWay(GameTestHelper t) throws ReflectiveOperationException {
        ServerLevel level = EmptyThroneTests.open(t.getLevel().getServer(), NS);
        ServerPlayer p = visitor(level, "Stranger");
        var quests = quests(p);
        var before = new HashMap<>(quests);
        String old = Facts.get(p.server, NS + ":cuthbert");
        bedsFloat(t, level, p);
        var story = t.startSequence();
        theStoryLeadsOn(t, story, level, p, quests);
        theBridge(t, story, level, p, quests);
        story.thenExecute(() -> {
            quests.clear();
            quests.putAll(before);
            Facts.set(p.server, NS + ":cuthbert", old.equals("unknown") ? null : old);
        });
        everythingAnswersAnyHand(t, story, level, p);
        story.thenExecute(() -> p.server.getPlayerList().remove(p)).thenIdle(100).thenExecute(() -> EmptyThroneTests.close(level)).thenSucceed();
    }

    /** Sneaking with a sword everything answers, only a block in hand is for building. The tea room comes after a boss fight, not into it, and a blow is an answer there. */
    private static void everythingAnswersAnyHand(GameTestHelper t, net.minecraft.gametest.framework.GameTestSequence story, ServerLevel level, ServerPlayer p) {
        BlockPos at = new BlockPos(600, 200, 600);
        WkMob[] boss = new WkMob[1];
        BlockPos[] thing = new BlockPos[2];
        story.thenExecute(() -> {
            level.getChunkAt(at);
            home(level, p);
            level.setBlock(at, block("complaints_box").defaultBlockState(), 2);
            level.setBlock(at.above(3), Blocks.BLUE_BED.defaultBlockState(), 2);
            for (String b : List.of("wrong_clock", "wrong_vase", "wrong_portrait", "mantel_clock", "china_vase", "portrait", "gate_leaf", "bed_knob")) t.assertTrue(CombatSystem.ANSWERS.contains(NS + ":" + b), "a weapon goes through " + b);
            p.setShiftKeyDown(true);
            t.assertTrue(use(p, at) == InteractionResult.SUCCESS, "a block of this world does not answer a sneaking player with a sword");
            ItemStack sword = p.getMainHandItem();
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE));
            t.assertTrue(use(p, at) == InteractionResult.PASS && use(p, at.above(3)) == InteractionResult.PASS, "nobody can build against it");
            p.setItemInHand(InteractionHand.MAIN_HAND, sword);
        }).thenIdle(20).thenExecute(() -> t.assertTrue(use(p, at.above(3)) == InteractionResult.SUCCESS, "a bed does not answer a sneaking player with a sword"))
                .thenWaitUntil(() -> t.assertTrue(asleep(p), "not asleep"))
                .thenExecute(() -> {
                    p.setShiftKeyDown(false);
                    boss[0] = MobSystem.spawn(level, NS + ":under_bed_nine", p.blockPosition().offset(3, 0, 0));
                    boss[0].begin(p);
                    thing[1] = p.blockPosition();
                    Hooks.gauge(p, 100);
                }).thenIdle(60).thenExecute(() -> {
                    t.assertTrue(asleep(p) && p.blockPosition().closerThan(thing[1], 16), "called away in the middle of a fight: asleep " + asleep(p) + ", at " + p.blockPosition() + " from " + thing[1] + ", boss " + boss[0].state());
                    boss[0].discard();
                }).thenWaitUntil(() -> {
                    for (BlockPos q : BlockPos.betweenClosed(p.blockPosition().offset(-9, -3, -9), p.blockPosition().offset(9, 5, 9))) if (BuiltInRegistries.BLOCK.getKey(level.getBlockState(q).getBlock()).getPath().startsWith("wrong_")) thing[0] = q.immutable();
                    t.assertTrue(thing[0] != null, "no tea room");
                }).thenExecute(() -> {
                    BlockState was = level.getBlockState(thing[0]);
                    t.assertTrue(AttackBlockCallback.EVENT.invoker().interact(p, level, InteractionHand.MAIN_HAND, thing[0], Direction.UP) != InteractionResult.PASS, "the wrong thing can be smashed");
                    t.assertTrue(!asleep(p) && level.getBlockState(thing[0]) == was, "a blow at the wrong thing is no answer");
                });
    }

    /** The table takes the minnow out of the bag. The light goes on to whoever still sleeps and to a door that is open, and somebody on the wrong side is told so. */
    private static void theStoryLeadsOn(GameTestHelper t, net.minecraft.gametest.framework.GameTestSequence story, ServerLevel level, ServerPlayer p, Map<String, Object> quests) {
        var s = level.getServer();
        String minnow = NS + ":the_minnow", up = NS + ":cuthbert";
        story.thenExecute(() -> {
            for (String to : List.of("millers_pillow", "enoch_bed", "maud_bed", "winifred_bed", "ambrose_bed", "way_water", "way_cellar", "way_back", "gunboat", "kitchen_1", "kitchen_5", "under_bed_nine", "guests_spot", "footbridge", "belfry_top", "cupboard", "shut_gate_leaf", "queens_lamp", "hall", "pantry", "stairs_below", "stairs_above", "knob_1", "knob_4", "peg_1", "peg_4", "snore_6", "tray_end"))
                t.assertTrue(WorldSystem.locate(s, NS + ":" + to) != null, "no light can point at " + to);
            for (JsonObject q : Content.objects(Content.file(NS), "quests")) for (JsonObject step : Content.objects(q, "steps")) {
                String at = Content.str(step, "pin", "");
                t.assertTrue(at.isEmpty() || MobSystem.home(s, at) != null || WorldSystem.locate(s, at) != null || Content.get("npcs", at) != null, Content.str(q, "id", "") + " points at nothing: " + at);
            }
            quests.remove(minnow);
            Quests.start(p, minnow);
            t.assertTrue(Quests.state(p, minnow).equals("step:pillow"), "the minnow is at " + Quests.state(p, minnow));
            BlockPos table = WorldSystem.find(s, NS + ":millers_pillow").offset(2, 0, 0);
            Hooks.Use bedside = Hooks.USES.get(NS + ":bedside");
            bedside.use(p, level, table, p.getMainHandItem());
            t.assertTrue(Quests.state(p, minnow).equals("step:pillow"), "a sword counts as a minnow");
            p.getInventory().add(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(NS, "minnow_jar"))));
            bedside.use(p, level, table, p.getMainHandItem());
        }).thenWaitUntil(() -> t.assertTrue(Quests.state(p, minnow).equals("step:commodore"), "with a sword in hand and the minnow in the bag: " + Quests.state(p, minnow)))
                .thenExecute(() -> Facts.set(s, up, null)).thenWaitUntil(() -> t.assertTrue(pin("whom_to_wake", "wake").endsWith(":millers_pillow"), "the light does not begin at the miller"))
                .thenExecute(() -> Facts.set(s, up, "awake")).thenWaitUntil(() -> t.assertTrue(pin("whom_to_wake", "wake").endsWith(":enoch_bed") && pin("kings_house", "inside").endsWith(":way_water"), "the light stays at " + pin("whom_to_wake", "wake") + " and " + pin("kings_house", "inside")))
                .thenExecute(() -> {
                    quests.clear();
                    Quests.start(p, NS + ":bed_forty_one");
                    Keeper.of(p).tag().remove("tracked");
                }).thenWaitUntil(() -> t.assertTrue(MobSystem.home(s, NS + ":mabel") != null, "Mabel is not there yet"))
                .thenExecute(() -> {
                    BlockPos mabel = MobSystem.home(s, NS + ":mabel").pos();
                    p.teleportTo(level, mabel.getX() + 1.5, mabel.getY(), mabel.getZ() + .5, 0, 0);
                    t.assertTrue(SleepingKingdomExtra.wrongSide(p) == null, "sent away from Mabel");
                    p.teleportTo(level, mabel.getX() + M + 1.5, mabel.getY(), mabel.getZ() + .5, 0, 0);
                    t.assertTrue(SleepingKingdomExtra.wrongSide(p) != null, "nobody says that Mabel is on the other side");
                });
    }

    private static String says(ServerPlayer p, String step) {
        return Hooks.STEPS.get(NS + ":" + step).apply(p);
    }

    private static void lantern(ServerPlayer p) {
        Hooks.USES.get(NS + ":lantern").use(p, p.serverLevel(), null, ItemStack.EMPTY);
    }

    /** The first quest as the text tells it, by somebody who has played with the lantern before: no step passes by itself, and each says which side it is about. Then a boss far from the body. */
    private static void theBridge(GameTestHelper t, net.minecraft.gametest.framework.GameTestSequence story, ServerLevel level, ServerPlayer p, Map<String, Object> quests) {
        String quest = NS + ":bed_forty_one";
        java.util.function.Consumer<String> at = step -> t.assertTrue(Quests.state(p, quest).equals("step:" + step), "should be at " + step + ": " + Quests.state(p, quest));
        List<WkMob> guests = new java.util.ArrayList<>();
        WkMob[] boss = new WkMob[1];
        story.thenIdle(20).thenExecute(() -> {
            quests.clear();
            home(level, p);
            Hooks.signal(p, NS + ":awake");
            Hooks.signal(p, NS + ":asleep");
            Quests.start(p, quest);
            Hooks.signal(p, NS + ":met_mabel");
            at.accept("cross");
            t.assertTrue(says(p, "bed_forty_one cross").contains("fall asleep"), "nobody says that the bridge is dreamed: " + says(p, "bed_forty_one cross"));
            lantern(p);
        }).thenWaitUntil(() -> t.assertTrue(asleep(p), "not asleep")).thenExecute(() -> {
            t.assertTrue(says(p, "bed_forty_one cross").isEmpty() && says(p, "bed_forty_one report").contains("wake up"), "wrong side in the words");
            BlockPos far = WorldSystem.find(p.server, NS + ":far_side");
            p.teleportTo(level, far.getX() + M + .5, far.getY(), far.getZ() + .5, 0, 0);
        }).thenWaitUntil(() -> at.accept("wake")).thenIdle(25).thenExecute(() -> {
            at.accept("wake");
            lantern(p);
        }).thenWaitUntil(() -> at.accept("guests")).thenIdle(25).thenExecute(() -> lantern(p)).thenWaitUntil(() -> t.assertTrue(asleep(p), "not asleep again")).thenIdle(25).thenExecute(() -> {
            for (int i = 0; i < 3; i++) guests.add(MobSystem.spawn(level, NS + ":guest", p.blockPosition()));
            guests.forEach(g -> net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.invoker().interact(p, level, InteractionHand.MAIN_HAND, g, new net.minecraft.world.phys.EntityHitResult(g)));
        }).thenWaitUntil(() -> at.accept("nods")).thenExecute(() -> {
            BlockPos bridge = WorldSystem.find(p.server, NS + ":footbridge").offset(M, 0, 0), plank = null;
            for (BlockPos q : BlockPos.betweenClosed(bridge.offset(-9, -2, -9), bridge.offset(9, 1, 9))) if (level.getBlockState(q).is(block("hearsay"))) plank = q.immutable();
            t.assertTrue(plank != null, "no golden planks");
            p.teleportTo(level, bridge.getX() + .5, bridge.getY(), bridge.getZ() + .5, 0, 0);
            guests.forEach(g -> g.teleportTo(bridge.getX() + .5, bridge.getY(), bridge.getZ() + .5));
            Hooks.USES.get(NS + ":hearsay").use(p, level, plank, ItemStack.EMPTY);
        }).thenWaitUntil(() -> at.accept("report")).thenExecute(() -> {
            guests.forEach(net.minecraft.world.entity.Entity::discard);
            t.assertTrue(asleep(p) && says(p, "bed_forty_one report").contains("wake up"), "nobody says to wake up first");
            p.teleportTo(level, p.getX() + 45, 200, p.getZ(), 0, 0);
            BlockPos floor = p.blockPosition().below();
            for (int side : new int[]{0, -M}) for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) level.setBlock(floor.offset(side + x, 0, z), Blocks.STONE.defaultBlockState(), 2);
            level.getChunkSource().move(p);
        }).thenIdle(20).thenExecute(() -> {
            boss[0] = MobSystem.spawn(level, NS + ":knocker_up", p.blockPosition().offset(5, 0, 0));
            boss[0].begin(p);
            // Nobody hunts an invulnerable player, but a wounded boss is in a fight.
            boss[0].setHealth(boss[0].getMaxHealth() * .9f);
        }).thenWaitUntil(() -> {
            var s = Keeper.of(p).sub("eider");
            t.assertTrue(Math.abs(s.getDouble("x") + M - p.getX()) < 12 && Math.abs(s.getDouble("y") - p.getY()) < 6, "the body stays behind at " + s.getDouble("x") + " " + s.getDouble("y") + ", the fight is at " + p.position());
        }).thenIdle(90).thenExecute(() -> boss[0].setHealth(boss[0].getMaxHealth() * .6f)).thenWaitUntil(() -> t.assertTrue(says(p, "not_yet knocker").contains("wake up") && pin("not_yet", "knocker").endsWith(":cupboard"), "he has grown and nobody says what to do: " + says(p, "not_yet knocker") + " " + pin("not_yet", "knocker")))
                .thenExecute(() -> Hooks.USES.get(NS + ":cupboard").use(p, level, p.blockPosition().offset(-M, 0, 0), ItemStack.EMPTY))
                .thenWaitUntil(() -> t.assertTrue(says(p, "not_yet knocker").contains("small") && pin("not_yet", "knocker").endsWith(":belfry_top"), "he is small and nobody says so: " + says(p, "not_yet knocker")))
                .thenExecute(() -> boss[0].discard()).thenIdle(25).thenExecute(() -> {
                    if (asleep(p)) lantern(p);
                }).thenWaitUntil(() -> t.assertTrue(!asleep(p), "still asleep")).thenIdle(25);
    }

    /** A bed on castors reaches the bank, also when the river has the field. */
    private static void bedsFloat(GameTestHelper t, ServerLevel level, ServerPlayer p) {
        BlockPos up = WorldSystem.find(p.server, NS + ":uphill"), field = WorldSystem.find(p.server, NS + ":low_field"), bed = null;
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) level.getChunkAt(field.offset(x * 16, 0, z * 16));
        for (BlockPos q : BlockPos.betweenClosed(field.offset(-14, -2, -14), field.offset(14, 3, 14))) if (level.getBlockState(q).is(block("low_bed_head"))) {
            // One is enough, and the others would only be taken for it.
            if (bed != null) level.setBlock(bed, Blocks.AIR.defaultBlockState(), 2);
            bed = q.immutable();
        }
        t.assertTrue(bed != null, "no bed on castors in the low field");
        for (BlockPos q : BlockPos.betweenClosed(bed.offset(-6, -1, -6), bed.offset(6, -1, 6))) level.setBlock(q, Blocks.WATER.defaultBlockState(), 2);
        for (int i = 0; i < 24 && bed != null; i++) {
            Hooks.USES.get(NS + ":low_bed").use(p, level, bed, ItemStack.EMPTY);
            BlockPos next = null;
            for (BlockPos q : BlockPos.betweenClosed(bed.offset(-3, -3, -3), bed.offset(3, 4, 3))) if (level.getBlockState(q).is(block("low_bed_head"))) next = q.immutable();
            bed = next;
        }
        boolean there = false;
        for (BlockPos q : BlockPos.betweenClosed(up.offset(-9, -2, -9), up.offset(9, 3, 9))) there |= level.getBlockState(q).is(block("sleeper_a_head"));
        t.assertTrue(bed == null && there, "the bed is stuck at " + bed + ", the bank is at " + up);
    }

    /** Talk: an offer never stands before the word an open step waits for, and whoever has no pole hears where to get one. Fights: nothing here takes a player's sight. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100, batch = "sk_words")
    public void nobodyIsLeftInTheDark(GameTestHelper t) {
        Set<String> beds = new HashSet<>();
        for (JsonObject npc : Content.objects(Content.file(NS), "npcs")) {
            String offer = null;
            for (JsonObject node : Content.objects(npc, "talk")) {
                if (!Content.str(node, "name", "").isEmpty()) continue;
                String when = Content.obj(node, "when").toString();
                t.assertTrue(offer == null || !when.contains("\"step:"), Content.str(npc, "id", "") + ": " + offer + " hides " + when);
                if (when.contains(":\"new\"")) offer = when;
                if (when.contains("whom_to_wake") && !when.contains("knockers_pole") && node.toString().contains("Elias")) beds.add(Content.str(npc, "id", ""));
            }
            if (Content.str(npc, "id", "").equals(NS + ":elias")) t.assertTrue(npc.toString().contains("give:" + NS + ":knockers_pole*1"), "Elias has no second pole");
        }
        t.assertTrue(beds.stream().filter(b -> b.endsWith("_bed")).count() == 5, "only these say where the pole is: " + beds);
        for (JsonObject mob : Content.objects(Content.file(NS), "mobs")) t.assertTrue(!Content.str(mob, "kind", "mob").endsWith("boss") || !Content.str(mob, "tip", "").isEmpty(), Content.str(mob, "id", "") + " says nothing about its trick");
        for (JsonObject mob : Content.objects(Content.file(NS), "mobs")) t.assertTrue(!mob.toString().matches(".*\"(blindness|darkness).*"), Content.str(mob, "id", "") + " takes the sight");
        String packed = Content.list(Content.get("quests", NS + ":bed_forty_one"), "reward").toString();
        for (String one : List.of("wink*2", "nod", "dreamweave*8", "say:")) t.assertTrue(packed.contains(one), "before the first boss nobody can forge a weapon, no " + one + " in " + packed);
        ServerPlayer p = dev.worldkeepers.mob.Dummy.join(t.getLevel(), "Sight");
        BlockPos at = t.absolutePos(new BlockPos(2, 2, 2));
        WkMob yawn = MobSystem.spawn(t.getLevel(), NS + ":yawn", at.offset(0, 0, 3));
        p.teleportTo(t.getLevel(), at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, yawn.getEyePosition());
        Hooks.ATTACKS.get(NS + ":yawn").tick(yawn, p, new JsonObject(), 0);
        boolean caught = p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), blind = p.hasEffect(MobEffects.BLINDNESS) || p.hasEffect(MobEffects.DARKNESS);
        yawn.discard();
        p.server.getPlayerList().remove(p);
        t.assertTrue(caught && !blind, "the yawn: caught " + caught + ", blind " + blind);
        t.succeed();
    }
}
