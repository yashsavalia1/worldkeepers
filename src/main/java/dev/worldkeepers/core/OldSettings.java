package dev.worldkeepers.core;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/** Settings of the pack only reach new installs. What 0.3.0 repairs in them is changed once in games that are already there, before the other mods read them. */
public final class OldSettings implements PreLaunchEntrypoint {
    @Override
    public void onPreLaunch() {
        Path game = FabricLoader.getInstance().getGameDir(), config = FabricLoader.getInstance().getConfigDir(), done = config.resolve("worldkeepers-settings-030");
        if (Files.exists(done) || !Files.isDirectory(config)) return;
        try {
            change(config.resolve("emi.css"), Map.of("effect-location: left-compressed;", "effect-location: top;"));
            change(game.resolve("options.txt"), Map.of("key_zoomify.key.zoom:key.keyboard.z", "key_zoomify.key.zoom:key.keyboard.unknown"));
            Path sorting = config.resolve("inventoryprofilesnext/inventoryprofiles.json");
            if (Files.exists(sorting) && !Files.readString(sorting).contains("\"LockedSlotsSettings\"")) change(sorting, Map.of("\"ModSettings\": {", "\"LockedSlotsSettings\": {\n    \"enable_lock_slots\": false\n  },\n  \"ModSettings\": {"));
            Files.writeString(done, "0.3.0 has corrected older settings once. Without this file it does so again.\n");
        } catch (IOException e) {
            org.slf4j.LoggerFactory.getLogger("worldkeepers").warn("Older settings stay as they are", e);
        }
    }

    static void change(Path file, Map<String, String> words) throws IOException {
        if (!Files.exists(file)) return;
        String was = Files.readString(file), now = was;
        for (var w : words.entrySet()) now = now.replace(w.getKey(), w.getValue());
        if (!now.equals(was)) Files.writeString(file, now);
    }
}
