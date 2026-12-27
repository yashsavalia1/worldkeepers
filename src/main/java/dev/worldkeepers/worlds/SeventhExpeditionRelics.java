package dev.worldkeepers.worlds;

import dev.worldkeepers.combat.*;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Sounds;
import dev.worldkeepers.mob.WkMob;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/** One of each. */
final class SeventhExpeditionRelics {
    private SeventhExpeditionRelics() {}

    private static void add(String id, Power power) {
        Relic.add("seventh_expedition:" + id, power);
    }

    private static void sound(ServerPlayer p, Vec3 at, String id, float pitch) {
        Fx.sound(p.level(), at, Sounds.get("sfx." + id), 1.2f, pitch);
    }

    private static Vec3 flat(Vec3 v) {
        return v.multiply(1, 0, 1).normalize();
    }

    private static float cycle(ItemStack s, float perAttack) {
        Weapon w = (Weapon) s.getItem();
        return Blows.power(s) * perAttack * ((Relic) w.family).cooldown / w.type.pace;
    }

    private static final class Post {
        long until;
        float taken;
        final java.util.Map<LivingEntity, Integer> small = new java.util.HashMap<>();
    }

    private static final class Quote {
        float amount;
        LivingEntity boss;
    }

    static void init() {
        add("crossbar", new Power() {
            private Post post(ServerPlayer p) { return Blows.keep(p, "crossbar", Post::new); }

            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                ServerLevel l = p.serverLevel();
                Vec3 at = Blows.ground(p, p.position().add(flat(p.getLookAngle()).scale(2.5)));
                Post post = post(p);
                post.until = l.getGameTime() + 120;
                post.taken = 0;
                post.small.clear();
                Vis.pillar(l, at, .8f, 3.4f, 0xD0A045, 120);
                Vis.ring(l, at.add(0, .1, 0), 6, 0xD0A045, 16);
                Blows.say(p, at.add(0, 3.6, 0), "HERE. HIT ME.", 0xD0A045, 1.5f);
                sound(p, at, "hit_wood", .7f);
                for (LivingEntity e : Blows.around(p, at, 7)) Blows.push(e, at.subtract(e.position()).normalize().scale(.5));
                Blows.later(p, 120, now -> {
                    float back = Blows.power(s) * 3 + Math.min(post.taken * 2, Blows.power(s) * 3);
                    post.until = 0;
                    for (LivingEntity e : Blows.around(now, at, 6)) {
                        Blows.hurt(now, e, post.small.getOrDefault(e, 0) >= 5 ? cycle(s, Type.HAMMER.power) * 2 : back);
                        Blows.push(e, e.position().subtract(at).normalize().scale(.9).add(0, .4, 0));
                    }
                    post.small.clear();
                    Vis.ring(now.serverLevel(), at.add(0, .1, 0), 7, 0xFFD890, 14);
                    Blows.say(now, at.add(0, 3, 0), "RETURNED", 0xFFD890, 1.9f);
                    Blows.feel(now, at, 3, true);
                });
                return true;
            }

            @Override
            public float hurt(ServerPlayer p, ItemStack s, DamageSource source, float amount) {
                Post post = post(p);
                if (post.until <= p.level().getGameTime()) return amount;
                post.taken += amount * .7f;
                if (source.getEntity() instanceof WkMob m && m.def().boss() && amount <= p.getMaxHealth() * .25f) post.small.merge(m, 1, Integer::sum);
                return amount * .3f;
            }
        });
        add("both_sides", new Power() {
            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                ServerLevel l = p.serverLevel();
                LivingEntity left = Blows.aim(p, 20);
                if (left == null) left = Blows.around(p, p.position(), 14).stream().min(Comparator.comparingDouble(p::distanceToSqr)).orElse(null);
                if (left == null) { Blows.say(p, p.getEyePosition().add(p.getLookAngle()), "NOBODY? BOTH AGREE.", 0xE8762C, 1); return false; }
                LivingEntity a = left, b = Blows.around(p, left.position(), 14).stream().filter(e -> e != a).max(Comparator.comparingDouble(a::distanceToSqr)).orElse(null);
                Vec3 middle = b == null ? a.position() : a.position().add(b.position()).scale(.5);
                for (LivingEntity e : b == null ? List.of(a) : List.of(a, b)) {
                    Vis.beam(l, p.getEyePosition().add(0, -.4, 0), e.getBoundingBox().getCenter(), .18f, e == a ? 0x74787A : 0xE8762C, 22);
                    Blows.stun(e, 34);
                    Blows.push(e, new Vec3(0, .55, 0));
                }
                sound(p, p.position(), "clank", 1);
                Blows.repeat(p, 3, 8, (now, i) -> Blows.say(now, middle.add(0, 2.6, 0), List.of("ONE", "TWO", "THREE!").get(i), 0xE8762C, 1 + i * .4f));
                Blows.later(p, 13, now -> { if (b != null) for (LivingEntity e : List.of(a, b)) if (e.isAlive()) Blows.push(e, middle.subtract(e.position()).scale(.32).add(0, .15, 0)); });
                Blows.later(p, 19, now -> {
                    if (b == null) Blows.hurt(now, a, Blows.power(s) * 4.5f);
                    else for (LivingEntity e : Blows.around(now, middle, 3.5)) Blows.hurt(now, e, Blows.power(s) * (e == a || e == b ? 4 : 2));
                    Vis.ring(now.serverLevel(), middle.add(0, .1, 0), 4.5f, 0xE8762C, 12);
                    Blows.feel(now, middle, 3, true);
                });
                return true;
            }
        });
        add("line_six", new Power() {
            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                Vec3 at = Blows.spot(p, 26);
                Vis.disc(p.serverLevel(), at.add(0, .06, 0), 4, 0xFF7A2A, 40);
                Vis.pillar(p.serverLevel(), at, .3f, 9, 0xFF7A2A, 40);
                sound(p, at, "steam", 1.4f);
                Blows.fling(p, flat(p.getLookAngle()).scale(-1.3).add(0, .55, 0), true);
                Blows.later(p, 18, a -> Blows.repeat(a, 7, 4, (now, i) -> {
                    double turn = i * 2.4;
                    Vec3 from = at.add(Math.sin(turn) * 9, 9, Math.cos(turn) * 9);
                    Vis.beam(now.serverLevel(), from, at, .12f, 0xE8762C, 8);
                    for (LivingEntity e : Blows.around(now, at, 4)) Blows.hurt(now, e, Blows.power(s) * .9f);
                    sound(now, at, "string", .9f + i * .06f);
                    if (i == 6) Blows.say(now, at.add(0, 3, 0), "ALL SEVEN", 0xE8762C, 1.5f);
                }));
                return true;
            }
        });
        add("governor", new Power() {
            private long[] spin(ServerPlayer p) { return Blows.keep(p, "governor", () -> new long[1]); }

            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                spin(p)[0] = p.level().getGameTime() + 100;
                Blows.effect(p, MobEffects.DAMAGE_RESISTANCE, 100, 0);
                Blows.repeat(p, 25, 4, (now, i) -> {
                    float r = 2 + i * .16f;
                    now.setDeltaMovement(now.getDeltaMovement().multiply(.9, 1, .9));
                    for (int b = 0; b < 3; b++) { double a = i * .9 + b * Math.PI * 2 / 3; Vis.orb(now.serverLevel(), now.position().add(Math.sin(a) * r, 1.1, Math.cos(a) * r), .55f, b == 0 ? 0xE8762C : 0x74787A, 5); }
                    if (i % 2 == 0) for (LivingEntity e : Blows.around(now, now.position(), r + .8)) { Blows.hurt(now, e, Blows.power(s) * .55f); Blows.push(e, e.position().subtract(now.position()).normalize().scale(.25)); }
                    if (i % 4 == 0) sound(now, now.position(), "swing_heavy", .7f + i * .03f);
                    if (i < 24) return;
                    Vec3 at = now.position(), to = at.add(flat(now.getLookAngle()).scale(16));
                    for (LivingEntity e : Blows.line(now, at, to, 2.5)) { Blows.hurt(now, e, Blows.power(s) * 4); Blows.push(e, to.subtract(at).normalize().scale(1.3).add(0, .4, 0)); }
                    Vis.beam(now.serverLevel(), at.add(0, 1, 0), to.add(0, 1, 0), 1.4f, 0xE8762C, 12);
                    Blows.say(now, at.add(0, 2.6, 0), "LET GO", 0xE8762C, 1.8f);
                    Blows.feel(now, at, 3, true);
                });
                return true;
            }

            @Override
            public float hurt(ServerPlayer p, ItemStack s, DamageSource source, float amount) {
                if (spin(p)[0] > p.level().getGameTime()) Blows.later(p, 1, now -> now.setDeltaMovement(0, now.getDeltaMovement().y, 0));
                return amount;
            }
        });
        add("ibid", new Power() {
            private Quote quote(ServerPlayer p) { return Blows.keep(p, "ibid", Quote::new); }

            @Override
            public float hurt(ServerPlayer p, ItemStack s, DamageSource source, float amount) {
                Quote q = quote(p);
                if (amount >= q.amount) {
                    q.amount = amount;
                    q.boss = source.getEntity() instanceof WkMob m && m.def().boss() && amount >= p.getMaxHealth() * .5f ? m : null;
                }
                return amount;
            }

            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                Quote q = quote(p);
                LivingEntity boss = q.boss;
                float said = q.amount, worth = Blows.power(s) * 2 + Math.min(said * 1.5f, Blows.power(s) * 4);
                float answer = cycle(s, Type.SPELLBOOK.power * 13 / 3) * 2 / 1.35f;
                q.amount = 0;
                q.boss = null;
                Vec3 from = p.getEyePosition(), look = p.getLookAngle();
                Vis.slash(p.serverLevel(), from.add(look.scale(1.5)), p.getYRot(), p.getXRot(), 0, 7, 100, 0x8FB1C9, 12);
                Blows.say(p, from.add(look.scale(3)).add(0, .6, 0), said > 0 ? "\"OW\"" : "SOURCE?", 0x8FB1C9, 1.4f + Math.min(1.2f, said * .06f));
                sound(p, p.position(), "chalk", .8f);
                List<LivingEntity> read = List.copyOf(Blows.cone(p, 11, 100));
                for (LivingEntity e : read) { Blows.spell(p, e, e == boss ? answer : worth); Blows.push(e, flat(look).scale(.6).add(0, .3, 0)); }
                Blows.later(p, 16, now -> read.stream().filter(LivingEntity::isAlive).forEach(e -> {
                    Blows.spell(now, e, (e == boss ? answer : worth) * .35f);
                    Vis.pillar(now.serverLevel(), e.position(), .7f, 4, 0xF4EFE4, 10);
                    Blows.say(now, Blows.top(e), "\u00b9 ibid.", 0xF4EFE4, 1);
                }));
                return true;
            }
        });
        add("twelfth_coat", new Power() {
            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                Blows.say(p, p.getEyePosition().add(0, .9, 0), "PRESENT", 0xC24A39, 1.4f);
                Vec3 start = p.position(), look = flat(p.getLookAngle()), side = new Vec3(-look.z, 0, look.x);
                boolean[] stayed = {true};
                Blows.repeat(p, 41, 5, (o, i) -> {
                    if (o.distanceToSqr(start) > 4) stayed[0] = false;
                    if (i % 20 != 0) return;
                    float hit = stayed[0] ? cycle(s, Type.CATALYST.power) * 2 / 3 : Blows.power(s);
                    var met = new java.util.HashSet<LivingEntity>();
                    for (int k = 0; k < 6; k++) {
                        Vec3 at = start.add(side.scale((k - 2.5) * 1.5)).add(look.scale(-.8));
                        Vis.pillar(o.serverLevel(), at, .5f, 1.9f, 0xC24A39, i < 40 ? 100 : 14);
                        Vec3 from = at.add(0, 1.4, 0), to = from.add(o.getLookAngle().scale(20));
                        Vis.beam(o.serverLevel(), from, to, .1f, 0xFFE2A0, 6);
                        for (LivingEntity e : Blows.line(o, from, to, 1)) if (met.add(e)) Blows.hurt(o, e, hit);
                        o.serverLevel().sendParticles(ParticleTypes.SMOKE, from.x, from.y, from.z, 5, .1, .1, .1, .02);
                    }
                    sound(o, o.position(), "slam", 1.4f);
                    Blows.feel(o, start, 2, i == 40);
                });
                return true;
            }
        });
        add("seventh_chair", new Power() {
            @Override
            public void landed(ServerPlayer p, ItemStack s, LivingEntity target, float damage, boolean heavy) {
                if (Blows.count(p, "chair", 3) < 3) return;
                Blows.stun(target, 40);
                Blows.say(p, Blows.top(target), "SIT", 0xD9483B, 1.3f);
            }

            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                for (LivingEntity e : Blows.around(p, p.position(), 9)) Blows.stun(e, 60);
                Vis.ring(p.serverLevel(), p.position().add(0, .1, 0), 9, 0xD9483B, 18);
                Blows.say(p, p.getEyePosition().add(0, .9, 0), "PLEASE. SIT.", 0xD9483B, 1.6f);
                Blows.effect(p, MobEffects.REGENERATION, 80, 2);
                sound(p, p.position(), "creak", 1);
                return true;
            }
        });
    }
}
