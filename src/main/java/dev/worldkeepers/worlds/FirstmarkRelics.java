package dev.worldkeepers.worlds;

import dev.worldkeepers.combat.Blows;
import dev.worldkeepers.combat.Power;
import dev.worldkeepers.combat.Extras;
import dev.worldkeepers.combat.Relic;
import dev.worldkeepers.combat.Shot;
import dev.worldkeepers.combat.Vis;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Sounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** What the weapons of the road do. */
final class FirstmarkRelics {
    private FirstmarkRelics() {}

    static void init() {
        Extras.init();
        Relic.add("firstmark:good_ladle", new Power() {
            @Override
            public void shot(ServerPlayer p, ItemStack s, Shot shot, boolean full) {
                if (Blows.count(p, "ladle", 3) < 3) return;
                var end = shot.onEnd;
                shot.onEnd = (b, at) -> {
                    end.accept(b, at);
                    if (b.owner() != null) ring(b.owner(), at, b.damage);
                };
            }

            private void ring(ServerPlayer p, Vec3 at, float damage) {
                Blows.around(p, at, 5).forEach(e -> Blows.stun(e, 34));
                Vis.ring(p.serverLevel(), at.add(0, .1, 0), 5, 0xE8A04A, 12);
                Blows.say(p, at.add(0, 2, 0), "DINNER!", 0xE8A04A, 1.4f);
                sound(p, at, "sfx.bell", 1.2f, 1.5f);
            }

            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                for (LivingEntity e : Blows.around(p, p.position(), 5.5)) {
                    Blows.hurt(p, e, Blows.power(s) * 4);
                    e.igniteForSeconds(4);
                    Blows.push(e, away(p, e).scale(.7).add(0, .35, 0));
                }
                for (ServerPlayer f : p.serverLevel().getPlayers(f -> f.isAlive() && f.distanceTo(p) < 6)) {
                    f.heal(5);
                    f.getFoodData().eat(5, .5f);
                }
                Vis.disc(p.serverLevel(), p.position().add(0, .1, 0), 5.5f, 0xE8A04A, 24);
                Blows.puff(p, p.position().add(0, 1, 0), ParticleTypes.CAMPFIRE_COSY_SMOKE, 16, 2, .03);
                Blows.say(p, Blows.top(p), "WHO'S HUNGRY?", 0xE8A04A, 1.3f);
                sound(p, p.position(), "sfx.fire", 1.2f, .9f);
                Blows.feel(p, p.position(), 2, true);
                return true;
            }
        });
        Relic.add("firstmark:right_of_way", new Power() {
            @Override
            public void slam(ServerPlayer p, ItemStack s, Vec3 at, float radius, float damage) {
                Vis.disc(p.serverLevel(), at.add(0, .06, 0), 3, 0xC2A878, 50);
                Blows.effect(p, MobEffects.MOVEMENT_SPEED, 60, 1);
            }

            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                Vec3 way = p.getLookAngle().multiply(1, 0, 1).normalize(), from = p.position();
                Set<LivingEntity> hit = new HashSet<>();
                Vis.beam(p.serverLevel(), from.add(0, .15, 0), from.add(way.scale(30)).add(0, .15, 0), 3, 0xC2A878, 40);
                Blows.say(p, Blows.top(p), "COMING THROUGH!", 0x7AB0FF, 1.4f);
                sound(p, from, "sfx.horn", 1.2f, .9f);
                Blows.repeat(p, 18, 1, (o, i) -> {
                    Blows.fling(o, way.scale(1.5).add(0, o.horizontalCollision ? .45 : -.05, 0), true);
                    Blows.puff(o, o.position().add(0, .1, 0), ParticleTypes.CLOUD, 4, .5, .02);
                    for (LivingEntity e : Blows.around(o, o.position().add(way), 2.8)) {
                        if (!hit.add(e)) continue;
                        Blows.hurt(o, e, Blows.power(s) * 4.5f);
                        Blows.push(e, away(o, e).scale(1.1).add(0, .7, 0));
                        Blows.say(o, Blows.top(e), "BEEP!", 0xFFD27A, 1);
                        Blows.feel(o, e.position(), 1, true);
                    }
                });
                return true;
            }
        });
        Relic.add("firstmark:last_call", new Power() {
            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                Vec3 way = p.getLookAngle().multiply(1, 0, 1).normalize(), from = p.position().subtract(way.scale(14));
                Set<LivingEntity> hit = new HashSet<>();
                Shot coach = Blows.shot(p, s, Shot.ITEM, 0x9AD0FF, 6, 0, 1, 0);
                coach.item(new ItemStack(Items.MINECART));
                coach.ghost = true;
                coach.life = 30;
                coach.gravity(0);
                coach.setPos(from.add(0, 1.6, 0));
                coach.fly(way.scale(1.9));
                Blows.fly(p, s, coach);
                Blows.say(p, Blows.top(p), "ALL ABOARD!", 0x9AD0FF, 1.4f);
                sound(p, p.position(), "sfx.bell", 1.4f, .7f);
                Blows.repeat(p, 28, 1, (o, i) -> {
                    Vec3 at = from.add(way.scale(1.9 * i));
                    Vis.orb(o.serverLevel(), at.add(0, 1.6, 0), 2.6f, 0x9AD0FF, 5);
                    Blows.puff(o, at, ParticleTypes.SOUL_FIRE_FLAME, 5, 1, .03);
                    for (LivingEntity e : Blows.around(o, at, 3.2)) {
                        if (!hit.add(e)) continue;
                        Blows.hurt(o, e, Blows.power(s) * 5);
                        Blows.push(e, way.scale(1.6).add(0, .6, 0));
                        Blows.say(o, Blows.top(e), "LATE!", 0x9AD0FF, 1.2f);
                        Blows.feel(o, at, 2, true);
                    }
                });
                return true;
            }
        });
        Relic.add("firstmark:exact_change", new Power() {
            @Override
            public void shot(ServerPlayer p, ItemStack s, Shot shot, boolean full) {
                shot.item(new ItemStack(Firstmark.item("worldkeepers:coin")));
            }

            @Override
            public void kill(ServerPlayer p, ItemStack s, LivingEntity dead) {
                if (p.getRandom().nextFloat() < .3f) Hooks.run(p, List.of("give:worldkeepers:coin*1"));
            }

            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                Blows.say(p, Blows.top(p), "TWO, IF YOU ARGUE!", 0xF2B950, 1.2f);
                Blows.repeat(p, 12, 1, (o, i) -> {
                    List<LivingEntity> near = Blows.around(o, o.position(), 20);
                    Shot c = Blows.shot(o, s, Shot.ITEM, 0xF2B950, .7f, Blows.power(s) * .55f, 1.3f, 26);
                    c.item(new ItemStack(Firstmark.item("worldkeepers:coin")));
                    if (!near.isEmpty()) c.homing = near.get(i % near.size());
                    Blows.fly(o, s, c);
                    sound(o, o.position(), "sfx.pickup", .7f, 1 + i * .06f);
                });
                return true;
            }
        });
        Relic.add("firstmark:red_pencil", new Power() {
            private Set<LivingEntity> wrong(ServerPlayer p) {
                return Blows.keep(p, "underlined", HashSet::new);
            }

            @Override
            public float hit(ServerPlayer p, ItemStack s, LivingEntity target, float damage, boolean heavy) {
                return wrong(p).contains(target) ? damage * 1.33f : damage;
            }

            @Override
            public void landed(ServerPlayer p, ItemStack s, LivingEntity target, float damage, boolean heavy) {
                if (!heavy || !wrong(p).add(target)) return;
                Blows.say(p, Blows.top(target), "SEE ME", 0xD0483C, 1);
                Vis.disc(p.serverLevel(), target.position().add(0, .1, 0), target.getBbWidth() + .6f, 0xD0483C, 40);
            }

            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                Vec3 at = Blows.spot(p, 26).add(0, .2, 0);
                double yaw = Math.toRadians(p.getYRot());
                Vec3 a = new Vec3(Math.cos(yaw) + Math.sin(yaw), 0, Math.sin(yaw) - Math.cos(yaw)).normalize().scale(6), b = new Vec3(-a.z, 0, a.x);
                for (Vec3 d : List.of(a, b)) Vis.beam(p.serverLevel(), at.subtract(d), at.add(d), .3f, 0xFF8A7A, 14);
                sound(p, at, "sfx.paper", 1.2f, .8f);
                Blows.later(p, 14, o -> {
                    Set<LivingEntity> hit = new HashSet<>();
                    for (Vec3 d : List.of(a, b)) {
                        hit.addAll(Blows.line(o, at.subtract(d), at.add(d), 1.8));
                        Vis.beam(o.serverLevel(), at.subtract(d), at.add(d), 1.4f, 0xD0483C, 16);
                    }
                    hit.addAll(Blows.around(o, at, 2.2));
                    for (LivingEntity e : hit) {
                        Blows.hurt(o, e, Blows.power(s) * 5);
                        Blows.stun(e, 24);
                        wrong(o).add(e);
                    }
                    Blows.say(o, at.add(0, 2, 0), "WRONG!", 0xD0483C, 1.7f);
                    sound(o, at, "sfx.slam", 1.3f, 1.1f);
                    Blows.feel(o, at, 2, true);
                });
                return true;
            }
        });
        Relic.add("firstmark:landlords_keys", new Power() {
            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                Vec3 at = Blows.spot(p, 20);
                Vis.pillar(p.serverLevel(), at, 1.6f, 4, 0xF2C84A, 34);
                Vis.disc(p.serverLevel(), at.add(0, .08, 0), 7, 0x7C9A4E, 26);
                Blows.say(p, at.add(0, 4, 0), "NOTICE!", 0xF2C84A, 1.2f);
                sound(p, at, "sfx.door", 1.3f, .7f);
                Blows.repeat(p, 12, 2, (o, i) -> {
                    for (LivingEntity e : Blows.around(o, at, 7)) Blows.push(e, at.subtract(e.position()).multiply(1, 0, 1).scale(.16));
                });
                Blows.later(p, 26, o -> {
                    for (LivingEntity e : Blows.around(o, at, 4)) {
                        Blows.hurt(o, e, Blows.power(s) * 4.5f);
                        Blows.push(e, new Vec3(0, 1.5, 0));
                        Blows.stun(e, 40);
                    }
                    Vis.pillar(o.serverLevel(), at, 3, 14, 0xF2C84A, 16);
                    Blows.say(o, at.add(0, 3, 0), "EVICTED!", 0xF2C84A, 1.8f);
                    sound(o, at, "sfx.slam", 1.4f, 1.3f);
                    Blows.feel(o, at, 2, true);
                });
                return true;
            }
        });
        Relic.add("firstmark:wrong_turn", new Power() {
            @Override
            public boolean swing(ServerPlayer p, ItemStack s, int step, boolean heavy) {
                if (step != 2) return false;
                Vis.slash(p.serverLevel(), p.position().add(0, 1.1, 0), p.getYRot(), 0, 0, 4.4f, 360, 0xFF9A4A, 8);
                for (LivingEntity e : Blows.around(p, p.position(), 4.4)) {
                    Blows.hurt(p, e, Blows.power(s) * 1.3f);
                    Blows.push(e, away(p, e).scale(.8).add(0, .2, 0));
                }
                sound(p, p.position(), "sfx.swing_heavy", 1.1f, .8f);
                return true;
            }

            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                List<LivingEntity> foes = Blows.cone(p, 10, 130);
                if (foes.isEmpty()) return false;
                Vec3 way = p.getLookAngle().multiply(1, 0, 1).normalize();
                Vis.slash(p.serverLevel(), p.position().add(0, 1.2, 0), p.getYRot(), 0, 0, 9, 130, 0xFF9A4A, 12);
                for (LivingEntity e : foes) {
                    Blows.hurt(p, e, Blows.power(s) * 4);
                    Blows.push(e, way.scale(2.4).add(0, .55, 0));
                    Blows.stun(e, 44);
                }
                Blows.say(p, p.getEyePosition().add(way.scale(3)), "THAT WAY!", 0xFF9A4A, 1.8f);
                sound(p, p.position(), "sfx.swing_heavy", 1.4f, .6f);
                Blows.feel(p, p.position().add(way.scale(2)), 2, true);
                return true;
            }
        });
        Relic.add("firstmark:the_goose", new Power() {
            @Override
            public void shot(ServerPlayer p, ItemStack s, Shot shot, boolean full) {
                if (Blows.count(p, "egg", 4) < 4) return;
                float damage = Blows.power(s) * 1.6f;
                shot.color(0xF2B950);
                shot.size(shot.size() * 1.8f);
                shot.onEnd = (egg, at) -> {
                    ServerPlayer o = egg.owner();
                    if (o == null) return;
                    Blows.around(o, at, 3.4).forEach(e -> Blows.hurt(o, e, damage));
                    Vis.orb(o.serverLevel(), at, 3.4f, 0xF2B950, 10);
                    Blows.say(o, at.add(0, 1, 0), "SPLAT!", 0xF2B950, 1.3f);
                    sound(o, at, "sfx.pop", 1.2f, .7f);
                };
            }

            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                for (LivingEntity e : Blows.cone(p, 12, 100)) {
                    Blows.hurt(p, e, Blows.power(s) * 2);
                    Blows.push(e, away(p, e).scale(1.5).add(0, .3, 0));
                    Blows.stun(e, 60);
                }
                Vec3 mouth = p.getEyePosition().add(p.getLookAngle().scale(2));
                Vis.slash(p.serverLevel(), mouth, p.getYRot(), 0, 0, 10, 100, 0xF4F0E6, 10);
                Blows.say(p, mouth, "HONK!", 0xE08A30, 2.2f);
                sound(p, mouth, "sfx.horn", 1.6f, 1.6f);
                Blows.feel(p, mouth, 2, false);
                return true;
            }
        });
    }

    private static Vec3 away(LivingEntity from, LivingEntity e) {
        Vec3 d = e.position().subtract(from.position()).multiply(1, 0, 1);
        return d.lengthSqr() < 1e-4 ? from.getLookAngle().multiply(1, 0, 1).normalize() : d.normalize();
    }

    private static void sound(ServerPlayer p, Vec3 at, String id, float volume, float pitch) {
        Fx.sound(p.level(), at, Sounds.get(id), volume, pitch);
    }
}
