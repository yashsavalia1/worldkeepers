package dev.worldkeepers.skills;

import dev.worldkeepers.core.*;
import dev.worldkeepers.skills.State.Zone;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;

import java.util.*;

import static dev.worldkeepers.skills.Fight.*;
import static dev.worldkeepers.skills.Nodes.*;

final class Guardian extends Kit {
    @Override
    int cast(ServerPlayer p, State s, String id, boolean down) {
        ServerLevel level = p.serverLevel();
        Vec3 look = flat(p.getLookAngle()), me = p.position();
        switch (id) {
            case "brace" -> {
                if (!down) {
                    if (s.count.remove("brace") == null) return HELD;
                    running(p, id, 0);
                    back(p, s);
                    return OK;
                }
                // A second press without letting go would start its time again and again.
                if (s.n("brace") > 0) return HELD;
                running(p, id, (int) tune(p, "brace.time", 100));
                s.count.put("brace", 1);
                sound(level, me, SoundEvents.ARMOR_EQUIP_IRON.value(), 1, .6f);
                return HELD;
            }
            case "dome" -> {
                Zone z = new Zone("dome", "dome", level, me, me, tune(p, "dome.radius", 5), (int) tune(p, "dome.time", 120), 0x9BC4E8);
                z.power = 8 + s.store * 1.2f * Math.max(1, power(p) / 15);
                s.store = 0;
                fill(p, s);
                if (has(p, "walking_dome")) z.tick = q -> {
                    q.at = p.position();
                    if (q.age() % 3 == 0) draw(q);
                };
                z.over = q -> sound(level, q.at, SoundEvents.GLASS_BREAK, .8f, .7f);
                lay(s, z);
                sound(level, me, SoundEvents.BEACON_ACTIVATE, 1, 1.8f);
                word(p, p, "UNDER HERE!", 0x9BC4E8, 1.2f);
            }
            case "behind_me" -> {
                LivingEntity f = friends(p, me, tune(p, "behind_me.range", 20)).stream().filter(e -> !(e instanceof dev.worldkeepers.mob.WkNpc) && !(e instanceof net.minecraft.world.entity.npc.AbstractVillager) && p.hasLineOfSight(e))
                        .max(Comparator.comparingDouble(e -> mid(e).subtract(p.getEyePosition()).normalize().dot(p.getLookAngle()))).orElse(null);
                if (f != null && put(p, f, me.subtract(look.scale(1.6)))) {
                    give(f, MobEffects.DAMAGE_RESISTANCE, 3, 1);
                    Fx.line(level, ParticleTypes.END_ROD, mid(p), mid(f), .3);
                    word(p, p, "BEHIND ME!", GOLD, 1.3f);
                    fire(p, "rescue", null);
                } else {
                    for (LivingEntity e : foes(p, me, 14)) if (e instanceof Mob m) m.setTarget(p);
                    give(p, MobEffects.DAMAGE_RESISTANCE, 3, 1);
                    word(p, p, "HEY! YOU!", GOLD, 1.5f);
                }
                sound(level, me, SoundEvents.RAID_HORN.value(), 3, 1.4f);
            }
            case "nobody_falls" -> {
                running(p, id, (int) tune(p, "nobody_falls.time", 120));
                Fx.ring(level, ParticleTypes.END_ROD, me.add(0, .2, 0), 6, 60);
                friends(p, me, 18).forEach(f -> Fx.line(level, ParticleTypes.END_ROD, mid(p), mid(f), .5));
                sound(level, me, SoundEvents.TOTEM_USE, .7f, .8f);
                word(p, p, "NOBODY FALLS!", GOLD, 1.5f);
            }
            case "stagger" -> {
                p.swing(p.getUsedItemHand(), true);
                double r = tune(p, "stagger.radius", 3.5), share = 1.4;
                List<Zone> domes = s.zones("dome");
                if (has(p, "bursting_dome") && (s.store >= 20 || !domes.isEmpty())) {
                    share += (s.store + domes.stream().mapToDouble(z -> z.power).sum()) / power(p);
                    share = Math.min(share, 6);
                    r += 2.5;
                    s.store = 0;
                    fill(p, s);
                    domes.forEach(z -> drop(s, z));
                    Fx.sphere(level, ParticleTypes.END_ROD, mid(p), 4, 80);
                    word(p, p, "BURST!", 0x9BC4E8, 1.6f);
                }
                slam(p, s, me.add(look.scale(1.8)), r, share, "WHAM!");
            }
            case "landslide" -> {
                double share = tune(p, "landslide.power", 1.25);
                s.set("untouchable", 6);
                each(p, 3, 13, i -> {
                    p.swing(p.getUsedItemHand(), true);
                    slam(p, s, p.position().add(flat(p.getLookAngle())), 3.5 + i * 2.2, share * (1 + i * .5), List.of("WHAM!", "WHAM!!", "WHAMMM!!!").get(i));
                });
            }
            case "pin_down" -> {
                LivingEntity t = aim(p, tune(p, "pin_down.range", 7));
                if (t == null) {
                    say(p, "Nobody in reach.");
                    return FAIL;
                }
                p.swing(p.getUsedItemHand(), true);
                hold(t, (int) tune(p, "pin_down.hold", 60));
                hit(p, t, 2.4);
                Fx.line(level, ParticleTypes.CRIT, mid(p), mid(t), .2);
                sound(level, t.position(), SoundEvents.TRIDENT_HIT_GROUND, 1, .7f);
                word(p, t, "STAY.", GOLD, 1.2f);
            }
            case "charge" -> charge(p, look);
            case "hold_the_line" -> {
                double width = tune(p, "hold_the_line.width", 12) + 6 * level.players().stream().filter(o -> o != p && o.distanceTo(p) < 8).count();
                Vec3 c = me.add(look.scale(2.5)), side = look.yRot((float) Math.PI / 2).scale(width / 2);
                Zone z = lay(s, new Zone("line", "line", level, c.subtract(side), c.add(side), 1.6, (int) tune(p, "hold_the_line.time", 160), GOLD));
                z.tick = q -> line(p, q, c, look, width);
                sound(level, me, SoundEvents.CHAIN_PLACE, 1.4f, .6f);
                word(p, p, "NO FURTHER.", GOLD, 1.5f);
            }
            default -> {
                return FAIL;
            }
        }
        return OK;
    }

    /** What the shield took goes back out, in front. */
    private static void back(ServerPlayer p, State s) {
        int took = s.n("took");
        s.count.remove("took");
        if (took < 1) return;
        ServerLevel level = p.serverLevel();
        Vec3 look = flat(p.getLookAngle()), me = p.position();
        double share = Math.min(6, 4 + took / Math.max(4.0, power(p)));
        sound(level, me, SoundEvents.MACE_SMASH_GROUND, 1, 1.2f);
        sound(level, me, SoundEvents.SHIELD_BLOCK, 1, .5f);
        Fx.shake(level, me, 12, 1 + (float) share / 2, 8);
        word(p, p, "RETURN TO SENDER", GOLD, 1.1f);
        each(p, 6, 1, i -> {
            for (float a = -.75f; a <= .75f; a += .15f) {
                Vec3 v = me.add(look.yRot(a).scale(1.5 + i * 1.1));
                level.sendParticles(ParticleTypes.CLOUD, v.x, v.y + .6, v.z, 1, .1, .2, .1, .01);
                level.sendParticles(ParticleTypes.CRIT, v.x, v.y + .9, v.z, 2, .1, .3, .1, .1);
            }
        });
        for (LivingEntity e : foes(p, me, 7)) {
            if (flat(e.position().subtract(me)).dot(look) < .55) continue;
            as("brace", () -> hit(p, e, share));
            daze(e, 25);
            away(e, me, .8);
        }
    }

    static void slam(ServerPlayer p, State s, Vec3 at, double r, double share, String word) {
        ServerLevel level = p.serverLevel();
        dust(level, at, r, (int) (r * 25));
        Fx.ring(level, ParticleTypes.CLOUD, at.add(0, .2, 0), r * .9, (int) (r * 10));
        sound(level, at, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1, .8f);
        Fx.shake(level, at, 16, 1 + (float) r / 4, 8);
        Fx.popup(level, at.add(0, 1.8, 0), word, GOLD, .9f + (float) r / 8);
        for (LivingEntity e : foes(p, at, r)) {
            boolean thrown = dazed(e) && !tough(e) && has(p, "follow_through");
            hit(p, e, share);
            if (thrown) toss(p, e);
            else {
                daze(e, (int) tune(p, "stagger.daze", 30));
                away(e, p.position(), .25);
            }
        }
        if (has(p, "crack")) {
            Zone z = lay(s, new Zone("crack", "crack", level, ground(level, at, p), at, Math.max(r, tune(p, "crack.radius", 4)), (int) tune(p, "crack.time", 120), 0x5B5348));
            z.tick = q -> {
                if (q.age() % 10 == 0) foes(p, q.at, q.r + 1).stream().filter(q::covers).forEach(e -> slow(e, 20, 2));
                if (q.age() % 25 != 20) return;
                // Aftershock.
                dust(level, q.at, q.r, (int) (q.r * 12));
                sound(level, q.at, SoundEvents.MACE_SMASH_AIR, .8f, .6f);
                foes(p, q.at, q.r + 1).stream().filter(q::covers).forEach(e -> {
                    as("crack", () -> hit(p, e, tune(p, "crack.power", .3)));
                    if (!tough(e)) shove(e, new Vec3(0, .38, 0));
                });
            };
        }
        fire(p, "slam", null, at);
    }

    /** Into the others, like a ball into pins. */
    private static void toss(ServerPlayer p, LivingEntity ball) {
        Set<LivingEntity> met = new HashSet<>(Set.of(ball));
        shove(ball, flat(ball.position().subtract(p.position())).scale(1.5).add(0, .4, 0));
        word(p, ball, "OFF YOU GO", GOLD, 1.1f);
        each(p, 14, 1, i -> {
            if (!ball.isAlive()) return;
            for (LivingEntity e : foes(p, mid(ball), ball.getBbWidth() / 2 + 1)) {
                if (!met.add(e)) continue;
                as("follow_through", () -> {
                    hit(p, e, tune(p, "follow_through.power", 1));
                    hit(p, ball, .3);
                });
                daze(e, 30);
                away(e, ball.position(), .7);
                word(p, e, "BONK!", GOLD, 1.2f);
                sound(p.level(), e.position(), SoundEvents.MACE_SMASH_AIR, 1, 1.2f);
            }
        });
    }

    private static void charge(ServerPlayer p, Vec3 dir) {
        ServerLevel level = p.serverLevel();
        LivingEntity[] taken = new LivingEntity[1];
        boolean[] done = new boolean[1];
        int ticks = (int) (tune(p, "charge.length", 10) / .9);
        give(p, MobEffects.DAMAGE_RESISTANCE, 1.5, 2);
        sound(level, p.position(), SoundEvents.GOAT_LONG_JUMP, 1.2f, .8f);
        each(p, ticks, 1, i -> {
            if (done[0]) return;
            Vec3 at = p.position();
            if (taken[0] == null) {
                taken[0] = foes(p, at.add(dir).add(0, 1, 0), 1.6).stream().findFirst().orElse(null);
                if (taken[0] != null) {
                    sound(level, at, SoundEvents.GOAT_RAM_IMPACT, 1.2f, .8f);
                    word(p, taken[0], "COMING THROUGH!", GOLD, 1.1f);
                }
            }
            LivingEntity t = taken[0];
            boolean wall = t != null && (tough(t) || !put(p, t, at.add(dir.scale(1.2 + t.getBbWidth() / 2)))) || i > 2 && p.horizontalCollision;
            if (wall || i == ticks - 1) {
                done[0] = true;
                Fx.launch(p, Vec3.ZERO);
                if (t == null) return;
                hit(p, t, tune(p, "charge.power", 3) + (wall ? 1 : 0));
                daze(t, wall ? 45 : 25);
                away(t, at, .6);
                dust(level, t.position(), 2, 30);
                Fx.shake(level, at, 12, wall ? 2.2f : 1.2f, 8);
                word(p, t, wall ? "CRASH!" : "OOF!", GOLD, 1.3f);
                fire(p, "charged", null, t.position());
                return;
            }
            Fx.launch(p, dir.scale(.95).add(0, p.onGround() ? 0 : -.1, 0));
            level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + .2, at.z, 3, .2, .1, .2, .02);
        });
    }

    private static void line(ServerPlayer p, Zone q, Vec3 c, Vec3 dir, double width) {
        for (LivingEntity e : foes(p, c, width / 2 + 4)) {
            Vec3 v = e.position().subtract(c);
            double ahead = v.dot(dir);
            if (v.subtract(dir.scale(ahead)).horizontalDistance() > width / 2 + .5 || Math.abs(v.y) > 4) continue;
            if (ahead > 1.4) q.met.add(e.getUUID());
            double gap = .7 + e.getBbWidth() / 2;
            if (ahead > gap || !q.met.contains(e.getUUID())) continue;
            Vec3 back = e.position().add(dir.scale(gap - ahead + .1));
            if (q.level.noCollision(e, e.getBoundingBox().move(back.subtract(e.position())))) e.teleportTo(back.x, back.y, back.z);
            Fx.launch(e, dir.scale(.35).add(0, .1, 0));
            if (q.age() % 4 != 0) continue;
            q.level.sendParticles(ParticleTypes.CRIT, e.getX(), mid(e).y, e.getZ(), 6, .2, .4, .2, .2);
            sound(q.level, e.position(), SoundEvents.CHAIN_HIT, 1, .8f);
        }
        for (Projectile shot : q.level.getEntitiesOfClass(Projectile.class, new AABB(q.at, q.to).inflate(2, 4, 2), x -> x.getOwner() instanceof LivingEntity o && foe(p, o))) {
            double ahead = shot.position().subtract(c).dot(dir);
            if (ahead < 0 || ahead > 2 || shot.getDeltaMovement().dot(dir) > 0) continue;
            q.level.sendParticles(ParticleTypes.POOF, shot.getX(), shot.getY(), shot.getZ(), 4, .1, .1, .1, 0);
            shot.discard();
        }
    }

    private static void fill(ServerPlayer p, State s) {
        Fx.send(p, new SkillNet.Bar("fill", "dome", (int) (s.store / tune(p, "dome.store", 40) * 100)));
    }

    /** Whoever stands in front has to last. */
    @Override
    float soften(ServerPlayer p, State s, DamageSource src) {
        return armed(p) ? has(p, "brace") ? .65f : .75f : 1;
    }

    @Override
    void tick(ServerPlayer p, State s) {
        boolean brace = s.n("brace") > 0;
        if (brace && !s.on("brace")) {
            s.count.remove("brace");
            back(p, s);
            cool(p, "brace", 60);
            brace = false;
        }
        attribute(p, Attributes.MOVEMENT_SPEED, "technique", brace ? -.6 : 0, Operation.ADD_MULTIPLIED_TOTAL);
        attribute(p, Attributes.KNOCKBACK_RESISTANCE, "technique", brace ? 1 : 0, Operation.ADD_VALUE);
        attribute(p, Attributes.ENTITY_INTERACTION_RANGE, "technique", has(p, "reach") && armed(p) ? tune(p, "reach.length", 1.5) : 0, Operation.ADD_VALUE);
        if (brace && p.tickCount % 2 == 0) {
            Vec3 c = p.position().add(0, 1, 0);
            for (float a = -.9f; a <= .9f; a += .3f) {
                Vec3 v = c.add(flat(p.getLookAngle()).yRot(a).scale(1.1));
                p.serverLevel().sendParticles(ParticleTypes.CRIT, v.x, v.y, v.z, 1, 0, .4, 0, 0);
            }
        }
    }

    @Override
    float strikes(ServerPlayer p, State s, Hit h) {
        if (h.melee() && has(p, "reach") && s.every("sweep", 3)) {
            ServerLevel level = p.serverLevel();
            Vec3 look = flat(p.getLookAngle()), me = p.position();
            for (float a = -1.2f; a <= 1.2f; a += .2f) {
                Vec3 v = me.add(look.yRot(a).scale(3.4));
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, v.x, v.y + 1, v.z, 1, 0, 0, 0, 0);
            }
            sound(level, me, SoundEvents.PLAYER_ATTACK_SWEEP, 1.2f, .6f);
            later(p, 1, () -> foes(p, me.add(0, 1, 0), 5).stream().filter(e -> e != h.target() && flat(e.position().subtract(me)).dot(look) > .2).forEach(e -> {
                as("reach", () -> hit(p, e, .8));
                away(e, me, .5);
            }));
        }
        if (has(p, "nailed") && held(h.target())) later(p, 1, () -> daze(h.target(), 16));
        return 1;
    }

    @Override
    boolean avoid(ServerPlayer p, State s, DamageSource src, LivingEntity attacker, float amount) {
        if (s.n("brace") == 0 || src.getSourcePosition() == null) return false;
        if (flat(src.getSourcePosition().subtract(p.position())).dot(flat(p.getLookAngle())) < .15) return false;
        blocked(p, s, attacker, amount);
        s.add("took", (int) Math.ceil(amount));
        sound(p.level(), p.position(), SoundEvents.SHIELD_BLOCK, 1, .8f);
        Fx.shake(p.serverLevel(), p.position(), 3, .6f, 4);
        return true;
    }

    @Override
    void blocked(ServerPlayer p, State s, LivingEntity attacker, float amount) {
        if (s.on("counted")) return;
        s.set("counted", 1);
        if (has(p, "dome")) {
            float cap = (float) tune(p, "dome.store", 40);
            if (s.store < cap && s.store + amount >= cap) word(p, p, "FULL", 0x9BC4E8, 1);
            s.store = Math.min(cap, s.store + amount);
            fill(p, s);
        }
        fire(p, "block", attacker);
    }
}
