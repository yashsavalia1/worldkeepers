package dev.worldkeepers.client.mixin.gear;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.worldkeepers.client.gear.GearClient;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

/** Like the trident: a solid thing in the hand, a picture in the inventory, on the ground and in a frame. */
@Mixin(ItemRenderer.class)
abstract class FlatToolMixin {
    @WrapMethod(method = "render")
    private void worldkeepers$flat(ItemStack stack, ItemDisplayContext context, boolean left, PoseStack pose, MultiBufferSource buffers, int light, int overlay, BakedModel model, Operation<Void> original) {
        original.call(stack, context, left, pose, buffers, light, overlay, GearClient.flat(stack, context, model));
    }
}
