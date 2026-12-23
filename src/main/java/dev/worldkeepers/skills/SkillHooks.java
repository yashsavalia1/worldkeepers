package dev.worldkeepers.skills;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/** The doors the mixins come in through. */
public final class SkillHooks {
    private SkillHooks() {}

    public static float modify(LivingEntity victim, DamageSource src, float amount) {
        return Fight.modify(victim, src, amount);
    }

    public static boolean hidden(LivingEntity e) {
        return !e.level().isClientSide && Fight.hidden(e);
    }

    // For everything that moves people about, see ride/.

    public static java.util.List<LivingEntity> foes(net.minecraft.server.level.ServerPlayer p, net.minecraft.world.phys.Vec3 at, double r) {
        return Fight.foes(p, at, r);
    }

    /** Bosses and their like. Works on the client too. */
    public static boolean tough(LivingEntity e) {
        return Fight.tough(e);
    }

    public static void hit(net.minecraft.server.level.ServerPlayer p, LivingEntity e, double share) {
        Fight.hit(p, e, share);
    }

    public static void daze(LivingEntity e, int ticks) {
        Fight.daze(e, ticks);
    }

    public static void away(LivingEntity e, net.minecraft.world.phys.Vec3 from, double speed) {
        Fight.away(e, from, speed);
    }

    public static void shove(LivingEntity e, net.minecraft.world.phys.Vec3 v) {
        Fight.shove(e, v);
    }

    public static void forget(net.minecraft.server.level.ServerPlayer p) {
        Fight.forget(p);
    }

    /** Nothing touches the player for that long. Longer times already running stay. */
    public static void untouchable(net.minecraft.server.level.ServerPlayer p, int ticks) {
        State s = Fight.state(p);
        if (s.left("untouchable") < ticks) s.set("untouchable", ticks);
    }

    public static void attribute(LivingEntity e, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> a, String id, double amount, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation op) {
        Fight.attribute(e, a, id, amount, op);
    }
}
