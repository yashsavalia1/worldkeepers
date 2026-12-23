package dev.worldkeepers.client.events;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.ui.UiOptions;
import dev.worldkeepers.events.Tracks;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/** The prints of a hunt: flat little shapes on the ground, one after the other, that fade in ahead of whoever follows. */
final class Prints {
    private static final double SEEN = 44;
    /** Boxes per shape: middle x, middle z, half width, half length, in blocks. z points ahead. */
    private static final float[][][] SHAPES = {
            {{-.09f, 0, .06f, .15f}, {.09f, 0, .06f, .15f}, {-.09f, -.23f, .035f, .035f}, {.09f, -.23f, .035f, .035f}},
            {{0, .09f, .1f, .15f}, {0, -.17f, .085f, .075f}},
            {{0, 0, .13f, .13f}, {0, .34f, .035f, .16f}},
            {{0, -.08f, .15f, .13f}, {-.17f, .12f, .05f, .06f}, {-.06f, .17f, .05f, .06f}, {.06f, .17f, .05f, .06f}, {.17f, .12f, .05f, .06f}},
            {{0, .1f, .03f, .15f}, {-.1f, .1f, .03f, .1f}, {.1f, .1f, .03f, .1f}, {0, -.13f, .03f, .1f}},
            {{0, 0, .26f, .26f}, {.33f, .2f, .07f, .07f}, {-.3f, -.24f, .05f, .05f}},
            {{0, 0, .07f, .17f}, {-.1f, -.05f, .05f, .09f}, {.1f, -.05f, .05f, .09f}}};

    private static final class Print {
        double x, z, y;
        float yaw;
        boolean found;
        long tried;
    }

    private static final List<Print> ALL = new ArrayList<>();
    private static Tracks now;

    private Prints() {}

    static void init() {
        ClientPlayNetworking.registerGlobalReceiver(Tracks.TYPE, (t, ctx) -> show(t));
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> mc.execute(() -> show(null)));
        ClientTickEvents.END_CLIENT_TICK.register(Prints::settle);
        WorldRenderEvents.AFTER_TRANSLUCENT.register(Prints::render);
    }

    private static void show(Tracks t) {
        ALL.clear();
        now = t == null || t.path().size() < 2 ? null : t;
        if (now == null) return;
        double left = 0;
        int n = 0;
        for (int i = 1; i < t.path().size(); i++) {
            Vec3 a = t.path().get(i - 1), way = t.path().get(i).subtract(a);
            double d = way.length();
            if (d < .01) continue;
            way = way.scale(1 / d);
            for (; left < d; left += 1.15) {
                Print p = new Print();
                double side = n++ % 2 == 0 ? .24 : -.24;
                p.x = a.x + way.x * left - way.z * side;
                p.z = a.z + way.z * left + way.x * side;
                p.y = a.y + way.y * left;
                p.yaw = (float) Mth.atan2(way.x, way.z) + (n * 37 % 11 - 5) * .03f;
                ALL.add(p);
            }
            left -= d;
        }
    }

    private static boolean here(Minecraft mc) {
        return now != null && mc.level != null && mc.player != null && Worldkeepers.ns(mc.level).equals(now.ns());
    }

    /** Looks for the ground under a few prints per tick. */
    private static void settle(Minecraft mc) {
        if (!here(mc)) return;
        int n = 0;
        for (Print p : ALL) {
            if (p.found || p.tried > mc.level.getGameTime() || mc.player.distanceToSqr(p.x, mc.player.getY(), p.z) > SEEN * SEEN) continue;
            if (++n > 24) return;
            p.tried = mc.level.getGameTime() + 40;
            Double y = ground(mc.level, p);
            if (y == null) continue;
            p.y = y;
            p.found = true;
        }
    }

    private static Double ground(ClientLevel level, Print p) {
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (int d = 0; d < 12; d++) for (int s = -1; s <= 1; s += 2) {
            q.set(p.x, p.y + d * s, p.z);
            VoxelShape shape = level.getBlockState(q).getCollisionShape(level, q);
            if (shape.isEmpty()) continue;
            double top = q.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
            q.set(p.x, top + .01, p.z);
            if (level.getBlockState(q).getCollisionShape(level, q).isEmpty() || !level.getBlockState(q).isSolidRender(level, q)) return top;
        }
        return null;
    }

    private static void render(WorldRenderContext ctx) {
        Minecraft mc = Minecraft.getInstance();
        PoseStack pose = ctx.matrixStack();
        if (pose == null || !here(mc) || ALL.isEmpty()) return;
        Vec3 cam = ctx.camera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer v = buffers.getBuffer(RenderType.debugQuads());
        Matrix4f m = pose.last().pose();
        float time = mc.level.getGameTime() % 24000 + ctx.tickCounter().getGameTimeDeltaPartialTick(false);
        float[][] shape = SHAPES[Math.floorMod(now.shape(), SHAPES.length)];
        for (int i = 0; i < ALL.size(); i++) {
            Print p = ALL.get(i);
            double far = Math.sqrt(p.x * p.x - 2 * p.x * cam.x + cam.x * cam.x + (p.z - cam.z) * (p.z - cam.z));
            if (!p.found || far > SEEN) continue;
            // A light runs along the trail, so that everybody sees which way it goes.
            float run = UiOptions.now.calm ? .25f : (float) Math.pow(Math.max(0, Mth.sin(time * .12f - i * .22f)), 6);
            BlockPos at = BlockPos.containing(p.x, p.y + .5, p.z);
            float light = Math.max(.35f, Math.max(LightTexture.getBrightness(mc.level.dimensionType(), mc.level.getBrightness(LightLayer.BLOCK, at)), LightTexture.getBrightness(mc.level.dimensionType(), Math.max(0, mc.level.getBrightness(LightLayer.SKY, at) - mc.level.getSkyDarken()))));
            float alpha = (float) Mth.clamp((SEEN - far) / 12, 0, 1);
            int rgb = now.color();
            for (int layer = 0; layer < 2; layer++) {
                boolean glow = layer == 1;
                if (glow && run < .05f) continue;
                float r = glow ? 1 : (rgb >> 16 & 255) / 255f * light, g = glow ? .82f : (rgb >> 8 & 255) / 255f * light, b = glow ? .48f : (rgb & 255) / 255f * light, a = alpha * (glow ? run * .55f : .78f);
                for (float[] q : shape) quad(v, m, p, cam, q, .012f + layer * .006f, r, g, b, a);
            }
        }
        buffers.endBatch(RenderType.debugQuads());
    }

    private static void quad(VertexConsumer v, Matrix4f m, Print p, Vec3 cam, float[] q, float up, float r, float g, float b, float a) {
        float sin = Mth.sin(p.yaw), cos = Mth.cos(p.yaw);
        for (int c = 0; c < 4; c++) {
            float x = q[0] + (c == 0 || c == 3 ? -q[2] : q[2]), z = q[1] + (c < 2 ? -q[3] : q[3]);
            v.addVertex(m, (float) (p.x - cam.x + x * cos + z * sin), (float) (p.y - cam.y + up), (float) (p.z - cam.z - x * sin + z * cos)).setColor(r, g, b, a);
        }
    }
}
