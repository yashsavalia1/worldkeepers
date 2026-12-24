package dev.worldkeepers.client.ui;

import com.mojang.blaze3d.platform.NativeImage;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.travel.TravelClient;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.travel.Pins;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The drawn terrain, one picture pixel for two blocks, kept in worldkeepers/map/&lt;save&gt;, and the pins as the server keeps them, see travel/Pins. */
public final class MapStore {
    /** auto: the lamp, portal or place on the map this pin was made from, or "". from: the friend who shared it, or "". */
    public record Pin(int id, String name, String ns, int x, int y, int z, int color, boolean on, String from, String auto) {
        Pin(String name, String ns, int x, int z) {
            this(0, name, ns, x, 64, z, 0, true, "", "");
        }

        public int rgb() {
            return Pins.COLORS[Math.floorMod(color, Pins.COLORS.length)];
        }
    }

    private static final class Tile {
        final NativeImage image;
        final DynamicTexture texture;
        final ResourceLocation id;
        final Path file;
        boolean upload = true, save;

        Tile(NativeImage image, Path file) {
            this.image = image;
            this.file = file;
            texture = new DynamicTexture(image);
            id = Worldkeepers.id("map/" + Integer.toHexString(System.identityHashCode(this)));
            Minecraft.getInstance().getTextureManager().register(id, texture);
        }

        void write() {
            if (!save) return;
            save = false;
            try {
                Files.createDirectories(file.getParent());
                image.writeToFile(file);
            } catch (IOException e) {
                Worldkeepers.LOG.warn("Map not saved: {}", e.toString());
            }
        }

        void close() {
            write();
            Minecraft.getInstance().getTextureManager().release(id);
        }
    }

    /** Pixels along one side of a tile. */
    private static final int SIZE = 256, KEEP = 72;
    private static final Map<String, Tile> TILES = new LinkedHashMap<>(16, .75f, true);
    private static final Set<String> MISSING = new HashSet<>();
    private static final LinkedHashSet<Long> TODO = new LinkedHashSet<>();
    private static Path folder;
    private static Level level;
    public static List<Pin> pins = new ArrayList<>();
    private static CompoundTag known;

    private MapStore() {}

    static void init() {
        ClientChunkEvents.CHUNK_LOAD.register((world, chunk) -> {
            if (world != level) {
                level = world;
                TODO.clear();
            }
            TODO.add(chunk.getPos().toLong());
        });
    }

    static void open(String save) {
        Path want = FabricLoader.getInstance().getGameDir().resolve("worldkeepers/map").resolve(save.replaceAll("[^A-Za-z0-9_-]", "_"));
        if (want.equals(folder)) return;
        leave();
        folder = want;
    }

    static void leave() {
        TILES.values().forEach(Tile::close);
        TILES.clear();
        MISSING.clear();
        folder = null;
        known = null;
        pins = new ArrayList<>();
    }

    /** The lamps have changed, and a pin on a lamp is where the lamp is. */
    public static void renew() {
        known = null;
    }

    private static void readPins() {
        if (known == Keeper.local) return;
        known = Keeper.local;
        pins = new ArrayList<>();
        for (Tag o : known.getCompound("travel").getList("pins", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) o, at = t;
            for (CompoundTag l : TravelClient.lamps) if (t.getString("auto").equals("lamp:" + l.getString("key"))) at = l;
            pins.add(new Pin(t.getInt("i"), t.getString("n"), t.getString("ns"), at.getInt("x"), at.getInt("y"), at.getInt("z"), t.getInt("c"), t.getBoolean("on"), t.getString("from"), t.getString("auto")));
        }
    }

    static void saveTiles() {
        TILES.values().forEach(Tile::write);
    }

    static void tick(Minecraft mc) {
        readPins();
        if (folder == null || mc.level == null) return;
        if (mc.level != level) {
            level = mc.level;
            TODO.clear();
        }
        int t = mc.player.tickCount;
        if (t % 40 == 0) {
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) TODO.add(net.minecraft.world.level.ChunkPos.asLong(mc.player.chunkPosition().x + dx, mc.player.chunkPosition().z + dz));
        }
        if (t % 1200 == 0) saveTiles();
        String ns = Worldkeepers.ns(mc.level);
        for (int i = 0; i < 6 && !TODO.isEmpty(); i++) {
            long next = TODO.removeFirst();
            LevelChunk chunk = mc.level.getChunkSource().getChunk((int) next, (int) (next >> 32), false);
            if (chunk != null && !ns.isEmpty()) draw(ns, chunk);
        }
    }

    private static Tile tile(String ns, int tx, int tz, boolean make) {
        String key = ns + "/" + tx + "_" + tz;
        Tile t = TILES.get(key);
        if (t != null || folder == null || !make && MISSING.contains(key)) return t;
        Path file = folder.resolve(key + ".png");
        NativeImage image = null;
        if (Files.exists(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                image = NativeImage.read(in);
                if (image.getWidth() != SIZE || image.getHeight() != SIZE) image = null;
            } catch (IOException e) {
                Worldkeepers.LOG.warn("Map piece {} is unreadable: {}", file, e.toString());
            }
        }
        if (image == null) {
            if (!make) {
                MISSING.add(key);
                return null;
            }
            image = new NativeImage(SIZE, SIZE, true);
        }
        MISSING.remove(key);
        t = new Tile(image, file);
        TILES.put(key, t);
        if (TILES.size() > KEEP) {
            var oldest = TILES.entrySet().iterator();
            Tile gone = oldest.next().getValue();
            oldest.remove();
            gone.close();
        }
        return t;
    }

    // ---------------------------------------------------------------- sampling

    private static void draw(String ns, LevelChunk chunk) {
        int cx = chunk.getPos().getMinBlockX(), cz = chunk.getPos().getMinBlockZ();
        Tile tile = tile(ns, Math.floorDiv(cx, SIZE * 2), Math.floorDiv(cz, SIZE * 2), true);
        if (tile == null) return;
        var gen = Content.obj(Content.world(ns), "gen");
        int ceiling = Content.str(gen, "kind", "").equals("cavern") ? (int) (Content.num(gen, "base", 40) + Content.num(gen, "roof", 140)) / 2 : 0;
        int[] ground = new int[64], color = new int[64], depth = new int[64];
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 64; i++) {
            int x = i % 8 * 2, z = i / 8 * 2, low = chunk.getMinBuildHeight();
            int y = ceiling == 0 ? chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) : floor(chunk, pos, cx + x, cz + z, ceiling);
            BlockState state;
            MapColor c;
            do {
                state = chunk.getBlockState(pos.set(cx + x, y, cz + z));
                c = state.getMapColor(chunk.getLevel(), pos);
            } while (c == MapColor.NONE && --y > low);
            ground[i] = y;
            if (c == MapColor.NONE) continue;
            color[i] = c.col;
            if (!state.getFluidState().isEmpty()) {
                int d = 1;
                while (d < 14 && !chunk.getBlockState(pos.set(cx + x, y - d, cz + z)).getFluidState().isEmpty()) d++;
                depth[i] = d;
            }
        }
        for (int i = 0; i < 64; i++) {
            int argb = 0, up = i >= 8 ? i - 8 : i, left = i % 8 > 0 ? i - 1 : i;
            if (color[i] != 0) argb = ink(color[i], ground[i], ground[up], ground[left], depth[i], depth[i] > 0 != depth[up] > 0 || depth[i] > 0 != depth[left] > 0);
            int px = Math.floorMod(cx / 2 + i % 8, SIZE), pz = Math.floorMod(cz / 2 + i / 8, SIZE);
            tile.image.setPixelRGBA(px, pz, argb & 0xFF00FF00 | (argb & 0xFF) << 16 | argb >> 16 & 0xFF);
        }
        tile.upload = tile.save = true;
    }

    private static int floor(LevelChunk chunk, BlockPos.MutableBlockPos pos, int x, int z, int y) {
        int low = chunk.getMinBuildHeight();
        while (y > low && !chunk.getBlockState(pos.set(x, y, z)).isAir()) y--;
        while (y > low && chunk.getBlockState(pos.set(x, y, z)).isAir()) y--;
        return y;
    }

    /** Washed-out colour on paper with contour lines, darker on slopes that face away. */
    private static int ink(int rgb, int y, int up, int left, int depth, boolean shore) {
        if (shore) return 0xFF4C7196;
        float r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255, paper = .36f, light;
        if (depth > 0) {
            r = r * .4f + 120 * .6f;
            g = g * .4f + 170 * .6f;
            b = b * .4f + 200 * .6f;
            light = 1.06f - Math.min(depth, 12) * .018f;
        } else {
            light = 1 + Mth.clamp((y - up) * .05f + (y - left) * .03f, -.2f, .14f);
            if (Math.floorDiv(y, 8) != Math.floorDiv(up, 8) || Math.floorDiv(y, 8) != Math.floorDiv(left, 8)) light *= .84f;
        }
        int rr = Mth.clamp((int) ((r + (239 - r) * paper) * light), 0, 255), gg = Mth.clamp((int) ((g + (233 - g) * paper) * light), 0, 255), bb = Mth.clamp((int) ((b + (220 - b) * paper) * light), 0, 255);
        return 0xFF000000 | rr << 16 | gg << 8 | bb;
    }

    // ---------------------------------------------------------------- showing

    /** zoom: screen pixels per block. */
    static void show(GuiGraphics g, String ns, double centerX, double centerZ, double zoom, int x, int y, int w, int h) {
        double span = SIZE * 2;
        int x0 = Mth.floor((centerX - w / 2.0 / zoom) / span), x1 = Mth.floor((centerX + w / 2.0 / zoom) / span);
        int z0 = Mth.floor((centerZ - h / 2.0 / zoom) / span), z1 = Mth.floor((centerZ + h / 2.0 / zoom) / span);
        for (int tx = x0; tx <= x1; tx++) {
            for (int tz = z0; tz <= z1; tz++) {
                Tile t = tile(ns, tx, tz, false);
                if (t == null) continue;
                if (t.upload) t.texture.upload();
                t.upload = false;
                g.pose().pushPose();
                g.pose().translate(x + w / 2.0 + (tx * span - centerX) * zoom, y + h / 2.0 + (tz * span - centerZ) * zoom, 0);
                g.pose().scale((float) (zoom * 2), (float) (zoom * 2), 1);
                com.mojang.blaze3d.systems.RenderSystem.enableBlend();
                g.blit(t.id, 0, 0, 0, 0, SIZE, SIZE, SIZE, SIZE);
                g.pose().popPose();
            }
        }
    }
}
