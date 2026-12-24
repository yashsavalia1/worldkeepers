package dev.worldkeepers.combat;

import dev.worldkeepers.core.Fx;
import dev.worldkeepers.gear.GearSystem;
import dev.worldkeepers.mob.WkShot;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** World 9. */
final class WarSet extends SetPower {
    private static final int ORANGE = 0xE8762C, RED = 0xFF3020;

    @Override
    float hit(SetFamily.Blow b, float damage) {
        return damage * through(b.p(), b.target());
    }

    @Override
    void landed(SetFamily.Blow b, float damage) {
        if (b.level() < 2 || !b.first() || !b.every(5)) return;
        ServerPlayer p = b.p();
        Vec3 at = b.target().getBoundingBox().getCenter(), ground = Strike.ground(p.serverLevel(), b.target().position().add(0, .5, 0));
        float plain = b.plain();
        int level = b.level();
        if (level >= 5) for (LivingEntity e : Strike.around(p, at, 8)) Strike.push(e, at.subtract(e.getBoundingBox().getCenter()).multiply(.32, 0, .32).add(0, .12, 0));
        Strike.later(p, level >= 5 ? 8 : 1, now -> boom(now, at, plain, level >= 3, false));
        if (level < 4) return;
        Vis.disc(p.serverLevel(), ground.add(0, .06, 0), 3, RED, 40);
        Strike.later(p, 40, now -> {
            Vis.pillar(now.serverLevel(), ground, 1, 16, ORANGE, 8);
            boom(now, ground.add(0, .6, 0), plain * 1.2f, true, true);
        });
    }

    /** ball: it falls from the sky, so it misses whoever stands in a trench. */
    private static void boom(ServerPlayer p, Vec3 at, float damage, boolean silences, boolean ball) {
        Strike.puff(p, at, ParticleTypes.EXPLOSION, 3, .6, 0);
        Strike.sound(p, at, SoundEvents.GENERIC_EXPLODE.value(), .8f, 1.1f);
        Vis.orb(p.serverLevel(), at, 2.4f, ORANGE, 6);
        Fx.shake(p.serverLevel(), at, 10, .6f, 7);
        for (LivingEntity e : Strike.around(p, at, 3.2)) {
            if (ball && GearSystem.sheltered(e)) continue;
            Strike.hurt(p, e, damage);
            if (silences) Sets.silence(e, 60);
        }
    }

    @Override
    void worn(Fighter f, ServerPlayer p, int level) {
        if (level < 4 || f.now % 4 != 0) return;
        for (WkShot s : p.serverLevel().getEntitiesOfClass(WkShot.class, p.getBoundingBox().inflate(48), s -> s.isAlive() && s.getOwner() != p)) {
            Vec3 at = s.position(), v = s.getDeltaMovement();
            double g = s.getGravity();
            if (g <= 0) continue;
            for (int i = 0; i < 100; i++) {
                Vec3 next = at.add(v);
                var hit = p.level().clip(new ClipContext(at, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, s));
                if (hit.getType() != HitResult.Type.MISS) {
                    Vec3 spot = hit.getLocation().add(0, .08, 0);
                    if (spot.distanceTo(p.position()) < 24) Fx.send(p, new CombatNet.Draw(Vis.DISC, spot, 0, 0, 0, 2, 0, RED, 6));
                    break;
                }
                at = next;
                v = v.scale(.99).add(0, -g, 0);
            }
        }
    }

    @Override
    float guard(Fighter f, ServerPlayer p, DamageSource source, float amount, int level) {
        LivingEntity by = by(source);
        if (level >= 5 && by != null && amount >= 2 && rested(p, "war", 1200)) {
            Strike.hurt(p, by, Math.max(amount, plain(p, "seventh_expedition")));
            Strike.say(p, Strike.top(p), "RETURNED!", ORANGE, 1.2f);
            Strike.sound(p, p.position(), SoundEvents.SHIELD_BLOCK, 1, .8f);
            return nothing(p);
        }
        if (source.is(DamageTypeTags.IS_PROJECTILE) || source.getDirectEntity() instanceof WkShot) amount *= .7f;
        if (level >= 2 && source.is(DamageTypeTags.IS_EXPLOSION)) amount *= .5f;
        if (level >= 3 && by != null) amount *= 1 - .05f * Math.min(6, Strike.around(p, p.position(), 5).size());
        return amount;
    }
}
