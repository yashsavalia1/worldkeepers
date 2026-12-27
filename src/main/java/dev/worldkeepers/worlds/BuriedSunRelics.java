package dev.worldkeepers.worlds;

import dev.worldkeepers.combat.*;
import dev.worldkeepers.core.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static dev.worldkeepers.worlds.BuriedSun.*;

/** What the six relics of this world do. */
final class BuriedSunRelics {
    private static final String NS = "buried_sun:";
    private BuriedSunRelics() {}

    static void init() {
        Relic.add(NS + "kettle", new Kettle());
        Relic.add(NS + "icicle_knives", new Icicles());
        Relic.add(NS + "night_lantern", new Lantern());
        Relic.add(NS + "last_door", new Door());
        Relic.add(NS + "shift_nine_drill", new Drill());
        Relic.add(NS + "first_match", new Match());
        Relic.add(NS + "forty_throat", new Throat());
    }

    private static Vec3 ahead(ServerPlayer p) {
        return p.getLookAngle().multiply(1, 0, 1).normalize();
    }

    private static final class Kettle implements Power {
        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            Vec3 from = p.position(), dir = ahead(p);
            for (int i = 1; i <= 5; i++) Vis.disc(p.serverLevel(), Blows.ground(p, from.add(dir.scale(i * 2.6))).add(0, .06, 0), 1.6f, ORANGE, 6 + i * 4);
            Blows.repeat(p, 5, 4, (o, i) -> {
                Vec3 at = Blows.ground(o, from.add(dir.scale((i + 1) * 2.6)));
                ServerLevel l = o.serverLevel();
                Vis.pillar(l, at, 1.8f, 7, GOLD, 14);
                Blows.puff(o, at, ParticleTypes.CLOUD, 24, .6, .12);
                Fx.sound(l, at, Sounds.get("sfx.steam"), 1, .8f + i * .1f);
                for (LivingEntity e : Blows.around(o, at, 2)) {
                    Blows.hurt(o, e, Blows.power(s) * 2.2f);
                    Blows.push(e, new Vec3(0, 1.05, 0));
                    e.igniteForSeconds(4);
                }
                if (i == 4) Blows.say(o, at.add(0, 3, 0), "PHWEEEEE", ORANGE, 1.6f);
            });
            return true;
        }

        @Override
        public void shot(ServerPlayer p, ItemStack s, Shot shot, boolean full) {
            if (Blows.count(p, "kettle", 3) < 3) return;
            var end = shot.onEnd;
            shot.onEnd = (b, at) -> {
                end.accept(b, at);
                if (b.owner() != null) ring(b.owner(), at, b.damage);
            };
        }

        private void ring(ServerPlayer p, Vec3 at, float damage) {
            Vis.ring(p.serverLevel(), at.add(0, .1, 0), 6, ORANGE, 14);
            Fx.sound(p.level(), at, Sounds.get("sfx.whistle"), 1, 1.4f);
            Blows.say(p, at.add(0, 2, 0), "TEA!", GOLD, 1.3f);
            for (LivingEntity e : Blows.around(p, at, 6)) {
                Blows.hurt(p, e, damage * .5f);
                e.igniteForSeconds(5);
            }
        }
    }

    private static final class Lantern implements Power {
        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            Vec3 at = p.position();
            ServerLevel l = p.serverLevel();
            Vis.disc(l, at.add(0, .06, 0), 8, GOLD, 160);
            Vis.pillar(l, at, 1.2f, 10, GOLD, 30);
            Blows.say(p, at.add(0, 3, 0), "hush", GOLD, 1.6f);
            Fx.sound(l, at, Sounds.get("sfx.bell"), 1, .7f);
            Blows.repeat(p, 16, 10, (o, i) -> {
                if (o.level() != l) return;
                Fx.ring(l, ParticleTypes.END_ROD, at.add(0, .3, 0), 8, 18);
                for (LivingEntity e : Blows.around(o, at, 8)) {
                    if (i == 0) Blows.stun(e, 30);
                    Blows.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 15, 3);
                    Blows.effect(e, MobEffects.WEAKNESS, 15, 0);
                    if (i % 2 == 0) Blows.spell(o, e, Blows.power(s) * .45f);
                }
                if (i % 2 == 0) for (ServerPlayer f : l.players()) if (f.position().distanceTo(at) < 8) f.heal(f.getMaxHealth() * .025f);
            });
            return true;
        }

        @Override
        public void kill(ServerPlayer p, ItemStack s, LivingEntity dead) {
            if (Blows.count(p, "lantern", 4) < 4) return;
            Relic.refresh(p, s);
            Blows.say(p, Blows.top(dead), "LIT AGAIN", GOLD, 1.1f);
        }
    }

    private static final class Door implements Power {
        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            ServerLevel l = p.serverLevel();
            Vec3 dir = ahead(p), at = p.position().add(dir.scale(3));
            Vis.wall(l, at, p.getYRot(), 7, 4, ICE, 70);
            Blows.say(p, at.add(0, 3, 0), "SLAM", ICE, 1.9f);
            Fx.sound(l, at, Sounds.get("sfx.clang"), 1.4f, .5f);
            Fx.sound(l, at, Sounds.get("sfx.whistle"), 1.2f, .6f);
            Blows.feel(p, at, 3, true);
            for (LivingEntity e : Blows.cone(p, 13, 110)) {
                Blows.hurt(p, e, Blows.power(s) * 2.8f);
                Blows.push(e, dir.scale(1.6).add(0, .35, 0));
                Blows.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 80, 2);
            }
            Vec3 side = new Vec3(-dir.z, 0, dir.x);
            Blows.repeat(p, 14, 5, (o, i) -> {
                for (LivingEntity e : Blows.line(o, at.subtract(side.scale(3.5)), at.add(side.scale(3.5)), 1.4)) {
                    Blows.push(e, dir.scale(.7).add(0, .15, 0));
                    Blows.spell(o, e, Blows.power(s) * .3f);
                }
            });
            return true;
        }

        @Override
        public void parried(ServerPlayer p, ItemStack s, DamageSource source, float amount) {
            if (!(source.getEntity() instanceof LivingEntity e)) return;
            Blows.stun(e, 40);
            Blows.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 80, 3);
            Fx.sphere(p.serverLevel(), ParticleTypes.SNOWFLAKE, e.position().add(0, 1, 0), 1.4, 40);
            Blows.say(p, Blows.top(e), "SHUT", ICE, 1.3f);
        }
    }

    private static final class Drill implements Power {
        private static final class Bore {
            LivingEntity target;
            Vec3 at;
            long until;
            int hits;
        }

        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            Vec3 dir = ahead(p);
            Blows.say(p, p.position().add(0, 2.6, 0), "STAND CLEAR!", ORANGE, 1.5f);
            Fx.sound(p.level(), p.position(), Sounds.get("sfx.steam"), 1.2f, 1.4f);
            Blows.repeat(p, 12, 1, (o, i) -> {
                Blows.fling(o, dir.scale(1.5).add(0, .02, 0), true);
                o.invulnerableTime = Math.max(o.invulnerableTime, 6);
                Vis.slash(o.serverLevel(), o.position().add(dir).add(0, 1, 0), o.getYRot(), 0, i * 60, 2.2f, 200, ORANGE, 5);
                if (i % 2 == 0) for (LivingEntity e : Blows.line(o, o.position().add(0, .8, 0), o.position().add(dir.scale(3.4)).add(0, .8, 0), 1.7)) {
                    Blows.hurt(o, e, Blows.power(s) * .9f);
                    Blows.push(e, dir.scale(.9).add(0, .2, 0));
                }
            });
            return true;
        }

        @Override
        public float hit(ServerPlayer p, ItemStack s, LivingEntity target, float damage, boolean heavy) {
            Bore bore = Blows.keep(p, "drill", Bore::new);
            long now = p.level().getGameTime();
            if (target != bore.target || now > bore.until || target.position().distanceToSqr(bore.at) > .25 || !Blows.huge(target, Blows.power(s))) {
                bore.target = target;
                bore.at = target.position();
                bore.hits = 0;
            }
            bore.until = now + 32;
            if (++bore.hits < 6) return damage * (1 + (bore.hits - 1) * .1f);
            Blows.puff(p, Blows.top(target).subtract(0, .6, 0), ParticleTypes.LAVA, 5, .3, .05);
            return damage * 3;
        }
    }

    private static final class Match implements Power {
        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            Vec3 at = Blows.spot(p, 28).add(0, 3.4, 0);
            ServerLevel l = p.serverLevel();
            Fx.sound(l, p.position(), Sounds.get("sfx.fire"), 1, 1.5f);
            Vis.orb(l, at, 1.7f, 0xFFE08A, 84);
            Vis.disc(l, at.subtract(0, 3.3, 0), 7, ORANGE, 84);
            Blows.say(p, at.add(0, 2.6, 0), "NOON", GOLD, 1.5f);
            Blows.repeat(p, 16, 5, (o, i) -> {
                if (o.level() != l) return;
                Fx.sphere(l, ParticleTypes.FLAME, at, 1.6, 14);
                for (LivingEntity e : Blows.around(o, at.subtract(0, 3, 0), 7)) {
                    if (i % 2 == 0) Fx.line(l, ParticleTypes.FLAME, at, e.position().add(0, 1, 0), .8);
                    Blows.spell(o, e, Blows.power(s) * .4f);
                    e.igniteForSeconds(3);
                }
                if (i < 15) return;
                for (LivingEntity e : Blows.around(o, at.subtract(0, 3, 0), 8)) {
                    Blows.spell(o, e, Blows.power(s) * 3);
                    Blows.push(e, e.position().subtract(at).multiply(1, 0, 1).normalize().scale(.9).add(0, .5, 0));
                }
                Vis.ring(l, at.subtract(0, 3.2, 0), 9, GOLD, 16);
                Fx.sphere(l, ParticleTypes.LAVA, at, 2.5, 50);
                Fx.sound(l, at, Sounds.get("sfx.burst"), 1.5f, .9f);
                Blows.feel(o, at, 3, true);
            });
            return true;
        }

        @Override
        public void kill(ServerPlayer p, ItemStack s, LivingEntity dead) {
            Vec3 at = dead.position();
            Vis.disc(p.serverLevel(), at.add(0, .06, 0), 2.5f, ORANGE, 80);
            Blows.repeat(p, 8, 10, (o, i) -> Blows.around(o, at, 2.5).forEach(e -> {
                Blows.spell(o, e, Blows.power(s) * .3f);
                e.igniteForSeconds(2);
            }));
        }
    }

    private static final class Throat implements Power {
        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            ServerLevel l = p.serverLevel();
            Vec3 from = p.position(), to = Blows.spot(p, 30);
            BlockPos b = BlockPos.containing(to);
            if (!l.noCollision(p, p.getBoundingBox().move(to.subtract(from).add(0, .1, 0))) || l.getBlockState(b.below()).isAir()) return false;
            Fx.sound(l, from, Sounds.get("sfx.whoosh"), 1.2f, .7f);
            Blows.say(p, from.add(0, 2, 0), "GLORP", GOLD, 1.3f);
            Vis.beam(l, from.add(0, .8, 0), to.add(0, .8, 0), .9f, 0x4E8C7A, 14);
            Blows.line(p, from.add(0, .8, 0), to.add(0, .8, 0), 1.6).forEach(e -> Blows.hurt(p, e, Blows.power(s) * 1.6f));
            p.teleportTo(to.x, to.y + .1, to.z);
            p.resetFallDistance();
            Vis.ring(l, to.add(0, .1, 0), 5, ORANGE, 14);
            Fx.sound(l, to, Sounds.get("sfx.burst"), 1.2f, 1.2f);
            Blows.say(p, to.add(0, 2.4, 0), "POP", ORANGE, 1.8f);
            Blows.feel(p, to, 2, true);
            for (LivingEntity e : Blows.around(p, to, 5)) {
                Blows.hurt(p, e, Blows.power(s) * 2.6f);
                Blows.push(e, e.position().subtract(to).multiply(1, 0, 1).normalize().scale(1.1).add(0, .5, 0));
                Blows.stun(e, 30);
            }
            return true;
        }

        @Override
        public void shot(ServerPlayer p, ItemStack s, Shot shot, boolean full) {
            if (Blows.count(p, "throat", 4) < 4) return;
            Blows.say(p, p.getEyePosition().add(p.getLookAngle().scale(2)), "EEL!", GOLD, 1.3f);
            Vec3 from = p.getEyePosition(), to = from.add(p.getLookAngle().scale(18));
            Vis.beam(p.serverLevel(), from.subtract(0, .4, 0), to, 1.2f, GOLD, 12);
            for (LivingEntity e : Blows.line(p, from, to, 1.6)) {
                Blows.hurt(p, e, Blows.power(s) * 1.8f);
                Blows.stun(e, 20);
            }
        }
    }

    private static final class Icicles implements Power {
        private static Map<LivingEntity, Integer> cold(ServerPlayer p) {
            return Blows.keep(p, "icicles", java.util.WeakHashMap::new);
        }

        @Override
        public void landed(ServerPlayer p, ItemStack s, LivingEntity e, float damage, boolean heavy) {
            int n = cold(p).merge(e, 1, Integer::sum);
            Blows.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 50, n - 1);
            Blows.puff(p, Blows.top(e), ParticleTypes.SNOWFLAKE, n * 3, .4, .06);
            if (n < 5) return;
            cold(p).remove(e);
            e.setTicksFrozen(e.getTicksRequiredToFreeze() + 100);
            Blows.stun(e, 50);
            Vis.orb(p.serverLevel(), e.getBoundingBox().getCenter(), 1, 0xA9CFE0, 10);
        }

        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            boolean broke = false;
            for (LivingEntity e : Blows.around(p, p.position(), 10)) if (e.isFullyFrozen()) {
                e.setTicksFrozen(0);
                Blows.hurt(p, e, Blows.power(s) * 4);
                Blows.puff(p, e.getBoundingBox().getCenter(), ParticleTypes.SNOWFLAKE, 42, .6, .24);
                Fx.sound(p.level(), e.position(), net.minecraft.sounds.SoundEvents.GLASS_BREAK, 1, .8f);
                broke = true;
            }
            return broke;
        }
    }
}
