package dev.worldkeepers.combat;

import com.google.gson.JsonObject;
import dev.worldkeepers.core.Fx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Give weight, take weight. Everybody has three stones. */
final class Lunaris extends Family {
    private record Taken(int stones, long until) {}

    /** The small moon of the staff and those who circle it. */
    private static final class Moon {
        final List<LivingEntity> held = new ArrayList<>();
        Strike.Going going;
    }

    private static final int DARK = 0x6E7FB8;

    Lunaris(JsonObject json) {
        super(json, "UP YOU GO!", "THUD!", "WHUMP!", "MIND YOUR HEAD!");
        String blade = "Each hit takes a stone of weight. The third lifts them off their feet. Strike from above to give it all back.";
        does(Type.SWORD, blade);
        does(Type.GREATSWORD, blade);
        does(Type.SPEAR, blade);
        does(Type.BOW, "Drawing makes you light. A full arrow makes its target the new down: everybody falls towards it.");
        does(Type.CANNON, "A hot shell makes its target the new down: everybody falls towards it.");
        does(Type.STAFF, "The big spell raises a small moon, and enemies circle it. Cast again and they land where you point.");
        does(Type.DAGGERS, "A stab marks. Right click falls towards the marked one, upwards too. A kill lets you fall again at once.");
        does(Type.SHIELD, "Raised, it drops what flies at you and makes enemies heavy. Let go and they turn light and fly.");
        does(Type.HAMMER, "Blocked weight goes into the slam, and everybody hit is thrown up.");
        does(Type.TOTEM, "A tide post. High lifts, low drops, and a stone pony kicks to the beat.");
        does(Type.CATALYST, "Calls a stone pony, heavy on one beat and quick on the next.");
    }

    @Override
    public boolean thirds(Type type) {
        return type.blade() && type != Type.DAGGERS && type != Type.SHIELD;
    }

    private static Map<LivingEntity, Taken> taken(Fighter f) {
        return f.bag("stones", WeakHashMap::new);
    }

    @Override
    void tick(Fighter f, ServerPlayer p, ItemStack s, Type t) {
        if (t.bow() && p.isUsingItem() && p.getTicksUsingItem() > 6) {
            Strike.effect(p, MobEffects.SLOW_FALLING, 10, 0);
            Strike.effect(p, MobEffects.JUMP, 10, 1);
        }
        if (thirds(t) && charge(s) > 0 && f.now % 10 == 0 && taken(f).values().stream().allMatch(x -> x.until < f.now)) charge(s, 0);
    }

    static void lift(ServerPlayer p, LivingEntity e, double up) {
        Strike.push(e, new Vec3(0, up, 0));
        Strike.effect(e, MobEffects.SLOW_FALLING, 26, 0);
        Strike.puff(p, e.position().add(0, .3, 0), ParticleTypes.END_ROD, 6, .3, .02);
    }

    static void drop(ServerPlayer p, LivingEntity e) {
        e.removeEffect(MobEffects.SLOW_FALLING);
        e.removeEffect(MobEffects.LEVITATION);
        Fx.launch(e, new Vec3(0, -1.6 * (1 - e.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE)), 0));
    }

    @Override
    void landed(ServerPlayer p, ItemStack s, Type t, LivingEntity target, float damage, boolean heavy) {
        Fighter f = Fighter.of(p);
        if (t == Type.DAGGERS) {
            f.marks.put(target, f.now + 600);
            Vis.orb(p.serverLevel(), Strike.top(target), .14f, bright, 30);
            return;
        }
        if (!thirds(t)) return;
        Map<LivingEntity, Taken> all = taken(f);
        Taken old = all.get(target);
        int n = old == null || old.until < f.now ? 0 : old.stones;
        if (n > 0 && (p.fallDistance > .4 || p.getXRot() > 38 && n >= 3)) {
            all.remove(target);
            charge(s, 0);
            float k = spend(p, s);
            drop(p, target);
            float back = damage * .5f * n * k;
            Vec3 at = Strike.ground(p.serverLevel(), target.position());
            Strike.later(p, 4, now -> {
                for (LivingEntity e : Strike.around(now, at, 2.6 * k)) Strike.hurt(now, e, back);
                Vis.ring(now.serverLevel(), at.add(0, .1, 0), 3.4f * k, bright, 10);
                Strike.sound(now, at, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1, .9f);
                Strike.feel(now, at, 3, true);
                Strike.say(now, at.add(0, 1.6, 0), "DOWN!", bright, 1.4f);
            });
            return;
        }
        n = Math.min(3, n + (t == Type.GREATSWORD ? 2 : 1));
        all.put(target, new Taken(n, f.now + (CombatSystem.has(p, "borrowed_moon:clerks_cuff") ? 200 : 100)));
        charge(s, n == 3 ? 100 : n * 34);
        if (n < 3) return;
        lift(p, target, .62);
        Strike.say(p, Strike.top(target), "UP YOU GO!", bright, 1.1f);
        Strike.sound(p, target.position(), SoundEvents.BREEZE_JUMP, .8f, .8f);
    }

    @Override
    void shot(ServerPlayer p, ItemStack s, Type t, Shot shot, boolean full) {
        if (!full) return;
        float dmg = shot.damage;
        shot.onEnd = (b, at) -> {
            if (b.owner() == null) return;
            LivingEntity target = b.seen.stream().findFirst().orElse(null);
            Vis.orb(b.owner().serverLevel(), at, .7f, DARK, 44);
            Strike.sound(b.owner(), at, SoundEvents.BEACON_POWER_SELECT, .8f, .6f);
            Strike.going(b.owner(), at, 20, 2, (now, i) -> {
                Vec3 down = target != null && target.isAlive() ? target.getBoundingBox().getCenter() : at;
                if (i % 5 == 0) Vis.ring(now.serverLevel(), down.add(0, -.6, 0), 7 - i * .25f, bright, 7);
                for (LivingEntity e : Strike.around(now, down, 8)) if (e != target) Strike.push(e, down.subtract(e.position()).normalize().scale(.3).add(0, .05, 0));
                for (ItemEntity e : now.serverLevel().getEntitiesOfClass(ItemEntity.class, net.minecraft.world.phys.AABB.ofSize(down, 14, 10, 14))) Fx.push(e, down.subtract(e.position()).normalize().scale(.12));
                if (i < 19) return;
                Moves.burst(now, this, down, 2.4f, dmg * .55f, List.of());
                Strike.say(now, down.add(0, 1.2, 0), "WHUMP!", bright, 1.2f);
            });
        };
    }

    @Override
    void bolt(ServerPlayer p, ItemStack s, Shot shot) {
        if (Fighter.of(p).bag.get("moon") instanceof Moon m) letGo(p, m, Strike.spot(p, 26), CombatSystem.damage(s) * 1.8f);
    }

    @Override
    boolean cast(ServerPlayer p, ItemStack s, Vec3 at, float full, float dmg) {
        Fighter f = Fighter.of(p);
        if (f.bag.get("moon") instanceof Moon m) {
            letGo(p, m, at, dmg);
            return true;
        }
        Moon moon = new Moon();
        Vec3 mid = at.add(0, 3, 0);
        moon.held.addAll(Strike.around(p, at.add(0, 1, 0), 3.5 + full * 2).stream().limit(8).toList());
        f.bag.put("moon", moon);
        Vis.orb(p.serverLevel(), mid, .9f, bright, 80);
        Vis.ring(p.serverLevel(), at.add(0, .1, 0), 5, bright, 12);
        Strike.sound(p, mid, SoundEvents.BEACON_ACTIVATE, .7f, .7f);
        if (!moon.held.isEmpty()) Strike.say(p, mid.add(0, 1, 0), "ROUND AND ROUND", bright, 1);
        moon.going = Strike.going(p, mid, 38, 2, (now, i) -> {
            for (int j = 0; j < moon.held.size(); j++) {
                LivingEntity e = moon.held.get(j);
                double keep = 1 - e.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
                if (!e.isAlive() || keep <= .1) continue;
                double a = i * .3 + j * Math.PI * 2 / moon.held.size();
                Fx.launch(e, mid.add(Math.cos(a) * 2.4, -.6, Math.sin(a) * 2.4).subtract(e.position()).scale(.3 * keep));
                if (i % 8 == 0) Strike.spell(now, e, dmg * .08f);
            }
            if (i == 37) letGo(now, moon, Strike.spot(now, 26), dmg);
        });
        return true;
    }

    private void letGo(ServerPlayer p, Moon m, Vec3 to, float dmg) {
        Fighter.of(p).bag.remove("moon");
        m.going.over = true;
        for (LivingEntity e : m.held) {
            if (!e.isAlive()) continue;
            Vec3 d = to.subtract(e.position());
            Strike.push(e, d.scale(.14).add(0, .35, 0).subtract(e.getDeltaMovement()));
        }
        Vis.beam(p.serverLevel(), m.going.at, to, .4f, bright, 10);
        Strike.later(p, 11, now -> {
            for (LivingEntity e : m.held) if (e.isAlive() && e.level() == now.level()) {
                drop(now, e);
                Strike.spell(now, e, dmg * .8f);
            }
            Moves.burst(now, this, to, 3, dmg * .5f, List.of());
            Strike.say(now, to.add(0, 1.6, 0), "THUD!", bright, 1.4f);
        });
    }

    @Override
    boolean dash(ServerPlayer p, ItemStack s) {
        Fighter f = Fighter.of(p);
        LivingEntity t = Strike.aim(p, 26) instanceof EntityHitResult h && h.getEntity() instanceof LivingEntity e ? e
                : f.marks.keySet().stream().filter(e -> e.distanceTo(p) < 30 && p.hasLineOfSight(e)).min(Comparator.comparingDouble(e -> e.distanceTo(p))).orElse(null);
        if (t == null || t.distanceTo(p) < 3) return false;
        f.dashUntil = f.now + 22;
        float dmg = CombatSystem.damage(s) * 1.7f;
        Vis.beam(p.serverLevel(), p.getEyePosition(), t.getBoundingBox().getCenter(), .1f, bright, 12);
        Strike.sound(p, p.position(), SoundEvents.BREEZE_JUMP, 1, .7f);
        Strike.Going[] g = new Strike.Going[1];
        g[0] = Strike.going(p, p.position(), 22, 1, (now, i) -> {
            now.resetFallDistance();
            if (!t.isAlive()) {
                g[0].over = true;
                return;
            }
            Vec3 d = t.getBoundingBox().getCenter().subtract(now.position().add(0, .8, 0));
            if (Strike.gap(t, now.position().add(0, .9, 0)) > 1.7) {
                if (i % 2 == 0) Fx.launch(now, d.normalize().scale(1.35));
                Strike.puff(now, now.position().add(0, .9, 0), ParticleTypes.END_ROD, 2, .1, 0);
                return;
            }
            g[0].over = true;
            Fx.launch(now, d.normalize().scale(-.2).add(0, .35, 0));
            Strike.effect(now, MobEffects.SLOW_FALLING, 30, 0);
            Strike.hit(now, t, now.getMainHandItem(), dmg, true, now, DamageTypes.PLAYER_ATTACK);
            Strike.feel(now, t.position(), 2, true);
            Strike.say(now, Strike.top(t), "DROPPED IN!", bright, 1.1f);
        });
        return true;
    }

    @Override
    void kill(ServerPlayer p, ItemStack s, Type t, LivingEntity dead) {
        if (t == Type.DAGGERS) p.getCooldowns().removeCooldown(s.getItem());
    }

    private List<LivingEntity> front(ServerPlayer p, double r) {
        Vec3 look = Strike.flat(p.getLookAngle());
        return Strike.around(p, p.position().add(0, 1, 0), r).stream().filter(e -> Strike.flat(e.position().subtract(p.position())).dot(look) > .35).toList();
    }

    @Override
    void guard(ServerPlayer p, ItemStack s, Type t, int ticks) {
        if (t != Type.SHIELD || ticks % 2 != 0) return;
        Vec3 look = Strike.flat(p.getLookAngle());
        for (Projectile x : p.serverLevel().getEntitiesOfClass(Projectile.class, p.getBoundingBox().inflate(5), x -> !(x.getOwner() instanceof Player) && x.getDeltaMovement().horizontalDistanceSqr() > .02)) {
            if (Strike.flat(x.position().subtract(p.position())).dot(look) < .1) continue;
            Fx.launch(x, new Vec3(0, -.8, 0));
            Strike.puff(p, x.position(), ParticleTypes.END_ROD, 5, .1, .02);
            charge(s, charge(s) + 20);
        }
        if (ticks % 6 == 0) for (LivingEntity e : front(p, 6)) {
            Strike.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 12, 3);
            Strike.push(e, new Vec3(0, -.2, 0));
        }
        if (ticks % 12 == 0) Vis.wall(p.serverLevel(), p.position().add(look.scale(1.4)), p.getYRot(), 2.4f, 2.2f, DARK, 14);
        if (ticks % 4 == 0) charge(s, charge(s) + 3);
    }

    @Override
    void unguard(ServerPlayer p, ItemStack s, Type t, int ticks) {
        if (t != Type.SHIELD || ticks < 10) return;
        float full = charge(s) / 100f, k = spend(p, s), dmg = CombatSystem.damage(s) * (.5f + full) * k;
        Vec3 look = Strike.flat(p.getLookAngle());
        List<LivingEntity> hit = front(p, 6 * k);
        for (LivingEntity e : hit) {
            e.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            Strike.hurt(p, e, dmg);
            Strike.push(e, look.scale(.55 + full * .4).add(0, .5 + full * .2, 0));
        }
        Vis.slash(p.serverLevel(), p.position().add(0, 1, 0), p.getYRot(), 0, 0, 5 * k, 150, bright, 9);
        Strike.sound(p, p.position(), SoundEvents.WIND_CHARGE_BURST.value(), .9f, .8f);
        if (hit.isEmpty()) return;
        Strike.feel(p, hit.getFirst().position(), 2, true);
        Strike.say(p, Strike.top(hit.getFirst()), "LIGHT AS A FEATHER", bright, 1.1f);
    }

    @Override
    void slam(ServerPlayer p, ItemStack s, Vec3 at, float r, int charge, float dmg) {
        for (LivingEntity e : Strike.around(p, at, r)) lift(p, e, .25 + charge * .004);
    }

    private void beat(ServerPlayer p, Helper h, Helper pony, int every) {
        if (h.tickCount % every != 0) return;
        boolean high = h.tickCount / every % 2 == 0;
        Vec3 at = h.position();
        Vis.ring(p.serverLevel(), at.add(0, high ? .2 : 1.4, 0), 7, high ? bright : DARK, 12);
        Strike.sound(p, at, SoundEvents.NOTE_BLOCK_BELL.value(), .8f, high ? 1.2f : .6f);
        for (LivingEntity e : Strike.around(p, at.add(0, 1, 0), 7)) {
            if (high) lift(p, e, .5);
            else {
                drop(p, e);
                Strike.hurt(p, e, h.power * 1.5f);
            }
        }
        if (pony == null) return;
        pony.every = high ? 12 : 26;
        pony.power = h.power * (high ? .8f : 2.2f);
    }

    @Override
    void totem(ServerPlayer p, ItemStack s, Helper h) {
        super.totem(p, s, h);
        h.passive = true;
        Helper pony = new Helper(p, h.position().add(1.2, 0, 0));
        pony.look("mob:worldkeepers:helper_pony");
        pony.power = h.power;
        pony.life = h.life;
        pony.toughness(h.getMaxHealth());
        Moves.appear(p, pony);
        h.onTick = x -> beat(p, x, pony, 30);
        h.onEnd = x -> pony.home();
    }

    @Override
    void summon(ServerPlayer p, ItemStack s, Helper h) {
        h.look("mob:worldkeepers:helper_pony");
        float base = h.power;
        h.onTick = x -> {
            boolean heavy = x.tickCount / 60 % 2 == 0;
            x.power = base * (heavy ? 2 : .8f);
            x.every = heavy ? 28 : 12;
        };
        h.onHit = (x, t) -> {
            if (x.every > 20) lift(p, t, .4);
        };
    }

    @Override
    void small(ServerPlayer p, Vec3 at, LivingEntity target, float dmg) {
        for (LivingEntity e : Strike.around(p, at, 1.8)) {
            Strike.hurt(p, e, dmg * .4f);
            lift(p, e, .5);
        }
    }
}
