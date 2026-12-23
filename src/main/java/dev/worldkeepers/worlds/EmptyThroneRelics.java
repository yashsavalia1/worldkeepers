package dev.worldkeepers.worlds;

import dev.worldkeepers.combat.Blows;
import dev.worldkeepers.combat.Power;
import dev.worldkeepers.combat.Relic;
import dev.worldkeepers.combat.Vis;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Six tools that people used to hold a world together with. */
final class EmptyThroneRelics {
    private static final String NS = "empty_throne:";
    private static final int GOLD = 0xD6BD7E, NIGHT = 0x8BA4E8, DOOR = 0xFFD98A, GREEN = 0x4FA070, BLUE = 0x5F9BE0, PAPER = 0xEFE9DC, CLOUD = 0x7E8794;

    private EmptyThroneRelics() {}

    static void init() {
        Relic.add(NS + "plumb_hammer", new Level());
        Relic.add(NS + "long_snuffer", new Snuffer());
        Relic.add(NS + "which_door", new Door());
        Relic.add(NS + "best_umbrella", new Umbrella());
        Relic.add(NS + "first_line", new Line());
        Relic.add(NS + "paper_dart", new Dart());
    }

    private static final class Still {
        Vec3 at = Vec3.ZERO;
        int ticks;
    }

    private static final class Level implements Power {
        @Override
        public void held(ServerPlayer p, ItemStack s) {
            Still still = Blows.keep(p, "level", Still::new);
            still.ticks = p.position().distanceToSqr(still.at) < .002 ? still.ticks + 1 : 0;
            still.at = p.position();
            if (still.ticks == 16) Vis.ring(p.serverLevel(), p.position().add(0, .1, 0), 1.6f, GOLD, 10);
        }

        @Override
        public void landed(ServerPlayer p, ItemStack s, LivingEntity target, float damage, boolean heavy) {
            Still still = Blows.keep(p, "level", Still::new);
            if (still.ticks < 16) return;
            still.ticks = 0;
            Vis.ring(p.serverLevel(), target.position().add(0, .1, 0), 4, GOLD, 12);
            Blows.say(p, Blows.top(target), "LEVEL!", GOLD, 1.2f);
            for (LivingEntity e : Blows.around(p, target.position(), 4)) if (e != target) Blows.hurt(p, e, damage * .7f);
        }

        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            var all = Blows.around(p, p.position(), 11);
            Vis.disc(p.serverLevel(), p.position().add(0, .1, 0), 11, GOLD, 24);
            Vis.ring(p.serverLevel(), p.position().add(0, .1, 0), 11, GOLD, 24);
            for (LivingEntity e : all) {
                Blows.push(e, new Vec3(0, -2.2, 0));
                Blows.stun(e, 40);
                Blows.hurt(p, e, Blows.power(s) * 1.3f);
            }
            Blows.say(p, p.position().add(0, 2.4, 0), "EVERYBODY DOWN!", GOLD, 1.5f);
            Blows.feel(p, p.position(), 3, true);
            return true;
        }
    }

    private static final class Snuffer implements Power {
        private record Light(Vec3 at, long until) {}

        private static List<Light> lights(ServerPlayer p) {
            List<Light> all = Blows.keep(p, "lights", ArrayList::new);
            all.removeIf(l -> l.until < p.level().getGameTime() || l.at.distanceToSqr(p.position()) > 40 * 40);
            return all;
        }

        @Override
        public void kill(ServerPlayer p, ItemStack s, LivingEntity dead) {
            Light light = new Light(dead.position().add(0, 1, 0), p.level().getGameTime() + 200);
            lights(p).add(light);
            Blows.repeat(p, 20, 10, (o, i) -> {
                if (!lights(o).contains(light)) return;
                Vis.orb(o.serverLevel(), light.at, .45f, DOOR, 12);
                if (i % 3 == 0) Vis.ring(o.serverLevel(), light.at.add(0, -.9, 0), 5, NIGHT, 14);
                for (LivingEntity e : Blows.around(o, light.at, 5)) Blows.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 2);
            });
        }

        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            List<Vec3> all = new ArrayList<>(lights(p).stream().map(Light::at).toList());
            Blows.around(p, p.position(), 12).stream().sorted(Comparator.comparingDouble(p::distanceToSqr)).limit(3).forEach(e -> all.add(Blows.top(e)));
            if (all.isEmpty()) return false;
            lights(p).clear();
            for (Vec3 at : all) Vis.orb(p.serverLevel(), at, .5f, DOOR, 14);
            Blows.say(p, p.position().add(0, 2.4, 0), "LAST ROUND.", NIGHT, 1.4f);
            for (int i = 0; i < all.size(); i++) {
                Vec3 at = all.get(i);
                Blows.later(p, 14 + i * 4, o -> {   // one after the other, like down a corridor
                    Vis.orb(o.serverLevel(), at, 3.5f, NIGHT, 8);
                    Blows.puff(o, at, ParticleTypes.SMOKE, 12, .2, .03);
                    for (LivingEntity e : Blows.around(o, at, 4)) Blows.hurt(o, e, Blows.power(s) * 1.3f);
                    Blows.feel(o, at, 1, false);
                });
            }
            return true;
        }
    }

    private static final class Door implements Power {
        private static void frame(ServerPlayer p, Vec3 at, float yaw) {
            Vis.wall(p.serverLevel(), at, yaw, 1.4f, 2.4f, DOOR, 12);
            Blows.puff(p, at.add(0, 1.2, 0), ParticleTypes.WAX_ON, 10, .4, .1);
        }

        @Override
        public void landed(ServerPlayer p, ItemStack s, LivingEntity target, float damage, boolean heavy) {
            if (Blows.count(p, "door", 4) != 4) return;
            Vec3 in = p.getLookAngle().multiply(1, 0, 1).normalize(), behind = target.position().add(in.scale(1.6));
            frame(p, behind, p.getYRot());
            Blows.later(p, 6, o -> {
                if (!target.isAlive()) return;
                Vis.slash(o.serverLevel(), target.position().add(0, 1, 0), o.getYRot() + 180, 0, 20, 2, 140, DOOR, 6);
                Blows.hurt(o, target, damage * .9f);
            });
        }

        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            LivingEntity t = Blows.aim(p, 16);
            Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize(), from = p.position(), to = null;
            for (double d = t == null ? 8 : 1.8; d > .5 && to == null; d -= .6) {
                Vec3 at = t == null ? from.add(look.scale(d)) : t.position().add(t.position().subtract(from).multiply(1, 0, 1).normalize().scale(d));
                AABB box = p.getBoundingBox().move(at.subtract(from));
                if (p.level().noCollision(p, box) && !p.level().noCollision(p, box.move(0, -3, 0))) to = at;
            }
            if (to == null) return false;
            frame(p, from, p.getYRot());
            float yaw = t == null ? p.getYRot() : (float) Math.toDegrees(Math.atan2(-(t.getX() - to.x), t.getZ() - to.z));
            p.teleportTo(p.serverLevel(), to.x, to.y, to.z, yaw, p.getXRot());
            p.resetFallDistance();
            frame(p, to, yaw);
            if (t != null) Blows.hurt(p, t, Blows.power(s) * 1.4f);
            Blows.say(p, to.add(0, 2.4, 0), "THIS ONE!", DOOR, 1.2f);
            return true;
        }
    }

    private static final class Umbrella implements Power {
        @Override
        public float hurt(ServerPlayer p, ItemStack s, DamageSource source, float amount) {
            if (!p.isCrouching()) return amount;
            Vis.disc(p.serverLevel(), p.position().add(0, 2.1, 0), 1.4f, GREEN, 6);
            return amount * .67f;
        }

        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            LivingEntity[] under = {Blows.aim(p, 24)};
            if (under[0] == null) under[0] = nearest(p, p.position(), 8);
            if (under[0] == null) return false;
            Blows.say(p, Blows.top(under[0]).add(0, 1.4, 0), "IT RAINS!", GREEN, 1.4f);
            float drop = Blows.power(s) * .3f;
            Blows.repeat(p, 20, 8, (o, i) -> {
                if (!under[0].isAlive() || under[0].level() != o.level()) under[0] = nearest(o, under[0].position(), 12);
                if (under[0] == null) under[0] = o;   // nobody left: it rains on its owner, which is what the umbrella is for
                Vec3 cloud = Blows.top(under[0]).add(0, 2.2, 0);
                for (int k = 0; k < 3; k++) Vis.disc(o.serverLevel(), cloud.add((k - 1) * .8, k % 2 * .3, (k - 1) * .4), 1.5f, CLOUD, 10);
                Blows.puff(o, cloud, ParticleTypes.FALLING_WATER, 24, 1.1, 0);
                if (under[0] == o) return;
                boolean flash = i % 5 == 4;
                if (flash) Vis.beam(o.serverLevel(), cloud, under[0].position(), .25f, DOOR, 5);
                for (LivingEntity e : Blows.around(o, under[0].position(), flash ? 3.5 : 2)) {
                    Blows.hurt(o, e, flash ? drop * 3 : drop);
                    Blows.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 20, 1);
                }
            });
            return true;
        }

        private static LivingEntity nearest(ServerPlayer p, Vec3 at, double r) {
            return Blows.around(p, at, r).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(at))).orElse(null);
        }
    }

    private static final class Line implements Power {
        @Override
        public void landed(ServerPlayer p, ItemStack s, LivingEntity target, float damage, boolean heavy) {
            Vec3 mid = target.position().add(0, target.getBbHeight() * .5, 0), off = p.getLookAngle().cross(new Vec3(0, 1, 0)).normalize().scale(2.4);
            Vis.beam(p.serverLevel(), mid.subtract(off), mid.add(off), .08f, PAPER, 16);
            Blows.later(p, 14, o -> {
                Vis.beam(o.serverLevel(), mid.subtract(off), mid.add(off), .3f, BLUE, 5);
                Blows.line(o, mid.subtract(off), mid.add(off), 1).forEach(e -> Blows.hurt(o, e, damage * .35f));
            });
        }

        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            Vec3 look = p.getLookAngle(), flat = look.multiply(1, 0, 1).normalize();
            double up = Math.clamp(look.y, p.onGround() ? 0 : -.6, .6);
            Vec3 dir = new Vec3(flat.x * Math.sqrt(1 - up * up), up, flat.z * Math.sqrt(1 - up * up)), a = p.position(), side = new Vec3(-flat.z, 0, flat.x);
            ServerLevel l = p.serverLevel();
            // A descending line would collide with the floor it just drew.
            double far = 1;
            while (far < 24 && l.noCollision(p, p.getBoundingBox().move(dir.scale(far)))) far += .5;
            if (far < 3) return false;
            var chalk = EmptyThroneExtra.Chalk.of(l);
            for (double d = 1; d < far; d += .5) {
                Vec3 at = a.add(dir.scale(d));
                for (int w = -1; w <= 1; w++) {
                    BlockPos under = BlockPos.containing(at.add(side.scale(w))).below();
                    // A floor nobody sees and nobody can take home. What one sees is the line.
                    if (l.getEntitiesOfClass(LivingEntity.class, new AABB(under)).isEmpty()) chalk.draw(l, under, Blocks.BARRIER.defaultBlockState(), 200);
                }
            }
            double end = far - 1;
            Vec3 b = a.add(dir.scale(end));
            Blows.say(p, p.position().add(0, 2.4, 0), "THIS WAY!", BLUE, 1.4f);
            Blows.line(p, a.add(0, 1, 0), b.add(0, 1, 0), 1.4).forEach(e -> {
                Blows.hurt(p, e, Blows.power(s) * 1.4f);
                Blows.push(e, side.scale(side.dot(e.position().subtract(a)) < 0 ? -.9 : .9).add(0, .3, 0));
            });
            Blows.repeat(p, 20, 10, (o, i) -> {
                for (int w = -1; w <= 1; w++) Vis.beam(l, a.add(side.scale(w * 1.3)), b.add(side.scale(w * 1.3)), w == 0 ? .16f : .06f, w == 0 ? PAPER : BLUE, 12);
            });
            Blows.repeat(p, 40, 2, (o, i) -> {
                double on = o.position().subtract(a).dot(dir);
                Vec3 off = o.position().subtract(a.add(dir.scale(on)));
                if (o.level() == l && !o.isCrouching() && on > -1 && on < end - 1 && off.length() < 2) Blows.fling(o, dir.scale(.62).add(0, .08, 0).subtract(off.scale(.15)), true);
            });
            return true;
        }
    }

    private static final class Dart implements Power {
        @Override
        public float hit(ServerPlayer p, ItemStack s, LivingEntity target, float damage, boolean heavy) {
            double up = Math.clamp((p.getY() - target.getY()) / 8, 0, 1);
            if (up > .6) Blows.say(p, Blows.top(target), "FROM UP THERE!", 0xB5402F, 1.1f);
            return damage * (1 + (float) up);
        }

        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            Vec3 look = p.getLookAngle();
            Blows.fling(p, new Vec3(look.x * 1.6, Math.max(.7, look.y + .7), look.z * 1.6), true);
            Blows.effect(p, MobEffects.SLOW_FALLING, 160, 0);
            Blows.repeat(p, 30, 5, (o, i) -> {
                if (o.onGround()) return;
                Vec3 v = o.getLookAngle();
                if (i > 1) Blows.fling(o, new Vec3(v.x * .85, Math.max(-.25, o.getDeltaMovement().y), v.z * .85), true);
                Blows.puff(o, o.position(), ParticleTypes.CLOUD, 2, .2, .01);
            });
            Blows.say(p, p.position().add(0, 2.4, 0), "WHEEE!", PAPER, 1.2f);
            return true;
        }
    }
}
