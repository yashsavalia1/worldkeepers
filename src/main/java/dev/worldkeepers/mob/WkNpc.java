package dev.worldkeepers.mob;

import dev.worldkeepers.story.Talks;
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
    /** Blocks between somebody who walks about and any player. */
    private static final double ROOM = 2;
    /** The stroll of this person, and not a way somebody else sends them. */
    private Path walk;
    private int crowded;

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
            if (!Talks.with(guest, this)) listening--;
            getNavigation().stop();
            face(guest.position(), 12);
            getLookControl().setLookAt(guest);
            return;
        }
        if (def().has("follows_player")) {
            // Whoever leads this companion with its navigation keeps the last word.
            if (getNavigation().isDone()) mind.idle();
        } else if (home != null && !def().move.equals("still")) {
            stroll(near);
            giveWay(near);
        }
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
            if (room(home.getBottomCenter()) >= ROOM) teleportTo(home.getX() + .5, home.getY(), home.getZ() + .5);
        } else if (tickCount % 20 == 0 && getNavigation().isDone() && onGround() && blockPosition().getY() == home.getY() + 1 && !steps(level().getBlockState(getOnPos()))) {
            // Somebody pushed them up there. Nobody stays on a barrel.
            walk(home.getBottomCenter());
        } else if (getNavigation().isDone() && (d > 25 || near == null && random.nextInt(130) == 0 || near != null && random.nextInt(400) == 0)) {
            Vec3 p = d > 25 ? home.getBottomCenter() : home.getBottomCenter().add(random.nextInt(7) - 3, 0, random.nextInt(7) - 3);
            walk(p);
        }
    }

    private boolean walk(Vec3 to) {
        Path way = getNavigation().createPath(to.x, to.y, to.z, 0);
        if (way == null || !way.canReach() || !tidy(level(), blockPosition(), way) || taken(way.getTarget().getBottomCenter())) return false;
        // Whoever already stands too close may only go further away.
        double least = Math.min(ROOM, room(position()) - .3);
        for (int i = 1; i < way.getNodeCount(); i++) if (room(way.getNodePos(i).getBottomCenter()) < least) return false;
        walk = way;
        return getNavigation().moveTo(way, .7);
    }

    /** Whether another person stands here, or is on the way here. */
    private boolean taken(Vec3 at) {
        return !level().getEntitiesOfClass(WkNpc.class, getBoundingBox().inflate(9, 3, 9), o -> o != this && o.isAlive()
            && (o.position().subtract(at).horizontalDistance() < 1.3 || o.walk != null && !o.getNavigation().isDone() && o.walk.getTarget().getBottomCenter().distanceTo(at) < 1.3)).isEmpty();
    }

    /** Waits for a player who comes across the way, and makes room for one who stands too close. */
    private void giveWay(Player near) {
        boolean goes = !getNavigation().isDone() && getNavigation().getPath() == walk;
        double room = room(position());
        // The first point of a path is the middle of the block one stands on.
        if (goes && room < ROOM + .3 && walk.getNextNodeIndex() > 0 && room(walk.getNextNodePos().getBottomCenter()) < room) {
            getNavigation().stop();
            goes = false;
        }
        crowded = goes || room > ROOM - .5 ? 0 : crowded + 1;
        if (crowded < 10 || crowded % 10 != 0) return;
        for (int i = 0; i < 8; i++) {
            Vec3 to = blockPosition().offset(random.nextInt(7) - 3, 0, random.nextInt(7) - 3).getBottomCenter();
            if (to.distanceToSqr(home.getBottomCenter()) < 36 && room(to) >= ROOM + .2 && walk(to)) return;
        }
    }

    /** Blocks to the nearest player. What a new player sees first counts as taken, too. */
    private double room(Vec3 at) {
        double least = 99;
        for (Player p : level().players()) if (!p.isSpectator() && Math.abs(p.getY() - at.y) < 3) least = Math.min(least, p.position().subtract(at).horizontalDistance());
        return level().dimension() == Level.OVERWORLD ? Math.min(least, view(level().getSharedSpawnPos(), at)) : least;
    }

    /** A new player arrives looking south: the four blocks round the point three blocks before them stay free. */
    static double view(BlockPos start, Vec3 at) {
        return Math.max(0, start.south(3).getBottomCenter().subtract(at).horizontalDistance() - 4 + ROOM);
    }

    /** People climb stairs and hills, not anvils, tables and counters. */
    static boolean tidy(Level level, BlockPos from, Path way) {
        int y = from.getY();
        for (int i = 0; i < way.getNodeCount(); i++) {
            BlockPos at = way.getNodePos(i);
            BlockState under = level.getBlockState(at.below());
            if (at.getY() > y && !steps(under)) return false;
            y = at.getY();
        }
        return true;
    }

    private static boolean steps(BlockState under) {
        return under.getBlock() instanceof StairBlock || under.getBlock() instanceof SlabBlock || under.is(BlockTags.DIRT) || under.is(Blocks.DIRT_PATH) || under.is(BlockTags.BASE_STONE_OVERWORLD);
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
