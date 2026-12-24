package dev.worldkeepers.combat;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** World 11. The Helper Bell tells of a ring with the signal used:empty_throne:helper_bell. */
final class RoyalSet extends SetPower {
    static final String BELL = "used:empty_throne:helper_bell";
    private static final int GILT = 0xF0D090;

    @Override
    float hit(SetFamily.Blow b, float damage) {
        if (b.level() >= 2 && b.f().now < b.f().bag("royal proud", () -> 0L)) damage *= 1.2f;
        if (b.level() >= 4 && Sets.big(b.target())) damage *= 1 + .4f * (1 - health(b.target()));
        return home(b.p(), "empty_throne") ? damage * through(b.p(), b.target()) : damage;
    }

    @Override
    void landed(SetFamily.Blow b, float damage) {
        if (!b.first()) return;
        ServerPlayer p = b.p();
        LivingEntity t = b.target();
        Vec3 at = t.getBoundingBox().getCenter();
        Strike.around(p, at, 4.5).stream().filter(e -> e != t).findFirst().ifPresent(e -> {
            Vis.beam(p.serverLevel(), at, e.getBoundingBox().getCenter(), .12f, GILT, 6);
            Strike.hurt(p, e, damage);
        });
        if (b.level() >= 3 && b.every(3)) {
            Shot copy = new Shot(p, Shot.ITEM, GILT, .6f);
            copy.item(b.s());
            copy.real = false;
            copy.ghost = true;
            copy.damage = b.plain() * .6f;
            copy.homing = t;
            copy.life = 30;
            copy.setPos(p.getEyePosition().add(Vec3.directionFromRotation(0, p.getYRot() - 90).scale(1)));
            copy.shoot(at.subtract(copy.position()), 1.2f);
            p.level().addFreshEntity(copy);
        }
        if (b.level() < 5 || !p.isShiftKeyDown()) return;
        List<String> beaten = b.f().bag("royal beaten", ArrayList::new);
        if (beaten.isEmpty()) return;
        int turn = 0;
        for (String look : beaten) {
            Helper h = new Helper(p, Strike.ground(p.serverLevel(), p.position().add(Vec3.directionFromRotation(0, p.getYRot() + 60 + 60 * turn++).scale(2)).add(0, .5, 0)));
            h.look(look);
            h.life = 300;
            h.power = b.plain() * .35f;
            h.toughness(40 + b.plain() * 2);
            h.setTarget(t);
            Moves.appear(p, h);
        }
        beaten.clear();
        Strike.say(p, Strike.top(p), "AT YOUR SERVICE", GILT, 1.1f);
    }

    @Override
    void beat(Fighter f, ServerPlayer p, ItemStack s, LivingEntity dead, int level) {
        if (level >= 2) f.bag.put("royal proud", f.now + 200);
        if (level < 5 || Sets.big(dead)) return;
        List<String> beaten = f.bag("royal beaten", ArrayList::new);
        beaten.add(Strike.look(dead));
        if (beaten.size() > 3) beaten.removeFirst();
    }

    @Override
    void signal(Fighter f, ServerPlayer p, String id) {
        if (!id.equals(BELL) || !Sets.wears(p, "empty_throne", 4)) return;
        f.bag.put("royal safe", f.now + 60);
        Vis.orb(p.serverLevel(), p.position().add(0, 1, 0), 1.3f, GILT, 60);
    }

    @Override
    void worn(Fighter f, ServerPlayer p, int level) {
        if (level < 2) return;
        List<Mob> after = f.now % 5 == 0 || f.now < f.bag("royal unseen", () -> 0L) ? enemies(p) : List.of();
        if (p.isShiftKeyDown() && !after.isEmpty() && f.now >= f.bag("royal unseen", () -> 0L) && rested(p, "royal unseen", 1200)) {
            f.bag.put("royal unseen", f.now + 100);
            Strike.effect(p, MobEffects.INVISIBILITY, 100, 0);
            Strike.puff(p, p.position().add(0, 1, 0), ParticleTypes.POOF, 14, .3, .04);
            Strike.sound(p, p.position(), SoundEvents.ILLUSIONER_MIRROR_MOVE, .8f, 1.4f);
        }
        if (f.now < f.bag("royal unseen", () -> 0L)) after.forEach(m -> m.setTarget(null));
    }

    private static List<Mob> enemies(ServerPlayer p) {
        return p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(20), m -> m.getTarget() == p && m.isAlive());
    }

    @Override
    void dodged(Fighter f, ServerPlayer p, LivingEntity by, int level) {
        if (level < 3 || !ready(f, "royal roll", 40)) return;
        p.heal(2);
        Strike.puff(p, Strike.top(p), ParticleTypes.HEART, 2, .3, 0);
    }

    @Override
    float guard(Fighter f, ServerPlayer p, DamageSource source, float amount, int level) {
        if (level >= 4 && f.now < f.bag("royal safe", () -> 0L)) return nothing(p);
        if (level >= 5 && saves(p, source, amount, "royal", 6000)) {
            p.setHealth(p.getMaxHealth() / 2);
            Strike.say(p, Strike.top(p), "RISE!", GILT, 1.5f);
            Strike.sound(p, p.position(), SoundEvents.TOTEM_USE, .8f, 1);
            Vis.ring(p.serverLevel(), p.position().add(0, .1, 0), 6, GILT, 20);
            return nothing(p);
        }
        return by(source) != null && enemies(p).size() >= 2 ? amount * .5f : amount;
    }
}
