package dev.worldkeepers.trades;

import dev.worldkeepers.block.BlockSystem;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Sounds;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

/** What must outlive a restart: things inside of our blocks, and things on their way back to somebody. */
final class Kept extends SavedData {
    /** One block with something in it. When the block goes, however it goes, the things drop. */
    record Box(String block, CompoundTag tag) {}

    /** why: "" always given back, "death" only once the death is certain. */
    private record Owed(CompoundTag item, String why) {}

    private final Map<GlobalPos, Box> boxes = new HashMap<>();
    private final Map<UUID, List<Owed>> owed = new HashMap<>();

    static Kept of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(Kept::new, Kept::load, null), "worldkeepers_trades");
    }

    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 10 != 5) return;
            Kept k = of(server);
            k.fallen(server);
            for (ServerPlayer p : server.getPlayerList().getPlayers()) k.back(p);
        });
    }

    // ---- blocks

    CompoundTag box(ServerLevel level, BlockPos pos) {
        Box b = boxes.get(GlobalPos.of(level.dimension(), pos));
        return b == null ? null : b.tag;
    }

    /** What is in the list "Items" of the tag drops when the block is gone. */
    void put(ServerLevel level, BlockPos pos, CompoundTag tag) {
        GlobalPos at = GlobalPos.of(level.dimension(), pos.immutable());
        if (tag == null) boxes.remove(at);
        else boxes.put(at, new Box(BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).toString(), tag));
        setDirty();
    }

    private void fallen(MinecraftServer server) {
        for (var e : List.copyOf(boxes.entrySet())) {
            ServerLevel level = server.getLevel(e.getKey().dimension());
            BlockPos pos = e.getKey().pos();
            if (level == null || !level.isLoaded(pos) || BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).toString().equals(e.getValue().block)) continue;
            boxes.remove(e.getKey());
            setDirty();
            for (Tag t : e.getValue().tag.getList("Items", 10)) Block.popResource(level, pos, ItemStack.parseOptional(level.registryAccess(), (CompoundTag) t));
            // Two bowls are one dish. Half a dish stays in the pot, or eating and breaking in turns would feed people for ever.
            for (int i = 0; i < e.getValue().tag.getInt("Bowls") / 2; i++) Block.popResource(level, pos, BlockSystem.stack(e.getValue().tag.getList("Menu", Tag.TAG_STRING).getString(2 - i)));
        }
    }

    // ---- people

    void owe(MinecraftServer server, UUID who, ItemStack s, String why) {
        if (s.isEmpty()) return;
        owed.computeIfAbsent(who, k -> new ArrayList<>()).add(new Owed((CompoundTag) s.save(server.registryAccess()), why));
        setDirty();
    }

    /** The death was real: labelled things may lose their label now. */
    void sure(UUID who) {
        List<Owed> all = owed.get(who);
        if (all == null) return;
        all.replaceAll(o -> o.why.equals("death") ? new Owed(o.item, "label") : o);
        setDirty();
    }

    int waiting(UUID who) {
        return owed.getOrDefault(who, List.of()).size();
    }

    private void back(ServerPlayer p) {
        List<Owed> all = owed.get(p.getUUID());
        if (all == null || !p.isAlive() || p.isSpectator()) return;
        for (Iterator<Owed> i = all.iterator(); i.hasNext(); ) {
            Owed o = i.next();
            ItemStack s = ItemStack.parseOptional(p.registryAccess(), o.item);
            if (!s.isEmpty() && p.getInventory().getSlotWithRemainingSpace(s) < 0 && p.getInventory().getFreeSlot() < 0) continue;
            i.remove();
            setDirty();
            if (o.why.equals("label")) {
                Finder.unlabel(s);
                TradesSystem.tell(p, s.getHoverName().getString() + " came back. The label is tired now.");
                Fx.sound(p.level(), p.position(), Sounds.get("sfx.knock"), .8f, 1.3f);
            }
            if (o.why.isEmpty()) TradesSystem.tell(p, "There is room again: " + s.getHoverName().getString() + ".");
            // Puts a rest back into this very list, so one at a time.
            TradesSystem.give(p, s);
            break;
        }
        if (all.isEmpty()) owed.remove(p.getUUID());
    }

    // ---- disk

    private static Kept load(CompoundTag tag, HolderLookup.Provider lookup) {
        Kept k = new Kept();
        for (Tag t : tag.getList("boxes", 10)) {
            CompoundTag b = (CompoundTag) t;
            k.boxes.put(GlobalPos.of(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(b.getString("dim"))), BlockPos.of(b.getLong("pos"))), new Box(b.getString("block"), b.getCompound("tag")));
        }
        for (Tag t : tag.getList("owed", 10)) {
            CompoundTag b = (CompoundTag) t;
            k.owed.computeIfAbsent(b.getUUID("who"), u -> new ArrayList<>()).add(new Owed(b.getCompound("item"), b.getString("why")));
        }
        return k;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        ListTag all = new ListTag(), back = new ListTag();
        boxes.forEach((at, box) -> {
            CompoundTag b = new CompoundTag();
            b.putString("dim", at.dimension().location().toString());
            b.putLong("pos", at.pos().asLong());
            b.putString("block", box.block);
            b.put("tag", box.tag);
            all.add(b);
        });
        owed.forEach((who, list) -> list.forEach(o -> {
            CompoundTag b = new CompoundTag();
            b.putUUID("who", who);
            b.put("item", o.item);
            b.putString("why", o.why);
            back.add(b);
        }));
        tag.put("boxes", all);
        tag.put("owed", back);
        return tag;
    }
}
