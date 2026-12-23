package dev.worldkeepers.combat;

import com.google.gson.JsonObject;
import dev.worldkeepers.core.Hooks;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Every attack leaves a dream of itself. */
final class Somnium extends Family {
    private record Doze(Helper body, Vec3 at, float full, float dmg) {}

    Somnium(JsonObject json) {
        super(json, "ZZZ!", "SWEET DREAMS!", "AGAIN!", "FLUMP!");
        String third = "Every third swing stays hanging in the air. It falls when an enemy walks into it, or when you swing again.";
        does(Type.SWORD, third);
        does(Type.GREATSWORD, third);
        does(Type.BOW, "One second after a full draw a second arrow takes the same path. It ignores the first thing in its way.");
        does(Type.STAFF, "The big spell leaves a dozing double. Cast again somewhere else and it repeats its spell.");
        does(Type.DAGGERS, "A dash leaves a copy of you that enemies attack. As it fades it stabs them from behind.");
        does(Type.HAMMER, "Two seconds after a slam the same slam lands again, as heavy as the blows you blocked.");
        does(Type.CATALYST, "Calls a bolster that copies your hits from the far side of the target.");
    }

    /** The sleep mask doubles the next copy. */
    private static int life(ServerPlayer p, int ticks) {
        Fighter f = Fighter.of(p);
        return CombatSystem.has(p, "sleeping_kingdom:sleep_mask") && f.still(60) ? ticks * 2 : ticks;
    }

    private static void copied(ServerPlayer p) {
        Hooks.signal(p, "sleeping_kingdom:nod");
        if (CombatSystem.has(p, "museum:house_uniform")) Fighter.of(p).freeSkill = true;
    }

    @Override
    boolean swing(ServerPlayer p, ItemStack s, Type t, int step, boolean heavy) {
        List<Strike.Going> hanging = Fighter.of(p).bag("hanging", ArrayList::new);
        hanging.removeIf(g -> g.over);
        if (!heavy) {
            // The flag is read by the copy itself, which then falls.
            Fighter.of(p).bag.put("fall", Fighter.of(p).now);
            return false;
        }
        long made = Fighter.of(p).now;
        float dmg = CombatSystem.damage(s) * t.power * 1.2f, yaw = p.getYRot(), r = t == Type.GREATSWORD ? 3.4f : 2.7f;
        Vec3 at = p.getEyePosition().add(0, -.4, 0), front = p.position().add(Strike.flat(p.getLookAngle()).scale(1.9)).add(0, 1, 0);
        int times = life(p, 160) / 4;
        Strike.Going[] self = new Strike.Going[1];
        self[0] = Strike.going(p, front, times, 4, (now, i) -> {
            if (i % 2 == 0) Vis.slash(now.serverLevel(), at, yaw, 0, 84, r, 170, bright, 9);
            boolean falls = i > 2 && (Fighter.of(now).bag("fall", () -> 0L) > made || Strike.nearest(now, front, 1.7) != null);
            if (!falls) return;
            self[0].over = true;
            Vis.slash(now.serverLevel(), at, yaw, 0, 90, r + .5f, 200, 0xFFFFFF, 7);
            for (LivingEntity e : Strike.around(now, front, r * .85)) if (Strike.hurt(now, e, dmg)) Strike.push(e, new Vec3(0, -.3, 0));
            Strike.feel(now, front, 2, false);
            Strike.say(now, front.add(0, 1.4, 0), "AGAIN!", bright, 1);
            copied(now);
        });
        hanging.add(self[0]);
        return false;
    }

    @Override
    void shot(ServerPlayer p, ItemStack s, Type t, Shot shot, boolean full) {
        if (!full) return;
        Vec3 from = shot.position(), v = shot.getDeltaMovement();
        float dmg = shot.damage;
        Vis.orb(p.serverLevel(), from.add(v.normalize().scale(.6)), .2f, bright, 20);
        Strike.later(p, 20, now -> {
            Shot b = Moves.arrow(now, (Weapon) s.getItem(), dmg, 1);
            b.real = false;
            b.skip = 1;
            b.setPos(from);
            b.fly(v);
            b.onHit = (x, e) -> Strike.say(now, Strike.top(e), "AGAIN!", bright, .8f);
            now.level().addFreshEntity(b);
            Strike.sound(now, from, SoundEvents.ARROW_SHOOT, .6f, .7f);
            copied(now);
        });
    }

    @Override
    boolean cast(ServerPlayer p, ItemStack s, Vec3 at, float full, float dmg) {
        Fighter f = Fighter.of(p);
        Weapon w = (Weapon) s.getItem();
        Doze old = (Doze) f.bag.remove("doze");
        if (old != null && old.body.isAlive()) {
            if (old.body.distanceTo(p) > 3) {
                LivingEntity t = Strike.nearest(p, old.body.position(), 18);
                Vec3 to = t != null ? t.getBoundingBox().getCenter() : at.add(0, 1, 0);
                Shot b = new Shot(p, Shot.ORB, bright, .4f + old.full * .5f);
                b.setPos(old.body.getEyePosition());
                b.real = false;
                b.kind = DamageTypes.INDIRECT_MAGIC;
                b.damage = old.dmg;
                b.homing = t;
                b.onEnd = (x, end) -> {
                    if (x.owner() != null) Moves.burst(x.owner(), this, end, 2 + old.full * 1.4f, old.dmg * .7f, x.seen);
                };
                b.shoot(to.subtract(b.position()), 1.1f);
                p.level().addFreshEntity(b);
                Strike.say(p, Strike.top(old.body), "...AGAIN", bright, .9f);
                copied(p);
            }
            old.body.home();
        }
        Helper body = ghost(p, p.position(), 0xA0FFFFFF, life(p, 400));
        body.onTick = h -> {
            if (h.tickCount % 24 == 0) Strike.say(p, Strike.top(h), "z", bright, .6f);
        };
        f.bag.put("doze", new Doze(body, at, full, dmg));
        Moves.ball(p, s, w, dmg, full);
        return true;
    }

    /** A see-through copy of the player that does nothing by itself. */
    static Helper ghost(ServerPlayer p, Vec3 at, int tint, int life) {
        Helper h = new Helper(p, at);
        h.look("player:" + p.getUUID());
        h.tint(tint);
        h.passive = h.still = true;
        h.life = life;
        h.size(1.35f);
        h.toughness(1000);
        Fighter.of(p).helpers.add(h);
        p.level().addFreshEntity(h);
        return h;
    }

    @Override
    void dashed(ServerPlayer p, ItemStack s, Type t, Vec3 from, Vec3 to, List<LivingEntity> through) {
        float dmg = CombatSystem.damage(s) * 1.6f;
        Helper h = ghost(p, from, 0xB0FFFFFF, life(p, 50));
        h.passive = false;
        h.power = 0;
        h.range = 0;
        h.taunt = 9;
        h.onEnd = x -> {
            LivingEntity e = Strike.nearest(p, x.position(), 5);
            if (e == null || !Strike.hurt(p, e, dmg)) return;
            Vec3 back = e.position().subtract(Strike.flat(e.getLookAngle()).scale(1.2)).add(0, 1, 0);
            Vis.slash(p.serverLevel(), back, e.getYRot(), 0, 30, 1.6f, 160, bright, 7);
            Strike.say(p, Strike.top(e), "FROM BEHIND", bright, 1);
            Strike.feel(p, e.position(), 1, true);
            copied(p);
        };
    }

    @Override
    void slam(ServerPlayer p, ItemStack s, Vec3 at, float r, int charge, float dmg) {
        Vis.disc(p.serverLevel(), at.add(0, .06, 0), r, bright, life(p, 40));
        Strike.later(p, life(p, 40), now -> {
            for (LivingEntity e : Strike.around(now, at, r + .3)) if (Strike.hurt(now, e, dmg)) Strike.push(e, new Vec3(0, .4, 0));
            Vis.ring(now.serverLevel(), at.add(0, .1, 0), r + 1, bright, 12);
            Strike.puff(now, at.add(0, .3, 0), ParticleTypes.CLOUD, 20, r * .3, .05);
            Strike.sound(now, at, SoundEvents.MACE_SMASH_GROUND, 1, .7f);
            Strike.feel(now, at, 2, charge > 0);
            Strike.say(now, at.add(0, 1.8, 0), "FLUMP!", bright, 1.2f);
            copied(now);
        });
    }

    @Override
    void summon(ServerPlayer p, ItemStack s, Helper h) {
        h.look("mob:worldkeepers:helper_bolster");
        h.power *= 1.2f;
        h.every = 30;
    }

    @Override
    void landed(ServerPlayer p, ItemStack s, Type t, LivingEntity target, float damage, boolean heavy) {
        if (t != Type.CATALYST) return;
        Helper h = Moves.companion(p);
        if (h == null) return;
        Vec3 far = Strike.ground(p.serverLevel(), target.position().add(Strike.flat(target.position().subtract(p.position())).scale(1.6)).add(0, 1, 0));
        Strike.later(p, 5, now -> {
            if (!h.isAlive() || !target.isAlive()) return;
            h.teleportTo(far.x, far.y, far.z);
            h.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
            h.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            h.strike(now, target, 1.2f);
            copied(now);
        });
    }

    @Override
    void small(ServerPlayer p, Vec3 at, LivingEntity target, float dmg) {
        Vis.orb(p.serverLevel(), at.add(0, .8, 0), .35f, bright, 18);
        Strike.later(p, 16, now -> {
            for (LivingEntity e : Strike.around(now, at, 1.8)) Strike.hurt(now, e, dmg * .8f);
            Vis.ring(now.serverLevel(), at.add(0, .1, 0), 1.9f, bright, 7);
        });
    }
}
