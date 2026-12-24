package dev.worldkeepers.combat;

import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.skills.SkillSystem;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** What happens to a hit before it reaches a player: dash, guard, parry, set and accessory effects, family. Armour comes after. */
public final class Defence {
    private Defence() {}

    /** Returns what is left. 0 means the hit never happened. */
    public static float before(ServerPlayer p, DamageSource source, float amount) {
        if (amount <= 0 || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || p.getAbilities().invulnerable || p.isInvulnerableTo(source)) return amount;
        // Vanilla ignores these anyway, so nothing may react to them.
        if (p.invulnerableTime > 10 && !source.is(DamageTypeTags.BYPASSES_COOLDOWN)) return amount;
        Fighter f = Fighter.of(p);
        if (f.landing) return amount;
        boolean attack = source.getEntity() instanceof LivingEntity by && by != p;
        if (attack) {
            f.fight();
            if (f.now < f.dashUntil) {
                Fx.popup(p.serverLevel(), Strike.top(p), "WHOOSH", 0xE8E4DA, .7f);
                SetPower.dodged(p, (LivingEntity) source.getEntity());
                return 0;
            }
            // The skills stop this hit right after us, so nothing here may answer to it.
            if (f.now < f.rollUntil) {
                SetPower.dodged(p, (LivingEntity) source.getEntity());
                return amount;
            }
            if (Sets.weak((LivingEntity) source.getEntity())) amount *= .6f;
            amount = guard(p, f, source, amount);
            if (amount <= 0) return 0;
        }
        amount = worn(p, f, source, amount, attack);
        if (amount <= 0) return 0;
        ItemStack held = p.getMainHandItem();
        return held.getItem() instanceof Weapon w ? w.family.hurt(p, held, w.type, source, amount) : amount;
    }

    /** All that is worn or eaten. Of a hit of somebody very big it takes away half at most, or a few of these things together stop everything. */
    private static float worn(ServerPlayer p, Fighter f, DamageSource source, float amount, boolean attack) {
        float least = attack && Blows.huge((LivingEntity) source.getEntity(), p) ? amount / 2 : 0;
        int waiting = f.waiting.size();
        f.saved = false;
        for (Hooks.Effect e : f.worn()) if (amount > 0) amount = e.hurt(p, source, amount);
        if (f.saved) return amount;
        // What only comes later has not been taken away.
        for (int i = waiting; i < f.waiting.size(); i++) least -= f.waiting.get(i).amount();
        return Math.max(amount, least);
    }

    private static float guard(ServerPlayer p, Fighter f, DamageSource source, float amount) {
        ItemStack s = p.getUseItem();
        if (!p.isUsingItem() || !(s.getItem() instanceof Weapon w) || w.type.guard <= 0) return amount;
        Vec3 from = source.getSourcePosition();
        if (from == null || Strike.flat(p.getLookAngle()).dot(Strike.flat(from.subtract(p.position()))) < .15) return amount;
        int window = 6;
        for (var l : CombatSystem.LISTENERS) window = l.parryWindow(p, window);
        Entity by = source.getEntity();
        Vec3 at = p.getEyePosition().add(Strike.flat(p.getLookAngle()).scale(.7));
        if (p.getTicksUsingItem() <= window) {
            f.riposteUntil = f.now + 40;
            if (by instanceof LivingEntity e && by.distanceTo(p) < 8) {
                Strike.stun(e, 24);
                Strike.push(e, Strike.flat(e.position().subtract(p.position())).scale(.45).add(0, .12, 0));
            }
            if (source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.Projectile shot) shot.discard();
            Strike.puff(p, at, ParticleTypes.CRIT, 14, .2, .4);
            Vis.ring(p.serverLevel(), at, 1.4f, 0xFFFFFF, 5);
            Strike.sound(p, at, SoundEvents.ANVIL_LAND, .35f, 1.9f);
            Strike.sound(p, at, SoundEvents.PLAYER_ATTACK_CRIT, 1, 1.4f);
            Strike.say(p, at.add(0, .5, 0), "CLANG!", 0xFFFFFF, 1.1f);
            Fx.send(p, new CombatNet.Stop(110));
            Fx.shake(p.serverLevel(), at, 4, .5f, 5);
            w.family.parried(p, s, w.type, source, amount);
            SkillSystem.parried(p, source, amount);
            float got = amount;
            CombatSystem.LISTENERS.forEach(l -> l.parried(p, source, got));
            return 0;
        }
        float stopped = amount * w.type.guard;
        Strike.sound(p, at, w.type == Type.SWORD ? SoundEvents.CHAIN_HIT : SoundEvents.SHIELD_BLOCK, 1, .9f + p.getRandom().nextFloat() * .2f);
        Strike.puff(p, at, ParticleTypes.CRIT, 6, .2, .2);
        Fx.shake(p.serverLevel(), at, 3, .35f, 4);
        if (w.type == Type.HAMMER || w.type == Type.SHIELD) w.family.charge(s, w.family.charge(s) + 34);
        SkillSystem.blocked(p, source, stopped);
        CombatSystem.LISTENERS.forEach(l -> l.blocked(p, source, stopped));
        return amount - stopped;
    }
}
