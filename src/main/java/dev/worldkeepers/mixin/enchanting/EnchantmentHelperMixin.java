package dev.worldkeepers.mixin.enchanting;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.worldkeepers.enchanting.Hits;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EnchantmentHelper.class)
abstract class EnchantmentHelperMixin {
    @ModifyReturnValue(method = "getDamageProtection", at = @At("RETURN"))
    private static float ours(float points, ServerLevel level, LivingEntity who, DamageSource source) {
        return Hits.protection(who, source, points);
    }
}
