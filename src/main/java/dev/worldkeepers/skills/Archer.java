package dev.worldkeepers.skills;

import dev.worldkeepers.core.*;
import dev.worldkeepers.combat.Shot;
import dev.worldkeepers.mob.WkMob;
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

final class Archer extends Kit {
    /** What a projectile carries: snare, lure, trip, one, extra. */
    private static final Map<Projectile, String> LOAD = new WeakHashMap<>();
    /** Projectiles of techniques hit with a share of the usual power instead of their own damage. */
    private static final Map<Projectile, Double> SHARE = new WeakHashMap<>();
    /** The skill that sent an arrow. */
    static final Map<Projectile, String> FROM = new WeakHashMap<>();
    static final List<String> TRAPS = List.of("snare", "lure", "trip", "post");

    @Override
    int cast(ServerPlayer p, State s, String id, boolean down) {
        ServerLevel level = p.serverLevel();
        switch (id) {
            case "one_arrow" -> {
                running(p, id, (int) tune(p, "one_arrow.charge", 80));
                s.count.put("one", 1);
                s.still = 1;
                sound(level, p.position(), SoundEvents.CROSSBOW_LOADING_START.value(), 1, .5f);
                say(p, "Don't move.");
                return HELD;
            }
            case "kick_off" -> {
                LivingEntity t = aim(p, 5);
                double leap = tune(p, "kick_off.leap", 1);
                Vec3 old = p.position();
                Fx.launch(p, flat(p.getLookAngle()).scale(-.95 * leap).add(0, .55 + .2 * leap, 0));
                level.sendParticles(ParticleTypes.CLOUD, old.x, old.y + .3, old.z, 10, .3, .1, .3, .05);
                sound(level, old, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1, 1.2f);
                if (has(p, "parting_gift")) trap(p, s, "snare", ground(level, old, p));
                if (t == null) return 40;
                hit(p, t, .6);
                away(t, old, 1.5);
                wall(p, t);
                word(p, t, "BOOT!", GOLD, 1.1f);
                fire(p, "kick", t);
                later(p, 7, () -> {
                    if (t.isAlive()) shoot(p, p.getEyePosition(), mid(t).subtract(p.getEyePosition()), 1.2);
                });
            }
            case "never_landed" -> {
                Fx.launch(p, p.getDeltaMovement().multiply(1, 0, 1).add(0, .95, 0));
                running(p, id, 80);
                s.count.put("aloft", 0);
                sound(level, p.position(), SoundEvents.BREEZE_JUMP, 1, 1);
                Fx.ring(level, ParticleTypes.CLOUD, p.position(), 1.2, 24);
            }
            case "snare", "lure" -> arm(p, s, id, 1);
            case "tripline" -> arm(p, s, "trip", 2);
            case "my_ground" -> {
                List<Zone> traps = s.zones.stream().filter(z -> TRAPS.contains(z.kind)).toList();
                if (traps.isEmpty()) {
                    say(p, "None of your traps are out there.");
                    return FAIL;
                }
                double share = tune(p, "my_ground.power", 3);
                for (int i = 0; i < traps.size(); i++) {
                    Zone z = traps.get(i);
                    int n = i;
                    z.end = now + 1000;
                    z.tick = q -> {};
                    later(p, 1 + i * 8, () -> {
                        Vec3 at = z.kind.equals("trip") ? z.at.add(z.to).scale(.5) : z.at;
                        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 1, at.z, 6, 1.4, .6, 1.4, 0);
                        dust(level, at, 4, 60);
                        burst(p, at, 4, share).forEach(e -> shove(e, new Vec3(0, .6, 0)));
                        sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 1, .7f + n * .15f);
                        Fx.shake(level, at, 20, 1.8f, 8);
                        Fx.popup(level, at.add(0, 2.4, 0), "BOOM!", RED, 1.2f + n * .2f);
                        drop(s, z);
                    });
                }
            }
            default -> {
                return FAIL;
            }
        }
        return OK;
    }

    /** Kicked into something hard. */
    private static void wall(ServerPlayer p, LivingEntity t) {
        boolean[] done = new boolean[1];
        each(p, 12, 1, i -> {
            if (done[0] || i < 1 || !t.isAlive() || !t.horizontalCollision) return;
            done[0] = true;
            hit(p, t, 1.8);
            daze(t, 40);
            dust(p.serverLevel(), t.position().add(0, .6, 0), 1.4, 40);
            Fx.shake(p.serverLevel(), t.position(), 12, 1.8f, 7);
            sound(p.level(), t.position(), SoundEvents.MACE_SMASH_GROUND, 1, .9f);
            word(p, t, "SPLAT!", GOLD, 1.5f);
        });
    }

    private static void arm(ServerPlayer p, State s, String what, int n) {
        s.armed.clear();
        for (int i = 0; i < n; i++) s.armed.add(what);
        running(p, what.equals("trip") ? "tripline" : what, 240);
        s.set("armed", 240);
        sound(p.level(), p.position(), SoundEvents.TRIPWIRE_ATTACH, 1, 1.3f);
        say(p, n == 1 ? "On your next arrow." : "On your next two arrows.");
    }

    /** Whatever this arrow hits takes so many good hits. */
    static void stands(Arrow a, double share) {
        LOAD.put(a, "extra");
        SHARE.put(a, share);
    }

    static void shoot(ServerPlayer p, Vec3 from, Vec3 dir, double share) {
        Arrow a = new Arrow(p.level(), from.x, from.y, from.z, new ItemStack(Items.ARROW), null);
        a.setOwner(p);
        a.pickup = AbstractArrow.Pickup.DISALLOWED;
        a.shoot(dir.x, dir.y, dir.z, 3, 0);
        a.setNoGravity(true);
        stands(a, share);
        FROM.put(a, by(p));
        p.level().addFreshEntity(a);
        sound(p.level(), from, SoundEvents.ARROW_SHOOT, .8f, 1.3f);
    }

    /** Drawn to the end. */
    static boolean full(Projectile shot) {
        return shot instanceof Shot a ? a.heavy : !(shot instanceof AbstractArrow b) || b.isCritArrow();
    }

    private static void straight(Projectile shot) {
        shot.setNoGravity(true);
        if (shot instanceof Shot a) a.gravity(0);
    }

    @Override
    void shot(ServerPlayer p, State s, Projectile shot) {
        if (LOAD.containsKey(shot) || !armed(p)) return;
        boolean full = full(shot);
        if (s.on("one_ready")) {
            s.end("one_ready");
            Fx.send(p, new SkillNet.Bar("run", "one_arrow", 0));
            LOAD.put(shot, "one");
            straight(shot);
            sound(p.level(), p.position(), SoundEvents.TRIDENT_THUNDER.value(), .6f, 1.8f);
            Fx.shake(p.serverLevel(), p.position(), 6, 2, 8);
        } else if (!s.armed.isEmpty() && s.on("armed")) {
            LOAD.put(shot, s.armed.poll());
            if (s.armed.isEmpty()) Fx.send(p, new SkillNet.Bar("run", LOAD.get(shot).equals("trip") ? "tripline" : LOAD.get(shot), 0));
        }
        if (full && has(p, "long_breath")) {
            straight(shot);
            shot.setDeltaMovement(shot.getDeltaMovement().scale(1.3));
            later(p, 60, () -> shot.setNoGravity(false));
            if (shot instanceof Shot a) a.pierce += 2;
            if (shot instanceof net.minecraft.world.entity.projectile.AbstractArrow a) ((dev.worldkeepers.mixin.skills.RidePierce) a).wk$pierce((byte) (a.getPierceLevel() + 2));
        }
        if (has(p, "three_steps") && (s.walked > 0 || s.air > 0) && s.every("steps", (int) tune(p, "three_steps.every", 3))) {
            int n = (int) tune(p, "three_steps.count", 2);
            Vec3 at = shot.position(), v = shot.getDeltaMovement();
            later(p, 1, () -> {
                as("three_steps", () -> {
                    for (int i = 0; i < n; i++) shoot(p, at, v.yRot((i % 2 == 0 ? 1 : -1) * .06f * (i / 2 + 1)), .7);
                });
            });
        }
    }

    @Override
    float strikes(ServerPlayer p, State s, Hit h) {
        Projectile shot = h.shot();
        if (shot == null) return 1;
        LivingEntity t = h.target();
        ServerLevel level = p.serverLevel();
        String load = LOAD.getOrDefault(shot, "");
        // h.amount() is already divided for the bar of a big one, so what replaces it has to be too.
        float m = SHARE.containsKey(shot) ? (float) (power(p) / factor(p) * SHARE.get(shot) * (t instanceof WkMob w ? w.getMaxHealth() / w.whole() : 1) / h.amount()) : 1;
        if (load.equals("one")) {
            m *= 10;
            word(p, t, "ONE.", GOLD, 2.2f);
            level.sendParticles(ParticleTypes.EXPLOSION, t.getX(), mid(t).y, t.getZ(), 3, .4, .4, .4, 0);
            Fx.shake(level, t.position(), 24, 3, 12);
            slowMotion(p, 250);
        } else if (TRAPS.contains(load)) later(p, 1, () -> landed(p, s, shot, t.position()));
        for (int i = 0; i < 2; i++) {
            if (t != s.target() || !s.count.containsKey("mark" + i) || !has(p, "weak_spot")) continue;
            Vec3 d = shot.getDeltaMovement().normalize(), rel = t.position().add(marks(s, t, i)).subtract(shot.position());
            if (rel.subtract(d.scale(rel.dot(d))).length() > size(p, s)) continue;
            m += (float) tune(p, "weak_spot.power", 1.6);
            Trials.touch(p, t, "weak_spot");
            word(p, t, "BULLSEYE!", GOLD, 1.2f);
            sound(level, p.position(), SoundEvents.ARROW_HIT_PLAYER, .8f, 1.7f);
            level.sendParticles(ParticleTypes.ENCHANTED_HIT, shot.getX(), shot.getY(), shot.getZ(), 20, .1, .1, .1, .5);
            remark(p, s);
            fire(p, "spot", t);
            if (has(p, "straight_through")) foes(p, t.position(), tune(p, "straight_through.range", 16)).stream().filter(e -> e != t && t.hasLineOfSight(e)).findFirst().ifPresent(next -> later(p, 1, () -> {
                Vec3 dir = mid(next).subtract(mid(t)).normalize();
                as("straight_through", () -> shoot(p, mid(t).add(dir.scale(t.getBbWidth() + .7)), dir, 1));
            }));
            break;
        }
        if (full(shot)) fire(p, "full", t);
        if (s.air > 2) fire(p, "air", t);
        if (s.air > 2 && has(p, "hang_time") && !load.equals("extra")) later(p, 1, () -> {
            Vec3 at = t.position();
            Fx.ring(level, ParticleTypes.CLOUD, at.add(0, .3, 0), 2.6, 26);
            level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + .6, at.z, 1, 0, 0, 0, 0);
            sound(level, at, SoundEvents.WIND_CHARGE_BURST.value(), .8f, .8f);
            as("hang_time", () -> foes(p, at, 3).forEach(e -> {
                hit(p, e, .6);
                away(e, at, .5);
            }));
        });
        if (s.on("never_landed") && s.n("aloft") < 300) running(p, "never_landed", s.left("never_landed") + (int) tune(p, "never_landed.extend", 30));
        return m;
    }

    private static float size(ServerPlayer p, State s) {
        return (float) (tune(p, "weak_spot.size", .45) * (s.air > 0 && has(p, "big_in_the_air") ? 2 : 1));
    }

    private static void remark(ServerPlayer p, State s) {
        s.count.put("mark0", p.getRandom().nextInt(1000));
        s.count.put("mark1", p.getRandom().nextInt(1000));
    }

    /** The mark sits on the side that faced the archer, relative to the feet. */
    private static Vec3 marks(State s, LivingEntity t, int i) {
        int r = s.n("mark" + i);
        double a = Math.toRadians(s.n("markdir")) + (r % 10 - 4.5) * .2 + (i == 0 ? 0 : 1);
        return new Vec3(Math.cos(a) * t.getBbWidth() * .5, t.getBbHeight() * (.25 + r / 1000.0 * .65), Math.sin(a) * t.getBbWidth() * .5);
    }

    @Override
    void tick(ServerPlayer p, State s) {
        ServerLevel level = p.serverLevel();
        if (has(p, "weak_spot") && armed(p) && p.tickCount % 5 == 0) {
            LivingEntity t = aim(p, 48);
            if (t != null && (t != s.target() || !s.on("marked"))) {
                s.target = t;
                Vec3 to = p.position().subtract(t.position());
                s.count.put("markdir", (int) Math.toDegrees(Math.atan2(to.z, to.x)));
                remark(p, s);
                s.set("marked", 100);
            }
            t = s.target();
            for (int i = 0; i < 2 && t != null && s.on("marked"); i++) {
                if (i == 1 && !(held(t) && has(p, "two_marks"))) break;
                Fx.send(p, new SkillNet.Shape(-p.getId() * 2 - i, "mark", t.getId(), marks(s, t, i), Vec3.ZERO, size(p, s), RED, 12, ""));
            }
        }
        if (s.air == 0) s.count.remove("hang");
        else if (has(p, "hang_time") && p.isUsingItem() && armed(p) && s.n("hang") < tune(p, "hang_time.time", 40)) {
            if (s.add("hang", 1) == 1 && p.getDeltaMovement().y < 0) Fx.launch(p, p.getDeltaMovement().multiply(1, .1, 1));
            give(p, MobEffects.SLOW_FALLING, .3, 0);
            if (p.tickCount % 3 == 0) level.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY(), p.getZ(), 1, .2, 0, .2, 0);
        }
        if (s.n("one") > 0) {
            if (s.still == 0) {
                s.count.remove("one");
                running(p, "one_arrow", 0);
                cool(p, "one_arrow", 60);
                say(p, "You moved.");
            } else if (!s.on("one_arrow")) {
                s.count.remove("one");
                running(p, "one_arrow", 200);
                s.set("one_ready", 200);
                cool(p, "one_arrow", 800);
                word(p, p, "NOW.", GOLD, 1.2f);
                sound(level, p.position(), SoundEvents.CROSSBOW_LOADING_END.value(), 1, .6f);
            } else if (p.tickCount % 4 == 0) Fx.ring(level, ParticleTypes.END_ROD, p.position().add(0, .1, 0), .4 + s.left("one_arrow") / 30.0, 16);
        }
        boolean up = s.on("never_landed");
        if (up) {
            s.add("aloft", 1);
            if (p.tickCount % 3 == 0) level.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY(), p.getZ(), 1, .3, 0, .3, 0);
        } else if (s.count.remove("aloft") != null) give(p, MobEffects.SLOW_FALLING, 5, 0);
        // Rises first, floats once the jump is spent.
        attribute(p, Attributes.GRAVITY, "technique", up && p.getDeltaMovement().y < .25 && s.n("aloft") > 8 ? -1 : 0, Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    void landed(ServerPlayer p, State s, Projectile shot, Vec3 at) {
        String load = LOAD.remove(shot);
        if (load == null || !TRAPS.contains(load)) return;
        LOAD.put(shot, "extra");
        shot.discard();
        trap(p, s, load, ground(p.level(), at, p));
    }

    private static void trap(ServerPlayer p, State s, String kind, Vec3 at) {
        ServerLevel level = p.serverLevel();
        List<Zone> traps = s.zones.stream().filter(z -> TRAPS.contains(z.kind)).toList();
        if (traps.size() >= tune(p, "snare.max", 3)) drop(s, traps.getFirst());
        sound(level, at, SoundEvents.TRIPWIRE_CLICK_ON, 1, 1);
        switch (kind) {
            case "snare" -> {
                Zone z = lay(s, new Zone("snare", "circle", level, at, at, tune(p, "snare.radius", 1.6), 1600, 0xC9A26B));
                z.tick = q -> foes(p, q.at, q.r).stream().findFirst().ifPresent(e -> {
                    int hold = (int) tune(p, "snare.hold", 60);
                    hold(e, hold);
                    daze(e, hold);
                    as("snare", () -> hit(p, e, 2.8));
                    for (LivingEntity o : foes(p, q.at, 5)) if (o != e && !tough(o)) {
                        Fx.line(level, ParticleTypes.CRIT, mid(o), mid(e), .3);
                        shove(o, flat(e.position().subtract(o.position())).scale(Math.min(1.1, o.distanceTo(e) * .28)).add(0, .22, 0));
                        slow(o, 50, 2);
                        daze(o, 40);
                    }
                    snap(p, q, e, "SNAP!");
                });
            }
            case "lure" -> {
                Zone z = lay(s, new Zone("lure", "circle", level, at, at, .8, (int) tune(p, "lure.time", 120), RED));
                z.tick = q -> {
                    if (q.age() % 10 != 0) return;
                    level.sendParticles(ParticleTypes.NOTE, q.at.x, q.at.y + .8, q.at.z, 1, .2, .1, .2, 1);
                    sound(level, q.at, SoundEvents.NOTE_BLOCK_BELL.value(), .7f, 1 + q.age() % 40 / 60f);
                    for (LivingEntity e : foes(p, q.at, tune(p, "lure.radius", 12))) {
                        if (!(e instanceof Mob m) || tough(e)) continue;
                        m.setTarget(null);
                        m.getNavigation().moveTo(q.at.x, q.at.y, q.at.z, 1.15);
                    }
                };
                z.over = q -> {
                    level.sendParticles(ParticleTypes.EXPLOSION, q.at.x, q.at.y + .6, q.at.z, 4, 1, .3, 1, 0);
                    Fx.sphere(level, ParticleTypes.CRIT, q.at.add(0, .6, 0), 3, 60);
                    sound(level, q.at, SoundEvents.GENERIC_EXPLODE.value(), .9f, 1.3f);
                    Fx.shake(level, q.at, 16, 1.4f, 7);
                    Fx.popup(level, q.at.add(0, 2, 0), "SURPRISE!", RED, 1.5f);
                    as("lure", () -> burst(p, q.at.add(0, .6, 0), 4, tune(p, "lure.power", 3.2)).forEach(e -> {
                        away(e, q.at, .5);
                        daze(e, 50);
                    }));
                    fire(p, "lure", null, q.at);
                };
            }
            default -> {
                Zone post = s.zones("post").stream().findFirst().orElse(null);
                if (post == null || post.at.distanceTo(at) > 20 || post.level != level) {
                    if (post != null) drop(s, post);
                    lay(s, new Zone("post", "circle", level, at, at, .5, 600, WHITE));
                    return;
                }
                drop(s, post);
                Zone z = lay(s, new Zone("trip", "line", level, post.at, at, .35, 1600, WHITE));
                z.tick = q -> onLine(p, q.at, q.to, .35).stream().findFirst().ifPresent(e -> {
                    as("tripline", () -> hit(p, e, tune(p, "tripline.power", 4)));
                    daze(e, 45);
                    shove(e, flat(e.getDeltaMovement()).scale(.4).add(0, .3, 0));
                    snap(p, q, e, "WHOOPS!");
                });
            }
        }
    }

    private static void snap(ServerPlayer p, Zone z, LivingEntity e, String word) {
        z.end = now;
        word(p, e, word, GOLD, 1.3f);
        sound(p.level(), e.position(), SoundEvents.LEASH_KNOT_PLACE, 1, .6f);
        dust(p.serverLevel(), e.position(), 1, 20);
        fire(p, "trap", e);
    }
}
