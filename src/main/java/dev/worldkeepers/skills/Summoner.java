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

final class Summoner extends Kit {
    static final List<String> TOTEMS = List.of("shoot", "heal", "draw");

    @Override
    int cast(ServerPlayer p, State s, String id, boolean down) {
        ServerLevel level = p.serverLevel();
        Vec3 me = p.position();
        Helper pet = pet(s);
        switch (id) {
            case "call" -> {
                if (pet != null) {
                    s.helpers.stream().filter(h -> h.kind().equals("creature") || h.kind().equals("small")).forEach(h -> h.near(me));
                    pet.heal(pet.getMaxHealth() / 4);
                    sound(level, me, SoundEvents.NOTE_BLOCK_FLUTE.value(), 1, 1.5f);
                    return OK;
                }
                if (s.on("rest")) {
                    say(p, "It is still resting. " + (s.left("rest") / 20 + 1) + " seconds.");
                    return FAIL;
                }
                call(p, s);
            }
            case "good_dog" -> {
                if (pet == null) {
                    say(p, "There is nobody to praise.");
                    return FAIL;
                }
                level.sendParticles(ParticleTypes.HEART, pet.getX(), pet.getY() + pet.getBbHeight() + .3, pet.getZ(), 5, .4, .2, .4, 0);
                sound(level, pet.position(), SoundEvents.WOLF_AMBIENT, 1, 1.3f);
                LivingEntity t = s.on("trick") ? pet.bitten : null;
                if (t == null || !t.isAlive()) {
                    pet.heal(2);
                    say(p, "Good dog. Now do it right after a bite.");
                    return OK;
                }
                s.end("trick");
                word(p, pet, "GOOD!", 0xFF9FB2, 1.5f);
                pet.near(t.position());
                pet.bite(t, 1 + tune(p, "good_dog.power", .7));
                Fx.shake(level, t.position(), 8, 1.2f, 6);
                fire(p, "praise", t);
                return 10;
            }
            case "old_friend" -> {
                if (pet == null) pet = call(p, s);
                Helper big = pet;
                int time = (int) tune(p, "old_friend.time", 200);
                running(p, id, time);
                big.near(me);
                big.grow(tune(p, "old_friend.scale", 3), time);
                sound(level, me, SoundEvents.WARDEN_ROAR, .7f, 1.6f);
                Fx.shake(level, me, 20, 2, 14);
                word(p, big, "OLD FRIEND!", GOLD, 1.6f);
                foes(p, big.position(), 12).forEach(e -> {
                    if (e instanceof Mob m && !tough(e)) m.setTarget(big);
                });
            }
            case "totem" -> {
                String kind = TOTEMS.get((s.add("totems", 1) - 1) % 3);
                Vec3 at = safe(level, p, spot(p, 6));
                List<Helper> old = totems(s);
                if (old.size() >= tune(p, "totem.max", 3)) old.getFirst().end();
                Helper t = Helper.spawn(p, s, kind, at == null ? me : at, (int) tune(p, "totem.time", 800));
                if (pet != null && has(p, "rucksack") && pet.getPassengers().isEmpty()) t.startRiding(pet, true);
                sound(level, t.position(), SoundEvents.BAMBOO_WOOD_PLACE, 1, .6f);
                dust(level, t.position(), 1, 20);
                fire(p, "planted", null);
            }
            case "the_works" -> {
                List<Helper> all = totems(s);
                if (all.isEmpty()) {
                    say(p, "None of your totems stand.");
                    return FAIL;
                }
                int time = (int) tune(p, "the_works.time", 240);
                running(p, id, time);
                all.forEach(h -> {
                    h.stopRiding();
                    h.walk(time);
                    word(p, h, "HUP!", GOLD, 1.1f);
                });
                sound(level, me, SoundEvents.IRON_GOLEM_REPAIR, 1, .8f);
            }
            case "that_one" -> {
                LivingEntity t = aim(p, 36);
                if (t == null) {
                    say(p, "Point at somebody.");
                    return FAIL;
                }
                int time = (int) tune(p, "that_one.time", 200);
                s.target = t;
                running(p, id, time);
                if (s.helpers.isEmpty()) Helper.spawn(p, s, "bird", p.getEyePosition().add(0, .5, 0), time + 40);
                for (Mob m : level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(40), m -> m instanceof net.minecraft.world.entity.OwnableEntity o && p.getUUID().equals(o.getOwnerUUID()))) m.setTarget(t);
                if (has(p, "good_ears") && pet != null) pet.near(t.position());
                Fx.near(level, t.position(), 64, new SkillNet.Shape(-p.getId() * 2 - 1, "mark", t.getId(), new Vec3(0, t.getBbHeight() + .7, 0), Vec3.ZERO, .5f, GOLD, time, ""));
                sound(level, me, SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 1, 1.5f);
                word(p, t, "THAT ONE!", GOLD, 1.2f);
            }
            case "places" -> {
                List<LivingEntity> all = new ArrayList<>(s.helpers.stream().filter(h -> !h.isPassenger()).toList());
                all.sort(Comparator.comparingDouble(h -> -mid(h).subtract(p.getEyePosition()).normalize().dot(p.getLookAngle())));
                // What the catalyst called or the player tamed counts as well.
                friends(p, me, 24).stream().filter(f -> f instanceof ServerPlayer || f instanceof net.minecraft.world.entity.OwnableEntity o && p.getUUID().equals(o.getOwnerUUID()) && !s.helpers.contains(f)).forEach(all::add);
                if (all.isEmpty()) {
                    say(p, "Nobody to trade places with.");
                    return FAIL;
                }
                LivingEntity a = all.getFirst(), b = all.size() > 1 ? all.get(1) : p;
                Vec3 pa = a.position(), pb = b.position();
                boolean went = put(p, a, pb);
                if (!went || !put(p, b, pa)) {
                    if (went) a.teleportTo(pa.x, pa.y, pa.z);
                    say(p, "One of you would have nowhere to stand.");
                    return FAIL;
                }
                for (Vec3 v : List.of(pa, pb)) {
                    Fx.ring(level, ParticleTypes.NOTE, v.add(0, 1, 0), .8, 8);
                    foes(p, v, 5).forEach(e -> {
                        hit(p, e, tune(p, "places.power", 2.4));
                        daze(e, 24);
                        away(e, v, .6);
                    });
                    Fx.sphere(level, ParticleTypes.NOTE, v.add(0, 1, 0), 2.4, 24);
                    Fx.shake(level, v, 10, 1, 6);
                }
                mend(p, a, 3);
                mend(p, b, 3);
                sound(level, me, SoundEvents.NOTE_BLOCK_CHIME.value(), 1, 1.2f);
            }
            case "tutti" -> {
                LivingEntity t = s.target() != null && s.target().distanceTo(p) < 36 ? s.target() : foes(p, me, 24).stream().findFirst().orElse(null);
                if (t == null) {
                    say(p, "Tutti needs an audience.");
                    return FAIL;
                }
                int n = Math.clamp(s.n("called"), 3, 12);
                for (int i = 0; i < n; i++) {
                    Vec3 v = safe(level, p, t.position().add(new Vec3(2.2 + t.getBbWidth() / 2, 0, 0).yRot((float) (Math.PI * 2 * i / n))));
                    Helper h = Helper.spawn(p, s, "echo", v == null ? t.position() : v, 26);
                    h.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, mid(t));
                    int k = i;
                    later(p, 1 + i, () -> sound(level, t.position(), SoundEvents.NOTE_BLOCK_HARP.value(), 1, .6f + k * .1f));
                }
                later(p, 20, () -> {
                    if (t.isAlive()) hit(p, t, n * tune(p, "tutti.power", 1.2));
                    foes(p, t.position(), 4).forEach(e -> {
                        if (e != t) hit(p, e, n * .25);
                    });
                    level.sendParticles(ParticleTypes.NOTE, t.getX(), mid(t).y + 1, t.getZ(), 30, 1.5, 1, 1.5, 1);
                    level.sendParticles(ParticleTypes.EXPLOSION, t.getX(), mid(t).y, t.getZ(), 3, 1, .4, 1, 0);
                    sound(level, t.position(), SoundEvents.BELL_BLOCK, 2, .7f);
                    Fx.shake(level, t.position(), 24, 2.6f, 12);
                    word(p, t, "TUTTI!", GOLD, 2.2f);
                });
            }
            default -> {
                return FAIL;
            }
        }
        return OK;
    }

    static Helper pet(State s) {
        return s.helpers.stream().filter(h -> h.kind().equals("creature") && h.isAlive()).findFirst().orElse(null);
    }

    static List<Helper> totems(State s) {
        return s.helpers.stream().filter(h -> TOTEMS.contains(h.kind()) && h.isAlive()).toList();
    }

    private static Helper call(ServerPlayer p, State s) {
        ServerLevel level = p.serverLevel();
        s.end("rest");
        Vec3 at = safe(level, p, p.position().add(flat(p.getLookAngle()).scale(1.8)));
        Helper h = Helper.spawn(p, s, "creature", at == null ? p.position() : at, 0);
        if (has(p, "pack")) for (int i = 0; i < tune(p, "pack.count", 2); i++) Helper.spawn(p, s, "small", h.position().add(i * .7 - .7, 0, .5), 0);
        sound(level, h.position(), SoundEvents.WOLF_HOWL, .7f, 1.4f);
        level.sendParticles(ParticleTypes.POOF, h.getX(), h.getY() + .5, h.getZ(), 20, .4, .4, .4, .03);
        return h;
    }

    /** A helper hits. Two within a few ticks on the same enemy are one beat. */
    static void struck(ServerPlayer p, State s, Helper by, LivingEntity t) {
        if (!has(p, "in_time")) return;
        if (!s.on("beat") || s.n("beater") == by.getId() || s.n("beaten") != t.getId()) {
            s.set("beat", (int) tune(p, "in_time.window", 10));
            s.count.put("beater", by.getId());
            s.count.put("beaten", t.getId());
            return;
        }
        s.end("beat");
        later(p, 4, () -> {
            if (!t.isAlive()) return;
            as("in_time", () -> hit(p, t, .9));
            word(p, t, "IN TIME!", GOLD, 1.1f);
            p.serverLevel().sendParticles(ParticleTypes.NOTE, t.getX(), mid(t).y + .6, t.getZ(), 6, .5, .4, .5, 1);
            sound(p.level(), t.position(), SoundEvents.NOTE_BLOCK_BELL.value(), 1, 1.3f);
            fire(p, "together", t);
        });
    }

    @Override
    void tick(ServerPlayer p, State s) {
        if (s.n("called") > 0 && !s.on("fight")) s.count.put("called", s.helpers.size());
    }

    @Override
    float strikes(ServerPlayer p, State s, Hit h) {
        return 1;
    }

    @Override
    void kill(ServerPlayer p, State s, LivingEntity t) {
        if (t == s.target() && s.on("that_one")) foes(p, t.position(), 20).stream().filter(e -> e != t && e.isAlive()).findFirst().ifPresent(next -> {
            s.target = next;
            int left = s.left("that_one") + 60;
            running(p, "that_one", left);
            Fx.line(p.serverLevel(), ParticleTypes.END_ROD, mid(t), mid(next), .3);
            Fx.near(p.serverLevel(), next.position(), 64, new SkillNet.Shape(-p.getId() * 2 - 1, "mark", next.getId(), new Vec3(0, next.getBbHeight() + .7, 0), Vec3.ZERO, .5f, GOLD, left, ""));
            sound(p.level(), next.position(), SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 1, 1.8f);
            word(p, next, "AND THAT ONE!", GOLD, 1.2f);
        });
        if (!has(p, "spare_parts") || t.distanceTo(p) > 20) return;
        cool(p, "totem", 0);
        for (Helper h : totems(s)) {
            h.life += (int) tune(p, "spare_parts.time", 200);
            h.heal(6);
            Fx.line(p.serverLevel(), ParticleTypes.WAX_ON, mid(t), mid(h), .5);
        }
        word(p, t, "PARTS!", 0xD8B27A, 1);
    }
}
