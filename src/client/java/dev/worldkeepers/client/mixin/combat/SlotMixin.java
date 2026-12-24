package dev.worldkeepers.client.mixin.combat;

import dev.worldkeepers.combat.Relic;
import dev.worldkeepers.combat.Weapon;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Extra weapons lie on a colour of their own. */
@Mixin(AbstractContainerScreen.class)
abstract class SlotMixin {
    @Inject(method = "renderSlot", at = @At("HEAD"))
    private void rarity(GuiGraphics g, Slot slot, CallbackInfo ci) {
        if (slot.getItem().getItem() instanceof Weapon w && w.family instanceof Relic) g.fillGradient(slot.x, slot.y, slot.x + 16, slot.y + 16, 0x18000000 | Relic.COLOR, 0xA0000000 | Relic.COLOR);
    }
}
