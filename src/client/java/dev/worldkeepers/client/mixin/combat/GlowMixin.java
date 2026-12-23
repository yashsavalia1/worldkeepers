package dev.worldkeepers.client.mixin.combat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.worldkeepers.client.combat.CombatClient;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.ItemRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemRenderer.class)
abstract class GlowMixin {
    @WrapOperation(method = "renderQuadList", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;putBulkData(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lnet/minecraft/client/renderer/block/model/BakedQuad;FFFFII)V"))
    private void glow(VertexConsumer out, PoseStack.Pose pose, BakedQuad quad, float r, float g, float b, float a, int light, int overlay, Operation<Void> draw) {
        draw.call(out, pose, quad, r, g, b, a, quad.getTintIndex() == CombatClient.GLOW ? 0xF000F0 : light, overlay);
    }
}
