package dev.worldkeepers.core;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** The plan in design/*.py as data: worlds, recipes, levels, places, quests, shops, prices. Written by tools/plan_export.py. */
public final class Design {
    private static final JsonObject PLAN = read();
    private static final Map<String, String> NOTES = notes();

    private Design() {}

    private static JsonObject read() {
        try (var in = Design.class.getResourceAsStream("/wk/plan.json")) {
            if (in == null) throw new IllegalStateException("Missing /wk/plan.json, run tools/gen.py");
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** order, layer, numbers, worlds, gates, names, weapons, rare, spoils, shops, enchants, coins, farming, storage, travel. */
    public static JsonObject section(String name) {
        return Content.obj(PLAN, name);
    }

    /** places, raws, items, recipes, upgrades, machines, portals, people, quests, gearset of one world. Empty for a name that is none. */
    public static JsonObject world(String ns) {
        return Content.obj(section("worlds"), ns);
    }

    /** 1 to 7: worlds of one layer are equally strong. */
    public static int layer(String ns) {
        return Content.integer(section("layer"), ns, 0);
    }

    /** One line about a thing of the game or of another mod: what it is good for, or where one gets it. Ours have theirs in the item. */
    public static String note(String id) {
        return NOTES.getOrDefault(id, "");
    }

    private static Map<String, String> notes() {
        Map<String, String> out = new HashMap<>();
        for (var w : section("worlds").entrySet()) for (String kind : new String[]{"machines", "items", "raws"}) for (JsonObject x : Content.objects(w.getValue().getAsJsonObject(), kind)) {
            String id = Content.str(x, "id", ""), ns = id.substring(0, id.indexOf(':'));
            if (!section("worlds").has(ns) && !ns.equals("worldkeepers")) out.putIfAbsent(id, Content.str(x, kind.equals("machines") ? "text" : kind.equals("items") ? "use" : "how", ""));
        }
        return out;
    }

    public static String name(String id) {
        return Content.str(section("names"), id, id);
    }
}
