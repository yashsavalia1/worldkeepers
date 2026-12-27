package dev.worldkeepers.combat;

import dev.worldkeepers.core.Hooks;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** A summoned friend, a called ghost, a copy or a totem. Never saved, goes home when its owner leaves. */
public final class Helper extends PathfinderMob implements OwnableEntity {
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(Helper.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<String> LOOK = SynchedEntityData.defineId(Helper.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> TINT = SynchedEntityData.defineId(Helper.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LEVEL = SynchedEntityData.defineId(Helper.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(Helper.class, EntityDataSerializers.FLOAT);

    /** The one that stays until sent home. */
    public boolean companion;
    /** Does not walk. */
    public boolean still;
    public boolean flies;
    /** Does nothing by itself. */
    public boolean passive;
    /** Enemies within this many blocks go for it. */
    public double taunt;
    /** Ticks until it goes home, -1 for never. */
    public int life = -1;
    /** Blocks. Above 3 it shoots. */
    public double range = 2.4;
    public int every = 22, shots = 1;
    public float power = 2;
    public int shotColor = -1;
    public Consumer<Helper> onTick = h -> {}, onEnd = h -> {};
    public BiConsumer<Helper, LivingEntity> onHit = (h, t) -> {};
    /** Damage it would take. Returns what it takes. */
    public java.util.function.BiFunction<DamageSource, Float, Float> onHurt = (s, a) -> a;
    private int wait = 12, age, swung = -99;

    public Helper(EntityType<? extends Helper> type, Level level) {
        super(type, level);
        setPathfindingMalus(net.minecraft.world.level.pathfinder.PathType.WATER, 0);
    }

    public Helper(ServerPlayer owner, Vec3 at) {
        this(CombatSystem.HELPER, owner.level());
        entityData.set(OWNER, Optional.of(owner.getUUID()));
        moveTo(at.x, at.y, at.z, owner.getYRot(), 0);
        yHeadRot = yBodyRot = getYRot();
    }

    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MOVEMENT_SPEED, .34).add(Attributes.MAX_HEALTH, 40).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.FOLLOW_RANGE, 32).add(Attributes.KNOCKBACK_RESISTANCE, .5);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(OWNER, Optional.empty()).define(LOOK, "").define(TINT, -1).define(SIZE, 1f).define(LEVEL, 1);
    }

    /** "mob:ns:id", "type:minecraft:zombie" or "player:uuid". */
    public String look() {
        return entityData.get(LOOK);
    }

    public Helper look(String look) {
        entityData.set(LOOK, look);
        return this;
    }

    /** ARGB, a plain 0xRRGGBB counts as solid. */
    public int tint() {
        return entityData.get(TINT);
    }

    public void tint(int argb) {
        entityData.set(TINT, argb >>> 24 == 0 ? argb | 0xFF000000 : argb);
    }

    public float size() {
        return entityData.get(SIZE);
    }

    public void size(float size) {
        entityData.set(SIZE, size);
        refreshDimensions();
    }

    /** Of the weapon that called it. Only for the eye. */
    public int step() {
        return entityData.get(LEVEL);
    }

    public void level(int level) {
        entityData.set(LEVEL, level);
    }

    /** Ticks since it last struck. */
    public int swung() {
        return tickCount - swung;
    }

    @Override
    public void swing(net.minecraft.world.InteractionHand hand, boolean self) {
        swung = tickCount;
        super.swing(hand, self);
    }

    @Override
    public void aiStep() {
        updateSwingTime();
        super.aiStep();
    }

    void toughness(float health) {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        setHealth(health);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SIZE.equals(key)) refreshDimensions();
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return super.getDefaultDimensions(pose).scale(entityData == null ? 1 : size());
    }

    @Override
    public UUID getOwnerUUID() {
        return entityData.get(OWNER).orElse(null);
    }

    public ServerPlayer owner() {
        return getOwner() instanceof ServerPlayer p && p.isAlive() && p.level() == level() ? p : null;
    }

    @Override
    protected void customServerAiStep() {
        ServerPlayer p = owner();
        if (p == null || life >= 0 && --life < 0) {
            home();
            return;
        }
        age++;
        onTick.accept(this);
        if (isRemoved() || passive) return;
        if (taunt > 0 && age % 10 == 1) {
            for (LivingEntity e : Strike.around(p, position(), taunt)) if (e instanceof Mob m && m.getTarget() != this) m.setTarget(this);
        }
        LivingEntity t = getTarget();
        if (t == null || !t.isAlive() || t.level() != level() || !Hooks.mayHurt(this, t) || distanceTo(t) > 28 || age % 40 == 0 && !still) {
            t = pick(p);
            setTarget(t);
        }
        boolean walker = !still && !flies && range > 3;
        if (!still && distanceTo(p) > (walker && t == null ? 14 : 26)) {
            Vec3 back = Strike.ground((ServerLevel) level(), p.position().add(Strike.flat(p.getLookAngle()).scale(-1.5)));
            teleportTo(back.x, back.y, back.z);
            getNavigation().stop();
        }
        if (t != null) {
            getLookControl().setLookAt(t, 40, 40);
            boolean near = Strike.gap(t, getEyePosition()) <= range;
            if (!near || walker && !hasLineOfSight(t)) go(t.position(), 1.25);
            else if (range > 3) getNavigation().stop();
            if (--wait <= 0 && near && hasLineOfSight(t)) {
                wait = every;
                attack(p, t);
            }
        } else if (!still && distanceTo(p) > 4) go(p.position(), distanceTo(p) > 9 ? 1.5 : 1);
        if (flies) hover(t != null ? t : p);
        else if (!still && isInWater()) getJumpControl().jump();
    }

    private void go(Vec3 to, double speed) {
        if (still || flies) return;
        if (age % 8 == 0 || getNavigation().isDone()) getNavigation().moveTo(to.x, to.y, to.z, speed);
    }

    private void hover(LivingEntity around) {
        setNoGravity(true);
        double a = age * .05;
        Vec3 want = around.position().add(Math.cos(a) * 2.6, around.getBbHeight() + 1.1 + Math.sin(age * .13) * .25, Math.sin(a) * 2.6).subtract(position());
        setDeltaMovement(getDeltaMovement().scale(.8).add(want.scale(Math.min(.12, .035 * Math.max(1, want.length() / 3)))));
    }

    private LivingEntity pick(ServerPlayer p) {
        LivingEntity t = Fighter.of(p).target;
        if (t != null && t.isAlive() && t.level() == level() && distanceTo(t) < (still ? range : 24)) return t;
        return Strike.nearest(p, position(), still ? range : 12);
    }

    void attack(ServerPlayer p, LivingEntity t) {
        swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        if (range <= 3) {
            strike(p, t, 1);
            return;
        }
        for (int i = 0; i < shots; i++) {
            int n = i;
            if (n == 0) shoot(p, t);
            else dev.worldkeepers.core.Sched.in(n * 4, () -> {
                if (isAlive() && t.isAlive() && owner() == p) shoot(p, t);
            });
        }
    }

    private void shoot(ServerPlayer p, LivingEntity t) {
        Shot b = new Shot(p, Shot.ORB, shotColor >= 0 ? shotColor : tint() & 0xFFFFFF, .28f);
        b.setPos(getEyePosition());
        b.damage = power;
        b.real = false;
        b.kind = DamageTypes.INDIRECT_MAGIC;
        b.life = 40;
        b.homing = t;
        b.onHit = (s, e) -> onHit.accept(this, e);
        b.shoot(t.getBoundingBox().getCenter().subtract(getEyePosition()), .95f);
        level().addFreshEntity(b);
        playSound(SoundEvents.AMETHYST_BLOCK_HIT, .7f, 1.5f);
    }

    /** One hit with its own strength, for its owner. */
    void strike(ServerPlayer p, LivingEntity t, float factor) {
        if (!Strike.hurt(p, t, power * factor, this, DamageTypes.PLAYER_ATTACK)) return;
        Strike.push(t, Strike.flat(t.position().subtract(position())).scale(.2).add(0, .1, 0));
        playSound(SoundEvents.PLAYER_ATTACK_STRONG, .7f, 1.3f);
        ((ServerLevel) level()).sendParticles(ParticleTypes.CRIT, t.getX(), t.getY(.6), t.getZ(), 6, .2, .2, .2, .2);
        onHit.accept(this, t);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || source.getEntity() instanceof Player || source.getEntity() instanceof OwnableEntity o && o.getOwnerUUID() != null) return false;
        if (!source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && owner() == null) return false;
        amount = onHurt.apply(source, amount);
        return amount > 0 && super.hurt(source, amount);
    }

    @Override
    public boolean canAttack(LivingEntity t) {
        return super.canAttack(t) && Hooks.mayHurt(this, t);
    }

    /** Leaves with a puff. */
    public void home() {
        if (isRemoved()) return;
        onEnd.accept(this);
        if (level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.POOF, getX(), getY(.5), getZ(), 14, .3, .4, .3, .03);
        discard();
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        onEnd.accept(this);
    }

    @Override
    protected void doPush(Entity e) {
        if (!passive) super.doPush(e);
    }

    @Override
    public boolean isPushable() {
        return !passive && !still && super.isPushable();
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean passengers) {
        return false;
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }
}
