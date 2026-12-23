package dev.worldkeepers.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.mob.Danger;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Speech on small sheets of paper above the heads. */
final class Speeches {
    private static final Map<Integer, Speeches> LIVE = new HashMap<>();
    private final Danger.Speech data;
    private int age;

    private Speeches(Danger.Speech data) {
        this.data = data;
    }

    static void add(Danger.Speech s) {
        LIVE.put(s.entity(), new Speeches(s));
    }

    static boolean speaks(int entity) {
        return LIVE.containsKey(entity);
    }

    static void clear() {
        LIVE.clear();
    }

    static void tick() {
        LIVE.values().removeIf(s -> ++s.age > s.data.ticks());
    }

    static void render(WorldRenderContext ctx) {
        PoseStack pose = ctx.matrixStack();
        Minecraft mc = Minecraft.getInstance();
        if (LIVE.isEmpty() || pose == null || mc.level == null) return;
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Vec3 cam = ctx.camera().getPosition();
        float partial = ctx.tickCounter().getGameTimeDeltaPartialTick(false);
        for (Speeches s : LIVE.values()) {
            Entity e = mc.level.getEntity(s.data.entity());
            if (e == null || e.distanceToSqr(cam) > 32 * 32) continue;
            float t = s.age + partial, left = s.data.ticks() - t;
            // Pops up a little too big and settles.
            float pop = t < 3 ? t / 3 * 1.15f : t < 5 ? 1.15f - (t - 3) * .075f : left < 4 ? Math.max(0, left / 4) : 1;
            if (pop <= .02f) continue;
            float scale = .023f * pop * Mth.clamp((float) Math.sqrt(e.distanceToSqr(cam)) / 7, 1, 2.2f);
            Vec3 p = e.getPosition(partial).subtract(cam);
            pose.pushPose();
            pose.translate(p.x, p.y + e.getBbHeight() + .4, p.z);
            pose.mulPose(ctx.camera().rotation());
            pose.scale(scale, -scale, scale);
            Font font = mc.font;
            List<FormattedCharSequence> lines = font.split(Component.literal(s.data.text()), 132);
            int w = lines.stream().mapToInt(font::width).max().orElse(10), h = lines.size() * 10;
            float x0 = -w / 2f - 5, x1 = w / 2f + 5, y1 = 0, y0 = -h - 8;
            Matrix4f m = pose.last().pose();
            VertexConsumer vc = buffers.getBuffer(RenderType.debugQuads());
            rect(vc, m, x0 - 1, y0 - 1, x1 + 1, y1 + 1, 0, Paper.INK);
            quad(vc, m, -5, y1, 5, y1, 0, y1 + 8, 0, y1 + 8, .02f, Paper.INK);
            rect(vc, m, x0, y0, x1, y1, .06f, Paper.PAPER);
            quad(vc, m, -4, y1 - .5f, 4, y1 - .5f, 0, y1 + 6, 0, y1 + 6, .08f, Paper.PAPER);
            buffers.endBatch(RenderType.debugQuads());
            pose.translate(0, 0, .2);
            for (int i = 0; i < lines.size(); i++) font.drawInBatch(lines.get(i), -w / 2f, y0 + 4.5f + i * 10, Paper.INK, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, 0xF000F0);
            buffers.endBatch();
            pose.popPose();
        }
    }

    private static void rect(VertexConsumer vc, Matrix4f m, float x0, float y0, float x1, float y1, float z, int color) {
        quad(vc, m, x0, y0, x1, y0, x1, y1, x0, y1, z, color);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, float ax, float ay, float bx, float by, float cx, float cy, float dx, float dy, float z, int color) {
        vc.addVertex(m, ax, ay, z).setColor(color);
        vc.addVertex(m, bx, by, z).setColor(color);
        vc.addVertex(m, cx, cy, z).setColor(color);
        vc.addVertex(m, dx, dy, z).setColor(color);
    }
}
