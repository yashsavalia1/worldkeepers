package dev.worldkeepers.client.world;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.mixin.world.LightPixels;
import dev.worldkeepers.client.mixin.world.SpritePixels;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.world.WorldSystem;
import dev.worldkeepers.world.WorldSystem.Far;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** The world beyond the view distance: its land as a coarse sheet, its buildings in coarse cubes. Drawn with the sky, so everything real covers it. */
public final class Skyline {
    private static final class Shape {
        volatile WorldSystem.Shape raw;
        VertexBuffer mesh;
        float lit = -1, radius, high;
        int faces;
    }

    private record Stand(Shape shape, int x, int y, int z, Rotation turn) {}

    /** One at a time: the largest buildings need forty megabytes to look at. */
    private static final ExecutorService WORK = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "worldkeepers-skyline");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        return t;
    });
    /** Up to here the land is drawn cell by cell, beyond it four by four. */
    private static final int FINE = 384, BIG = 4;

    private static String ns = "", landNs = "";
    private static Map<String, Shape> shapes = Map.of();
    private static List<Stand> stands = List.of();
    private static final List<Far> land = new ArrayList<>();
    private static VertexBuffer sheet;
    private static Vec3 sheetAt = Vec3.ZERO;
    /** Empty while there is no sheet for this world yet. */
    private static float[] sheetLook = new float[0];
    /** How far real chunks reached when the sheet was begun, and the buildings of which the rest behind that line is part of the sheet. */
    private static double sheetReach, cutReach;
    private static Set<Stand> sewn = Set.of();
    private static volatile boolean stale;
    private static int[][] soil;
    private static Far soilOf;

    private record Woven(Far of, Vec3 at, float[] look, double reach, Set<Stand> with, MeshData mesh) {}

    /** One sheet at a time, woven beside the picture and only handed over in it. */
    private static CompletableFuture<Woven> weaving;
    /** A weave of a world that is already gone. It still owns yarn and soil until it ends. */
    private static CompletableFuture<Woven> discarded;
    private static int misses;
    private static ByteBufferBuilder yarn;

    /** Set by the settings page. */
    public static boolean on = true;
    /** Which chunks around the eye have arrived, one bit each, and where that was asked. */
    private static final java.util.BitSet near = new java.util.BitSet();
    private static int nearX, nearZ;
    /** The same as it was when the weaving began. */
    private static java.util.BitSet cut = near;
    private static int cutX, cutZ;
    /** The chunks that are on the screen too, not only in memory, and those that were loaded when last asked. */
    private static LongOpenHashSet shown = new LongOpenHashSet(), loaded = new LongOpenHashSet();
    private static long asked;
    private static int sheetFaces, drawn;
    private static long sheetTime;

    private Skyline() {}

    private static void forget() {
        shapes.values().forEach(s -> {
            if (s.mesh != null) s.mesh.close();
        });
        shapes = Map.of();
        stands = List.of();
        land.clear();
        ns = landNs = "";
        sheetLook = new float[0];
        stale = false;
        soilOf = null;
        asked = Long.MIN_VALUE;
        shown.clear();
        loaded.clear();
        // The weave still running would otherwise finish into the next save and wipe its land.
        if (weaving != null) discarded = weaving;
        weaving = null;
        misses = 0;
    }

    static void init() {
        // The next save or server has its own horizon under the same names, or none at all.
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> mc.execute(Skyline::forget));
        ClientPlayNetworking.registerGlobalReceiver(WorldSystem.Skyline.TYPE, (p, ctx) -> {
            Map<String, Shape> old = new HashMap<>(shapes), now = new HashMap<>();
            List<Stand> out = new ArrayList<>();
            for (int i = 0; i < p.builds().size(); i++) {
                String build = p.builds().get(i);
                Shape s = now.computeIfAbsent(build, b -> {
                    Shape known = old.remove(b);
                    if (known != null) return known;
                    Shape made = new Shape();
                    WORK.execute(() -> look(made, b));
                    return made;
                });
                out.add(new Stand(s, p.at()[i * 4], p.at()[i * 4 + 1], p.at()[i * 4 + 2], Rotation.values()[p.at()[i * 4 + 3]]));
            }
            old.values().forEach(s -> {
                if (s.mesh != null) s.mesh.close();
            });
            ns = p.ns();
            shapes = now;
            stands = out;
            stale = true;
        });
        ClientPlayNetworking.registerGlobalReceiver(Far.TYPE, (p, ctx) -> {
            if (!p.ns().equals(landNs)) {
                land.clear();
                sheetLook = new float[0];
                if (weaving != null) discarded = weaving;
                weaving = null;
            }
            land.removeIf(f -> f.x0() == p.x0() && f.z0() == p.z0());
            land.add(p);
            if (land.size() > 3) land.removeFirst();
            landNs = p.ns();
            stale = true;
        });
    }

    /** The land the server has told of this world, the newest last. */
    public static List<Far> land(String of) {
        return landNs.equals(of) ? List.copyOf(land) : List.of();
    }

    /** Colors as in soil, by the number of a zone. */
    public static int[][] soil(Far f) {
        return f.biomes().isEmpty() ? soil(f.ns()) : biomes(f.biomes());
    }

    /** True where the land goes on beyond the view distance, so that nothing has to vanish in fog. */
    public static boolean endless(net.minecraft.world.level.Level level) {
        return on && !land.isEmpty() && landNs.equals(Worldkeepers.ns(level));
    }

    /** For tools/packtest.py. */
    public static String cost() {
        long built = shapes.values().stream().filter(s -> s.raw != null).mapToLong(s -> s.raw.colors().length).sum();
        String text = String.format("land %d faces, worst rebuild %.1f ms, %d buildings %d faces of them %d drawn, %d MB", sheetFaces, sheetTime / 1e6, shapes.size(), built, drawn, (sheetFaces * 64L + built * 116) >> 20);
        sheetTime = 0;
        return text;
    }

    /** Only a chunk with all its neighbours gets drawn. */
    private static boolean inside(Minecraft mc, int x, int z) {
        for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) if (!mc.level.getChunkSource().hasChunk(x + i, z + k)) return false;
        return true;
    }

    private static boolean there(Minecraft mc, int x, int z) {
        return shown.contains(ChunkPos.asLong(x, z)) && mc.level.getChunkSource().hasChunk(x, z);
    }

    /** A chunk counts as shown once its surface is drawn. What stands behind something never is, so an empty queue counts too. Until then the far land stays in its place. */
    private static void ask(Minecraft mc, Vec3 at, float seen) {
        long now = mc.level.getGameTime();
        if (Math.abs(now - asked) < 4) return;
        asked = now;
        int cx = Mth.floor(at.x) >> 4, cz = Mth.floor(at.z) >> 4, r = Math.max(4, (int) seen >> 4);
        boolean done = mc.levelRenderer.hasRenderedAllSections();
        LongOpenHashSet have = new LongOpenHashSet(), seenNow = new LongOpenHashSet();
        for (int x = cx - r; x <= cx + r; x++) for (int z = cz - r; z <= cz + r; z++) if (mc.level.getChunkSource().hasChunk(x, z)) {
            long key = ChunkPos.asLong(x, z);
            have.add(key);
            if (shown.contains(key) || loaded.contains(key) && inside(mc, x, z) && (done || mc.levelRenderer.isSectionCompiled(new BlockPos(x * 16 + 8, mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, x * 16 + 8, z * 16 + 8) - 1, z * 16 + 8)))) seenNow.add(key);
        }
        loaded = have;
        shown = seenNow;
    }

    /** Looks which chunks around the eye are there. Returns true when that has changed. */
    private static boolean arrived(Minecraft mc, Vec3 at) {
        int cx = Mth.floor(at.x) >> 4, cz = Mth.floor(at.z) >> 4;
        java.util.BitSet now = new java.util.BitSet(81);
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) if (there(mc, cx + x, cz + z)) now.set((x + 4) * 9 + z + 4);
        if (cx == nearX && cz == nearZ && now.equals(near)) return false;
        nearX = cx;
        nearZ = cz;
        near.clear();
        near.or(now);
        return true;
    }

    /** So far, in blocks, every chunk before the eye is there. */
    private static double reach(Minecraft mc, Matrix4f view, Vec3 at, float seen) {
        int cx = Mth.floor(at.x) >> 4, cz = Mth.floor(at.z) >> 4, r = (int) seen >> 4;
        double least = seen - 8;
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            double d = 16 * Math.hypot(Math.max(0, Math.abs(x) - 1), Math.max(0, Math.abs(z) - 1));
            boolean behind = x * view.m02() + z * view.m22() > 1.5f;
            if (d < least && !behind && !there(mc, cx + x, cz + z)) least = d;
        }
        return least;
    }

    // ------------------------------------------------------------ colours

    private static void look(Shape to, String build) {
        try {
            // Reloading the resources throws the pictures of the blocks away, so they are only read between two frames.
            Map<BlockState, int[]> colors = Minecraft.getInstance().submit(() -> {
                Map<BlockState, int[]> out = new HashMap<>();
                for (BlockState s : WorldSystem.palette(build)) out.computeIfAbsent(s, k -> {
                    int[] sides = new int[6];
                    for (Direction d : Direction.values()) sides[d.ordinal()] = k.isAir() ? 0 : paint(k, d, -1);
                    return sides;
                });
                return out;
            }).join();
            WorldSystem.Shape raw = WorldSystem.shape(build, (state, side) -> colors.get(state)[side.ordinal()]);
            float[] p = raw.corners();
            for (int i = 0; i < p.length; i += 3) {
                to.radius = Math.max(to.radius, Mth.sqrt(p[i] * p[i] + p[i + 2] * p[i + 2]));
                to.high = Math.max(to.high, p[i + 1]);
            }
            to.raw = raw;
            stale = true;
        } catch (RuntimeException e) {
            Worldkeepers.LOG.error("{} cannot be seen from far away", build, e);
        }
    }

    /** The average colour of one side of a block. */
    private static int paint(BlockState state, Direction side, int tint) {
        Minecraft mc = Minecraft.getInstance();
        var model = mc.getBlockRenderer().getBlockModel(state);
        List<BakedQuad> quads = model.getQuads(state, side, RandomSource.create(42));
        if (quads.isEmpty()) quads = model.getQuads(state, null, RandomSource.create(42));
        TextureAtlasSprite sprite = quads.isEmpty() ? model.getParticleIcon() : quads.getFirst().getSprite();
        NativeImage im = ((SpritePixels) sprite.contents()).worldkeepers$image();
        long r = 0, g = 0, b = 0, n = 0;
        for (int x = 0; x < sprite.contents().width(); x++) for (int y = 0; y < sprite.contents().height(); y++) {
            int c = im.getPixelRGBA(x, y);
            if (c >>> 24 < 40) continue;
            r += c & 255;
            g += c >> 8 & 255;
            b += c >> 16 & 255;
            n++;
        }
        n = Math.max(1, n);
        int c = (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
        if (quads.isEmpty() || !quads.getFirst().isTinted()) return c;
        return times(c, tint >= 0 ? tint : mc.getBlockColors().getColor(state, null, null, quads.getFirst().getTintIndex()));
    }

    private static int times(int a, int b) {
        return (a >> 16 & 255) * (b >> 16 & 255) / 255 << 16 | (a >> 8 & 255) * (b >> 8 & 255) / 255 << 8 | (a & 255) * (b & 255) / 255;
    }

    private static int mix(int a, int b, float t) {
        return (int) Mth.lerp(t, a >> 16 & 255, b >> 16 & 255) << 16 | (int) Mth.lerp(t, a >> 8 & 255, b >> 8 & 255) << 8 | (int) Mth.lerp(t, a & 255, b & 255);
    }

    /** What the open sky gives to a white block right now. */
    private static float[] light(Minecraft mc) {
        int c = ((LightPixels) mc.gameRenderer.lightTexture()).worldkeepers$pixels().getPixelRGBA(0, 15);
        return new float[]{(c & 255) / 255f, (c >> 8 & 255) / 255f, (c >> 16 & 255) / 255f};
    }

    // ------------------------------------------------------------ drawing

    static void draw(Matrix4f view, Matrix4f projection, Vec3 at, float[] fog) {
        Minecraft mc = Minecraft.getInstance();
        String here = Worldkeepers.ns(mc.level);
        boolean built = !stands.isEmpty() && ns.equals(here), ground = endless(mc.level);
        if (!on || !built && !ground || !ground && !Sky.active()) return;
        float seen = mc.gameRenderer.getRenderDistance();
        float[] light = light(mc);
        ask(mc, at, seen);
        boolean fresh = arrived(mc, at);
        double reach = reach(mc, view, at, seen), corner = 1 / Math.sqrt(1 + 1 / (projection.m00() * projection.m00()) + 1 / (projection.m11() * projection.m11()));
        // The near plane cuts away what the real chunks already show. It is flat, so the corners of the picture decide. What it leaves, the sheet cuts in a circle.
        projection = planes(seen * 4, Math.max(1, reach * corner), 4000).mul(projection);
        org.joml.FrustumIntersection frame = new org.joml.FrustumIntersection(new Matrix4f(projection).mul(view));
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        RenderSystem.disableBlend();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        if (ground) sheet(view, projection, at, fog, light, fresh, reach);
        int baked = 0;
        drawn = 0;
        if (built) for (Stand s : stands) {
            Shape shape = s.shape;
            if (shape.raw == null || shape.raw.colors().length == 0) continue;
            double dx = s.x + .5 - at.x, dz = s.z + .5 - at.z, d = Math.sqrt(dx * dx + dz * dz);
            if (d > 2600 || d + shape.radius < reach || ground && sheetLook.length > 0 && sewn.contains(s)) continue;
            if (!frame.testAab((float) dx - shape.radius, (float) (s.y - at.y), (float) dz - shape.radius, (float) dx + shape.radius, (float) (s.y - at.y) + shape.high, (float) dz + shape.radius)) continue;
            if ((shape.mesh == null || Math.abs(shape.lit - light[1]) > .04f) && baked++ == 0) bake(shape, light, s.turn);
            if (shape.mesh == null || shape.faces == 0) continue;
            Matrix4f m = new Matrix4f(view).translate((float) dx, (float) (s.y - at.y), (float) dz).rotate(Axis.YP.rotationDegrees(-90 * s.turn.ordinal())).translate(-.5f, 0, -.5f);
            drawn += shape.faces;
            shape.mesh.bind();
            shape.mesh.drawWithShader(m, projection, GameRenderer.getPositionColorShader());
            // Nobody sees so little haze, and the nearest buildings are the largest.
            if (Sky.haze(d) < .04f) continue;
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(fog[0], fog[1], fog[2], Sky.haze(d));
            shape.mesh.drawWithShader(m, projection, GameRenderer.getPositionShader());
            RenderSystem.setShaderColor(1, 1, 1, 1);
            RenderSystem.disableBlend();
        }
        VertexBuffer.unbind();
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        RenderSystem.enableBlend();
        RenderSystem.enableCull();
    }

    /** Turns the clip space of the game's projection into one with other near and far planes. */
    private static Matrix4f planes(double oldFar, double near, double far) {
        double n = GameRenderer.PROJECTION_Z_NEAR, a = -(oldFar + n) / (oldFar - n), b = -2 * oldFar * n / (oldFar - n), c = -(far + near) / (far - near), d = -2 * far * near / (far - near);
        return new Matrix4f().m22((float) (d / b)).m32((float) (d / b * a - c));
    }

    private static VertexBuffer upload(VertexBuffer to, MeshData data, VertexBuffer.Usage usage) {
        if (data == null) return to;
        if (to == null) to = new VertexBuffer(usage);
        to.bind();
        to.upload(data);
        return to;
    }

    /** The colour of one face of a building in this light. */
    private static float[] lit(float[] p, int o, int c, boolean across, float[] light) {
        boolean flat = p[o + 1] == p[o + 7], side = p[o] == p[o + 3] && p[o] == p[o + 6];
        float shade = flat ? 1 : side == across ? .8f : .6f, glow = 1 - (c >>> 24) / 255f;
        float[] rgb = new float[3];
        for (int k = 0; k < 3; k++) rgb[k] = Math.min(1, (c >> 16 - 8 * k & 255) / 255f * Mth.lerp(glow, shade * light[k], 1.2f));
        return rgb;
    }

    private static void bake(Shape s, float[] light, Rotation turn) {
        float[] p = s.raw.corners();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        boolean across = turn.ordinal() % 2 == 1;
        for (int i = 0; i < s.raw.colors().length; i++) {
            int o = i * 12;
            float[] rgb = lit(p, o, s.raw.colors()[i], across, light);
            for (int k = 0; k < 4; k++) b.addVertex(p[o + k * 3], p[o + k * 3 + 1], p[o + k * 3 + 2]).setColor(rgb[0], rgb[1], rgb[2], 1);
        }
        s.mesh = upload(s.mesh, b.build(), VertexBuffer.Usage.STATIC);
        s.faces = s.raw.colors().length;
        s.lit = light[1];
    }

    // ------------------------------------------------------------ land

    private static void sheet(Matrix4f view, Matrix4f projection, Vec3 at, float[] fog, float[] light, boolean fresh, double reach) {
        float[] look = {fog[0], fog[1], fog[2], light[0], light[1], light[2], Sky.haze(400)};
        float off = sheetLook.length == 0 ? 9 : 0;
        for (int i = 0; i < sheetLook.length; i++) off = Math.max(off, Math.abs(look[i] - sheetLook[i]));
        stale |= fresh;
        if (discarded != null && discarded.isDone()) {
            Woven gone = discarded.join();
            discarded = null;
            if (gone != null && gone.mesh != null) gone.mesh.close();
        }
        if (weaving != null && weaving.isDone()) {
            Woven w = weaving.join();
            weaving = null;
            // The server sends this land again only after the player has walked far enough, so it is kept for another try.
            misses = w == null ? misses + 1 : 0;
            if (w == null && misses > 3) land.clear();
            else if (w == null) stale = true;
            else if (!land.contains(w.of) && w.mesh != null) w.mesh.close();
            else if (land.contains(w.of)) {
                long start = System.nanoTime();
                if (w.mesh == null && sheet != null) {
                    sheet.close();
                    sheet = null;
                }
                sheet = upload(sheet, w.mesh, VertexBuffer.Usage.DYNAMIC);
                sheetTime = Math.max(sheetTime, System.nanoTime() - start);
                sheetAt = w.at;
                sheetLook = w.look;
                sheetReach = w.reach;
                sewn = w.with;
            }
        }
        if (discarded == null && weaving == null && !land.isEmpty() && (stale || off > .015f || at.distanceToSqr(sheetAt) > 144 || Math.abs(reach - sheetReach) > 12)) {
            Far f = land.getFirst();
            for (Far o : land) if (away(o, at) < away(f, at)) f = o;
            begin(f, at, fog.clone(), light, look, reach);
        }
        if (sheet == null || sheetLook.length == 0) return;
        sheet.bind();
        sheet.drawWithShader(new Matrix4f(view).translate((float) (sheetAt.x - at.x), (float) (sheetAt.y - at.y), (float) (sheetAt.z - at.z)), projection, GameRenderer.getPositionColorShader());
    }

    private static void begin(Far f, Vec3 at, float[] fog, float[] light, float[] look, double reach) {
        stale = false;
        cutReach = reach;
        // Those that real chunks show in part, and those that they may show in part before the next sheet is ready.
        Set<Stand> with = new HashSet<>();
        if (ns.equals(landNs)) for (Stand s : stands) {
            double d = Math.hypot(s.x + .5 - at.x, s.z + .5 - at.z);
            if (s.shape.raw != null && d - s.shape.radius < reach + 24 && d + s.shape.radius > reach - 24) with.add(s);
        }
        cut = (java.util.BitSet) near.clone();
        cutX = nearX;
        cutZ = nearZ;
        weaving = CompletableFuture.supplyAsync(() -> {
            if (soilOf != f) {
                // Reads the trees from the disk, so that the render thread finds them ready.
                Content.objects(Content.world(f.ns()), "zones").forEach(WorldSystem::trees);
                soil = Minecraft.getInstance().submit(() -> f.biomes().isEmpty() ? soil(f.ns()) : biomes(f.biomes())).join();
                soilOf = f;
            }
            BufferBuilder b = weave(f, at, fog, light);
            for (Stand s : with) sew(b, s, at, fog, light);
            return new Woven(f, at, look, reach, with, b.build());
        }, Util.backgroundExecutor()).exceptionally(e -> {
            Worldkeepers.LOG.error("The far land of {} cannot be drawn", f.ns(), e);
            return null;
        });
    }

    private static double away(Far f, Vec3 at) {
        return Math.hypot(f.x0() + f.n() * Far.STEP / 2 - at.x, f.z0() + f.n() * Far.STEP / 2 - at.z);
    }

    /** The biomes of the Overworld, by what lies on top. */
    private static int[][] biomes(List<String> ids) {
        var all = Minecraft.getInstance().level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME);
        int[][] out = new int[ids.size()][];
        for (int i = 0; i < out.length; i++) {
            String id = ids.get(i);
            var biome = all.get(net.minecraft.resources.ResourceLocation.parse(id));
            String top = id.matches(".*(snowy|frozen|ice|:grove|jagged).*") ? "snow_block" : id.matches(".*(desert|beach).*") ? "sand" : id.contains("badlands") ? "red_sand" : id.matches(".*(stony|gravel).*") ? "stone" : "grass_block";
            boolean trees = id.matches(".*(forest|taiga|jungle|grove|mangrove).*");
            out[i] = new int[]{paint(WorldSystem.state("minecraft:" + top), Direction.UP, biome == null ? -1 : biome.getGrassColor(0, 0)), paint(WorldSystem.state("minecraft:stone"), Direction.NORTH, -1),
                    times(biome == null ? 0x3F76E4 : biome.getWaterColor(), 0xC8C8C8), paint(WorldSystem.state("minecraft:oak_leaves"), Direction.UP, biome == null ? -1 : biome.getFoliageColor()), trees ? 70 : id.contains("savanna") ? 12 : 3};
        }
        return out;
    }

    /** Top, steep, wet and tree colour of every zone, and how many cells in a hundred are trees. */
    private static int[][] soil(String ns) {
        JsonObject gen = Content.obj(Content.world(ns), "gen");
        List<JsonObject> zones = Content.objects(Content.world(ns), "zones");
        int[][] out = new int[Math.max(1, zones.size())][];
        for (int i = 0; i < out.length; i++) {
            JsonObject z = zones.isEmpty() ? new JsonObject() : zones.get(i);
            String own = Content.str(z, "stone", "");
            out[i] = new int[]{paint(WorldSystem.state(Content.str(z, "top", "minecraft:grass_block")), Direction.UP, Content.color(Content.str(z, "grass", null), -1)),
                    paint(WorldSystem.state(own.isEmpty() ? Content.str(gen, "stone", "minecraft:stone") : own), Direction.NORTH, -1),
                    Content.str(gen, "fluid", "").contains("lava") ? 0xE0701C : times(Content.color(Content.str(z, "water", null), 0x3F76E4), 0xC8C8C8), 0, 0};
            var trees = WorldSystem.trees(z);
            if (trees == null) continue;
            out[i][3] = paint(trees.getKey(), Direction.UP, Content.color(Content.str(z, "grass", null), -1));
            out[i][4] = (int) (trees.getValue() * 100);
        }
        return out;
    }

    private static BufferBuilder weave(Far f, Vec3 at, float[] fog, float[] light) {
        sheetFaces = 0;
        if (yarn == null) yarn = new ByteBufferBuilder(1 << 20);
        BufferBuilder b = new BufferBuilder(yarn, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int cells = (f.n() - 1) / BIG;
        for (int i = 0; i < cells; i++) for (int k = 0; k < cells; k++) {
            boolean fine = fine(f, i, k, at);
            for (int u = 0; u < (fine ? BIG : 1); u++) for (int v = 0; v < (fine ? BIG : 1); v++) cell(b, f, i * BIG + u, k * BIG + v, fine ? 1 : BIG, at, fog, light);
        }
        return b;
    }

    /** The part of a building that lies beyond the real chunks. */
    private static void sew(BufferBuilder b, Stand s, Vec3 at, float[] fog, float[] light) {
        float[] p = s.shape.raw.corners();
        int[] colors = s.shape.raw.colors();
        int turn = s.turn.ordinal();
        float dx = (float) (s.x + .5 - at.x), dy = (float) (s.y - at.y), dz = (float) (s.z + .5 - at.z), least = (float) Math.max(0, cutReach - 12);
        float[] x = new float[4], z = new float[4];
        for (int i = 0; i < colors.length; i++) {
            int o = i * 12;
            for (int k = 0; k < 4; k++) {
                float u = p[o + k * 3] - .5f, w = p[o + k * 3 + 2] - .5f;
                x[k] = dx + (turn == 0 ? u : turn == 1 ? -w : turn == 2 ? -u : w);
                z[k] = dz + (turn == 0 ? w : turn == 1 ? u : turn == 2 ? -w : -u);
            }
            float mx = (x[0] + x[2]) / 2, mz = (z[0] + z[2]) / 2;
            if (mx * mx + mz * mz < least * least) continue;
            sheetFaces++;
            float[] rgb = lit(p, o, colors[i], turn % 2 == 1, light);
            for (int k = 0; k < 4; k++) {
                float h = Sky.haze(Math.sqrt(x[k] * x[k] + z[k] * z[k]));
                b.addVertex(x[k], dy + p[o + k * 3 + 1], z[k]).setColor(Math.min(1, Mth.lerp(h, rgb[0], fog[0])), Math.min(1, Mth.lerp(h, rgb[1], fog[1])), Math.min(1, Mth.lerp(h, rgb[2], fog[2])), 1);
            }
        }
    }

    private static boolean fine(Far f, int i, int k, Vec3 at) {
        double x = f.x0() + (i + .5) * BIG * Far.STEP - at.x, z = f.z0() + (k + .5) * BIG * Far.STEP - at.z;
        return x * x + z * z < FINE * FINE;
    }

    private static boolean solid(Far f, int i, int k, int w) {
        if (i < 0 || k < 0 || i + w >= f.n() || k + w >= f.n()) return false;
        int lo = 9999, hi = -9999;
        for (int c = 0; c < 4; c++) {
            int o = (i + c / 2 * w) * f.n() + k + c % 2 * w;
            if (f.zone()[o] < 0) return false;
            lo = Math.min(lo, f.y()[o]);
            hi = Math.max(hi, f.y()[o]);
        }
        // So steep is only the step from one island to the next.
        return hi - lo < 24 * w;
    }

    private static void cell(BufferBuilder b, Far f, int i, int k, int w, Vec3 at, float[] fog, float[] light) {
        if (!solid(f, i, k, w)) return;
        int n = f.n();
        float size = w * Far.STEP, x = (float) (f.x0() + i * Far.STEP - at.x), z = (float) (f.z0() + k * Far.STEP - at.z);
        // Close by only where the real land has not arrived.
        int cx = (Mth.floor(at.x + x + size / 2) >> 4) - cutX + 4, cz = (Mth.floor(at.z + z + size / 2) >> 4) - cutZ + 4;
        if (cx >= 0 && cz >= 0 && cx < 9 && cz < 9 && cut.get(cx * 9 + cz) && Math.max(Math.abs(x + size / 2), Math.abs(z + size / 2)) < 56) return;
        if (Math.hypot(x + size / 2, z + size / 2) + size < cutReach - 12) return;
        float low = (float) at.y + 1;
        float[] y = {f.y()[i * n + k] - low, f.y()[(i + w) * n + k] - low, f.y()[(i + w) * n + k + w] - low, f.y()[i * n + k + w] - low};
        float sx = (y[1] + y[2] - y[0] - y[3]) / 2 / size, sz = (y[2] + y[3] - y[0] - y[1]) / 2 / size, up = 1 / (1 + sx * sx + sz * sz);
        int zone = f.zone()[i * n + k], noise = (i * 73856093 ^ k * 19349663) >>> 7 & 1023;
        int[] of = soil[Math.min(soil.length - 1, zone & 63)];
        int c = zone > 63 ? of[2] : mix(noise % 100 < of[4] ? mix(of[0], of[3], .6f) : of[0], of[1], Mth.clamp((.7f - up) * 2, 0, .85f));
        // The same uneven light a block has on its sides, and a little noise so that it does not look like cloth.
        float shade = (up + up * sx * sx * .6f + up * sz * sz * .8f) * (.94f + .12f * noise / 1024);
        float[][] p = {{x, y[0], z}, {x + size, y[1], z}, {x + size, y[2], z + size}, {x, y[3], z + size}};
        for (float[] q : p) corner(b, q[0], q[1], q[2], c, shade, fog, light);
        sheetFaces++;
        for (int e = 0; e < 4; e++) {
            int ni = i + (e == 1 ? w : e == 3 ? -w : 0), nk = k + (e == 2 ? w : e == 0 ? -w : 0);
            boolean hole = !solid(f, ni, nk, w);
            if (!hole && (w == 1 || !fine(f, ni / BIG, nk / BIG, at))) continue;
            float[] l = p[e], r = p[(e + 1) % 4];
            float deep = hole ? 26 : 8;
            sheetFaces++;
            int stone = soil[Math.min(soil.length - 1, zone & 63)][1];
            corner(b, l[0], l[1], l[2], hole ? stone : c, .7f, fog, light);
            corner(b, r[0], r[1], r[2], hole ? stone : c, .7f, fog, light);
            corner(b, r[0], r[1] - deep, r[2], hole ? stone : c, .5f, fog, light);
            corner(b, l[0], l[1] - deep, l[2], hole ? stone : c, .5f, fog, light);
        }
    }

    private static void corner(BufferBuilder b, float x, float y, float z, int c, float shade, float[] fog, float[] light) {
        float h = Sky.haze(Math.sqrt(x * x + z * z));
        // Above 1 a colour starts again at 0.
        b.addVertex(x, y, z).setColor(Math.min(1, Mth.lerp(h, (c >> 16 & 255) / 255f * shade * light[0], fog[0])), Math.min(1, Mth.lerp(h, (c >> 8 & 255) / 255f * shade * light[1], fog[1])), Math.min(1, Mth.lerp(h, (c & 255) / 255f * shade * light[2], fog[2])), 1);
    }
}
