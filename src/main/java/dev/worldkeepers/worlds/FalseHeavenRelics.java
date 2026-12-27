package dev.worldkeepers.worlds;

import dev.worldkeepers.combat.Blows;
import dev.worldkeepers.combat.Power;
import dev.worldkeepers.combat.Relic;
import dev.worldkeepers.combat.Shot;
import dev.worldkeepers.combat.Vis;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Sounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Seven weapons that have learned something from a city where nothing ends. */
final class FalseHeavenRelics {
    private static final String NS = "false_heaven:";
    private static final int GOLD = 0xE7B84A, BRONZE = 0xD2A35A, WATER = 0x8FD0F0, PALM = 0xF3E2CC, IRON = 0xBFD7E6;

    private FalseHeavenRelics() {}

    static void init() {
        Relic.add(NS + "knell", new Knell());
        Relic.add(NS + "high_five", new HighFive());
        Relic.add(NS + "ninth_turn", new NinthTurn());
        Relic.add(NS + "absent_friends", new AbsentFriends());
        Relic.add(NS + "running_stitch", new RunningStitch());
        Relic.add(NS + "not_yet", new NotYet());
        Relic.add(NS + "four_all", new FourAll());
    }

    private static long time(ServerPlayer p) {
        return p.level().getGameTime();
    }

    // --- the bell one can sit under -----------------------------------------------------------------------------------

    private static final class Knell implements Power {
        private static final class Hood {
            long until;
            float stored;
        }

        private static Hood hood(ServerPlayer p) {
            return Blows.keep(p, "knell", Hood::new);
        }

        @Override
        public void slam(ServerPlayer p, ItemStack s, Vec3 at, float radius, float damage) {
            Blows.later(p, 26, o -> {
                Blows.around(o, at, radius).forEach(e -> Blows.hurt(o, e, damage * .6f));
                Vis.ring(o.serverLevel(), at.add(0, .1, 0), radius + 1, BRONZE, 14);
                Blows.say(o, at.add(0, 1.6, 0), "...dong", BRONZE, 1.1f);
                Fx.sound(o.level(), at, Sounds.get("sfx.bell"), 1, .6f);
            });
        }

        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            Hood h = hood(p);
            h.until = time(p) + 60;
            h.stored = 0;
            Shot bell = Blows.shot(p, s, Shot.ITEM, GOLD, 5.5f, 0, 0, 0);
            bell.item(s);
            bell.ghost = true;
            bell.life = 60;
            bell.fly(Vec3.ZERO);
            bell.onTick = now -> {
                if (now.owner() != null) now.setPos(now.owner().position().add(0, 1.1 + Math.max(0, now.life - 48) * .3, 0));
            };
            Blows.fly(p, s, bell);
            Blows.effect(p, MobEffects.MOVEMENT_SLOWDOWN, 60, 1);
            Blows.say(p, p.getEyePosition().add(0, 1, 0), "CLOP.", BRONZE, 1.6f);
            Fx.sound(p.level(), p.position(), Sounds.get("sfx.clank"), 1.3f, .6f);
            Blows.later(p, 60, o -> {
                float hit = Blows.power(s) * 4 + Math.min(h.stored * 2, Blows.power(s) * 5);
                for (LivingEntity e : Blows.around(o, o.position(), 8.5)) {
                    Blows.hurt(o, e, hit);
                    Blows.stun(e, 40);
                    Blows.push(e, e.position().subtract(o.position()).normalize().scale(1.2).add(0, .4, 0));
                }
                Vis.ring(o.serverLevel(), o.position().add(0, .1, 0), 9, GOLD, 18);
                Vis.orb(o.serverLevel(), o.position().add(0, 1, 0), 5, BRONZE, 10);
                Blows.say(o, o.getEyePosition().add(0, 1, 0), "DONNNNG!", GOLD, 2.4f);
                Fx.sound(o.level(), o.position(), Sounds.get("sfx.bell"), 2.4f, .5f);
                Blows.feel(o, o.position(), 3, true);
            });
            return true;
        }

        @Override
        public float hurt(ServerPlayer p, ItemStack s, DamageSource source, float amount) {
            Hood h = hood(p);
            if (time(p) >= h.until) return amount;
            h.stored += amount;
            Blows.say(p, p.getEyePosition().add(0, .6, 0), "TING", BRONZE, .9f);
            Fx.sound(p.level(), p.position(), Sounds.get("sfx.clang"), .9f, 1.3f);
            return 0;
        }
    }

    // --- not your hand ------------------------------------------------------------------------------------------------

    private static final class HighFive implements Power {
        @Override
        public void landed(ServerPlayer p, ItemStack s, LivingEntity target, float damage, boolean heavy) {
            if (Blows.count(p, "high_five", 3) < 3 || !target.isAlive()) return;
            Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize();
            Blows.push(target, look.scale(1.7).add(0, .45, 0));
            Blows.say(p, Blows.top(target), "POK!", PALM, 1.6f);
            Fx.sound(p.level(), target.position(), Sounds.get("sfx.bonk"), 1.2f, .8f);
            Set<LivingEntity> met = new HashSet<>(Set.of(target));
            Blows.repeat(p, 12, 1, (o, i) -> {
                if (!target.isAlive()) return;
                for (LivingEntity e : Blows.around(o, target.position().add(0, target.getBbHeight() / 2, 0), 1.4 + target.getBbWidth() / 2)) if (met.add(e)) {
                    Blows.hurt(o, e, damage * .8f);
                    Blows.hurt(o, target, damage * .4f);
                    Blows.push(e, look.scale(.9).add(0, .35, 0));
                    Blows.say(o, Blows.top(e), "KNOCK-ON!", GOLD, 1.3f);
                }
            });
        }

        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            Vec3 spot = Blows.ground(p, Blows.spot(p, 24)), dir = p.getLookAngle().multiply(1, 0, 1).normalize(), side = new Vec3(-dir.z, 0, dir.x);
            Vis.disc(p.serverLevel(), spot.add(0, .06, 0), 5.5f, PALM, 20);
            Blows.say(p, spot.add(0, 4, 0), "UP HIGH!", PALM, 1.3f);
            Shot hand = Blows.shot(p, s, Shot.ITEM, PALM, 13, 0, 1, 0);
            hand.item(s);
            hand.ghost = true;
            hand.setPos(spot.add(0, 20, 0));
            hand.fly(new Vec3(0, -.5, 0));
            hand.gravity(.08f);
            hand.onTick = now -> {
                if (now.getY() + now.getDeltaMovement().y > spot.y + 1) return;
                ServerPlayer o = now.owner();
                now.discard();
                if (o == null) return;
                for (LivingEntity e : Blows.around(o, spot, 5.8)) {
                    Blows.hurt(o, e, Blows.power(s) * 3.5f);
                    Blows.stun(e, 50);
                }
                for (int f = -2; f <= 2; f++) Vis.beam(o.serverLevel(), spot.add(side.scale(f * 1.6)).add(0, .3, 0), spot.add(side.scale(f * 2.6)).add(dir.scale(f == 2 ? 4 : 8)).add(0, .3, 0), .8f, PALM, 16);
                Vis.ring(o.serverLevel(), spot.add(0, .1, 0), 9, GOLD, 16);
                Blows.say(o, spot.add(0, 3, 0), "DOWN LOW!", GOLD, 2.6f);
                Fx.sound(o.level(), spot, Sounds.get("sfx.thud"), 2, .6f);
                Blows.feel(o, spot, 3, true);
            };
            Blows.fly(p, s, hand);
            return true;
        }
    }

    // --- the key ------------------------------------------------------------------------------------------------------

    private static final class NinthTurn implements Power {
        private static Map<LivingEntity, Long> locked(ServerPlayer p) {
            Map<LivingEntity, Long> m = Blows.keep(p, "ninth_locked", HashMap::new);
            m.entrySet().removeIf(e -> e.getValue() < time(p) || !e.getKey().isAlive());
            return m;
        }

        private static void lock(ServerPlayer p, ItemStack s, List<LivingEntity> who, float damage) {
            for (LivingEntity e : who) {
                locked(p).put(e, time(p) + 90);
                Blows.hurt(p, e, damage);
                Blows.stun(e, 70);
                Vec3 at = e.position();
                for (int i = 0; i < 4; i++) Vis.wall(p.serverLevel(), at.add(Math.cos(i * Math.PI / 2) * 1.2, 0, Math.sin(i * Math.PI / 2) * 1.2), i * 90 + 90, 2.4f, e.getBbHeight() + 1, IRON, 70);
                Blows.say(p, Blows.top(e), "CLICK.", IRON, 1.2f);
            }
            Fx.sound(p.level(), p.position(), Sounds.get("sfx.clank"), 1.5f, .8f);
        }

        @Override
        public void landed(ServerPlayer p, ItemStack s, LivingEntity target, float damage, boolean heavy) {
            Map<LivingEntity, Long> in = locked(p);
            float tough = Blows.power(s) * 7;
            List<LivingEntity> near = in.keySet().stream().filter(e -> e != target && e.level() == p.level() && e.distanceToSqr(target) <= 16).toList();
            boolean packed = target.getMaxHealth() >= tough && near.size() >= 2 && near.stream().allMatch(e -> e.getMaxHealth() >= tough);
            if (in.containsKey(target)) for (LivingEntity e : near) {
                Blows.hurt(p, e, damage * (packed ? 2 : .25f) / near.size());
                Fx.line(p.serverLevel(), ParticleTypes.ELECTRIC_SPARK, target.position().add(0, 1, 0), e.position().add(0, 1, 0), .5);
            }
            if (!heavy) return;
            long[] last = Blows.keep(p, "key_turn", () -> new long[]{-1});
            if (last[0] == time(p)) return;
            last[0] = time(p);
            int n = Blows.count(p, "ninth_turn", 9);
            Blows.say(p, p.getEyePosition().add(0, .7, 0), n < 9 ? n + "" : "NINE.", n < 9 ? IRON : GOLD, 1 + n * .12f);
            if (n < 9) return;
            lock(p, s, Blows.around(p, p.position(), 8), Blows.power(s) * 2.5f);
            Vis.ring(p.serverLevel(), p.position().add(0, .1, 0), 8, GOLD, 18);
            Blows.feel(p, p.position(), 3, true);
        }

        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            List<LivingEntity> who = Blows.cone(p, 9, 110).stream().limit(5).toList();
            if (who.isEmpty()) return false;
            lock(p, s, who, Blows.power(s) * 1.6f);
            Blows.say(p, p.getEyePosition().add(0, .7, 0), "STAY.", IRON, 1.6f);
            return true;
        }
    }

    // --- glasses ------------------------------------------------------------------------------------------------------

    private static final class AbsentFriends implements Power {
        @Override
        public void kill(ServerPlayer p, ItemStack s, LivingEntity dead) {
            Blows.keep(p, "round", () -> new boolean[1])[0] = true;
            Blows.say(p, Blows.top(dead), "REFILL!", 0xF2A052, 1.1f);
        }

        @Override
        public void shot(ServerPlayer p, ItemStack s, Shot shot, boolean full) {
            boolean[] round = Blows.keep(p, "round", () -> new boolean[1]);
            splash(shot, s);
            if (!round[0]) return;
            round[0] = false;
            for (int i = -1; i <= 1; i += 2) {
                Shot more = Blows.shot(p, s, Shot.ITEM, 0xF2A052, .8f, shot.damage, 1.3f, i * 13);
                more.item(s);
                more.gravity(.03f);
                splash(more, s);
                Blows.fly(p, s, more);
            }
        }

        private static void splash(Shot shot, ItemStack s) {
            shot.onEnd = (now, at) -> {
                ServerPlayer o = now.owner();
                if (o == null) return;
                for (LivingEntity e : Blows.around(o, at, 2.4)) if (!now.seen.contains(e)) Blows.hurt(o, e, Blows.power(s) * .15f);
                Vis.ring(o.serverLevel(), at, 2.4f, 0xF2A052, 8);
                Fx.sound(o.level(), at, Sounds.get("minecraft:block.glass.break"), .8f, 1.3f);
            };
        }

        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            Blows.say(p, p.getEyePosition().add(0, .9, 0), "TO US!", GOLD, 2);
            Vis.disc(p.serverLevel(), p.position().add(0, .06, 0), 10, 0xF2A052, 34);
            Fx.sound(p.level(), p.position(), Sounds.get("minecraft:block.amethyst_block.chime"), 2, 1.2f);
            Blows.around(p, p.position(), 10).forEach(e -> {
                Blows.stun(e, 60);
                Blows.say(p, Blows.top(e), "CHEERS", 0xF2A052, .9f);
            });
            Blows.later(p, 30, o -> {
                for (LivingEntity e : Blows.around(o, o.position(), 10.5)) Blows.hurt(o, e, Blows.power(s) * 2.5f);
                for (ServerPlayer f : o.serverLevel().players()) if (f.distanceTo(o) < 10) {
                    f.heal(8);
                    Blows.effect(f, MobEffects.DAMAGE_BOOST, 120, 0);
                }
                Vis.ring(o.serverLevel(), o.position().add(0, .1, 0), 11, GOLD, 14);
                Blows.say(o, o.getEyePosition().add(0, .9, 0), "CLINK!", GOLD, 2.4f);
                Blows.feel(o, o.position(), 2, true);
            });
            return true;
        }
    }

    // --- needle and thread --------------------------------------------------------------------------------------------

    private static final class RunningStitch implements Power {
        private static LinkedHashMap<LivingEntity, Long> sewn(ServerPlayer p) {
            LinkedHashMap<LivingEntity, Long> m = Blows.keep(p, "sewn", LinkedHashMap::new);
            m.entrySet().removeIf(e -> e.getValue() < time(p) || !e.getKey().isAlive() || e.getKey().level() != p.level() || e.getKey().distanceTo(p) > 32);
            return m;
        }

        @Override
        public void landed(ServerPlayer p, ItemStack s, LivingEntity target, float damage, boolean heavy) {
            LinkedHashMap<LivingEntity, Long> all = sewn(p);
            if (all.put(target, time(p) + 200) == null) {
                Blows.say(p, Blows.top(target), "STITCH " + all.size(), GOLD, .9f);
                Fx.sound(p.level(), target.position(), Sounds.get("minecraft:item.crossbow.quick_charge_3"), .8f, 1.6f);
            }
            if (all.size() > 7) all.remove(all.keySet().iterator().next());
            float share = all.size() >= 3 && all.size() <= 5 ? 2 : .25f;
            for (LivingEntity e : List.copyOf(all.keySet())) if (e != target) Blows.hurt(p, e, damage * share / (all.size() - 1));
        }

        @Override
        public void held(ServerPlayer p, ItemStack s) {
            if (p.tickCount % 6 != 0) return;
            LivingEntity last = null;
            for (LivingEntity e : sewn(p).keySet()) {
                if (last != null) Vis.beam(p.serverLevel(), last.position().add(0, last.getBbHeight() * .6, 0), e.position().add(0, e.getBbHeight() * .6, 0), .07f, GOLD, 8);
                last = e;
            }
        }

        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            List<LivingEntity> all = List.copyOf(sewn(p).keySet());
            if (all.isEmpty()) return false;
            Vec3 mid = Vec3.ZERO;
            for (LivingEntity e : all) mid = mid.add(e.position().scale(1. / all.size()));
            Vec3 to = all.size() == 1 ? p.position().add(p.getLookAngle().multiply(2, 0, 2)) : mid;
            for (LivingEntity e : all) {
                Blows.push(e, to.subtract(e.position()).scale(.34).add(0, .3, 0));
                Blows.stun(e, 30);
            }
            Blows.say(p, to.add(0, 3, 0), "GATHER!", GOLD, 1.8f);
            Fx.sound(p.level(), to, Sounds.get("sfx.whoosh"), 1.4f, .8f);
            Blows.later(p, 11, o -> {
                for (LivingEntity e : all) if (e.isAlive()) Blows.hurt(o, e, Blows.power(s) * (2.4f + all.size() * .6f));
                Vis.ring(o.serverLevel(), to.add(0, .1, 0), 5, GOLD, 12);
                Blows.say(o, to.add(0, 2, 0), "SNIP!", 0xFFF0B8, 2);
                Blows.feel(o, to, 2, true);
                sewn(o).clear();
            });
            return true;
        }
    }

    // --- arrows that wait ---------------------------------------------------------------------------------------------

    private static final class NotYet implements Power {
        private static List<Shot> air(ServerPlayer p) {
            List<Shot> l = Blows.keep(p, "not_yet", ArrayList::new);
            l.removeIf(a -> a.isRemoved() || a.level() != p.level());
            return l;
        }

        @Override
        public void shot(ServerPlayer p, ItemStack s, Shot shot, boolean full) {
            Vec3 from = p.getEyePosition();
            shot.life = 500;
            shot.pierce = 0;
            shot.onTick = now -> {
                if (now.position().distanceTo(from) < (full ? 11 : 7)) return;
                now.onTick = a -> {
                    if (a.tickCount % 12 == 0) ((net.minecraft.server.level.ServerLevel) a.level()).sendParticles(ParticleTypes.WAX_OFF, a.getX(), a.getY(), a.getZ(), 1, .05, .05, .05, 0);
                };
                now.gravity(0);
                Vec3 v = now.getDeltaMovement();
                now.fly(v.normalize().scale(.002));
                ServerPlayer o = now.owner();
                if (o == null) return;
                List<Shot> all = air(o);
                all.add(now);
                if (all.size() > 20) all.removeFirst().discard();
                Blows.say(o, now.position(), "...", WATER, .7f);
            };
        }

        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            List<Shot> all = List.copyOf(air(p));
            if (all.isEmpty()) {
                Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize(), side = new Vec3(-look.z, 0, look.x);
                for (int i = -2; i <= 2; i++) {
                    Shot a = Blows.shot(p, s, Shot.ARROW, WATER, 1, Blows.power(s) * .6f, 0, 0);
                    a.setPos(p.getEyePosition().add(side.scale(i * 1.1)).add(0, 1.2 - Math.abs(i) * .3, 0));
                    a.ghost = true;
                    a.life = 500;
                    a.fly(look.scale(.002));
                    Blows.fly(p, s, a);
                    air(p).add(a);
                }
                Blows.say(p, p.getEyePosition().add(0, .7, 0), "WAIT.", WATER, 1.2f);
                Fx.sound(p.level(), p.position(), Sounds.get("sfx.bell"), .8f, 2);
                return true;
            }
            air(p).clear();
            LivingEntity aim = Blows.aim(p, 48);
            Vec3 spot = Blows.spot(p, 48);
            Blows.say(p, p.getEyePosition().add(0, .7, 0), "NOW.", WATER, 1.6f + all.size() * .05f);
            Fx.sound(p.level(), p.position(), Sounds.get("sfx.bell"), 1.2f, 1.6f);
            for (int i = 0; i < all.size(); i++) {
                Shot a = all.get(i);
                Blows.later(p, 1 + i / 2, o -> {
                    if (a.isRemoved()) return;
                    List<LivingEntity> near = Blows.around(o, a.position(), 22);
                    LivingEntity to = aim != null && aim.isAlive() ? aim : near.isEmpty() ? null : near.getFirst();
                    a.onTick = x -> {};
                    a.seen.clear();
                    a.ghost = false;
                    a.life = 40;
                    a.damage *= 1.25f;
                    a.homing = to;
                    a.shoot((to == null ? spot : to.getBoundingBox().getCenter()).subtract(a.position()), 2.4f);
                    Vis.beam(o.serverLevel(), a.position(), a.position().add(a.getDeltaMovement().scale(2)), .12f, WATER, 6);
                });
            }
            return true;
        }
    }

    // --- the practice machine -----------------------------------------------------------------------------------------

    private static final class FourAll implements Power {
        private static final String[] SCORE = {"ONE", "TWO", "THREE", "FOUR", "ALL!"};

        private static void bounce(Shot shot, ItemStack s, int n, float base) {
            shot.item(new ItemStack(FalseHeaven.item("used_ball")));
            shot.pierce = 0;
            shot.onHit = (now, enemy) -> {
                ServerPlayer o = now.owner();
                if (o == null) return;
                Vec3 at = enemy.getBoundingBox().getCenter();
                Blows.say(o, at.add(0, 1, 0), SCORE[n], n < 4 ? 0xFBF1DC : GOLD, 1 + n * .2f);
                Fx.sound(o.level(), at, Sounds.get("sfx.boing"), 1, .8f + n * .15f);
                Vis.ring(o.serverLevel(), at, 1.5f + n * .5f, GOLD, 8);
                if (n == 4) return;
                LivingEntity next = Blows.around(o, at, 5).stream().filter(e -> !now.seen.contains(e)).findFirst().orElse(null);
                if (next == null) return;
                Vec3 dir = next.getBoundingBox().getCenter().subtract(at).normalize();
                Shot b = Blows.shot(o, s, Shot.ITEM, GOLD, .7f, base * (n == 3 ? 1.25f : .25f), 1, 0);
                b.setPos(at);
                b.fly(dir.scale(1.2));
                b.seen.addAll(now.seen);
                b.homing = next;
                bounce(b, s, n + 1, base);
                Blows.fly(o, s, b);
            };
        }

        @Override
        public void shot(ServerPlayer p, ItemStack s, Shot shot, boolean full) {
            bounce(shot, s, 0, shot.damage);
        }

        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            Blows.say(p, p.getEyePosition().add(0, .7, 0), "NEW BALLS, PLEASE", GOLD, 1.4f);
            Blows.repeat(p, 5, 4, (o, i) -> {
                Shot b = Blows.shot(o, s, Shot.ITEM, GOLD, 1, Blows.power(s) * .2f, 1.4f, (i - 2) * 9);
                b.gravity(.015f);
                bounce(b, s, 0, b.damage);
                Blows.fly(o, s, b);
                Fx.sound(o.level(), o.position(), Sounds.get("sfx.bonk"), 1, .9f + i * .1f);
            });
            Blows.fling(p, p.getLookAngle().scale(-.6).add(0, .2, 0), true);
            return true;
        }
    }
}
