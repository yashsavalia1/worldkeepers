package dev.worldkeepers.client.world;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.worldkeepers.Worldkeepers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.AmbientParticleSettings;
import net.minecraft.world.level.block.GrassBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** What moves in sky and air: thin clouds, sunbeams, shooting stars, and now and then a gust. */
final class Air {
    private static final int N = 128, EVERY = 9600, LONG = 1800;
    private static ResourceLocation wisps;

    private Air() {}

    /** 0 most of the time, up to 1 while a moment lasts. It hangs on the clock of the world, so all players share it. */
    static float moment(ClientLevel level) {
        long t = level.getGameTime() % EVERY - (EVERY - LONG);
        return t < 0 ? 0 : Math.min(1, 1.8f * Mth.sin((float) t / LONG * Mth.PI));
    }

    static void tick(Minecraft mc, Vec3 at, boolean roofed) {
        if (mc.isPaused()) return;
        ClientLevel level = mc.level;
        RandomSource r = level.random;
        float gust = moment(level);
        AmbientParticleSettings own = level.getBiome(BlockPos.containing(at)).value().getAmbientParticle().orElse(null);
        int n = (own == null && r.nextInt(3) == 0 ? 1 : 0) + (int) (gust * 4 + r.nextFloat());
        for (int i = 0; i < n; i++) {
            BlockPos p = BlockPos.containing(at.x + r.nextGaussian() * 13, at.y + r.nextDouble() * 9 - 2, at.z + r.nextGaussian() * 13);
            int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getX(), p.getZ());
            if (!level.getBlockState(p).isAir() || !roofed && p.getY() < ground) continue;
            ParticleOptions what = own != null ? own.getOptions() : level.getBlockState(p.atY(ground - 1)).getBlock() instanceof GrassBlock ? ParticleTypes.SPORE_BLOSSOM_AIR : ParticleTypes.WHITE_ASH;
            level.addParticle(what, p.getX() + r.nextDouble(), p.getY() + r.nextDouble(), p.getZ() + r.nextDouble(), gust * .3, 0, gust * .12);
        }
    }

    /** Noise that repeats at its edges, so that the clouds never end. */
    private static ResourceLocation wisps() {
        if (wisps != null) return wisps;
        RandomSource r = RandomSource.create(77);
        float[][] sum = new float[N][N];
        for (int cells = 4, k = 0; cells <= 64; cells *= 2, k++) {
            float[][] g = new float[cells][cells];
            for (float[] row : g) for (int i = 0; i < cells; i++) row[i] = r.nextFloat();
            // Stretched along the wind.
            int across = cells, along = Math.max(2, cells / 2);
            for (int i = 0; i < N; i++) for (int j = 0; j < N; j++) {
                float x = (float) i * along / N, y = (float) j * across / N, u = Mth.frac(x), v = Mth.frac(y);
                int a = (int) x, b = (int) y, c = (a + 1) % along, d = (b + 1) % across;
                sum[i][j] += Mth.lerp2(u * u * (3 - 2 * u), v * v * (3 - 2 * v), g[a][b], g[c][b], g[a][d], g[c][d]) / (1 << k + 1);
            }
        }
        NativeImage im = new NativeImage(N, N, false);
        for (int i = 0; i < N; i++) for (int j = 0; j < N; j++) im.setPixelRGBA(i, j, (int) (255 * Mth.clamp((sum[i][j] - .5f) * 4, 0, 1)) << 24 | 0xFFFFFF);
        return wisps = Minecraft.getInstance().getTextureManager().register("worldkeepers_wisps", new DynamicTexture(im));
    }

    /** Thin clouds high above the thick ones, lit by the colour given. */
    static void clouds(Matrix4f pose, float clock, float r, float g, float b, float alpha) {
        if (alpha < .01f) return;
        RenderSystem.setShaderTexture(0, wisps());
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        BufferBuilder o = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int ring = 0; ring < 8; ring++) for (int i = 0; i < 24; i++) for (int c = 0; c < 4; c++) {
            float far = (ring + (c == 1 || c == 2 ? 1 : 0)) / 8f, a = (i + c / 2) * Mth.TWO_PI / 24, x = Mth.cos(a) * far * 92, z = Mth.sin(a) * far * 92;
            o.addVertex(pose, x, 26 - 18 * far * far, z).setUv(x / 190 + clock * .00004f, z / 190 + clock * .000008f).setColor(r, g, b, alpha * (1 - far * far));
        }
        BufferUploader.drawWithShader(o.buildOrThrow());
    }

    /** Beams that fan out around the sun. Whatever stands before it cuts them, because the sky is drawn first. */
    static void rays(Matrix4f sun, float clock, float r, float g, float b, float alpha) {
        if (alpha < .01f) return;
        add();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder o = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < 18; i++) {
            float a = i * Mth.TWO_PI / 18 + .5f * Mth.sin(i * 7.3f) + clock * .0004f * (i % 2 == 0 ? 1 : -.6f), wide = .06f + .05f * Mth.sin(i * 3.1f), reach = 75 + 45 * Mth.sin(i * 5.7f + clock * .003f), k = alpha * (.6f + .4f * Mth.sin(clock * .011f + i * 2.4f));
            for (int c = 0; c < 3; c++) {
                float t = a + (c - 1) * wide;
                o.addVertex(sun, c == 1 ? 0 : Mth.cos(t) * reach, 99, c == 1 ? 0 : Mth.sin(t) * reach).setColor(r, g, b, c == 1 ? k : 0);
            }
        }
        BufferUploader.drawWithShader(o.buildOrThrow());
        RenderSystem.defaultBlendFunc();
    }

    /** One now and then, many while a moment lasts. */
    static void meteors(Matrix4f pose, float clock, float moment) {
        BufferBuilder o = null;
        for (int k = 0; k < 4; k++) {
            float t = clock / 24 + k * .27f;
            RandomSource r = RandomSource.create((long) Math.floor(t) * 31 + k * 7919L);
            r.nextFloat();
            if (r.nextFloat() > .02f + .7f * moment) continue;
            float u = Mth.frac(t), a = r.nextFloat() * Mth.TWO_PI, h = .35f + r.nextFloat() * .5f, run = .5f + r.nextFloat() * .4f;
            if (o == null) {
                add();
                RenderSystem.setShader(GameRenderer::getPositionColorShader);
                o = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
            }
            for (int c = 0; c < 3; c++) {
                float at = c == 0 ? Math.max(0, u - .3f) : u, yaw = a + at * run, up = h - at * run * .4f + (c - 1.5f) * .006f * Math.min(c, 1);
                o.addVertex(pose, Mth.cos(yaw) * Mth.cos(up) * 90, Mth.sin(up) * 90, Mth.sin(yaw) * Mth.cos(up) * 90).setColor(.85f, .93f, 1, c == 0 ? 0 : Mth.sin(u * Mth.PI));
            }
        }
        if (o == null) return;
        BufferUploader.drawWithShader(o.buildOrThrow());
        RenderSystem.defaultBlendFunc();
    }

    private static void add() {
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
    }
}
