package dev.worldkeepers.client.mixin.world;

import dev.worldkeepers.world.Ceiling;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
abstract class CeilingInputMixin extends Input {
    @Inject(method = "tick", at = @At("TAIL"))
    private void wk$mirror(boolean slow, float factor, CallbackInfo ci) {
        if (Minecraft.getInstance().player != null && Ceiling.turned(Minecraft.getInstance().player)) leftImpulse = -leftImpulse;
    }
}
