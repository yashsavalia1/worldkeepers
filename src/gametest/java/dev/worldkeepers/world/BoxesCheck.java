package dev.worldkeepers.world;

import com.google.gson.JsonObject;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.world.WorldSystem.Site;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.*;
import java.util.function.Function;

/** What the tests of the small finds need from inside this package. */
public final class BoxesCheck {
    private static final BlockPos HUB = new BlockPos(0, 100, 0);

    private BoxesCheck() {}

    public static List<String> builds(String ns) {
        return Content.objects(Content.file(ns), "builds").stream().map((JsonObject b) -> Content.str(b, "id", "")).toList();
    }

    /** All a building gives together: boxes, boxes with something, then the things. */
    public static Map<String, Integer> all(String id, String ns, long seed) {
        Build b = Build.get(id);
        Function<BlockPos, BlockState> world = p -> Objects.requireNonNullElse(b.at(p.subtract(HUB), Rotation.NONE), Blocks.AIR.defaultBlockState());
        BoundingBox in = b.box(HUB, Rotation.NONE);
        Map<String, Integer> out = new TreeMap<>();
        if (b.palette() == null || Arrays.stream(b.palette()).noneMatch(Boxes::box)) return out;
        for (BlockPos p : BlockPos.betweenClosed(in.minX(), in.minY(), in.minZ(), in.maxX(), in.maxY(), in.maxZ())) {
            if (!Boxes.box(world.apply(p))) continue;
            out.merge(" boxes", 1, Integer::sum);
            List<ItemStack> found = Boxes.things(world, p.immutable(), seed, ns, id);
            if (!found.isEmpty()) out.merge(" filled", 1, Integer::sum);
            for (ItemStack s : found) out.merge(BuiltInRegistries.ITEM.getKey(s.getItem()).toString(), s.getCount(), Integer::sum);
        }
        return out;
    }

    /** Opens every box of a Bandit Fort. */
    public static List<String> open(ServerLevel level, ServerPlayer p, Spread.Spot spot, StringBuilder says) {
        List<String> wrong = new ArrayList<>();
        Plan plan = Plan.of(level);
        int marked = 0, filled = 0, bare = 0, k = 0;
        for (Spread.Room r : spot.rooms()) for (BlockPos q : BlockPos.betweenClosed(r.box().minX(), r.box().minY(), r.box().minZ(), r.box().maxX(), r.box().maxY(), r.box().maxZ())) {
            BlockPos at = q.immutable();
            if (!Boxes.box(level.getBlockState(at)) || !(level.getBlockEntity(at) instanceof Container c) || plan.done.contains("box@" + at.asLong())) continue;
            if (spot.mark(at) != null) {
                marked++;
                Boxes.look(p, at);
                if (!c.isEmpty()) wrong.add("the dungeon's own chest at " + at + " was filled");
                continue;
            }
            switch (k++ % 5) {
                case 0 -> { // put there by a player
                    plan.placed.add(at.asLong());
                    Boxes.look(p, at);
                    if (!c.isEmpty()) wrong.add("a player's box at " + at + " was filled");
                    plan.placed.remove(at.asLong());
                }
                case 1 -> { // used as storage
                    c.setItem(3, new ItemStack(Items.DIAMOND, 2));
                    Boxes.look(p, at);
                    if (c.countItem(Items.DIAMOND) != 2 || java.util.stream.IntStream.range(0, c.getContainerSize()).filter(i -> !c.getItem(i).isEmpty()).count() != 1) wrong.add("storage at " + at + " was touched");
                    c.clearContent();
                    Boxes.look(p, at);
                    if (!c.isEmpty()) wrong.add("storage at " + at + " was filled later");
                }
                default -> {
                    Boxes.look(p, at);
                    if (c.isEmpty()) bare++;
                    else filled++;
                    c.clearContent();
                    Boxes.look(p, at);
                    if (!c.isEmpty()) wrong.add(at + " was filled twice");
                }
            }
        }
        BlockPos far = spot.at().above(60);
        level.setBlockAndUpdate(far, Blocks.CHEST.defaultBlockState());
        plan.placed.remove(far.asLong());
        for (int i = 0; i < 20; i++) Boxes.look(p, far);
        if (!((Container) level.getBlockEntity(far)).isEmpty() || plan.done.contains("box@" + far.asLong())) wrong.add("a chest no drawing knows was filled");
        says.append(marked).append(" chests of the dungeon, ").append(filled).append(" boxes with something, ").append(bare).append(" without");
        if (marked == 0 || filled == 0 || bare == 0) wrong.add("too few boxes to tell: " + says);
        return wrong;
    }

    /** The garden comes into a town that stands already, around what a player did there, and its plants come back. */
    public static List<String> garden(ServerLevel level, BlockPos at) {
        List<String> wrong = new ArrayList<>();
        String id = "firstmark:town";
        Build now = Build.get(id);
        Mend mend = Mend.get(id);
        if (Mend.hash(id).isEmpty() || mend == null) return List.of("the town has no repairs");
        Site site = new Site("check:town", "check", new JsonObject(), at, Rotation.NONE, now.box(at, Rotation.NONE));
        Plan plan = new Plan();
        plan.level = level;
        plan.ns = "check";
        plan.places = List.of(new Plan.Place(site, now, null, null));
        List<BlockPos> canes = now.marks.stream().filter(m -> m.key().equals("find:sugar_cane")).map(m -> Plan.at(site, m)).toList();
        BlockPos a = canes.getFirst(), o = canes.getLast();
        now.stamp(at, Rotation.NONE, a.getX() - 2, a.getZ() - 2, o.getX() + 2, o.getZ() + 2, (x, y, z, s) -> level.setBlock(new BlockPos(x, y, z), s, Changes.QUIET));
        // As it was in 0.4.1: lawn. Grass has grown on some of it since.
        for (int y = 3; y >= 0; y--) for (int x = a.getX(); x <= o.getX(); x++) for (int z = a.getZ(); z <= o.getZ(); z++)
            level.setBlock(new BlockPos(x, a.getY() - 1 + y, z), (y == 0 ? Blocks.GRASS_BLOCK : y == 1 && x == a.getX() + 1 ? Blocks.SHORT_GRASS : Blocks.AIR).defaultBlockState(), Changes.QUIET);
        BlockPos mine = canes.get(4), hole = canes.get(8).below();
        level.setBlock(mine, Blocks.CHEST.defaultBlockState(), Changes.QUIET);
        plan.placed.add(mine.asLong());
        ((Container) level.getBlockEntity(mine)).setItem(0, new ItemStack(Items.DIAMOND, 5));
        plan.add("check:town", "mend", id + "#" + Mend.hash(id));
        for (int i = 0; i < 9 && Changes.behind(plan, plan.places.getFirst(), plan.logs.get("check:town"), net.minecraft.world.level.ChunkPos.asLong(a)); i++) {
            Changes.begin(plan, plan.places.getFirst(), plan.logs.get("check:town"));
            while (Mend.busy(plan)) Mend.tick(plan);
        }
        if (!(level.getBlockEntity(mine) instanceof Container c) || c.countItem(Items.DIAMOND) != 5) wrong.add("the player's chest is gone");
        long grown = canes.stream().filter(p -> level.getBlockState(p).is(Blocks.SUGAR_CANE)).count();
        if (grown != 11) wrong.add(grown + " plants instead of 11 and a chest");
        if (!level.getBlockState(a.south().below()).getFluidState().isSource()) wrong.add("no water, but " + level.getBlockState(a.south().below()));
        // Cut all, dig one hole, look again a few minutes later.
        for (BlockPos p : canes) if (!p.equals(mine)) for (int y = 2; y >= 0; y--) level.setBlock(p.above(y), Blocks.AIR.defaultBlockState(), Changes.QUIET);
        level.setBlock(hole, Blocks.COBBLESTONE.defaultBlockState(), Changes.QUIET);
        for (int i = 0; i < 200; i++) Changes.regrow(plan);
        grown = canes.stream().filter(p -> level.getBlockState(p).is(Blocks.SUGAR_CANE)).count();
        if (grown != 10 || !level.getBlockState(hole).is(Blocks.COBBLESTONE)) wrong.add(grown + " plants came back instead of 10");
        return wrong;
    }
}
