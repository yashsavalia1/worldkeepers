package dev.worldkeepers.combat;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

/** World 2. Everybody's clock ticks at the same moment, once a second. */
final class ClockSet extends SetPower {
    private static final int GOLD = 0xF6DFA0;

    /** A little early or late still counts: the sound needs its time to the ear, the click its time back. */
    private static boolean tick(ServerPlayer p) {
        return (p.level().getGameTime() + 1) % 20 < 6;
    }

    @Override
    void held(Fighter f, ServerPlayer p, ItemStack s, int level) {
        long now = p.level().getGameTime();
        if (now % 20 == 0) p.playNotifySound(SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, .5f, now % 40 == 0 ? 1.7f : 1.4f);
        if (f.now < f.bag("clock fast", () -> 0L)) f.boost(Attributes.ATTACK_SPEED, .25, Operation.ADD_MULTIPLIED_BASE);
    }

    @Override
    float hit(SetFamily.Blow b, float damage) {
        return b.level() >= 4 && Sets.frozen(b.target()) ? damage * 2 : damage;
    }

    @Override
    void landed(SetFamily.Blow b, float damage) {
        ServerPlayer p = b.p();
        if (tick(p)) {
            slow(b.target(), 40);
            if (b.first()) {
                SetFamily.word(b, "TICK!", GOLD);
                int row = b.f().bag("clock row", () -> 0) + 1;
                b.f().bag.put("clock row", row);
                if (b.level() >= 2 && row >= 3) b.f().bag.put("clock fast", b.f().now + 80);
            }
            if (b.level() >= 3) Strike.later(p, 20, now -> {
                if (!b.target().isAlive()) return;
                Strike.hurt(now, b.target(), damage * .5f);
                Vis.orb(now.serverLevel(), b.target().getBoundingBox().getCenter(), .6f, GOLD, 5);
            });
        } else if (b.first()) b.f().bag.put("clock row", 0);
        if (b.level() >= 5 && b.first() && b.every(12)) {
            stop(b.target(), 40);
            SetFamily.word(b, "STOP!", GOLD);
        }
    }

    private static void stop(LivingEntity e, int ticks) {
        if (Sets.big(e)) slow(e, ticks);
        else Strike.stun(e, ticks);
    }

    @Override
    float armed(Fighter f, ServerPlayer p, LivingEntity target, float damage, int level) {
        if (level >= 4) f.waiting.replaceAll(w -> new Fighter.Waiting(w.amount() * .85f, w.source(), w.due()));
        return damage;
    }

    @Override
    float guard(Fighter f, ServerPlayer p, DamageSource source, float amount, int level) {
        if (level >= 2 && source.is(DamageTypeTags.IS_FALL)) return amount * .5f;
        LivingEntity by = by(source);
        if (by == null) return amount;
        if (level >= 5 && p.getHealth() - Armour.left(p, source, amount) < p.getMaxHealth() * .25f && rested(p, "clock", 1200)) {
            Strike.around(p, p.position(), 8).forEach(e -> stop(e, 60));
            Vis.ring(p.serverLevel(), p.position().add(0, .1, 0), 8, GOLD, 18);
            Strike.sound(p, p.position(), SoundEvents.BELL_BLOCK, 1, .6f);
            Strike.say(p, Strike.top(p), "STOP!", GOLD, 1.4f);
        }
        f.delay(amount / 2, source, 60);
        return amount / 2;
    }

    @Override
    void dodged(Fighter f, ServerPlayer p, LivingEntity by, int level) {
        if (level >= 3) slow(by, 60);
    }
}
