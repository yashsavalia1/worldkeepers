package dev.worldkeepers.client.world;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.Map;

/** Sky, fog and light of the world one is in. Glides to the new look when the story changes it. */
public final class Sky {
    private static final ResourceLocation SUN = ResourceLocation.withDefaultNamespace("textures/environment/sun.png"), MOON = ResourceLocation.withDefaultNamespace("textures/environment/moon_phases.png");
    private static final float[][] STARS = new float[900][];
    /** Fog r g b, sky r g b, light, fog near, fog far, stars, sun. */
    private static final float[] now = new float[11], goal = new float[11];
    private static String ns = "";
    private static JsonObject look = new JsonObject();
    private static JsonObject orb;
    private static int[][] planet;
    private static float[] haze;
    private static float edge;
    private static int age;
    private static boolean night, roofed;

    static {
        RandomSource r = RandomSource.create(1851);
        for (int i = 0; i < STARS.length; i++) {
            float y = r.nextFloat() * 1.1f - .1f, a = r.nextFloat() * Mth.TWO_PI, s = Mth.sqrt(Math.max(0, 1 - y * y));
            STARS[i] = new float[]{Mth.cos(a) * s, y, Mth.sin(a) * s, .12f + r.nextFloat() * r.nextFloat() * .4f, r.nextFloat() * Mth.TWO_PI, r.nextFloat()};
        }
    }

    private Sky() {}

    /** True while the camera is in one of our own dimensions. */
    public static boolean active() {
        return !ns.isEmpty();
    }

    static void tick(Minecraft mc) {
        String here = mc.level == null ? "" : Worldkeepers.ns(mc.level);
        if (here.equals("firstmark") || Content.obj(Content.world(here), "gen").size() == 0) here = "";
        boolean fresh = !here.equals(ns);
        ns = here;
        if (ns.isEmpty()) return;
        Vec3 at = mc.gameRenderer.getMainCamera().getPosition();
        if (fresh || age++ % 10 == 0) aim(at);
        for (int i = 0; i < now.length; i++) now[i] = fresh ? goal[i] : Mth.lerp(.05f, now[i], goal[i]);
        motes(mc, at);
        Air.tick(mc, at, roofed);
    }

    private static boolean holds(JsonObject when) {
        for (Map.Entry<String, JsonElement> e : when.entrySet()) {
            String is = Facts.client.getOrDefault(e.getKey(), Facts.UNKNOWN);
            JsonElement want = e.getValue();
            boolean ok = false;
            if (want.isJsonArray()) for (JsonElement w : want.getAsJsonArray()) ok |= w.getAsString().equals(is);
            else ok = want.getAsString().equals("known") ? !is.equals(Facts.UNKNOWN) : want.getAsString().equals(is);
            if (!ok) return false;
        }
        return true;
    }

    private static void aim(Vec3 at) {
        JsonObject world = Content.world(ns), gen = Content.obj(world, "gen");
        int mirror = Content.integer(gen, "mirror", 0);
        boolean other = mirror > 0 && at.x >= mirror / 2.;
        look = Content.obj(world, other && world.has("mirror_sky") ? "mirror_sky" : "sky");
        if (!other) for (JsonObject c : Content.objects(Content.file(ns), "changes")) {
            for (JsonObject op : Content.objects(c, "ops")) if (Content.str(op, "op", "").equals("skylook") && holds(Content.obj(c, "when"))) look = Content.obj(op, "sky");
        }
        int fog = Content.color(Content.str(look, "fog", null), 0xC0D8FF), sky = Content.color(Content.str(look, "sky", null), 0x78A7FF);
        roofed = Content.str(gen, "kind", "").equals("cavern");
        double limit = Content.num(gen, "edge", 0), r = Math.hypot(other ? at.x - mirror : at.x, at.z);
        edge = limit <= 0 ? 0 : (float) Mth.clamp((r - limit + 70) / 200, 0, 1);
        for (int i = 0; i < 3; i++) {
            goal[i] = Mth.lerp(edge * .75f, (fog >> 16 - 8 * i & 255) / 255f, new float[]{.95f, .92f, .85f}[i]);
            goal[i + 3] = (sky >> 16 - 8 * i & 255) / 255f;
        }
        goal[6] = (float) Math.max(.1, Content.num(look, "light", .1));
        goal[7] = (float) Content.num(look, "fog_near", 1000);
        goal[8] = (float) Content.num(look, "fog_far", 1000);
        // Nights are for looking at: the horizon glows, so that whatever stands there shows as a dark shape.
        night = Content.num(look, "time", Content.flag(look, "day", true) ? 6000 : 18000) > 12500;
        float dull = Mth.clamp((.42f - Math.max(goal[0], Math.max(goal[1], goal[2]))) / .2f, 0, 1);
        if (night) for (int i = 0; i < 3; i++) goal[i] = Math.min(1, goal[i] * (1 + .45f * dull) + (i == 2 ? .05f : .02f) * dull);
        if (night) goal[6] = Math.max(goal[6], .3f);
        goal[9] = night || Content.flag(look, "stars", false) ? 1 : 0;
        goal[10] = Content.flag(look, "sun", true) ? 1 : 0;
        JsonObject o = Content.obj(look, "orb");
        if (o != orb) {
            orb = o;
            planet = o.size() == 0 ? null : planet(Content.list(o, "colors"));
        }
    }

    public static float light() {
        return now[6];
    }

    /** Time of day as the sky shows it, or -1 where the clock runs. */
    public static float time() {
        double t = Content.num(look, "time", Content.flag(look, "day", true) ? -1 : 18000);
        if (t < 0) return -1;
        double d = Mth.frac(t / 24000 - .25);
        return (float) (d * 2 + .5 - Math.cos(d * Math.PI) / 2) / 3;
    }

    private static float day(float time) {
        // A look with its own fixed time already has the right colours.
        return time() >= 0 ? 1 : Mth.clamp(Mth.cos(time * Mth.TWO_PI) * 2 + .5f, 0, 1);
    }

    public static Vec3 color(float time) {
        float d = day(time);
        return new Vec3(now[3] * d, now[4] * d, now[5] * d);
    }

    /** How much of the sky's light the ground gets at night, 0 to 1. Moonlight, not lamplight: caves stay dark. */
    public static float moonlight() {
        return night ? .72f : 0;
    }

    /** True in worlds without daylight that have a sky. */
    public static boolean dusk() {
        return active() && !roofed && (night || !Content.flag(look, "day", true));
    }

    /** How much of a thing at this distance the air hides, 0 to 1. fog_far of a world is where most of it is gone: 300 thick, 1000 clear. */
    static float haze(double d) {
        double far = active() ? now[8] : 1000, near = active() ? Math.min(now[7], 300) / 4 : 75;
        // A gust brings mist by day.
        if (active() && !night && Minecraft.getInstance().level != null) far *= 1 - .5 * Air.moment(Minecraft.getInstance().level);
        return (float) (.94 * (1 - Math.exp(-Math.max(0, d - near) / Math.max(150, far))));
    }

    public static void fog() {
        Minecraft mc = Minecraft.getInstance();
        float seen = RenderSystem.getShaderFogEnd();
        if (mc.level != null && Skyline.endless(mc.level)) {
            // Where the real land ends it has to be as hazy as the drawn one that goes on. The game's fog is a smoothstep, this is its inverse.
            float t = (float) (.5 - Math.sin(Math.asin(1 - 2 * Math.max(.02f, haze(seen))) / 3)), start = seen * .15f;
            RenderSystem.setShaderFogStart(start);
            RenderSystem.setShaderFogEnd(start + (seen - start) / t);
            return;
        }
        float end = Math.min(seen, Math.max(now[8], 300));
        if (now[8] > 900) return;
        RenderSystem.setShaderFogStart(Math.min(Math.max(now[7], seen * .4f), end * .8f));
        RenderSystem.setShaderFogEnd(end);
    }

    /** The far landmarks of a world with the ordinary sky. */
    public static void landmarks(Matrix4f view, Matrix4f projection, net.minecraft.client.Camera camera) {
        if (!active() && camera.getFluidInCamera() == FogType.NONE) Skyline.draw(view, projection, camera.getPosition(), RenderSystem.getShaderFogColor());
    }

    private static void motes(Minecraft mc, Vec3 at) {
        if (night && planet == null && !mc.isPaused() && mc.level != null && age % 3 == 0) {
            RandomSource r = mc.level.random;
            int x = Mth.floor(at.x) + r.nextInt(44) - 22, z = Mth.floor(at.z) + r.nextInt(44) - 22, y = mc.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z);
            if (Math.abs(y - at.y) < 24) mc.level.addParticle(ParticleTypes.GLOW, x + r.nextDouble(), y + .4 + r.nextDouble() * 2.5, z + r.nextDouble(), 0, .01, 0);
        }
        if (edge <= 0 || mc.isPaused() || mc.level == null) return;
        RandomSource r = mc.level.random;
        for (int i = 0; i < 2 + edge * 14; i++) {
            double x = at.x + (r.nextDouble() - .5) * 40, y = at.y + (r.nextDouble() - .5) * 24, z = at.z + (r.nextDouble() - .5) * 40;
            if (i % 5 == 0) mc.level.addParticle(new BlockParticleOption(ParticleTypes.FALLING_DUST, BuiltInRegistries.BLOCK.get(Worldkeepers.id("paper")).defaultBlockState()), x, y, z, 0, 0, 0);
            else mc.level.addParticle(ParticleTypes.WHITE_ASH, x, y, z, 0, 0, 0);
        }
    }

    // ------------------------------------------------------------ drawing

    static final class Effects extends DimensionSpecialEffects {
        Effects() {
            super(192, true, SkyType.NORMAL, false, false);
        }

        @Override
        public float getCloudHeight() {
            // Above the tallest towers.
            var level = Minecraft.getInstance().level;
            return Content.flag(look, "clouds", false) && level != null ? Math.max(192, level.getMaxBuildHeight() - 45) : Float.NaN;
        }

        @Override
        public Vec3 getBrightnessDependentFogColor(Vec3 biome, float brightness) {
            float d = time() >= 0 ? 1 : brightness * .94f + .06f;
            return new Vec3(now[0] * d, now[1] * d, now[2] * d);
        }

        @Override
        public boolean isFoggyAt(int x, int z) {
            return false;
        }

        @Override
        public float[] getSunriseColor(float time, float partial) {
            return time() >= 0 ? null : super.getSunriseColor(time, partial);
        }
    }

    static void render(WorldRenderContext ctx) {
        if (ctx.camera().getFluidInCamera() != FogType.NONE) return;
        Matrix4f pose = ctx.positionMatrix();
        float partial = ctx.tickCounter().getGameTimeDeltaPartialTick(false), time = ctx.world().getTimeOfDay(partial), clock = ctx.world().getGameTime() % 100000 + partial;
        float[] fog = RenderSystem.getShaderFogColor();
        Vec3 sky = color(time);
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        int c = Content.color(Content.str(look, "haze", null), -1);
        haze = c == -1 ? null : new float[]{(c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f};
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int ring = 0; ring < 12; ring++) for (int i = 0; i < 32; i++) {
            dome(b, pose, fog, sky, i, ring);
            dome(b, pose, fog, sky, i + 1, ring);
            dome(b, pose, fog, sky, i + 1, ring + 1);
            dome(b, pose, fog, sky, i, ring + 1);
        }
        BufferUploader.drawWithShader(b.buildOrThrow());
        float stars = now[9] * (time() >= 0 ? 1 : ctx.world().getStarBrightness(partial) * 2);
        if (stars > .02f) stars(pose, stars, clock);
        if (now[10] > .02f) {
            Matrix4f turned = new Matrix4f(pose).rotate(Axis.YP.rotationDegrees(-90)).rotate(Axis.XP.rotationDegrees(time * 360));
            RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
            RenderSystem.setShaderColor(1, 1, 1, now[10]);
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            disc(turned, SUN, 30, 100, 1, 1);
            disc(turned, MOON, 20, -100, .25f, .5f);
            RenderSystem.setShaderColor(1, 1, 1, 1);
            RenderSystem.defaultBlendFunc();
            if (!night && !roofed) Air.rays(turned, clock, 1, .93f, .78f, now[10] * (float) Content.num(look, "rays", .5) * .3f * Mth.clamp(Mth.cos(time * Mth.TWO_PI) * 5 + .8f, 0, 1));
        }
        if (planet != null) orb(pose);
        else if (night && now[10] < .5f) moon(pose);
        aurora(pose, clock);
        if (!roofed) {
            float moment = Air.moment(ctx.world()), lit = night ? .3f : .92f;
            Air.clouds(pose, clock, Mth.lerp(lit, fog[0], 1), Mth.lerp(lit, fog[1], 1), Mth.lerp(lit, fog[2], 1), planet != null ? 0 : night ? .22f : .5f);
            if (night) Air.meteors(pose, clock, moment);
        }
        Skyline.draw(pose, ctx.projectionMatrix(), ctx.camera().getPosition(), fog);
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
    }

    private static void dome(BufferBuilder b, Matrix4f pose, float[] fog, Vec3 sky, int segment, int ring) {
        float pitch = Mth.lerp(ring / 12f, -.2f, Mth.HALF_PI), yaw = segment * Mth.TWO_PI / 32, up = Mth.clamp(pitch / Mth.HALF_PI * 1.7f, 0, 1);
        up = up * up * (3 - 2 * up);
        float[] c = {Mth.lerp(up, fog[0], (float) sky.x), Mth.lerp(up, fog[1], (float) sky.y), Mth.lerp(up, fog[2], (float) sky.z)};
        // A band a little above the horizon: at the horizon itself the sky has to meet the fog.
        if (haze != null) for (int i = 0; i < 3; i++) c[i] = Mth.lerp(.8f * (float) Math.exp(-Mth.square((pitch - .3f) / .2f)), c[i], haze[i]);
        b.addVertex(pose, Mth.cos(pitch) * Mth.cos(yaw) * 100, Mth.sin(pitch) * 100, Mth.cos(pitch) * Mth.sin(yaw) * 100).setColor(c[0], c[1], c[2], 1);
    }

    private static void stars(Matrix4f pose, float alpha, float clock) {
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (float[] s : STARS) {
            float a = alpha * Mth.clamp(s[1] * 5 + .5f, 0, 1) * (.7f + .3f * Mth.sin(clock * .06f + s[4])), warm = s[5];
            float h = Mth.sqrt(s[0] * s[0] + s[2] * s[2]) + 1e-4f, rx = -s[2] / h * s[3], rz = s[0] / h * s[3], ux = -s[0] / h * s[1] * s[3], uy = h * s[3], uz = -s[2] / h * s[1] * s[3];
            float x = s[0] * 95, y = s[1] * 95, z = s[2] * 95;
            int c = (int) (a * 255) << 24 | 0xFF0000 | (int) (225 + 30 * warm) << 8 | (int) (255 - 50 * warm);
            b.addVertex(pose, x - rx - ux, y - uy, z - rz - uz).setColor(c);
            b.addVertex(pose, x + rx - ux, y - uy, z + rz - uz).setColor(c);
            b.addVertex(pose, x + rx + ux, y + uy, z + rz + uz).setColor(c);
            b.addVertex(pose, x - rx + ux, y + uy, z - rz + uz).setColor(c);
        }
        BufferUploader.drawWithShader(b.buildOrThrow());
    }

    private static void disc(Matrix4f pose, ResourceLocation texture, float r, float y, float u, float v) {
        RenderSystem.setShaderTexture(0, texture);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        b.addVertex(pose, -r, y, -r).setUv(0, 0);
        b.addVertex(pose, r, y, -r).setUv(u, 0);
        b.addVertex(pose, r, y, r).setUv(u, v);
        b.addVertex(pose, -r, y, r).setUv(0, v);
        BufferUploader.drawWithShader(b.buildOrThrow());
    }

    private static void moon(Matrix4f pose) {
        float r = (float) Content.num(look, "moon", 26);
        if (r <= 0) return;
        Matrix4f m = new Matrix4f(pose).rotate(Axis.YP.rotationDegrees(-60)).rotate(Axis.ZP.rotationDegrees(48));
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < 32; i++) {
            b.addVertex(m, 0, 99, 0).setColor(.5f, .62f, .95f, .45f);
            for (int k = 0; k < 2; k++) b.addVertex(m, Mth.cos((i + k) * Mth.TWO_PI / 32) * r * 3, 99, Mth.sin((i + k) * Mth.TWO_PI / 32) * r * 3).setColor(.5f, .62f, .95f, 0);
        }
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        disc(m, MOON, r, 98, .25f, .5f);
        RenderSystem.defaultBlendFunc();
    }

    /** Curtains of light that wander over the northern half of the sky. */
    private static void aurora(Matrix4f pose, float clock) {
        JsonArray colors = Content.list(look, "aurora");
        if (colors.isEmpty() && (!night || planet != null)) return;
        int low = colors.isEmpty() ? 0x4FE0B0 : Content.color(colors.get(0).getAsString(), 0x4FE0B0), high = colors.size() < 2 ? 0x8A6BFF : Content.color(colors.get(1).getAsString(), 0x8A6BFF);
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int band = 0; band < 3; band++) for (int i = 0; i < 72; i++) for (int part = 0; part < 2; part++) for (int c = 0; c < 4; c++) {
            float u = i + (c == 1 || c == 2 ? 1 : 0), top = part + (c > 1 ? 1 : 0), t = clock * .004f + band * 2.1f;
            float yaw = -Mth.HALF_PI + (u / 72 - .5f) * 3.6f + band * .25f, wave = Mth.sin(u * .21f + t) * 6 + Mth.sin(u * .083f - t * .7f) * 11, far = 78 + wave, foot = 30 + band * 13 + Mth.sin(u * .13f + t * .6f) * 6;
            float glow = (.35f + .65f * Mth.square(Mth.sin(u * .37f + t * 1.7f + Mth.sin(u * .11f) * 3))) * Mth.sin(u / 72 * Mth.PI) * (top == 1 ? .34f : 0);
            int rgb = top < 1.5f ? low : high;
            b.addVertex(pose, Mth.cos(yaw) * far, foot + (top == 0 ? -5 : top == 1 ? 0 : 30), Mth.sin(yaw) * far).setColor((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, glow);
        }
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.defaultBlendFunc();
    }

    /** A blocky globe: sea, land and cloud, lit from the upper left. */
    private static int[][] planet(JsonArray colors) {
        int n = 36;
        int[][] out = new int[n][n];
        SimplexNoise noise = new SimplexNoise(RandomSource.create(11));
        for (int i = 0; i < n; i++) for (int k = 0; k < n; k++) {
            double x = (i + .5) / n * 2 - 1, y = (k + .5) / n * 2 - 1, d = x * x + y * y;
            if (d > 1) continue;
            double z = Math.sqrt(1 - d), land = noise.getValue(x * 1.4 + 3, y * 1.4, z * 1.4) + .4 * noise.getValue(x * 4, y * 4, z * 4), cloud = noise.getValue(x * 1.6 - 9, y * 4.5, z * 1.6);
            int c = Content.color(colors.get(Math.min(colors.size() - 1, cloud > .5 ? 2 : land > .25 ? 1 : 0)).getAsString(), 0x3060C0);
            double lit = Mth.clamp(.12 + 1.05 * Math.max(0, -.5 * x + .55 * y + .67 * z), 0, 1.1);
            int r = (int) Math.min(255, (c >> 16 & 255) * lit), g = (int) Math.min(255, (c >> 8 & 255) * lit), b = (int) Math.min(255, (c & 255) * lit + 8);
            out[i][k] = 0xFF000000 | r << 16 | g << 8 | b;
        }
        return out;
    }

    private static void orb(Matrix4f pose) {
        float size = (float) Content.num(orb, "size", 60), p = 2 * size / planet.length;
        Matrix4f m = new Matrix4f(pose).rotate(Axis.YP.rotationDegrees(-35)).rotate(Axis.XP.rotationDegrees((float) Content.num(orb, "height", 35)));
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < planet.length; i++) for (int k = 0; k < planet.length; k++) {
            if (planet[i][k] == 0) continue;
            float x = -size + i * p, y = -size + k * p;
            b.addVertex(m, x, y, -100).setColor(planet[i][k]);
            b.addVertex(m, x + p, y, -100).setColor(planet[i][k]);
            b.addVertex(m, x + p, y + p, -100).setColor(planet[i][k]);
            b.addVertex(m, x, y + p, -100).setColor(planet[i][k]);
        }
        BufferUploader.drawWithShader(b.buildOrThrow());
    }
}
