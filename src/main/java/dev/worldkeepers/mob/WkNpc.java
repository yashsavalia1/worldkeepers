package dev.worldkeepers.mob;

import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.tags.BlockTags;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.core.Sounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/** Any person from content. Cannot be hurt. */
public class WkNpc extends WkMob {
    private static final EntityDataAccessor<String> WHO = SynchedEntityData.defineId(WkNpc.class, EntityDataSerializers.STRING);
    /** Nobody is talked at twice within ten seconds. */
    private static final Map<Player, Long> QUIET = new WeakHashMap<>();

    private int listening;
    private Player guest;
    private String said = "";

    public WkNpc(EntityType<? extends WkNpc> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(WHO, "");
    }

    void become(String id) {
        entityData.set(WHO, id);
        refreshDimensions();
    }

    @Override
    public MobDef def() {
        return MobDef.of(entityData.get(WHO));
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (WHO.equals(key)) refreshDimensions();
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        MobDef d = def();
        return d == MobDef.NONE ? super.getDefaultDimensions(pose) : EntityDimensions.scalable(d.width, d.height).withEyeHeight(d.height * .88f);
    }

    /** Where this person stands from now on. */
    public void home(BlockPos pos) {
        if (level() instanceof ServerLevel level) MobData.of(level.getServer()).settle(level, contentId(), pos);
    }

    @Override
    void think() {
        ServerLevel level = (ServerLevel) level();
        if (tickCount % 20 == 1 && !MobData.of(level.getServer()).belongs(this)) {
            discard();
            return;
        }
        if (state() == State.SIT) {
            super.think();
            return;
        }
        Player near = level.getNearestPlayer(getX(), getY(), getZ(), 7, e -> !e.isSpectator());
        if (listening > 0 && guest != null && guest.isAlive() && guest.distanceToSqr(this) < 64) {
            listening--;
            getNavigation().stop();
            face(guest.position(), 12);
            getLookControl().setLookAt(guest);
            return;
        }
        if (def().has("follows_player")) {
            // Whoever leads this companion with its navigation keeps the last word.
            if (getNavigation().isDone()) mind.idle();
        } else if (home != null && !def().move.equals("still")) stroll(near);
        else if (home != null && near != null) face(near.position(), 4);
        if (near == null) return;
        if (getNavigation().isDone()) {
            getLookControl().setLookAt(near);
            if (near.distanceToSqr(this) < 16) face(near.position(), 3);
        }
        if (random.nextInt(260) == 0 && level.getGameTime() > QUIET.getOrDefault(near, 0L)) {
            QUIET.put(near, level.getGameTime() + 200);
            chat();
        }
    }

    private void stroll(Player near) {
        double d = home.distToCenterSqr(position());
        if (d > 14 * 14) {
            teleportTo(home.getX() + .5, home.getY(), home.getZ() + .5);
        } else if (getNavigation().isDone() && (d > 25 || near == null && random.nextInt(130) == 0 || near != null && random.nextInt(400) == 0)) {
            Vec3 p = d > 25 ? home.getBottomCenter() : home.getBottomCenter().add(random.nextInt(7) - 3, 0, random.nextInt(7) - 3);
            Path way = getNavigation().createPath(p.x, p.y, p.z, 0);
            if (way != null && tidy(level(), blockPosition(), way)) getNavigation().moveTo(way, .7);
        }
    }

    /** People climb stairs and hills, not anvils, tables and counters. */
    static boolean tidy(Level level, BlockPos from, Path way) {
        int y = from.getY();
        for (int i = 0; i < way.getNodeCount(); i++) {
            BlockPos at = way.getNodePos(i);
            BlockState under = level.getBlockState(at.below());
            if (at.getY() > y && !(under.getBlock() instanceof StairBlock || under.getBlock() instanceof SlabBlock || under.is(BlockTags.DIRT) || under.is(Blocks.DIRT_PATH) || under.is(BlockTags.BASE_STONE_OVERWORLD))) return false;
            y = at.getY();
        }
        return true;
    }

    /** One of the idle lines, not the same twice. */
    void chat() {
        List<String> lines = Content.strings(json(), "idle");
        if (lines.isEmpty()) return;
        String line = lines.get(random.nextInt(lines.size()));
        if (line.equals(said)) line = lines.get((lines.indexOf(line) + 1) % lines.size());
        said = line;
        say(line);
    }

    @Override
    void babble(ServerLevel level, String text) {
        float pitch = (float) Math.clamp(Content.num(json(), "voice", 1), .5, 1.9);
        Sched.repeat(Math.min(9, 2 + text.length() / 8), 3, i -> {
            if (isAlive()) Fx.sound(level, position(), Sounds.get("voice.talk_" + (pitch < .85f ? 1 : pitch < 1 ? 2 : pitch < 1.25f ? 3 : 4)), .5f, pitch * (.92f + random.nextFloat() * .16f));
        });
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer p && state() != State.SIT) {
            guest = p;
            listening = 200;
            getNavigation().stop();
            MobSystem.onTalk.talk(p, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source, amount);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {}

    @Override
    public void knockback(double strength, double x, double z) {}

    @Override
    public boolean ignoreExplosion(net.minecraft.world.level.Explosion explosion) {
        return true;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean riders) {
        return false;
    }

    @Override
    public void checkDespawn() {}

    @Override
    protected Component getTypeName() {
        return Component.literal(def().name);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Who", contentId());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        become(tag.getString("Who"));
        super.readAdditionalSaveData(tag);
    }
}
