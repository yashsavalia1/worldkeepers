package dev.worldkeepers.combat;

import dev.worldkeepers.core.Fx;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** World 5. Five seconds of running are full speed. */
final class RunnerSet extends SetPower {
    private static final int DUST = 0xE8C48A, FULL = 100;

    private static int speed(Fighter f) {
        return f.bag("runner", () -> 0);
    }

    @Override
    void held(Fighter f, ServerPlayer p, ItemStack s, int level) {
        boolean moves = f.speed > .09 && (level >= 4 || !p.isPassenger());
        int now = Math.clamp(speed(f) + (moves ? 1 : f.still(8) || p.isPassenger() ? -10 : 0), 0, FULL);
        f.bag.put("runner", now);
        if (f.now % 5 == 0 && s.getItem() instanceof Weapon w && w.type != Type.HAMMER && w.type != Type.SHIELD) w.family.charge(s, now);
        if (level >= 3 && f.now < f.bag("runner hit", () -> 0L) && p.isSprinting()) f.boost(Attributes.MOVEMENT_SPEED, .15, Operation.ADD_MULTIPLIED_BASE);
    }

    @Override
    float hit(SetFamily.Blow b, float damage) {
        return damage * (1 + .5f * speed(b.f()) / FULL);
    }

    @Override
    void landed(SetFamily.Blow b, float damage) {
        ServerPlayer p = b.p();
        b.f().bag.put("runner hit", b.f().now + 20);
        if (b.level() >= 2 && b.every(3)) Strike.later(p, 4, now -> {
            if (!b.target().isAlive()) return;
            Strike.hurt(now, b.target(), damage);
            Vis.slash(now.serverLevel(), b.target().getBoundingBox().getCenter(), now.getYRot(), 0, 160, 1.6f, 140, DUST, 5);
        });
        if (b.level() < 5 || !b.first() || !b.strong() || speed(b.f()) < FULL) return;
        Vec3 at = Strike.ground(p.serverLevel(), b.target().position().add(0, .5, 0));
        Vis.ring(p.serverLevel(), at.add(0, .1, 0), 4.5f, DUST, 12);
        Fx.shake(p.serverLevel(), at, 12, 1, 9);
        Strike.sound(p, at, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1, .7f);
        for (LivingEntity e : Strike.around(p, at, 4.5)) {
            Strike.hurt(p, e, b.plain() * .5f);
            Strike.stun(e, 24);
        }
    }

    @Override
    void worn(Fighter f, ServerPlayer p, int level) {
        if (level >= 3 && p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(12), e -> e.getBbWidth() > 1.6 && Strike.foe(p, e)).size() > 0) Effects.hold(f, 1);
        if (level >= 4) f.boost(Attributes.STEP_HEIGHT, .5, Operation.ADD_VALUE);
        if (level >= 5 && f.speed > .09 && f.now % 30 == 0 && p.getHealth() < p.getMaxHealth()) p.heal(1);
    }

    @Override
    float guard(Fighter f, ServerPlayer p, DamageSource source, float amount, int level) {
        if (level >= 4 && source.is(DamageTypeTags.IS_FALL)) amount *= .5f;
        return p.isSprinting() || f.speed > .2 ? amount * .75f : amount;
    }
}
