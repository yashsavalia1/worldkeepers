package dev.worldkeepers.client.events;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.ui.UiOptions;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.events.Weather;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;

/** The look of a rare weather: colour of sky, air and light, what drifts by, and one great thing overhead. Holds still for whoever asked for that. */
public final class WeatherClient {
    /** sky and air are colours, red, green and blue are what the light of the ground is multiplied by. */
    private record Look(int sky, int air, float red, float green, float blue) {}

    private static final int[] BOW = {0xE04848, 0xF08A30, 0xF0D040, 0x70C850, 0x40C0B0, 0x4890E0, 0x5860C8, 0x9860C8, 0xE878C0};
    private static String ns = "";
    private static Look look;
    private static float strength;
    private static Boolean told;

    private WeatherClient() {}

    static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(WeatherClient::tick);
        WorldRenderEvents.AFTER_SETUP.register(WeatherClient::sky);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            strength = 0;
            told = null;
        });
    }

    private static boolean steady() {
        return UiOptions.now.still || UiOptions.now.calm;
    }

    private static Look look(String ns) {
        return switch (ns) {
            case "firstmark" -> new Look(0x9C90E0, 0xD8D0F0, 1.02f, 1.0f, 1.08f);
            case "buried_sun" -> new Look(0xE0A060, 0xC88A58, 1.25f, 1.1f, .95f);
            case "last_migration" -> new Look(0xF0A860, 0xF0C488, 1.12f, 1.02f, .9f);
            case "sleeping_kingdom" -> new Look(0xB878D8, 0x9C80C8, 1.04f, .95f, 1.14f);
            case "bone_orchard" -> new Look(0x7A4A80, 0xB88878, 1.06f, .9f, .92f);
            case "borrowed_moon" -> new Look(0x2468A8, 0x386C90, .9f, 1.04f, 1.2f);
            case "seventh_expedition" -> new Look(0x344438, 0x707C68, .8f, .88f, .8f);
            case "false_heaven" -> new Look(0x503C80, 0xF09A78, 1.0f, .8f, .72f);
            default -> null;
        };
    }

    private static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            strength = 0;
            return;
        }
        boolean steady = steady();
        if ((told == null || told != steady) && ClientPlayNetworking.canSend(Weather.Steady.TYPE)) {
            told = steady;
            ClientPlayNetworking.send(new Weather.Steady(steady));
        }
        if (mc.isPaused()) return;
        String which = Facts.client.getOrDefault("events:weather", ""), phase = Facts.client.getOrDefault("events:sky", "");
        boolean here = which.equals(Worldkeepers.ns(mc.level));
        // No leftover colour in the world one has just walked into.
        if (!ns.equals(Worldkeepers.ns(mc.level))) strength = 0;
        if (here && !which.equals(ns)) {
            ns = which;
            look = look(ns);
            strength = 0;
        }
        float goal = !here || look == null ? 0 : phase.equals("on") ? 1 : phase.equals("sign") ? .25f : 0;
        strength = Mth.approach(strength, goal, here ? .008f : .05f);
        if (strength > .1f) motes(mc, mc.gameRenderer.getMainCamera().getPosition(), steady);
    }

    private static void motes(Minecraft mc, Vec3 at, boolean steady) {
        RandomSource r = mc.level.random;
        int n = Math.round((steady ? 2 : 5) * (ns.equals("buried_sun") ? 4 : 1) * strength);
        for (int i = 0; i < n; i++) {
            double x = at.x + (r.nextDouble() - .5) * 28, z = at.z + (r.nextDouble() - .5) * 28, y = at.y + r.nextDouble() * 10 - 2;
            switch (ns) {
                case "firstmark" -> mc.level.addParticle(dust(BOW[r.nextInt(BOW.length)], .7f), x, y, z, 0, 0, 0);
                case "buried_sun" -> mc.level.addParticle(i % 8 == 0 ? ParticleTypes.SMALL_FLAME : ParticleTypes.SNOWFLAKE, x, y + 3, z, 0, -.04, 0);
                case "last_migration" -> mc.level.addParticle(i == 0 ? ParticleTypes.CHERRY_LEAVES : ParticleTypes.CLOUD, x, y, z, steady ? 0 : .5, 0, 0);
                case "sleeping_kingdom" -> mc.level.addParticle(ParticleTypes.END_ROD, x, y - 2, z, 0, .05, 0);
                case "bone_orchard" -> mc.level.addParticle(i == 0 ? ParticleTypes.SPORE_BLOSSOM_AIR : dust(0xE8B070, .8f), x, y, z, 0, 0, 0);
                case "borrowed_moon" -> mc.level.addParticle(ParticleTypes.END_ROD, x, y - 3, z, 0, steady ? .08 : .3, 0);
                case "seventh_expedition" -> {
                    if (i == 0) mc.level.addParticle(ParticleTypes.ELECTRIC_SPARK, x, at.y - 1 + r.nextDouble(), z, 0, .1, 0);
                }
                case "false_heaven" -> mc.level.addParticle(i < 2 ? ParticleTypes.GLOW : ParticleTypes.CHERRY_LEAVES, x, y, z, 0, .01, 0);
                default -> {}
            }
        }
    }

    private static DustParticleOptions dust(int rgb, float size) {
        return new DustParticleOptions(new Vector3f((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f), size);
    }

    // ------------------------------------------------------------ air and light, asked by the mixins

    /** How much of the weather's colour the air has taken, 0 while there is none. */
    public static float thick() {
        return look == null ? 0 : .65f * strength;
    }

    public static int air() {
        return look == null ? 0 : look.air;
    }

    /** What the light is multiplied by: 0 red, 1 green, 2 blue. */
    public static float light(int channel) {
        return look == null ? 1 : Mth.lerp(strength, 1, channel == 0 ? look.red : channel == 1 ? look.green : look.blue);
    }

    // ------------------------------------------------------------ overhead

    private static void sky(WorldRenderContext ctx) {
        if (strength < .01f || look == null || ctx.camera().getFluidInCamera() != FogType.NONE || !ns.equals(Worldkeepers.ns(ctx.world()))) return;
        Matrix4f pose = ctx.positionMatrix();
        boolean steady = steady();
        float clock = steady ? 400 : ctx.world().getGameTime() % 100000 + ctx.tickCounter().getGameTimeDeltaPartialTick(false);
        Matrix4fStack view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.identity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        dome(b, pose);
        switch (ns) {
            case "firstmark" -> bow(b, pose);
            case "last_migration" -> streaks(b, pose, clock);
            case "sleeping_kingdom" -> feathers(b, pose, clock);
            case "bone_orchard" -> giants(b, pose, clock);
            case "borrowed_moon" -> rain(b, pose, clock);
            case "seventh_expedition" -> bolts(b, pose, clock, steady);
            case "false_heaven" -> evening(b, pose, clock);
            default -> {}
        }
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        view.popMatrix();
        RenderSystem.applyModelViewMatrix();
    }

    private static void dot(BufferBuilder b, Matrix4f pose, float yaw, float pitch, float far, int rgb, float alpha) {
        b.addVertex(pose, Mth.cos(pitch) * Mth.cos(yaw) * far, Mth.sin(pitch) * far, Mth.cos(pitch) * Mth.sin(yaw) * far)
                .setColor((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, Mth.clamp(alpha, 0, 1));
    }

    /** A patch of sky between two bearings and two heights, with its own strength at foot and top. */
    private static void patch(BufferBuilder b, Matrix4f pose, float yaw, float wide, float low, float high, float far, int rgb, float foot, float top) {
        dot(b, pose, yaw, low, far, rgb, foot);
        dot(b, pose, yaw + wide, low, far, rgb, foot);
        dot(b, pose, yaw + wide, high, far, rgb, top);
        dot(b, pose, yaw, high, far, rgb, top);
    }

    private static void dome(BufferBuilder b, Matrix4f pose) {
        // Nothing at the horizon, where sky has to meet air.
        for (int i = 0; i < 24; i++) for (int ring = 0; ring < 5; ring++)
            patch(b, pose, i * Mth.TWO_PI / 24, Mth.TWO_PI / 24, ring * .31f, ring == 4 ? Mth.HALF_PI : (ring + 1) * .31f, 100, look.sky, .65f * strength * Math.min(1, ring / 2f), .65f * strength * Math.min(1, (ring + 1) / 2f));
    }

    private static void bow(BufferBuilder b, Matrix4f pose) {
        for (int band = 0; band < BOW.length; band++) for (int i = 0; i < 40; i++) for (int c = 0; c < 4; c++) {
            float a = (i + (c == 1 || c == 2 ? 1 : 0)) * Mth.PI / 40, r = 58 - (band + (c > 1 ? 1 : 0)) * 1.3f;
            int rgb = BOW[band];
            b.addVertex(pose, Mth.cos(a) * r, Mth.sin(a) * r - 6, -72).setColor((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, .5f * strength * Mth.clamp(Mth.sin(a) * 2.5f, 0, 1));
        }
    }

    private static void streaks(BufferBuilder b, Matrix4f pose, float clock) {
        RandomSource r = RandomSource.create(5);
        for (int i = 0; i < 70; i++) {
            float pitch = .08f + r.nextFloat() * 1.1f, speed = .004f + r.nextFloat() * .006f, yaw = r.nextFloat() * Mth.TWO_PI + clock * speed;
            float a = strength * (.25f + .3f * r.nextFloat());
            dot(b, pose, yaw, pitch, 92, 0xFFF0C8, 0);
            dot(b, pose, yaw + .3f, pitch, 92, 0xFFF0C8, a);
            dot(b, pose, yaw + .3f, pitch + .008f, 92, 0xFFF0C8, a);
            dot(b, pose, yaw, pitch + .008f, 92, 0xFFF0C8, 0);
        }
    }

    private static void feathers(BufferBuilder b, Matrix4f pose, float clock) {
        RandomSource r = RandomSource.create(9);
        for (int i = 0; i < 90; i++) {
            float up = Mth.frac(r.nextFloat() + clock * (.0004f + r.nextFloat() * .0005f)), pitch = up * 1.4f;
            float yaw = r.nextFloat() * Mth.TWO_PI + .05f * Mth.sin(clock * .02f + i), s = .008f + r.nextFloat() * .014f, a = .8f * strength * Mth.sin(up * Mth.PI);
            dot(b, pose, yaw, pitch - s * 2, 90, 0xFFF4FF, a * .3f);
            dot(b, pose, yaw + s, pitch, 90, 0xFFF4FF, a);
            dot(b, pose, yaw + s * .3f, pitch + s * 2.4f, 90, 0xF0D8FF, a);
            dot(b, pose, yaw - s * .6f, pitch + s * .4f, 90, 0xF0D8FF, a);
        }
    }

    /** Three tall shapes on their way home, as far off as the hills. */
    private static void giants(BufferBuilder b, Matrix4f pose, float clock) {
        for (int i = 0; i < 3; i++) {
            float yaw = i * 2.2f + clock * .00035f, size = 1 - i * .18f, step = .025f * Mth.sin(clock * .045f + i * 2), a = .55f * strength;
            int c = 0x2A1830;
            for (int leg = -1; leg <= 1; leg += 2) patch(b, pose, yaw + leg * .06f * size + leg * step - .018f * size, .036f * size, -.05f, .3f * size, 96, c, a * .7f, a);
            patch(b, pose, yaw - .1f * size, .2f * size, .28f * size, .52f * size, 96, c, a, a);
            patch(b, pose, yaw - .15f * size, .045f * size, .2f * size, .5f * size, 96, c, a * .5f, a);
            patch(b, pose, yaw + .11f * size, .045f * size, .22f * size, .5f * size, 96, c, a * .5f, a);
            patch(b, pose, yaw - .04f * size, .09f * size, .52f * size, .63f * size, 96, c, a, a * .8f);
        }
    }

    private static void rain(BufferBuilder b, Matrix4f pose, float clock) {
        RandomSource r = RandomSource.create(13);
        for (int i = 0; i < 140; i++) {
            float up = Mth.frac(r.nextFloat() + clock * (.004f + r.nextFloat() * .004f)), yaw = r.nextFloat() * Mth.TWO_PI, pitch = up * 1.3f - .05f;
            patch(b, pose, yaw, .003f, pitch, pitch + .09f, 88, 0xB8E8FF, 0, .7f * strength * Mth.sin(up * Mth.PI));
        }
    }

    /** Lightning that only shows. For a still picture it stands there, faint. */
    private static void bolts(BufferBuilder b, Matrix4f pose, float clock, boolean steady) {
        long turn = steady ? 7 : (long) (clock / 70);
        float age = steady ? 0 : clock % 70, a = strength * (steady ? .25f : Math.max(0, 1 - age / 18));
        if (a <= 0) return;
        RandomSource r = RandomSource.create(turn * 7919 + 3);
        r.nextFloat();
        for (int n = 0; n < 2; n++) {
            float yaw = r.nextFloat() * Mth.TWO_PI, pitch = .9f + r.nextFloat() * .4f;
            for (int i = 0; i < 9 && pitch > .1f; i++) {
                float to = yaw + (r.nextFloat() - .5f) * .14f, down = pitch - .07f - r.nextFloat() * .07f;
                dot(b, pose, yaw, pitch, 85, 0xF0FFD0, a);
                dot(b, pose, yaw + .006f, pitch, 85, 0xF0FFD0, a);
                dot(b, pose, to + .006f, down, 85, 0xF0FFD0, a);
                dot(b, pose, to, down, 85, 0xF0FFD0, a);
                yaw = to;
                pitch = down;
            }
        }
    }

    private static void evening(BufferBuilder b, Matrix4f pose, float clock) {
        for (int i = 0; i < 24; i++) {
            float yaw = i * Mth.TWO_PI / 24, w = Mth.TWO_PI / 24;
            patch(b, pose, yaw, w, .02f, .2f, 95, 0xFF7048, 0, .75f * strength);
            patch(b, pose, yaw, w, .2f, .55f, 95, 0xFF7048, .75f * strength, 0);
        }
        RandomSource r = RandomSource.create(21);
        for (int i = 0; i < 160; i++) {
            float yaw = r.nextFloat() * Mth.TWO_PI, pitch = .45f + r.nextFloat() * .95f, s = .002f + r.nextFloat() * .003f;
            float a = strength * (.6f + .4f * Mth.sin(clock * .05f + i));
            patch(b, pose, yaw, s / Mth.cos(pitch), pitch, pitch + s, 94, 0xFFF4D8, a, a);
        }
    }
}
