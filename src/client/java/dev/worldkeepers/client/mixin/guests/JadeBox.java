package dev.worldkeepers.client.mixin.guests;

import dev.worldkeepers.client.ui.UiClient;
import net.minecraft.client.renderer.Rect2i;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Jade moves its box below the bars of bosses. Our compass counts as one, whatever the player's settings say about the place. */
@Pseudo
@Mixin(targets = "snownee.jade.util.ClientProxy", remap = false)
abstract class JadeBox {
    @Inject(method = "getBossBarRect", at = @At("RETURN"), cancellable = true, remap = false)
    private static void worldkeepers$compass(CallbackInfoReturnable<Rect2i> out) {
        if (out.getReturnValue() == null && UiClient.top() != null) out.setReturnValue(UiClient.top());
    }
}
