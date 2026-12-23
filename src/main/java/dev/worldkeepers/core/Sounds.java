package dev.worldkeepers.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Own sounds and music by name: sfx.bonk, music.buried_sun, voice.metal.hurt. All names: docs/SOUNDS.md. */
public final class Sounds {
    private static final Logger LOG = LoggerFactory.getLogger("worldkeepers/sounds");
    private static final Map<String, SoundEvent> ALL = new LinkedHashMap<>();
    private static final Set<String> MISSING = new HashSet<>();

    private Sounds() {}

    /** Registers one event per entry of sounds.json, so a new sound needs no Java. */
    public static void init() {
        if (!ALL.isEmpty()) return;
        try (var in = Sounds.class.getResourceAsStream("/assets/worldkeepers/sounds.json")) {
            for (var e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().entrySet()) {
                ResourceLocation id = ResourceLocation.fromNamespaceAndPath("worldkeepers", e.getKey());
                float far = far(e.getValue().getAsJsonObject());
                ALL.put(e.getKey(), Registry.register(BuiltInRegistries.SOUND_EVENT, id,
                        far > 0 ? SoundEvent.createFixedRangeEvent(id, far) : SoundEvent.createVariableRangeEvent(id)));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** The server only sends a sound this far, the client fades it over the same distance. */
    private static float far(JsonObject event) {
        JsonElement first = event.getAsJsonArray("sounds").get(0);
        return first.isJsonObject() && first.getAsJsonObject().has("attenuation_distance") ? first.getAsJsonObject().get("attenuation_distance").getAsFloat() : 0;
    }

    /** "sfx.bonk", "bonk" or a full id such as "minecraft:block.anvil.use". Never null: unknown names give a quiet click and one log line. */
    public static SoundEvent get(String name) {
        String key = name.startsWith("worldkeepers:") ? name.substring(13) : name;
        SoundEvent own = ALL.getOrDefault(key, ALL.get("sfx." + key));
        if (own != null) return own;
        ResourceLocation id = key.contains(":") ? ResourceLocation.tryParse(key) : null;
        if (id != null && BuiltInRegistries.SOUND_EVENT.containsKey(id)) return BuiltInRegistries.SOUND_EVENT.get(id);
        if (MISSING.add(name)) LOG.warn("No sound called {}", name);
        return ALL.get("sfx.click");
    }

    public static boolean has(String name) {
        return ALL.containsKey(name);
    }
}
