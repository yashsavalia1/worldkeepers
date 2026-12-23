package dev.worldkeepers.client.mixin.ui;

import dev.worldkeepers.client.ui.UiClient;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
abstract class GoalColor {
    @Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
    private void worldkeepers$goal(CallbackInfoReturnable<Integer> out) {
        if (UiClient.marked((Entity) (Object) this)) out.setReturnValue(0xFFC24A);
    }
}
