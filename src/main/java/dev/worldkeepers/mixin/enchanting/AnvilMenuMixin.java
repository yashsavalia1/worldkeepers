package dev.worldkeepers.mixin.enchanting;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Objects;

/** Books are free, and nothing is ever too expensive. */
@Mixin(AnvilMenu.class)
abstract class AnvilMenuMixin extends ItemCombinerMenu {
    @Shadow
    @Final
    private DataSlot cost;

    private AnvilMenuMixin(MenuType<?> type, int id, Inventory bag, ContainerLevelAccess at) {
        super(type, id, bag, at);
    }

    @ModifyConstant(method = "createResult", constant = @Constant(intValue = 40))
    private int never(int limit) {
        return Integer.MAX_VALUE;
    }

    @Inject(method = "createResult", at = @At("TAIL"))
    private void plan(CallbackInfo ci) {
        ItemStack out = resultSlots.getItem(0), in = inputSlots.getItem(0);
        if (out.isEmpty()) return;
        boolean named = !Objects.equals(out.get(DataComponents.CUSTOM_NAME), in.get(DataComponents.CUSTOM_NAME));
        // The screen writes "Too Expensive" from 40 on.
        cost.set(inputSlots.getItem(1).has(DataComponents.STORED_ENCHANTMENTS) ? named ? 1 : 0 : Math.min(39, cost.get()));
        out.remove(DataComponents.REPAIR_COST);
        broadcastChanges();
    }

    @ModifyReturnValue(method = "mayPickup", at = @At("RETURN"))
    private boolean free(boolean may, Player p, boolean full) {
        return may || cost.get() == 0 && !resultSlots.getItem(0).isEmpty();
    }
}
