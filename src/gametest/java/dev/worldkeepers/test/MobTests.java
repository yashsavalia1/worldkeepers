package dev.worldkeepers.test;

import com.mojang.authlib.GameProfile;
import dev.worldkeepers.boss.Bosses;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.mob.Dummy;
import dev.worldkeepers.mob.MobDef;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.Trials;
import dev.worldkeepers.mob.WkMob;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Predicate;

/** Runs over whatever creatures the content has. A check without a fitting creature passes. */
public final class MobTests implements FabricGameTest {
    /** A survival player who can take a beating. */
    private static ServerPlayer player(GameTestHelper t, BlockPos at) {
        ServerPlayer p = Dummy.join(t.getLevel(), "keeper" + t.getLevel().random.nextInt(10000));
        Vec3 v = Vec3.atBottomCenterOf(t.absolutePos(at));
        p.teleportTo(v.x, v.y, v.z);
        return p;
    }

    private static MobDef first(Predicate<MobDef> test) {
        return MobDef.ALL.values().stream().filter(d -> d.boss() && test.test(d)).findFirst().orElseThrow();
    }

    private static void hit(WkMob m, ServerPlayer p, double real) {
        m.invulnerableTime = 0;
        m.hurt(m.damageSources().source(net.minecraft.world.damagesource.DamageTypes.GENERIC, p), (float) real);
    }

    private static void leave(ServerPlayer p) {
        p.server.getPlayerList().remove(p);
    }

    /** Thirty at a time, each with up to three of its attacks. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 4000, batch = "creatures")
    public void everyCreatureFights(GameTestHelper t) {
        final int group = 30, time = 100;
        List<MobDef> all = MobDef.ALL.values().stream().toList();
        ServerPlayer p = player(t, new BlockPos(4, 1, 4));
        Vec3 home = p.position();
        float[] lost = {0};
        WkMob.BROKEN.clear();
        for (int i = 0; i < all.size(); i++) {
            MobDef d = all.get(i);
            int slot = i % group;
            long start = 1 + (long) (i / group) * time;
            t.runAfterDelay(start, () -> {
                if (slot == 0) {
                    lost[0] += p.getMaxHealth() - p.getHealth();
                    clear(p);
                    p.setHealth(p.getMaxHealth());
                    p.teleportTo(home.x, home.y, home.z);
                }
                WkMob m = MobSystem.spawn(t.getLevel(), d.id, t.absolutePos(new BlockPos(slot % 6 * 3 - 4, 1, slot / 6 * 3 - 2)));
                t.assertTrue(m != null && m.contentId().equals(d.id), d.id + " did not spawn");
                m.setTarget(p);
                if (d.boss()) m.begin(p);
                for (int a = 0; a < 3; a++) {
                    int attack = a;
                    t.runAfterDelay(2 + a * 32L, () -> {
                        if (m.isAlive()) m.perform(attack, p);
                    });
                }
            });
        }
        t.runAfterDelay((all.size() / group + 1L) * time + 5, () -> {
            lost[0] += p.getMaxHealth() - p.getHealth();
            clear(p);
            leave(p);
            t.assertTrue(WkMob.BROKEN.isEmpty(), "exceptions, see the log: " + WkMob.BROKEN);
            t.assertTrue(lost[0] > 0, "nobody ever hit the player");
            t.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "difficulty")
    public void difficultyCountsAtOnce(GameTestHelper t) {
        ServerPlayer p = player(t, new BlockPos(3, 1, 3));
        // Newcomers cannot be hurt for three seconds.
        t.runAfterDelay(65, () -> {
            Trials.difficulty(t, p);
            Trials.finisher(t, p);
            clear(p);
            leave(p);
            t.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "thief")
    public void thievesLeave(GameTestHelper t) {
        ServerPlayer p = player(t, new BlockPos(5, 1, 5));
        Trials.thief(t, () -> {
            clear(p);
            leave(p);
            t.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 2000, batch = "elites")
    public void elitesFightAndPay(GameTestHelper t) {
        ServerPlayer p = player(t, new BlockPos(5, 1, 5));
        Trials.elites(t, p, () -> {
            clear(p);
            leave(p);
            t.succeed();
        });
    }

    /** The test server's view and simulation distance are 0: only the chunk of a player ticks, a boss in the next one stands still. It also ticks faster than ground grows. */
    private static void ready(GameTestHelper t, ServerPlayer p, Runnable act) {
        var chunks = t.getLevel().getChunkSource();
        chunks.setViewDistance(5);
        chunks.setSimulationDistance(5);
        t.onEachTick(() -> {
            if (!p.isRemoved() && !p.hasDisconnected()) chunks.move(p);
        });
        t.startSequence().thenWaitUntil(() -> {
            LockSupport.parkNanos(10_000_000);
            t.assertTrue(BlockPos.betweenClosedStream(p.blockPosition().offset(-24, 0, -24), p.blockPosition().offset(24, 0, 24)).allMatch(t.getLevel()::isPositionEntityTicking), "still loading");
        }).thenExecute(act);
    }

    private static void settled(GameTestHelper t, ServerPlayer p) {
        clear(p);
        leave(p);
        var chunks = t.getLevel().getChunkSource();
        chunks.setViewDistance(p.server.getPlayerList().getViewDistance());
        chunks.setSimulationDistance(p.server.getPlayerList().getSimulationDistance());
        t.succeed();
    }

    private static void clear(ServerPlayer p) {
        p.stopRiding();
        p.serverLevel().getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(80)).forEach(Entity::discard);
        MobDef.ALL.keySet().forEach(id -> {
            if (MobDef.of(id).kind.equals("npc")) MobSystem.remove(p.server, id);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400, batch = "boss")
    public void bossPhasesAndReward(GameTestHelper t) {
        MobDef d = first(x -> x.phases.size() > 1 && Content.str(x.json, "pair", "").isEmpty() && !x.has("reforms") && !x.has("front_armour"));
        ServerPlayer p = player(t, new BlockPos(22, 1, 2));
        WkMob m = MobSystem.spawn(t.getLevel(), d.id, t.absolutePos(new BlockPos(2, 1, 2)));
        t.runAfterDelay(12, () -> {
            t.assertTrue(m.state() == WkMob.State.SLEEP, d.id + " does not wait, it is " + m.state());
            Vec3 near = Vec3.atBottomCenterOf(t.absolutePos(new BlockPos(6, 1, 6)));
            p.teleportTo(near.x, near.y, near.z);
            hit(m, p, d.health * .5);
            t.assertTrue(m.getHealth() == m.getMaxHealth(), "a sleeping boss lost health");
            t.assertTrue(m.state() == WkMob.State.NORMAL, "the first blow did not wake it");
        });
        t.runAfterDelay(90, () -> {
            float before = m.getHealth() / m.getMaxHealth();
            hit(m, p, m.whole() * .1);
            float lost = before - m.getHealth() / m.getMaxHealth();
            t.assertTrue(Math.abs(lost - .1) < .02, "10% of " + m.whole() + " took " + lost);
            hit(m, p, d.health * 5);
            t.assertTrue(m.isAlive() && m.phase() == 0, "one hit skipped a phase");
        });
        for (int i = 1; i <= 5; i++) t.runAfterDelay(90 + i * 55L, () -> {
            if (m.isAlive()) {
                t.assertTrue(m.phase() > 0, "no second phase");
                hit(m, p, d.health * 5);
            }
        });
        t.runAfterDelay(380, () -> {
            t.assertTrue(!m.isAlive(), d.id + " still lives in phase " + m.phase());
            t.assertTrue(Keeper.of(p).sub("bosses").getInt(d.id) == 1, "win not counted");
            leave(p);
            t.succeed();
        });
    }

    /** A save during the death of a boss must not bring it back, and hoppers leave the show items alone. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100, batch = "bar")
    public void aDyingBossStaysDead(GameTestHelper t) {
        MobDef d = first(x -> Content.str(x.json, "pair", "").isEmpty());
        WkMob m = MobSystem.spawn(t.getLevel(), d.id, t.absolutePos(new BlockPos(2, 1, 2)));
        m.setHealth(0);
        var tag = m.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        m.load(tag);
        t.assertTrue(m.getHealth() == 0, d.id + " came back with " + m.getHealth());
        m.discard();
        var show = new net.minecraft.world.entity.item.ItemEntity(t.getLevel(), 0, 0, 0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK));
        show.addTag("wk_show");
        var into = new net.minecraft.world.SimpleContainer(1);
        net.minecraft.world.level.block.entity.HopperBlockEntity.addItem(into, show);
        t.assertTrue(into.isEmpty(), "a hopper took a show item");
        t.succeed();
    }

    /** An unloading chunk takes its creatures away without calling remove(). */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "bar")
    public void barLeavesWithTheBoss(GameTestHelper t) {
        MobDef d = first(x -> Content.str(x.json, "pair", "").isEmpty());
        ServerPlayer p = player(t, new BlockPos(6, 1, 6));
        WkMob m = MobSystem.spawn(t.getLevel(), d.id, t.absolutePos(new BlockPos(2, 1, 2)));
        t.runAfterDelay(2, () -> m.begin(p));
        t.runAfterDelay(20, () -> {
            t.assertTrue(Trials.watches(p, m), "no bar during the fight");
            m.setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK);
        });
        t.runAfterDelay(45, () -> {
            boolean stuck = Trials.watches(p, m);
            leave(p);
            t.assertTrue(!stuck, "the bar of an unloaded boss stays");
            t.succeed();
        });
    }

    /** Three on one back: nobody inside anybody else, and the first one in the middle. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 60, batch = "seats")
    public void everybodyHasASeat(GameTestHelper t) {
        String beast = MobDef.ALL.values().stream().filter(d -> d.kind.equals("mob") && d.width > 1.8f && d.move.equals("walk")).findFirst().orElseThrow().id;
        WkMob m = MobSystem.spawn(t.getLevel(), beast, t.absolutePos(new BlockPos(2, 1, 2)));
        m.setNoAi(true);
        m.seat(new Vec3(0, 2, 0));
        List<ServerPlayer> all = new ArrayList<>();
        for (int i = 0; i < 3; i++) all.add(player(t, new BlockPos(6, 1, 6)));
        all.forEach(p -> p.startRiding(m, true));
        t.runAfterDelay(10, () -> {
            for (ServerPlayer a : all) for (ServerPlayer b : all) t.assertTrue(a == b || a.position().distanceTo(b.position()) > .9, "two on one seat, " + a.position().distanceTo(b.position()) + " apart");
            t.assertTrue(all.getFirst().position().subtract(m.position()).horizontalDistance() < .1, "the first one does not sit in the middle");
            all.forEach(p -> p.stopRiding());
            m.discard();
            all.forEach(p -> leave(p));
            t.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400, batch = "pair")
    public void pairSharesOneWin(GameTestHelper t) {
        MobDef d = first(x -> !Content.str(x.json, "pair", "").isEmpty() && Bosses.by(x.id) != null);
        ServerPlayer p = player(t, new BlockPos(6, 1, 6));
        String other = Content.str(d.json, "pair", "");
        WkMob a = MobSystem.spawn(t.getLevel(), d.id, t.absolutePos(new BlockPos(2, 1, 2)));
        t.runAfterDelay(2, () -> a.begin(p));
        t.runAfterDelay(60, () -> a.finish(p));
        t.runAfterDelay(65, () -> {
            t.assertTrue(!a.isAlive(), "the first one stands");
            t.assertTrue(Keeper.of(p).sub("bosses").isEmpty(), "half a win counted");
        });
        t.runAfterDelay(150, () -> {
            WkMob b = MobSystem.find(t.getLevel(), other);
            t.assertTrue(b != null && !b.resting(), "the other one does not go on");
            b.finish(p);
            var wins = Keeper.of(p).sub("bosses");
            t.assertTrue(wins.getInt(d.id) == 1 && wins.getInt(other) == 1, "both wins expected, got " + wins);
            for (var s : Bosses.by(d.id).drops()) t.assertTrue(p.getInventory().countItem(s.getItem()) == s.getCount(), "not paid once: " + s + ", has " + p.getInventory().countItem(s.getItem()) + " beside " + p.getInventory().items.stream().filter(i -> !i.isEmpty()).toList());
            leave(p);
            t.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100, batch = "people")
    public void peopleComeBack(GameTestHelper t) {
        MobDef d = MobDef.ALL.values().stream().filter(x -> x.kind.equals("npc")).findFirst().orElseThrow();
        ServerPlayer p = player(t, new BlockPos(6, 1, 6));
        MobSystem.place(t.getLevel(), d.id, t.absolutePos(new BlockPos(2, 1, 2)));
        WkMob m = MobSystem.find(t.getLevel(), d.id);
        t.assertTrue(m != null, "nobody there");
        m.hurt(m.damageSources().playerAttack(p), 1000);
        t.assertTrue(m.isAlive(), "a person was hurt");
        m.remove(Entity.RemovalReason.DISCARDED);
        t.runAfterDelay(40, () -> {
            t.assertTrue(MobSystem.find(t.getLevel(), d.id) != null, "nobody came back");
            MobSystem.remove(p.server, d.id);
        });
        t.runAfterDelay(80, () -> {
            t.assertTrue(MobSystem.find(t.getLevel(), d.id) == null, "sent away and still there");
            leave(p);
            t.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "hang", timeoutTicks = 1800)
    public void aHungBossStartsAnew(GameTestHelper t) {
        ServerPlayer p = player(t, new BlockPos(4, 1, 4));
        ready(t, p, () -> Trials.hang(t, p, () -> settled(t, p)));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "thief")
    public void thievesGiveEverythingBack(GameTestHelper t) {
        ServerPlayer p = player(t, new BlockPos(4, 1, 4));
        Trials.thief(t, p);
        leave(p);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "crowd")
    public void oursComeWithMinecraftsOwn(GameTestHelper t) {
        ServerPlayer p = player(t, new BlockPos(4, 1, 4));
        Trials.lists(t, p);
        leave(p);
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "sight")
    public void onlyBossesTakeTheSight(GameTestHelper t) {
        ServerPlayer p = player(t, new BlockPos(4, 1, 4));
        Trials.sight(t, p);
        leave(p);
        t.succeed();
    }
}
