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

/** Difficulty, elites, finishers and encores. Lives here to see inside. */
public final class Trials {
    private Trials() {}

    private static MobDef plain() {
        return MobDef.ALL.values().stream().filter(d -> d.kind.equals("mob") && d.mood.equals("hostile") && d.move.equals("walk") && !d.attacks.isEmpty() && d.traits.isEmpty() && d.attacks.stream().allMatch(a -> a.kind.equals("melee"))).findFirst().orElseThrow();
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

    /** Few at a time before the first boss, more afterwards, and nobody joins while somebody is fighting. */
    public static void crowd(GameTestHelper t, ServerPlayer p) {
        ServerLevel level = t.getLevel();
        String was = dev.worldkeepers.core.Facts.get(p.server, "museum:gate");
        int[] seen = new int[3];
        for (int round = 0; round < 3; round++) {
            Spawner.foes(p).forEach(Entity::discard);
            dev.worldkeepers.core.Facts.set(p.server, "museum:gate", round == 0 ? "shut" : "open");
            if (round == 2) MobSystem.spawn(level, plain().id, p.blockPosition().offset(6, 0, 0)).setTarget(p);
            for (int i = 0; i < 400; i++) Spawner.around(p);
            seen[round] = Spawner.foes(p).size();
        }
        Spawner.foes(p).forEach(Entity::discard);
        dev.worldkeepers.core.Facts.set(p.server, "museum:gate", was);
        t.assertTrue(seen[0] > 0 && seen[0] <= 2 && seen[1] > seen[0] && seen[1] <= 5 && seen[2] == 1, "round a newcomer, later, in a fight: " + Arrays.toString(seen));
    }

    /** Ordinary creatures leave a player's sight alone, only bosses take it. */
    public static void sight(GameTestHelper t, ServerPlayer p) {
        List<String> wrong = new ArrayList<>();
        int bosses = 0;
        for (MobDef d : MobDef.ALL.values()) for (MobDef.Atk a : d.attacks) {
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

    /** First a win, then the encore: refused before, harder during, counted after, and an owed one keeps what it was. */
    public static void encore(GameTestHelper t, ServerPlayer p, Runnable done) {
        MobDef d = MobDef.ALL.values().stream().filter(x -> x.kind.equals("miniboss") && x.phases.size() == 1 && !Content.flag(x.json, "mercy", false) && Content.str(x.json, "pair", "").isEmpty() && !x.has("reforms")
                && MobDef.ALL.values().stream().noneMatch(o -> Content.str(o.json, "pair", "").equals(x.id))).findFirst().orElseThrow();
        t.assertTrue(!MobSystem.encore(p, d.id), "an encore before the first win");
        MobSystem.wake(p, d.id);
        WkMob one = MobSystem.find(t.getLevel(), d.id);
        t.runAfterDelay(80, () -> one.hurt(one.damageSources().source(net.minecraft.world.damagesource.DamageTypes.GENERIC, p), (float) d.health * 9));
        t.runAfterDelay(160, () -> {
            t.assertTrue(Keeper.of(p).sub("bosses").getInt(d.id) == 1, "first win not counted: " + one + " ticks " + one.tickCount + " state " + one.state() + " calm " + one.fight.calm + " health " + one.getHealth());
            t.assertTrue(Keeper.of(p).sub("times").getInt(d.id) > 0, "no time kept");
            t.assertTrue(MobSystem.encore(p, d.id), "no encore after the win");
            WkMob two = MobSystem.find(t.getLevel(), d.id);
            t.assertTrue(two != null && two.fight.encore && two.aura() != 0, "it looks like the normal fight");
            t.assertTrue(two.fight.attacks().size() > d.phases.getFirst().attacks().size(), "no extra attacks");
            t.runAfterDelay(80, () -> two.hurt(two.damageSources().source(net.minecraft.world.damagesource.DamageTypes.GENERIC, p), (float) d.health * 20));
        });
        t.runAfterDelay(260, () -> {
            t.assertTrue(Keeper.of(p).sub("encores").getInt(d.id) == 1, "encore not counted");
            MobSystem.Win w = new MobSystem.Win(d.id, true, Difficulty.MERCILESS), old = MobSystem.Win.parse(d.id);
            t.assertTrue(MobSystem.Win.parse(w.toString()).equals(w) && !old.encore() && old.hard() == Difficulty.FAIR, "an owed win changes while it waits");
            done.run();
        });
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
