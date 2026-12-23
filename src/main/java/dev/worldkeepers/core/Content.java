package dev.worldkeepers.core;

import com.google.gson.*;
import dev.worldkeepers.Worldkeepers;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.BiConsumer;

/** Everything the content files say, as JSON. See docs/CONTENT.md for the fields. */
public final class Content {
    private static final Map<String, JsonObject> FILES = new LinkedHashMap<>();
    private static final Map<String, Map<String, JsonObject>> INDEX = new HashMap<>();

    private Content() {}

    public static void load() {
        for (JsonElement e : read("/wk/index.json").getAsJsonArray()) {
            String ns = e.getAsString();
            JsonObject file = read("/wk/" + ns + ".json").getAsJsonObject();
            FILES.put(ns, file);
            file.entrySet().forEach(s -> {
                if (!s.getValue().isJsonArray()) return;
                Map<String, JsonObject> byId = INDEX.computeIfAbsent(s.getKey(), k -> new LinkedHashMap<>());
                for (JsonElement x : s.getValue().getAsJsonArray()) {
                    if (x.isJsonObject() && x.getAsJsonObject().has("id")) byId.put(x.getAsJsonObject().get("id").getAsString(), x.getAsJsonObject());
                }
            });
        }
        Worldkeepers.LOG.info("Content: {} worlds, {}", FILES.size(), INDEX.entrySet().stream().map(e -> e.getValue().size() + " " + e.getKey()).sorted().toList());
    }

    private static JsonElement read(String path) {
        try (InputStream in = Content.class.getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("Missing " + path + ", run tools/gen.py");
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (java.io.IOException e) {
            throw new IllegalStateException(path, e);
        }
    }

    public static InputStream build(String fullId) {
        String[] id = fullId.split(":");
        return Content.class.getResourceAsStream("/wk/builds/" + id[0] + "/" + id[1] + ".wkb");
    }

    public static Set<String> namespaces() {
        return FILES.keySet();
    }

    public static JsonObject file(String ns) {
        return FILES.getOrDefault(ns, new JsonObject());
    }

    /** The {@code world} object of a namespace, empty when it has none. */
    public static JsonObject world(String ns) {
        return obj(file(ns), "world");
    }

    /** All entries of one section over all worlds, in load order, by full id. */
    public static Map<String, JsonObject> all(String section) {
        return INDEX.getOrDefault(section, Map.of());
    }

    public static void each(String section, BiConsumer<String, JsonObject> run) {
        FILES.forEach((ns, file) -> list(file, section).forEach(e -> run.accept(ns, e.getAsJsonObject())));
    }

    /** One entry by full id, or null. */
    public static JsonObject get(String section, String fullId) {
        return all(section).get(fullId);
    }

    public static String str(JsonObject o, String key, String def) {
        JsonElement e = o.get(key);
        return e == null || e.isJsonNull() ? def : e.getAsString();
    }

    public static double num(JsonObject o, String key, double def) {
        JsonElement e = o.get(key);
        return e == null || e.isJsonNull() ? def : e.getAsDouble();
    }

    public static int integer(JsonObject o, String key, int def) {
        return (int) num(o, key, def);
    }

    public static boolean flag(JsonObject o, String key, boolean def) {
        JsonElement e = o.get(key);
        return e == null || e.isJsonNull() ? def : e.getAsBoolean();
    }

    /** Empty as well when there is no such object: the signpost "lead" looks like a quest and is none. */
    public static JsonArray list(JsonObject o, String key) {
        JsonElement e = o == null ? null : o.get(key);
        return e == null || !e.isJsonArray() ? new JsonArray() : e.getAsJsonArray();
    }

    public static List<String> strings(JsonObject o, String key) {
        List<String> out = new ArrayList<>();
        list(o, key).forEach(e -> out.add(e.getAsString()));
        return out;
    }

    public static List<JsonObject> objects(JsonObject o, String key) {
        List<JsonObject> out = new ArrayList<>();
        list(o, key).forEach(e -> out.add(e.getAsJsonObject()));
        return out;
    }

    public static JsonObject obj(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e == null || !e.isJsonObject() ? new JsonObject() : e.getAsJsonObject();
    }

    /** {@code "#rrggbb"} to 0xRRGGBB. */
    public static int color(String hex, int def) {
        return hex == null || !hex.startsWith("#") ? def : Integer.parseInt(hex.substring(1), 16);
    }
}
