package dev.worldkeepers.client.combat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.worldkeepers.combat.Shot;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

final class ShotRenderer extends EntityRenderer<Shot> {
    private static final ResourceLocation ARROW = ResourceLocation.withDefaultNamespace("textures/entity/projectiles/arrow.png");
    private final ItemRenderer items;

    ShotRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        items = ctx.getItemRenderer();
    }

    @Override
    public ResourceLocation getTextureLocation(Shot s) {
        return ARROW;
    }

    @Override
    public void render(Shot s, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Vec3 now = s.getPosition(partial);
        int c = s.color();
        // Fetch each buffer once and finish with it: the source closes the last one when another is asked for.
        VertexConsumer vc = buffers.getBuffer(RenderType.debugQuads());
        var m = pose.last().pose();
        Vec3 a = Vec3.ZERO;
        int i = 0, n = s.trail.size() + 1;
        for (Vec3 p : s.trail) {
            Vec3 b = p.subtract(now);
            float w0 = s.size() * .38f * (1 - i / (float) n), w1 = s.size() * .38f * (1 - (i + 1f) / n);
            int c0 = Visuals.a(c, .8f * (1 - i / (float) n)), c1 = Visuals.a(c, .8f * (1 - (i + 1f) / n));
            Vec3 d = b.subtract(a), side = new Vec3(-d.z, 0, d.x);
            side = side.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : side.normalize();
            for (Vec3 o : new Vec3[]{side, new Vec3(0, 1, 0)}) {
                put(vc, m, a.add(o.scale(w0)), c0);
                put(vc, m, a.subtract(o.scale(w0)), c0);
                put(vc, m, b.subtract(o.scale(w1)), c1);
                put(vc, m, b.add(o.scale(w1)), c1);
            }
            a = b;
            i++;
        }
        float turn = Mth.rotLerp(partial, s.yRotO, s.getYRot()), tilt = Mth.lerp(partial, s.xRotO, s.getXRot());
        pose.pushPose();
        switch (s.look()) {
            case Shot.ORB -> {
                Visuals.ball(vc, m, s.size() * .55f, Visuals.a(c, .45f));
                Visuals.ball(vc, m, s.size() * .34f, Visuals.a(Visuals.mix(c), .95f));
            }
            case Shot.FEATHER -> {
                pose.mulPose(Axis.YP.rotationDegrees(turn));
                pose.mulPose(Axis.XP.rotationDegrees(-tilt));
                pose.translate(0, 0, -.35);
                Visuals.beam(vc, pose.last().pose(), .7f, s.size() * .4f, c, 1);
            }
            case Shot.ITEM -> {
                pose.mulPose(Axis.YP.rotationDegrees(turn - 90));
                pose.mulPose(Axis.ZP.rotationDegrees(s.stuck ? 45 : -(s.tickCount + partial) * 42));
                pose.scale(s.size() * 1.6f, s.size() * 1.6f, s.size() * 1.6f);
                items.renderStatic(s.item(), ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, s.level(), s.getId());
            }
            default -> {
                pose.mulPose(Axis.YP.rotationDegrees(turn - 90));
                pose.mulPose(Axis.ZP.rotationDegrees(tilt));
                pose.mulPose(Axis.XP.rotationDegrees(45));
                pose.scale(.056f, .056f, .056f);
                VertexConsumer t = buffers.getBuffer(RenderType.entityCutoutNoCull(ARROW));
                for (int k = 0; k < 2; k++) {
                    pose.mulPose(Axis.XP.rotationDegrees(90));
                    var l = pose.last();
                    int full = LightTexture.FULL_BRIGHT;
                    t.addVertex(l, -8, -2, 0).setColor(-1).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(full).setNormal(l, 0, 0, 1);
                    t.addVertex(l, 8, -2, 0).setColor(-1).setUv(.5f, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(full).setNormal(l, 0, 0, 1);
                    t.addVertex(l, 8, 2, 0).setColor(-1).setUv(.5f, .15625f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(full).setNormal(l, 0, 0, 1);
                    t.addVertex(l, -8, 2, 0).setColor(-1).setUv(0, .15625f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(full).setNormal(l, 0, 0, 1);
                }
            }
        }
        pose.popPose();
    }

    private static void put(VertexConsumer vc, org.joml.Matrix4f m, Vec3 p, int c) {
        Visuals.v(vc, m, (float) p.x, (float) p.y, (float) p.z, c);
    }
}
