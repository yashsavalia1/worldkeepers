package dev.worldkeepers.client.mixin.combat;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.worldkeepers.client.combat.Hands;
import dev.worldkeepers.combat.Weapon;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
abstract class HandMixin {
    @Shadow
    private ItemStack mainHandItem;

    /** Knives and gloves come in pairs. */
    @ModifyExpressionValue(method = "renderHandsWithItems", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;offHandItem:Lnet/minecraft/world/item/ItemStack;", opcode = Opcodes.GETFIELD))
    private ItemStack second(ItemStack off) {
        return off.isEmpty() && mainHandItem.getItem() instanceof Weapon w && w.type.pair() ? mainHandItem : off;
    }

    @Inject(method = "applyItemArmAttackTransform", at = @At("HEAD"), cancellable = true)
    private void swing(PoseStack pose, HumanoidArm arm, float swing, CallbackInfo ci) {
        if (Hands.swing(pose, arm, swing)) ci.cancel();
    }

    @Inject(method = "applyItemArmTransform", at = @At("TAIL"))
    private void hold(PoseStack pose, HumanoidArm arm, float equip, CallbackInfo ci) {
        Hands.hold(pose, arm);
    }
}
