package dev.worldkeepers.mob;

import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/** Difficulty, elites and finishers. Lives here to see inside. */
public final class Trials {
    private Trials() {}

    private static MobDef plain() {
        return MobDef.ALL.values().stream().filter(d -> d.kind.equals("mob") && d.mood.equals("hostile") && d.move.equals("walk") && !d.attacks.isEmpty() && d.traits.isEmpty() && d.attacks.stream().allMatch(a -> a.kind.equals("melee"))).findFirst().orElseThrow();
    }

    /** Whether this player sees the bar of that boss. */
    public static boolean watches(ServerPlayer p, WkMob boss) {
        return boss.fight.bar.getPlayers().contains(p);
    }

    /** One hit and one warning at each difficulty, changed while the same creature lives. */
    public static void difficulty(GameTestHelper t, ServerPlayer p) {
        MobDef d = plain();
        Difficulty was = Difficulty.of(p.server);
        WkMob m = MobSystem.spawn(t.getLevel(), d.id, t.absolutePos(new BlockPos(2, 1, 2)));
        m.setNoAi(true);
        double fair = 0, soft = 0;
        for (Difficulty h : List.of(Difficulty.FAIR, Difficulty.GENTLE, Difficulty.CRUEL, Difficulty.MERCILESS)) {
            Difficulty.set(p.server, h);
            t.assertTrue(Difficulty.of(p.server) == h, "difficulty not kept");
            p.setHealth(500);
            p.invulnerableTime = 0;
            m.strike(p, 1);
            double hurt = 500 - p.getHealth();
            m.setHealth(m.getMaxHealth());
            m.invulnerableTime = 0;
            m.hurt(p.damageSources().source(net.minecraft.world.damagesource.DamageTypes.GENERIC, p), (float) d.health * .1f);
            double took = (m.getMaxHealth() - m.getHealth()) / m.getMaxHealth();
            if (h == Difficulty.FAIR) {
                fair = hurt;
                soft = took;
            }
            t.assertTrue(Math.abs(hurt / fair - h.damage) < .03, h + " hurts " + hurt + " against " + fair);
            t.assertTrue(Math.abs(soft / took - h.health) < .03, h + " lasts " + soft / took);
            MobDef.Atk big = new MobDef.Atk(MobDef.plain("kind", "slam", "windup", 14, "power", 1.5));
            t.assertTrue(big.warn(h.warning) >= 12, h + " warns of a big hit only " + big.warn(h.warning) + " ticks ahead");
        }
        Difficulty.set(p.server, was);
        m.discard();
    }

    /** Boars by day and by night, the ones of the night only then, and Minecraft's list stays as it is. */
    public static void lists(GameTestHelper t, ServerPlayer p) {
        ServerLevel level = t.getLevel();
        long was = level.getDayTime();
        BlockPos at = new BlockPos(p.getBlockX() + 40, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getBlockX() + 40, p.getBlockZ()), p.getBlockZ());
        var theirs = level.getBiome(at).value().getMobSettings().getMobs(net.minecraft.world.entity.MobCategory.MONSTER);
        for (boolean night : new boolean[]{false, true}) {
            level.setDayTime(night ? 18000 : 6000);
            level.updateSkyBrightness();
            List<String> who = Spawner.ours(dev.worldkeepers.world.WorldSystem.zone(level, at), null, night).stream().map(z -> z.get("mob").getAsString()).toList();
            t.assertTrue(theirs == Spawner.mobs(level, theirs, net.minecraft.world.entity.MobCategory.MONSTER, at), "Minecraft's own list was changed");
            t.assertTrue(who.contains("firstmark:rutback"), "no boar, night " + night + ": " + who);
            t.assertTrue(who.contains("firstmark:candlesnipe") == night, "night " + night + ": " + who);
        }
        level.setDayTime(was);
        level.updateSkyBrightness();
    }

    /** Ordinary creatures leave a player's sight alone, only bosses take it. */
    public static void sight(GameTestHelper t, ServerPlayer p) {
        List<String> wrong = new ArrayList<>();
        int bosses = 0;
        for (MobDef d : MobDef.ALL.values()) for (MobDef.Atk a : java.util.stream.Stream.concat(d.attacks.stream(), d.phases.stream().flatMap(f -> f.attacks().stream())).distinct().toList()) {
            if (!a.kind.equals("dark")) continue;
            WkMob m = MobSystem.spawn(t.getLevel(), d.id, t.absolutePos(new BlockPos(2, 1, 2)));
            m.setNoAi(true);
            m.striker.start(a, p);
            m.striker.fire(a);
            boolean dark = p.hasEffect(MobEffects.DARKNESS) || p.hasEffect(MobEffects.BLINDNESS);
            if (dark != d.boss()) wrong.add(d.id + (dark ? " takes the sight" : " does not"));
            if (d.boss()) bosses++;
            p.removeAllEffects();
            m.discard();
        }
        t.assertTrue(bosses > 0, "no boss with it, nothing compared");
        t.assertTrue(wrong.isEmpty(), String.join(", ", wrong));
    }

    /** Every affix fights for a while, is killed and pays. */
    /** A thief nobody catches in time is gone a moment later. */
    public static void thief(GameTestHelper t, Runnable done) {
        WkMob m = MobSystem.spawn(t.getLevel(), plain().id, t.absolutePos(new BlockPos(2, 1, 2)));
        m.elite = Elite.only(m, Elite.Affix.LOADED);
        m.elite.dress(true);
        m.elite.open = 20 * 32 - 5;
        t.runAfterDelay(40, () -> {
            t.assertTrue(m.isRemoved(), "the thief is still here, state " + m.state());
            done.run();
        });
    }

    public static void elites(GameTestHelper t, ServerPlayer p, Runnable done) {
        MobDef d = plain();
        Elite.Affix[] all = Elite.Affix.values();
        Set<String> names = new HashSet<>();
        AtomicInteger signals = new AtomicInteger();
        Hooks.onSignal((who, id, n) -> {
            if (who == p && (id.equals("elite") || id.equals("thief"))) signals.incrementAndGet();
        });
        WkMob.BROKEN.clear();
        for (int i = 0; i < all.length; i++) {
            Elite.Affix a = all[i];
            t.runAfterDelay(1 + i * 80L, () -> {
                WkMob m = MobSystem.spawn(t.getLevel(), d.id, t.absolutePos(new BlockPos(2, 1, 2)));
                m.elite = Elite.only(m, a);
                m.elite.dress(true);
                m.setTarget(p);
                names.add(Objects.requireNonNull(m.getCustomName()).getString());
                var saved = new net.minecraft.nbt.CompoundTag();
                m.addAdditionalSaveData(saved);
                t.assertTrue(Elite.load(m, saved.getString("Elite")).has(a), a + " is lost when saved");
                t.runAfterDelay(30, () -> {
                    if (!m.elite.attacks.isEmpty()) m.perform(m.elite.attacks.size() - 1, p);
                    for (int k = 0; k < 3; k++) {
                        m.invulnerableTime = 0;
                        m.hurt(m.damageSources().playerAttack(p), 1);
                    }
                    m.elite.landed(t.getLevel(), p);
                });
                t.runAfterDelay(55, () -> {
                    if (!m.isAlive()) return;
                    int before = t.getLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(40)).size();
                    for (int k = 0; k < 12 && m.isAlive(); k++) {
                        m.invulnerableTime = 0;
                        m.state(WkMob.State.NORMAL, -1);
                        m.hurt(m.damageSources().source(net.minecraft.world.damagesource.DamageTypes.GENERIC, p), (float) d.health * 40);
                    }
                    t.assertTrue(!m.isAlive(), a + " cannot be killed");
                    t.assertTrue(t.getLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(40)).size() > before, a + " leaves nothing");
                });
                t.runAfterDelay(78, () -> t.getLevel().getEntitiesOfClass(net.minecraft.world.entity.Entity.class, p.getBoundingBox().inflate(40), e -> e instanceof ItemEntity || e instanceof WkMob).forEach(net.minecraft.world.entity.Entity::discard));
            });
        }
        t.runAfterDelay(all.length * 80L + 5, () -> {
            t.assertTrue(WkMob.BROKEN.isEmpty(), "exceptions, see the log");
            t.assertTrue(names.size() > all.length / 2, "names repeat: " + names);
            t.assertTrue(signals.get() >= all.length - 1, "only " + signals + " signals");
            t.assertTrue(Keeper.of(p).sub("elites").getInt("thieves") == 1, "thief not counted");
            done.run();
        });
    }

    /** A heavy hit on a staggered creature ends it, on a boss it counts four times. */
    public static void finisher(GameTestHelper t, ServerPlayer p) {
        WkMob m = MobSystem.spawn(t.getLevel(), plain().id, t.absolutePos(new BlockPos(2, 1, 2)));
        m.setHealth(m.getMaxHealth() * .5f);
        m.finisher(p, 1);
        t.assertTrue(m.isAlive(), "finished without being staggered");
        m.stagger(30);
        m.finisher(p, 1);
        t.assertTrue(!m.isAlive(), "a staggered one survives the finisher");
    }

    /** What a thief takes comes back whatever happens: a hit, the thief is gone, or it is gone far away. */
    public static void thief(GameTestHelper t, ServerPlayer p) {
        MobDef d = MobDef.ALL.values().stream().filter(o -> !o.boss() && o.traits.contains("steals")).findFirst().orElse(null);
        if (d == null) return;
        for (int way = 0; way < 3; way++) {
            p.getInventory().clearContent();
            p.getInventory().setItem(0, new ItemStack(Items.BREAD, 10));
            WkMob m = MobSystem.spawn(t.getLevel(), d.id, p.blockPosition());
            m.setNoAi(true);
            m.steal(t.getLevel(), p);
            t.assertTrue(p.getInventory().countItem(Items.BREAD) == 6, d.id + " took nothing");
            if (way == 0) m.hurt(m.damageSources().playerAttack(p), 1);
            if (way == 2) m.teleportTo(p.getX() + 40, p.getY(), p.getZ());
            m.discard();
            var floor = t.getLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(5), i -> i.getTags().contains("wk_stolen"));
            int lying = floor.stream().mapToInt(i -> i.getItem().getCount()).sum(), back = p.getInventory().countItem(Items.BREAD);
            t.assertTrue(way == 2 ? back == 10 && lying == 0 : back == 6 && lying == 4, "way " + way + ": " + back + " in the pocket, " + lying + " on the floor");
            floor.forEach(Entity::discard);
        }
        WkMob gone = MobSystem.spawn(t.getLevel(), d.id, p.blockPosition());
        int before = p.getInventory().countItem(Items.BREAD);
        gone.discard();
        gone.steal(t.getLevel(), p);
        t.assertTrue(before > 0 && p.getInventory().countItem(Items.BREAD) == before, "a creature that is gone still stole");
        WkMob m = MobSystem.spawn(t.getLevel(), d.id, p.blockPosition());
        t.assertTrue(!m.damageSources().mobAttack(m).scalesWithDifficulty(), "harmless on Peaceful");
        t.assertTrue(m.shouldBeSaved(), "not saved");
        m.minion = true;
        t.assertTrue(!m.shouldBeSaved(), "helpers are saved without their fight");
        m.discard();
    }

    private static String how(WkMob m, int since) {
        var tag = m.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        return m.state() + ", awake " + m.fight.awake() + ", state time " + tag.getInt("StateTime") + ", own ticks " + (m.tickCount - since) + ", attack " + (m.striker.now() == null ? "none" : m.striker.now().kind) + ", at " + m.position();
    }

    /** A skill that multiplies a hit after the armour stops at the next phase, and a boss that hangs comes back by itself. */
    public static void hang(GameTestHelper t, ServerPlayer p, Runnable done) {
        WkMob m = MobSystem.spawn(t.getLevel(), "workshop:nearly", p.blockPosition().offset(5, 0, 0));
        m.fight.wake(p);
        float floor = (float) m.def().phases.get(1).at();
        m.actuallyHurt(m.damageSources().playerAttack(p), m.getMaxHealth() * 3);
        t.assertTrue(Math.abs(m.getHealth() / m.getMaxHealth() - floor) < .01, "a hit went past a phase: " + m.getHealth() / m.getMaxHealth() + " of " + floor);
        p.setInvulnerable(true);
        int[] tick = {0};
        t.runAfterDelay(100, () -> {
            tick[0] = m.tickCount;
            m.state(WkMob.State.STUN, -1);
        });
        t.runAfterDelay(520, () -> {
            t.assertTrue(m.state() != WkMob.State.STUN, "stunned for ever: " + how(m, tick[0]));
            m.striker.cancel();
            m.state(WkMob.State.HIDE, -1);
        });
        t.runAfterDelay(800, () -> t.assertTrue(m.state() == WkMob.State.HIDE && m.fight.awake(), "it did not hang: " + how(m, tick[0])));
        t.runAfterDelay(1100, () -> {
            t.assertTrue(m.state() != WkMob.State.HIDE && m.fight.awake() && m.isAlive(), "it still hangs: " + m.state());
            t.assertTrue(Math.abs(m.getHealth() / m.getMaxHealth() - floor) < .02, "its health changed: " + m.getHealth() / m.getMaxHealth());
            m.discard();
            p.setInvulnerable(false);
            done.run();
        });
    }
}
