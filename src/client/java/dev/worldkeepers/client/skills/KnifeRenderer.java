package dev.worldkeepers.client.skills;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.worldkeepers.skills.Knife;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;

final class KnifeRenderer extends EntityRenderer<Knife> {
    private final ItemRenderer items;

    KnifeRenderer(EntityRendererProvider.Context context) {
        super(context);
        items = context.getItemRenderer();
    }

    @Override
    public ResourceLocation getTextureLocation(Knife e) {
        return InventoryMenu.BLOCK_ATLAS;
    }

    @Override
    public void render(Knife e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        boolean flies = e.getDeltaMovement().lengthSqr() > .01;
        pose.pushPose();
        pose.translate(0, .15, 0);
        pose.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(partial, e.yRotO, e.getYRot()) - 90));
        pose.mulPose(Axis.ZP.rotationDegrees(flies ? (e.tickCount + partial) * -50 : 215));
        pose.scale(.7f, .7f, .7f);
        items.renderStatic(e.getItem(), ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, e.level(), e.getId());
        pose.popPose();
        super.render(e, yaw, partial, pose, buffers, light);
    }
}
