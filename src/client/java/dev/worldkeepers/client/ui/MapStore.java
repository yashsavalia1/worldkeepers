package dev.worldkeepers.client.ui;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.story.StoryClient;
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
    /** from: the friend who shared it, or "". */
    public record Pin(int id, String name, String ns, int x, int y, int z, int color, String from) {
        public int rgb() {
            return Pins.COLORS[Math.floorMod(color, Pins.COLORS.length)];
        }

        public String key() {
            return "pin:" + id;
        }
    }

    /** What one navigates to. key: "pin:3", or the key of a landmark. */
    public record Goal(String key, String name, String ns, int x, int y, int z, String icon, int rgb) {}

    /** A place this player knows, x in the half of the world where they are. icon "question": only heard of, somewhere around there. */
    record Land(String key, String icon, float size, String name, int x, int y, int z, boolean done, boolean dark, List<String> note) {}

    /** The light over a landmark. That of the quest is yellow, that of a death red. */
    private static final int LIGHT = 0xC07AF0;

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
    /** What the player has chosen, or null. */
    public static Goal goal;
    /** The same as one sees it from this world: the place itself, or the portal towards it. Null when there is nothing to walk to here, see Next.look. */
    public static Goal aim;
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
        goal = aim = null;
    }

    /** The lamps have changed, and a goal on a lamp is where the lamp is. */
    public static void renew() {
        known = null;
    }

    private static void readPins() {
        if (known == Keeper.local) return;
        known = Keeper.local;
        pins = new ArrayList<>();
        for (Tag o : known.getCompound("travel").getList("pins", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) o;
            pins.add(new Pin(t.getInt("i"), t.getString("n"), t.getString("ns"), t.getInt("x"), t.getInt("y"), t.getInt("z"), t.getInt("c"), t.getString("from")));
        }
        CompoundTag t = known.getCompound("travel").getCompound("goal"), at = t;
        String key = t.getString("key"), name = t.getString("n");
        for (CompoundTag l : TravelClient.lamps) if (key.equals("lamp:" + l.getString("key"))) at = l;
        int rgb = LIGHT;
        for (Pin p : pins) if (p.key().equals(key)) {
            name = p.name();
            rgb = p.rgb();
        }
        goal = key.isEmpty() ? null : new Goal(key, name, t.getString("ns"), at.getInt("x"), at.getInt("y"), at.getInt("z"), key.startsWith("pin:") ? "pin" : key.startsWith("npc:") ? "person" : "flag", rgb);
    }

    // ---------------------------------------------------------------- landmarks

    /** What the crafted map of the world knows, empty without that map. */
    static List<JsonObject> places(String ns) {
        if (!Content.flag(UiClient.world, "map", false) || !Content.str(UiClient.world, "ns", "").equals(ns)) return List.of();
        return Content.objects(UiClient.world, "places").stream().filter(d -> d.has("x")).toList();
    }

    /** For a place of the plan, by its kind. */
    static String icon(JsonObject place) {
        return switch (Content.str(place, "kind", "")) {
            case "town" -> "city";
            case "dungeon" -> "door";
            case "boss" -> "crown";
            default -> {
                String id = Content.str(place, "id", "");
                for (String s : new String[]{"tower", "farm", "camp", "mine", "bridge", "shop", "garden:farm", "lavender:farm", "orchard:tree", "pond:well", "lake:well", "well", "ship:boat", "boat", "house", "ruin", "tree", "temple"}) if (id.contains(s.split(":")[0])) yield s.substring(s.indexOf(':') + 1);
                yield "eye";
            }
        };
    }

    private static List<Land> seen = List.of();
    private static String seenNs = "";
    private static long seenAt;

    static void recount() {
        seenAt = 0;
    }

    /** Every landmark of a world, for the map and the small map. Counted anew four times a second. */
    static List<Land> lands(String ns) {
        long now = System.currentTimeMillis();
        if (ns.equals(seenNs) && now - seenAt < 250) return seen;
        seenNs = ns;
        seenAt = now;
        return seen = landmarks(ns);
    }

    /** Whoever has something new for this player, wherever they live. Only the people of the world one is in. */
    static List<Land> people(String ns) {
        List<Land> out = new ArrayList<>();
        for (JsonObject q : Content.objects(StoryClient.state, "quests")) {
            String id = Content.str(q, "giver", "");
            UiClient.Target t = Content.flag(q, "offer", false) ? UiClient.questTarget(q) : null;
            if (t == null || !t.ns().equals(ns) || out.stream().anyMatch(l -> l.key.equals("npc:" + id))) continue;
            JsonObject who = Content.get("npcs", id);
            String job = who == null ? "" : Content.str(who, "job", "");
            out.add(new Land("npc:" + id, "news", 14, who == null ? "Somebody" : Content.str(who, "name", ""), t.x(), t.y(), t.z(), false, false, job.isEmpty() ? List.of("Has something new for you.") : List.of(job, "Has something new for you.")));
        }
        return out;
    }

    private static List<Land> landmarks(String ns) {
        List<Land> out = new ArrayList<>();
        JsonObject map = Content.obj(Content.obj(UiClient.map, "maps"), ns);
        int eye = Minecraft.getInstance().player == null ? 64 : Minecraft.getInstance().player.getBlockY();
        if (map.has("x")) out.add(new Land("arrival:" + ns, "bench", 12, "Where you arrived", UiClient.side(ns, Content.integer(map, "x", 0)), eye, Content.integer(map, "z", 0), false, false, List.of()));
        for (JsonObject s : Content.objects(map, "sites")) {
            boolean found = Content.flag(s, "found", false), beaten = UiClient.beaten(s);
            String hint = Content.str(s, "hint", "");
            List<String> note = new ArrayList<>(hint.isEmpty() ? List.of() : List.of(hint));
            if (!found) note.add("Heard of. Somewhere in this circle.");
            if (found && !Content.strings(s, "bosses").isEmpty()) note.add(beaten ? "Beaten. The arena stone lets you try again." : "Something large lives here.");
            if (found && Content.flag(s, "safe", false)) note.add("Safe ground.");
            String id = Content.str(s, "id", "");
            if (found) for (String line : Atlas.note(ns, id.substring(id.indexOf(':') + 1), beaten)) if (!note.contains(line)) note.add(line);
            out.add(new Land("site:" + Content.str(s, "id", ""), found ? Atlas.icon(ns, s) : "question", found ? 16 : 12, Content.str(s, "name", ""), UiClient.side(ns, Content.integer(s, "x", 0)), Content.integer(s, "y", 64), Content.integer(s, "z", 0), found && beaten, false, note));
        }
        // The crafted map of a world knows everything around.
        for (Land l : Atlas.lands(ns)) if (!twice(out, l)) out.add(l);
        for (JsonObject d : places(ns)) {
            int x = Content.integer(d, "x", 0), z = Content.integer(d, "z", 0), count = Content.integer(d, "count", 0);
            Land l = new Land("world:" + ns + "/" + Content.str(d, "id", "") + "@" + x + "," + z, icon(d), 14, Content.str(d, "name", ""), UiClient.side(ns, x), Content.integer(d, "y", 64), z, Content.flag(d, "done", false), false, count > 0 ? List.of("You cleared " + count + " of these.") : List.of());
            if (!twice(out, l)) out.add(l);
        }
        // Dungeons that stand many times in a world, each one this player has found.
        for (Tag o : Keeper.local.getCompound("travel").getList("found", Tag.TAG_COMPOUND)) {
            CompoundTag d = (CompoundTag) o;
            boolean won = d.getBoolean("won");
            Land l = new Land("found:" + d.getString("id") + "@" + d.getInt("x") + "," + d.getInt("z"), "door", 14, d.getString("n"), UiClient.side(ns, d.getInt("x")), d.getInt("y"), d.getInt("z"), won, false, won ? List.of("You beat this one.") : List.of());
            if (d.getString("ns").equals(ns) && !twice(out, l)) out.add(l);
        }
        for (TravelClient.Portal o : TravelClient.portals()) if (o.ns().equals(ns)) out.add(new Land("portal:" + ns + ":" + o.x() + "," + o.z(), "gate", 14, o.name(), UiClient.side(ns, o.x()), o.y(), o.z(), false, false, List.of()));
        // It often stands in the town, close to other signs. Only a lit one makes this superfluous.
        for (Land l : Atlas.portals(ns)) if (out.stream().noneMatch(o -> o.key.startsWith("portal:") && Math.hypot(o.x - l.x, o.z - l.z) < 40)) out.add(l);
        for (CompoundTag l : TravelClient.lamps) {
            boolean lit = l.getBoolean("lit");
            if (l.getString("ns").equals(ns)) out.add(new Land("lamp:" + l.getString("key"), "lamp", l.getBoolean("big") ? 15 : 12, l.getString("n"), UiClient.side(ns, l.getInt("x")), l.getInt("y"), l.getInt("z"), false, !lit, List.of(!lit ? "Dark. Light it with a torch." : l.getBoolean("home") ? "The Home Lamp of " + l.getString("by") + "." : "A lit Waystation.")));
        }
        return out;
    }

    /** A site, or a dungeon of the crafted map, stands there already. */
    private static boolean twice(List<Land> all, Land l) {
        return all.stream().anyMatch(o -> !o.key.startsWith("arrival:") && !o.key.startsWith("found:") && Math.hypot(o.x - l.x, o.z - l.z) < 40);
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
