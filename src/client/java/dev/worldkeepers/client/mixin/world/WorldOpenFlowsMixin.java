package dev.worldkeepers.client.mixin.world;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.Lifecycle;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** For Minecraft every world with lands of its own is an experiment, and it would warn of it at every start. The questions about old worlds and other versions stay. Another mod may do the same: then this one does nothing. */
@Mixin(WorldOpenFlows.class)
abstract class WorldOpenFlowsMixin {
    @ModifyExpressionValue(method = "openWorldCheckWorldStemCompatibility", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/WorldData;worldGenSettingsLifecycle()Lcom/mojang/serialization/Lifecycle;"), require = 0)
    private Lifecycle worldkeepers$load(Lifecycle was) {
        return was == Lifecycle.experimental() ? Lifecycle.stable() : was;
    }

    @ModifyVariable(method = "confirmWorldCreation", at = @At("HEAD"), argsOnly = true, require = 0)
    private static Lifecycle worldkeepers$create(Lifecycle was) {
        return was == Lifecycle.experimental() ? Lifecycle.stable() : was;
    }
}
