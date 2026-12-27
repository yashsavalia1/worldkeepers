package dev.worldkeepers.worlds;

import dev.worldkeepers.combat.*;
import dev.worldkeepers.core.Fx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** One of each, and every one of them changes how you move. */
final class SleepingKingdomRelics {
    private static final int GOLD = 0xFFD36A, WHITE = 0xFFFFFF, DUSK = 0x3A4A7C;

    private SleepingKingdomRelics() {}

    private static Vec3 ahead(ServerPlayer p) {
        return Vec3.directionFromRotation(0, p.getYRot());
    }

    /** Runs once as soon as the player has come down again. */
    private static void landing(ServerPlayer p, java.util.function.Consumer<ServerPlayer> then) {
        boolean[] done = {false};
        Blows.repeat(p, 40, 2, (o, i) -> {
            o.fallDistance = 0;
            if (done[0] || i < 3 || !o.onGround()) return;
            done[0] = true;
            then.accept(o);
        });
    }

    private static void thump(ServerPlayer p, ItemStack s, double r, float power, double up, String word, int color) {
        Vec3 at = p.position();
        for (LivingEntity e : Blows.around(p, at, r)) {
            Blows.hurt(p, e, Blows.power(s) * power);
            Blows.push(e, e.position().subtract(at).multiply(1, 0, 1).normalize().scale(.9).add(0, up, 0));
            Blows.stun(e, 25);
        }
        Vis.ring(p.serverLevel(), at.add(0, .1, 0), (float) r, color, 12);
        Blows.say(p, at.add(0, 2, 0), word, color, 1.6f);
        Blows.feel(p, at, 3, true);
    }

    static void init() {
        Relic.add("sleeping_kingdom:four_oclock", new Power() {
            @Override
            public boolean swing(ServerPlayer p, ItemStack s, int step, boolean heavy) {
                if (step != 2) return false;
                Vec3 from = p.getEyePosition().add(0, -.3, 0), to = from.add(p.getLookAngle().scale(11));
                Vis.beam(p.serverLevel(), from, to, .4f, GOLD, 8);
                for (LivingEntity e : Blows.line(p, from, to, 1.2)) Blows.hurt(p, e, Blows.power(s) * 1.3f);
                Blows.say(p, to, "TAP", GOLD, 1.2f);
                Fx.sound(p.level(), to, SoundEvents.GLASS_HIT, 1.4f, .8f);
                return false;
            }

            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                Blows.fling(p, ahead(p).scale(.85).add(0, 1.15, 0), true);
                Blows.say(p, p.getEyePosition(), "UP YOU GET", GOLD, 1.2f);
                Vis.pillar(p.serverLevel(), p.position(), .5f, 5, GOLD, 10);
                landing(p, o -> thump(o, s, 5, 3.2f, .7, "MONDAY!", GOLD));
                return true;
            }
        });
        Relic.add("sleeping_kingdom:now_serving", new Power() {
            private List<UUID> queue(ServerPlayer p) {
                return Blows.keep(p, "sk_queue", ArrayList::new);
            }

            @Override
            public void landed(ServerPlayer p, ItemStack s, LivingEntity target, float damage, boolean heavy) {
                List<UUID> q = queue(p);
                if (q.contains(target.getUUID()) || q.size() >= 9) return;
                q.add(target.getUUID());
                Blows.say(p, Blows.top(target), "No. " + q.size(), 0xEFE3C0, 1);
            }

            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                List<UUID> q = List.copyOf(queue(p));
                if (q.isEmpty()) {
                    Blows.say(p, p.getEyePosition().add(p.getLookAngle()), "Nobody is waiting.", 0xEFE3C0, .8f);
                    return false;
                }
                queue(p).clear();
                Blows.repeat(p, q.size(), 6, (o, i) -> {
                    if (i < 0 || i >= q.size() || !(o.serverLevel().getEntity(q.get(i)) instanceof LivingEntity e) || !e.isAlive() || e.distanceTo(o) > 48) return;
                    Vis.pillar(o.serverLevel(), e.position(), 1.2f, 7, 0xC9473C, 10);
                    Blows.hurt(o, e, Blows.power(s) * (i == q.size() - 1 ? 5 : 2.6f));
                    Blows.stun(e, 20);
                    Blows.say(o, Blows.top(e), i == q.size() - 1 ? "CLOSED!" : "NOW SERVING " + (i + 1), 0xC9473C, 1.3f);
                    Fx.sound(o.level(), e.position(), SoundEvents.NOTE_BLOCK_BELL.value(), 2, 1 + i * .1f);
                });
                return true;
            }
        });
        Relic.add("sleeping_kingdom:lights_out", new Power() {
            private Map<UUID, Long> asleep(ServerPlayer p) {
                return Blows.keep(p, "sk_asleep", HashMap::new);
            }

            @Override
            public float hit(ServerPlayer p, ItemStack s, LivingEntity target, float damage, boolean heavy) {
                Set<LivingEntity> heard = Blows.keep(p, "heard_bell", () -> Collections.newSetFromMap(new WeakHashMap<>()));
                Long until = asleep(p).remove(target.getUUID());
                if (!heard.add(target) || until == null || until < p.level().getGameTime()) return damage;
                Blows.say(p, Blows.top(target), "GOOD MORNING", GOLD, 1.5f);
                return damage * 3;
            }

            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                asleep(p).clear();
                Vis.orb(p.serverLevel(), p.position().add(0, 1, 0), 8, DUSK, 24);
                Vis.ring(p.serverLevel(), p.position().add(0, .1, 0), 8, GOLD, 16);
                Blows.say(p, p.getEyePosition().add(0, 1, 0), "LIGHTS OUT", GOLD, 1.6f);
                Fx.sound(p.level(), p.position(), SoundEvents.CANDLE_EXTINGUISH, 2, .5f);
                for (LivingEntity e : Blows.around(p, p.position(), 8)) {
                    Blows.stun(e, 110);
                    Blows.effect(e, MobEffects.BLINDNESS, 110, 0);
                    Blows.say(p, Blows.top(e), "zzz", 0x8FA3CF, 1);
                    asleep(p).put(e.getUUID(), p.level().getGameTime() + 100);
                }
                return true;
            }
        });
        Relic.add("sleeping_kingdom:good_silver", new Power() {
            @Override
            public void parried(ServerPlayer p, ItemStack s, DamageSource source, float amount) {
                for (int i = -2; i <= 2; i++) Blows.fly(p, s, Blows.shot(p, s, 0, 0xD9D6DE, .5f, Blows.power(s) * 1.1f, 1.6f, i * 9));
                Fx.sound(p.level(), p.position(), SoundEvents.GLASS_BREAK, 1, 1.3f);
            }

            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                Set<UUID> served = new HashSet<>();
                Blows.say(p, p.getEyePosition(), "DINNER!", WHITE, 1.4f);
                Blows.repeat(p, 16, 1, (o, i) -> {
                    Fx.launch(o, ahead(o).scale(1.05).add(0, o.onGround() ? .08 : -.12, 0));
                    Blows.puff(o, o.position(), ParticleTypes.CLOUD, 3, .3, .02);
                    for (LivingEntity e : Blows.around(o, o.position(), 2.4)) {
                        if (!served.add(e.getUUID())) continue;
                        Blows.hurt(o, e, Blows.power(s) * 2.4f);
                        Blows.push(e, ahead(o).scale(.5).add(0, .8, 0));
                        Blows.say(o, Blows.top(e), served.size() % 2 == 0 ? "PEAS!" : "SOUP!", WHITE, 1.2f);
                        Fx.sound(o.level(), e.position(), SoundEvents.ANVIL_LAND, .6f, 1.8f);
                    }
                });
                return true;
            }
        });
        Relic.add("sleeping_kingdom:champions_pillow", new Power() {
            @Override
            public void landed(ServerPlayer p, ItemStack s, LivingEntity target, float damage, boolean heavy) {
                Blows.push(target, ahead(p).scale(heavy ? 1.6 : 1).add(0, .5, 0));
                Blows.puff(p, target.getEyePosition(), ParticleTypes.WHITE_ASH, 30, .4, .1);
            }

            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                bounce(p, s, 1);
                return true;
            }

            private void bounce(ServerPlayer p, ItemStack s, int n) {
                Blows.fling(p, ahead(p).scale(.6).add(0, .85, 0), true);
                landing(p, o -> {
                    thump(o, s, 3.5 + n * .5, 1.2f + n * .5f, .9, n == 3 ? "FLUMP!!!" : "FLUMP", WHITE);
                    if (n < 3) bounce(o, s, n + 1);
                });
            }
        });
        Relic.add("sleeping_kingdom:ruths_umbrella", new Power() {
            @Override
            public float hurt(ServerPlayer p, ItemStack s, DamageSource source, float amount) {
                Entity by = source.getDirectEntity();
                return source.is(DamageTypeTags.IS_PROJECTILE) || by != null && by.getY() > p.getEyeY() + .5 ? amount / 2 : amount;
            }

            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                Vec3 at = Blows.ground(p, p.position());
                Map<UUID, Integer> wet = new HashMap<>();
                Blows.say(p, at.add(0, 3, 0), "fwump", 0x7C8FD0, 1.4f);
                Blows.repeat(p, 50, 4, (o, i) -> {
                    if (o.position().distanceTo(at) > 60) return;
                    if (i % 5 == 0) {
                        Vis.disc(o.serverLevel(), at.add(0, 3.6, 0), 5.5f, DUSK, 24);
                        Vis.ring(o.serverLevel(), at.add(0, .06, 0), 5.5f, 0x7C8FD0, 22);
                    }
                    o.serverLevel().sendParticles(ParticleTypes.FALLING_WATER, at.x, at.y + 3.4, at.z, 34, 2.6, .1, 2.6, 0);
                    if (i % 5 == 0) for (ServerPlayer f : o.serverLevel().getPlayers(f -> f.position().distanceTo(at) < 5.5)) {
                        f.heal(1);
                        f.serverLevel().sendParticles(ParticleTypes.HEART, f.getX(), f.getEyeY() + .4, f.getZ(), 1, .2, .1, .2, 0);
                    }
                    for (LivingEntity e : Blows.around(o, at, 5.5)) {
                        int n = wet.merge(e.getUUID(), 1, Integer::sum);
                        Blows.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 20, n < 8 ? 1 : 3);
                        if (n % 5 == 0) Blows.spell(o, e, Blows.power(s) * .7f);
                        if (n % 16 != 0) continue;
                        Blows.stun(e, 34);
                        Blows.say(o, Blows.top(e), "zzz", 0x8FA3CF, 1.2f);
                    }
                });
                return true;
            }
        });
        Relic.add("sleeping_kingdom:three_four", new Power() {
            @Override
            public float hit(ServerPlayer p, ItemStack s, LivingEntity target, float damage, boolean heavy) {
                int beat = Blows.count(p, "sk_waltz", 3);
                Fx.sound(p.level(), target.position(), SoundEvents.NOTE_BLOCK_HARP.value(), 1.5f, beat == 3 ? 1.5f : 1);
                if (beat < 3) return damage;
                Blows.say(p, Blows.top(target), "THREE", 0xFF9A5A, 1.3f);
                return damage * 2;
            }

            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                LivingEntity partner = Blows.aim(p, 9);
                if (partner == null) return false;
                double a = Math.atan2(p.getZ() - partner.getZ(), p.getX() - partner.getX());
                Blows.repeat(p, 3, 4, (o, i) -> {
                    if (!partner.isAlive()) return;
                    double b = a + (i + 1) * Math.PI / 1.5 + (i == 2 ? Math.PI : 0), r = partner.getBbWidth() / 2 + 1.4;
                    Vec3 to = partner.position().add(Math.cos(b) * r, .1, Math.sin(b) * r);
                    // A step that ends inside a wall is danced on the spot.
                    if (o.level().noCollision(o, o.getBoundingBox().move(to.subtract(o.position())))) o.teleportTo(o.serverLevel(), to.x, to.y, to.z, (float) Math.toDegrees(Math.atan2(to.x - partner.getX(), partner.getZ() - to.z)), 0);
                    Blows.hurt(o, partner, Blows.power(s) * (i == 2 ? 4 : 1.5f));
                    Vis.slash(o.serverLevel(), partner.position().add(0, 1, 0), (float) Math.toDegrees(b), 0, 20 * (i - 1), 2.4f, 200, 0xFF9A5A, 8);
                    Blows.say(o, Blows.top(partner), List.of("ONE", "TWO", "THREE").get(Math.clamp(i, 0, 2)), 0xFF9A5A, 1.3f);
                });
                return true;
            }
        });
    }
}
