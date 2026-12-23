package dev.worldkeepers.combat;

import com.google.gson.JsonObject;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.mob.WkMob;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Do it again, or undo it. */
final class Paradox extends Family {
    private static final class Slow {
        final Map<LivingEntity, Float> owed = new LinkedHashMap<>();
        float dmg, r;
        Strike.Going going;
    }

    Paradox(JsonObject json) {
        super(json, "AGAIN!", "TICK!", "ENCORE!", "DÉJÀ VU!");
        does(Type.SWORD, "A parry sets the attacker back by one move. It does the same thing again, and now you know when.");
        does(Type.GREATSWORD, "The heavy swing lands a second time, a moment later.");
        does(Type.BOW, "Arrows stay where they land. Pluck the string to call them home, through whoever is in the way.");
        for (Type t : new Type[]{Type.SCYTHE, Type.GAUNTLETS, Type.FLAIL}) does(t, "The heavy swing lands a second time, a moment later.");
        does(Type.CANNON, "Shells stay where they land. Right click with all four loaded calls them home, through whoever is in the way.");
        does(Type.STAFF, "The big spell draws a ring where enemies run at half speed. Cast again and every hit in it lands once more, all at once.");
        does(Type.DAGGERS, "Right click returns you to where you stood three seconds ago. Everyone still faces the wrong way.");
        does(Type.HAMMER, "Blocked blows are put off for five seconds. Slam in time and the ground takes them. Miss, and you do.");
        does(Type.CATALYST, "Calls you, from ten seconds ago.");
    }

    // ---- sword

    @Override
    void tick(Fighter f, ServerPlayer p, ItemStack s, Type t) {
        if (t != Type.SWORD || f.now % 5 != 0) return;
        Map<LivingEntity, Deque<Vec3>> tracks = f.bag("tracks", WeakHashMap::new);
        for (LivingEntity e : Strike.around(p, p.position(), 9)) {
            Deque<Vec3> way = tracks.computeIfAbsent(e, k -> new ArrayDeque<>());
            way.addLast(e.position());
            if (way.size() > 7) way.removeFirst();
        }
    }

    @Override
    void parried(ServerPlayer p, ItemStack s, Type t, DamageSource source, float amount) {
        if (!(source.getEntity() instanceof LivingEntity e) || !Strike.foe(p, e)) return;
        Fighter f = Fighter.of(p);
        Deque<Vec3> way = f.<Map<LivingEntity, Deque<Vec3>>>bag("tracks", WeakHashMap::new).get(e);
        Vec3 was = e.position(), back = way == null || way.isEmpty() ? was : way.getFirst();
        if (e instanceof WkMob w) Strike.later(p, 16, now -> {
            if (w.isAlive()) w.again();
        });
        else Strike.stun(e, 14);
        if (e.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE) < 1 && e.level().noCollision(e, e.getBoundingBox().move(back.subtract(was)))) {
            Vis.beam(p.serverLevel(), was.add(0, 1, 0), back.add(0, 1, 0), .4f, bright, 10);
            e.teleportTo(back.x, back.y, back.z);
        }
        Strike.puff(p, e.getBoundingBox().getCenter(), ParticleTypes.REVERSE_PORTAL, 20, .3, .1);
        Strike.sound(p, e.position(), SoundEvents.ENDERMAN_TELEPORT, .6f, .6f);
        // It comes with the same move again. Whoever parries that as well hits for more.
        boolean twice = e == f.bag.put("again", e);
        if (twice) f.riposteUntil = f.now + 80;
        CombatSystem.strike(p, e, CombatSystem.damage(s) * (twice ? 1.4f : .5f));
        Strike.say(p, Strike.top(e), twice ? "TOLD YOU" : "AGAIN!", bright, 1.2f);
    }

    @Override
    boolean swing(ServerPlayer p, ItemStack s, Type t, int step, boolean heavy) {
        if (heavy && t != Type.DAGGERS && t != Type.SWORD) {
            float dmg = CombatSystem.damage(s) * t.power * 1.1f, yaw = p.getYRot(), pitch = p.getXRot();
            Vec3 at = p.getEyePosition().add(0, -.35, 0);
            Strike.later(p, 14, now -> {
                Vis.slash(now.serverLevel(), at, yaw, pitch, 84, 4.4f, 180, bright, 8);
                for (LivingEntity e : Strike.around(now, at.add(Vec3.directionFromRotation(0, yaw).scale(2.2)), 2.6)) Strike.hurt(now, e, dmg);
                Strike.sound(now, at, SoundEvents.PLAYER_ATTACK_SWEEP, 1, .5f);
            });
        }
        return false;
    }

    // ---- bow

    @Override
    void shot(ServerPlayer p, ItemStack s, Type t, Shot shot, boolean full) {
        List<Shot> out = Fighter.of(p).bag("arrows", ArrayList::new);
        out.removeIf(Shot::isRemoved);
        if (t == Type.FLAIL) return;
        if (out.size() >= 8) out.removeFirst().discard();
        shot.stay = 400;
        out.add(shot);
    }

    @Override
    void tap(ServerPlayer p, ItemStack s) {
        List<Shot> out = Fighter.of(p).bag("arrows", ArrayList::new);
        out.removeIf(Shot::isRemoved);
        if (out.isEmpty()) return;
        for (Shot a : out) {
            Shot b = new Shot(p, a.look(), bright, a.size());
            b.setPos(a.position());
            b.kind = DamageTypes.ARROW;
            b.damage = a.damage * 1.1f;
            b.weapon = s.copy();
            b.ghost = true;
            b.pierce = 99;
            b.life = 60;
            b.onTick = x -> {
                Vec3 d = p.getEyePosition().add(0, -.4, 0).subtract(x.position());
                if (d.length() < 1.6) {
                    Strike.sound(p, p.position(), SoundEvents.ITEM_PICKUP, .4f, 1.4f);
                    x.discard();
                } else x.fly(d.normalize().scale(1.7));
            };
            b.shoot(p.getEyePosition().subtract(a.position()), 1.7f);
            p.level().addFreshEntity(b);
            Vis.ring(p.serverLevel(), a.position(), .7f, bright, 6);
            a.discard();
        }
        if (out.size() > 1) spend(p, s);
        out.clear();
        Strike.sound(p, p.position(), SoundEvents.TRIDENT_RETURN, 1, 1.4f);
        Strike.say(p, p.getEyePosition().add(p.getLookAngle().scale(2)), "COME BACK!", bright, 1);
    }

    // ---- staff

    @Override
    boolean cast(ServerPlayer p, ItemStack s, Vec3 at, float full, float dmg) {
        Fighter f = Fighter.of(p);
        if (f.bag.remove("slow") instanceof Slow old && !old.going.over) {
            collapse(p, old);
            return true;
        }
        Slow slow = new Slow();
        slow.dmg = dmg;
        slow.r = 3.4f + full * 1.6f;
        f.bag.put("slow", slow);
        Vis.disc(p.serverLevel(), at.add(0, .06, 0), slow.r, bright, 160);
        Strike.sound(p, at, SoundEvents.BEACON_DEACTIVATE, .8f, 1.2f);
        Strike.say(p, at.add(0, 2, 0), "SLOWLY NOW", bright, 1);
        Set<Projectile> seen = Collections.newSetFromMap(new WeakHashMap<>());
        slow.going = Strike.going(p, at, 40, 4, (now, i) -> {
            ServerLevel level = now.serverLevel();
            for (LivingEntity e : Strike.around(now, at.add(0, 1, 0), slow.r)) {
                Strike.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 8, 2);
                slow.owed.putIfAbsent(e, 0f);
            }
            for (Projectile x : level.getEntitiesOfClass(Projectile.class, AABB.ofSize(at, slow.r * 2, 6, slow.r * 2), x -> !(x.getOwner() instanceof Player))) if (seen.add(x)) Fx.launch(x, x.getDeltaMovement().scale(.35));
            if (i % 5 == 0) Strike.sound(now, at, SoundEvents.NOTE_BLOCK_HAT.value(), .6f, i % 10 == 0 ? .8f : 1);
            if (i == 39 && Fighter.of(now).bag.remove("slow", slow)) collapse(now, slow);
        });
        return true;
    }

    private void collapse(ServerPlayer p, Slow slow) {
        slow.going.over = true;
        Vec3 at = slow.going.at;
        Vis.orb(p.serverLevel(), at.add(0, 1, 0), slow.r * .8f, bright, 7);
        Vis.ring(p.serverLevel(), at.add(0, .1, 0), slow.r, bright, 9);
        boolean any = false;
        for (var e : slow.owed.entrySet()) {
            if (!e.getKey().isAlive() || e.getKey().level() != p.level()) continue;
            Strike.spell(p, e.getKey(), e.getValue() * .8f + slow.dmg * .5f);
            any = true;
        }
        Strike.sound(p, at, SoundEvents.GENERIC_EXPLODE.value(), .6f, 1.7f);
        Fx.shake(p.serverLevel(), at, 12, .7f, 7);
        if (any) Strike.say(p, at.add(0, 2, 0), "ALL AT ONCE!", bright, 1.5f);
    }

    @Override
    void landed(ServerPlayer p, ItemStack s, Type t, LivingEntity target, float damage, boolean heavy) {
        if (Fighter.of(p).bag.get("slow") instanceof Slow slow && slow.owed.containsKey(target)) slow.owed.merge(target, damage, Float::sum);
    }

    // ---- daggers

    @Override
    boolean dash(ServerPlayer p, ItemStack s) {
        Fighter f = Fighter.of(p);
        List<Fighter.Moment> past = List.copyOf(f.past);
        if (past.size() < 20) return false;
        Fighter.Moment m = past.get(Math.max(0, past.size() - 60));
        if (m.pos().distanceTo(p.position()) < 1.5 || !p.level().noCollision(p, p.getBoundingBox().move(m.pos().subtract(p.position())))) return false;
        Vec3 from = p.position();
        Somnium.ghost(p, from, 0x90000000 | bright, 24).setYRot(p.getYRot());
        for (int i = past.size() - 1; i > past.size() - 60 && i > 4; i -= 4) Vis.beam(p.serverLevel(), past.get(i).pos().add(0, 1, 0), past.get(i - 4).pos().add(0, 1, 0), .16f, bright, 14);
        p.teleportTo(p.serverLevel(), m.pos().x, m.pos().y, m.pos().z, p.getYRot(), p.getXRot());
        p.resetFallDistance();
        f.behindUntil = f.now + 60;
        f.dashUntil = f.now + 6;
        Strike.sound(p, m.pos(), SoundEvents.ENDERMAN_TELEPORT, .7f, 1.5f);
        Strike.say(p, Strike.top(p), "THREE SECONDS AGO", bright, .9f);
        return true;
    }

    // ---- hammer

    @Override
    void blocked(ServerPlayer p, ItemStack s, Type t, DamageSource source, float stopped) {
        if (t != Type.HAMMER) return;
        Fighter.of(p).delay(stopped * .7f, source, 100);
        Strike.say(p, Strike.top(p), "LATER", bright, .9f);
    }

    @Override
    void slam(ServerPlayer p, ItemStack s, Vec3 at, float r, int charge, float dmg) {
        Fighter f = Fighter.of(p);
        if (f.waiting.isEmpty()) return;
        float sum = (float) f.waiting.stream().mapToDouble(Fighter.Waiting::amount).sum();
        f.waiting.clear();
        for (LivingEntity e : Strike.around(p, at, r + 1)) Strike.hurt(p, e, sum * 1.5f + dmg * .3f);
        Vis.ring(p.serverLevel(), at.add(0, .3, 0), r + 2, 0xFFFFFF, 14);
        Strike.say(p, at.add(0, 2.6, 0), "NOT ME!", bright, 1.4f);
    }

    // ---- catalyst

    @Override
    void summon(ServerPlayer p, ItemStack s, Helper h) {
        Fighter f = Fighter.of(p);
        List<Fighter.Moment> past = List.copyOf(f.past);
        Fighter.Moment first = past.isEmpty() ? new Fighter.Moment(p.position(), p.getYRot(), 0, false) : past.getFirst();
        h.look("player:" + p.getUUID());
        h.tint(0xC0000000 | bright);
        h.size(1.35f);
        h.passive = true;
        h.life = 210;
        h.power *= 2;
        h.moveTo(first.pos().x, first.pos().y, first.pos().z, first.yaw(), 0);
        int[] at = {0};
        h.onTick = x -> {
            int i = at[0]++;
            if (i < past.size()) {
                Fighter.Moment m = past.get(i);
                x.setPos(m.pos());
                x.setYRot(m.yaw());
                x.yHeadRot = x.yBodyRot = m.yaw();
            }
            boolean struck = i < past.size() && past.get(i).struck();
            if (!struck && i % 22 != 0) return;
            LivingEntity e = Strike.nearest(p, x.position().add(0, 1, 0), struck ? 4.5 : 3);
            if (e == null) return;
            x.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            Vis.slash(p.serverLevel(), x.getEyePosition().add(0, -.3, 0), x.getYRot(), 0, 20, 2.8f, 140, bright, 6);
            x.strike(p, e, struck ? 1 : .6f);
        };
        h.onEnd = x -> {
            if (CombatSystem.has(p, "museum:house_uniform")) f.freeSkill = true;
        };
    }

    @Override
    void small(ServerPlayer p, Vec3 at, LivingEntity target, float dmg) {
        if (target == null) target = Strike.nearest(p, at, 2);
        if (target == null) return;
        LivingEntity t = target;
        Strike.effect(t, MobEffects.MOVEMENT_SLOWDOWN, 40, 1);
        Strike.going(p, at, 2, 9, (now, i) -> {
            if (!t.isAlive()) return;
            Strike.hurt(now, t, dmg * .4f);
            Vis.ring(now.serverLevel(), t.position().add(0, .8, 0), 1, bright, 6);
        });
    }
}
