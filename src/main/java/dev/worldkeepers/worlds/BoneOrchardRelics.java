package dev.worldkeepers.worlds;

import dev.worldkeepers.combat.*;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Sounds;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.*;

import static dev.worldkeepers.worlds.BoneOrchard.id;

/** Seven things somebody large, or late, has put down. */
final class BoneOrchardRelics {
    private static final int EARTH = 0x7A5230, BRASS = 0xFFD98A, RUST = 0xE8862C, BONE = 0xE6DCC3;

    private BoneOrchardRelics() {}

    static void init() {
        Relic.add(id("last_shovel"), new Shovel());
        Relic.add(id("rib_bow"), new Ribs());
        Relic.add(id("passing_bell"), new Bell());
        Relic.add(id("ninety_first"), new Evening());
        Relic.add(id("bad_teeth"), new Teeth());
        Relic.add(id("sows_hat"), new Hat());
        Relic.add(id("pointing_finger"), new Finger());
        Relic.add(id("growing_pain"), new Pain());
    }

    private static void sound(ServerPlayer p, Vec3 at, String name, float volume, float pitch) {
        Fx.sound(p.level(), at, Sounds.get(name), volume, pitch);
    }

    private static void soil(ServerPlayer p, Vec3 at, int n, double spread) {
        Blows.puff(p, at, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ROOTED_DIRT.defaultBlockState()), n, spread, .1);
    }

    private static final class Shovel implements Power {
        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            Blows.say(p, p.position().add(0, 1.5, 0), "DIG DIG", RUST, 1.2f);
            sound(p, p.position(), "sfx.rumble", 1, 1.3f);
            p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 42, 0, true, false));
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 42, 4, true, false));
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 42, 3, true, false));
            Blows.repeat(p, 20, 2, (o, i) -> {
                soil(o, o.position().add(0, .3, 0), 22, .7);
                if (i % 4 == 0) Vis.disc(o.serverLevel(), o.position().add(0, .06, 0), 1.6f, EARTH, 12);
            });
            Blows.later(p, 42, o -> {
                Vec3 at = o.position();
                for (LivingEntity e : Blows.around(o, at, 5)) {
                    Blows.hurt(o, e, Blows.power(s) * 5);
                    Blows.push(e, new Vec3(0, 1.1, 0));
                    Blows.stun(e, 30);
                }
                soil(o, at.add(0, 1, 0), 160, 2);
                Vis.ring(o.serverLevel(), at.add(0, .1, 0), 6, RUST, 14);
                Vis.pillar(o.serverLevel(), at, 2.4f, 7, EARTH, 12);
                Blows.say(o, at.add(0, 3, 0), "UP YOU GET", RUST, 2);
                Blows.fling(o, new Vec3(0, .7, 0), true);
                sound(o, at, "sfx.collapse", 1.4f, 1);
                Blows.feel(o, at, 3, true);
            });
            return true;
        }

        @Override
        public void slam(ServerPlayer p, ItemStack s, Vec3 at, float radius, float damage) {
            Vis.disc(p.serverLevel(), at.add(0, .07, 0), 2.4f, EARTH, 100);
            Blows.repeat(p, 10, 10, (o, i) -> {
                soil(o, at.add(0, .2, 0), 6, 1.2);
                for (LivingEntity e : Blows.around(o, at, 2.4)) {
                    Blows.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 14, 5);
                    if (i % 3 == 0) Blows.hurt(o, e, Blows.power(s) * .3f);
                }
            });
        }
    }

    private static final class Bell implements Power {
        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            Vec3 d = Vec3.directionFromRotation(0, p.getYRot()), side = new Vec3(-d.z, 0, d.x), from = p.position();
            Blows.repeat(p, 5, 7, (o, i) -> {
                Vec3 at = Blows.ground(o, from.add(d.scale(4 + i * 4)).add(side.scale(i % 2 == 0 ? -1.8 : 1.8)).add(0, 3, 0));
                for (LivingEntity e : Blows.around(o, at, 3.6)) {
                    Blows.hurt(o, e, Blows.power(s) * 2.2f);
                    Blows.push(e, new Vec3(0, .35, 0));
                    Blows.stun(e, 16);
                }
                Vis.pillar(o.serverLevel(), at, 3.2f, 12, 0x8D9299, 9);
                Vis.ring(o.serverLevel(), at.add(0, .1, 0), 4.2f, BRASS, 12);
                soil(o, at.add(0, .5, 0), 60, 1.6);
                Blows.say(o, at.add(0, 2, 0), i % 2 == 0 ? "LEFT" : "RIGHT", BRASS, 1.5f);
                sound(o, at, "sfx.step_beast", 1.6f, .6f);
                Blows.feel(o, at, 2, true);
            });
            return true;
        }

        @Override
        public void landed(ServerPlayer p, ItemStack s, LivingEntity target, float damage, boolean heavy) {
            if (Blows.count(p, "bell", 3) < 3) return;
            Vis.ring(p.serverLevel(), p.position().add(0, 1, 0), 8, BRASS, 14);
            sound(p, p.position(), "sfx.bell", 1.2f, .8f);
            for (LivingEntity e : Blows.around(p, p.position(), 9)) if (e.distanceTo(p) > 2.5) Blows.push(e, p.position().subtract(e.position()).normalize().scale(.55).add(0, .15, 0));
        }
    }

    private static final class Evening implements Power {
        private record Done(int tick, float damage) {}

        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            List<Done> all = Blows.keep(p, "evening", ArrayList::new);
            all.removeIf(d -> p.tickCount - d.tick > 100);
            float sum = 0;
            for (Done d : all) sum += d.damage;
            crowd(p, Math.min(Math.max(sum, Blows.power(s) * 2), Blows.power(s) * 7), 8);
            all.clear();
            return true;
        }

        private static void crowd(ServerPlayer p, float damage, int cuts) {
            Blows.say(p, p.position().add(0, 3, 0), "ONCE MORE", BRASS, 1.8f);
            sound(p, p.position(), "voice.talk_4", 1.4f, .7f);
            Blows.repeat(p, cuts, 2, (o, i) -> {
                float yaw = i * 360f / cuts;
                Vec3 at = o.position().add(Vec3.directionFromRotation(0, yaw).scale(3.5)).add(0, 1.1, 0);
                Vis.slash(o.serverLevel(), at, yaw + 180, 0, i % 2 == 0 ? 25 : -25, 4, 200, i % 2 == 0 ? 0xA84A34 : BRASS, 9);
                Blows.puff(o, at, ParticleTypes.SQUID_INK, 4, .4, .02);
                for (LivingEntity e : Blows.around(o, o.position(), 7)) Blows.hurt(o, e, damage / cuts);
                sound(o, at, "sfx.swing", .7f, .8f + i * .05f);
            });
        }

        @Override
        public void landed(ServerPlayer p, ItemStack s, LivingEntity target, float damage, boolean heavy) {
            List<Done> all = Blows.keep(p, "evening", ArrayList::new);
            all.add(new Done(p.tickCount, damage));
            if (all.size() > 40) all.removeFirst();
            Vis.orb(p.serverLevel(), Blows.top(target).add(0, .7, 0), .3f, BRASS, 60);
            if (Blows.count(p, "lamps", 6) == 6) crowd(p, Blows.power(s) * 1.5f, 4);
        }
    }

    private static final class Teeth implements Power {
        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            Vec3 at = Blows.ground(p, Blows.spot(p, 14).add(0, 1, 0));
            Vis.disc(p.serverLevel(), at.add(0, .06, 0), 4, 0xC94F3D, 12);
            soil(p, at.add(0, .3, 0), 50, 1.8);
            sound(p, at, "sfx.creak", 1.2f, .6f);
            Blows.later(p, 10, o -> {
                float yaw = o.getYRot();
                Vec3 side = Vec3.directionFromRotation(0, yaw + 90);
                for (int k = -1; k < 2; k += 2) Vis.wall(o.serverLevel(), at.add(side.scale(k * 1.2)), yaw + 90, 5, 4, BONE, 12);
                for (int i = 0; i < 9; i++) for (int k = -1; k < 2; k += 2) Vis.pillar(o.serverLevel(), at.add(side.scale(k * 1.3)).add(Vec3.directionFromRotation(0, yaw).scale(i - 4)), .5f, 2.4f, 0xFFF7E2, 12);
                for (LivingEntity e : Blows.around(o, at, 4)) {
                    Blows.hurt(o, e, Blows.power(s) * 5);
                    Blows.stun(e, 40);
                }
                Blows.say(o, at.add(0, 3, 0), "CHOMP", 0xC94F3D, 2.4f);
                sound(o, at, "sfx.crunch", 2, .6f);
                Blows.feel(o, at, 3, true);
            });
            return true;
        }

        @Override
        public void kill(ServerPlayer p, ItemStack s, LivingEntity dead) {
            p.getFoodData().eat(2, .4f);
            Blows.say(p, Blows.top(dead), "nom", BONE, 1);
        }
    }

    private static final class Hat implements Power {
        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            Set<LivingEntity> run = new HashSet<>();
            boolean[] off = {false};
            Blows.say(p, p.position().add(0, 2.4, 0), "GRONK", 0xFF7A3A, 1.6f);
            sound(p, p.position(), "sfx.roar", 1, 1.4f);
            Blows.repeat(p, 40, 1, (o, i) -> {
                if (off[0]) return;
                Vec3 d = Vec3.directionFromRotation(0, o.getYRot());
                if (o.isCrouching() || i == 39) {
                    off[0] = true;
                    alone(o, s, d, run);
                    return;
                }
                Vec3 v = d.scale(.82);
                Blows.fling(o, new Vec3(v.x - o.getDeltaMovement().x, o.horizontalCollision ? .42 : o.onGround() ? .06 : -.02, v.z - o.getDeltaMovement().z), true);
                boar(o, o.position(), d, i);
                hit(o, s, o.position().add(d), run);
            });
            return true;
        }

        private static void boar(ServerPlayer p, Vec3 at, Vec3 d, int i) {
            Blows.puff(p, at.add(0, .3, 0), new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState()), 8, .5, .05);
            if (i % 3 != 0) return;
            float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
            for (int k = 0; k < 4; k++) Vis.slash(p.serverLevel(), at.add(d.scale(1.2 - k * .7)).add(0, .7, 0), yaw + 90, 0, 90, 1.1f, 300, k == 0 ? 0xFF7A3A : BONE, 4);
            sound(p, at, "sfx.step_beast", .7f, 1.5f);
        }

        private static void hit(ServerPlayer p, ItemStack s, Vec3 at, Set<LivingEntity> run) {
            for (LivingEntity e : Blows.around(p, at, 2.4)) if (run.add(e)) {
                Blows.hurt(p, e, Blows.power(s) * 4);
                Blows.push(e, e.position().subtract(at).multiply(1, 0, 1).normalize().scale(.6).add(0, .5, 0));
                Blows.feel(p, e.position(), 2, true);
            }
        }

        private static void alone(ServerPlayer p, ItemStack s, Vec3 d, Set<LivingEntity> run) {
            Vec3 from = p.position();
            Blows.repeat(p, 18, 1, (o, i) -> {
                Vec3 at = Blows.ground(o, from.add(d.scale(1 + i * .9)).add(0, 1.5, 0));
                boar(o, at, d, i);
                hit(o, s, at, run);
            });
        }
    }

    private static final class Finger implements Power {
        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            LivingEntity e = Blows.aim(p, 24);
            if (e == null || !dev.worldkeepers.core.Hooks.mayHurt(p, e)) {
                Blows.say(p, p.getEyePosition().add(p.getLookAngle().scale(3)), "at whom?", BONE, 1);
                return false;
            }
            Vec3 d = Vec3.directionFromRotation(0, p.getYRot());
            Vis.beam(p.serverLevel(), Blows.top(e).subtract(d.scale(5)), Blows.top(e), 1.4f, BONE, 8);
            Blows.say(p, Blows.top(e).add(0, 1, 0), "FLICK", BRASS, 2.2f);
            sound(p, e.position(), "sfx.bonk", 1.6f, .6f);
            Blows.hurt(p, e, Blows.power(s) * 3);
            Blows.push(e, d.scale(2.4).add(0, .6, 0));
            Blows.feel(p, e.position(), 3, true);
            Set<LivingEntity> seen = new HashSet<>(List.of(e));
            boolean[] wall = {false};
            Blows.repeat(p, 20, 1, (o, i) -> {
                if (!e.isAlive()) return;
                Blows.puff(o, e.position().add(0, .6, 0), ParticleTypes.CLOUD, 2, .2, .02);
                for (LivingEntity x : Blows.around(o, e.position(), 2.2)) if (seen.add(x)) {
                    Blows.hurt(o, x, Blows.power(s) * 3);
                    Blows.push(x, d.scale(.8).add(0, .4, 0));
                    Blows.say(o, Blows.top(x), "OOF", BONE, 1.3f);
                }
                if (i > 1 && e.horizontalCollision && !wall[0]) {
                    wall[0] = true;
                    Blows.hurt(o, e, Blows.power(s) * 4.5f);
                    Blows.stun(e, 40);
                    Blows.say(o, Blows.top(e), "SPLAT", RUST, 2);
                    sound(o, e.position(), "sfx.splat", 1.6f, .7f);
                }
            });
            return true;
        }

        @Override
        public void shot(ServerPlayer p, ItemStack s, Shot shot, boolean full) {
            shot.onHit = (b, e) -> {
                Vis.pillar(p.serverLevel(), e.position(), .7f, 2.6f, BONE, 8);
                Blows.stun(e, 8);
            };
        }
    }

    private static final class Pain implements Power {
        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            if (!p.level().noCollision(p, p.getBoundingBox().inflate(.35, 0, .35).expandTowards(0, 2.2, 0).move(0, .05, 0))) {
                Blows.say(p, p.getEyePosition(), "not in here", BONE, 1);
                return false;
            }
            size(p, true);
            Blows.say(p, p.position().add(0, 3.4, 0), "THIS BIG", 0xE2AA36, 2.2f);
            sound(p, p.position(), "sfx.slide_up", 1.4f, .6f);
            boolean[] air = {false};
            double[] top = {p.getY()};
            Blows.repeat(p, 200, 1, (o, i) -> {
                if (i == 199 || o.isInWall()) size(o, false);
                if (!o.onGround()) {
                    if (!air[0]) top[0] = o.getY();
                    air[0] = true;
                    top[0] = Math.max(top[0], o.getY());
                } else if (air[0]) {
                    air[0] = false;
                    if (top[0] - o.getY() > .8) land(o, s);
                }
            });
            // Also when he drops it, dies or walks through a gate meanwhile.
            dev.worldkeepers.core.Sched.in(202, () -> size(p, false));
            return true;
        }

        private static void size(ServerPlayer p, boolean on) {
            for (var a : List.of(Map.entry(Attributes.SCALE, 1.0), Map.entry(Attributes.ENTITY_INTERACTION_RANGE, 1.5), Map.entry(Attributes.STEP_HEIGHT, .6))) {
                var i = p.getAttribute(a.getKey());
                if (i == null) continue;
                var key = net.minecraft.resources.ResourceLocation.parse(id("growing_pain"));
                i.removeModifier(key);
                if (on) i.addTransientModifier(new AttributeModifier(key, a.getValue(), AttributeModifier.Operation.ADD_VALUE));
            }
        }

        private static void land(ServerPlayer p, ItemStack s) {
            Vis.ring(p.serverLevel(), p.position().add(0, .1, 0), 5, 0xE2AA36, 12);
            sound(p, p.position(), "sfx.slam", 1.2f, .8f);
            for (LivingEntity e : Blows.around(p, p.position(), 4.5)) {
                Blows.hurt(p, e, Blows.power(s) * 1.4f);
                Blows.push(e, new Vec3(0, .4, 0));
            }
            Blows.feel(p, p.position(), 2, true);
        }

        @Override
        public float hit(ServerPlayer p, ItemStack s, LivingEntity target, float damage, boolean heavy) {
            boolean[] ready = Blows.keep(p, "marks", () -> new boolean[1]);
            if (!ready[0]) return damage;
            ready[0] = false;
            Blows.say(p, Blows.top(target), "TEN!", 0xC94F3D, 2);
            return damage * 2;
        }

        @Override
        public void kill(ServerPlayer p, ItemStack s, LivingEntity dead) {
            int n = Blows.count(p, "notch", 10);
            Blows.say(p, Blows.top(dead), "| " + n, 0xE2AA36, 1.1f);
            if (n == 10) Blows.<boolean[]>keep(p, "marks", () -> new boolean[1])[0] = true;
        }
    }

    private static final class Ribs implements Power {
        private static Deque<LivingEntity> arrows(ServerPlayer p) {
            Deque<LivingEntity> all = Blows.keep(p, "ribs", ArrayDeque::new);
            all.removeIf(e -> !e.isAlive() || e.level() != p.level() || e.distanceToSqr(p) > 64 * 64);
            return all;
        }

        @Override
        public void shot(ServerPlayer p, ItemStack s, Shot shot, boolean full) {
            shot.onHit = (b, e) -> {
                ServerPlayer o = b.owner();
                if (o == null) return;
                var all = arrows(o);
                if (all.size() == 8) all.removeFirst();
                all.addLast(e);
                Blows.say(o, Blows.top(e), all.size() + " OF 8", BRASS, .9f);
            };
        }

        @Override
        public void held(ServerPlayer p, ItemStack s) {
            if (p.tickCount % 4 != 0) return;
            int i = 0;
            for (LivingEntity e : arrows(p)) {
                double a = i++ * 2.4;
                Vec3 from = e.getBoundingBox().getCenter().add(0, Math.sin(a * 2) * e.getBbHeight() * .25, 0);
                Vec3 tip = from.add(new Vec3(Math.cos(a), .35, Math.sin(a)).scale(e.getBbWidth() * .5 + .55));
                Vis.beam(p.serverLevel(), from, tip, .05f, BONE, 5);
                Vis.beam(p.serverLevel(), tip.lerp(from, .16), tip, .11f, BRASS, 5);
            }
        }

        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            var all = arrows(p);
            if (all.isEmpty()) return false;
            while (!all.isEmpty()) {
                Vec3 from = all.removeFirst().getBoundingBox().getCenter();
                Shot a = Blows.shot(p, s, Shot.ARROW, BONE, .5f, Blows.power(s) * 1.1f, 1, 0);
                a.setPos(from);
                a.pierce = 12;
                a.life = 40;
                a.onTick = b -> {
                    if (b.owner() == null) return;
                    Vec3 to = b.owner().getEyePosition().subtract(b.position());
                    if (to.length() < 1 && !b.seen.isEmpty()) b.discard();
                    else b.fly(to.normalize().scale(Math.min(2, to.length())));
                };
                a.fly(p.getEyePosition().subtract(from).normalize().scale(2));
                Blows.fly(p, s, a);
            }
            sound(p, p.position(), "sfx.whoosh", 1, 1.3f);
            return true;
        }
    }
}
