package dev.worldkeepers.combat;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Gather heat, let it out. */
final class Solheart extends Family {
    private static final int HOT = 0xFF8A2A, WHITE = 0xFFE2A0;

    Solheart(JsonObject json) {
        super(json, "FWOOM!", "SIZZLE!", "KRAKOOM!", "HOT!");
        does(Type.SWORD, "Hits in a row heat the blade. When it glows, the next swing erupts all around. Pausing cools it.");
        does(Type.GREATSWORD, "Three heavy hits heat it through. The next swing opens a line of fire in the ground.");
        does(Type.BOW, "A full draw leaves a burning trail and explodes where it lands.");
        does(Type.STAFF, "The big spell draws in every flame nearby and makes a small sun of them. Bolts leave flames behind.");
        does(Type.DAGGERS, "Dash through enemies. A moment later they catch fire, all at once.");
        does(Type.HAMMER, "Blocked hits heat its head. The slam lets it out like a volcano.");
        does(Type.CATALYST, "Calls a phoenix. Every hit heats it, and when it glows it dives.");
        does(Type.SHIELD, "Blocked hits heat it. Let go of the guard and it bursts forward.");
        does(Type.CANNON, "A hot shell leaves a burning trail and explodes twice as wide.");
        does(Type.SPEAR, "Hits in a row heat the tip. When it glows, the next thrust erupts.");
    }

    @Override
    void tick(Fighter f, ServerPlayer p, ItemStack s, Type t) {
        cool(f, s, 45, 10);
        if (charge(s) >= 100 && f.now % 4 == 0) Strike.puff(p, p.position().add(0, 1.1, 0).add(Vec3.directionFromRotation(0, p.getYRot() + 40).scale(.5)), ParticleTypes.FLAME, 2, .15, .01);
    }

    private void heat(ServerPlayer p, ItemStack s, int by) {
        int old = charge(s);
        charge(s, old + by);
        if (old < 100 && charge(s) >= 100) Strike.sound(p, p.position(), SoundEvents.FIRECHARGE_USE, .7f, 1.3f);
    }

    @Override
    boolean swing(ServerPlayer p, ItemStack s, Type t, int step, boolean heavy) {
        if (charge(s) < 100) return false;
        float k = spend(p, s), dmg = CombatSystem.damage(s) * t.power * 1.9f * k;
        ServerLevel level = p.serverLevel();
        Vec3 look = Strike.flat(p.getLookAngle()), start = p.position();
        if (t == Type.GREATSWORD) {
            Strike.going(p, p.position(), 9, 2, (now, i) -> {
                Vec3 at = Strike.ground(level, start.add(look.scale(2 + i * 1.3)).add(0, 1, 0));
                erupt(now, at, 2.1f * k, dmg * .4f);
            });
        }
        Vis.slash(level, p.position().add(0, .9, 0), p.getYRot(), 0, 0, 4.8f * k, 360, HOT, 10);
        Vis.slash(level, p.position().add(0, 1.3, 0), p.getYRot(), 0, 180, 3.6f * k, 360, WHITE, 8);
        Vis.ring(level, p.position().add(0, .1, 0), 5.4f * k, HOT, 12);
        for (int i = 0; i < 10; i++) {
            Vec3 at = p.position().add(Vec3.directionFromRotation(0, i * 36).scale(3.4 * k));
            Strike.puff(p, at.add(0, .5, 0), ParticleTypes.FLAME, 6, .25, .06);
            if (i % 2 == 0) Strike.puff(p, at.add(0, .3, 0), ParticleTypes.LAVA, 2, .2, 0);
        }
        List<LivingEntity> hit = Strike.around(p, p.position().add(0, 1, 0), 4.8 * k);
        for (LivingEntity e : hit) {
            if (!Strike.hurt(p, e, dmg)) continue;
            e.igniteForSeconds(4);
            Strike.push(e, Strike.flat(e.position().subtract(p.position())).scale(.55).add(0, .35, 0));
        }
        Strike.sound(p, p.position(), SoundEvents.GENERIC_EXPLODE.value(), .8f, 1.2f);
        Strike.sound(p, p.position(), SoundEvents.FIRECHARGE_USE, 1, .7f);
        Strike.feel(p, p.position(), 3, true);
        Strike.say(p, p.position().add(look.scale(2)).add(0, 2, 0), "FWOOM!", HOT, 1.7f);
        return true;
    }

    @Override
    void landed(ServerPlayer p, ItemStack s, Type t, LivingEntity target, float damage, boolean heavy) {
        if (t.blade() && t != Type.DAGGERS && t != Type.SHIELD) heat(p, s, t == Type.GREATSWORD ? 34 : 20);
        if (t == Type.CATALYST) heat(p, s, 8);
        Strike.puff(p, target.getBoundingBox().getCenter(), ParticleTypes.FLAME, 3 + charge(s) / 20, .25, .02);
    }

    /** A flame on the ground: burns foes, and feeds the staff. */
    private void flame(ServerPlayer p, Vec3 at, float dmg) {
        Vec3 ground = Strike.ground(p.serverLevel(), at);
        if (ground.distanceTo(at) > 4) return;
        List<Strike.Going> flames = Fighter.of(p).bag("flames", ArrayList::new);
        flames.removeIf(g -> g.over);
        if (flames.size() > 40) flames.removeFirst().over = true;
        Vis.disc(p.serverLevel(), ground.add(0, .05, 0), .7f, HOT, 80);
        flames.add(Strike.going(p, ground, 8, 10, (now, i) -> {
            Strike.puff(now, ground.add(0, .15, 0), ParticleTypes.FLAME, 4, .3, .01);
            for (LivingEntity e : Strike.around(now, ground.add(0, .5, 0), 1)) if (Strike.spell(now, e, dmg)) e.igniteForSeconds(2);
        }));
    }

    @Override
    void shot(ServerPlayer p, ItemStack s, Type t, Shot shot, boolean full) {
        float dmg = shot.damage;
        if (!full) return;
        shot.color(HOT);
        shot.onTick = b -> {
            Strike.puff(p, b.position(), ParticleTypes.FLAME, 2, .05, .01);
            if (b.tickCount % 2 == 1 && b.tickCount > 1) flame(p, b.position(), dmg * .12f);
        };
        shot.onEnd = (b, at) -> {
            ServerPlayer now = b.owner();
            if (now == null) return;
            Moves.burst(now, this, at, 3.2f, dmg * .7f, List.of());
            Strike.puff(now, at, ParticleTypes.LAVA, 8, .4, 0);
            Strike.say(now, at.add(0, 1, 0), "BOOM!", HOT, 1.2f);
        };
    }

    @Override
    void bolt(ServerPlayer p, ItemStack s, Shot shot) {
        float dmg = shot.damage * .25f;
        if (((Weapon) s.getItem()).type == Type.STAFF) shot.onEnd = (b, at) -> {
            if (b.owner() != null) flame(b.owner(), at, dmg);
        };
    }

    @Override
    boolean cast(ServerPlayer p, ItemStack s, Vec3 at, float full, float dmg) {
        ServerLevel level = p.serverLevel();
        Vec3 sun = at.add(0, 2.2, 0);
        List<Strike.Going> flames = Fighter.of(p).bag("flames", ArrayList::new);
        int got = 0;
        for (Strike.Going g : flames) if (!g.over && g.at.distanceTo(at) < 14) {
            g.over = true;
            got += 12;
            Vis.beam(level, g.at, sun, .12f, HOT, 10);
        }
        for (LivingEntity e : Strike.around(p, at, 10)) if (e.isOnFire()) {
            e.clearFire();
            got += 10;
            Vis.beam(level, e.getEyePosition(), sun, .12f, HOT, 10);
        }
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(at).offset(-6, -2, -6), BlockPos.containing(at).offset(6, 3, 6))) {
            if (got >= 100 || !level.getBlockState(pos).is(Blocks.FIRE)) continue;
            Vis.beam(level, Vec3.atCenterOf(pos), sun, .12f, HOT, 10);
            level.removeBlock(pos.immutable(), false);
            got += 10;
        }
        heat(p, s, got + (int) (25 * full));
        float heat = charge(s) / 100f, k = spend(p, s), r = (1.6f + heat * 2.6f) * k;
        Vis.orb(level, sun, .5f + heat * 1.1f * k, WHITE, 44);
        Vis.disc(level, at.add(0, .06, 0), r, HOT, 44);
        Strike.sound(p, sun, SoundEvents.BEACON_ACTIVATE, .8f, 1.5f);
        Strike.going(p, at, 5, 8, (now, i) -> {
            Strike.puff(now, sun, ParticleTypes.FLAME, 14, .5, .05);
            for (LivingEntity e : Strike.around(now, at.add(0, 1, 0), r)) if (Strike.spell(now, e, dmg * (.12f + heat * .2f) * k)) e.igniteForSeconds(3);
            if (i < 4) return;
            Moves.burst(now, this, at.add(0, 1, 0), r + 1, dmg * (.6f + heat) * k, List.of());
            Strike.say(now, sun, heat > .6 ? "HIGH NOON!" : "FWOOM!", HOT, 1 + heat);
        });
        return true;
    }

    @Override
    void dashed(ServerPlayer p, ItemStack s, Type t, Vec3 from, Vec3 to, List<LivingEntity> through) {
        float dmg = CombatSystem.damage(s) * 1.1f;
        for (LivingEntity e : through) Vis.orb(p.serverLevel(), Strike.top(e), .15f, HOT, 24);
        if (!through.isEmpty()) Strike.later(p, 24, now -> {
            for (LivingEntity e : through) {
                if (!e.isAlive() || !Strike.hurt(now, e, dmg)) continue;
                e.igniteForSeconds(4);
                Vis.pillar(now.serverLevel(), e.position(), .7f, 3, HOT, 10);
                Strike.puff(now, e.getBoundingBox().getCenter(), ParticleTypes.FLAME, 16, .3, .08);
                Strike.say(now, Strike.top(e), "FWIP!", HOT, 1);
            }
            Strike.sound(now, to, SoundEvents.FIRECHARGE_USE, 1, 1.2f);
            Strike.feel(now, through.getFirst().position(), 1, true);
        });
    }

    private void erupt(ServerPlayer p, Vec3 at, float r, float dmg) {
        Vis.pillar(p.serverLevel(), at, .8f, 3.4f, HOT, 9);
        Strike.puff(p, at.add(0, .4, 0), ParticleTypes.LAVA, 5, .3, 0);
        Strike.puff(p, at.add(0, .8, 0), ParticleTypes.FLAME, 8, .3, .06);
        Strike.sound(p, at, SoundEvents.FIRECHARGE_USE, .7f, .8f);
        for (LivingEntity e : Strike.around(p, at.add(0, .5, 0), r)) {
            if (!Strike.hurt(p, e, dmg)) continue;
            e.igniteForSeconds(3);
            Strike.push(e, new Vec3(0, .45, 0));
        }
    }

    @Override
    void slam(ServerPlayer p, ItemStack s, Vec3 at, float r, int charge, float dmg) {
        if (charge < 33) return;
        int n = 3 + charge / 20;
        Strike.going(p, at, 3, 4, (now, i) -> {
            for (int j = 0; j < n; j++) {
                Vec3 to = Strike.ground(now.serverLevel(), at.add(Vec3.directionFromRotation(0, j * 360f / n + i * 25).scale(1.6 + i * 1.5)).add(0, 1, 0));
                erupt(now, to, 1.1f, dmg * .22f);
            }
        });
    }

    @Override
    void unguard(ServerPlayer p, ItemStack s, Type t, int ticks) {
        if (t != Type.SHIELD || charge(s) < 33) return;
        float power = CombatSystem.damage(s) * (.6f + charge(s) * .012f) * spend(p, s);
        Vec3 look = Strike.flat(p.getLookAngle());
        for (int i = 1; i <= 3; i++) erupt(p, Strike.ground(p.serverLevel(), p.position().add(look.scale(i * 1.7)).add(0, 1, 0)), 1.8f, power * .5f);
    }

    @Override
    void summon(ServerPlayer p, ItemStack s, Helper h) {
        super.summon(p, s, h);
        h.look("mob:worldkeepers:helper_phoenix");
        h.tint(0xFFFFFFFF);
        h.shotColor = HOT;
        h.every = 18;
        float base = h.power;
        h.onHit = (x, t) -> {
            t.igniteForSeconds(2);
            if (p.getMainHandItem().getItem() == s.getItem()) heat(p, p.getMainHandItem(), 7);
        };
        h.onTick = x -> {
            ItemStack held = p.getMainHandItem();
            int heat = held.getItem() == s.getItem() ? charge(held) : 0;
            x.power = base * (1 + heat / 100f);
            if (x.tickCount % 10 == 0) x.size(.75f + heat / 180f);
            if (x.tickCount % 3 == 0) Strike.puff(p, x.position().add(0, .4, 0), ParticleTypes.FLAME, 1 + heat / 30, .2, .01);
            LivingEntity t = x.getTarget();
            if (heat < 100 || t == null || !t.isAlive()) return;
            float k = spend(p, held);
            Vis.beam(p.serverLevel(), x.position(), t.position(), .5f, HOT, 8);
            x.teleportTo(t.getX(), t.getY() + .4, t.getZ());
            Moves.burst(p, this, t.position().add(0, .6, 0), 3.6f * k, base * 6 * k, List.of());
            Strike.say(p, Strike.top(t), "RISE!", HOT, 1.4f);
        };
    }

    @Override
    void small(ServerPlayer p, Vec3 at, LivingEntity target, float dmg) {
        Vis.pillar(p.serverLevel(), at, .5f, 2, HOT, 7);
        for (LivingEntity e : Strike.around(p, at, 1.8)) if (Strike.spell(p, e, dmg * .7f)) e.igniteForSeconds(3);
    }
}
