package dev.worldkeepers.mixin.enchanting;

import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The item stays at the top of the list when the window is taller. */
@Mixin(Slot.class)
public interface SlotAccessor {
    @Mutable
    @Accessor("y")
    void wk$y(int y);
}
