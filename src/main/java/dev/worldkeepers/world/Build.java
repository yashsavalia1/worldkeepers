package dev.worldkeepers.world;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.SoftReference;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.GZIPInputStream;

/** A building from content. The header is always there, the blocks are read when somebody needs them. */
final class Build {
    /** at is relative to the base cell, before rotation. */
    record Mark(String key, BlockPos at) {}

    interface Sink {
        void set(int x, int y, int z, BlockState state);
    }

    /** One byte a cell where the palette allows it: the largest buildings have forty million cells. */
    private record Cells(char[] wide, byte[] slim, BlockState[][] palette) {
        int at(int i) {
            return slim == null ? wide[i] : slim[i] & 255;
        }
    }

    private static final Map<String, Build> ALL = new ConcurrentHashMap<>();
    private static final Map<String, BlockState> STATES = new ConcurrentHashMap<>();

    final String id;
    final int sx, sy, sz, bx, by, bz;
    final Direction front;
    final List<Mark> marks = new ArrayList<>();
    private SoftReference<Cells> cells = new SoftReference<>(null);
    private Cells fixed;
    /** Makes the blocks of a dungeon out of its rooms. Such a building has no lawn of its own. */
    private java.util.function.Supplier<Assembly.Raw> maker;
    private volatile Foot foot;

    private Build(String id, JsonObject head) {
        this.id = id;
        JsonArray size = Content.list(head, "size"), base = Content.list(head, "base");
        sx = size.get(0).getAsInt();
        sy = size.get(1).getAsInt();
        sz = size.get(2).getAsInt();
        bx = base.get(0).getAsInt();
        by = base.get(1).getAsInt();
        bz = base.get(2).getAsInt();
        Direction f = Direction.byName(Content.str(head, "front", "south"));
        front = f == null ? Direction.SOUTH : f;
        for (JsonObject m : Content.objects(head, "marks")) {
            JsonArray p = m.getAsJsonArray("p");
            marks.add(new Mark(m.get("k").getAsString(), new BlockPos(p.get(0).getAsInt() - bx, p.get(1).getAsInt() - by, p.get(2).getAsInt() - bz)));
        }
    }

    /** A building without a file. at is ordered y, z, x like in the files. */
    static Build of(String id, JsonObject head, char[] at, String... palette) {
        Build b = new Build(id, head);
        b.fixed = new Cells(at, null, palette(List.of(palette)));
        ALL.put(id, b);
        return b;
    }

    /** Measured now, its blocks are put together when somebody needs them. */
    static Build of(String id, Assembly.Raw size, java.util.function.Supplier<Assembly.Raw> maker) {
        Build b = new Build(id, JsonParser.parseString("{size:[" + size.sx() + "," + size.sy() + "," + size.sz() + "],base:[" + size.bx() + "," + size.by() + "," + size.bz() + "],front:'south',marks:[]}").getAsJsonObject());
        b.maker = maker;
        return b;
    }

    boolean made() {
        return maker != null;
    }

    static void forget(String id) {
        ALL.remove(id);
    }

    /** Null when content has no such building. */
    static Build get(String id) {
        Build b = ALL.get(id);
        if (b != null) return b;
        JsonObject head = Content.get("builds", id);
        return head == null ? null : ALL.computeIfAbsent(id, k -> new Build(k, head));
    }

    static BlockState state(String text) {
        return STATES.computeIfAbsent(text, t -> {
            try {
                return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), t, false).blockState();
            } catch (CommandSyntaxException e) {
                Worldkeepers.LOG.error("Unknown block {}: {}", t, e.getMessage());
                return Blocks.STONE.defaultBlockState();
            }
        });
    }

    private static BlockState[][] palette(List<String> names) {
        BlockState[][] out = new BlockState[4][names.size()];
        for (int i = 0; i < names.size(); i++) for (Rotation r : Rotation.values()) {
            int tab = names.get(i).indexOf('\t');
            BlockState s = tab < 0 ? state(names.get(i)) : state(names.get(i).substring(0, tab)).rotate(Rotation.values()[names.get(i).charAt(tab + 1) - '0']);
            out[r.ordinal()][i] = s.rotate(r);
        }
        return out;
    }

    private synchronized Cells cells() {
        if (fixed != null) return fixed;
        Cells c = cells.get();
        if (c != null) return c;
        if (maker != null) {
            Assembly.Raw r = maker.get();
            cells = new SoftReference<>(c = new Cells(r.cells(), null, palette(r.palette())));
            return c;
        }
        try (InputStream raw = Content.build(id)) {
            if (raw == null) throw new IOException("no file");
            DataInputStream in = new DataInputStream(new GZIPInputStream(raw, 1 << 16));
            c = read(in, head(in));
        } catch (IOException e) {
            Worldkeepers.LOG.error("Building {} cannot be read", id, e);
            c = new Cells(null, new byte[sx * sy * sz], new BlockState[4][0]);
        }
        cells = new SoftReference<>(c);
        return c;
    }

    private static JsonObject head(DataInputStream in) throws IOException {
        return JsonParser.parseString(new String(in.readNBytes(in.readInt()), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    /** A building from a file that is not in the content. */
    static Build of(String id, InputStream raw) throws IOException {
        DataInputStream in = new DataInputStream(new GZIPInputStream(raw, 1 << 16));
        JsonObject head = head(in);
        Build b = new Build(id, head);
        b.fixed = b.read(in, head);
        ALL.put(id, b);
        return b;
    }

    private Cells read(DataInputStream in, JsonObject head) throws IOException {
        List<String> names = Content.strings(head, "palette");
        int n = sx * sy * sz;
        byte[] slim = names.size() < 256 ? new byte[n] : null, part = new byte[1 << 16];
        char[] wide = slim == null ? new char[n] : null;
        for (int i = 0; i < n; ) {
            int got = in.readNBytes(part, 0, Math.min(part.length, (n - i) * 2)) / 2;
            if (got == 0) throw new IOException("too short");
            for (int k = 0; k < got; k++, i++) {
                int v = part[2 * k] & 255 | (part[2 * k + 1] & 255) << 8;
                if (slim == null) wide[i] = (char) v;
                else slim[i] = (byte) v;
            }
        }
        return new Cells(wide, slim, palette(names));
    }

    BlockState[] palette() {
        return cells().palette[0];
    }

    Foot foot() {
        Foot f = foot;
        if (f != null) return f;
        synchronized (this) {
            if (foot == null) foot = trace();
            return foot;
        }
    }

    private Foot trace() {
        Cells c = cells();
        BlockState[] palette = c.palette[0];
        byte[] ground = new byte[sx * sz];
        for (int i = 0; i < ground.length; i++) for (int y = Math.max(0, by - 1); y < Math.min(sy, by + 7); y++) {
            int v = c.at(y * sx * sz + i);
            if (v > 0 && v <= palette.length && !palette[v - 1].isAir()) ground[i] = y <= by && ground[i] != Foot.BUILT ? Foot.LAWN : Foot.BUILT;
        }
        for (Mark m : marks) {
            int x = m.at.getX() + bx, z = m.at.getZ() + bz, y = m.at.getY();
            if (y < -1 || y > 4) continue;
            for (int i = Math.max(0, x - 2); i <= Math.min(sx - 1, x + 2); i++) for (int k = Math.max(0, z - 2); k <= Math.min(sz - 1, z + 2); k++) ground[k * sx + i] = Foot.BUILT;
        }
        return new Foot(sx, sz, ground);
    }

    /** The outside of the building in coarse cubes, measured from the base cell, in the colours one sees there. Glowing faces have no alpha. For seeing it from far away. */
    WorldSystem.Shape shape(List<String> swaps, java.util.function.ToIntBiFunction<BlockState, Direction> paint) {
        Cells c = cells();
        BlockState[] palette = Changes.swapped(c.palette[0], swaps);
        int e = Math.max(2, (Math.max(sy - by, Math.max(sx, sz)) + 71) / 72), nx = (sx + e - 1) / e, ny = Math.max(0, (sy - by + e - 1) / e), nz = (sz + e - 1) / e;
        // 0 air, 1 seen through, 2 solid, 3 shines.
        byte[] sort = new byte[palette.length + 1];
        int[][] colors = new int[palette.length + 1][];
        for (int i = 0; i < palette.length; i++) {
            BlockState s = palette[i];
            sort[i + 1] = (byte) (s.isAir() ? 0 : s.getLightEmission() >= 8 ? 3 : s.canOcclude() ? 2 : 1);
        }
        short[] full = new short[nx * ny * nz];
        // A piece that hangs above its base point has a base below its first layer.
        for (int y = Math.max(0, by); y < sy; y++) for (int z = 0; z < sz; z++) for (int x = 0; x < sx; x++) {
            int v = c.at((y * sz + z) * sx + x);
            if (v < sort.length && sort[v] > 1) full[((y - by) / e * nz + z / e) * nx + x / e]++;
        }
        Direction[] dirs = {Direction.EAST, Direction.WEST, Direction.UP, Direction.SOUTH, Direction.NORTH};
        it.unimi.dsi.fastutil.floats.FloatArrayList out = new it.unimi.dsi.fastutil.floats.FloatArrayList();
        it.unimi.dsi.fastutil.ints.IntArrayList rgb = new it.unimi.dsi.fastutil.ints.IntArrayList();
        int least = Math.max(1, e * e / 3);
        for (int y = 0; y < ny; y++) for (int z = 0; z < nz; z++) for (int x = 0; x < nx; x++) {
            if (full[(y * nz + z) * nx + x] < least) continue;
            for (Direction d : dirs) {
                int dx = d.getStepX(), dy = d.getStepY(), dz = d.getStepZ(), u = x + dx, v = y + dy, w = z + dz;
                if (u >= 0 && v < ny && w >= 0 && u < nx && w < nz && full[(v * nz + w) * nx + u] >= least) continue;
                for (int k = 0; k < 4; k++) {
                    int p = k == 1 || k == 2 ? 1 : 0, q = k > 1 ? 1 : 0;
                    out.add((x + (dx != 0 ? (dx + 1) / 2 : p)) * e - bx);
                    out.add((y + (dy != 0 ? 1 : q)) * e);
                    out.add((z + (dz != 0 ? (dz + 1) / 2 : dy != 0 ? q : p)) * e - bz);
                }
                // Looks into the cube from outside and takes what the eye meets first.
                int r = 0, g = 0, b = 0, n = 0, shine = 0;
                for (int i = 0; i < e; i++) for (int j = 0; j < e; j++) {
                    int px = x * e + (dx != 0 ? dx > 0 ? e - 1 : 0 : i), py = by + y * e + (dy != 0 ? e - 1 : j), pz = z * e + (dz != 0 ? dz > 0 ? e - 1 : 0 : dx != 0 ? i : j), hit = 0;
                    boolean lit = false;
                    for (int deep = 0; deep < e + 3; deep++, px -= dx, py -= dy, pz -= dz) {
                        if (px < 0 || py < 0 || pz < 0 || px >= sx || py >= sy || pz >= sz) continue;
                        int t = c.at((py * sz + pz) * sx + px);
                        if (t >= sort.length || sort[t] == 0) continue;
                        lit = sort[t] == 3;
                        if (hit == 0) hit = t;
                        if (sort[t] > 1) break;
                    }
                    if (hit == 0) continue;
                    if (colors[hit] == null) colors[hit] = new int[6];
                    int color = colors[hit][d.ordinal()];
                    if (color == 0) colors[hit][d.ordinal()] = color = 0xFF000000 | paint.applyAsInt(palette[hit - 1], d);
                    int weight = lit ? 3 : 1;
                    r += weight * (color >> 16 & 255);
                    g += weight * (color >> 8 & 255);
                    b += weight * (color & 255);
                    n += weight;
                    if (lit) shine += weight;
                }
                n = Math.max(1, n);
                rgb.add(255 - 255 * shine / n << 24 | r / n << 16 | g / n << 8 | b / n);
            }
        }
        return new WorldSystem.Shape(out.toFloatArray(), rgb.toIntArray());
    }

    /** What the plan puts into a cell counted from the base cell, or null. */
    BlockState at(BlockPos rel, Rotation r) {
        int x = rel.getX() + bx, y = rel.getY() + by, z = rel.getZ() + bz;
        if (x < 0 || y < 0 || z < 0 || x >= sx || y >= sy || z >= sz) return null;
        Cells c = cells();
        int v = c.at((y * sz + z) * sx + x);
        return v > 0 && v <= c.palette[r.ordinal()].length ? c.palette[r.ordinal()][v - 1] : null;
    }

    static BlockPos turn(int x, int y, int z, Rotation r) {
        return switch (r) {
            case NONE -> new BlockPos(x, y, z);
            case CLOCKWISE_90 -> new BlockPos(-z, y, x);
            case CLOCKWISE_180 -> new BlockPos(-x, y, -z);
            case COUNTERCLOCKWISE_90 -> new BlockPos(z, y, -x);
        };
    }

    static Rotation back(Rotation r) {
        return r == Rotation.CLOCKWISE_90 ? Rotation.COUNTERCLOCKWISE_90 : r == Rotation.COUNTERCLOCKWISE_90 ? Rotation.CLOCKWISE_90 : r;
    }

    /** The rotation after which the front looks along (dx, dz). */
    Rotation facing(double dx, double dz) {
        Direction want = Direction.getNearest(dx, 0, dz);
        for (Rotation r : Rotation.values()) if (r.rotate(front) == want) return r;
        return Rotation.NONE;
    }

    BoundingBox box(BlockPos at, Rotation r) {
        return BoundingBox.fromCorners(at.offset(turn(-bx, -by, -bz, r)), at.offset(turn(sx - 1 - bx, sy - 1 - by, sz - 1 - bz, r)));
    }

    int radius() {
        return (int) Math.ceil(Math.hypot(Math.max(bx, sx - bx), Math.max(bz, sz - bz)));
    }

    /** Hands out every block that lies in the given area, column by column from the bottom. */
    void stamp(BlockPos at, Rotation r, int x0, int z0, int x1, int z1, Sink sink) {
        BoundingBox box = box(at, r);
        if (box.maxX() < x0 || box.minX() > x1 || box.maxZ() < z0 || box.minZ() > z1) return;
        Cells c = cells();
        BlockState[] palette = c.palette[r.ordinal()];
        Rotation back = back(r);
        for (int x = Math.max(x0, box.minX()); x <= Math.min(x1, box.maxX()); x++) for (int z = Math.max(z0, box.minZ()); z <= Math.min(z1, box.maxZ()); z++) {
            BlockPos p = turn(x - at.getX(), 0, z - at.getZ(), back);
            int i = (p.getZ() + bz) * sx + p.getX() + bx;
            for (int y = 0; y < sy; y++, i += sx * sz) {
                int v = c.at(i);
                if (v > 0 && v <= palette.length) sink.set(x, at.getY() + y - by, z, palette[v - 1]);
            }
        }
    }
}
