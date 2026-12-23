package dev.worldkeepers.client.mixin.combat;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.worldkeepers.client.combat.CombatClient;
import dev.worldkeepers.client.combat.HelperRenderer;
import dev.worldkeepers.combat.Type;
import dev.worldkeepers.combat.Weapon;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerRenderer.class)
abstract class PlayerRendererMixin {
    @Inject(method = "render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At("HEAD"), cancellable = true)
    private void shape(AbstractClientPlayer p, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        String look = CombatClient.shape(p);
        if (look != null && HelperRenderer.draw(p, look, 0xFFEFE6CC, 1, partial, pose, buffers, light)) ci.cancel();
    }

    @Inject(method = "getArmPose", at = @At("HEAD"), cancellable = true)
    private static void aim(AbstractClientPlayer p, InteractionHand hand, CallbackInfoReturnable<HumanoidModel.ArmPose> cir) {
        if (hand == InteractionHand.MAIN_HAND && !p.swinging && p.getMainHandItem().getItem() instanceof Weapon w && (w.type == Type.CANNON || w.type == Type.CROSSBOW)) cir.setReturnValue(HumanoidModel.ArmPose.CROSSBOW_HOLD);
    }
}
