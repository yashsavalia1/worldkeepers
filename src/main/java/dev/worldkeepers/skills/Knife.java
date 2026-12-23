package dev.worldkeepers.skills;

import dev.worldkeepers.core.Hooks;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/** A thrown knife of the Assassin. It stays where it lands until it is called back. */
public final class Knife extends ThrowableItemProjectile {
    private final Set<Entity> met = new HashSet<>();
    private double share, seek;
    private int hold, bounces;
    private boolean stuck, back;

    public Knife(EntityType<? extends Knife> type, Level level) {
        super(type, level);
    }

    Knife(ServerPlayer p, double share, int hold, int bounces, double seek) {
        super(SkillSystem.KNIFE, p, p.level());
        this.share = share;
        this.hold = hold;
        this.bounces = bounces;
        this.seek = seek;
        ItemStack held = p.getMainHandItem();
        setItem((held.isEmpty() ? new ItemStack(Items.IRON_SWORD) : held).copyWithCount(1));
    }

    @Override
    protected Item getDefaultItem() {
        return Items.IRON_SWORD;
    }

    @Override
    protected double getDefaultGravity() {
        return .02;
    }

    void recall(double share) {
        this.share = share;
        back = true;
        hold = 0;
        noPhysics = true;
        met.clear();
        setNoGravity(true);
    }

    @Override
    public void tick() {
        if (level().isClientSide) {
            super.tick();
            return;
        }
        if (!(getOwner() instanceof ServerPlayer p) || !p.isAlive() || p.level() != level() || tickCount > 600) {
            discard();
            return;
        }
        if (!back) {
            if (!stuck) super.tick();
            return;
        }
        Vec3 to = Fight.mid(p).subtract(position());
        if (to.length() < 1.6) {
            Nodes.fire(p, "caught", null);
            Fight.sound(level(), position(), SoundEvents.ITEM_PICKUP, .6f, .8f);
            discard();
            return;
        }
        Vec3 v = to.normalize().scale(1.5);
        setDeltaMovement(v);
        hasImpulse = true;
        setPos(position().add(v));
        ((ServerLevel) level()).sendParticles(ParticleTypes.CRIT, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
        for (LivingEntity e : Fight.foes(p, position(), 1.2)) if (met.add(e)) Assassin.knife(p, e, share);
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        return !stuck && !(e instanceof Helper) && !met.contains(e) && (level().isClientSide ? super.canHitEntity(e) && e != getOwner() : Hooks.mayHurt(getOwner(), e));
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (!(getOwner() instanceof ServerPlayer p) || !(hit.getEntity() instanceof LivingEntity t)) return;
        met.add(t);
        Assassin.knife(p, t, share);
        Fight.sound(level(), position(), SoundEvents.TRIDENT_HIT, .8f, 1.6f);
        if (hold > 0) {
            Vec3 on = getDeltaMovement().normalize().scale(1.2);
            boolean wall = !level().noCollision(t, t.getBoundingBox().move(on.x, 0, on.z));
            Fight.hold(t, wall ? hold * 2 : hold);
            Fight.word(p, t, "PINNED", Fight.GOLD, 1.1f);
        }
        stick(Fight.ground(level(), t.position().add(0, .3, 0), this).add(0, .1, 0));
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (!(getOwner() instanceof ServerPlayer p)) return;
        Vec3 n = Vec3.atLowerCornerOf(hit.getDirection().getNormal()), v = getDeltaMovement(), at = hit.getLocation().add(n.scale(.15));
        ((ServerLevel) level()).sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 6, .05, .05, .05, .2);
        Fight.sound(level(), at, SoundEvents.TRIDENT_HIT_GROUND, .6f, 1.8f);
        if (bounces-- <= 0) {
            stick(at);
            return;
        }
        setPos(at);
        LivingEntity t = Fight.foes(p, at, seek).stream().filter(e -> !met.contains(e) && e.hasLineOfSight(this)).findFirst().orElse(null);
        setDeltaMovement(t != null ? Fight.mid(t).subtract(at).normalize().scale(1.7) : v.subtract(n.scale(2 * v.dot(n))).scale(.7));
        hasImpulse = true;
    }

    private void stick(Vec3 at) {
        stuck = true;
        setPos(at);
        setDeltaMovement(Vec3.ZERO);
        setNoGravity(true);
        hasImpulse = true;
    }
}
