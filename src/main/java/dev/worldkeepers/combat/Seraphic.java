package dev.worldkeepers.combat;

import com.google.gson.JsonObject;
import dev.worldkeepers.core.Fx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Turn harm into light, if you are quick. Hits wait as gold hearts. */
final class Seraphic extends Family {
    private static final int GOLD = 0xFFD75E;

    /** A staff in the ground that takes the hits of everybody near. */
    private static final class Planted {
        final ServerLevel level;
        final Vec3 at;
        final float dmg;
        int hits;
        boolean over;

        Planted(ServerLevel level, Vec3 at, float dmg) {
            this.level = level;
            this.at = at;
            this.dmg = dmg;
        }
    }

    static final List<Planted> PLANTED = new ArrayList<>();

    Seraphic(JsonObject json) {
        super(json, "HALLELUJAH!", "DING!", "LIGHT!", "BLESS YOU!");
        String blade = "A third of every hit waits as a gold heart for eight seconds. A heavy swing that hits turns one of them into a slash of light. Miss the moment and they land.";
        does(Type.SWORD, blade);
        does(Type.GREATSWORD, blade);
        does(Type.SPEAR, blade);
        does(Type.BOW, "Gold hearts hang beside you as feathers. A full draw at somebody sends one of them after the arrow.");
        does(Type.STAFF, "The big spell plants light. It draws part of a hit off friends nearby, and after three it bursts and heals them.");
        does(Type.DAGGERS, "Dash, and the waiting hit stays behind as a gold figure. The next enemy to touch it takes the blow.");
        does(Type.HAMMER, "Blocked hits fill its head. The slam rings like a bell and ends everything waiting nearby.");
        does(Type.CATALYST, "Calls a chipped cherub that eats your gold hearts and grows for each.");
    }

    @Override
    public boolean thirds(Type type) {
        return type != Type.HAMMER;
    }

    @Override
    float hurt(ServerPlayer p, ItemStack s, Type t, DamageSource source, float amount) {
        Fighter f = Fighter.of(p);
        if (f.waiting.size() >= 3 || source.getEntity() == null) return amount;
        // Only a third waits: whatever uses up the gold, no weapon of the family takes away more than that.
        f.delay(amount / 3, source, 160);
        Strike.puff(p, p.position().add(0, 1.2, 0), Strike.dust(GOLD, 1.2f), 10, .3, 0);
        return amount * 2 / 3;
    }

    @Override
    void tick(Fighter f, ServerPlayer p, ItemStack s, Type t) {
        int n = f.waiting.size();
        if (t != Type.HAMMER) charge(s, n == 3 ? 100 : n * 34);
        if (n > 0 && f.now % 5 == 0) for (int i = 0; i < n; i++) {
            Vec3 at = p.position().add(Vec3.directionFromRotation(0, f.now * 6 + i * 120).scale(.8)).add(0, 1.3, 0);
            Strike.puff(p, at, Strike.dust(GOLD, .9f), 1, 0, 0);
        }
    }

    /** Uses up the oldest gold, at most this much. Nothing of it lands any more. */
    private int gold(ServerPlayer p, ItemStack s, int most) {
        Fighter f = Fighter.of(p);
        int n = Math.min(most, f.waiting.size());
        if (n == 0) return 0;
        f.waiting.subList(0, n).clear();
        spend(p, s);
        Strike.sound(p, p.position(), SoundEvents.NOTE_BLOCK_BELL.value(), 1, 1 + n * .2f);
        return n;
    }

    @Override
    boolean swing(ServerPlayer p, ItemStack s, Type t, int step, boolean heavy) {
        if (!heavy || t == Type.DAGGERS) return false;
        boolean full = Fighter.of(p).waiting.size() == 3;
        int n = Strike.cone(p, 5.6, 130).isEmpty() ? 0 : gold(p, s, 1);
        float dmg = CombatSystem.damage(s) * t.power * .9f;
        if (n > 0) Strike.going(p, p.position(), n, 4, (now, i) -> {
            Vec3 at = now.getEyePosition().add(0, -.3, 0);
            Vis.slash(now.serverLevel(), at, now.getYRot(), now.getXRot(), 30 + i * 60, 5, 170, GOLD, 9);
            List<LivingEntity> hit = Strike.cone(now, 5.6, 130);
            for (LivingEntity e : hit) Strike.spell(now, e, dmg);
            Strike.sound(now, at, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 1.3f + i * .15f);
            if (!hit.isEmpty()) Strike.feel(now, hit.getFirst().position(), 1, true);
            if (full) Strike.say(now, at.add(now.getLookAngle().scale(3)).add(0, 1, 0), "HALLELUJAH!", GOLD, 1.5f);
        });
        return false;
    }

    @Override
    void shot(ServerPlayer p, ItemStack s, Type t, Shot shot, boolean full) {
        if (!full) return;
        float dmg = shot.damage * .45f;
        LivingEntity target = Strike.aim(p, 40) instanceof EntityHitResult h && h.getEntity() instanceof LivingEntity e ? e : null;
        int n = target == null && Strike.nearest(p, p.position().add(p.getLookAngle().scale(8)), 10) == null ? 0 : gold(p, s, 1) * 2;
        if (n > 0) Strike.going(p, p.position(), n, 3, (now, i) -> {
            Shot b = new Shot(now, Shot.FEATHER, GOLD, .5f);
            b.setPos(now.getEyePosition().add(Vec3.directionFromRotation(0, now.getYRot() + (i % 2 == 0 ? 90 : -90)).scale(.9)).add(0, .3, 0));
            b.real = false;
            b.kind = DamageTypes.INDIRECT_MAGIC;
            b.damage = dmg;
            b.homing = target != null && target.isAlive() ? target : Strike.nearest(now, now.position().add(now.getLookAngle().scale(8)), 10);
            b.shoot(now.getLookAngle(), 1.5f);
            now.level().addFreshEntity(b);
            Strike.sound(now, now.position(), SoundEvents.AMETHYST_BLOCK_CHIME, .8f, 1.2f + i * .1f);
        });
    }

    @Override
    boolean cast(ServerPlayer p, ItemStack s, Vec3 at, float full, float dmg) {
        if (Fighter.of(p).bag.get("plant") instanceof Planted old) old.over = true;
        Planted plant = new Planted(p.serverLevel(), Strike.ground(p.serverLevel(), p.position().add(Strike.flat(p.getLookAngle()).scale(1.3)).add(0, 1, 0)), dmg);
        Fighter.of(p).bag.put("plant", plant);
        PLANTED.removeIf(x -> x.over);
        PLANTED.add(plant);
        plant.hits = gold(p, s, 2);
        Strike.sound(p, plant.at, SoundEvents.BELL_BLOCK, .8f, 1.4f);
        int times = 16;
        Strike.Going g = Strike.going(p, plant.at, times, 10, (now, i) -> {
            if (plant.over) return;
            Vis.pillar(now.serverLevel(), plant.at, .25f, 2.4f + plant.hits * .5f, GOLD, 12);
            if (i % 2 == 0) Vis.disc(now.serverLevel(), plant.at.add(0, .06, 0), 7, GOLD, 22);
            if (plant.hits >= 3 || i == times - 1) bloom(now, plant);
        });
        dev.worldkeepers.core.Sched.in(times * 10 + 5, () -> plant.over = g.over = true);
        return true;
    }

    private void bloom(ServerPlayer p, Planted plant) {
        plant.over = true;
        float k = .5f + plant.hits * .4f;
        for (ServerPlayer o : Strike.friends(p, plant.at, 8)) {
            o.heal(2 + plant.hits * 2);
            Strike.puff(p, o.position().add(0, 1, 0), ParticleTypes.HEART, 4, .4, 0);
        }
        Vis.pillar(p.serverLevel(), plant.at, 1.4f, 9, GOLD, 16);
        Moves.burst(p, this, plant.at.add(0, .5, 0), 4 + plant.hits, plant.dmg * k, List.of());
        Strike.sound(p, plant.at, SoundEvents.BELL_RESONATE, 1, 1.4f);
        Strike.say(p, plant.at.add(0, 2.4, 0), "BLESS YOU!", GOLD, 1.2f);
    }

    /** Asked for every hit on any player. True: a planted staff draws part of it. */
    static boolean draws(ServerPlayer p) {
        for (Planted x : PLANTED) {
            if (x.over || x.hits >= 3 || x.level != p.level() || x.at.distanceTo(p.position()) > 8) continue;
            x.hits++;
            Vis.beam(x.level, p.position().add(0, 1, 0), x.at.add(0, 2, 0), .2f, GOLD, 10);
            Fx.sound(x.level, x.at, SoundEvents.NOTE_BLOCK_BELL.value(), 1, .8f + x.hits * .25f);
            return true;
        }
        return false;
    }

    @Override
    void dashed(ServerPlayer p, ItemStack s, Type t, Vec3 from, Vec3 to, List<LivingEntity> through) {
        Fighter f = Fighter.of(p);
        if (f.waiting.isEmpty()) return;
        float dmg = f.waiting.removeFirst().amount() * 4.5f + CombatSystem.damage(s) * 1.6f;
        spend(p, s);
        Helper h = Somnium.ghost(p, from, 0xD0000000 | GOLD, 160);
        h.onTick = x -> {
            LivingEntity e = Strike.nearest(p, x.position().add(0, 1, 0), 1.7);
            if (e == null) return;
            Strike.spell(p, e, dmg);
            Strike.push(e, Strike.flat(e.position().subtract(x.position())).scale(.7).add(0, .35, 0));
            Moves.burst(p, this, x.position().add(0, 1, 0), 2.4f, dmg * .3f, List.of(e));
            Strike.say(p, Strike.top(e), "THAT WAS YOURS", GOLD, 1.2f);
            x.home();
        };
    }

    @Override
    void slam(ServerPlayer p, ItemStack s, Vec3 at, float r, int charge, float dmg) {
        if (charge < 33) return;
        int n = 0;
        for (ServerPlayer o : Strike.friends(p, at, 10)) {
            n += Fighter.of(o).waiting.size();
            Fighter.of(o).waiting.clear();
        }
        float more = dmg * .25f * (1 + n);
        Strike.sound(p, at, SoundEvents.BELL_BLOCK, 1.5f, .7f);
        Strike.sound(p, at, SoundEvents.BELL_RESONATE, 1, .9f);
        Strike.going(p, at, 3, 5, (now, i) -> Vis.ring(now.serverLevel(), at.add(0, .3 + i * .5, 0), r + 2 + i, GOLD, 14));
        for (LivingEntity e : Strike.around(p, at, r + 2.5)) {
            Strike.spell(p, e, more);
            Strike.stun(e, 16);
        }
        Strike.say(p, at.add(0, 2.6, 0), "DONG!", GOLD, 1.8f);
    }

    @Override
    void summon(ServerPlayer p, ItemStack s, Helper h) {
        super.summon(p, s, h);
        h.look("mob:worldkeepers:helper_cherub");
        h.tint(0xFFFFFFFF);
        h.shotColor = GOLD;
        h.size(.7f);
        float base = h.power;
        h.onTick = x -> {
            Fighter f = Fighter.of(p);
            if (x.tickCount % 24 != 0 || f.waiting.isEmpty() || x.level >= 5) return;
            f.waiting.removeFirst();
            x.level++;
            x.power = base * (1 + x.level * .3f);
            x.shots = 1 + x.level / 3;
            x.size(.7f + x.level * .12f);
            Strike.sound(p, x.position(), SoundEvents.GENERIC_EAT, 1, 1.5f);
            Strike.say(p, Strike.top(x), x.level == 5 ? "WHOLE!" : "NOM", GOLD, .9f);
        };
    }

    @Override
    void small(ServerPlayer p, Vec3 at, LivingEntity target, float dmg) {
        for (LivingEntity e : Strike.around(p, at, 1.8)) Strike.spell(p, e, dmg * .5f);
        Strike.friends(p, p.position(), 6).forEach(o -> o.heal(.5f));
        Vis.pillar(p.serverLevel(), at, .35f, 3, GOLD, 7);
    }
}
