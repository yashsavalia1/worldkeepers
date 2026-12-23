package dev.worldkeepers.client.mixin.combat;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.worldkeepers.combat.Weapon;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Knives and gloves in both hands, seen from outside. */
@Mixin(ItemInHandLayer.class)
abstract class PairMixin {
    @ModifyExpressionValue(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getOffhandItem()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack second(ItemStack off, @Local(argsOnly = true) LivingEntity e) {
        return off.isEmpty() && e.getMainHandItem().getItem() instanceof Weapon w && w.type.pair() ? e.getMainHandItem() : off;
    }
}
