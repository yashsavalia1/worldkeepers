package dev.worldkeepers.combat;

import dev.worldkeepers.core.Fx;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/** World 3. The second jump of the armor is made by the client: client/combat/Jumps. */
final class SpringSet extends SetPower {
    private static final int SKY = 0x8FD0F0;

    @Override
    void held(Fighter f, ServerPlayer p, ItemStack s, int level) {
        if (f.now < f.bag("spring fast", () -> 0L)) f.boost(Attributes.ATTACK_SPEED, .3, Operation.ADD_MULTIPLIED_BASE);
    }

    @Override
    float hit(SetFamily.Blow b, float damage) {
        if (airborne(b.p())) damage *= 1.35f;
        if (b.level() >= 5 && (Sets.big(b.target()) || b.target().getBbHeight() > 2.5)) damage *= 1.2f;
        if (b.level() < 2) return damage;
        Set<LivingEntity> met = b.f().bag("spring met", () -> Collections.newSetFromMap(new WeakHashMap<>()));
        if (!met.add(b.target())) return damage;
        SetFamily.word(b, "x2!", SKY);
        return damage * 2;
    }

    @Override
    void landed(SetFamily.Blow b, float damage) {
        ServerPlayer p = b.p();
        if (b.level() >= 4 && airborne(p)) b.f().bag.put("spring fast", b.f().now + 60);
        if (b.level() < 3 || !b.first()) return;
        Vec3 at = b.target().getBoundingBox().getCenter();
        Strike.around(p, at, 4.5).stream().filter(e -> e != b.target()).findFirst().ifPresent(e -> {
            Vis.beam(p.serverLevel(), at, e.getBoundingBox().getCenter(), .12f, SKY, 6);
            Strike.hurt(p, e, damage * .5f);
        });
    }

    @Override
    void worn(Fighter f, ServerPlayer p, int level) {
        if (level >= 2) Effects.hold(f, .5);
        if (level >= 3) p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        double y = p.getY(), before = f.bag("spring y", () -> y);
        f.bag.put("spring y", y);
        if (level < 4 || p.onGround() || y - before > -.12 || p.isPassenger() || !ready(f, "spring head", 6)) return;
        LivingEntity below = Strike.around(p, p.position(), 1).stream().filter(e -> e.getBoundingBox().maxY <= before + .3 && e.getBoundingBox().inflate(.25, .5, .25).intersects(p.getBoundingBox())).findFirst().orElse(null);
        if (below == null) {
            f.bag.put("ready spring head", 0L);
            return;
        }
        Strike.hurt(p, below, plain(p, "workshop") * 1.5f);
        Vec3 v = p.getDeltaMovement();
        Fx.launch(p, new Vec3(v.x, .85, v.z));
        p.fallDistance = 0;
        Strike.sound(p, p.position(), SoundEvents.SLIME_BLOCK_FALL, 1, 1.3f);
        Strike.say(p, Strike.top(below), "BOING!", SKY, 1);
    }

    @Override
    float guard(Fighter f, ServerPlayer p, DamageSource source, float amount, int level) {
        LivingEntity by = by(source);
        if (level < 5 || by == null || p.getRandom().nextInt(8) > 0) return amount;
        Strike.hurt(p, by, plain(p, "workshop"));
        Strike.say(p, Strike.top(p), "BOING!", SKY, 1);
        Strike.sound(p, p.position(), SoundEvents.SLIME_BLOCK_BREAK, 1, 1.2f);
        return nothing(p);
    }
}
