package dev.worldkeepers.ride;

import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Sounds;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.skills.SkillHooks;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Any of the nine. The rider's own client moves it, like a horse, so it answers at once on every connection. */
public final class Mount extends Mob {
    private static final EntityDataAccessor<String> KIND = SynchedEntityData.defineId(Mount.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> TINT = SynchedEntityData.defineId(Mount.class, EntityDataSerializers.INT);
    /** Whether its own move is running, for everybody who watches. */
    private static final EntityDataAccessor<Boolean> ACT = SynchedEntityData.defineId(Mount.class, EntityDataSerializers.BOOLEAN);

    public interface Driver {
        void drive(Mount m, Player rider);
    }

    /** The client of whoever holds the reins. */
    public static Driver driver = (m, p) -> {};

    ServerPlayer owner;
    private int alone, tired, rush;
    private final Set<Integer> met = new HashSet<>();
    /** Client: the pose of the body, one tick apart. */
    public float squash, squashO, pull, lean, leanO, climb, climbO, roll, rollO, pitch, pitchO;
    public final Deque<Vec3> carpet = new ArrayDeque<>();
    private boolean wasGround = true;

    public Mount(EntityType<? extends Mount> type, Level level) {
        super(type, level);
        noCulling = true;
    }

    static Mount of(ServerPlayer p, Kind kind, int tint) {
        Mount m = new Mount(Ride.MOUNT, p.level());
        m.owner = p;
        m.entityData.set(KIND, kind.id);
        m.entityData.set(TINT, tint);
        m.refreshDimensions();
        return m;
    }

    public Kind kind() {
        return Kind.of(entityData.get(KIND));
    }

    public int tint() {
        return entityData.get(TINT);
    }

    void tint(int rgb) {
        entityData.set(TINT, rgb);
    }

    /** Set by the rider's own client, which knows it a line's length earlier than the server. */
    public Boolean mine;

    public boolean acts() {
        return mine != null ? mine : entityData.get(ACT);
    }

    public void acts(boolean on) {
        entityData.set(ACT, on);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(KIND, "goose").define(TINT, 0xC0563A).define(ACT, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (KIND.equals(key)) refreshDimensions();
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        Kind k = entityData == null ? Kind.GOOSE : kind();
        return EntityDimensions.scalable(k.width, k.height).withEyeHeight(k.height * .8f);
    }

    // --- riding -------------------------------------------------------------------------------------------------------

    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player p ? p : null;
    }

    @Override
    protected boolean canAddPassenger(Entity e) {
        return e instanceof Player && getPassengers().size() < kind().seats.length;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity e, EntityDimensions size, float scale) {
        Vec3[] seats = kind().seats;
        Vec3 s = seats[Mth.clamp(getPassengers().indexOf(e), 0, seats.length - 1)];
        if (kind() == Kind.SEVEN && acts()) s = s.add(0, .62, 0);
        if (level().isClientSide) s = s.xRot(-pitch * Mth.DEG_TO_RAD).zRot(-lean * Mth.DEG_TO_RAD);
        // On a wall the back is where the sky was.
        if (climb > 0) s = new Vec3(s.x, Mth.lerp(climb, s.y, 1 + s.z), Mth.lerp(climb, s.z, .35 - s.y));
        return s.yRot(-yBodyRot * Mth.DEG_TO_RAD);
    }

    @Override
    protected InteractionResult mobInteract(Player p, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || p.isPassenger() || p.isShiftKeyDown()) return InteractionResult.PASS;
        if (level().isClientSide) return InteractionResult.SUCCESS;
        // Only the owner takes the reins, friends sit behind.
        if (p != owner && getPassengers().isEmpty()) {
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("It waits for " + (owner == null ? "somebody" : owner.getName().getString()) + "."), true);
            return InteractionResult.SUCCESS;
        }
        p.startRiding(this);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void tickRidden(Player p, Vec3 input) {
        super.tickRidden(p, input);
        float turn = Mth.clamp(Mth.wrapDegrees(p.getYRot() - getYRot()) * .35f, -14, 14);
        setRot(getYRot() + turn, p.getXRot() * .3f);
        yBodyRot = yHeadRot = getYRot();
    }

    @Override
    public void travel(Vec3 input) {
        if (level().isClientSide && getControllingPassenger() instanceof Player p) driver.drive(this, p);
        else super.travel(input);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity e) {
        // Where it stands there is room for its rider too.
        return position();
    }

    @Override
    protected void removePassenger(Entity e) {
        super.removePassenger(e);
        e.resetFallDistance();
        mine = null;
        if (!level().isClientSide && e == owner) {
            acts(false);
            setDeltaMovement(Vec3.ZERO);
            for (Entity friend : List.copyOf(getPassengers())) friend.stopRiding();
        }
    }

    @Override
    public float maxUpStep() {
        return 1.6f;
    }

    // --- never dies, never in the way ---------------------------------------------------------------------------------

    @Override
    public boolean causeFallDamage(float distance, float factor, DamageSource source) {
        return false;
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (!(level() instanceof ServerLevel level) || isRemoved()) return false;
        if (src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            home(null);
            return true;
        }
        if (src.getEntity() instanceof Player || !(src.getEntity() instanceof LivingEntity) || invulnerableTime > 10) return false;
        invulnerableTime = 20;
        hurtTime = hurtDuration = 10;
        pull -= .1f;
        Fx.sound(level, position(), Sounds.get(kind().voice), 1, 1.4f);
        if (++tired < 6) return true;
        Ride.rest(owner, kind());
        home("It has had enough and went home. Give it a minute.");
        return true;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity e) {}

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean riders) {
        return false;
    }

    @Override
    public boolean isPersistenceRequired() {
        return true;
    }

    /** Off it goes. Nobody falls: riders are set down where it stood. */
    void home(String why) {
        if (isRemoved() || !(level() instanceof ServerLevel level)) return;
        // It may happen high up. The ground flag of a ridden animal is the rider's business and stale here.
        if (level.noCollision(this, getBoundingBox().expandTowards(0, -4, 0))) for (Entity e : getPassengers()) if (e instanceof LivingEntity l) l.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 200, 0, false, false));
        ejectPassengers();
        Vec3 at = position().add(0, getBbHeight() / 2, 0);
        level.sendParticles(ParticleTypes.POOF, at.x, at.y, at.z, 40, getBbWidth() / 2, getBbHeight() / 3, getBbWidth() / 2, .04);
        Fx.sound(level, at, Sounds.get("sfx.poof"), 1, .9f);
        if (why != null && owner != null) owner.displayClientMessage(net.minecraft.network.chat.Component.literal(why), true);
        discard();
    }

    // --- every tick ---------------------------------------------------------------------------------------------------

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) body();
        else if (level() instanceof ServerLevel level) guard(level);
    }

    private void guard(ServerLevel level) {
        if (owner == null || owner.hasDisconnected() || !owner.isAlive() || owner.level() != level || owner.distanceTo(this) > 64 || ++alone > 900) {
            home(null);
            return;
        }
        if (isVehicle()) alone = 0;
        if (getPassengers().contains(owner)) for (Entity e : getPassengers()) e.resetFallDistance();
        if (tired > 0 && tickCount % 100 == 0) tired--;
        if (rush > 0) {
            rush--;
            charge(level);
        }
        if (tickCount % 10 != 0) return;
        if (kind() == Kind.BED && isVehicle()) for (Entity e : getPassengers()) if (e instanceof ServerPlayer p) SkillHooks.forget(p);
        if (Ride.boss(level, position(), kind())) home("It wants nothing to do with that. You are on foot.");
        if (kind() == Kind.STOVE && isVehicle()) level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 4.2, getZ(), 1, .1, .1, .1, .02);
    }

    private int moved;

    /** The rider's client says its move began. n: how strong, 0 to 100. */
    void move(ServerPlayer p, int n) {
        if (tickCount - moved < (kind() == Kind.SEVEN ? 5 : 14) && moved > 0) return;
        moved = tickCount;
        ServerLevel level = p.serverLevel();
        Vec3 at = position();
        switch (kind()) {
            case GOOSE -> {
                Fx.sound(level, at, Sounds.get("sfx.honk"), 1.4f, .8f);
                Fx.popup(level, at.add(0, 4.2, 0), "HONK!", 0xE88A2A, 1.7f);
                Fx.shake(level, at, 10, .8f, 6);
                for (int i = 1; i <= 3; i++) Fx.ring(level, ParticleTypes.CLOUD, at.add(0, .4, 0), i * 2.4, 14 + i * 6);
                for (LivingEntity e : SkillHooks.foes(p, at, 8)) {
                    SkillHooks.daze(e, 30);
                    SkillHooks.away(e, at, .9);
                }
            }
            case STOVE -> {
                rush = 18;
                met.clear();
                Fx.sound(level, at, Sounds.get("sfx.steam"), 1, .8f);
                Fx.sound(level, at, Sounds.get("sfx.fire"), 1, .7f);
                Fx.popup(level, at.add(0, 4.4, 0), "HOT! HOT! HOT!", 0xFF8A33, 1.3f);
            }
            case HARE -> {
                double r = 2.5 + n / 25.0;
                Fx.sound(level, at, Sounds.get("sfx.slam"), .4f + n / 100f, 1.2f);
                Fx.shake(level, at, 14, .5f + n / 60f, 8);
                Fx.ring(level, ParticleTypes.CLOUD, at.add(0, .2, 0), r * .8, 30);
                Fx.ring(level, ParticleTypes.END_ROD, at.add(0, .3, 0), r, 24);
                if (n > 40) Fx.popup(level, at.add(0, 3.4, 0), "THUMP!", 0xBFE3FF, 1 + n / 100f);
                for (LivingEntity e : SkillHooks.foes(p, at, r)) {
                    if (!SkillHooks.tough(e)) SkillHooks.hit(p, e, .4 + n / 80.0);
                    SkillHooks.daze(e, 20);
                    SkillHooks.shove(e, new Vec3(0, .5 + n / 200.0, 0));
                }
            }
            case SEVEN -> {
                rush = 12;
                if (n == 0) met.clear();
            }
            default -> Fx.sound(level, at, Sounds.get(kind().voice), 1, 1);
        }
    }

    /** Whoever stands in the way of a hot stove or a rolling number. Bosses do not move an inch and do not feel it. */
    private void charge(ServerLevel level) {
        if (!(getFirstPassenger() instanceof ServerPlayer p)) return;
        boolean stove = kind() == Kind.STOVE;
        Vec3 dir = Vec3.directionFromRotation(0, getYRot());
        if (stove) level.sendParticles(ParticleTypes.FLAME, getX(), getY() + .4, getZ(), 6, .5, .2, .5, .03);
        for (LivingEntity e : SkillHooks.foes(p, position().add(dir).add(0, 1, 0), 2.4)) {
            if (SkillHooks.tough(e) || !met.add(e.getId())) continue;
            SkillHooks.hit(p, e, stove ? 1.6 : 1.4);
            if (stove) e.igniteForTicks(100);
            SkillHooks.daze(e, 25);
            SkillHooks.shove(e, dir.scale(1.1).add(e.position().subtract(position()).multiply(.4, 0, .4)).add(0, .55, 0));
            Fx.sound(level, e.position(), Sounds.get(stove ? "sfx.clang" : "sfx.crash"), 1, .9f + random.nextFloat() * .2f);
            Fx.popup(level, e.position().add(0, e.getBbHeight() + .4, 0), stove ? "SIZZLE!" : met.size() > 2 ? "STRIKE!" : "BONK!", stove ? 0xFF8A33 : 0xE8762C, 1.2f);
        }
    }

    /** Client: spring, lean, wall and ball. */
    private void body() {
        Vec3 v = position().subtract(xo, yo, zo);
        squashO = squash;
        leanO = lean;
        climbO = climb;
        rollO = roll;
        boolean ground = onGround() || !level().noCollision(this, getBoundingBox().move(0, -.2, 0));
        if (ground && !wasGround) pull -= Mth.clamp((float) -yOldSpeed * .5f, .05f, .3f);
        if (!ground && wasGround && v.y > .2) pull += .12f;
        wasGround = ground;
        yOldSpeed = v.y;
        pull += -squash * .34f - pull * .24f;
        squash = Mth.clamp(squash + pull, -.4f, .35f);
        lean += (Mth.clamp(Mth.wrapDegrees(yBodyRot - yBodyRotO) * 1.4f, -16, 16) - lean) * .25f;
        pitchO = pitch;
        boolean flat = ground || kind() == Kind.SEVEN && acts() || kind() == Kind.SEAT && acts() || climb > 0;
        pitch += ((flat ? 0 : Mth.clamp((float) -v.y * 26, -24, 22)) - pitch) * .3f;
        climb += ((kind() == Kind.CENTIPEDE && acts() ? 1 : 0) - climb) * .3f;
        if (climb < .02f) climb = 0;
        roll += (float) (v.horizontalDistance() / .95);
        if (kind() == Kind.SEAT) {
            if (acts() && isVehicle()) carpet.addLast(position());
            if (!carpet.isEmpty() && (!acts() || carpet.size() > 34)) carpet.removeFirst();
        }
    }

    private double yOldSpeed;

    /** Something that starts a fight does not see a riderless mount as prey. */
    @Override
    public boolean canBeSeenAsEnemy() {
        return false;
    }

    static boolean fights(WkMob m) {
        return m.isAlive() && (m.kind().equals("boss") || m.kind().equals("miniboss")) && m.getTarget() != null;
    }
}
