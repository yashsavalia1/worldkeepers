package dev.worldkeepers.mob;

import dev.worldkeepers.core.Balance;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Sounds;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Whatever a creature throws, shown as an item. Players can bat it back. */
public class WkShot extends ThrowableItemProjectile {
    MobDef.Atk atk;
    boolean arc;
    LivingEntity chase;

    public WkShot(EntityType<? extends WkShot> type, Level level) {
        super(type, level);
    }

    @Override
    protected Item getDefaultItem() {
        return Items.FIRE_CHARGE;
    }

    @Override
    protected double getDefaultGravity() {
        return arc ? .05 : 0;
    }

    @Override
    public void tick() {
        Vec3 v = getDeltaMovement();
        super.tick();
        if (!(level() instanceof ServerLevel level) || isRemoved()) return;
        // Without gravity it also keeps its speed, so its line on the ground stays true.
        if (!arc) setDeltaMovement(v);
        if (chase != null && chase.isAlive() && tickCount < 60) {
            Vec3 want = chase.getEyePosition().add(0, -.4, 0).subtract(position()).normalize().scale(v.length());
            setDeltaMovement(v.scale(.9).add(want.scale(.1)).normalize().scale(v.length()));
        }
        if (tickCount % 2 == 0) level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, getItem()), getX(), getY() + .1, getZ(), 1, .05, .05, .05, .01);
        if (tickCount > 120 || atk == null) burst(level);
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        return super.canHitEntity(e) && (getOwner() instanceof WkMob mob ? mob.mayHit(e) : Hooks.mayHurt(getOwner(), e));
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (!(level() instanceof ServerLevel level) || atk == null) return;
        if (getOwner() instanceof WkMob mob && hit.getEntity() instanceof LivingEntity t) mob.hit(t, atk.power, atk, position(), this);
        else if (getOwner() instanceof Player p && hit.getEntity() instanceof WkMob mob) {
            Fx.popup(level, position(), "RETURNED!", 0xFFE060, 1.3f);
            mob.hurt(damageSources().thrown(this, p), (float) Balance.weapon(Balance.tier(mob.def().act)) * 2);
        }
        burst(level);
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (level() instanceof ServerLevel level) burst(level);
    }

    private void burst(ServerLevel level) {
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, getItem()), getX(), getY(), getZ(), 12, .15, .15, .15, .12);
        Fx.sound(level, position(), Sounds.get("sfx.splat"), .7f, .9f + random.nextFloat() * .3f);
        discard();
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public float getPickRadius() {
        return .5f;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(source.getDirectEntity() instanceof Player p) || !(level() instanceof ServerLevel level) || getOwner() == p) return false;
        setOwner(p);
        chase = null;
        setDeltaMovement(p.getLookAngle().scale(Math.max(1.4, getDeltaMovement().length() * 1.3)));
        hurtMarked = true;
        Fx.popup(level, position(), "SMACK!", 0xFFFFFF, 1.2f);
        Fx.sound(level, position(), Sounds.get("sfx.bonk"), 1, 1.3f);
        return true;
    }
}
