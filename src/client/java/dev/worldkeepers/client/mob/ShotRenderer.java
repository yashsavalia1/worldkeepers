package dev.worldkeepers.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.worldkeepers.mob.WkShot;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;

/** A big tumbling item. */
final class ShotRenderer extends EntityRenderer<WkShot> {
    private final ItemRenderer items;

    ShotRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        items = ctx.getItemRenderer();
        shadowRadius = .25f;
    }

    @Override
    public void render(WkShot s, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = s.tickCount + partial, pop = Math.min(1, .4f + age * .2f);
        pose.pushPose();
        pose.translate(0, .22, 0);
        pose.mulPose(Axis.YP.rotationDegrees(180 - s.getYRot()));
        pose.mulPose(Axis.XP.rotationDegrees(age * -28));
        pose.scale(1.9f * pop, 1.9f * pop, 1.9f * pop);
        pose.translate(0, -.12, 0);
        items.renderStatic(s.getItem(), ItemDisplayContext.GROUND, 0xF000F0, OverlayTexture.NO_OVERLAY, pose, buffers, s.level(), s.getId());
        pose.popPose();
        super.render(s, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(WkShot s) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
