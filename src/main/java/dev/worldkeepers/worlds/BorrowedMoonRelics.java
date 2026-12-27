package dev.worldkeepers.worlds;

import dev.worldkeepers.combat.*;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Sounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Six weapons that move weight about. */
final class BorrowedMoonRelics {
    private static final String NS = "borrowed_moon:";
    private static final int GLOW = 0x8FB7FF, SEA = 0x8FD0DC, BRASS = 0xF0CF7A, IRON = 0xC3CCD6;

    private BorrowedMoonRelics() {}

    static void init() {
        Relic.add(NS + "last_cut", new LastCut());
        Relic.add(NS + "anchor_four", new AnchorFour());
        Relic.add(NS + "good_rod", new GoodRod());
        Relic.add(NS + "stapler", new Stapler());
        Relic.add(NS + "weathercock", new Weathercock());
        Relic.add(NS + "pocket_moon", new PocketMoon());
    }

    private static boolean heavy(LivingEntity e) {
        return e.getBbHeight() > 2.6 || e.getBbWidth() > 2;
    }

    private static final class LastCut implements Power {
        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize(), at = Blows.ground(p, p.position().add(look.scale(5)).add(0, 1, 0));
            BorrowedMoonExtra.square(p.serverLevel(), at, 3, 30);
            Vis.wall(p.serverLevel(), at.add(look.scale(3.4)), p.getYRot(), 7, 3, GLOW, 12);
            Vis.disc(p.serverLevel(), at.add(0, .1, 0), 4.4f, GLOW, 30);
            Blows.say(p, at.add(0, 2, 0), "BORROWED", 0xE8C33B, 1.4f);
            Fx.sound(p.level(), at, Sounds.get("sfx.crack"), 1.4f, .8f);
            List<LivingEntity> up = Blows.around(p, at, 4.6);
            up.forEach(e -> {
                Blows.hurt(p, e, Blows.power(s) * 1.5f);
                Blows.push(e, new Vec3(0, 1.15, 0));
                Blows.stun(e, 34);
            });
            Blows.later(p, 26, o -> {
                up.stream().filter(LivingEntity::isAlive).forEach(e -> {
                    Blows.push(e, new Vec3(0, -1.6, 0));
                    Blows.hurt(o, e, Blows.power(s) * 3.5f);
                });
                Vis.ring(o.serverLevel(), at.add(0, .1, 0), 6, GLOW, 12);
                Blows.say(o, at.add(0, 2, 0), "RETURNED", 0xE8C33B, 1.7f);
                Blows.feel(o, at, 3, true);
            });
            return true;
        }
    }

    private static final class AnchorFour implements Power {
        private static void sea(ServerPlayer p, ItemStack s, Vec3 at, float hits) {
            Vis.ring(p.serverLevel(), at.add(0, .1, 0), 5, SEA, 14);
            Blows.puff(p, at.add(0, .6, 0), ParticleTypes.SPLASH, 60, 2.2, .3);
            Fx.sound(p.level(), at, SoundEvents.GENERIC_SPLASH, 1.3f, .6f);
            Blows.around(p, at, 5).forEach(e -> {
                Blows.hurt(p, e, Blows.power(s) * hits);
                Blows.push(e, at.subtract(e.position()).multiply(1, 0, 1).scale(.16).add(0, .25, 0));
            });
        }

        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            Shot a = Blows.shot(p, s, Shot.ITEM, SEA, 1.5f, Blows.power(s), 1.7f, 0);
            a.item(s.copy());
            a.life = 16;
            a.onTick = now -> {
                if (now.owner() != null) Vis.beam(now.owner().serverLevel(), now.owner().getEyePosition().add(0, -.4, 0), now.position(), .12f, IRON, 2);
            };
            a.onHit = (now, e) -> {
                ServerPlayer o = now.owner();
                if (o == null) return;
                Vec3 way = e.position().subtract(o.position());
                boolean big = heavy(e);
                if (big) Blows.fling(o, way.normalize().scale(Math.min(2, way.length() * .17)).add(0, .35, 0), true);
                else {
                    Blows.push(e, way.normalize().scale(-Math.min(2.2, way.length() * .2)).add(0, .35, 0));
                    Blows.stun(e, 30);
                }
                Blows.say(o, e.position().add(0, e.getBbHeight() + .4, 0), big ? "ANCHORED" : "HEAVE", SEA, 1.4f);
                Blows.later(o, 10, q -> sea(q, s, big ? Blows.ground(q, e.position()) : q.position(), 3.2f));
            };
            Blows.fly(p, s, a);
            Fx.sound(p.level(), p.position(), Sounds.get("sfx.clank"), 1.2f, .6f);
            return true;
        }

        @Override
        public void slam(ServerPlayer p, ItemStack s, Vec3 at, float radius, float damage) {
            if (Blows.count(p, "anchor", 3) == 3) sea(p, s, at, .6f);
        }
    }

    private static final class GoodRod implements Power {
        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            List<LivingEntity> on = Blows.around(p, p.position(), 10);
            if (on.isEmpty()) {
                Blows.say(p, Blows.top(p), "NOBODY TO WEIGH", BRASS, 1);
                return false;
            }
            float lost = 1 - p.getHealth() / p.getMaxHealth(), hits = 2 + 6 * lost;
            for (LivingEntity e : on) {
                Vis.pillar(p.serverLevel(), e.position(), e.getBbWidth() + .5f, 9, BRASS, 16);
                Vis.beam(p.serverLevel(), Blows.top(p).add(0, .8, 0), e.position().add(0, 6, 0), .1f, BRASS, 14);
            }
            Blows.say(p, Blows.top(p).add(0, .6, 0), Math.round(lost * 160) / 10f + " OUNCES", BRASS, 1.3f);
            Fx.sound(p.level(), p.position(), Sounds.get("sfx.clank"), 1, .7f);
            Blows.later(p, 14, o -> {
                on.stream().filter(LivingEntity::isAlive).forEach(e -> {
                    Blows.spell(o, e, Blows.power(s) * hits);
                    Blows.push(e, new Vec3(0, -.9, 0));
                    Vis.ring(o.serverLevel(), e.position().add(0, .1, 0), 2.2f, BRASS, 10);
                });
                o.heal(o.getMaxHealth() * lost * .25f);
                Blows.feel(o, o.position(), 2, true);
            });
            return true;
        }
    }

    /** Whoever is stapled together shares every bolt. */
    private static final class Stapler implements Power {
        private static final class Row {
            final Set<LivingEntity> in = new LinkedHashSet<>();
            long until;
        }

        private static Row row(ServerPlayer p) {
            return Blows.keep(p, "staples", Row::new);
        }

        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            LivingEntity first = Blows.aim(p, 26);
            List<LivingEntity> all = Blows.around(p, first == null ? Blows.spot(p, 18) : first.position(), 9);
            if (all.isEmpty()) return false;
            Row r = row(p);
            r.in.clear();
            all.stream().limit(5).forEach(r.in::add);
            r.until = p.level().getGameTime() + 200;
            Vec3 from = p.getEyePosition().add(0, -.3, 0);
            for (LivingEntity e : r.in) {
                Vis.beam(p.serverLevel(), from, e.getBoundingBox().getCenter(), .35f, IRON, 16);
                Blows.stun(e, 24);
                Blows.hurt(p, e, Blows.power(s) * 1.2f);
                from = e.getBoundingBox().getCenter();
            }
            Blows.say(p, from.add(0, 1.6, 0), "KA-CHUNK", IRON, 1.7f);
            Fx.sound(p.level(), from, SoundEvents.PISTON_EXTEND, 1.6f, .5f);
            Blows.feel(p, from, 2, true);
            return true;
        }

        @Override
        public void shot(ServerPlayer p, ItemStack s, Shot shot, boolean full) {
            var before = shot.onHit;
            shot.onHit = (now, e) -> {
                before.accept(now, e);
                ServerPlayer o = now.owner();
                if (o == null) return;
                Row r = row(o);
                if (o.level().getGameTime() > r.until || !r.in.contains(e)) return;
                List<LivingEntity> near = r.in.stream().filter(x -> x != e && x.isAlive() && x.level() == o.level() && x.distanceToSqr(e) <= 25).toList();
                for (LivingEntity x : near) {
                    Blows.hurt(o, x, now.damage * (near.size() == 4 ? .5f : .1f));
                    Vis.beam(o.serverLevel(), e.getBoundingBox().getCenter(), x.getBoundingBox().getCenter(), .15f, 0xFF6A3C, 6);
                }
            };
        }
    }

    private static final class Weathercock implements Power {
        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            Vis.ring(p.serverLevel(), p.position().add(0, .2, 0), 9, BRASS, 14);
            Blows.say(p, Blows.top(p).add(0, .7, 0), "COCK-A-DOODLE-DOO", 0xFFD25A, 1.6f);
            Fx.sound(p.level(), p.position(), SoundEvents.GOAT_SCREAMING_PREPARE_RAM, 1.6f, 1.5f);
            Blows.around(p, p.position(), 9).forEach(e -> {
                Blows.hurt(p, e, Blows.power(s) * 2);
                Blows.push(e, new Vec3(0, heavy(e) ? .2 : .9, 0));
                Blows.stun(e, 40);
            });
            Blows.fling(p, new Vec3(0, .85, 0), true);
            return true;
        }

        @Override
        public float hit(ServerPlayer p, ItemStack s, LivingEntity target, float damage, boolean heavy) {
            return p.onGround() ? damage : damage * 2;
        }
    }

    private static final class PocketMoon implements Power {
        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            Blows.say(p, Blows.top(p).add(0, .6, 0), "TIDE", GLOW, 1.4f);
            Fx.sound(p.level(), p.position(), Sounds.get("sfx.boing"), 1, .5f);
            Blows.repeat(p, 80, 1, (o, i) -> {
                double a = i * .24, r = 2 + Math.min(3.5, i * .15);
                Vec3 at = o.position().add(Math.cos(a) * r, 1.1 + Math.sin(i * .1) * .4, Math.sin(a) * r);
                Vis.orb(o.serverLevel(), at, 1.1f, 0xE8E4D8, 3);
                if (i % 2 == 0) Blows.puff(o, at, ParticleTypes.END_ROD, 1, .2, .01);
                if (i % 6 == 0) Blows.around(o, at, 2.4).forEach(e -> Blows.hurt(o, e, Blows.power(s) * .8f));
                if (i % 3 == 0) Blows.around(o, o.position(), 9).forEach(e -> {
                    Vec3 d = o.position().subtract(e.position()).multiply(1, 0, 1);
                    if (d.lengthSqr() > 4) Blows.push(e, d.normalize().scale(.16).add(new Vec3(d.z, 0, -d.x).normalize().scale(.22)).add(0, .05, 0));
                });
                if (i < 79) return;
                Blows.around(o, at, 4.5).forEach(e -> Blows.hurt(o, e, Blows.power(s) * 2.5f));
                Vis.ring(o.serverLevel(), at.add(0, -.8, 0), 5, GLOW, 12);
                Blows.say(o, at.add(0, 1, 0), "OUT", GLOW, 1.4f);
                Blows.feel(o, at, 2, true);
            });
            return true;
        }
    }
}
