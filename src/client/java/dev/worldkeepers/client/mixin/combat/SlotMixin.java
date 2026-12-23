package dev.worldkeepers.client.mixin.combat;

import dev.worldkeepers.combat.Quirks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Quirky things and relics lie on their colour. */
@Mixin(AbstractContainerScreen.class)
abstract class SlotMixin {
    @Inject(method = "renderSlot", at = @At("HEAD"))
    private void rarity(GuiGraphics g, Slot slot, CallbackInfo ci) {
        int r = Quirks.rarity(slot.getItem());
        if (r > 0) g.fillGradient(slot.x, slot.y, slot.x + 16, slot.y + 16, 0x18000000 | Quirks.COLORS[r], 0xA0000000 | Quirks.COLORS[r]);
    }
}
