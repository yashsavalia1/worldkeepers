package dev.worldkeepers.combat;

import dev.worldkeepers.core.Fx;
import dev.worldkeepers.mob.WkMob;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** World 7. Climbing (armor level 2) stands in {@link Sets#climbs}. */
final class BoneSet extends SetPower {
    private static final int BONE = 0xEFE6CC, AMBER = 0xF0A03C;

    private static void crack(ServerPlayer p, LivingEntity e) {
        Sets.crack(e, 100);
        Fx.popup(p.serverLevel(), Strike.top(e), "CRACK!", AMBER, .9f);
        Strike.sound(p, e.position(), SoundEvents.BONE_BLOCK_BREAK, 1, .8f);
    }

    @Override
    float hit(SetFamily.Blow b, float damage) {
        return Sets.cracked(b.target()) ? damage * 1.25f * through(b.p(), b.target()) : damage;
    }

    @Override
    void landed(SetFamily.Blow b, float damage) {
        ServerPlayer p = b.p();
        LivingEntity t = b.target();
        float plain = b.plain();
        if (b.every(4)) {
            crack(p, t);
            if (b.level() >= 4) for (int i = 1; i <= 3; i++) Strike.later(p, i * 20, now -> {
                if (!t.isAlive()) return;
                Strike.hurt(now, t, plain * .25f);
                Strike.puff(now, t.getBoundingBox().getCenter(), ParticleTypes.DAMAGE_INDICATOR, 2, .2, .1);
            });
        }
        if (!b.first() || !b.strong()) return;
        if (b.level() >= 2) {
            Strike.stun(t, 20);
            if (!Sets.big(t)) t.setDeltaMovement(0, -.4, 0);
            Strike.puff(p, t.position().add(0, .1, 0), ParticleTypes.POOF, 8, .3, .02);
        }
        if (b.level() >= 3 && ready(b.f(), "gesture", 60)) gesture(p, t, b.f().bag("gesture", () -> ""), plain);
        if (b.level() < 5 || !ready(b.f(), "spikes", 40)) return;
        for (LivingEntity e : Strike.around(p, t.position(), 4)) {
            Vis.pillar(p.serverLevel(), e.position(), .4f, 2.2f, BONE, 9);
            Strike.hurt(p, e, plain * .6f);
            if (e != t) crack(p, e);
        }
    }

    @Override
    void beat(Fighter f, ServerPlayer p, ItemStack s, LivingEntity dead, int level) {
        if (level < 3) return;
        String was = f.bag("gesture", () -> ""), now = of(dead);
        f.bag.put("gesture", now);
        if (!now.equals(was)) p.displayClientMessage(net.minecraft.network.chat.Component.literal("Your strong hits now " + (now.equals("charge") ? "run" : now.equals("throw") ? "jump" : now) + "."), true);
    }

    private static String of(LivingEntity dead) {
        if (dead instanceof WkMob m) for (var a : m.def().attacks) switch (a.kind) {
            case "charge" -> {
                return "charge";
            }
            case "leap", "slam" -> {
                return "throw";
            }
            case "shoot", "rain", "beam", "cone" -> {
                return "spit";
            }
            case "grab", "pull" -> {
                return "grab";
            }
            default -> {}
        }
        return dead instanceof RangedAttackMob ? "spit" : "bite";
    }

    /** What the last beaten monster did, in small. */
    private static void gesture(ServerPlayer p, LivingEntity t, String kind, float plain) {
        Vec3 look = Strike.flat(p.getLookAngle()), at = t.position();
        switch (kind) {
            case "charge" -> {
                Fx.push(p, look.scale(.9).add(0, .1, 0));
                for (LivingEntity e : Strike.line(p, p.position().add(0, .8, 0), p.position().add(look.scale(7)).add(0, .8, 0), 1)) {
                    Strike.hurt(p, e, plain * .8f);
                    Strike.push(e, look.scale(.8).add(0, .2, 0));
                }
            }
            case "throw", "shell" -> {
                Vis.ring(p.serverLevel(), at.add(0, .1, 0), 4, BONE, 10);
                for (LivingEntity e : Strike.around(p, at, 4)) {
                    Strike.hurt(p, e, plain * .6f);
                    Strike.push(e, new Vec3(0, .4, 0));
                }
            }
            case "spit" -> {
                for (int i = -1; i <= 1; i++) {
                    Shot s = new Shot(p, Shot.ORB, BONE, .3f);
                    s.real = false;
                    s.damage = plain * .5f;
                    s.kind = DamageTypes.THROWN;
                    s.shoot(Vec3.directionFromRotation(p.getXRot(), p.getYRot() + i * 10), 1.4f);
                    p.level().addFreshEntity(s);
                }
            }
            case "grab" -> {
                Strike.push(t, p.position().add(look.scale(1.6)).subtract(at).scale(.4));
                Strike.stun(t, 24);
                Strike.hurt(p, t, plain * .4f);
            }
            case "bite" -> {
                Strike.hurt(p, t, plain * .8f);
                p.heal(1);
            }
            default -> {
                return;
            }
        }
        Strike.sound(p, p.position(), SoundEvents.SKELETON_AMBIENT, 1, .7f);
    }

    @Override
    float armed(Fighter f, ServerPlayer p, LivingEntity target, float damage, int level) {
        if (f.bag.remove("rooted") == null) return damage;
        Fx.popup(p.serverLevel(), Strike.top(target), "ROOTED!", 0x8FC060, .9f);
        return damage * 1.6f;
    }

    @Override
    void worn(Fighter f, ServerPlayer p, int level) {
        if (home(p, "bone_orchard")) SteelSet.shorten(f, p, 0);
        if (!f.still(40)) return;
        if (f.bag.put("rooted", true) == null) Strike.sound(p, p.position(), SoundEvents.ROOTED_DIRT_PLACE, 1, .8f);
        Effects.hold(f, 1);
        if (f.now % 20 == 0) Strike.puff(p, p.position().add(0, .1, 0), ParticleTypes.COMPOSTER, 4, .3, 0);
    }

    @Override
    float guard(Fighter f, ServerPlayer p, DamageSource source, float amount, int level) {
        LivingEntity by = by(source);
        if (level >= 3 && by == null && (source.is(DamageTypes.MAGIC) || source.is(DamageTypes.WITHER) || p.hasEffect(MobEffects.POISON) && source.is(DamageTypes.INDIRECT_MAGIC))) return amount * .5f;
        if (by == null) return amount;
        if (level >= 5 && amount >= 2 && rested(p, "bone", 1200)) {
            Strike.say(p, Strike.top(p), "CLONK!", AMBER, 1.2f);
            Strike.sound(p, p.position(), SoundEvents.SHIELD_BLOCK, 1, .6f);
            return nothing(p);
        }
        if (f.still(40)) amount *= .7f;
        if (level >= 4 && Strike.flat(p.getLookAngle()).dot(Strike.flat(by.position().subtract(p.position()))) < -.2) amount *= .5f;
        return amount;
    }
}
