package dev.worldkeepers.client.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.world.Gate;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/** Light in the colour of the world behind it, grey while the door of the Night Shift is shut. */
final class GateRenderer implements BlockEntityRenderer<Gate.Entry> {
    @Override
    public void render(Gate.Entry e, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (e.getLevel() == null) return;
        boolean back = e.to.equals("back") || e.to.equals(Worldkeepers.ns(e.getLevel()));
        boolean open = !e.to.equals("night_shift") || Facts.client.getOrDefault("night_shift:gate", "").equals("open");
        int tint = open ? Content.color(Content.str(Content.world(back ? "firstmark" : e.to), "tint", null), 0x7FB0FF) : 0x77746E;
        boolean alongX = e.getBlockState().getValue(Gate.AXIS) == Direction.Axis.X;
        BlockPos at = e.getBlockPos();
        float time = e.getLevel().getGameTime() % 72000 + partial, side = alongX ? at.getX() : at.getZ();
        Matrix4f m = pose.last().pose();
        VertexConsumer b = buffers.getBuffer(RenderType.debugQuads());
        for (int i = 0; i < 4; i++) for (int k = 0; k < 4; k++) for (int c = 0; c < 4; c++) {
            float u = (i + (c == 1 || c == 2 ? 1 : 0)) / 4f, v = (k + (c > 1 ? 1 : 0)) / 4f;
            float s = near(side) + u, y = near(at.getY()) + v, t = open ? time : time * .2f;
            float wave = Mth.sin(s * 1.9f + t * .06f + 1.6f * Mth.sin(y * 1.3f - t * .045f)) + Mth.sin(y * 2.4f - t * .09f + Mth.sin(s * 1.1f + t * .03f) * 1.4f), h = .5f + .25f * wave;
            float white = h * h * (open ? .85f : .25f), bend = .5f + .05f * wave;
            b.addVertex(m, alongX ? u : bend, v, alongX ? bend : u).setColor(Mth.lerp(white, (tint >> 16 & 255) / 255f, 1), Mth.lerp(white, (tint >> 8 & 255) / 255f, 1), Mth.lerp(white, (tint & 255) / 255f, 1), (open ? .5f : .72f) + .35f * h * (open ? 1 : .3f));
        }
    }

    /** Small numbers keep the sine smooth far from the origin. The jump lies away from 0, where most gateways stand. */
    private static float near(float v) {
        return v - Mth.floor(v / 512 + .3f) * 512;
    }
}
