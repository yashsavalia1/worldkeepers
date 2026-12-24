package dev.worldkeepers.client.oldworlds;

import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.client.title.TitleScenes;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screens.TitleScreen;

public final class OldWorldClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Scenes.add("menu_old_world", mc -> {
            TitleScenes.scale(mc, 4);
            mc.setScreen(new OldWorldScreen("a", "The Long Way Round", () -> mc.setScreen(new TitleScreen())));
        }, 20);
    }
}
