package dev.worldkeepers.combat;

import com.google.gson.JsonObject;
import dev.worldkeepers.core.Fx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Do not stop moving. The charge is Stride. */
final class Wayfarer extends Family {
    private record Slab(Vec3 at, long until) {}

    Wayfarer(JsonObject json) {
        super(json, "ZOOM!", "STEP ASIDE!", "WHOOSH!", "MIND THE WAY!");
        does(Type.SWORD, "At full Stride the next hit is a running cut that carries you through everybody in the way.");
        does(Type.GREATSWORD, "At full Stride the next swing carries you through everybody in the way.");
        does(Type.BOW, "You draw at a full run. The arrow goes through one more enemy for every five blocks you ran.");
        does(Type.CANNON, "The shell goes through one more enemy for every five blocks you ran since the last one.");
        does(Type.STAFF, "Running leaves a glowing road: fast for friends, backwards for enemies. Close it into a loop and strike all inside.");
        does(Type.DAGGERS, "Running past enemies marks them. Turn around to strike everybody you marked.");
        does(Type.HAMMER, "Stride builds while you walk behind your guard. The slam sends a wall ahead of you.");
        does(Type.CATALYST, "Calls a small amble with a hut on its back. The longer it walks with you, the more windows shoot.");
    }

    @Override
    public float useSpeed(Type type) {
        return type == Type.BOW ? 1 : type == Type.HAMMER ? .7f : super.useSpeed(type);
    }

    @Override
    void tick(Fighter f, ServerPlayer p, ItemStack s, Type t) {
        if (f.now % 2 != 0) return;
        String weight = CombatSystem.has(p, "last_migration:roadworn") ? CombatSystem.weight(p) : "";
        boolean guard = t == Type.HAMMER && p.isUsingItem();
        if (weight.equals("light")) {
            boolean falling = !p.onGround() && p.fallDistance > 2;
            if (!falling && f.bag("fell", () -> false)) charge(s, charge(s) + 35);
            f.bag.put("fell", falling);
        }
        if (f.speed > (guard ? .03 : .11) && (t != Type.HAMMER || guard)) {
            charge(s, charge(s) + (guard ? 4 : 5));
            f.bag.put("stopped", false);
        } else if (f.speed < .06 && charge(s) > 0 && !holds(s)) {
            if (!f.bag("stopped", () -> false)) {
                f.bag.put("stopped", true);
                long free = f.bag("laces", () -> 0L);
                f.bag.put("rest", CombatSystem.has(p, "last_migration:spare_laces") && f.now >= free);
                if (f.bag("rest", () -> false)) f.bag.put("laces", f.now + 1200);
            }
            if (!f.bag("rest", () -> false)) charge(s, charge(s) - (weight.equals("medium") ? 4 : 8));
        }
        if (charge(s) >= 100 && f.now % 6 == 0) Strike.puff(p, p.position().add(0, .1, 0), ParticleTypes.CLOUD, 1, .15, .01);
        if (t == Type.BOW) {
            double run = p.isUsingItem() ? f.bag("run", () -> 0d) + f.speed * 2 : 0;
            if (p.isUsingItem() || f.now - f.hitAt > 5) f.bag.put("run", run);
        }
        if (t == Type.CANNON) f.bag.put("run", Math.min(40, f.bag("run", () -> 0d) + f.speed * 2));
        if (t == Type.STAFF || t == Type.SPELLBOOK) road(f, p, s);
        if (t == Type.DAGGERS) marks(f, p, s);
    }

    @Override
    float hurt(ServerPlayer p, ItemStack s, Type t, DamageSource source, float amount) {
        if (!holds(s) && !(CombatSystem.has(p, "last_migration:roadworn") && CombatSystem.weight(p).equals("heavy"))) charge(s, charge(s) - 30);
        return amount;
    }

    @Override
    boolean swing(ServerPlayer p, ItemStack s, Type t, int step, boolean heavy) {
        if (t == Type.DAGGERS || t == Type.SHIELD || charge(s) < 100) return false;
        float k = spend(p, s), dmg = CombatSystem.damage(s) * t.power * 2 * k;
        Vec3 dir = Strike.flat(p.getLookAngle()), from = p.getEyePosition().add(0, -.5, 0), to = from.add(dir.scale(6.5 * k));
        Fighter f = Fighter.of(p);
        f.dashUntil = f.now + 8;
        Fx.launch(p, dir.scale(1.3).add(0, .12, 0));
        Vis.beam(p.serverLevel(), from, to, .5f, bright, 8);
        Vis.slash(p.serverLevel(), from.add(dir.scale(2)), p.getYRot(), 0, 0, 3.6f, 170, bright, 8);
        List<LivingEntity> hit = Strike.line(p, from, to, 1.1);
        for (LivingEntity e : hit) if (Strike.hurt(p, e, dmg)) Strike.push(e, dir.yRot(.9f).scale(.4).add(0, .3, 0));
        Strike.sound(p, from, SoundEvents.PLAYER_ATTACK_SWEEP, 1, .8f);
        Strike.sound(p, from, SoundEvents.WIND_CHARGE_BURST.value(), .6f, 1.3f);
        if (!hit.isEmpty()) Strike.feel(p, hit.getFirst().position(), 2, true);
        Strike.say(p, to.add(0, 1, 0), word(p.getRandom()), bright, 1.3f);
        return true;
    }

    @Override
    void shot(ServerPlayer p, ItemStack s, Type t, Shot shot, boolean full) {
        Fighter f = Fighter.of(p);
        double run = f.bag("run", () -> 0d);
        f.bag.put("run", 0d);
        int more = (int) (run / 5);
        shot.pierce += more;
        shot.damage *= 1 + Math.min(.5f, more * .08f);
        if (more > 0) Strike.say(p, p.getEyePosition().add(p.getLookAngle().scale(1.6)), "THROUGH " + (more + 1), bright, .7f);
    }

    private void road(Fighter f, ServerPlayer p, ItemStack s) {
        List<Slab> road = f.bag("road", ArrayList::new);
        road.removeIf(r -> r.until < f.now);
        ServerLevel level = p.serverLevel();
        if (charge(s) >= 25 && p.onGround() && (road.isEmpty() || road.getLast().at.distanceTo(p.position()) > 1.1)) {
            road.add(new Slab(p.position(), f.now + 170));
            Vis.disc(level, p.position().add(0, .05, 0), .85f, bright, 170);
            for (int i = 0; i < road.size() - 7; i++) if (road.get(i).at.distanceTo(p.position()) < 1.7) {
                loop(p, s, road.subList(i, road.size()).stream().map(Slab::at).toList());
                road.clear();
                return;
            }
        }
        if (f.now % 6 != 0) return;
        for (int i = 0; i < road.size(); i++) {
            Vec3 at = road.get(i).at;
            for (ServerPlayer o : Strike.friends(p, at, 1.4)) Strike.effect(o, MobEffects.MOVEMENT_SPEED, 30, 1);
            Vec3 back = road.get(Math.max(0, i - 3)).at;
            for (LivingEntity e : Strike.around(p, at.add(0, .5, 0), .9)) Strike.push(e, Strike.flat(back.subtract(e.position())).scale(.28));
        }
    }

    private void loop(ServerPlayer p, ItemStack s, List<Vec3> ring) {
        Vec3 mid = ring.stream().reduce(Vec3.ZERO, Vec3::add).scale(1.0 / ring.size());
        double r = ring.stream().mapToDouble(v -> v.distanceTo(mid)).max().orElse(3);
        float k = spend(p, s), dmg = CombatSystem.damage(s) * 2.4f * k;
        for (int i = 0; i < ring.size(); i++) Vis.beam(p.serverLevel(), ring.get(i).add(0, .3, 0), ring.get((i + 1) % ring.size()).add(0, .3, 0), .3f, bright, 14);
        for (LivingEntity e : Strike.around(p, mid.add(0, 1, 0), r + 1)) {
            if (!inside(ring, e.position()) || !Strike.spell(p, e, dmg)) continue;
            Vis.pillar(p.serverLevel(), e.position(), .6f, 4, bright, 12);
            Strike.push(e, new Vec3(0, .5, 0));
        }
        Strike.sound(p, mid, SoundEvents.TRIDENT_THUNDER.value(), .5f, 1.6f);
        Fx.shake(p.serverLevel(), mid, 14, .8f, 8);
        Strike.say(p, mid.add(0, 2, 0), "FULL CIRCLE!", bright, 1.5f);
    }

    static boolean inside(List<Vec3> ring, Vec3 v) {
        boolean in = false;
        for (int i = 0, j = ring.size() - 1; i < ring.size(); j = i++) {
            Vec3 a = ring.get(i), b = ring.get(j);
            if (a.z > v.z != b.z > v.z && v.x < (b.x - a.x) * (v.z - a.z) / (b.z - a.z) + a.x) in = !in;
        }
        return in;
    }

    private void marks(Fighter f, ServerPlayer p, ItemStack s) {
        if (charge(s) >= 25 && f.speed > .1) for (LivingEntity e : Strike.around(p, p.position().add(0, .8, 0), 2.6)) {
            if (f.marks.put(e, f.now + 60) == null) {
                Vis.orb(p.serverLevel(), Strike.top(e), .16f, bright, 40);
                Strike.sound(p, e.position(), SoundEvents.NOTE_BLOCK_HAT.value(), .7f, 1.6f);
                f.bag.put("marked", f.now);
            }
        }
        if (f.marks.isEmpty() || f.now - f.bag("marked", () -> 0L) < 5) return;
        Vec3 look = Strike.flat(p.getLookAngle());
        if (f.marks.keySet().stream().noneMatch(e -> e.distanceTo(p) > 1.6 && Strike.flat(e.position().subtract(p.position())).dot(look) > .6)) return;
        float k = spend(p, s), dmg = CombatSystem.damage(s) * 1.25f * k;
        List<LivingEntity> all = List.copyOf(f.marks.keySet());
        f.marks.clear();
        for (LivingEntity e : all) {
            Vec3 at = e.getBoundingBox().getCenter();
            Vis.beam(p.serverLevel(), p.getEyePosition().add(0, -.4, 0), at, .14f, bright, 6);
            Vis.slash(p.serverLevel(), at.subtract(look), p.getYRot(), 0, p.getRandom().nextInt(180), 1.8f, 160, bright, 7);
            Strike.hurt(p, e, dmg);
        }
        Strike.feel(p, all.getFirst().position(), 1, true);
        Strike.say(p, Strike.top(all.getFirst()), "LOOK BACK!", bright, 1.2f);
    }

    @Override
    void slam(ServerPlayer p, ItemStack s, Vec3 at, float r, int charge, float dmg) {
        if (charge < 33) return;
        Vec3 dir = Strike.flat(p.getLookAngle());
        float yaw = p.getYRot(), wide = 2 + charge / 40f;
        Set<LivingEntity> hit = new HashSet<>();
        Strike.going(p, at, 8 + charge / 12, 2, (now, i) -> {
            Vec3 w = Strike.ground(now.serverLevel(), at.add(dir.scale(1 + i * .9)).add(0, 1, 0));
            Vis.wall(now.serverLevel(), w, yaw, wide * 2, 2.6f, bright, 4);
            Strike.puff(now, w.add(0, .2, 0), ParticleTypes.CLOUD, 4, wide * .4, .02);
            for (LivingEntity e : Strike.around(now, w.add(0, 1, 0), wide)) {
                if (hit.add(e)) Strike.hurt(now, e, dmg * .5f);
                Strike.push(e, dir.scale(.45).add(0, .06, 0));
            }
            if (i % 4 == 0) for (ServerPlayer o : Strike.friends(now, w, 6)) Strike.effect(o, MobEffects.MOVEMENT_SPEED, 20, 1);
        });
    }

    @Override
    void summon(ServerPlayer p, ItemStack s, Helper h) {
        h.look("mob:worldkeepers:helper_amble");
        h.range = 10;
        h.every = 34;
        h.shotColor = bright;
        h.size(.8f);
        h.onTick = x -> {
            if (x.tickCount % 400 != 0 || x.level >= 4) return;
            x.level++;
            x.shots++;
            x.size(.8f + x.level * .15f);
            Strike.say(p, Strike.top(x), "ANOTHER FLOOR!", bright, .9f);
            Strike.sound(p, x.position(), SoundEvents.WOOD_PLACE, 1, .8f);
        };
    }

    @Override
    void small(ServerPlayer p, Vec3 at, LivingEntity target, float dmg) {
        Strike.effect(p, MobEffects.MOVEMENT_SPEED, 50, 1);
        for (LivingEntity e : Strike.around(p, at, 2)) {
            Strike.hurt(p, e, dmg * .4f);
            Strike.push(e, Strike.flat(e.position().subtract(p.position())).scale(.8).add(0, .2, 0));
        }
    }
}
