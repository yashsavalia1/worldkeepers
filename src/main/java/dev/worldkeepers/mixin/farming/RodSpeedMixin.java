package dev.worldkeepers.mixin.farming;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tide's rods are all equally slow, the plan says a better rod catches faster. One step is one level of Lure. */
@Mixin(EnchantmentHelper.class)
public class RodSpeedMixin {
    @Inject(method = "getFishingTimeReduction", at = @At("RETURN"), cancellable = true)
    private static void wk$faster(ServerLevel level, ItemStack rod, Entity owner, CallbackInfoReturnable<Float> cir) {
        int steps = switch (BuiltInRegistries.ITEM.getKey(rod.getItem()).toString()) {
            case "tide:iron_fishing_rod", "tide:golden_fishing_rod" -> 1;
            case "tide:blazing_fishing_rod" -> 2;
            case "tide:crystal_fishing_rod", "tide:diamond_fishing_rod", "tide:midas_fishing_rod" -> 3;
            case "tide:netherite_fishing_rod" -> 4;
            default -> 0;
        };
        if (steps > 0) cir.setReturnValue(cir.getReturnValueF() + 5 * steps);
    }
}
