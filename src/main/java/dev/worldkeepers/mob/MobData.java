package dev.worldkeepers.mob;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/** Who lives where in this save, so that nobody is ever lost or doubled. Also wins that wait for an absent player, and trails that vanish. */
final class MobData extends SavedData {
    static final class Place {
        String id;
        GlobalPos at;
        @Nullable UUID uuid;
        /** Beaten, or sent away for good. */
        boolean gone;
        /** Dens only: how many live here, who is left, when it fills up again. */
        int count;
        final List<UUID> alive = new ArrayList<>();
        long refill;
        /** Fell while its partner still fights. */
        boolean down;
        /** People only: blocks this place has to be from every player before somebody is put there, and whether somebody waits for that. Not saved. */
        double room = 2;
        boolean waits;
    }

    private record Trail(GlobalPos at, BlockState state, long until) {}

    private static final int REFILL = 20 * 60 * 8;
    private static final Factory<MobData> FACTORY = new Factory<>(MobData::new, MobData::read, null);

    final Map<String, Place> places = new TreeMap<>();
    final Map<GlobalPos, String> stones = new HashMap<>();
    final Map<UUID, List<String>> owed = new HashMap<>();
    private final Deque<Trail> trails = new ArrayDeque<>();

    static MobData of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "worldkeepers_mobs");
    }

    // --- places -------------------------------------------------------------------------------------------------------

    /** The one place of a person or boss. Moves the loaded one, or makes a new one. */
    WkMob settle(ServerLevel level, String id, BlockPos pos) {
        return settle(level, id, pos, 2);
    }

    /** Nobody is put down closer to a player than this. Whoever would be, comes as soon as there is room. */
    static boolean free(ServerLevel level, BlockPos pos, double room) {
        return level.getNearestPlayer(pos.getX() + .5, pos.getY(), pos.getZ() + .5, room, false) == null;
    }

    WkMob settle(ServerLevel level, String id, BlockPos pos, double room) {
        Place p = places.computeIfAbsent(id, k -> new Place());
        WkMob old = null;
        if (p.uuid != null) for (ServerLevel l : level.getServer().getAllLevels()) if (l.getEntity(p.uuid) instanceof WkMob m) old = m;
        p.id = id;
        p.at = GlobalPos.of(level.dimension(), pos.immutable());
        p.gone = p.down = false;
        p.room = room;
        p.waits = MobDef.of(id).kind.equals("npc") && !free(level, pos, room);
        setDirty();
        if (old != null && old.isAlive() && old.level() == level) {
            old.home = p.at.pos();
            old.getNavigation().stop();
            if (!p.waits) old.teleportTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
            return old;
        }
        if (old != null) old.discard();
        p.uuid = null;
        return !p.waits && loaded(level, pos) ? move(level, p) : null;
    }

    private WkMob move(ServerLevel level, Place p) {
        WkMob m = MobSystem.create(level, p.id, p.at.pos());
        if (m == null) return null;
        m.home = p.at.pos();
        p.uuid = m.getUUID();
        setDirty();
        level.addFreshEntity(m);
        return m;
    }

    void leave(MinecraftServer server, String id) {
        Place p = places.computeIfAbsent(id, k -> new Place());
        p.id = id;
        if (p.at == null) p.at = GlobalPos.of(Level.OVERWORLD, BlockPos.ZERO);
        p.gone = true;
        setDirty();
        if (p.uuid != null) for (ServerLevel l : server.getAllLevels()) if (l.getEntity(p.uuid) instanceof WkMob m) m.discard();
    }

    void den(ServerLevel level, String id, int count, BlockPos pos) {
        Place p = new Place();
        p.id = id;
        p.at = GlobalPos.of(level.dimension(), pos.immutable());
        p.count = count;
        places.put("den " + level.dimension().location() + " " + pos.toShortString() + " " + id, p);
        setDirty();
    }

    void left(String den, UUID who, long time) {
        Place p = places.get(den);
        if (p == null || !p.alive.remove(who)) return;
        if (p.alive.isEmpty()) p.refill = time + REFILL;
        setDirty();
    }

    void down(String id, boolean down) {
        if (places.containsKey(id)) places.get(id).down = down;
    }

    /** A new one stands in for one that fell: the place is its own now, or it would be filled a second time. */
    void claim(WkMob m) {
        Place p = places.get(m.contentId());
        if (p == null) return;
        p.uuid = m.getUUID();
        setDirty();
    }

    void beaten(String id) {
        if (!places.containsKey(id)) return;
        places.get(id).gone = true;
        setDirty();
    }

    /** False for a copy whose place belongs to somebody else by now. */
    boolean belongs(WkMob m) {
        Place p = places.get(m.contentId());
        return p == null || !p.gone && (p.uuid == null || p.uuid.equals(m.getUUID()));
    }

    static boolean loaded(ServerLevel level, BlockPos pos) {
        return level.isLoaded(pos) && level.areEntitiesLoaded(ChunkPos.asLong(pos));
    }

    private static boolean near(ServerLevel level, BlockPos pos, double r) {
        return level.players().stream().anyMatch(p -> p.blockPosition().distSqr(pos) < r * r);
    }

    /** Twice a second. */
    void tick(MinecraftServer server) {
        for (Map.Entry<String, Place> e : places.entrySet()) {
            Place p = e.getValue();
            ServerLevel level = p.gone || p.down ? null : server.getLevel(p.at.dimension());
            if (level == null || !near(level, p.at.pos(), 80) || !loaded(level, p.at.pos())) continue;
            if (p.count > 0) {
                if (!p.alive.isEmpty() || level.getGameTime() < p.refill || p.refill > 0 && near(level, p.at.pos(), 18)) continue;
                // A camp has a mark for each kind, and one of each would be five.
                if (Spawner.newcomers(level) && MobDef.of(p.id).mood.equals("hostile") && (near(level, p.at.pos(), 18)
                    || level.players().stream().anyMatch(o -> o.blockPosition().distSqr(p.at.pos()) < 80 * 80 && Spawner.foes(o).size() >= Spawner.most(level)))) continue;
                for (int i = 0; i < (Spawner.newcomers(level) ? 1 : p.count); i++) {
                    WkMob m = MobSystem.create(level, p.id, p.at.pos());
                    if (m == null) break;
                    if (i > 0 || !level.noCollision(m)) for (int k = 0; k < 8; k++) {
                        BlockPos q = p.at.pos().offset(level.random.nextInt(5) - 2, 0, level.random.nextInt(5) - 2);
                        if (!level.noCollision(m, m.getDimensions(m.getPose()).makeBoundingBox(q.getBottomCenter())) || level.getBlockState(q.below()).getCollisionShape(level, q.below()).isEmpty()) continue;
                        m.moveTo(q.getX() + .5, q.getY(), q.getZ() + .5);
                        break;
                    }
                    m.home = p.at.pos();
                    m.den = e.getKey();
                    Spawner.chance(m);
                    p.alive.add(m.getUUID());
                    level.addFreshEntity(m);
                }
                setDirty();
                continue;
            }
            Entity now = p.uuid == null ? null : level.getEntity(p.uuid);
            boolean gone = now == null || !now.isAlive();
            if (!gone && !p.waits || MobDef.of(p.id).kind.equals("npc") && !free(level, p.at.pos(), p.room)) continue;
            p.waits = false;
            if (gone) move(level, p);
            else now.teleportTo(p.at.pos().getX() + .5, p.at.pos().getY(), p.at.pos().getZ() + .5);
        }
        stones.forEach((at, id) -> {
            ServerLevel level = server.getLevel(at.dimension());
            if (level == null || !level.isLoaded(at.pos()) || !near(level, at.pos(), 40)) return;
            var there = level.getBlockState(at.pos());
            // Whatever a player has built there stays.
            if (there.canBeReplaced() || there.is(net.minecraft.world.level.block.Blocks.LODESTONE)) level.setBlockAndUpdate(at.pos(), MobSystem.stone());
            for (var p : level.getPlayers(p -> !p.isSpectator() && p.blockPosition().distSqr(at.pos()) < 9)) {
                WkMob boss = MobSystem.find(level, id);
                if (boss != null && boss.fight.awake()) continue;
                boolean won = dev.worldkeepers.core.Keeper.of(p).sub("bosses").getInt(id) > 0;
                p.displayClientMessage(net.minecraft.network.chat.Component.literal("Ring for " + MobDef.of(id).name + (won ? "  ·  sneak and ring: the museum shows it once more, harder and better paid" : "")), true);
            }
            level.sendParticles(ParticleTypes.ENCHANT, at.pos().getX() + .5, at.pos().getY() + 1.6, at.pos().getZ() + .5, 4, .3, .3, .3, .4);
        });
        for (UUID u : List.copyOf(owed.keySet())) {
            var player = server.getPlayerList().getPlayer(u);
            if (player == null || player.isDeadOrDying()) continue;
            List<String> wins = owed.remove(u);
            setDirty();
            wins.forEach(w -> MobSystem.reward(server, u, MobSystem.Win.parse(w)));
        }
        for (int i = trails.size(); i > 0; i--) {
            Trail t = trails.poll();
            ServerLevel level = server.getLevel(t.at.dimension());
            if (level == null) continue;
            if (level.getGameTime() < t.until && trails.size() < 500 || !level.isLoaded(t.at.pos())) trails.add(t);
            else if (level.getBlockState(t.at.pos()).is(t.state.getBlock())) level.removeBlock(t.at.pos(), false);
        }
    }

    /** Lays a block into empty air for a few minutes. */
    void trail(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.isAir() || !level.getBlockState(pos).isAir() || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP) || !state.canSurvive(level, pos)) return;
        if (state.isCollisionShapeFullBlock(level, pos) || Spawner.safe(level, pos)) return;
        level.setBlockAndUpdate(pos, state);
        trails.add(new Trail(GlobalPos.of(level.dimension(), pos.immutable()), state, level.getGameTime() + 2400));
        setDirty();
    }

    // --- saving -------------------------------------------------------------------------------------------------------

    private static CompoundTag write(GlobalPos at) {
        CompoundTag t = new CompoundTag();
        t.putString("dim", at.dimension().location().toString());
        t.putLong("pos", at.pos().asLong());
        return t;
    }

    private static GlobalPos at(CompoundTag t) {
        ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("dim")));
        return GlobalPos.of(dim, BlockPos.of(t.getLong("pos")));
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        CompoundTag all = new CompoundTag();
        places.forEach((k, p) -> {
            CompoundTag t = write(p.at);
            t.putString("id", p.id);
            if (p.uuid != null) t.putUUID("uuid", p.uuid);
            t.putBoolean("gone", p.gone);
            t.putInt("count", p.count);
            t.putLong("refill", p.refill);
            ListTag alive = new ListTag();
            p.alive.forEach(u -> alive.add(NbtUtils.createUUID(u)));
            t.put("alive", alive);
            all.put(k, t);
        });
        tag.put("places", all);
        ListTag s = new ListTag();
        stones.forEach((at, id) -> {
            CompoundTag t = write(at);
            t.putString("id", id);
            s.add(t);
        });
        tag.put("stones", s);
        CompoundTag o = new CompoundTag();
        owed.forEach((u, wins) -> {
            ListTag l = new ListTag();
            wins.forEach(w -> l.add(StringTag.valueOf(w)));
            o.put(u.toString(), l);
        });
        tag.put("owed", o);
        ListTag tr = new ListTag();
        trails.forEach(x -> {
            CompoundTag t = write(x.at);
            t.put("state", NbtUtils.writeBlockState(x.state));
            t.putLong("until", x.until);
            tr.add(t);
        });
        tag.put("trails", tr);
        return tag;
    }

    private static MobData read(CompoundTag tag, HolderLookup.Provider lookup) {
        MobData d = new MobData();
        CompoundTag all = tag.getCompound("places");
        for (String k : all.getAllKeys()) {
            CompoundTag t = all.getCompound(k);
            Place p = new Place();
            p.id = t.getString("id");
            p.at = at(t);
            if (t.hasUUID("uuid")) p.uuid = t.getUUID("uuid");
            p.gone = t.getBoolean("gone");
            p.count = t.getInt("count");
            p.refill = t.getLong("refill");
            t.getList("alive", Tag.TAG_INT_ARRAY).forEach(u -> p.alive.add(NbtUtils.loadUUID(u)));
            d.places.put(k, p);
        }
        tag.getList("stones", Tag.TAG_COMPOUND).forEach(t -> d.stones.put(at((CompoundTag) t), ((CompoundTag) t).getString("id")));
        CompoundTag o = tag.getCompound("owed");
        for (String u : o.getAllKeys()) {
            List<String> wins = new ArrayList<>();
            o.getList(u, Tag.TAG_STRING).forEach(w -> wins.add(w.getAsString()));
            d.owed.put(UUID.fromString(u), wins);
        }
        var blocks = lookup.lookupOrThrow(Registries.BLOCK);
        tag.getList("trails", Tag.TAG_COMPOUND).forEach(t -> d.trails.add(new Trail(at((CompoundTag) t), NbtUtils.readBlockState(blocks, ((CompoundTag) t).getCompound("state")), ((CompoundTag) t).getLong("until"))));
        return d;
    }
}
