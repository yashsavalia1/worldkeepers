package dev.worldkeepers.client.skills;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.worldkeepers.skills.Helper;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.*;

/** Folded from paper and drawn with a blue pencil: flat colours, no texture. Pixels, y up, front is -z. */
final class HelperRenderer extends EntityRenderer<Helper> {
    private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    private static final int PAPER = 0xFFF1EADB, SHADE = 0xFFD9CFBA, BLUE = 0xFF3F74AB, INK = 0xFF2B2A28, WOOD = 0xFF9A7448, RED = 0xFFC2553F, GREEN = 0xFF6E9E55;
    private static final Map<String, ModelPart.Cube> CUBES = new HashMap<>();
    private PoseStack pose;
    private VertexConsumer to;
    private int light, overlay, alpha;

    HelperRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = .35f;
    }

    @Override
    public ResourceLocation getTextureLocation(Helper e) {
        return WHITE;
    }

    private void box(int color, float x, float y, float z, float w, float h, float d) {
        ModelPart.Cube cube = CUBES.computeIfAbsent(x + "," + y + "," + z + "," + w + "," + h + "," + d, k -> new ModelPart.Cube(0, 0, x, y, z, w, h, d, 0, 0, 0, false, 64, 64, EnumSet.allOf(Direction.class)));
        cube.compile(pose.last(), to, light, overlay, alpha << 24 | color & 0xFFFFFF);
    }

    /** Draws parts around a joint. */
    private void at(float x, float y, float z, float xr, float yr, float zr, Runnable parts) {
        pose.pushPose();
        pose.translate(x / 16, y / 16, z / 16);
        pose.mulPose(Axis.ZP.rotation(zr));
        pose.mulPose(Axis.YP.rotation(yr));
        pose.mulPose(Axis.XP.rotation(xr));
        parts.run();
        pose.popPose();
    }

    @Override
    public void render(Helper e, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int packed) {
        super.render(e, yaw, partial, stack, buffers, packed);
        pose = stack;
        light = packed;
        String kind = e.kind();
        alpha = kind.equals("echo") ? 130 : 255;
        to = buffers.getBuffer(kind.equals("echo") ? RenderType.entityTranslucent(WHITE) : RenderType.entityCutoutNoCull(WHITE));
        overlay = OverlayTexture.pack(OverlayTexture.u(0), OverlayTexture.v(e.hurtTime > 0));
        float t = e.tickCount + partial, walk = e.walkAnimation.position(partial), speed = Math.min(1, e.walkAnimation.speed(partial)), swing = Mth.sin(e.getAttackAnim(partial) * Mth.PI);
        float head = Mth.clamp(Mth.wrapDegrees(Mth.rotLerp(partial, e.yHeadRotO, e.yHeadRot) - Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot)), -60, 60) * -Mth.DEG_TO_RAD;
        stack.pushPose();
        stack.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot)));
        stack.scale(e.getScale(), e.getScale(), e.getScale());
        switch (kind) {
            case "bird" -> bird(t, swing);
            case "sleeper" -> sleeper(t);
            case "shoot", "heal", "draw" -> totem(kind, e.walks(), t, walk, speed, swing, head);
            default -> creature(t, walk, speed, swing, head, kind.equals("small"));
        }
        stack.popPose();
    }

    private void creature(float t, float walk, float speed, float swing, float head, boolean small) {
        float bob = Mth.sin(t * .15f) * .3f;
        for (int i = 0; i < 4; i++) {
            float a = Mth.sin(walk * .9f + (i % 3 == 0 ? 0 : Mth.PI)) * speed * .9f;
            at(i % 2 == 0 ? -2.6f : 2.6f, 5, i < 2 ? -4 : 4, a, 0, 0, () -> {
                box(PAPER, -1.2f, -5, -1.2f, 2.4f, 5, 2.4f);
                box(BLUE, -1.3f, -5, -1.3f, 2.6f, 1, 2.6f);
            });
        }
        at(0, 4.6f + bob, 0, 0, 0, 0, () -> {
            box(PAPER, -4, 0, -5.5f, 8, 6, 11);
            box(BLUE, -4.1f, 2.6f, -5.6f, 8.2f, .5f, 11.2f);
            box(SHADE, -4.1f, 6, -3, 8.2f, .4f, 6);
        });
        at(0, 10 + bob, 5.4f, .7f + swing * .4f, Mth.sin(t * .5f) * .6f, 0, () -> {
            box(PAPER, -1, -1, 0, 2, 2, 6);
            box(BLUE, -1.1f, -1.1f, 5, 2.2f, 2.2f, 2);
        });
        at(0, 9.5f + bob, -5, -swing * .9f, head, 0, () -> {
            float s = small ? 1.2f : 1;
            pose.scale(s, s, s);
            box(PAPER, -3.5f, -1, -5.5f, 7, 6.5f, 6);
            box(SHADE, -1.8f, -.8f, -8, 3.6f, 2.8f, 2.6f);
            box(INK, -.9f, 1.2f, -8.3f, 1.8f, 1.1f, .6f);
            box(INK, -2.6f, 2.4f, -5.7f, 1.1f, 1.5f, .4f);
            box(INK, 1.5f, 2.4f, -5.7f, 1.1f, 1.5f, .4f);
            at(-2.6f, 5.2f, -2, 0, 0, .3f + Mth.sin(t * .2f) * .06f, () -> box(BLUE, -1.4f, 0, -.6f, 2.4f, 3.4f, 1.2f));
            at(2.6f, 5.2f, -2, 0, 0, -.3f - Mth.sin(t * .2f) * .06f, () -> box(BLUE, -1, 0, -.6f, 2.4f, 3.4f, 1.2f));
        });
    }

    private void totem(String kind, boolean walks, float t, float walk, float speed, float swing, float head) {
        int color = kind.equals("shoot") ? RED : kind.equals("heal") ? GREEN : BLUE;
        float up = walks ? 4 : 0;
        if (walks) for (int i = 0; i < 2; i++) {
            float a = Mth.sin(walk * .9f + i * Mth.PI) * Math.max(.3f, speed);
            at(i == 0 ? -2 : 2, 4, 0, a, 0, 0, () -> {
                box(WOOD, -1, -4, -1, 2, 4, 2);
                box(INK, -1.2f, -4, -2.4f, 2.4f, 1, 3.6f);
            });
        }
        at(0, up, 0, 0, 0, walks ? Mth.sin(walk * .9f) * .12f : 0, () -> {
            box(WOOD, -3, 0, -3, 6, 5, 6);
            box(color, -3.2f, 1.8f, -3.2f, 6.4f, 1.2f, 6.4f);
            at(0, 5, 0, 0, head, 0, () -> {
                box(PAPER, -3.6f, 0, -3.6f, 7.2f, 6, 7.2f);
                box(INK, -2.4f, 3, -3.8f, 1.4f, 1.6f, .4f);
                box(INK, 1, 3, -3.8f, 1.4f, 1.6f, .4f);
                box(INK, -3, 5, -3.8f, 2.4f, .6f, .4f);
                box(INK, .6f, 5, -3.8f, 2.4f, .6f, .4f);
                if (kind.equals("shoot")) box(color, -1, .8f, -7 + swing * 2, 2, 1.8f, 3.8f);
                else if (kind.equals("heal")) {
                    box(color, -2, 1, -3.9f, 4, .8f, .5f);
                    box(color, -.4f, -.4f, -3.9f, .8f, 3.4f, .4f);
                } else box(color, -2.4f, .4f, -4.2f, 4.8f, 2, .8f);
                for (int side = -1; side <= 1; side += 2) {
                    int s = side;
                    at(3.6f * s, 3.5f, 0, 0, 0, s * (.35f + Mth.sin(t * .12f) * .12f + swing * .5f), () -> box(color, s > 0 ? 0 : -5, -1, -.6f, 5, 2.4f, 1.2f));
                }
            });
            at(0, 11.6f + Mth.sin(t * .1f) * .5f, 0, 0, t * .06f, 0, () -> box(color, -1.4f, 0, -1.4f, 2.8f, 2.8f, 2.8f));
        });
    }

    private void bird(float t, float swing) {
        float flap = Mth.sin(t * .9f) * .7f;
        at(0, 6 + Mth.sin(t * .2f), 0, .15f + swing, 0, 0, () -> {
            box(PAPER, -1.2f, 0, -4, 2.4f, 2.2f, 8);
            box(BLUE, -.6f, 1.4f, -6.4f, 1.2f, 1, 2.6f);
            box(SHADE, -2, .8f, 3.6f, 4, .5f, 3);
            at(1.2f, 1.6f, 0, 0, 0, flap, () -> box(PAPER, 0, 0, -2.4f, 7, .5f, 4.8f));
            at(-1.2f, 1.6f, 0, 0, 0, -flap, () -> box(PAPER, -7, 0, -2.4f, 7, .5f, 4.8f));
        });
    }

    /** Somebody under a blanket. */
    private void sleeper(float t) {
        float breath = Mth.sin(t * .08f) * .25f;
        box(BLUE, -5, 0, -8, 10, 4 + breath, 20);
        box(PAPER, -5.2f, 0, -9, 10.4f, 4.4f + breath, 3);
        box(PAPER, -5, 0, -16, 10, 2, 7);
        box(0xFFDDB48F, -3, 2, -15, 6, 4, 6);
        box(0xFF6B4A32, -3.2f, 3, -15.2f, 6.4f, 3.3f, 3);
    }
}
