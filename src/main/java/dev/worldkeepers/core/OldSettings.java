package dev.worldkeepers.core;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Settings of the pack only reach new installs. What a version repairs in them is changed once in games and servers that are already there, before the other mods read them. */
public final class OldSettings implements PreLaunchEntrypoint {
    private static final String TERMINAL = "key_key.toms_storage.open_terminal:", ZOOM = "key_zoomify.key.zoom:", Z = "key.keyboard.z", GRAVE = "key.keyboard.grave.accent", NONE = "key.keyboard.unknown";

    private interface Step {
        void run() throws IOException;
    }

    @Override
    public void onPreLaunch() {
        Path game = FabricLoader.getInstance().getGameDir(), config = FabricLoader.getInstance().getConfigDir();
        if (!Files.isDirectory(config)) return;
        once(config, "030", () -> {
            change(config.resolve("emi.css"), Map.of("effect-location: left-compressed;", "effect-location: top;"));
            Path sorting = config.resolve("inventoryprofilesnext/inventoryprofiles.json");
            if (Files.exists(sorting) && !Files.readString(sorting).contains("\"LockedSlotsSettings\"")) change(sorting, Map.of("\"ModSettings\": {", "\"LockedSlotsSettings\": {\n    \"enable_lock_slots\": false\n  },\n  \"ModSettings\": {"));
        });
        once(config, "minimap", () -> change(config.resolve("xaero/lib/common.cfg"), Map.of("everyone_tracks_everyone = false", "everyone_tracks_everyone = true")));
        once(config, "backpack", () -> change(config.resolve("travelersbackpack.json5"), Map.of("\"inventorySlotCount\": 63", "\"inventorySlotCount\": 72", "\"inventorySlotCount\": 81", "\"inventorySlotCount\": 99", "\"upgradeSlotCount\": 5", "\"upgradeSlotCount\": 6", "\"toolSlotCount\": 5", "\"toolSlotCount\": 6", "\"enableLoot\": true", "\"enableLoot\": false")));
        once(config, "keys", () -> add(game.resolve("options.txt"), TERMINAL + GRAVE, "key_create.keyinfo.toolbelt:key.keyboard.right.alt", "key_create.keyinfo.toolmenu:key.keyboard.right.alt", "key_create.keyinfo.alt_modifier:key.keyboard.right.alt"));
        swapKeys(game, config);
        zoomKey(game, config);
        mouseKeys(game, config);
    }

    /** Backpack and travel ability change places, but only where both still are as the pack once set them. */
    public static void swapKeys(Path game, Path config) {
        once(config, "backpack_key", () -> {
            Path file = game.resolve("options.txt");
            if (!Files.exists(file)) return;
            List<String> lines = new ArrayList<>(Files.readAllLines(file));
            String bag = "key_key.travelersbackpack.inventory:key.keyboard.", ability = "key_Travel ability (hold to choose):key.keyboard.";
            int a = lines.indexOf(bag + "h"), b = lines.indexOf(ability + "b");
            if (a < 0 || b < 0) return;
            lines.set(a, bag + "b");
            lines.set(b, ability + "h");
            Files.write(file, lines);
        });
    }

    /** Zoom is on Z again, the wireless terminal left of the 1. A key somebody chose stays. */
    public static void zoomKey(Path game, Path config) {
        once(config, "zoom_key", () -> {
            Path file = game.resolve("options.txt");
            if (!Files.exists(file)) return;
            List<String> lines = new ArrayList<>(Files.readAllLines(file));
            if (List.of("", NONE, Z, "key.mouse.left").contains(bound(lines, TERMINAL))) bind(lines, TERMINAL, free(lines, GRAVE) ? GRAVE : NONE);
            if (List.of("", NONE).contains(bound(lines, ZOOM)) && free(lines, Z)) bind(lines, ZOOM, Z);
            Files.write(file, lines);
        });
    }

    /** At every start: whatever shares a mouse button with attack or use gets the key of the pack back, or that of its mod. */
    public static void mouseKeys(Path game, Path config) {
        Path file = game.resolve("options.txt"), pack = config.resolve("yosbr/options.txt");
        if (!Files.exists(file)) return;
        try {
            List<String> lines = Files.readAllLines(file), ours = Files.exists(pack) ? Files.readAllLines(pack) : List.of(), now = new ArrayList<>();
            String attack = bound(lines, "key_key.attack:"), use = bound(lines, "key_key.use:");
            List<String> taken = List.of(attack.isEmpty() ? "key.mouse.left" : attack, use.isEmpty() ? "key.mouse.right" : use);
            for (String l : lines) {
                String name = l.substring(0, l.lastIndexOf(':') + 1), key = l.substring(name.length());
                if (!name.startsWith("key_") || name.equals("key_key.attack:") || name.equals("key_key.use:") || !key.matches("key\\.mouse\\.(left|right)") || !taken.contains(key)) now.add(l);
                else if (!bound(ours, name).isEmpty()) now.add(name + bound(ours, name));
            }
            if (!now.equals(lines)) Files.write(file, now);
        } catch (IOException e) {
            org.slf4j.LoggerFactory.getLogger("worldkeepers").warn("Keys stay as they are", e);
        }
    }

    private static String bound(List<String> lines, String name) {
        return lines.stream().filter(l -> l.startsWith(name)).map(l -> l.substring(name.length())).findFirst().orElse("");
    }

    private static void bind(List<String> lines, String name, String key) {
        lines.removeIf(l -> l.startsWith(name));
        lines.add(name + key);
    }

    private static boolean free(List<String> lines, String key) {
        return lines.stream().noneMatch(l -> l.startsWith("key_") && l.endsWith(":" + key));
    }

    private static void once(Path config, String name, Step step) {
        Path done = config.resolve("worldkeepers-settings-" + name);
        if (Files.exists(done)) return;
        try {
            step.run();
            Files.writeString(done, "Worldkeepers has corrected older settings once. Without this file it does so again.\n");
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

    /** Keys of new mods that would otherwise start on one of ours. A key that has a line already stays as it is. */
    static void add(Path file, String... lines) throws IOException {
        if (!Files.exists(file)) return;
        String was = Files.readString(file);
        StringBuilder now = new StringBuilder(was);
        if (!was.isEmpty() && !was.endsWith("\n")) now.append("\n");
        for (String l : lines) if (!was.contains(l.substring(0, l.indexOf(':') + 1))) now.append(l).append("\n");
        Files.writeString(file, now);
    }
}
