package dev.worldkeepers.combat;

import dev.worldkeepers.core.Fx;
import dev.worldkeepers.mob.WkMob;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Scythe, gauntlets, flail and cannon. */
final class Heavy {
    static final int SHELLS = 4;

    private Heavy() {}

    // ---- scythe

    /** Up to twice the damage on whoever is nearly done. */
    static float reap(LivingEntity e) {
        return 1 + Math.clamp(1 - e.getHealth() / e.getMaxHealth(), 0, 1) * (light(e) ? 1 : .4f);
    }

    static void reaped(ServerPlayer p, LivingEntity dead) {
        p.heal(2);
        Vec3 at = dead.getBoundingBox().getCenter();
        Vis.beam(p.serverLevel(), at, p.getBoundingBox().getCenter(), .12f, 0xBFF5DC, 8);
        Strike.puff(p, at, ParticleTypes.SOUL, 6, .2, .04);
        Strike.sound(p, at, SoundEvents.SOUL_ESCAPE.value(), 1, .9f);
    }

    static void haul(ServerPlayer p, ItemStack s, Weapon w) {
        Vec3 look = Strike.flat(p.getLookAngle()), at = p.position().add(look.scale(1.8));
        Vis.slash(p.serverLevel(), p.getEyePosition().add(0, -.6, 0), p.getYRot(), 0, 180, 8, 120, w.family.bright, 9);
        Strike.sound(p, p.position(), SoundEvents.TRIDENT_RIPTIDE_1.value(), .7f, .7f);
        p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        int n = 0;
        for (LivingEntity e : Strike.cone(p, 9, 100)) {
            Strike.hurt(p, e, CombatSystem.damage(s) * .5f);
            Vec3 way = at.subtract(e.position());
            Strike.push(e, way.scale(.2).add(0, .22, 0));
            Strike.effect(e, net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 40, 1);
            n++;
        }
        if (n > 0) Strike.feel(p, at, 2, false);
        if (n > 2) Strike.say(p, at.add(0, 2, 0), "COME HERE", w.family.bright, 1);
    }

    // ---- gauntlets

    /** Small and free enough to be picked up. */
    static boolean light(LivingEntity e) {
        return !(e instanceof WkMob m && !m.kind().equals("mob")) && e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) < .7 && e.getBbWidth() < 1.8 && e.getBbHeight() < 3.2;
    }

    static void flurry(ServerPlayer p, LivingEntity e) {
        Fighter f = Fighter.of(p);
        long[] c = f.bag("flurry", () -> new long[2]);
        c[0] = f.now - c[1] > 30 ? 1 : c[0] + 1;
        c[1] = f.now;
        if (c[0] < 10) return;
        c[0] = 0;
        Strike.push(e, Strike.flat(p.getLookAngle()).scale(1.5).add(0, .55, 0));
        Strike.hurt(p, e, CombatSystem.damage(p.getMainHandItem()));
        Strike.stun(e, 25);
        Strike.say(p, Strike.top(e), "K.O.!", 0xFFE066, 1.4f);
        Strike.feel(p, e.position(), 3, true);
    }

    static void grab(ServerPlayer p, ItemStack s, Weapon w) {
        Fighter f = Fighter.of(p);
        if (f.bag.get("held") != null) {
            toss(p, s, w);
            return;
        }
        p.getCooldowns().addCooldown(w, 14);
        p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        if (!(Strike.aim(p, 4.2) instanceof EntityHitResult h) || !(h.getEntity() instanceof LivingEntity e)) {
            Strike.sound(p, p.position(), SoundEvents.PLAYER_ATTACK_NODAMAGE, .6f, 1.4f);
            return;
        }
        p.getCooldowns().addCooldown(w, 40);
        if (!light(e)) {
            p.getCooldowns().addCooldown(w, 50);
            Strike.hit(p, e, s, CombatSystem.damage(s) * 1.3f, true, p, DamageTypes.PLAYER_ATTACK);
            Strike.stun(e, 15);
            Fx.push(p, new Vec3(0, .7, 0).subtract(Strike.flat(p.getLookAngle()).scale(.25)));
            Blows.later(p, 1, now -> now.fallDistance = -10);
            Strike.say(p, Strike.top(e), "UPPERCUT!", w.family.bright, 1.2f);
            Strike.feel(p, e.position(), 3, true);
            return;
        }
        f.bag.put("held", e);
        Strike.sound(p, e.position(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1, .7f);
        Strike.say(p, Strike.top(e), "GOTCHA", w.family.bright, .9f);
        Strike.going(p, p.position(), 60, 1, (now, i) -> {
            if (f.bag.get("held") != e) return;
            if (!e.isAlive() || e.level() != now.level() || now.getMainHandItem().getItem() != w || i == 59) {
                f.bag.remove("held");
                return;
            }
            Vec3 to = now.getEyePosition().add(Strike.flat(now.getLookAngle()).scale(.9)).add(0, .1, 0);
            e.teleportTo(to.x, to.y, to.z);
            e.setDeltaMovement(Vec3.ZERO);
            e.fallDistance = 0;
            if (i % 10 == 0) Strike.stun(e, 14);
        });
    }

    /** Throws whoever is held. False: nobody is. */
    static boolean toss(ServerPlayer p, ItemStack s, Weapon w) {
        if (!(Fighter.of(p).bag.remove("held") instanceof LivingEntity e) || !e.isAlive()) return false;
        Vec3 dir = p.getLookAngle();
        float dmg = CombatSystem.damage(s) * 2;
        Fx.launch(e, dir.scale(1.9).add(0, .25, 0));
        Strike.sound(p, p.position(), SoundEvents.GOAT_LONG_JUMP, 1, .8f);
        Strike.say(p, Strike.top(e), "YEET", w.family.bright, 1);
        Strike.going(p, p.position(), 22, 1, (now, i) -> {
            if (!e.isAlive() || Fighter.of(now).bag.get("tossed" + e.getId()) != null && i > 0) return;
            List<LivingEntity> met = Strike.around(now, e.getBoundingBox().getCenter(), 1.6);
            met.remove(e);
            boolean stop = i > 2 && (e.horizontalCollision || e.onGround() || e.getDeltaMovement().horizontalDistance() < .15);
            if (met.isEmpty() && !stop) return;
            Fighter.of(now).bag.put("tossed" + e.getId(), true);
            Vec3 at = e.position();
            Strike.hurt(now, e, dmg);
            for (LivingEntity o : met) {
                Strike.hurt(now, o, dmg);
                Strike.push(o, Strike.flat(dir).scale(.8).add(0, .35, 0));
            }
            Vis.ring(now.serverLevel(), at.add(0, .1, 0), 2.6f, w.family.bright, 8);
            Strike.feel(now, at, 3, !met.isEmpty());
            if (!met.isEmpty()) Strike.say(now, at.add(0, 2, 0), met.size() > 2 ? "STRIKE!" : "BONK!", 0xFFE066, 1.3f);
        });
        Strike.later(p, 23, now -> Fighter.of(now).bag.remove("tossed" + e.getId()));
        return true;
    }

    // ---- flail

    static void whirl(ServerPlayer p, ItemStack s, Weapon w, int ticks) {
        int every = ticks < 24 ? 8 : ticks < 60 ? 6 : 5;
        if (ticks < 6 || ticks % every != 0) return;
        float full = Math.min(1, ticks / 60f), r = 2.8f + full * 1.2f;
        Vis.slash(p.serverLevel(), p.position().add(0, 1.1, 0), p.getYRot() + ticks * 47, 0, 0, r, 300, w.family.bright, every + 2);
        Strike.sound(p, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, .5f, .6f + full * .6f);
        int n = 0;
        for (LivingEntity e : Strike.around(p, p.position().add(0, 1, 0), r)) {
            if (!Strike.hit(p, e, s, CombatSystem.damage(s) * w.type.power * (.32f + .16f * full), false, p, DamageTypes.PLAYER_ATTACK)) continue;
            Strike.push(e, Strike.flat(e.position().subtract(p.position())).scale(.22).add(0, .06, 0));
            n++;
        }
        if (n > 0) Strike.feel(p, p.position(), 1, false);
    }

    static void hurl(ServerPlayer p, ItemStack s, Weapon w, int ticks) {
        if (ticks < 6) return;
        float full = Math.min(1, ticks / 60f);
        p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        Fighter.of(p).ready = Fighter.of(p).now + 12;
        Shot b = new Shot(p, Shot.ORB, w.family.bright, .7f);
        b.damage = CombatSystem.damage(s) * w.type.power * (1 + full);
        b.heavy = true;
        b.life = 9;
        b.shoot(p.getLookAngle(), 1.6f);
        w.family.shot(p, s, w.type, b, full >= 1);
        var tick = b.onTick;
        var end = b.onEnd;
        var hit = b.onHit;
        b.onTick = now -> {
            tick.accept(now);
            ServerPlayer o = now.owner();
            if (o != null) Vis.beam(o.serverLevel(), o.getEyePosition().add(0, -.4, 0), now.position(), .09f, 0x9A9AA6, 2);
        };
        b.onHit = (shot, e) -> {
            hit.accept(shot, e);
            ServerPlayer o = shot.owner();
            if (o == null) return;
            Vec3 way = o.position().subtract(e.position());
            if (light(e)) Strike.push(e, way.scale(.21).add(0, .25, 0));
            else pull(o, e.position());
            Strike.stun(e, 16);
            Strike.sound(o, e.position(), SoundEvents.CHAIN_PLACE, 1, .7f);
        };
        // The end of its life is not a wall.
        b.onEnd = (shot, at) -> {
            end.accept(shot, at);
            ServerPlayer o = shot.owner();
            if (o == null || !shot.seen.isEmpty() || shot.life <= 0) return;
            pull(o, at);
            Strike.sound(o, at, SoundEvents.CHAIN_PLACE, 1, .9f);
        };
        Strike.sound(p, p.position(), SoundEvents.TRIDENT_THROW.value(), 1, .7f);
        Moves.fly(p, s, b, full >= 1);
    }

    private static void pull(ServerPlayer p, Vec3 to) {
        Vec3 way = to.subtract(p.position());
        if (way.length() < 2) return;
        Fx.launch(p, way.normalize().scale(Math.min(1.7, .5 + way.length() * .12)).add(0, .28, 0));
        Blows.later(p, 1, now -> now.fallDistance = -8);
    }

    // ---- cannon

    private static List<Integer> shells(ItemStack s) {
        return new ArrayList<>(s.getOrDefault(CombatSystem.SHELLS, List.of(1, 1, 1, 1)));
    }

    static void fire(ServerPlayer p, ItemStack s, Weapon w, float dmg) {
        List<Integer> in = shells(s);
        if (in.isEmpty()) {
            Strike.sound(p, p.position(), SoundEvents.DISPENSER_FAIL, .7f, 1.5f);
            Strike.say(p, p.getEyePosition().add(p.getLookAngle().scale(1.5)), "CLICK", 0xC8C8C8, .7f);
            return;
        }
        boolean hot = in.removeFirst() == 2;
        s.set(CombatSystem.SHELLS, List.copyOf(in));
        Vec3 look = p.getLookAngle(), mouth = p.getEyePosition().add(look.scale(1.2)).add(0, -.2, 0);
        Shot b = new Shot(p, Shot.ORB, hot ? 0xFF8A3A : w.family.bright, hot ? .62f : .46f);
        b.kind = DamageTypes.ARROW;
        b.damage = dmg * (hot ? 1.5f : 1);
        b.heavy = true;
        b.gravity(.03f);
        b.life = 60;
        b.shoot(look, 2f);
        b.onEnd = (shot, at) -> {
            ServerPlayer o = shot.owner();
            if (o != null) Moves.burst(o, w.family, at, hot ? 3.4f : 2.4f, shot.damage * .6f, shot.seen);
        };
        w.family.shot(p, s, w.type, b, hot);
        Moves.fly(p, s, b, hot);
        // Straight down it is a jump, straight ahead a step back.
        Vec3 kick = look.scale(hot ? -1.05 : -.8), v = p.getDeltaMovement();
        Fx.launch(p, new Vec3(v.x * .6 + kick.x * .75, look.y < -.5 ? kick.y * 1.15 : Math.max(v.y, kick.y * .5 + .08), v.z * .6 + kick.z * .75));
        if (look.y < -.5) Blows.later(p, 1, now -> now.fallDistance = -14);
        Strike.puff(p, mouth, ParticleTypes.CAMPFIRE_COSY_SMOKE, 4, .08, .02);
        Strike.puff(p, mouth, ParticleTypes.FLAME, hot ? 16 : 7, .12, .08);
        Strike.sound(p, mouth, SoundEvents.GENERIC_EXPLODE.value(), .6f, hot ? 1.1f : 1.6f);
        Strike.sound(p, mouth, SoundEvents.FIREWORK_ROCKET_BLAST, 1, .6f);
        Fx.shake(p.serverLevel(), p.position(), 4, .8f, 6);
    }

    /** Clicking too early, or just holding the button, spoils the beat. */
    static void early(ServerPlayer p) {
        Fighter.of(p).bag("loaded", () -> new long[]{-99, 0})[1] = 1;
    }

    /** The beat: a shell takes 9 ticks. One clean click within the next five loads a hot one. */
    static void load(ServerPlayer p, ItemStack s, Weapon w) {
        List<Integer> in = shells(s);
        if (in.size() >= SHELLS) {
            w.family.tap(p, s);
            return;
        }
        Fighter f = Fighter.of(p);
        long[] last = f.bag("loaded", () -> new long[]{-99, 0});
        boolean hot = last[1] == 0 && f.now - last[0] >= 9 && f.now - last[0] <= 14;
        last[0] = f.now;
        last[1] = 0;
        f.ready = Math.max(f.ready, f.now + 7);
        in.add(hot ? 2 : 1);
        s.set(CombatSystem.SHELLS, List.copyOf(in));
        p.getCooldowns().addCooldown(w, 9);
        Strike.sound(p, p.position(), hot ? SoundEvents.NOTE_BLOCK_BELL.value() : SoundEvents.CROSSBOW_LOADING_MIDDLE.value(), .9f, hot ? .8f + in.size() * .2f : 1);
        Strike.sound(p, p.position(), SoundEvents.IRON_DOOR_CLOSE, .3f, 1.8f);
        if (hot) {
            Strike.say(p, p.getEyePosition().add(p.getLookAngle().scale(1.6)).add(0, -.3, 0), "HOT!", 0xFF8A3A, .8f);
            Strike.puff(p, p.getEyePosition().add(p.getLookAngle()), ParticleTypes.FLAME, 6, .1, .02);
        }
    }
}
