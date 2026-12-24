package dev.worldkeepers.pantry;

import dev.worldkeepers.combat.Vis;
import dev.worldkeepers.core.Sched;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static dev.worldkeepers.pantry.PantrySystem.*;

/** One small house per player, kept in the save while it is folded. The item is only the handle, so it cannot be lost with anything in it. */
final class House {
    static final int W = 7, H = 7;

    /** Out since this start of the server. Together with "fresh" it tells a crash from a player with an axe. */
    private static final Set<UUID> UNFOLDED = new HashSet<>();

    private House() {}

    static void init() {
        tool("pocket_house", 40, (p, s, at) -> toggle(p));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            UNFOLDED.clear();
            Temp t = Temp.of(server);
            t.houses.values().forEach(h -> h.remove("fresh"));
            t.setDirty();
        });
    }

    static boolean toggle(ServerPlayer p) {
        Temp t = Temp.of(p.server);
        CompoundTag h = t.houses.computeIfAbsent(p.getUUID(), k -> new CompoundTag());
        t.setDirty();
        return h.getBoolean("out") ? fold(p, h) : unfold(p, h);
    }

    private static boolean unfold(ServerPlayer p, CompoundTag h) {
        ServerLevel level = p.serverLevel();
        if (!level.dimensionType().bedWorks()) return no(p, "The bed has heard what happens to beds here. It stays in the pocket.");
        Direction look = p.getDirection(), front = look.getOpposite();
        BlockPos mid = p.blockPosition().relative(look, 5), o = null;
        for (int dy : new int[]{0, 1, -1, 2, -2}) if (fits(p, mid.offset(-3, dy, -3))) {
            o = mid.offset(-3, dy, -3);
            break;
        }
        if (o == null) return no(p, "It needs seven by seven free steps in front of you, and something to stand on.");
        if (h.contains("in")) {
            StructureTemplate in = new StructureTemplate();
            in.load(level.holderLookup(Registries.BLOCK), h.getCompound("in"));
            Rotation turn = turn(Direction.byName(h.getString("face")), front);
            BlockPos at = o;
            in.placeInWorld(level, at, at, new StructurePlaceSettings().setRotation(turn).setRotationPivot(new BlockPos(3, 0, 3)).setKnownShape(true), level.random, 2);
        } else first(level, o, front);
        h.putBoolean("out", true);
        h.putBoolean("fresh", true);
        UNFOLDED.add(p.getUUID());
        h.putString("face", front.getName());
        h.putString("dim", level.dimension().location().toString());
        h.put("pos", NbtUtils.writeBlockPos(o));
        Vec3 c = Vec3.atBottomCenterOf(o.offset(3, 0, 3));
        for (int i = 0; i < 7; i++) puff(level, c.add(0, i, 0), ParticleTypes.POOF, 8, 2.6, .04);
        Vis.ring(level, c.add(0, .2, 0), 7, GOLD, 14);
        sound(level, c, "sfx.build", 1.4f, 1);
        word(level, c.add(0, 7.6, 0), "HOME!", GOLD, 2.2f);
        return true;
    }

    private static boolean fits(ServerPlayer p, BlockPos o) {
        ServerLevel level = p.serverLevel();
        int ground = 0;
        for (BlockPos c : BlockPos.betweenClosed(o, o.offset(W - 1, H - 1, W - 1))) {
            BlockState s = level.getBlockState(c);
            if (!s.canBeReplaced() || !s.getFluidState().isEmpty() || level.isOutsideBuildHeight(c) || !level.mayInteract(p, c)) return false;
        }
        for (int x = 0; x < W; x++) for (int z = 0; z < W; z++) if (!level.getBlockState(o.offset(x, -1, z)).canBeReplaced()) ground++;
        return ground >= 24;
    }

    /** What is folded up with the house: things that lie, hang or stand there. Whoever lives stays outside. */
    private static boolean thing(Entity e) {
        return e instanceof ItemEntity || e instanceof HangingEntity || e instanceof ArmorStand;
    }

    private static boolean fold(ServerPlayer p, CompoundTag h) {
        ServerLevel level = p.server.getLevel(Temp.dim(h.getString("dim")));
        BlockPos o = NbtUtils.readBlockPos(h, "pos").orElse(null);
        if (level == null || o == null) {
            h.putBoolean("out", false);
            return no(p, "Your house is somewhere that no longer is. A new one is on its way.");
        }
        // A time, not a flag: a server that stops meanwhile would leave the flag for ever.
        if (h.getLong("busy") > level.getGameTime()) return no(p, "It is folding already. It only has to find the corners.");
        level.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(o), 3, o);
        if (there(level, o)) return fold(p, h, level, o);
        // What lies on its floor is loaded later than the floor.
        h.putLong("busy", level.getGameTime() + 400);
        tell(p, "Far away, a house begins to fold itself up.");
        wait(p, h, level, o, 60);
        return true;
    }

    private static void wait(ServerPlayer p, CompoundTag h, ServerLevel level, BlockPos o, int tries) {
        Sched.in(5, () -> {
            boolean there = there(level, o);
            if (!there && tries > 0) {
                wait(p, h, level, o, tries - 1);
                return;
            }
            h.remove("busy");
            if (there) fold(p, h, level, o);
            else no(p, "Your house didn't hear you. Try again.");
        });
    }

    private static boolean there(ServerLevel level, BlockPos o) {
        for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++) {
            BlockPos c = o.offset(x * (W - 1), 0, z * (W - 1));
            if (!level.isLoaded(c) || !level.areEntitiesLoaded(ChunkPos.asLong(c))) return false;
        }
        return true;
    }

    private static boolean fold(ServerPlayer p, CompoundTag h, ServerLevel level, BlockPos o) {
        // An open chest would be there twice.
        for (ServerPlayer x : level.players()) if (x.containerMenu != x.inventoryMenu && x.blockPosition().distSqr(o) < 400) x.closeContainer();
        h.putBoolean("out", false);
        BlockPos end = o.offset(W - 1, H - 1, W - 1);
        boolean gone = BlockPos.betweenClosedStream(o, end).allMatch(c -> level.getBlockState(c).isAir());
        if (gone && !(h.getBoolean("fresh") && !UNFOLDED.contains(p.getUUID()))) {
            for (String k : List.copyOf(h.getAllKeys())) h.remove(k);
            Temp.of(p.server).setDirty();
            p.getInventory().clearOrCountMatchingItems(x -> x.is(stack("pocket_house", 1).getItem()), 1, p.inventoryMenu.getCraftSlots());
            return no(p, "Somebody took it apart, down to the last plank. The paper is empty.");
        }
        // Gone without that: a crash came between the paper and the ground. What was folded last still counts.
        Temp.of(p.server).setDirty();
        if (!gone) {
            List<Entity> things = level.getEntitiesOfClass(Entity.class, AABB.encapsulatingFullBlocks(o, end), House::thing);
            Set<String> kinds = things.stream().map(e -> EntityType.getKey(e.getType()).toString()).collect(Collectors.toSet());
            StructureTemplate in = new StructureTemplate();
            in.fillFromWorld(level, o, new BlockPos(W, H, W), true, Blocks.STRUCTURE_VOID);
            CompoundTag t = in.save(new CompoundTag());
            t.getList("entities", 10).removeIf(x -> !kinds.contains(((CompoundTag) x).getCompound("nbt").getString("id")));
            h.put("in", t);
            // On the disk before the ground is empty: a crash may leave a house too many, never one too few.
            Temp.of(p.server).setDirty();
            p.server.overworld().getDataStorage().save();
            things.forEach(Entity::discard);
            for (BlockPos c : BlockPos.betweenClosed(o, end)) {
                // Without its contents a furnace drops nothing and pays nothing.
                level.removeBlockEntity(c);
                level.setBlock(c, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
            }
        }
        Vec3 c = Vec3.atBottomCenterOf(o.offset(3, 0, 3));
        for (int i = 0; i < 5; i++) puff(level, c.add(0, i, 0), ParticleTypes.POOF, 8, 2 - i * .3, .04);
        sound(level, c, "sfx.paper", 1.4f, .7f);
        sound(level, c, "sfx.pop", 1.2f, .8f);
        word(level, c.add(0, 2, 0), "FOLD, FOLD, FOLD!", GOLD, 1.6f);
        boolean far = level != p.level() || p.blockPosition().distSqr(o) > 900;
        tell(p, far ? "It is in your pocket. It is a little out of breath." : "Everything is still in it. Even the crumbs.");
        return true;
    }

    private static Rotation turn(Direction from, Direction to) {
        if (from == null) return Rotation.NONE;
        for (Rotation r : Rotation.values()) if (r.rotate(from) == to) return r;
        return Rotation.NONE;
    }

    /** Drawn with the front to the south. */
    private static void first(ServerLevel level, BlockPos o, Direction front) {
        Rotation r = turn(Direction.SOUTH, front);
        BlockState plank = Blocks.SPRUCE_PLANKS.defaultBlockState(), log = Blocks.STRIPPED_OAK_LOG.defaultBlockState(), wall = Blocks.WHITE_TERRACOTTA.defaultBlockState(), glass = Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
        BlockState roofN = Blocks.BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH), roofS = roofN.setValue(StairBlock.FACING, Direction.NORTH);
        for (int x = 0; x < 7; x++) for (int z = 0; z < 6; z++) {
            set(level, o, r, x, 0, z, plank);
            boolean ex = x == 0 || x == 6, ez = z == 0 || z == 5;
            if (ex || ez) for (int y = 1; y < 4; y++) set(level, o, r, x, y, z, ex && ez ? log : y == 2 && (ez ? x == 1 || x == 5 : z == 2 || z == 3) ? glass : wall);
        }
        for (int i = 0; i < 3; i++) for (int x = 0; x < 7; x++) {
            set(level, o, r, x, 4 + i, i, roofN);
            set(level, o, r, x, 4 + i, 5 - i, roofS);
            if (x == 0 || x == 6) for (int z = i + 1; z < 5 - i; z++) set(level, o, r, x, 4 + i, z, i == 0 && (z == 2 || z == 3) ? glass : wall);
        }
        BlockState door = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
        set(level, o, r, 3, 1, 5, door);
        set(level, o, r, 3, 2, 5, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        for (int x = 2; x < 5; x++) set(level, o, r, x, 0, 6, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
        set(level, o, r, 0, 0, 6, Blocks.POTTED_POPPY.defaultBlockState());
        set(level, o, r, 6, 0, 6, Blocks.POTTED_CORNFLOWER.defaultBlockState());
        BlockState bed = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH);
        set(level, o, r, 5, 1, 2, bed);
        set(level, o, r, 5, 1, 1, bed.setValue(BedBlock.PART, BedPart.HEAD));
        set(level, o, r, 1, 1, 1, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH));
        set(level, o, r, 2, 1, 1, Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.SOUTH));
        set(level, o, r, 3, 1, 1, Blocks.CRAFTING_TABLE.defaultBlockState());
        set(level, o, r, 1, 1, 4, Blocks.BOOKSHELF.defaultBlockState());
        set(level, o, r, 1, 2, 4, Blocks.LANTERN.defaultBlockState());
        set(level, o, r, 5, 1, 4, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        for (int x = 2; x < 5; x++) for (int z = 2; z < 4; z++) set(level, o, r, x, 1, z, Blocks.RED_CARPET.defaultBlockState());
        for (int x = 1; x < 6; x++) set(level, o, r, x, 4, 1, Blocks.AIR.defaultBlockState());
        set(level, o, r, 3, 5, 2, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    private static void set(ServerLevel level, BlockPos o, Rotation r, int x, int y, int z, BlockState s) {
        level.setBlock(StructureTemplate.transform(new BlockPos(x, y, z), Mirror.NONE, r, new BlockPos(3, 0, 3)).offset(o), s.rotate(r), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }
}
