package dev.worldkeepers.client.ui;

import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;

/** The way into EMI and back to the journal. Only touched when EMI is there. */
final class Recipes {
    private static Screen back;

    private Recipes() {}

    static void open(ItemStack item) {
        Minecraft mc = Minecraft.getInstance();
        Screen from = mc.screen;
        EmiApi.displayRecipes(EmiStack.of(item));
        back = mc.screen == from ? null : from;
    }

    /** EMI goes back to the inventory. Whoever came from the journal wants to be there again. */
    static void tick(Minecraft mc) {
        if (back == null || mc.screen != null && !(mc.screen instanceof AbstractContainerScreen)) return;
        if (mc.screen != null) mc.setScreen(back);
        back = null;
    }
}
