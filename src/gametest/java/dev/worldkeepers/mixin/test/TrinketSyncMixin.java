package dev.worldkeepers.mixin.test;

import dev.emi.trinkets.api.LivingEntityTrinketComponent;
import org.spongepowered.asm.mixin.Mixin;

/** Test players have no client, and Cardinal Components throws out whoever cannot receive this component. */
@Mixin(LivingEntityTrinketComponent.class)
public abstract class TrinketSyncMixin {
    public boolean isRequiredOnClient() {
        return false;
    }
}
