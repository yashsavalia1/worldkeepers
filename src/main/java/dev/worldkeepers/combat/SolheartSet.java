package dev.worldkeepers.combat;

import dev.worldkeepers.core.Fx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** World 4. Heat is kept on the player, the bar under the crosshair shows it. */
final class SolheartSet extends SetPower {
    private static final int HOT = 0xFF8A2A, FULL = 8;

    private static int heat(Fighter f) {
        return f.bag("heat", () -> 0);
    }

    private static void heat(Fighter f, ItemStack s, int now) {
        now = Math.clamp(now, 0, FULL);
        f.bag.put("heat", now);
        // Hammer and shield show what they have blocked there.
        if (s.getItem() instanceof Weapon w && w.type != Type.HAMMER && w.type != Type.SHIELD) w.family.charge(s, now * 100 / FULL);
    }

    @Override
    void held(Fighter f, ServerPlayer p, ItemStack s, int level) {
        if (home(p, "buried_sun") && f.fighting() && f.now % 60 == 0 && heat(f) < FULL - 1) heat(f, s, heat(f) + 1);
    }

    @Override
    void landed(SetFamily.Blow b, float damage) {
        if (b.level() >= 2) b.target().igniteForSeconds(3);
        if (!b.first()) return;
        heat(b.f(), b.s(), heat(b.f()) + 1);
        if (heat(b.f()) < FULL) return;
        heat(b.f(), b.s(), 0);
        burst(b.p(), b.plain() * 2.2f, b.level() >= 4);
        if (b.level() < 5) return;
        ServerPlayer p = b.p();
        Shot wave = new Shot(p, Shot.ORB, HOT, .9f);
        wave.real = false;
        wave.pierce = 99;
        wave.life = 14;
        wave.damage = 0;
        wave.onHit = (shot, e) -> {
            Strike.spell(p, e, b.plain() * 1.6f * through(p, e));
            e.igniteForSeconds(3);
        };
        wave.onTick = shot -> Vis.wall(p.serverLevel(), shot.position().add(0, -1.2, 0), p.getYRot(), 3, 1.8f, HOT, 4);
        wave.shoot(Strike.flat(p.getLookAngle()), .9f);
        p.level().addFreshEntity(wave);
    }

    private static void burst(ServerPlayer p, float damage, boolean blinds) {
        Vec3 at = p.position().add(0, 1, 0);
        Vis.ring(p.serverLevel(), p.position().add(0, .1, 0), 4.5f, HOT, 12);
        Vis.orb(p.serverLevel(), at, 2.4f, HOT, 7);
        Strike.puff(p, at, ParticleTypes.FLAME, 40, 1.2, .08);
        Strike.sound(p, at, SoundEvents.FIRECHARGE_USE, 1, .8f);
        Strike.say(p, Strike.top(p), "FWOOSH!", HOT, 1.3f);
        Fx.shake(p.serverLevel(), at, 8, .5f, 7);
        for (LivingEntity e : Strike.around(p, at, 4.5)) {
            // Not as fire: it hurts burning creatures as well.
            Strike.spell(p, e, e instanceof dev.worldkeepers.mob.WkMob m && m.def().traits.contains("weak:fire") ? damage * 2 : damage);
            e.igniteForSeconds(3);
            if (blinds) blind(e, 40);
        }
    }

    @Override
    float hurt(Fighter f, ServerPlayer p, ItemStack s, DamageSource source, float amount, int level) {
        if (level >= 3 && source.is(DamageTypeTags.IS_FIRE) && ready(f, "heat", 10)) heat(f, s, Math.min(FULL - 1, heat(f) + 2));
        return amount;
    }

    @Override
    void worn(Fighter f, ServerPlayer p, int level) {
        if (level >= 3) p.setTicksFrozen(0);
        if (level < 2 || !p.isOnFire()) return;
        boolean inside = p.isInLava() || p.level().getBlockStates(p.getBoundingBox().inflate(.05)).anyMatch(b -> b.is(BlockTags.FIRE) || b.is(BlockTags.CAMPFIRES) || b.getFluidState().is(FluidTags.LAVA));
        if (!inside) p.clearFire();
    }

    @Override
    float guard(Fighter f, ServerPlayer p, DamageSource source, float amount, int level) {
        boolean fire = source.is(DamageTypeTags.IS_FIRE), ice = source.is(DamageTypeTags.IS_FREEZING);
        if (level >= 5 && (fire || ice) && rested(p, "solheart", 1200)) {
            burst(p, plain(p, "buried_sun") * 2, false);
            return nothing(p);
        }
        if (level >= 4 && by(source) != null) slow(by(source), 40);
        return fire ? amount * .5f : amount;
    }
}
