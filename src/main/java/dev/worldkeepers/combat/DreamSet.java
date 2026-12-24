package dev.worldkeepers.combat;

import dev.worldkeepers.core.Fx;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** World 6. The Dream Lantern tells of a click with the signal used:sleeping_kingdom:dream_lantern. */
final class DreamSet extends SetPower {
    static final String CLICK = "used:sleeping_kingdom:dream_lantern";
    private static final int LILAC = 0xB7A3FF;

    /** A dream of the player, only to look at. */
    private static void copy(ServerPlayer p, int side) {
        Vec3 at = p.position().add(Vec3.directionFromRotation(0, p.getYRot() + side).scale(1.3));
        Helper h = new Helper(p, at);
        h.look("player:" + p.getUUID());
        h.tint(0x70B7A3FF);
        h.passive = h.still = true;
        h.life = 9;
        h.toughness(1000);
        p.level().addFreshEntity(h);
        h.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
    }

    @Override
    float hit(SetFamily.Blow b, float damage) {
        Fighter f = b.f();
        if (b.level() < 2 || f.now >= f.bag("dream click", () -> 0L)) return damage;
        f.bag.put("dream click", 0L);
        SetFamily.word(b, "x2!", LILAC);
        return damage * 2;
    }

    @Override
    void landed(SetFamily.Blow b, float damage) {
        ServerPlayer p = b.p();
        int copies = b.level() >= 4 ? 2 : 1;
        for (int i = 0; i < copies; i++) {
            int n = i;
            if (b.first() && ready(b.f(), "copy" + i, 8)) copy(p, i == 0 ? 90 : -90);
            Strike.later(p, 5 + n * 3, now -> {
                if (b.target().isAlive()) Strike.hurt(now, b.target(), damage * .2f);
            });
        }
        if (b.level() < 5 || !b.first() || !b.strong() || !ready(b.f(), "dream bell", 160)) return;
        Vis.ring(p.serverLevel(), b.target().position().add(0, .1, 0), 6, LILAC, 16);
        Strike.sound(p, b.target().position(), SoundEvents.BELL_BLOCK, 1, .7f);
        for (LivingEntity e : Strike.around(p, b.target().position(), 6)) if (!Sets.big(e)) {
            Strike.stun(e, 60);
            Fx.popup(p.serverLevel(), Strike.top(e), "Zzz", LILAC, .9f);
        }
    }

    @Override
    void beat(Fighter f, ServerPlayer p, ItemStack s, LivingEntity dead, int level) {
        if (level < 3) return;
        for (LivingEntity e : Strike.around(p, dead.position(), 7)) {
            if (e == dead) continue;
            Sets.weaken(e, 100);
            Fx.popup(p.serverLevel(), Strike.top(e), "NIGHTMARE", LILAC, .8f);
        }
    }

    @Override
    void signal(Fighter f, ServerPlayer p, String id) {
        if (!id.equals(CLICK)) return;
        f.bag.put("dream click", f.now + 200);
        if (!Sets.wears(p, "sleeping_kingdom", 3)) return;
        f.bag.put("dream fall", f.now + 60);
        if (Sets.wears(p, "sleeping_kingdom", 4) && ready(f, "dream safe", 600)) {
            f.bag.put("dream safe until", f.now + 40);
            Vis.orb(p.serverLevel(), p.position().add(0, 1, 0), 1.3f, LILAC, 40);
        }
    }

    @Override
    void worn(Fighter f, ServerPlayer p, int level) {
        // Whoever has not been hit and is not close has heard nothing.
        if (f.now % 5 == 0 && !f.fighting()) for (Mob m : p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(24), m -> m.getTarget() == p && m.getLastHurtByMob() != p && m.distanceTo(p) > 7 && !Sets.big(m))) m.setTarget(null);
        if (level >= 2 && (p.isSleepingLongEnough())) f.bag.put("dream slept", true);
        else if (level >= 2 && !p.isSleeping() && f.bag.remove("dream slept") != null) {
            Strike.effect(p, MobEffects.ABSORPTION, 24000, 0);
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("You slept well: two extra hearts."), true);
        }
        long until = f.bag("dream fall", () -> 0L);
        if (level < 3 || until == 0) return;
        if (airborne(p) && p.fallDistance > .4) {
            Strike.effect(p, MobEffects.SLOW_FALLING, 10, 0);
            f.bag.put("dream fall", f.now + 5);
        } else if (f.now > until) f.bag.put("dream fall", 0L);
    }

    @Override
    float guard(Fighter f, ServerPlayer p, DamageSource source, float amount, int level) {
        if (level >= 4 && f.now < f.bag("dream safe until", () -> 0L)) return nothing(p);
        if (level >= 5 && saves(p, source, amount, "dream", 12000)) {
            p.setHealth(p.getMaxHealth() / 2);
            Strike.say(p, Strike.top(p), "ONLY A DREAM", LILAC, 1.4f);
            Strike.sound(p, p.position(), SoundEvents.TOTEM_USE, .7f, 1.5f);
            Vis.ring(p.serverLevel(), p.position().add(0, .1, 0), 5, LILAC, 20);
            return nothing(p);
        }
        // Mares and ghosts, in their own world.
        return home(p, "sleeping_kingdom") && by(source) instanceof dev.worldkeepers.mob.WkMob m && m.contentId().matches(".*(mare|ghost|spirit).*") ? amount * .7f : amount;
    }
}
