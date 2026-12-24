package dev.worldkeepers.mixin.storage;

import dev.worldkeepers.storage.Reach;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The mod only opens a terminal whose chunk is loaded. Ours loads it. */
@Pseudo
@Mixin(targets = "com.tom.storagemod.item.AdvWirelessTerminalItem", remap = false)
abstract class WirelessItemMixin {
    @Inject(method = "activateTerminal", at = @At("HEAD"), cancellable = true, remap = false)
    private static void worldkeepers$open(Level level, ItemStack item, Player p, InteractionHand hand, CallbackInfoReturnable<InteractionResult> out) {
        if (p instanceof ServerPlayer sp) out.setReturnValue(Reach.open(sp, item));
    }
}
