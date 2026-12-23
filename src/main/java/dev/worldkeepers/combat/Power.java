package dev.worldkeepers.combat;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** What a one-of-a-kind weapon does. Register with {@link Relic#add}. Everything runs on the server, tools are in {@link Blows}. */
public interface Power {
    /** The skill, key X. True starts the cooldown. */
    default boolean skill(ServerPlayer p, ItemStack s) {
        return false;
    }

    /** Every tick while it is in the main hand. */
    default void held(ServerPlayer p, ItemStack s) {}

    /** Before a blade swings. step 0 to 2, the third is heavy. True: you have done it all, nothing else happens. */
    default boolean swing(ServerPlayer p, ItemStack s, int step, boolean heavy) {
        return false;
    }

    /** Returns the damage of a hit by the weapon itself. */
    default float hit(ServerPlayer p, ItemStack s, LivingEntity target, float damage, boolean heavy) {
        return damage;
    }

    default void landed(ServerPlayer p, ItemStack s, LivingEntity target, float damage, boolean heavy) {}

    default void kill(ServerPlayer p, ItemStack s, LivingEntity dead) {}

    /** An arrow, knife or bolt just before it flies. */
    default void shot(ServerPlayer p, ItemStack s, Shot shot, boolean full) {}

    /** The big spell of a staff or book. False: the plain one. */
    default boolean cast(ServerPlayer p, ItemStack s, Vec3 at, float full, float damage) {
        return false;
    }

    /** After a hammer came down. */
    default void slam(ServerPlayer p, ItemStack s, Vec3 at, float radius, float damage) {}

    default void parried(ServerPlayer p, ItemStack s, DamageSource source, float amount) {}

    /** A hit that got through the guard. Returns what is left of it. */
    default float hurt(ServerPlayer p, ItemStack s, DamageSource source, float amount) {
        return amount;
    }

    /** Dresses the helper of a catalyst or totem. */
    default void helper(ServerPlayer p, ItemStack s, Helper helper) {}
}
