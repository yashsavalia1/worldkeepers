package dev.worldkeepers.client.title;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.ui.UiSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.world.level.storage.LevelSummary;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public final class TitleClient {
    /** What the title screen knows about the newest save. level is null when there is none. */
    public record Summary(String level, String name, int act, Map<String, String> resolved, String ending, long ticks, String quest) {
        static final Summary NONE = new Summary(null, "", 0, Map.of(), "", 0, "");

        /** 0 is all lines, 10 is all colour. */
        int progress() {
            if (level == null) return -1;
            if (!ending.isEmpty()) return 12;
            return Math.max(resolved.size(), new int[]{0, 2, 4, 7, 9}[Math.clamp(act, 0, 4)]);
        }
    }

    /** Set when our title screen failed once. The normal one is used from then on. */
    static boolean broken;

    private TitleClient() {}

    public static void init() {
        LastPlace.init();
    }

    public static Screen swap(Screen screen) {
        return !broken && screen != null && screen.getClass() == TitleScreen.class ? new WkTitle(null) : screen;
    }

    static CompletableFuture<Summary> newest(Minecraft mc) {
        try {
            var source = mc.getLevelSource();
            return source.loadLevelSummaries(source.findLevelCandidates()).thenApply(all -> all.stream().filter(s -> !s.isDisabled())
                    .max(Comparator.comparingLong(LevelSummary::getLastPlayed)).map(s -> read(source.getLevelPath(s.getLevelId()), s)).orElse(Summary.NONE));
        } catch (Exception e) {
            Worldkeepers.LOG.warn("Saves not listed: {}", e.toString());
            return CompletableFuture.completedFuture(Summary.NONE);
        }
    }

    private static Summary read(Path folder, LevelSummary s) {
        JsonObject o = new JsonObject();
        Path file = folder.resolve(UiSystem.SUMMARY);
        try {
            if (Files.exists(file)) o = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
        } catch (Exception e) {
            Worldkeepers.LOG.warn("Summary of {} is unreadable: {}", s.getLevelId(), e.toString());
        }
        Map<String, String> worlds = new HashMap<>();
        Content.obj(o, "resolved").entrySet().forEach(e -> worlds.put(e.getKey(), e.getValue().getAsString()));
        return new Summary(s.getLevelId(), s.getLevelName(), Content.integer(o, "act", 0), worlds, Content.str(o, "ending", ""), (long) Content.num(o, "ticks", 0), Content.str(o, "quest", ""));
    }
}
