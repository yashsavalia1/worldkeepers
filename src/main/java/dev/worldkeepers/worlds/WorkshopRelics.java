package dev.worldkeepers.worlds;

import dev.worldkeepers.combat.Blows;
import dev.worldkeepers.combat.Power;
import dev.worldkeepers.combat.Relic;
import dev.worldkeepers.combat.Shot;
import dev.worldkeepers.combat.Vis;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.core.Sounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Five weapons that were half of something else, and a ruler. */
final class WorkshopRelics {
    private static final int FORGE = 0xFFB347, BRASS = 0xD9A441, BLUE = 0x5A86B0, RED = 0xC94A3E, YELLOW = 0xF3D36A;
    private static final int TURNS = 20;

    private WorkshopRelics() {}

    static void init() {
        Relic.add("workshop:tagalong", new TagAlong());
        Relic.add("workshop:glue_stick", new Glue());
        Relic.add("workshop:oven_door", new OvenDoor());
        Relic.add("workshop:other_down", new OtherDown());
        Relic.add("workshop:winding_keys", new WindingKeys());
        Relic.add("workshop:house_brush", new HouseBrush());
        Relic.add("workshop:exactly_one_ruler", new Ruler());
    }

    private static final class TagAlong implements Power {
        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            Vec3 to = Blows.ground(p, Blows.spot(p, 18)), way = to.subtract(p.position());
            ServerLevel level = p.serverLevel();
            Blows.say(p, p.position().add(0, 2.4, 0), "COMING!", FORGE, 1);
            Fx.sound(level, p.position(), Sounds.get("sfx.whoosh"), 1.4f, .6f);
            Vis.beam(level, p.position().add(0, 1, 0), to.add(0, .6, 0), .25f, 0x8A8F96, 10);
            Vis.disc(level, to.add(0, .06, 0), 4.5f, FORGE, 14);
            Blows.fling(p, new Vec3(way.x * .11, Math.min(1.1, .45 + way.length() * .03 + Math.max(0, way.y * .09)), way.z * .11), true);
            Blows.later(p, 13, q -> {
                for (LivingEntity e : Blows.around(q, to, 4.5)) {
                    Blows.hurt(q, e, Blows.power(s) * 4.5f);
                    Blows.push(e, e.position().subtract(to).normalize().scale(.6).add(0, .55, 0));
                    Blows.stun(e, 30);
                }
                Vis.ring(level, to.add(0, .1, 0), 7, FORGE, 14);
                Vis.pillar(level, to, 1.6f, 5, FORGE, 10);
                Blows.say(q, to.add(0, 2, 0), "THE FLOOR!", 0xFFFFFF, 1.8f);
                Fx.sound(level, to, SoundEvents.ANVIL_LAND, 1.5f, .5f);
                Blows.feel(q, to, 3, true);
            });
            return true;
        }

        @Override
        public void landed(ServerPlayer p, ItemStack s, LivingEntity target, float damage, boolean heavy) {
            if (Blows.count(p, "tagalong", 3) < 3) return;
            Blows.stun(target, 20);
            Vis.ring(p.serverLevel(), target.position().add(0, .1, 0), 3, BRASS, 10);
            Blows.say(p, Blows.top(target), "DONG", BRASS, 1.2f);
            Fx.sound(p.level(), target.position(), SoundEvents.BELL_BLOCK, 1.6f, .7f);
        }
    }

    private static final class OvenDoor implements Power {
        private static float[] oven(ServerPlayer p) {
            return Blows.keep(p, "oven", () -> new float[1]);
        }

        @Override
        public void parried(ServerPlayer p, ItemStack s, DamageSource source, float amount) {
            float[] o = oven(p);
            o[0] = Math.min(Blows.power(s) * 6, o[0] + amount * 1.5f + Blows.power(s) * .5f);
            p.serverLevel().sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + 1, p.getZ(), 8 + (int) o[0], .4, .5, .4, .02);
            Blows.say(p, p.position().add(0, 2.2, 0), "IN IT GOES", FORGE, .7f);
        }

        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            float[] o = oven(p);
            float heat = Blows.power(s) * 2.5f + o[0];
            o[0] = 0;
            ServerLevel level = p.serverLevel();
            Fx.sound(level, p.position(), Sounds.get("sfx.fire"), 1.6f, .7f);
            Blows.say(p, p.position().add(0, 2.6, 0), heat > Blows.power(s) * 5 ? "WELL DONE!" : "DONE!", FORGE, 1.6f);
            Blows.repeat(p, 6, 3, (q, i) -> {
                Vec3 look = q.getLookAngle();
                for (int k = 1; k < 9; k++) level.sendParticles(ParticleTypes.FLAME, q.getX() + look.x * k, q.getEyeY() - .4 + look.y * k, q.getZ() + look.z * k, 6, k * .12, k * .1, k * .12, .03);
                Vis.slash(level, q.position().add(0, 1.1, 0), q.getYRot(), 0, i % 2 * 30 - 15, 8, 70, FORGE, 6);
                for (LivingEntity e : Blows.cone(q, 9, 70)) {
                    Blows.spell(q, e, heat / 6 * 1.4f);
                    e.igniteForSeconds(4);
                }
            });
            Blows.feel(p, p.position(), 2, true);
            return true;
        }
    }

    /** For whoever holds it, down is up: they fall to the ceiling, or ten blocks into the open, strike from there and come back hard. */
    private static final class OtherDown implements Power {
        private static final ResourceLocation UP = ResourceLocation.fromNamespaceAndPath("workshop", "other_down");
        private static final int HANG = 64, HIGH = 10;

        private static void pull(ServerPlayer p, double by) {
            var gravity = p.getAttribute(Attributes.GRAVITY);
            if (gravity == null) return;
            gravity.removeModifier(UP);
            if (by != 0) gravity.addTransientModifier(new AttributeModifier(UP, by, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }

        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            ServerLevel level = p.serverLevel();
            double from = p.getY();
            pull(p, -2.2);
            Fx.launch(p, new Vec3(0, .62, 0));
            Vis.pillar(level, p.position(), 1.6f, HIGH, BLUE, 20);
            Blows.say(p, p.position().add(0, 2.6, 0), "THAT WAY DOWN", BLUE, 1.4f);
            Fx.sound(level, p.position(), SoundEvents.BEACON_POWER_SELECT, 1.4f, .6f);
            Blows.repeat(p, HANG / 2, 2, (q, i) -> {
                if (q.getY() - from > HIGH && i % 2 == 0) {
                    pull(q, -1);
                    Fx.launch(q, q.getDeltaMovement().multiply(.6, 0, .6));
                }
                q.resetFallDistance();
                level.sendParticles(ParticleTypes.END_ROD, q.getX(), q.getY() + 2, q.getZ(), 1, .2, .1, .2, 0);
            });
            // The weight comes back whatever happened to the fight in between.
            Sched.in(HANG + 2, () -> pull(p, 0));
            Blows.later(p, HANG, q -> {
                pull(q, 0);
                Blows.fling(q, new Vec3(0, -1.9, 0), true);
                boolean[] down = {false};
                Blows.repeat(q, 20, 1, (r, i) -> {
                    if (down[0] || !r.onGround() && i < 19) return;
                    down[0] = true;
                    land(r, s);
                });
            });
            return true;
        }

        private static void land(ServerPlayer p, ItemStack s) {
            Vec3 at = p.position();
            for (LivingEntity e : Blows.around(p, at, 5)) {
                Blows.hurt(p, e, Blows.power(s) * 3);
                Blows.push(e, e.position().subtract(at).normalize().scale(.5).add(0, .5, 0));
                Blows.stun(e, 20);
            }
            Vis.ring(p.serverLevel(), at.add(0, .1, 0), 6, BLUE, 12);
            Blows.say(p, at.add(0, 2.4, 0), "AND BACK", 0xFFFFFF, 1.6f);
            Blows.feel(p, at, 3, true);
        }

        @Override
        public float hit(ServerPlayer p, ItemStack s, LivingEntity target, float damage, boolean heavy) {
            return p.getY() > target.getY() + .9 ? damage * 1.5f : damage;
        }
    }

    private static final class WindingKeys implements Power {
        private static int[] turns(ServerPlayer p) {
            return Blows.keep(p, "winding", () -> new int[2]);
        }

        @Override
        public boolean swing(ServerPlayer p, ItemStack s, int step, boolean heavy) {
            turns(p)[1] = 0;
            return false;
        }

        @Override
        public void landed(ServerPlayer p, ItemStack s, LivingEntity target, float damage, boolean heavy) {
            int[] n = turns(p);
            // One turn a swing, however many it hits. tick+1: the stamp starts at 0, and so does tickCount.
            if (n[1] == p.tickCount + 1) return;
            n[1] = p.tickCount + 1;
            n[0]++;
            Blows.effect(p, MobEffects.MOVEMENT_SPEED, 80, Math.min(2, n[0] / 7));
            Blows.effect(p, MobEffects.DIG_SPEED, 80, Math.min(2, n[0] / 7));
            Fx.sound(p.level(), p.position(), Sounds.get("sfx.crank"), .7f, .7f + n[0] * .05f);
            if (n[0] >= TURNS) spin(p, s);
        }

        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            if (turns(p)[0] < 3) return false;
            spin(p, s);
            return true;
        }

        private static void spin(ServerPlayer p, ItemStack s) {
            int n = Math.min(TURNS, turns(p)[0]);
            turns(p)[0] = 0;
            Blows.say(p, p.position().add(0, 2.4, 0), "WHRRRRR!", BRASS, 1 + n * .04f);
            Blows.repeat(p, n, 2, (q, i) -> {
                Vis.slash(q.serverLevel(), q.position().add(0, 1, 0), q.getYRot() + i * 130, 0, 0, 4, 200, i % 2 == 0 ? BRASS : RED, 5);
                if (i % 2 == 0) for (LivingEntity e : Blows.around(q, q.position(), 4)) Blows.hurt(q, e, Blows.power(s) * .3f);
                if (i % 4 == 0) Fx.sound(q.level(), q.position(), SoundEvents.PLAYER_ATTACK_SWEEP, .8f, 1.4f - i * .03f);
            });
        }
    }

    private static final class HouseBrush implements Power {
        private record Coat(Vec3 at, int color, long until) {}

        private static List<Coat> coats(ServerPlayer p) {
            return Blows.keep(p, "coats", ArrayList::new);
        }

        @Override
        public void shot(ServerPlayer p, ItemStack s, Shot shot, boolean full) {
            int step = Blows.count(p, "brush", 3) - 1;
            shot.color(List.of(BLUE, RED, YELLOW).get(step));
            shot.onEnd = (b, at) -> {
                if (b.owner() != null) paint(b.owner(), Blows.ground(b.owner(), at), step, b.color());
            };
        }

        private void paint(ServerPlayer p, Vec3 at, int step, int color) {
            List<Coat> all = coats(p);
            if (all.size() > 8) all.remove(0);
            all.add(new Coat(at, color, p.level().getGameTime() + 160));
            Vis.disc(p.serverLevel(), at.add(0, .05 + step * .01, 0), 2.6f, color, 160);
            Fx.sound(p.level(), at, SoundEvents.SLIME_BLOCK_PLACE, .8f, .9f + step * .15f);
        }

        @Override
        public void held(ServerPlayer p, ItemStack s) {
            if (p.tickCount % 10 != 0) return;
            List<Coat> all = coats(p);
            all.removeIf(c -> c.until < p.level().getGameTime());
            for (Coat c : all) {
                if (c.color == YELLOW) {
                    if (p.position().distanceTo(c.at) < 2.8) Blows.effect(p, MobEffects.MOVEMENT_SPEED, 30, 1);
                    continue;
                }
                for (LivingEntity e : Blows.around(p, c.at, 2.6)) {
                    if (c.color == BLUE) Blows.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 2);
                    else Blows.spell(p, e, Blows.power(s) * .15f);
                }
            }
        }

        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            List<Coat> all = coats(p).stream().filter(c -> c.until >= p.level().getGameTime()).toList();
            if (all.isEmpty()) return false;
            coats(p).clear();
            Blows.repeat(p, all.size(), 3, (q, i) -> {
                Coat c = all.get(i);
                Vis.pillar(q.serverLevel(), c.at, 2.6f, 5, c.color, 12);
                Blows.say(q, c.at.add(0, 2, 0), i % 2 == 0 ? "SPLOT!" : "SPLAT!", c.color, 1.2f);
                Fx.sound(q.level(), c.at, SoundEvents.SLIME_BLOCK_BREAK, 1.4f, .7f + i * .06f);
                for (LivingEntity e : Blows.around(q, c.at, 3)) {
                    Blows.hurt(q, e, Blows.power(s) * 1.8f);
                    Blows.push(e, new Vec3(0, .45, 0));
                }
                Blows.feel(q, c.at, 1, false);
            });
            return true;
        }
    }

    private static final class Ruler implements Power {
        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            ServerLevel level = p.serverLevel();
            Vec3 from = p.position().add(0, .9, 0), look = p.getLookAngle();
            BlockHitResult wall = level.clip(new ClipContext(from, from.add(look.scale(16)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            Vec3 to = wall.getType() == HitResult.Type.MISS ? from.add(look.scale(16)) : wall.getLocation().subtract(look.scale(.9));
            for (int i = 0; i < 24 && !level.noCollision(p, p.getBoundingBox().move(to.subtract(from))); i++) to = to.subtract(look.scale(.6)).add(0, i % 6 == 5 ? .5 : 0, 0);
            if (!level.noCollision(p, p.getBoundingBox().move(to.subtract(from)))) return false;
            Vec3 end = to;
            List<LivingEntity> cut = Blows.line(p, from, end, 1.6);
            Vis.beam(level, from, end, .5f, 0xE8CD9B, 14);
            Vis.beam(level, from, end, .12f, RED, 24);
            p.teleportTo(end.x, end.y - .9, end.z);
            p.resetFallDistance();
            Fx.sound(level, end, SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f, 1.6f);
            Blows.later(p, 7, q -> {
                for (LivingEntity e : cut) {
                    if (!e.isAlive()) continue;
                    Blows.hurt(q, e, Blows.power(s) * 4);
                    Blows.say(q, Blows.top(e), "SNIP", RED, 1.1f);
                }
                Blows.say(q, end.add(0, 2, 0), String.format(java.util.Locale.ROOT, "%.1f", from.distanceTo(end)), 0xE8CD9B, 1);
                Blows.feel(q, end, cut.isEmpty() ? 0 : 2, true);
            });
            return true;
        }

        /** Best at exactly its own length. */
        @Override
        public float hit(ServerPlayer p, ItemStack s, LivingEntity target, float damage, boolean heavy) {
            double far = p.distanceTo(target);
            return far > 2.4 && far < 3.6 ? damage * 1.3f : damage;
        }
    }

    private static final class Glue implements Power {
        private static void spill(ServerPlayer p, Vec3 at, boolean big) {
            float radius = big ? 5 : 1.8f;
            Vis.disc(p.serverLevel(), at.add(0, .07, 0), radius, 0xFFCB56, big ? 60 : 30);
            Fx.sound(p.level(), at, SoundEvents.SLIME_BLOCK_PLACE, 1, .8f);
            Blows.repeat(p, big ? 12 : 6, 5, (o, i) -> {
                for (LivingEntity e : Blows.around(o, at, radius)) {
                    Blows.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 6, big ? 9 : 2);
                    if (big) e.setDeltaMovement(0, e.getDeltaMovement().y, 0);
                }
            });
        }

        @Override
        public void shot(ServerPlayer p, ItemStack s, Shot shot, boolean full) {
            shot.onEnd = (b, at) -> {
                if (b.owner() != null) spill(b.owner(), Blows.ground(b.owner(), at), false);
            };
        }

        @Override
        public boolean skill(ServerPlayer p, ItemStack s) {
            spill(p, Blows.spot(p, 18), true);
            return true;
        }
    }
}
