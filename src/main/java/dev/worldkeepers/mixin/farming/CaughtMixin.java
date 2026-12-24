package dev.worldkeepers.mixin.farming;

import dev.worldkeepers.trades.Catch;
import net.minecraft.advancements.critereon.FishingRodHookedTrigger;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collection;

/** The game's own fishing and Tide both report here what came up. */
@Mixin(FishingRodHookedTrigger.class)
public class CaughtMixin {
    @Inject(method = "trigger(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/projectile/FishingHook;Ljava/util/Collection;)V", at = @At("HEAD"))
    private void wk$caught(ServerPlayer p, ItemStack rod, FishingHook hook, Collection<ItemStack> stacks, CallbackInfo ci) {
        Catch.caught(p, stacks);
    }
}
