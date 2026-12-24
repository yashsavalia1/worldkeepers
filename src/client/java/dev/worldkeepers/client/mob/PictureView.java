package dev.worldkeepers.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.worldkeepers.boss.Pictures;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** Draws {@link Pictures}: the item in the air, see-through, always turned to the eye. */
final class PictureView {
    private static final float ALPHA = .55f, SIZE = .9f;

    private static final class Live {
        Pictures.Picture picture;
        int age, left;
    }

    private static final Map<String, Live> LIVE = new HashMap<>();

    private PictureView() {}

    static void add(Pictures.Picture p) {
        if (p.stack().isEmpty()) LIVE.remove(p.id());
        else {
            Live l = LIVE.computeIfAbsent(p.id(), k -> new Live());
            l.picture = p;
            l.left = Pictures.STAYS;
        }
    }

    static void clear() {
        LIVE.clear();
    }

    static void tick() {
        LIVE.values().removeIf(l -> {
            l.age++;
            return --l.left <= 0;
        });
    }

    static void render(WorldRenderContext ctx) {
        PoseStack pose = ctx.matrixStack();
        Minecraft mc = Minecraft.getInstance();
        if (LIVE.isEmpty() || pose == null || mc.level == null) return;
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer faint = new Faint(buffers.getBuffer(Sheets.translucentCullBlockSheet()));
        Vec3 cam = ctx.camera().getPosition();
        float partial = ctx.tickCounter().getGameTimeDeltaPartialTick(false);
        for (Live l : LIVE.values()) {
            Vec3 at = l.picture.at().subtract(cam);
            pose.pushPose();
            pose.translate(at.x, at.y + Mth.sin((l.age + partial) * .08f) * .06, at.z);
            pose.mulPose(ctx.camera().rotation());
            float grown = SIZE * Math.min(1, (l.age + partial) / 6);
            pose.scale(grown, grown, grown);
            mc.getItemRenderer().renderStatic(l.picture.stack(), ItemDisplayContext.GUI, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose, type -> faint, mc.level, 0);
            pose.popPose();
        }
        buffers.endBatch(Sheets.translucentCullBlockSheet());
    }

    private record Faint(VertexConsumer out) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            out.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            out.setColor(r, g, b, (int) (a * ALPHA));
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            out.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            out.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            out.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            out.setNormal(x, y, z);
            return this;
        }
    }
}
