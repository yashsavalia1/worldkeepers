package dev.worldkeepers.pantry;

import dev.worldkeepers.Worldkeepers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;

import java.util.*;

/** Belongs to the save: blocks that go away again, also after a crash, and everybody's pocket house. */
final class Temp extends SavedData {
    private record Lent(ResourceKey<net.minecraft.world.level.Level> dim, BlockPos pos, Block block, long due) {}

    private final List<Lent> lent = new ArrayList<>();
    /** Owner to {in: structure, face, out, dim, pos}. */
    final Map<UUID, CompoundTag> houses = new HashMap<>();
    /** Ropes that stay: {dim, a, b, owner}. */
    final List<CompoundTag> ropes = new ArrayList<>();

    static Temp of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(Temp::new, Temp::read, DataFixTypes.LEVEL), Worldkeepers.ID + "_pantry");
    }

    /** Only into free space, and only until it is due. False if something is there. */
    static boolean put(ServerPlayer p, BlockPos c, BlockState state, int ticks) {
        ServerLevel level = p.serverLevel();
        BlockState old = level.getBlockState(c);
        if (!old.canBeReplaced() || !old.getFluidState().isEmpty() || level.isOutsideBuildHeight(c) || !level.mayInteract(p, c)) return false;
        if (!state.getCollisionShape(level, c).isEmpty() && !level.getEntitiesOfClass(LivingEntity.class, new AABB(c).deflate(.01)).isEmpty()) return false;
        level.setBlock(c, state, 3);
        Temp t = of(level.getServer());
        t.lent.add(new Lent(level.dimension(), c.immutable(), state.getBlock(), level.getServer().overworld().getGameTime() + ticks));
        t.setDirty();
        return true;
    }

    /** What is still lent, with the first of it, for the tests. */
    static String left(MinecraftServer server) {
        List<Lent> all = of(server).lent;
        if (all.isEmpty()) return "";
        Lent l = all.getFirst();
        ServerLevel level = server.getLevel(l.dim);
        return " blocks " + all.size() + " (" + BuiltInRegistries.BLOCK.getKey(l.block).getPath() + " at " + l.pos.toShortString() + ", due in " + (l.due - server.overworld().getGameTime()) + ", loaded " + (level != null && level.isLoaded(l.pos)) + ")";
    }

    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 5 == 0) end(server, server.overworld().getGameTime(), false);
    }

    /** Far: also where nobody is. */
    static void end(MinecraftServer server, long now, boolean far) {
        Temp t = of(server);
        for (Iterator<Lent> i = t.lent.iterator(); i.hasNext(); ) {
            Lent l = i.next();
            ServerLevel level = server.getLevel(l.dim);
            if (l.due > now || !far && level != null && !level.isLoaded(l.pos)) continue;
            // Somebody may have built something else here meanwhile.
            if (level != null && level.getBlockState(l.pos).is(l.block)) {
                level.levelEvent(2001, l.pos, Block.getId(level.getBlockState(l.pos)));
                level.setBlockAndUpdate(l.pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            }
            i.remove();
            t.setDirty();
        }
    }

    private static Temp read(CompoundTag tag, HolderLookup.Provider lookup) {
        Temp t = new Temp();
        for (Tag x : tag.getList("lent", 10)) {
            CompoundTag c = (CompoundTag) x;
            NbtUtils.readBlockPos(c, "pos").ifPresent(pos -> t.lent.add(new Lent(dim(c.getString("dim")), pos, BuiltInRegistries.BLOCK.get(ResourceLocation.parse(c.getString("block"))), c.getLong("due"))));
        }
        CompoundTag h = tag.getCompound("houses");
        for (String k : h.getAllKeys()) {
            h.getCompound(k).remove("busy");
            t.houses.put(UUID.fromString(k), h.getCompound(k));
        }
        for (Tag x : tag.getList("ropes", 10)) t.ropes.add((CompoundTag) x);
        return t;
    }

    /** Through bytes and back. */
    void reread(HolderLookup.Provider lookup) {
        try {
            var out = new java.io.ByteArrayOutputStream();
            net.minecraft.nbt.NbtIo.writeCompressed(save(new CompoundTag(), lookup), out);
            Temp t = read(net.minecraft.nbt.NbtIo.readCompressed(new java.io.ByteArrayInputStream(out.toByteArray()), net.minecraft.nbt.NbtAccounter.unlimitedHeap()), lookup);
            lent.clear();
            lent.addAll(t.lent);
            houses.clear();
            houses.putAll(t.houses);
            ropes.clear();
            ropes.addAll(t.ropes);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    static ResourceKey<net.minecraft.world.level.Level> dim(String id) {
        return ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(id));
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        ListTag all = new ListTag(), r = new ListTag();
        for (Lent l : lent) {
            CompoundTag c = new CompoundTag();
            c.putString("dim", l.dim.location().toString());
            c.put("pos", NbtUtils.writeBlockPos(l.pos));
            c.putString("block", BuiltInRegistries.BLOCK.getKey(l.block).toString());
            c.putLong("due", l.due);
            all.add(c);
        }
        CompoundTag h = new CompoundTag();
        houses.forEach((k, v) -> h.put(k.toString(), v));
        r.addAll(ropes);
        tag.put("lent", all);
        tag.put("houses", h);
        tag.put("ropes", r);
        return tag;
    }
}
