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

final class Assassin extends Kit {
    @Override
    int cast(ServerPlayer p, State s, String id, boolean down) {
        ServerLevel level = p.serverLevel();
        switch (id) {
            case "nobody_there" -> {
                int time = (int) tune(p, "nobody_there.time", 120);
                s.set("group", time);
                word(p, p, "...", 0x9A8FB8, 1.2f);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, p.getX(), p.getY() + 1, p.getZ(), 80, 3, .6, 3, .02);
                level.players().stream().filter(o -> o.distanceTo(p) < tune(p, "nobody_there.radius", 16)).forEach(o -> hide(o, time));
            }
            case "swap" -> {
                double range = tune(p, "swap.range", 20);
                LivingEntity t = s.target();
                if (t == null || t.distanceTo(p) > range || !foe(p, t)) t = aim(p, range);
                if (has(p, "follow_the_knife")) {
                    Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
                    Knife k = s.knives.stream().filter(n -> n.position().subtract(eye).normalize().dot(look) > .9).findFirst().orElse(null);
                    if (k != null && (t == null || t != aim(p, range))) {
                        Vec3 old = p.position();
                        if (!move(p, k.position().add(k.getDeltaMovement().normalize().scale(-.6)))) return full(p);
                        k.discard();
                        stepped(p, old);
                        return OK;
                    }
                }
                if (t == null) {
                    say(p, "Hit somebody first, or look at them.");
                    return FAIL;
                }
                Vec3 mine = p.position(), its = t.position();
                if (tough(t)) {
                    if (!behind(p, t)) return full(p);
                } else {
                    if (safe(level, p, its) == null || !put(p, t, mine)) return full(p);
                    move(p, its);
                    stepped(p, mine);
                }
                Trials.touch(p, t, id);
                daze(t, (int) tune(p, "swap.daze", 20));
                Fx.line(level, ParticleTypes.WITCH, mine.add(0, 1, 0), its.add(0, 1, 0), .4);
                word(p, t, "HUH?", 0xC3B2F2, 1.1f);
            }
            case "everywhere" -> {
                if (foes(p, p.position(), 12).isEmpty()) {
                    say(p, "There is nobody to visit.");
                    return FAIL;
                }
                int steps = (int) tune(p, "everywhere.steps", 5);
                Vec3 start = p.position();
                s.set("untouchable", steps * 8 + 10);
                each(p, steps + 1, 8, i -> {
                    List<LivingEntity> near = foes(p, start, 14);
                    if (i == steps || near.isEmpty()) {
                        if (i == steps) move(p, start);
                        return;
                    }
                    LivingEntity t = near.get(i % near.size());
                    behind(p, t);
                    p.swing(p.getUsedItemHand(), true);
                    hit(p, t, tune(p, "everywhere.power", 1.5));
                    level.sendParticles(ParticleTypes.SWEEP_ATTACK, t.getX(), mid(t).y, t.getZ(), 2, .3, .3, .3, 0);
                    sound(level, t.position(), SoundEvents.PLAYER_ATTACK_CRIT, 1, 1 + i * .12f);
                    word(p, t, List.of("HERE", "AND HERE", "THERE", "HERE TOO", "HELLO", "AGAIN", "BYE").get(i % 7), 0xC3B2F2, 1);
                });
            }
            case "pin" -> toss(p, s, p.getLookAngle(), tune(p, "pin.power", .8), (int) tune(p, "pin.hold", 40));
            case "fan" -> {
                int n = (int) tune(p, "fan.count", 5);
                for (int i = 0; i < n; i++) toss(p, s, p.getLookAngle().yRot((i - (n - 1) / 2f) * .2f), .42, 0);
            }
            case "come_back" -> {
                if (s.knives.isEmpty()) {
                    say(p, "None of your knives are out there.");
                    return FAIL;
                }
                s.knives.forEach(k -> k.recall(1.2));
                sound(level, p.position(), SoundEvents.TRIDENT_RETURN, 1, .8f);
                word(p, p, "COME BACK!", GOLD, 1.2f);
            }
            default -> {
                return FAIL;
            }
        }
        return OK;
    }

    private static int full(ServerPlayer p) {
        say(p, "No room to stand there.");
        return FAIL;
    }

    private static void toss(ServerPlayer p, State s, Vec3 dir, double share, int hold) {
        Knife k = new Knife(p, share, hold, has(p, "off_the_wall") ? (int) tune(p, "off_the_wall.bounces", 1) : 0, tune(p, "off_the_wall.seek", 10));
        k.shoot(dir.x, dir.y, dir.z, 1.9f, 0);
        p.level().addFreshEntity(k);
        s.knives.add(k);
        if (s.knives.size() > 12) s.knives.removeFirst().discard();
        p.swing(p.getUsedItemHand(), true);
        if (!hidden(p) || !has(p, "quiet_knives")) sound(p.level(), p.position(), SoundEvents.TRIDENT_THROW.value(), .7f, 1.7f);
    }

    /** One of the player's knives arrives. */
    static void knife(ServerPlayer p, LivingEntity t, double share) {
        State s = state(p);
        s.target = t;
        float m = ambush(p, s, t, has(p, "quiet_knives"));
        hit(p, t, share * m);
        fire(p, "knife", t);
        fire(p, "hit", t);
    }

    private static float ambush(ServerPlayer p, State s, LivingEntity t, boolean quiet) {
        s.set("seen", 40);
        if (!s.on("hidden")) return 1;
        s.set("ambush", 10);
        for (String id : List.of("fade", "from_behind", "loose_end")) if (has(p, id)) Trials.touch(p, t, id);
        if (!quiet && !s.on("group")) show(p);
        if (!has(p, "from_behind") || s.on("struck")) return 1;
        s.set("struck", 12);
        word(p, t, "BEHIND YOU", 0xC3B2F2, 1.4f);
        p.serverLevel().sendParticles(ParticleTypes.DAMAGE_INDICATOR, t.getX(), mid(t).y, t.getZ(), 14, .3, .3, .3, .3);
        sound(p.level(), t.position(), SoundEvents.PLAYER_ATTACK_CRIT, 1, .6f);
        fire(p, "behind", t);
        return (float) (1 + tune(p, "from_behind.power", 2));
    }

    @Override
    float strikes(ServerPlayer p, State s, Hit h) {
        boolean back = has(p, "from_behind") && flat(h.target().getLookAngle()).dot(flat(h.target().position().subtract(p.position()))) > .35;
        return ambush(p, s, h.target(), h.shot() != null && has(p, "quiet_knives")) * (back ? 1.35f : 1);
    }

    @Override
    void tick(ServerPlayer p, State s) {
        if (s.on("hidden") && p.isSprinting() && !s.on("group")) show(p);
        if (has(p, "fade") && !s.on("hidden") && !s.on("seen") && s.still >= tune(p, "fade.delay", 30) && !foes(p, p.position(), 28).isEmpty()) hide(p, (int) tune(p, "fade.time", 160));
        if (s.on("copy") && !s.on("copy_rest") && p.tickCount % 3 == 0) p.serverLevel().sendParticles(ParticleTypes.WITCH, p.getX(), p.getY() + 1, p.getZ(), 1, .4, .6, .4, 0);
    }

    @Override
    void hurt(ServerPlayer p, State s, DamageSource src, float taken) {
        s.set("seen", 40);
    }

    @Override
    void kill(ServerPlayer p, State s, LivingEntity t) {
        if (has(p, "loose_end") && s.on("ambush")) later(p, 1, () -> hide(p, (int) tune(p, "loose_end.time", 100)));
        if (!has(p, "step_over") || p.isShiftKeyDown() || t.distanceTo(p) < 1.2 || t.distanceTo(p) > 24 || s.on("untouchable")) return;
        Vec3 old = p.position();
        if (!move(p, t.position())) return;
        stepped(p, old);
        later(p, 1, () -> {
            ServerLevel level = p.serverLevel();
            Fx.ring(level, ParticleTypes.WITCH, p.position().add(0, .8, 0), 2.6, 36);
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, p.getX(), p.getY() + 1, p.getZ(), 8, 1.4, .2, 1.4, 0);
            sound(level, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1, 1.4f);
            as("step_over", () -> foes(p, p.position().add(0, 1, 0), 3.2).forEach(e -> hit(p, e, tune(p, "step_over.power", .3))));
        });
    }

    @Override
    boolean avoid(ServerPlayer p, State s, DamageSource src, LivingEntity attacker, float amount) {
        if (attacker == null || !s.on("copy") || s.on("copy_rest")) return false;
        s.end("copy");
        s.set("copy_rest", (int) tune(p, "afterwards.rest", 120));
        s.set("untouchable", 8);
        ServerLevel level = p.serverLevel();
        level.sendParticles(ParticleTypes.POOF, p.getX(), p.getY() + 1, p.getZ(), 30, .25, .6, .25, .03);
        sound(level, p.position(), SoundEvents.ARMOR_STAND_BREAK, 1, 1.3f);
        word(p, p, "NOT THERE", 0xC3B2F2, 1.3f);
        slowMotion(p, 120);
        Fx.sphere(level, ParticleTypes.WITCH, mid(p), 2.4, 60);
        sound(level, p.position(), SoundEvents.GENERIC_EXPLODE.value(), .6f, 1.7f);
        later(p, 1, () -> as("afterwards", () -> burst(p, p.position().add(0, 1, 0), 3.6, tune(p, "afterwards.power", 1.2)).forEach(e -> {
            daze(e, 30);
            away(e, p.position(), .5);
        })));
        return true;
    }
}
