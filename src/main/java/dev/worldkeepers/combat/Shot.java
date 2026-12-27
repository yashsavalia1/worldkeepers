package dev.worldkeepers.combat;

import dev.worldkeepers.core.Hooks;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** Everything a weapon throws. Never saved, hurts only what the owner may hurt. */
public final class Shot extends Projectile {
    public static final int ARROW = 0, ORB = 1, ITEM = 2, FEATHER = 3;
    private static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(Shot.class, EntityDataSerializers.INT), COLOR = SynchedEntityData.defineId(Shot.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(Shot.class, EntityDataSerializers.FLOAT), GRAVITY = SynchedEntityData.defineId(Shot.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<ItemStack> STACK = SynchedEntityData.defineId(Shot.class, EntityDataSerializers.ITEM_STACK);

    /** The client's trail, newest first. */
    public final Deque<Vec3> trail = new ArrayDeque<>();
    public float damage;
    public int pierce, life = 60;
    public boolean heavy;
    /** Flies through walls. */
    public boolean ghost;
    /** Lets this many bodies or walls pass. */
    public int skip;
    public LivingEntity homing;
    /** After it ends it stays where it is for so long. */
    public int stay;
    public boolean stuck;
    public ItemStack weapon = ItemStack.EMPTY;
    /** False: a copy, the family does not react to it. */
    public boolean real = true;
    public ResourceKey<DamageType> kind = DamageTypes.PLAYER_ATTACK;
    public final Set<LivingEntity> seen = new HashSet<>();
    public BiConsumer<Shot, LivingEntity> onHit = (s, e) -> {};
    /** Where it stops: wall, last body, or end of its life. */
    public BiConsumer<Shot, Vec3> onEnd = (s, at) -> {};
    public Consumer<Shot> onTick = s -> {};

    public Shot(EntityType<? extends Shot> type, Level level) {
        super(type, level);
    }

    public Shot(ServerPlayer owner, int look, int color, float size) {
        this(CombatSystem.SHOT, owner.level());
        setOwner(owner);
        entityData.set(LOOK, look);
        entityData.set(COLOR, color);
        entityData.set(SIZE, size);
        Vec3 right = Vec3.directionFromRotation(0, owner.getYRot() + 90);
        setPos(owner.getEyePosition().add(owner.getLookAngle().scale(.4)).add(right.scale(.22)).add(0, -.16, 0));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(LOOK, 0).define(COLOR, 0xFFFFFF).define(SIZE, .3f).define(GRAVITY, 0f).define(STACK, ItemStack.EMPTY);
    }

    public int look() {
        return entityData.get(LOOK);
    }

    public int color() {
        return entityData.get(COLOR);
    }

    public void color(int color) {
        entityData.set(COLOR, color);
    }

    public float size() {
        return entityData.get(SIZE);
    }

    public void size(float size) {
        entityData.set(SIZE, size);
    }

    public void gravity(float gravity) {
        entityData.set(GRAVITY, gravity);
    }

    public ItemStack item() {
        return entityData.get(STACK);
    }

    public void item(ItemStack stack) {
        entityData.set(LOOK, ITEM);
        entityData.set(STACK, stack.copy());
    }

    public ServerPlayer owner() {
        return getOwner() instanceof ServerPlayer p && p.isAlive() && p.level() == level() ? p : null;
    }

    public void shoot(Vec3 dir, float speed) {
        fly(dir.normalize().scale(speed));
    }

    public void fly(Vec3 velocity) {
        setDeltaMovement(velocity);
        hasImpulse = true;
        setYRot((float) Math.toDegrees(Math.atan2(velocity.x, velocity.z)));
        setXRot((float) Math.toDegrees(Math.atan2(velocity.y, velocity.horizontalDistance())));
        yRotO = getYRot();
        xRotO = getXRot();
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 v = getDeltaMovement(), from = position(), to = from.add(v);
        if (level().isClientSide) {
            trail.addFirst(from);
            if (trail.size() > 9) trail.removeLast();
            if (v.lengthSqr() > 1e-4) step(to, v);
            return;
        }
        ServerPlayer owner = owner();
        if (owner == null || --life <= 0) {
            if (owner != null && !stuck) onEnd.accept(this, from);
            discard();
            return;
        }
        if (stuck) return;
        if (homing != null && homing.isAlive() && homing.level() == level()) {
            Vec3 want = homing.getBoundingBox().getCenter().subtract(from).normalize().scale(v.length());
            fly(v.lerp(want, .28).normalize().scale(v.length()));
            v = getDeltaMovement();
            to = from.add(v);
        }
        onTick.accept(this);
        if (isRemoved()) return;
        Vec3 wall = null;
        BlockHitResult block = null;
        if (!ghost) {
            BlockHitResult b = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (b.getType() != HitResult.Type.MISS) {
                if (skip > 0) {
                    skip--;
                    ghost = true;
                } else {
                    to = wall = b.getLocation();
                    block = b;
                }
            }
        }
        Vec3 end = to;
        List<LivingEntity> met = level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1 + size()), e -> !seen.contains(e) && Hooks.mayHurt(owner, e) && body(e).clip(from, end).isPresent() | body(e).contains(from));
        met.sort(Comparator.comparingDouble(e -> e.distanceToSqr(from)));
        for (LivingEntity e : met) {
            seen.add(e);
            if (skip > 0) {
                skip--;
                continue;
            }
            boolean done = real ? Strike.hit(owner, e, weapon, damage, heavy, this, kind) : Strike.hurt(owner, e, damage, this, kind);
            onHit.accept(this, e);
            if (done && real) {
                Strike.feel(owner, e.position(), kind == DamageTypes.ARROW ? 1 : 0, heavy);
                if (heavy && random.nextInt(4) == 0) Strike.say(owner, Strike.top(e), "THWACK!", color(), .9f);
            }
            if (isRemoved()) return;
            if (pierce-- <= 0) {
                end(body(e).clip(from, to).orElse(from));
                return;
            }
        }
        if (wall != null) {
            level().playSound(null, wall.x, wall.y, wall.z, look() == ORB ? SoundEvents.AMETHYST_BLOCK_BREAK : SoundEvents.ARROW_HIT, getSoundSource(), .7f, 1.2f);
            // Targets, bells and our traps hear of it, as from any arrow.
            var state = level().getBlockState(block.getBlockPos());
            if (Moves.knock(owner, block, true)) state.onProjectileHit(level(), state, block, this);
            else onHitBlock(block);
            if (isRemoved()) return;
            end(wall.subtract(v.normalize().scale(.1)));
            return;
        }
        step(to, v);
    }

    private AABB body(LivingEntity e) {
        return e.getBoundingBox().inflate(.15 + size() * .5);
    }

    private void step(Vec3 to, Vec3 v) {
        setPos(to);
        if (stuck) return;
        setDeltaMovement(v.add(0, -entityData.get(GRAVITY), 0));
        if (level().isClientSide && v.lengthSqr() > 1e-4) {
            setYRot((float) Math.toDegrees(Math.atan2(v.x, v.z)));
            setXRot((float) Math.toDegrees(Math.atan2(v.y, v.horizontalDistance())));
        }
    }

    private void end(Vec3 at) {
        setPos(at);
        onEnd.accept(this, at);
        if (level() instanceof net.minecraft.server.level.ServerLevel l) l.sendParticles(look() == ORB ? Strike.dust(color(), 1) : ParticleTypes.CRIT, at.x, at.y, at.z, 8, .1, .1, .1, .1);
        if (stay <= 0) {
            discard();
            return;
        }
        stuck = true;
        life = stay;
        gravity(0);
        setDeltaMovement(Vec3.ZERO);
        hasImpulse = true;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean passengers) {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 96 * 96;
    }
}
