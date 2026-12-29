package dev.worldkeepers.mixin.enchanting;

import dev.worldkeepers.enchanting.Anvil;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.gui.screens.inventory.ItemCombinerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AnvilMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Why the anvil refuses, where the cost stands otherwise. It is longer than a cost, so the word "Inventory" makes room. */
@Mixin(AnvilScreen.class)
abstract class AnvilScreenMixin extends ItemCombinerScreen<AnvilMenu> {
    private AnvilScreenMixin(AnvilMenu menu, Inventory bag, Component title, ResourceLocation look) {
        super(menu, bag, title, look);
    }

    @Inject(method = "renderLabels", at = @At("HEAD"), cancellable = true)
    private void why(GuiGraphics g, int x, int y, CallbackInfo ci) {
        String why = menu.getSlot(2).hasItem() ? null : Anvil.why(menu.getSlot(0).getItem(), menu.getSlot(1).getItem(), minecraft.player.getAbilities().instabuild);
        if (why == null) return;
        g.drawString(font, title, titleLabelX, titleLabelY, 0x404040, false);
        int left = imageWidth - 10 - font.width(why);
        g.fill(left - 2, 67, imageWidth - 8, 79, 0x4F000000);
        g.drawString(font, why, left, 69, 0xFF6060);
        ci.cancel();
    }
}
