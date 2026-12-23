package dev.worldkeepers.client.mixin.ui;

import dev.worldkeepers.client.ui.UiClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Whoever the next step is about has an outline that is seen through walls. */
@Mixin(Minecraft.class)
abstract class GoalGlow {
    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void worldkeepers$goal(Entity e, CallbackInfoReturnable<Boolean> out) {
        if (UiClient.marked(e)) out.setReturnValue(true);
    }
}
