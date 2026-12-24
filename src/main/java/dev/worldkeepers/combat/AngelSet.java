package dev.worldkeepers.combat;

import dev.worldkeepers.core.Fx;
import dev.worldkeepers.mob.WkMob;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** World 10. Loose stones (armor 2) and the wings (armor 4) ask Sets.wears themselves. */
final class AngelSet extends SetPower {
    private static final int GOLD = 0xFFE08A;

    private static boolean stone(LivingEntity e) {
        return e instanceof WkMob m && m.def().voice.contains("stone");
    }

    @Override
    float hit(SetFamily.Blow b, float damage) {
        double above = b.p().getY() - b.target().getY();
        if (above > .5) damage *= 1 + (float) Math.min(.6, above * .12);
        return stone(b.target()) ? damage * 1.15f : damage;
    }

    @Override
    void landed(SetFamily.Blow b, float damage) {
        if (!b.first() || !b.strong()) return;
        ServerPlayer p = b.p();
        if (b.level() >= 2 && b.f().waiting.removeIf(w -> w.due() - b.f().now <= 160)) Strike.say(p, Strike.top(p), "WIPED AWAY", GOLD, .8f);
        if (b.level() >= 3) {
            Vec3 look = Strike.flat(p.getLookAngle());
            for (LivingEntity e : Strike.cone(p, 6, 100)) if (Strike.foe(p, e)) Strike.push(e, look.scale(1.25).add(0, .35, 0));
            Strike.puff(p, p.getEyePosition().add(look.scale(1.5)), ParticleTypes.CLOUD, 14, .5, .15);
            Strike.sound(p, p.position(), SoundEvents.BREEZE_SHOOT, .8f, 1);
        }
        if (b.level() >= 4 && airborne(p)) {
            Vec3 v = p.getDeltaMovement();
            Fx.launch(p, new Vec3(v.x, .8, v.z));
            Strike.later(p, 2, now -> now.fallDistance = -6);
        }
        if (b.level() >= 5) {
            LivingEntity t = b.target();
            float plain = b.plain();
            Strike.later(p, 8, now -> {
                Vis.pillar(now.serverLevel(), t.position(), .8f, 16, GOLD, 10);
                Strike.sound(now, t.position(), SoundEvents.BEACON_ACTIVATE, .7f, 1.8f);
                if (t.isAlive()) Strike.spell(now, t, plain * .7f);
            });
        }
    }

    @Override
    float hurt(Fighter f, ServerPlayer p, ItemStack s, DamageSource source, float amount, int level) {
        if (level < 2 || by(source) == null || f.waiting.size() >= 6) return amount;
        f.delay(amount / 3, source, 160);
        return amount * 2 / 3;
    }

    @Override
    void worn(Fighter f, ServerPlayer p, int level) {
        if (home(p, "false_heaven")) Effects.hold(f, 1);
        if (level >= 5 && airborne(p) && f.now % 20 == 0 && p.getHealth() < p.getMaxHealth()) p.heal(1);
    }

    @Override
    float guard(Fighter f, ServerPlayer p, DamageSource source, float amount, int level) {
        if (level >= 3 && source.is(DamageTypeTags.IS_FALL)) return 0;
        if (by(source) == null) return amount;
        long last = f.bag("angel hit", () -> -999L);
        f.bag.put("angel hit", f.now);
        if (f.now - last < 200) return amount;
        Strike.puff(p, p.position().add(0, 1, 0), ParticleTypes.END_ROD, 10, .4, .05);
        return amount * .5f;
    }
}
