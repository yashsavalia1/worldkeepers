package dev.worldkeepers.worlds;

import dev.worldkeepers.core.Facts;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.math.BigInteger;
import java.util.*;

/**
 * The first road, from the city over the survey marker to the Turnaround, is lit all the way: whoever stays between the lamps is on the right way.
 * They are put up when the land is there and not when it is made, so worlds that are older get them too. Each one once: a lamp somebody takes away stays away.
 */
public final class RoadLamps {
    private static final String FACT = "firstmark:road_lamps", DARK = "firstmark:road_lamps_dark";
    private static final double APART = 10;
    private static List<Vec3> way;
    /** Where the road is, and the direction to its left, for each lamp. */
    private static List<Vec3[]> spots = List.of();
    private static BigInteger done = BigInteger.ZERO, seen = BigInteger.ZERO;

    private RoadLamps() {}

    static void init() {
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> way = null);
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (s.getTickCount() % 20 == 7 && !s.overworld().players().isEmpty()) tick(s);
        });
    }

    /** Empty until the roads are ready, and in a flat world. */
    public static List<Vec3> way(MinecraftServer s) {
        if (way != null) return way;
        List<List<Vec3>> roads = WorldSystem.roads(s, "firstmark");
        BlockPos gate = WorldSystem.find(s, "firstmark:gate_marker");
        WorldSystem.Site marker = WorldSystem.site(s, "firstmark:survey_marker"), end = WorldSystem.site(s, "firstmark:turnaround");
        if (roads.isEmpty() || gate == null || marker == null || end == null) return List.of();
        List<Vec3> out = new ArrayList<>(join(roads, Vec3.atCenterOf(gate), Vec3.atCenterOf(marker.center())));
        out.addAll(join(roads, Vec3.atCenterOf(marker.center()), Vec3.atCenterOf(end.center())));
        spots = new ArrayList<>();
        double left = 0;
        for (int i = 1; i < out.size(); i++) {
            Vec3 a = out.get(i - 1), d = out.get(i).subtract(a);
            double l = d.horizontalDistance();
            // Between the two halves lies the marker itself.
            if (l < .1 || l > 20) continue;
            for (; left < l; left += APART) spots.add(new Vec3[]{a.add(d.scale(left / l)), new Vec3(-d.z / l, 0, d.x / l)});
            left -= l;
        }
        done = bits(s, FACT);
        seen = bits(s, DARK);
        return way = List.copyOf(out);
    }

    private static BigInteger bits(MinecraftServer s, String fact) {
        String old = Facts.get(s, fact);
        return old.matches("[0-9a-z]+") && !old.equals(Facts.UNKNOWN) ? new BigInteger(old, 36) : BigInteger.ZERO;
    }

    /** The shortest way over the roads: along each one, and across where two come together. */
    private static List<Vec3> join(List<List<Vec3>> roads, Vec3 from, Vec3 to) {
        List<Vec3> all = new ArrayList<>();
        BitSet begins = new BitSet();
        double reach = from.distanceTo(to) + 250;
        for (List<Vec3> w : roads) {
            begins.set(all.size());
            for (Vec3 v : w) if (v.distanceTo(from) < reach) all.add(v);
        }
        int n = all.size(), a = 0, b = 0;
        if (n == 0) return List.of();
        double[] far = new double[n];
        int[] back = new int[n];
        Arrays.fill(far, 1e9);
        Arrays.fill(back, -1);
        for (int i = 0; i < n; i++) {
            if (all.get(i).distanceToSqr(from) < all.get(a).distanceToSqr(from)) a = i;
            if (all.get(i).distanceToSqr(to) < all.get(b).distanceToSqr(to)) b = i;
        }
        far[a] = 0;
        PriorityQueue<double[]> next = new PriorityQueue<>(Comparator.comparingDouble(x -> x[1]));
        next.add(new double[]{a, 0});
        while (!next.isEmpty()) {
            double[] x = next.poll();
            int i = (int) x[0];
            if (i == b) break;
            if (x[1] > far[i]) continue;
            for (int k = 0; k < n; k++) {
                double d = all.get(i).distanceTo(all.get(k));
                boolean follows = Math.abs(i - k) == 1 && !begins.get(Math.max(i, k)) && d < 40;
                if (!follows && d > 12 || far[i] + d >= far[k]) continue;
                far[k] = far[i] + d;
                back[k] = i;
                next.add(new double[]{k, far[k]});
            }
        }
        LinkedList<Vec3> out = new LinkedList<>();
        for (int i = b; i >= 0; i = back[i]) out.addFirst(all.get(i));
        return out;
    }

    private static void tick(MinecraftServer s) {
        if (way(s).isEmpty()) return;
        BigInteger before = done, looked = seen;
        for (int i = 0; i < spots.size(); i++) {
            if (before.testBit(i) && !seen.testBit(i) && look(s.overworld(), spots.get(i))) seen = seen.setBit(i);
            if (!done.testBit(i) && put(s.overworld(), spots.get(i), i)) done = done.setBit(i);
        }
        if (!done.equals(before)) Facts.set(s, FACT, done.toString(36));
        if (!seen.equals(looked)) Facts.set(s, DARK, seen.toString(36));
    }

    /** Where no post can stand, in a tunnel or on bare rock, the road is still dark: a lantern under the roof, or a lamp on the edge. False while the land is not there yet. */
    private static boolean look(ServerLevel level, Vec3[] spot) {
        BlockPos mid = BlockPos.containing(spot[0]);
        if (!level.hasChunksAt(mid.offset(-9, 0, -9), mid.offset(9, 0, 9))) return false;
        if (WorldSystem.siteAt(level, mid, 3) != null) return true;
        BlockPos on = floor(level, mid);
        if (level.getBrightness(LightLayer.BLOCK, on) > 3) return true;
        for (int k = 4; k < 10; k++) {
            if (level.isEmptyBlock(on.above(k))) continue;
            if (level.getBlockState(on.above(k)).isFaceSturdy(level, on.above(k), Direction.DOWN) && level.isEmptyBlock(on.above(k - 1)))
                level.setBlockAndUpdate(on.above(k - 1), Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
            return true;
        }
        for (int side : new int[]{3, -3, 2, -2}) {
            BlockPos at = floor(level, BlockPos.containing(spot[0].add(spot[1].scale(side))));
            if (Math.abs(at.getY() - on.getY()) > 2 || !free(level, at) || !level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP)) continue;
            level.setBlockAndUpdate(at, Firstmark.block("firstmark:brass_lamp"));
            return true;
        }
        return true;
    }

    /** The first free block above the road, whatever hangs over it. */
    private static BlockPos floor(ServerLevel level, BlockPos road) {
        BlockPos at = road.above(4);
        for (int k = 0; k < 9 && level.getBlockState(at.below()).getCollisionShape(level, at.below()).isEmpty(); k++) at = at.below();
        return at;
    }

    /** False while the land is not there yet. */
    private static boolean put(ServerLevel level, Vec3[] spot, int n) {
        BlockPos mid = BlockPos.containing(spot[0]);
        if (!level.hasChunksAt(mid.offset(-9, 0, -9), mid.offset(9, 0, 9))) return false;
        if (WorldSystem.siteAt(level, mid, 3) != null) return true;
        Block lamp = Firstmark.block("firstmark:brass_lamp").getBlock();
        for (BlockPos p : BlockPos.betweenClosed(mid.offset(-5, -1, -5), mid.offset(5, 6, 5))) if (level.getBlockState(p).is(lamp)) return true;
        Vec3 on = new Vec3(spot[1].z, 0, -spot[1].x);
        for (int i = 0; i < 20; i++) {
            // First beside the point itself, on either side, then up to four blocks before and behind it.
            double side = ((i + n) % 2 == 0 ? 1 : -1) * (i / 2 % 2 == 0 ? 4 : 5), along = (i / 4 + 1) / 2 * (i / 4 % 2 == 0 ? 2 : -2);
            BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(spot[0].add(spot[1].scale(side)).add(on.scale(along))));
            BlockState under = level.getBlockState(at.below());
            // On natural ground only, never on what somebody has built.
            if (Math.abs(at.getY() - spot[0].y) > 3 || !(under.is(BlockTags.DIRT) || under.is(BlockTags.SAND) || under.is(BlockTags.BASE_STONE_OVERWORLD) || under.is(Blocks.GRAVEL)) || !free(level, at)) continue;
            String[] post = {"road_cobble_wall", "oak_frame", "oak_frame", "brass_lamp"};
            for (int k = 0; k < 4; k++) level.setBlock(at.above(k), Firstmark.block("firstmark:" + post[k]), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            return true;
        }
        return true;
    }

    private static boolean free(ServerLevel level, BlockPos at) {
        for (int k = 0; k < 4; k++) if (!level.getBlockState(at.above(k)).canBeReplaced() || !level.getFluidState(at.above(k)).isEmpty()) return false;
        return true;
    }
}
