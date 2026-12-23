package dev.worldkeepers.mixin.story;

import dev.worldkeepers.core.Hooks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemStack.class)
public class ItemStackMixin {
    @Inject(method = "onCraftedBy", at = @At("HEAD"))
    private void worldkeepers$crafted(Level level, Player player, int count, CallbackInfo ci) {
        ItemStack self = (ItemStack) (Object) this;
        if (count > 0 && player instanceof ServerPlayer p) Hooks.signal(p, "craft:" + BuiltInRegistries.ITEM.getKey(self.getItem()), count);
    }
}
