package dev.worldkeepers.client.mixin.title;

import dev.worldkeepers.client.title.TitleClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Shadow public ClientLevel level;
    @Shadow private boolean clientLevelTeardownInProgress;

    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen worldkeepers$title(Screen screen) {
        // Outside a world the game turns "no screen" into the title screen.
        return TitleClient.swap(screen == null && level == null && !clientLevelTeardownInProgress ? new TitleScreen() : screen);
    }
}
