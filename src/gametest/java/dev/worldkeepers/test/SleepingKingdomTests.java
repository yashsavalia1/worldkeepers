package dev.worldkeepers.test;

import dev.worldkeepers.core.Balance;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.worlds.SleepingKingdomExtra;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
}
