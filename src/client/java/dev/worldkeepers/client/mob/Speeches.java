package dev.worldkeepers.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.ui.UiClient;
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
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Speech on small sheets of paper above the heads. */
final class Speeches {
    private static final Map<Integer, Speeches> LIVE = new HashMap<>();
    private final Danger.Speech data;
    private int age;
    /** How far it stands aside, as the eye sees it. */
    private float right, up;
    private boolean stood;
    /** There is no free place while others speak: it is read after them. */
    private boolean waits;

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
        LIVE.values().removeIf(s -> !s.waits && ++s.age > s.data.ticks());
    }

    static void render(WorldRenderContext ctx) {
        PoseStack pose = ctx.matrixStack();
        Minecraft mc = Minecraft.getInstance();
        UiClient.bubbles = new ArrayList<>();
        // During a talk its page has the word.
        if (net.minecraft.client.Minecraft.getInstance().screen instanceof dev.worldkeepers.client.story.TalkScreen) return;
        if (LIVE.isEmpty() || pose == null || mc.level == null) return;
        float across = ctx.projectionMatrix().m00(), tall = ctx.projectionMatrix().m11();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Vec3 cam = ctx.camera().getPosition();
        float partial = ctx.tickCounter().getGameTimeDeltaPartialTick(false);
        var view = ctx.camera().rotation().conjugate(new Quaternionf());
        List<float[]> taken = new ArrayList<>();
        // Under the compass, and inside the window.
        var compass = UiClient.top();
        float top = (1 - (compass == null ? .02f : 2f * (compass.getY() + compass.getHeight() + 2) / mc.getWindow().getGuiScaledHeight())) / tall, side = .98f / across;
        float wide = mc.getWindow().getGuiScaledWidth(), deep = mc.getWindow().getGuiScaledHeight();
        for (float[] r : UiClient.lies(mc)) taken.add(new float[]{(r[0] / wide * 2 - 1) / across, (1 - r[3] / deep * 2) / tall, (r[2] / wide * 2 - 1) / across, (1 - r[1] / deep * 2) / tall});
        // The oldest first, so that nothing that is being read has to move for a new one.
        for (Speeches s : LIVE.values().stream().sorted(Comparator.comparingInt(x -> -x.age)).toList()) {
            s.waits = false;
            Entity e = mc.level.getEntity(s.data.entity());
            if (e == null || e.distanceToSqr(cam) > 32 * 32) continue;
            float t = s.age + partial, left = s.data.ticks() - t;
            // Pops up a little too big and settles.
            float pop = t < 3 ? t / 3 * 1.15f : t < 5 ? 1.15f - (t - 3) * .075f : left < 4 ? Math.max(0, left / 4) : 1;
            if (pop <= .02f) continue;
            float scale = .023f * pop * Mth.clamp((float) Math.sqrt(e.distanceToSqr(cam)) / 7, 1, 2.2f);
            Vec3 p = e.getPosition(partial).subtract(cam);
            Font font = mc.font;
            List<FormattedCharSequence> lines = font.split(Component.literal(s.data.text()), 132);
            int w = lines.stream().mapToInt(font::width).max().orElse(10), h = lines.size() * 10;
            float x0 = -w / 2f - 5, x1 = w / 2f + 5, y1 = 0, y0 = -h - 8;
            // As the eye sees it: right, up, and how far.
            Vector3f at = view.transform(new Vector3f((float) p.x, (float) p.y + e.getBbHeight() + .4f, (float) p.z));
            if (at.z > -.3f) continue;
            float far = -at.z, half = (w / 2f + 6) * scale / far, low = (at.y - 8 * scale) / far, high = (at.y + (h + 9) * scale) / far;
            float from = at.x / far - half, to = at.x / far + half;
            boolean seen = Math.abs(at.x / far) < side && Math.abs(at.y / far) * tall < 1;
            float[] aside = seen ? aside(taken, from, low, to, high, side, top) : new float[3];
            s.waits = aside[2] >= 1000 && !UiClient.bubbles.isEmpty();
            if (s.waits) continue;
            float quick = s.stood ? Math.min(1, ctx.tickCounter().getRealtimeDeltaTicks() * .3f) : 1;
            s.stood = true;
            s.right += (aside[0] - s.right) * quick;
            s.up += (aside[1] - s.up) * quick;
            taken.add(new float[]{from + aside[0], low + aside[1], to + aside[0], high + aside[1]});
            UiClient.bubbles.add(new float[]{(from + s.right) * across, (low + s.up) * tall, (to + s.right) * across, (high + s.up) * tall});
            pose.pushPose();
            // Whoever is seen is read as well: the sheet hangs close to the eye, at the same place and size, in front of blocks and heads.
            float close = mc.player != null && mc.player.hasLineOfSight(e) ? Math.min(1, 1.2f / far) : 1;
            pose.scale(close, close, close);
            pose.translate(p.x, p.y + e.getBbHeight() + .4, p.z);
            pose.mulPose(ctx.camera().rotation());
            pose.translate(s.right * far, s.up * far, 0);
            pose.scale(scale, -scale, scale);
            Matrix4f m = pose.last().pose();
            VertexConsumer vc = buffers.getBuffer(RenderType.debugQuads());
            rect(vc, m, x0 - 1, y0 - 1, x1 + 1, y1 + 1, 0, Paper.INK);
            // The tip stays on the side of the speaker.
            float tip = Mth.clamp(-s.right * far / scale, x0 + 8, x1 - 8);
            quad(vc, m, tip - 5, y1, tip + 5, y1, tip, y1 + 8, tip, y1 + 8, .02f, Paper.INK);
            rect(vc, m, x0, y0, x1, y1, .06f, Paper.PAPER);
            quad(vc, m, tip - 4, y1 - .5f, tip + 4, y1 - .5f, tip, y1 + 6, tip, y1 + 6, .08f, Paper.PAPER);
            buffers.endBatch(RenderType.debugQuads());
            pose.translate(0, 0, .2);
            for (int i = 0; i < lines.size(); i++) font.drawInBatch(lines.get(i), -w / 2f, y0 + 4.5f + i * 10, Paper.INK, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, 0xF000F0);
            buffers.endBatch();
            pose.popPose();
        }
    }

    /** The shortest way right and up to a place inside the window where it lies on none of the others. Down costs more: faces are there. */
    static float[] aside(List<float[]> taken, float x0, float y0, float x1, float y1, float side, float top) {
        List<Float> xs = new ArrayList<>(List.of(0f, Math.max(0, -side - x0), Math.min(0, side - x1))), ys = new ArrayList<>(List.of(0f, Math.min(0, top - y1)));
        for (float[] t : taken) {
            xs.addAll(List.of(t[2] - x0 + .001f, t[0] - x1 - .001f));
            ys.addAll(List.of(t[3] - y0 + .001f, t[1] - y1 - .001f));
        }
        float[] best = {0, 0, 0};
        float least = Float.MAX_VALUE;
        for (float x : xs) for (float y : ys) {
            float out = Math.max(0, -side - x0 - x) + Math.max(0, x1 + x - side) + Math.max(0, y1 + y - top), cost = Math.abs(x) + (y < 0 ? -5 * y : y) + 900 * Math.max(0, out - .0001f);
            for (float[] t : taken) if (x0 + x < t[2] && x1 + x > t[0] && y0 + y < t[3] && y1 + y > t[1]) cost += 1000;
            if (cost >= least) continue;
            least = cost;
            best = new float[]{x, y, cost};
        }
        return best;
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
