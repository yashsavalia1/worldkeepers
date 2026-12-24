package dev.worldkeepers.skills;

import dev.worldkeepers.core.*;
import dev.worldkeepers.skills.State.Zone;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;

import java.util.*;

import static dev.worldkeepers.skills.Fight.*;
import static dev.worldkeepers.skills.Nodes.*;

final class Swordsman extends Kit {
    private static final int CHAIN = 8;
    private static final String[] COATS = {"fire", "frost", "spark"};

    @Override
    int cast(ServerPlayer p, State s, String id, boolean down) {
        ServerLevel level = p.serverLevel();
        switch (id) {
            case "perfect_parry" -> {
                s.set("parry", window(p, s) + Math.min(4, p.connection.latency() / 50));
                p.swing(p.getUsedItemHand(), true);
                sound(level, p.position(), SoundEvents.PLAYER_ATTACK_WEAK, .7f, 1.7f);
                Vec3 at = p.getEyePosition().add(p.getLookAngle().scale(.9));
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y - .2, at.z, 5, .25, .25, .25, 0);
            }
            case "phantom_dance" -> {
                running(p, id, (int) tune(p, "phantom_dance.time", 120));
                Fx.sphere(level, ParticleTypes.SOUL, mid(p), 2, 40);
                sound(level, p.position(), SoundEvents.PHANTOM_FLAP, 1, .6f);
                word(p, p, "SHALL WE?", 0xB9C7FF, 1);
            }
            case "undying_rage" -> {
                running(p, id, (int) tune(p, "undying_rage.time", 100));
                s.bill = 0;
                s.count.put("rage", 1);
                sound(level, p.position(), SoundEvents.RAVAGER_ROAR, 1, 1.2f);
                Fx.shake(level, p.position(), 10, 1.5f, 10);
                word(p, p, "NOT YET!", RED, 1.4f);
            }
            case "elemental_edge" -> coat(p, s);
            case "arcane_slash" -> {
                p.swing(p.getUsedItemHand(), true);
                wave(p, p.getEyePosition().subtract(0, .5, 0), p.getLookAngle(), s.on("elemental_edge") ? s.coat : "", tune(p, "arcane_slash.length", 10), 1.1);
            }
            case "reality_sever" -> {
                Vec3 from = p.position(), to = from.add(flat(p.getLookAngle()).scale(tune(p, "reality_sever.length", 24)));
                lay(s, new Zone("sever", "line", level, from, to, 2.6, 24, WHITE));
                sound(level, from, SoundEvents.TRIDENT_RETURN, 1, .5f);
                later(p, 20, () -> {
                    List<LivingEntity> all = onLine(p, from, to, 1.4);
                    for (LivingEntity e : all) {
                        hit(p, e, 4);
                        if (s.on("elemental_edge")) element(p, e, s.coat, .3);
                        level.sendParticles(ParticleTypes.SWEEP_ATTACK, e.getX(), mid(e).y, e.getZ(), 4, .5, .5, .5, 0);
                    }
                    Fx.line(level, ParticleTypes.END_ROD, from.add(0, 1, 0), to.add(0, 1, 0), .5);
                    Fx.flash(p, 0x66FFFFFF, 6);
                    Fx.shake(level, from, 24, 2.5f, 12);
                    sound(level, from, SoundEvents.TRIDENT_THUNDER.value(), .8f, 1.6f);
                    Fx.popup(level, from.add(to).scale(.5).add(0, 2.5, 0), "SNIP.", WHITE, 2);
                });
            }
            default -> {
                return FAIL;
            }
        }
        return OK;
    }

    private static int window(ServerPlayer p, State s) {
        return (int) (tune(p, "perfect_parry.window", 6) * (s.on("phantom_dance") ? 1.5 : 1));
    }

    @Override
    boolean pays(ServerPlayer p, State s, String id) {
        if (!id.equals("elemental_edge") || !has(p, "blood_coat") || p.getHealth() <= 4) return false;
        p.setHealth(p.getHealth() - 3);
        p.serverLevel().sendParticles(ParticleTypes.DAMAGE_INDICATOR, p.getX(), p.getY() + 1, p.getZ(), 6, .3, .3, .3, .1);
        return true;
    }

    private static void coat(ServerPlayer p, State s) {
        s.coat = COATS[(s.add("coats", 1) - 1) % 3];
        running(p, "elemental_edge", (int) tune(p, "elemental_edge.time", 200));
        Fx.ring(p.serverLevel(), particle(s.coat), p.position().add(0, 1, 0), 1, 20);
        sound(p.level(), p.position(), s.coat.equals("fire") ? SoundEvents.FIRECHARGE_USE : s.coat.equals("frost") ? SoundEvents.GLASS_BREAK : SoundEvents.AMETHYST_CLUSTER_BREAK, .7f, 1.4f);
        word(p, p, s.coat.toUpperCase(Locale.ROOT), Fight.color(s.coat), .8f);
    }

    static void wave(ServerPlayer p, Vec3 from, Vec3 dir, String element, double length, double share) {
        ServerLevel level = p.serverLevel();
        Set<LivingEntity> met = new HashSet<>();
        Vec3 side = flat(dir).yRot(Mth90);
        sound(level, from, SoundEvents.PLAYER_ATTACK_SWEEP, 1, .6f);
        each(p, (int) (length / 1.25), 1, i -> {
            Vec3 at = from.add(dir.scale(1.25 * (i + 1)));
            for (double w = -1.6; w <= 1.6; w += .4) {
                Vec3 v = at.add(side.scale(w)).subtract(dir.scale(w * w * .35));
                level.sendParticles(particle(element), v.x, v.y, v.z, 2, .05, .05, .05, 0);
            }
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 1, 0, 0, 0, 0);
            for (LivingEntity e : foes(p, at, 2)) {
                if (!met.add(e)) continue;
                hit(p, e, share);
                if (!element.isEmpty()) element(p, e, element, .3);
                fire(p, "slash", e);
            }
        });
    }

    /** The chain is full: the blade goes all the way round. */
    private static void whirl(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        double r = tune(p, "bloodlust.radius", 4);
        for (int i = 0; i < 20; i++) {
            Vec3 v = p.position().add(new Vec3(r * .75, 1, 0).yRot(i * .314f));
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, v.x, v.y, v.z, 1, 0, 0, 0, 0);
        }
        sound(level, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1.2f, .7f);
        word(p, p, "ROUND!", RED, 1.1f);
        later(p, 1, () -> as("bloodlust", () -> foes(p, p.position().add(0, 1, 0), r).forEach(e -> {
            hit(p, e, .5);
            away(e, p.position(), .3);
        })));
    }

    private static final float Mth90 = (float) Math.PI / 2;

    @Override
    void tick(ServerPlayer p, State s) {
        ServerLevel level = p.serverLevel();
        int chain = s.n("chain");
        if (chain > 0 && !s.on("chain")) s.count.remove("chain");
        chain = s.n("chain");
        boolean full = chain >= CHAIN;
        attribute(p, Attributes.ATTACK_SPEED, "technique", chain * .045, Operation.ADD_MULTIPLIED_BASE);
        attribute(p, Attributes.KNOCKBACK_RESISTANCE, "technique", full && has(p, "frenzy") ? 1 : 0, Operation.ADD_VALUE);
        if (full && p.tickCount % 5 == 0) level.sendParticles(ParticleTypes.LAVA, p.getX(), p.getY() + 1, p.getZ(), 1, .3, .4, .3, 0);
        if (s.on("elemental_edge") && p.tickCount % 3 == 0) {
            Vec3 hand = p.getEyePosition().add(p.getLookAngle().yRot(-.6f).scale(.8)).subtract(0, .4, 0);
            level.sendParticles(particle(s.coat), hand.x, hand.y, hand.z, 1, .1, .25, .1, 0);
        }
        if (s.on("phantom_dance") && p.tickCount % 2 == 0) Fx.ring(level, ParticleTypes.SOUL, p.position().add(0, .1, 0), 1.2, 4);
        if (s.n("rage") > 0 && !s.on("undying_rage")) {
            s.count.remove("rage");
            float bill = (float) (s.bill * tune(p, "undying_rage.bill", .5));
            if (bill < 1) return;
            word(p, p, "THE BILL", RED, 1);
            each(p, 6, 10, i -> {
                p.setHealth(Math.max(1, p.getHealth() - bill / 6));
                level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, p.getX(), p.getY() + 1, p.getZ(), 3, .2, .3, .2, .1);
                sound(level, p.position(), SoundEvents.PLAYER_HURT, .6f, .8f);
            });
        }
    }

    @Override
    float strikes(ServerPlayer p, State s, Hit h) {
        if (!h.melee()) return 1;
        LivingEntity t = h.target();
        ServerLevel level = p.serverLevel();
        float m = 1;
        // One swing is one step, however many it meets.
        boolean first = s.swung != now;
        s.swung = now;
        if (has(p, "bloodlust") && first) {
            int chain = Math.min(CHAIN, s.add("chain", 1));
            s.count.put("chain", chain);
            running(p, "chain", (int) tune(p, "bloodlust.time", 50));
            sound(level, p.position(), SoundEvents.NOTE_BLOCK_BASEDRUM.value(), .5f, .8f + chain * .08f);
            if (chain == CHAIN) {
                fire(p, "chain", t);
                if (s.every("whirl", 3)) whirl(p);
            }
        }
        if (has(p, "frenzy") && s.n("chain") >= CHAIN && !s.on("mended")) {
            s.set("mended", 20);
            mend(p, p, tune(p, "frenzy.heal", 1) * p.getMaxHealth() / 40);
        }
        if (s.on("riposte") && has(p, "riposte")) {
            s.end("riposte");
            later(p, 1, () -> {
                if (!t.isAlive()) return;
                as("riposte", () -> harm(p, t, power(p) * 3, true));
                level.sendParticles(ParticleTypes.ENCHANTED_HIT, t.getX(), mid(t).y, t.getZ(), 30, .2, .4, .2, .6);
                sound(level, t.position(), SoundEvents.TRIDENT_HIT, 1, .8f);
                word(p, t, "RIPOSTE!", GOLD, 1.3f);
                slowMotion(p, 90);
                fire(p, "riposte", t);
            });
        }
        if (has(p, "executioner") && t.getHealth() - h.amount() <= t.getMaxHealth() * tune(p, "executioner.below", .2)) {
            if (tough(t)) m *= 1.5f;
            else if (s.felled != now) {
                s.felled = now;
                later(p, 1, () -> {
                    if (t.isAlive()) as("executioner", () -> harm(p, t, t.getMaxHealth() * 50, true));
                    // The others saw that.
                    for (LivingEntity e : foes(p, t.position(), 7)) {
                        if (e == t) continue;
                        daze(e, 25);
                        away(e, t.position(), .35);
                    }
                    Fx.ring(level, ParticleTypes.DAMAGE_INDICATOR, t.position().add(0, .4, 0), 4, 30);
                    word(p, t, "DONE.", RED, 1.3f);
                    sound(level, t.position(), SoundEvents.ANVIL_PLACE, .5f, .6f);
                    level.sendParticles(ParticleTypes.SWEEP_ATTACK, t.getX(), mid(t).y, t.getZ(), 5, .4, .4, .4, 0);
                    s.count.put("chain", CHAIN);
                    running(p, "chain", (int) tune(p, "bloodlust.time", 50) * 2);
                });
            }
        }
        if (s.on("elemental_edge")) {
            String coat = s.coat;
            boolean burst = first && has(p, "mana_infusion") && s.every("infusion", (int) tune(p, "mana_infusion.every", 4));
            later(p, 1, () -> {
                if (first && t.isAlive()) as("elemental_edge", () -> element(p, t, coat, .3));
                if (!burst) return;
                double r = tune(p, "mana_infusion.radius", 3);
                Fx.sphere(level, particle(coat), mid(t), r * .8, 60);
                sound(level, t.position(), SoundEvents.GENERIC_EXPLODE.value(), .5f, 1.6f);
                word(p, t, "FWOOM!", Fight.color(coat), 1.1f);
                for (LivingEntity e : foes(p, t.position(), r)) {
                    as("mana_infusion", () -> hit(p, e, .55));
                    if (e != t) element(p, e, coat, 0);
                }
                fire(p, "burst", t);
            });
        }
        return m;
    }

    @Override
    void kill(ServerPlayer p, State s, LivingEntity target) {
        if (s.on("undying_rage")) s.bill *= .5f;
    }

    @Override
    float soften(ServerPlayer p, State s, DamageSource src) {
        return s.n("chain") >= CHAIN && has(p, "frenzy") ? (float) (1 - tune(p, "frenzy.guard", .1)) : 1;
    }

    @Override
    void hurt(ServerPlayer p, State s, DamageSource src, float taken) {
        if (s.on("undying_rage")) s.bill += taken;
    }

    @Override
    boolean avoid(ServerPlayer p, State s, DamageSource src, LivingEntity attacker, float amount) {
        if (attacker == null || attacker == p || !has(p, "perfect_parry")) return false;
        boolean guard = p.isUsingItem() && mine(p, p.getMainHandItem()) && p.getUseItem().getUseAnimation() == UseAnim.BLOCK && p.getTicksUsingItem() <= window(p, s);
        if (!guard && !s.on("parry")) return false;
        Vec3 from = src.getDirectEntity() != null ? src.getDirectEntity().position() : attacker.position();
        if (flat(from.subtract(p.position())).dot(flat(p.getLookAngle())) < -.3) return false;
        parried(p, s, attacker, amount);
        return true;
    }

    /** Also called by the parry that every guarding weapon has. */
    static void parried(ServerPlayer p, State s, LivingEntity attacker, float amount) {
        if (s.parried == now || !has(p, "perfect_parry")) return;
        s.parried = now;
        ServerLevel level = p.serverLevel();
        s.end("parry");
        s.set("untouchable", 6);
        cool(p, "perfect_parry", 0);
        Vec3 clash = p.getEyePosition().add(flat(attacker.position().subtract(p.position())).scale(.9)).subtract(0, .3, 0);
        Fx.popup(level, clash.add(0, .7, 0), "PARRY!", GOLD, 1.5f);
        level.sendParticles(ParticleTypes.FLASH, clash.x, clash.y, clash.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.CRIT, clash.x, clash.y, clash.z, 24, .1, .1, .1, .7);
        sound(level, clash, SoundEvents.ANVIL_LAND, .55f, 1.9f);
        sound(level, clash, SoundEvents.SHIELD_BLOCK, 1, 1.3f);
        Fx.shake(level, clash, 6, 1.2f, 5);
        slowMotion(p, 260);
        daze(attacker, (int) tune(p, "perfect_parry.stagger", 30));
        if (attacker.distanceTo(p) < 5) away(attacker, p.position(), .35);
        s.target = attacker;
        Trials.touch(p, attacker, "perfect_parry");
        if (has(p, "riposte")) running(p, "riposte", (int) tune(p, "riposte.time", 60));
        if (has(p, "unbroken_chain")) {
            s.count.put("chain", Math.min(CHAIN, s.n("chain") + 2));
            running(p, "chain", (int) tune(p, "bloodlust.time", 50) * 2);
        }
        if (has(p, "thrown_coat") && s.on("elemental_edge")) wave(p, clash, mid(attacker).subtract(clash).normalize(), s.coat, 10, .8);
        if (s.on("phantom_dance")) {
            double r = tune(p, "phantom_dance.radius", 5);
            for (LivingEntity e : foes(p, p.position(), r)) {
                Fx.line(level, ParticleTypes.SOUL_FIRE_FLAME, mid(p), mid(e), .4);
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, e.getX(), mid(e).y, e.getZ(), 3, .3, .3, .3, 0);
                as("phantom_dance", () -> hit(p, e, 2.5));
            }
            Fx.ring(level, ParticleTypes.SOUL_FIRE_FLAME, p.position().add(0, .5, 0), r, 50);
            sound(level, p.position(), SoundEvents.PHANTOM_SWOOP, 1, 1.4f);
        }
        fire(p, "parry", attacker);
        if (has(p, "counterattack") && attacker.distanceTo(p) < 6 && (amount >= Math.max(5, p.getMaxHealth() * .2) || tough(attacker))) later(p, 3, () -> trade(p, attacker));
    }

    private static void trade(ServerPlayer p, LivingEntity t) {
        if (!t.isAlive()) return;
        if (tough(t)) behind(p, t);
        else {
            Vec3 mine = p.position(), its = t.position();
            if (!put(p, t, mine)) return;
            if (!move(p, its)) return;
            t.setYRot(p.getYRot());
            t.setYHeadRot(p.getYRot());
            p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getYRot() + 180, p.getXRot());
            stepped(p, mine);
        }
        Trials.touch(p, t, "counterattack");
        daze(t, (int) tune(p, "counterattack.daze", 40));
        word(p, t, "WRONG WAY", 0xB9C7FF, 1);
    }
}
