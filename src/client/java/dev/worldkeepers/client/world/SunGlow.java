package dev.worldkeepers.client.world;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Facts;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/** The star of the Buried Sun: a breath of light around the caged egg, seen through any distance, and the sparks it sheds. */
public final class SunGlow {
    /** Middle and radius of the sun. Stoke stands at 0, 112, 0, and buried_sun_builds.py puts the sun 72 above that. */
    private static final Vec3 SUN = new Vec3(.5, 184.5, .5);
    private static final float R = 62;
    private static float shown;

    private SunGlow() {}

    static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(SunGlow::tick);
        WorldRenderEvents.AFTER_TRANSLUCENT.register(SunGlow::draw);
    }

    private static boolean here(Minecraft mc) {
        return mc.level != null && Worldkeepers.ns(mc.level).equals("buried_sun");
    }

    /** In and out once in seven seconds, slower in than out, like somebody asleep. */
    private static float breath(double ticks) {
        double t = ticks / 140 % 1;
        return (float) (t < .6 ? .5 - .5 * Math.cos(Math.PI * t / .6) : .5 + .5 * Math.cos(Math.PI * (t - .6) / .4));
    }

    private static void tick(Minecraft mc) {
        if (!here(mc)) {
            shown = 0;
            return;
        }
        String end = Facts.client.getOrDefault("buried_sun:resolution", "");
        shown = Mth.lerp(.05f, shown, end.equals("free") || end.equals("share") ? 0 : end.equals("keep") ? .75f : 1);
        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        double far = eye.distanceTo(SUN);
        if (shown < .1 || far > 190 || mc.isPaused()) return;
        RandomSource r = mc.level.random;
        for (int i = 0; i < 3; i++) {
            double a = r.nextDouble() * Mth.TWO_PI, h = r.nextDouble() * 2 - 1, s = Math.sqrt(1 - h * h) * (R + 7);
            mc.level.addAlwaysVisibleParticle(i == 0 ? ParticleTypes.LAVA : ParticleTypes.FALLING_LAVA, true, SUN.x + Math.cos(a) * s, SUN.y + h * (R + 7), SUN.z + Math.sin(a) * s, 0, -.02, 0);
        }
        // Embers drift down over the bridge and the streets, wherever one stands.
        if (far > R + 4) mc.level.addAlwaysVisibleParticle(ParticleTypes.FLAME, true, eye.x + r.nextGaussian() * 14, eye.y + 6 + r.nextDouble() * 8, eye.z + r.nextGaussian() * 14, r.nextGaussian() * .01, -.03, r.nextGaussian() * .01);
    }

    private static void draw(WorldRenderContext c) {
        Minecraft mc = Minecraft.getInstance();
        if (!here(mc) || shown < .02 || c.matrixStack() == null) return;
        Vec3 eye = c.camera().getPosition(), to = SUN.subtract(eye);
        double far = to.length();
        if (far < R - 2) return;
        float breath = breath(mc.level.getGameTime() + (double) c.tickCounter().getGameTimeDeltaPartialTick(false));
        PoseStack pose = c.matrixStack();
        pose.pushPose();
        // Beyond what is drawn it comes nearer and shrinks, so that it looks the same from the far end of the world.
        double limit = mc.gameRenderer.getRenderDistance() * .92, k = Math.min(1, limit / far);
        pose.translate(to.x * k, to.y * k, to.z * k);
        pose.mulPose(new Quaternionf(c.camera().rotation()));
        pose.scale((float) k, (float) k, (float) k);
        Matrix4f m = pose.last().pose();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableDepthTest();
        // Seen from far off the haze would hide it: then the halo does all the work, and through everything thin.
        float mist = Mth.clamp((float) (far - 110) / 260, 0, 1), swell = 1 + .035f * breath;
        halo(m, R * 1.02f * swell, R * (1.5f + .16f * breath), .30f + .12f * breath, 0xFFC24A, 0);
        halo(m, R * 1.2f, R * (2.5f + .4f * breath), .17f + .08f * breath, 0xFF8A2A, 0);
        disc(m, R * 1.04f * swell, mist * .85f, 0xFFD873, 0xFF9A2A);
        RenderSystem.disableDepthTest();
        halo(m, R * .2f, R * (3.6f + .5f * breath), (.05f + .11f * mist) * (.8f + .4f * breath), 0xF26A1B, R * .2f);
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        pose.popPose();
    }

    private static final int N = 72;

    private static void disc(Matrix4f m, float r, float alpha, int mid, int rim) {
        if (alpha < .01) return;
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
        put(b, m, 0, 0, mid, alpha);
        for (int i = 0; i <= N; i++) put(b, m, Mth.cos(i * Mth.TWO_PI / N) * r, Mth.sin(i * Mth.TWO_PI / N) * r, rim, alpha);
        BufferUploader.drawWithShader(b.buildOrThrow());
    }

    /** Light that fades from r0 to nothing at r1, in three steps so that it falls off softly. fill: how far it reaches inwards. */
    private static void halo(Matrix4f m, float r0, float r1, float alpha, int color, float fill) {
        float[] at = {fill > 0 ? 0 : r0 * .94f, r0, Mth.lerp(.28f, r0, r1), Mth.lerp(.6f, r0, r1), r1}, how = {fill > 0 ? 1 : 0, 1, .46f, .15f, 0};
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int k = 0; k < 4; k++) for (int i = 0; i < N; i++) {
            float a = i * Mth.TWO_PI / N, z = (i + 1) * Mth.TWO_PI / N;
            put(b, m, Mth.cos(a) * at[k], Mth.sin(a) * at[k], color, alpha * how[k]);
            put(b, m, Mth.cos(z) * at[k], Mth.sin(z) * at[k], color, alpha * how[k]);
            put(b, m, Mth.cos(z) * at[k + 1], Mth.sin(z) * at[k + 1], color, alpha * how[k + 1]);
            put(b, m, Mth.cos(a) * at[k + 1], Mth.sin(a) * at[k + 1], color, alpha * how[k + 1]);
        }
        BufferUploader.drawWithShader(b.buildOrThrow());
    }

    private static void put(BufferBuilder b, Matrix4f m, float x, float y, int c, float alpha) {
        b.addVertex(m, x, y, 0).setColor((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, Mth.clamp(alpha * shown, 0, 1));
    }
}
