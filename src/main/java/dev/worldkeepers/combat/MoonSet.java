package dev.worldkeepers.combat;

import dev.worldkeepers.core.Fx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** World 8. Steering in the air and the extra jump are made by the client: client/combat/Jumps. */
final class MoonSet extends SetPower {
    private static final int LIGHT = 0x9FC4FF;

    private static boolean lifted(SetFamily.Blow b) {
        return b.f().marks.containsKey(b.target());
    }

    private static boolean floats(LivingEntity e) {
        return !e.onGround() && !e.isInWater();
    }

    @Override
    float hit(SetFamily.Blow b, float damage) {
        if (b.level() >= 2 && (floats(b.target()) || lifted(b))) damage *= 1.25f;
        if (b.level() >= 3 && airborne(b.p()) && b.p().fallDistance > .4) {
            SetFamily.word(b, "x2!", LIGHT);
            damage *= 2;
        }
        return damage;
    }

    @Override
    void landed(SetFamily.Blow b, float damage) {
        ServerPlayer p = b.p();
        LivingEntity t = b.target();
        if (b.level() >= 4 && b.f().marks.remove(t) != null) {
            slam(b);
            return;
        }
        if (!b.every(3)) return;
        Strike.push(t, new Vec3(0, .85, 0));
        b.f().marks.put(t, b.f().now + 40);
        Strike.puff(p, t.position(), ParticleTypes.END_ROD, 10, .3, .03);
        if (b.first()) Strike.sound(p, t.position(), SoundEvents.SHULKER_SHOOT, .7f, 1.4f);
    }

    private static void slam(SetFamily.Blow b) {
        ServerPlayer p = b.p();
        LivingEntity t = b.target();
        t.setDeltaMovement(0, -1.4, 0);
        t.hasImpulse = true;
        float plain = b.plain();
        Strike.later(p, 5, now -> {
            Vec3 at = Strike.ground(now.serverLevel(), t.position().add(0, .5, 0));
            Vis.ring(now.serverLevel(), at.add(0, .1, 0), 4, LIGHT, 11);
            Strike.sound(now, at, SoundEvents.MACE_SMASH_GROUND, 1, .8f);
            Fx.shake(now.serverLevel(), at, 8, .6f, 7);
            for (LivingEntity e : Strike.around(now, at, 4)) Strike.hurt(now, e, plain * .9f);
        });
        if (b.level() < 5 || !b.first()) return;
        Vec3 v = p.getDeltaMovement();
        Fx.launch(p, new Vec3(v.x, 1, v.z));
        // Whoever is thrown up by the weapon does not pay for the fall.
        Strike.later(p, 2, now -> now.fallDistance = -9);
    }

    @Override
    void worn(Fighter f, ServerPlayer p, int level) {
        if (level < 5) return;
        boolean dives = f.bag("moon dive", () -> false);
        if (!dives && airborne(p) && p.isShiftKeyDown() && !p.getAbilities().flying && !p.isFallFlying() && p.level().noCollision(p, p.getBoundingBox().expandTowards(0, -2.2, 0))) {
            f.bag.put("moon dive", true);
            Fx.launch(p, new Vec3(0, -1.8, 0));
            Strike.sound(p, p.position(), SoundEvents.TRIDENT_RIPTIDE_1.value(), .7f, .7f);
        } else if (dives && !airborne(p)) {
            f.bag.put("moon dive", false);
            p.fallDistance = 0;
            Vis.ring(p.serverLevel(), p.position().add(0, .1, 0), 5, LIGHT, 12);
            Strike.sound(p, p.position(), SoundEvents.MACE_SMASH_GROUND_HEAVY, 1, .8f);
            Fx.shake(p.serverLevel(), p.position(), 8, .8f, 8);
            for (LivingEntity e : Strike.around(p, p.position(), 5)) {
                Strike.hurt(p, e, plain(p, "borrowed_moon"));
                Strike.push(e, Strike.flat(e.position().subtract(p.position())).scale(1.1).add(0, .35, 0));
            }
        }
    }

    @Override
    float guard(Fighter f, ServerPlayer p, DamageSource source, float amount, int level) {
        if (source.is(DamageTypeTags.IS_FALL)) return f.bag("moon dive", () -> false) ? 0 : amount * .5f;
        var what = source.getDirectEntity();
        boolean above = source.is(DamageTypeTags.DAMAGES_HELMET) || source.is(DamageTypes.FALLING_STALACTITE) || what != null && what != source.getEntity() && what.getDeltaMovement().y < -.4;
        if (above) amount *= .5f;
        return level >= 2 && airborne(p) ? amount * .75f : amount;
    }
}
