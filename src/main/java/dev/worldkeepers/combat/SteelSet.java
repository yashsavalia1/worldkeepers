package dev.worldkeepers.combat;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

/** World 1. Level 3 of the weapon, the light, is made by the client: client/combat/Glow. */
final class SteelSet extends SetPower {
    @Override
    void held(Fighter f, ServerPlayer p, ItemStack s, int level) {
        if (level >= 2) f.boost(Attributes.ATTACK_SPEED, .12, Operation.ADD_MULTIPLIED_BASE);
    }

    private static boolean strong(SetFamily.Blow b) {
        return b.every(b.level() >= 4 ? 4 : 5);
    }

    @Override
    float hit(SetFamily.Blow b, float damage) {
        if (!strong(b)) return damage;
        return damage * 1.6f * (Sets.home(b.s()) ? through(b.p(), b.target()) : 1);
    }

    @Override
    void landed(SetFamily.Blow b, float damage) {
        if (!strong(b)) return;
        if (b.first()) {
            SetFamily.word(b, "WHAM!", 0xF2C48A);
            Strike.sound(b.p(), b.target().position(), SoundEvents.ANVIL_LAND, .3f, 1.5f);
        }
        if (b.level() >= 5) Strike.push(b.target(), Strike.flat(b.target().position().subtract(b.p().position())).scale(.9).add(0, .32, 0));
    }

    @Override
    void worn(Fighter f, ServerPlayer p, int level) {
        shorten(f, p, home(p, "firstmark") ? 0 : 2);
        if (level >= 2) f.boost(Attributes.MOVEMENT_SPEED, .08, Operation.ADD_MULTIPLIED_BASE);
        if (level >= 3) f.boost(Attributes.WATER_MOVEMENT_EFFICIENCY, 1, Operation.ADD_VALUE);
        if (level >= 4 && f.now % 40 == 0 && f.now - f.bag("steel hurt", () -> -999L) >= 200 && p.getHealth() < p.getMaxHealth()) p.heal(1);
        if (level >= 5 && f.still(10)) Effects.hold(f, 1);
    }

    @Override
    float guard(Fighter f, ServerPlayer p, DamageSource source, float amount, int level) {
        f.bag.put("steel hurt", f.now);
        return amount;
    }

    /** Whatever slows somebody down a lot lasts only a part of its time. share 0: not at all. */
    static void shorten(Fighter f, ServerPlayer p, int share) {
        var slow = p.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        int left = slow == null || slow.getAmplifier() < 2 ? 0 : slow.getDuration(), known = f.bag("held for", () -> 0);
        if (left > known) {
            p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            left = share == 0 ? 0 : left / share;
            if (left > 0) Strike.effect(p, MobEffects.MOVEMENT_SLOWDOWN, left, slow.getAmplifier());
        }
        f.bag.put("held for", left);
    }
}
