package dev.worldkeepers.world;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.world.Plan.Place;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;

import java.util.*;

/** Puts ores, plants, small things and buildings into one chunk. Never writes outside of it, so the order of chunks does not matter. */
final class Decor {
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private final Plan plan;
    private final Terrain terrain;
    private final WorldGenLevel level;
    private final ChunkAccess chunk;
    /** This chunk in the normal half, and how far to the right it really lies. */
    private final int x0, z0, shift;
    private final boolean mirrored;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    Decor(Plan plan, Terrain terrain, WorldGenLevel level, ChunkAccess chunk) {
        this.plan = plan;
        this.terrain = terrain;
        this.level = level;
        this.chunk = chunk;
        mirrored = !plan.wild && terrain.mirrored(chunk.getPos().getMinBlockX());
        shift = mirrored ? terrain.mirror : 0;
        x0 = chunk.getPos().getMinBlockX() - shift;
        z0 = chunk.getPos().getMinBlockZ();
    }

    void run() {
        List<Place> near = plan.near(x0, z0, x0 + 15, z0 + 15);
        List<Pad> pads = Plan.pads(near);
        Roads.Near around = new Roads.Near(pads, plan.roads().chunk(x0 >> 4, z0 >> 4));
        if (plan.wild) blend(around);
        for (String ns : plan.wild ? List.of("firstmark", Worldkeepers.ID) : List.of(plan.ns)) ores(ns);
        if (!around.ways().isEmpty()) road(around);
        prefabs();
        for (Place p : near) {
            Build b = mirrored ? p.mirror() : p.build();
            if (b == null) continue;
            BlockPos at = p.site().center().east(shift);
            stamp(b, at, p.site().rotation());
            String save = Content.str(p.site().json(), "save", "");
            if (!save.isEmpty() && !save.equals(plan.fixed.put(p.site().id(), save))) plan.setDirty();
            if (!plan.places.contains(p) && !p.site().json().has("spot")) marks(b, at, p.site().rotation());
        }
        if (!pads.isEmpty()) dress(around);
        plants(around);
        lamps();
        if (!plan.wild) for (int[] at : terrain.falls(x0, z0)) fall(at[0], at[1], around);
    }

    private void fall(int x, int z, Roads.Near around) {
        Terrain.Column c = terrain.column(x + shift, z, around);
        if (c.hung > 3 || c.spans <= c.hung || c.ground == Land.NONE) return;
        int from = c.lo[c.hung], foot = c.ground;
        BlockState falling = Blocks.WATER.defaultBlockState().setValue(net.minecraft.world.level.block.LiquidBlock.LEVEL, 8);
        for (int i = 0; i < 2; i++) for (int k = 0; k < 2; k++) {
            if (!inside(x + i, z + k)) continue;
            Terrain.Column o = terrain.column(x + i + shift, z + k, around);
            if (o.hung > 3 || o.spans <= o.hung) continue;
            int y = o.lo[o.hung];
            set(x + i + shift, y + 1, z + k, Blocks.WATER.defaultBlockState());
            for (; y > o.ground; y--) set(x + i + shift, y, z + k, falling);
        }
        for (int i = -2; i <= 3; i++) for (int k = -2; k <= 3; k++) if (inside(x + i, z + k) && (i - .5) * (i - .5) + (k - .5) * (k - .5) < 7 && terrain.column(x + i + shift, z + k, around).ground == foot) set(x + i + shift, foot, z + k, Blocks.WATER.defaultBlockState());
    }

    private void set(int x, int y, int z, BlockState state) {
        level.setBlock(pos.set(x, y, z), state, 2);
    }

    private BlockState get(int x, int y, int z) {
        return chunk.getBlockState(pos.set(x, y, z));
    }

    private boolean inside(int x, int z) {
        return x >> 4 == x0 >> 4 && z >> 4 == z0 >> 4;
    }

    private static SplittableRandom random(long seed, int x, int z, int salt) {
        return new SplittableRandom(Rnd.hash(seed, x, z, salt));
    }

    // ------------------------------------------------------------ buildings

    /** Lowest blocks grow downwards until they meet the ground. Lawns end in a ragged line, not where the plan ends. */
    private void stamp(Build b, BlockPos at, Rotation r) {
        int[] last = {Integer.MIN_VALUE, 0, 0};
        int cx = x0 + shift;
        Rotation back = Build.back(r);
        b.stamp(at, r, cx, z0, cx + 15, z0 + 15, (x, y, z, s) -> {
            if (y >= chunk.getMaxBuildHeight() || y < chunk.getMinBuildHeight()) return;
            if (last[0] != x || last[1] != z) {
                last[0] = x;
                last[1] = z;
                BlockPos p = Build.turn(x - at.getX(), 0, z - at.getZ(), back);
                int u = p.getX() + b.bx, v = p.getZ() + b.bz;
                last[2] = !b.made() && b.radius() > 12 && b.foot().what(u, v) == Foot.LAWN && -b.foot().distance(u, v) < 1.2 + 2.6 * Rnd.unit(Rnd.hash(7, x >> 1, z >> 1, 21)) + 1.6 * Rnd.unit(Rnd.hash(7, x, z, 22)) ? 1 : 0;
                if (last[2] == 0 && s.canOcclude() && Math.abs(y - at.getY()) < 3) {
                    int d = y - 1;
                    while (d > y - 28 && d > chunk.getMinBuildHeight() && loose(get(x, d, z))) d--;
                    if (d > y - 28 && d > chunk.getMinBuildHeight()) for (int f = y - 1; f > d; f--) set(x, f, z, s);
                }
            }
            if (last[2] == 1 && y <= at.getY() && y > at.getY() - 5 && s.canOcclude() && !loose(get(x, y, z))) return;
            set(x, y, z, s);
        });
    }

    private static boolean loose(BlockState s) {
        return s.isAir() || !s.getFluidState().isEmpty() || s.canBeReplaced();
    }

    private void marks(Build b, BlockPos at, Rotation r) {
        for (Build.Mark m : b.marks) {
            BlockPos p = at.offset(Build.turn(m.at().getX(), m.at().getY(), m.at().getZ(), r));
            if (!inside(p.getX() - shift, p.getZ())) continue;
            plan.loose.put(p, new Plan.Loose(m.key(), b.id, r));
            plan.setDirty();
        }
    }

    // ------------------------------------------------------------ the Overworld's ground

    private void blend(Roads.Near around) {
        if (around.pads().isEmpty() && around.ways().isEmpty()) return;
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) {
            double t = 0;
            for (Pad p : around.pads()) if (!p.roof) t = Math.max(t, 1 - p.distance(x, z) / p.blend);
            Roads.Hit road = Roads.hit(around.ways(), x, z);
            double way = road == null || road.bridge() ? 0 : Terrain.road(road.d()) * (1 - Math.max(0, t));
            if (t <= 0 && way <= 0) continue;
            int g = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x & 15, z & 15);
            double level = Terrain.level(around.pads(), x, z, g);
            if (way > 0 && level - road.y() > DEEP) way = 0;
            int to = (int) Math.round(way > 0 ? level + (road.y() - level) * way : level);
            BlockState above = get(x, g + 1, z);
            boolean flooded = !above.getFluidState().isEmpty();
            BlockState top = get(x, g, z), under = get(x, g - 3, z);
            if (to == g && !flooded) continue;
            if (Math.abs(to - g) == 1 && t < .9 && !loose(above)) continue;
            if (flooded || top.is(BlockTags.SAND) || top.is(Blocks.GRAVEL) || !top.canOcclude()) top = Blocks.GRASS_BLOCK.defaultBlockState();
            if (!under.canOcclude() || under.is(BlockTags.SAND) || under.is(Blocks.GRAVEL)) under = Blocks.DIRT.defaultBlockState();
            if (flooded && to < plan.land.wet() && t < 1) {
                for (int y = g + 1; y <= to; y++) set(x, y, z, Blocks.GRAVEL.defaultBlockState());
                continue;
            }
            // Where the wide slope is steep, rock shows instead of a wall of earth.
            boolean steep = false;
            for (int[] o : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) steep |= Math.abs(Terrain.level(around.pads(), x + o[0], z + o[1], g) - level) > 1.3;
            if (steep) {
                long h = Rnd.hash(3, x, z, 1) & 7;
                top = (h < 3 ? Blocks.STONE : h < 5 ? Blocks.ANDESITE : h == 5 ? Blocks.MOSSY_COBBLESTONE : Blocks.GRASS_BLOCK).defaultBlockState();
                under = Blocks.STONE.defaultBlockState();
            }
            BlockState plant = !flooded && !above.isAir() && loose(above) ? above : null;
            for (int y = Math.max(g + 2, chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x & 15, z & 15)); y > to; y--) if (!get(x, y, z).isAir()) set(x, y, z, AIR);
            for (int y = Math.min(g, to - 1); y < to; y++) set(x, y, z, under);
            // A cave or ravine below must not swallow the building.
            if (t >= 1) for (int y = to - 1; y > to - 6; y--) if (loose(get(x, y, z))) set(x, y, z, under);
            set(x, to, z, top);
            if (plant != null && !steep && !plant.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) set(x, to + 1, z, plant);
        }
    }

    // ------------------------------------------------------------ roads and edges

    /** The top block of the ground once buildings and roads have shaped it. x in the normal half. */
    private int surface(int x, int z, Roads.Near around) {
        if (!plan.wild) {
            Terrain.Column c = terrain.column(x + shift, z, around);
            return c.torn > .3 ? Land.NONE : c.ground;
        }
        int y = Math.min(chunk.getMaxBuildHeight() - 2, chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x & 15, z & 15) + 24);
        while (y > chunk.getMinBuildHeight() && (loose(get(x, y, z)) || !get(x, y, z).canOcclude() || get(x, y, z).is(BlockTags.LOGS) || get(x, y, z).is(BlockTags.LEAVES))) y--;
        return y;
    }

    private static BlockState block(String id, BlockState or) {
        Block b = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(id)).orElse(null);
        return b == null ? or : b.defaultBlockState();
    }

    /** From the worn middle to the edge. */
    private BlockState[] paving(int zone) {
        JsonObject z = zone < 0 ? new JsonObject() : terrain.zones[zone].json(), gen = Content.obj(Content.world(plan.ns), "gen");
        List<String> own = Content.list(z, "road").isEmpty() ? Content.strings(gen, "road") : Content.strings(z, "road");
        if (!own.isEmpty()) return own.stream().map(Build::state).toArray(BlockState[]::new);
        BlockState gravel = Blocks.GRAVEL.defaultBlockState();
        if (plan.wild) return new BlockState[]{Blocks.DIRT_PATH.defaultBlockState(), gravel, block("firstmark:road_cobble", Blocks.COBBLESTONE.defaultBlockState())};
        Terrain.Zone o = terrain.zones[zone];
        List<BlockState> out = new ArrayList<>();
        for (BlockState s : new BlockState[]{o.under(), o.stone(), terrain.stone, gravel}) if (s.getBlock() != o.top().getBlock() && !out.contains(s) && out.size() < 3) out.add(s);
        return out.toArray(BlockState[]::new);
    }

    /** Deeper cuts than this become tunnels. */
    static final int DEEP = 9;

    private void road(Roads.Near around) {
        boolean dry = plan.land.wet() == Land.NONE || terrain.fluid != null && !terrain.fluid.is(Blocks.WATER);
        if (plan.wild) dry = false;
        WorldSystem.Paver paver = WorldSystem.PAVERS.get(plan.ns);
        BlockState deck = (dry ? Blocks.POLISHED_DEEPSLATE : Blocks.SPRUCE_PLANKS).defaultBlockState(), rail = (dry ? Blocks.POLISHED_DEEPSLATE_WALL : Blocks.SPRUCE_FENCE).defaultBlockState(), leg = (dry ? Blocks.DEEPSLATE_BRICKS : Blocks.STRIPPED_SPRUCE_LOG).defaultBlockState();
        for (int x = x0; x < x0 + 16; x++) for (int z = z0; z < z0 + 16; z++) {
            Roads.Hit h = Roads.hit(around.ways(), x, z);
            if (h == null || h.d() > Roads.HALF + 2) continue;
            int px = x, pz = z;
            if (around.pads().stream().anyMatch(p -> p.what(px, pz) != Foot.FREE)) continue;
            int y = surface(x, z, around), at = (int) Math.floor(h.y());
            if (y == Land.NONE) continue;
            // Beside a bridge nothing has lowered the ground, so a bank in its way is cut free.
            boolean over = h.bridge() && at > y, under = y - at > (h.bridge() ? 0 : DEEP - 1);
            if (under) {
                if (h.d() > 3.6) continue;
                for (int k = 1; k < (h.d() > 2.8 ? 5 : 6); k++) set(x + shift, at + k, z, AIR);
                if (y - at > 5 && h.d() < .7 && (int) h.along() % 11 == 0) set(x + shift, at + 5, z, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
                y = at;
            }
            if (paver != null && paver.column(level, x + shift, over ? at : y, z, h.side(), h.along(), Math.hypot(x - plan.hub.getX(), z - plan.hub.getZ()), over)) continue;
            if (over) {
                boolean edge = h.d() > Roads.HALF + .1;
                if (h.d() > Roads.HALF + 1.1) continue;
                set(x + shift, at, z, deck);
                for (int k = 1; k < 5; k++) if (!get(x + shift, at + k, z).isAir()) set(x + shift, at + k, z, AIR);
                if (edge) level.setBlock(pos.set(x + shift, at + 1, z), Block.updateFromNeighbourShapes(rail, level, pos.immutable()), 2);
                if (edge && (int) h.along() % 9 < 2) for (int k = at - 1; k > at - 60 && loose(get(x + shift, k, z)); k--) set(x + shift, k, z, leg);
                continue;
            }
            double rough = Rnd.unit(Rnd.hash(11, x, z, 5));
            if (h.d() > Roads.HALF + rough * 1.4 - .5) continue;
            if (y < plan.land.wet() && plan.land.wet() != Land.NONE) continue;
            BlockState[] pave = paving(plan.wild ? -1 : terrain.column(x + shift, z, around).zone);
            if (pave.length == 0) continue;
            double worn = h.d() / (Roads.HALF + .6) + (rough - .5) * .7 + .25 * Math.sin(x * .13 + z * .21);
            set(x + shift, y, z, pave[(int) Math.clamp(worn * pave.length, 0, pave.length - 1)]);
            if (plan.wild && !under) for (int k = 1; k < 4; k++) if (loose(get(x, y + k, z)) && !get(x, y + k, z).isAir()) set(x, y + k, z, AIR);
        }
    }

    private void lamps() {
        for (Roads.Post post : plan.roads().posts.getOrDefault(net.minecraft.world.level.ChunkPos.asLong(x0 >> 4, z0 >> 4), List.of())) {
            BlockPos p = post.at();
            Roads.Near around = new Roads.Near(Plan.pads(plan.near(p.getX(), p.getZ(), p.getX(), p.getZ())), plan.roads().chunk(x0 >> 4, z0 >> 4));
            int y = surface(p.getX(), p.getZ(), around), x = p.getX() + shift, z = p.getZ();
            if (y == Land.NONE || y <= plan.land.wet() || !loose(get(x, y + 1, z)) || !loose(get(x, y + 2, z)) || !loose(get(x, y + 3, z))) continue;
            WorldSystem.Paver paver = WorldSystem.PAVERS.get(plan.ns);
            if (paver != null) {
                paver.post(level, new BlockPos(x, y, z), post.index(), post.dx(), post.dz(), Math.hypot(p.getX() - plan.hub.getX(), p.getZ() - plan.hub.getZ()));
                continue;
            }
            set(x, y + 1, z, (plan.wild ? Blocks.COBBLESTONE_WALL : Blocks.POLISHED_BLACKSTONE_BRICK_WALL).defaultBlockState());
            set(x, y + 2, z, (plan.wild ? Blocks.OAK_FENCE : Blocks.POLISHED_BLACKSTONE_BRICK_WALL).defaultBlockState());
            set(x, y + 3, z, Blocks.LANTERN.defaultBlockState());
        }
    }

    /** Leaves that grow here, taken from the zone's own trees. */
    private BlockState leaf(int zone) {
        if (plan.wild) return Blocks.OAK_LEAVES.defaultBlockState();
        for (JsonObject s : Content.objects(terrain.zones[zone].json(), "scatter")) {
            Build b = Build.get(Content.str(s, "prefab", ""));
            if (b == null) continue;
            for (BlockState v : b.palette()) if (v.is(BlockTags.LEAVES) || v.getBlock() instanceof LeavesBlock) return v.getBlock().defaultBlockState();
        }
        return null;
    }

    /** Stones and bushes around a building, so that no lawn simply ends. */
    private void dress(Roads.Near around) {
        SplittableRandom r = random(terrain.seed(), x0 >> 4, z0 >> 4, 77);
        for (int n = 0; n < 9; n++) {
            int x = x0 + r.nextInt(1, 15), z = z0 + r.nextInt(1, 15), kind = r.nextInt(10);
            double d = 1e9;
            for (Pad p : around.pads()) if (!p.roof) d = Math.min(d, p.outline(x, z));
            if (d < 2.5 || d > 20 || r.nextDouble() < d / 24) continue;
            Roads.Hit h = Roads.hit(around.ways(), x, z);
            if (h != null && h.d() < Roads.HALF + 3) continue;
            int y = surface(x, z, around);
            if (y == Land.NONE || y <= plan.land.wet()) continue;
            BlockState on = get(x + shift, y, z);
            if (!on.canOcclude() || !loose(get(x + shift, y + 1, z)) || !get(x + shift, y + 1, z).getFluidState().isEmpty()) continue;
            int zone = plan.wild ? -1 : terrain.column(x + shift, z, around).zone;
            BlockState rock = plan.wild ? (r.nextInt(3) == 0 ? Blocks.MOSSY_COBBLESTONE : r.nextBoolean() ? Blocks.STONE : Blocks.ANDESITE).defaultBlockState() : terrain.zones[zone].stone(), leaf = kind < 6 ? leaf(zone) : null;
            if (leaf != null && leaf.hasProperty(BlockStateProperties.PERSISTENT)) leaf = leaf.setValue(BlockStateProperties.PERSISTENT, true);
            BlockState of = leaf == null ? rock : leaf;
            // An egg lying on its side, off the grid, so that no two stones look alike.
            double a = r.nextDouble() * Math.PI, ca = Math.cos(a), sa = Math.sin(a), long_ = .9 + r.nextDouble() * r.nextDouble() * 2, wide = Math.max(.7, long_ * (.55 + .3 * r.nextDouble())), tall = leaf == null ? wide * .9 : wide * 1.1, ox = r.nextDouble() * .8 - .4, oz = r.nextDouble() * .8 - .4;
            for (int i = -3; i <= 3; i++) for (int k = -3; k <= 3; k++) for (int j = 0; j <= 2; j++) {
                double u = (i + ox) * ca + (k + oz) * sa, v = (k + oz) * ca - (i + ox) * sa;
                if (u * u / (long_ * long_) + v * v / (wide * wide) + j * j / (tall * tall) > 1 || !inside(x + i, z + k)) continue;
                if (j == 0) {
                    int g = surface(x + i, z + k, around);
                    for (int f = Math.max(g + 1, y - 2); f <= y; f++) if (loose(get(x + i + shift, f, z + k))) set(x + i + shift, f, z + k, of);
                }
                if (loose(get(x + i + shift, y + 1 + j, z + k))) set(x + i + shift, y + 1 + j, z + k, of);
            }
        }
        if (!plan.wild) return;
        for (int n = 0; n < 70; n++) {
            int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16), kind = r.nextInt(12);
            double d = 1e9;
            for (Pad p : around.pads()) if (!p.roof) d = Math.min(d, p.outline(x, z));
            if (d > 26) continue;
            int y = surface(x, z, around);
            Block grow = kind < 7 ? Blocks.SHORT_GRASS : kind < 8 ? Blocks.FERN : kind == 8 ? Blocks.OXEYE_DAISY : kind == 9 ? Blocks.CORNFLOWER : kind == 10 ? Blocks.POPPY : Blocks.DANDELION;
            if (get(x, y, z).is(Blocks.GRASS_BLOCK)) plant(grow.defaultBlockState(), x, y + 1, z, false, Set.of(), r);
        }
    }

    // ------------------------------------------------------------ ores

    private void ores(String ns) {
        int salt = 300;
        for (JsonObject b : Content.objects(Content.file(ns), "blocks")) {
            var ore = Content.list(b, "ore");
            if (ore.size() < 4) continue;
            SplittableRandom r = random(terrain.seed(), x0 >> 4, z0 >> 4, salt++);
            BlockState state = Build.state(Content.str(b, "id", ""));
            int low = Math.max(chunk.getMinBuildHeight() + 1, ore.get(1).getAsInt()), high = Math.max(low + 1, ore.get(2).getAsInt());
            double veins = ore.get(3).getAsDouble();
            List<String> in = Content.strings(b, "ore_in");
            if (Content.flag(b, "ore_dream", false) && !mirrored) continue;
            for (int i = 0; i < (int) veins + (r.nextDouble() < veins % 1 ? 1 : 0); i++) {
                int x = r.nextInt(2, 14), y = r.nextInt(low, high), z = r.nextInt(2, 14);
                for (int k = r.nextInt(3, 9); k > 0; k--) {
                    if (natural(get(x0 + shift + x, y, z0 + z)) && (in.isEmpty() || in.contains(zone(x0 + shift + x, y, z0 + z)))) set(x0 + shift + x, y, z0 + z, state);
                    switch (r.nextInt(6)) {
                        case 0 -> x = Math.min(15, x + 1);
                        case 1 -> x = Math.max(0, x - 1);
                        case 2 -> z = Math.min(15, z + 1);
                        case 3 -> z = Math.max(0, z - 1);
                        case 4 -> y++;
                        default -> y--;
                    }
                }
            }
        }
    }

    private String zone(int x, int y, int z) {
        int i = terrain.zoneIndex(x, y, z);
        return i < 0 ? "" : terrain.zones[i].id();
    }

    private boolean natural(BlockState s) {
        if (plan.wild) return s.is(BlockTags.BASE_STONE_OVERWORLD);
        if (s == terrain.stone || s == terrain.deep) return true;
        for (Terrain.Zone z : terrain.zones) if (s == z.stone()) return true;
        return false;
    }

    // ------------------------------------------------------------ scatter

    private record Spot(int y, boolean down) {}

    /** The place for a thing at this column: on the ground, or under a ceiling. */
    private Spot spot(int x, int z, String where, Roads.Near pads, SplittableRandom r, int zone) {
        if (plan.wild) {
            int g = plan.land.ground(x, z);
            return g < plan.land.wet() || terrain.zoneIndex(x, g, z) != zone ? null : new Spot(g, false);
        }
        Terrain.Column c = terrain.column(x + shift, z, pads);
        if (c.spans == 0 || c.torn > .5) return null;
        boolean roof = where.equals("roof") || where.equals("any") && r.nextInt(3) == 0;
        int y;
        if (roof) {
            if (c.roof == Land.NONE && c.spans == 1 && c.lo[0] <= terrain.minY) return null;
            y = c.roof != Land.NONE ? c.roof : c.lo[r.nextInt(c.spans)];
        } else {
            y = where.equals("any") && c.roof == Land.NONE ? c.hi[r.nextInt(c.spans)] : c.ground;
            if (y == Land.NONE) return null;
        }
        return terrain.zoneAt(c.zone, y, mirrored) == zone ? new Spot(y, roof) : null;
    }

    private void prefabs() {
        for (int i = 0; i < terrain.zones.length; i++) {
            if (terrain.zones[i].mirror() != mirrored) continue;
            int salt = 1000 + i * 50;
            for (JsonObject s : Content.objects(terrain.zones[i].json(), "scatter")) {
                salt++;
                Build b = Build.get(Content.str(s, "prefab", ""));
                if (b == null) continue;
                int radius = b.radius(), reach = (radius >> 4) + 1;
                List<Pad> pads = Plan.pads(plan.near(x0 - reach * 16, z0 - reach * 16, x0 + 15 + reach * 16, z0 + 15 + reach * 16));
                for (int dx = -reach; dx <= reach; dx++) for (int dz = -reach; dz <= reach; dz++) {
                    SplittableRandom r = random(terrain.seed(), (x0 >> 4) + dx, (z0 >> 4) + dz, salt);
                    if (r.nextDouble() > Content.num(s, "chance", .3)) continue;
                    for (int k = Content.integer(s, "count", 1); k > 0; k--) {
                        int x = x0 + dx * 16 + r.nextInt(16), z = z0 + dz * 16 + r.nextInt(16);
                        SplittableRandom own = r.split();
                        if (x + radius < x0 || x - radius > x0 + 15 || z + radius < z0 || z - radius > z0 + 15) continue;
                        if (pads.stream().anyMatch(p -> p.contains(x, z, radius + 1))) continue;
                        List<Roads.Way> ways = plan.roads().chunk(x >> 4, z >> 4);
                        Roads.Hit h = Roads.hit(ways, x, z);
                        if (h != null && h.d() < Roads.HALF + radius + .5) continue;
                        Spot at = spot(x, z, Content.str(s, "y", "surface"), new Roads.Near(pads, ways), own, i);
                        if (at == null || !at.down && at.y < (plan.wild ? plan.land.wet() : terrain.fluidLevel)) continue;
                        Rotation rot = Rotation.values()[own.nextInt(4)];
                        BlockPos center = new BlockPos(x + shift, at.y, z);
                        stamp(b, center, rot);
                        marks(b, center, rot);
                    }
                }
            }
        }
    }

    private void plants(Roads.Near around) {
        List<Pad> pads = around.pads();
        for (int i = 0; i < terrain.zones.length; i++) {
            if (terrain.zones[i].mirror() != mirrored) continue;
            int salt = 2000 + i * 50;
            for (JsonObject s : Content.objects(terrain.zones[i].json(), "scatter")) {
                salt++;
                String id = Content.str(s, "block", "");
                if (id.isEmpty()) continue;
                SplittableRandom r = random(terrain.seed(), x0 >> 4, z0 >> 4, salt);
                if (r.nextDouble() > Content.num(s, "chance", .3)) continue;
                // A slash means something that grows as a whole: a tree, a bush, a patch of flowers.
                boolean whole = id.indexOf('/') > 0, ground = Content.str(s, "y", "surface").equals("ground");
                ConfiguredFeature<?, ?> grows = whole ? level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(ResourceLocation.parse(id)) : null;
                if (whole && grows == null) continue;
                BlockState state = whole ? Blocks.AIR.defaultBlockState() : Build.state(id);
                Set<Block> on = on(s.get("on"));
                for (int k = Content.integer(s, "count", 1); k > 0; k--) {
                    int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16);
                    if (whole) {
                        // A slope or a tall plant is in the way of many a tree: look for another place in this chunk.
                        boolean stands = grow(grows, id, x, z, i, around, on, r);
                        for (int more = id.contains(":tree/") ? 7 : 0; !stands && more > 0; more--) stands = grow(grows, id, x0 + r.nextInt(16), z0 + r.nextInt(16), i, around, on, r);
                        continue;
                    }
                    if (ground) {
                        earth(state, x0 + 5 + r.nextInt(6), z0 + 5 + r.nextInt(6), i, around, r);
                        continue;
                    }
                    int built = pads.stream().mapToInt(p -> p.what(x, z)).max().orElse(0);
                    if (built == Foot.BUILT || built == Foot.LAWN && !state.getCollisionShape(level, BlockPos.ZERO).isEmpty()) continue;
                    if (plan.wild) {
                        Spot at = open(x, z, i, around, r);
                        if (at != null) plant(state, x, at.y + 1, z, false, on, r);
                        continue;
                    }
                    Spot at = spot(x, z, Content.str(s, "y", "surface"), around, r, i);
                    if (at != null && built == Foot.LAWN && !lawn(x + shift, at.y, z, i)) continue;
                    if (at != null) plant(state, x + shift, at.down ? at.y - 1 : at.y + 1, z, at.down, on, r);
                }
            }
        }
    }

    private boolean grow(ConfiguredFeature<?, ?> grows, String id, int x, int z, int zone, Roads.Near around, Set<Block> on, SplittableRandom r) {
        boolean tree = id.contains(":tree/");
        double room = !tree ? 2.5 : id.matches(".*(big|large|giant|mega|ultra|redwood|kapok).*") ? 10 : 6;
        for (Pad p : around.pads()) if (!p.roof && p.outline(x, z) < room) return false;
        Roads.Hit h = Roads.hit(around.ways(), x, z);
        if (h != null && h.d() < Roads.HALF + (tree ? room - 2 : 1)) return false;
        Spot at = open(x, z, zone, around, r);
        if (at == null) return false;
        BlockState holds = get(x + shift, at.y, z), here = get(x + shift, at.y + 1, z);
        if (tree && (!holds.is(BlockTags.DIRT) && holds.getBlock() != terrain.zones[zone].top().getBlock() || !here.isAir() && !here.canBeReplaced() || !here.getFluidState().isEmpty())) return false;
        if (!on.isEmpty() && !on.contains(holds.getBlock())) return false;
        // Our places stay as they are: the guard around them counts for what grows.
        boolean own = SiteFeature.OWN.get();
        SiteFeature.OWN.set(false);
        try {
            return grows.place(level, level.getLevel().getChunkSource().getGenerator(), RandomSource.create(r.nextLong()), new BlockPos(x + shift, at.y + 1, z));
        } finally {
            SiteFeature.OWN.set(own);
        }
    }

    /** The open ground of a zone. In the Overworld nothing of ours grows in snow or in the desert. */
    private Spot open(int x, int z, int zone, Roads.Near around, SplittableRandom r) {
        if (!plan.wild) return spot(x, z, "surface", around, r, zone);
        int g = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x & 15, z & 15);
        float warm = level.getBiome(new BlockPos(x, g, z)).value().getBaseTemperature();
        return warm < .2 || warm > 1.2 || terrain.zoneIndex(x, g, z) != zone ? null : new Spot(g, false);
    }

    /** A round spot of other earth. It never reaches into the next chunk. */
    private void earth(BlockState s, int cx, int cz, int zone, Roads.Near around, SplittableRandom r) {
        Spot at = open(cx, cz, zone, around, r);
        if (at == null) return;
        Block top = terrain.zones[zone].top().getBlock();
        double size = 2 + r.nextDouble() * 3;
        for (int x = cx - 5; x <= cx + 5; x++) for (int z = cz - 5; z <= cz + 5; z++) {
            double d = Math.hypot(x - cx, z - cz) + r.nextDouble() * 1.4;
            int px = x, pz = z;
            if (d > size || !inside(x, z) || around.pads().stream().anyMatch(p -> p.what(px, pz) != 0)) continue;
            for (int y = at.y + 3; y > at.y - 4; y--) if (get(x + shift, y, z).getBlock() == top) {
                if (!get(x + shift, y + 1, z).canOcclude()) set(x + shift, y, z, s);
                break;
            }
        }
    }

    /** Grass that a building laid itself may grow like any other, its floors may not. */
    private boolean lawn(int x, int y, int z, int zone) {
        BlockState s = get(x, y, z);
        return s.is(BlockTags.DIRT) || s.getBlock() == terrain.zones[zone].top().getBlock();
    }

    private static Set<Block> on(JsonElement e) {
        if (e == null || e.isJsonNull()) return Set.of();
        Set<Block> out = new HashSet<>();
        if (e.isJsonArray()) e.getAsJsonArray().forEach(v -> out.add(Build.state(v.getAsString()).getBlock()));
        else out.add(Build.state(e.getAsString()).getBlock());
        return out;
    }

    private void plant(BlockState s, int x, int y, int z, boolean down, Set<Block> on, SplittableRandom r) {
        if (y <= chunk.getMinBuildHeight() || y >= chunk.getMaxBuildHeight() - 1) return;
        BlockState here = get(x, y, z), holds = get(x, down ? y + 1 : y - 1, z);
        if (!holds.canOcclude() && !holds.isSolid() || !on.isEmpty() && !on.contains(holds.getBlock())) return;
        boolean water = here.getFluidState().is(Fluids.WATER);
        if (water && s.hasProperty(BlockStateProperties.WATERLOGGED)) s = s.setValue(BlockStateProperties.WATERLOGGED, true);
        else if (!here.isAir() && !(here.canBeReplaced() && here.getFluidState().isEmpty())) return;
        if (s.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) s = s.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.from2DDataValue(r.nextInt(4)));
        if (down && s.hasProperty(BlockStateProperties.HANGING)) s = s.setValue(BlockStateProperties.HANGING, true);
        if (!s.canSurvive(level, new BlockPos(x, y, z))) return;
        if (s.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
            if (!get(x, y + 1, z).isAir()) return;
            set(x, y + 1, z, s.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
        }
        set(x, y, z, s);
    }
}
