package dev.worldkeepers.client.title;

import dev.worldkeepers.client.Scenes;
import net.minecraft.client.Minecraft;

import java.util.Map;

/** Pictures of the title screen in every state, and of the credits. */
public final class TitleScenes {
    private TitleScenes() {}

    /** gui 2 and 3 as on a 1280 x 720 window, whatever the real one has: 640 or 427 pixels wide. */
    public static void scale(Minecraft mc, int gui) {
        mc.options.guiScale().set(Math.round(mc.getWindow().getWidth() * gui / 1280f));
        mc.resizeDisplay();
    }

    private static void title(String name, int gui, TitleClient.Summary save) {
        Scenes.add(name, mc -> {
            scale(mc, gui);
            mc.setScreen(new WkTitle(save));
        }, 110);
    }

    /** The last place behind the title. The scene "pause" has to come before, it takes the picture. */
    public static void place() {
        Scenes.add("title_place", mc -> {
            scale(mc, 2);
            mc.setScreen(new WkTitle(new TitleClient.Summary(LastPlace.level(mc.getSingleplayerServer()), "The Long Way Round", 2, Map.of("museum", "keep"), "", 512000, "")));
        }, 160);
    }

    public static void init() {
        title("menu_title", 2, TitleClient.Summary.NONE);
        title("menu_title_act2", 3, new TitleClient.Summary("a", "The Long Way Round", 2, Map.of("museum", "keep", "workshop", "share", "buried_sun", "free", "sleeping_kingdom", "keep"), "", 512000, "Two Leads"));
        for (String end : dev.worldkeepers.ui.UiSystem.ENDINGS) title("menu_title_" + end, 2, new TitleClient.Summary("a", "My world", 4, Map.of("buried_sun", "keep"), end, 2412000, ""));
        Scenes.add("menu_gallery", mc -> {
            scale(mc, 3);
            Gallery.ending("complete");
            Gallery.ending("destroy");
            mc.setScreen(new Gallery(null, "Endings"));
        }, 10);
        for (String end : dev.worldkeepers.ui.UiSystem.ENDINGS) {
            Scenes.add(end.equals("inherit") ? "credits" : "credits_" + end, mc -> {
                scale(mc, end.equals("complete") ? 3 : 2);
                mc.setScreen(CreditsScreen.at(end, 420));
            }, 10);
        }
    }
}
