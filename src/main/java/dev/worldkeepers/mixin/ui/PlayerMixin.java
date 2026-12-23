package dev.worldkeepers.mixin.ui;

import dev.worldkeepers.ui.Feats;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The chosen title behind the name, in chat and above the head. */
@Mixin(Player.class)
abstract class PlayerMixin {
    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void worldkeepers$title(CallbackInfoReturnable<Component> cir) {
        String title = Feats.behind(((Player) (Object) this).getUUID());
        if (!title.isEmpty()) cir.setReturnValue(Component.empty().append(cir.getReturnValue()).append(Component.literal(title).withColor(0xE0B860)));
    }
}
