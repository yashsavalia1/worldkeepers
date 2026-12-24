package dev.worldkeepers.mixin.mob;

import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Items that are only for looking at. */
@Mixin(HopperBlockEntity.class)
public class HopperMixin {
    @Inject(method = "addItem(Lnet/minecraft/world/Container;Lnet/minecraft/world/entity/item/ItemEntity;)Z", at = @At("HEAD"), cancellable = true)
    private static void worldkeepers$show(Container into, ItemEntity item, CallbackInfoReturnable<Boolean> cir) {
        if (item.getTags().contains("wk_show")) cir.setReturnValue(false);
    }
}
