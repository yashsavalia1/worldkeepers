package dev.worldkeepers.client.mixin.oldworlds;

import dev.worldkeepers.client.oldworlds.OldWorldScreen;
import dev.worldkeepers.oldworlds.OldWorlds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The list, "Continue" on the title screen and quick play all come through here. */
@Mixin(WorldOpenFlows.class)
abstract class OpenWorldMixin {
    @Shadow
    @Final
    private Minecraft minecraft;
    @Shadow
    @Final
    private LevelStorageSource levelSource;

    @Inject(method = "openWorld", at = @At("HEAD"), cancellable = true)
    private void worldkeepers$old(String id, Runnable back, CallbackInfo ci) {
        if (!OldWorlds.old(levelSource.getLevelPath(id))) return;
        ci.cancel();
        minecraft.setScreen(new OldWorldScreen(id, OldWorlds.name(levelSource.getLevelPath(id)), back));
    }
}
