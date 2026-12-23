package dev.worldkeepers.gear;

import dev.worldkeepers.core.Fx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Blocks that are gone for a while. Saved, so that no wall stays open after a restart. */
final class Asleep extends SavedData {
    private record One(BlockPos pos, BlockState state, long until) {}

    private final Map<BlockPos, One> all = new LinkedHashMap<>();

    static Asleep of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(Asleep::new, Asleep::load, null), "worldkeepers_asleep");
    }

    private static Asleep load(CompoundTag tag, HolderLookup.Provider access) {
        Asleep a = new Asleep();
        for (var t : tag.getList("all", 10)) {
            CompoundTag c = (CompoundTag) t;
            BlockPos pos = BlockPos.of(c.getLong("pos"));
            a.all.put(pos, new One(pos, NbtUtils.readBlockState(access.lookupOrThrow(Registries.BLOCK), c.getCompound("state")), c.getLong("until")));
        }
        return a;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider access) {
        ListTag list = new ListTag();
        for (One o : all.values()) {
            CompoundTag c = new CompoundTag();
            c.putLong("pos", o.pos.asLong());
            c.put("state", NbtUtils.writeBlockState(o.state));
            c.putLong("until", o.until);
            list.add(c);
        }
        tag.put("all", list);
        return tag;
    }

    int size() {
        return all.size();
    }

    void put(ServerLevel level, BlockPos pos, int ticks) {
        BlockState s = level.getBlockState(pos);
        if (s.isAir() || s.hasBlockEntity() || all.containsKey(pos)) return;
        all.put(pos, new One(pos, s, level.getGameTime() + ticks));
        setDirty();
        // Neighbours are not told: sand above stays, water waits. It is only a dream.
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16);
        level.sendParticles(ParticleTypes.CHERRY_LEAVES, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 3, .4, .4, .4, 0);
    }

    void tick(ServerLevel level) {
        if (all.isEmpty()) return;
        long now = level.getGameTime();
        for (One o : List.copyOf(all.values())) {
            if (!level.isLoaded(o.pos)) continue;
            if (o.until - now > 0 && o.until - now < 40 && (now + o.pos.getX()) % 8 == 0) level.sendParticles(ParticleTypes.WITCH, o.pos.getX() + .5, o.pos.getY() + .5, o.pos.getZ() + .5, 1, .4, .4, .4, 0);
            if (o.until > now) continue;
            // Nobody wakes up inside a wall.
            if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(o.pos)).isEmpty()) continue;
            all.remove(o.pos);
            setDirty();
            if (!level.getBlockState(o.pos).canBeReplaced()) {
                // Somebody built here in the meantime. Their block stays, this one is handed back.
                net.minecraft.world.level.block.Block.popResource(level, o.pos, new net.minecraft.world.item.ItemStack(o.state.getBlock()));
                continue;
            }
            level.setBlock(o.pos, o.state, 2 | 16);
            level.sendParticles(ParticleTypes.CLOUD, o.pos.getX() + .5, o.pos.getY() + .5, o.pos.getZ() + .5, 1, .3, .3, .3, .01);
            if (level.random.nextInt(3) == 0) Fx.sound(level, Vec3.atCenterOf(o.pos), SoundEvents.WOOL_PLACE, .6f, .7f);
        }
    }
}
