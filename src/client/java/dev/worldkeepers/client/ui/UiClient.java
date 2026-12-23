package dev.worldkeepers.client.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.story.StoryClient;
import dev.worldkeepers.client.title.CreditsScreen;
import dev.worldkeepers.client.title.Gallery;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.ui.UiSystem;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientWorldEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.UUID;

/** HUD, map, journal. */
public final class UiClient {
    /** Where the compass leads. */
    public record Target(String name, String ns, int x, int y, int z, boolean quest) {
        double distance(Minecraft mc) {
            return Math.hypot(x + .5 - mc.player.getX(), z + .5 - mc.player.getZ());
        }
    }

    /** {save, maps:{ns:{name,x,z,sites:[{id,name,icon,hint,found,safe,x,y,z,bosses}]}}}, only what this player may know. */
    public static JsonObject map = new JsonObject();
    public static JsonArray others = new JsonArray();
    static final KeyMapping MAP = key("Map", GLFW.GLFW_KEY_M), JOURNAL = key("Journal", GLFW.GLFW_KEY_J), NOW = key("What now?", GLFW.GLFW_KEY_U);
    /** The best lists of this save: {record id: [{name, value}]}. */
    static JsonObject boards = new JsonObject();

    private UiClient() {}

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("Worldkeepers: " + name, InputConstants.Type.KEYSYM, code, "Worldkeepers");
    }

    public static void init() {
        if (System.getProperty("harness.out") != null) for (String n : new String[]{"Start", "Look", "Road", "Engine", "Gauge", "Museum", "Work", "Sun", "Dream", "Bone", "Moon", "Seven", "Heaven", "Throne", "Finale", "Night", "Events", "First"}) {
            try {
                Class.forName("dev.worldkeepers.client.ui.Qa" + n).getMethod("init").invoke(null);
            } catch (ClassNotFoundException none) {
                // This playtester has no scenes.
            } catch (ReflectiveOperationException e) {
                dev.worldkeepers.Worldkeepers.LOG.error("Qa" + n, e);
            }
        }
        KeyBindingHelper.registerKeyBinding(MAP);
        KeyBindingHelper.registerKeyBinding(JOURNAL);
        KeyBindingHelper.registerKeyBinding(NOW);
        UiOptions.apply();
        Hints.init();
        ClientWorldEvents.AFTER_CLIENT_WORLD_CHANGE.register((mc, level) -> {
            Hud.arrive();
            moved = true;
            Next.arrive();
        });
        WorldRenderEvents.AFTER_ENTITIES.register(Next::render);
        ClientPlayNetworking.registerGlobalReceiver(UiSystem.News.TYPE, (p, ctx) -> receive(p.kind(), JsonParser.parseString(p.json()).getAsJsonObject()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> mc.execute(() -> {
            MapStore.leave();
            map = new JsonObject();
            others = new JsonArray();
            boards = new JsonObject();
            lead = new JsonObject();
            Feats.WORN.clear();
            Hud.reset();
            Hints.reset();
        }));
        ClientTickEvents.START_CLIENT_TICK.register(UiClient::hold);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (MAP.consumeClick()) if (mc.screen == null && mc.player != null) mc.setScreen(new MapScreen());
            while (JOURNAL.consumeClick()) if (mc.screen == null && mc.player != null) mc.setScreen(new JournalScreen());
            while (NOW.consumeClick()) if (mc.screen == null && mc.player != null) Next.ask(mc);
            if (mc.player == null) return;
            MapStore.tick(mc);
            if (!mc.isPaused()) {
                Hud.tick(mc);
                Hints.tick(mc);
                Next.follow(mc);
            }
            if (mc.player.tickCount % 100 == 0) Gallery.collect();
        });
        MapStore.init();
        Hud.init();
        UiScenes.init();
    }

    private static boolean held;

    /** "Press, do not hold": whatever was begun with the use key goes on after it is let go, until it is pressed again. */
    private static void hold(Minecraft mc) {
        KeyMapping use = mc.options.keyUse;
        if (mc.player == null || !UiOptions.now.toggle || !mc.player.isUsingItem() || mc.screen != null) {
            if (held) use.setDown(false);
            held = false;
        } else if (!held) {
            if (!use.isDown()) {
                held = true;
                use.setDown(true);
            }
        } else if (use.consumeClick()) {
            held = false;
            use.setDown(false);
        }
    }

    static void receive(String kind, JsonObject json) {
        switch (kind) {
            case "map" -> {
                map = json;
                MapStore.open(Content.str(json, "save", "world"));
            }
            case "others" -> others = Content.list(json, "all");
            case "area" -> Hud.area(json);
            case "difficulty" -> {
                // Pictures are taken of the world, not of the question.
                Minecraft mc = Minecraft.getInstance();
                if (System.getProperty("harness.out") == null) Hud.later(() -> mc.setScreen(new DifficultyScreen(null)));
            }
            case "titles" -> json.entrySet().forEach(e -> {
                UUID who;
                try {
                    who = UUID.fromString(e.getKey());
                } catch (IllegalArgumentException bad) {
                    return;
                }
                if (e.getValue().getAsString().isEmpty()) Feats.WORN.remove(who);
                else Feats.WORN.put(who, e.getValue().getAsString());
            });
            case "lead" -> lead = json;
            case "boards" -> boards = json;
            case "feat", "near", "record" -> Hud.praise(kind, json);
            case "ending" -> {
                Gallery.ending(Content.str(json, "id", ""));
                Minecraft.getInstance().setScreen(new CreditsScreen(json, null));
            }
            default -> {}
        }
    }

    static String here() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? "" : Worldkeepers.ns(mc.level);
    }

    /** How many notes hang on the right. */
    public static int toasts;
    /** Who has the first task in this world, made like a quest with one step. Empty when it has begun. */
    static JsonObject lead = new JsonObject();

    public static float scale() {
        return Hud.scale();
    }

    public static float notes() {
        return Hud.notes();
    }

    /** Set on arrival: notes about steps of the old world are dropped. */
    public static boolean moved;

    /** Titles and notes that come too early wait. */
    public static boolean view() {
        return Hud.view();
    }

    public static boolean hold(net.minecraft.network.chat.Component title) {
        return Hud.hold(title.getString());
    }

    public static boolean arriving() {
        return Hud.arriving();
    }

    public static boolean naming() {
        return Hud.naming();
    }

    public static void title(net.minecraft.client.gui.GuiGraphics g, net.minecraft.network.chat.Component title, net.minecraft.network.chat.Component line, float a) {
        Hud.title(g, title.getString(), line == null ? "" : line.getString(), title.getStyle().getColor() == null ? dev.worldkeepers.client.Paper.WHITE : title.getStyle().getColor().getValue(), a);
    }

    static String worldName(String ns) {
        if (ns.equals("toolbox")) return "Everywhere";
        return Content.str(Content.world(ns), "name", ns.equals("firstmark") ? "The Overworld" : ns.equals("worldkeepers") ? "Everywhere" : ns.replace('_', ' '));
    }

    /** The people somebody has talked to. The game keeps the bosses somebody has faced in the same list. */
    public static List<String> met() {
        return Content.strings(StoryClient.state, "met").stream().filter(id -> Content.get("npcs", id) != null).toList();
    }

    /** The followed quest. Whoever follows a story in another world is led to the one who begins the story of this world. */
    static JsonObject tracked() {
        JsonObject q = followed();
        if (lead.size() == 0 || !Content.str(lead, "ns", "").equals(here())) return q;
        Target t = q == null ? null : questTarget(q);
        return q == null || t != null && !t.ns().equals(here()) ? lead : q;
    }

    /** "What now?" without the key. */
    public static void next() {
        Next.show();
    }

    static JsonObject followed() {
        String id = Content.str(StoryClient.state, "tracked", "");
        for (JsonObject q : Content.objects(StoryClient.state, "quests")) if (!id.isEmpty() && Content.str(q, "id", "").equals(id) && !Content.str(q, "state", "").equals("done")) return q;
        return null;
    }

    static List<JsonObject> openSteps(JsonObject quest) {
        return Content.objects(quest, "steps").stream().filter(s -> Content.flag(s, "open", false) && !Content.flag(s, "done", false)).toList();
    }

    /** Where a world lies twice, side by side: the same spot in the half in which the player is. */
    static int side(String ns, int x) {
        Minecraft mc = Minecraft.getInstance();
        int m = mc.player == null || !ns.equals(here()) ? 0 : WorldSystem.mirror(ns);
        if (m == 0 || mc.player.getX() > m / 2. == x > m / 2.) return x;
        return x > m / 2. ? x - m : x + m;
    }

    static Target questTarget(JsonObject quest) {
        for (JsonObject s : openSteps(quest)) {
            JsonArray at = Content.list(s, "at");
            if (at.size() < 3) continue;
            String pin = Content.str(s, "pin", "");
            String ns = pin.contains(":") ? pin.substring(0, pin.indexOf(':')) : Content.str(quest, "ns", "firstmark");
            if (ns.equals("links") || ns.equals("worldkeepers")) ns = "firstmark";
            return new Target(Content.str(s, "text", ""), ns, side(ns, at.get(0).getAsInt()), at.get(1).getAsInt(), at.get(2).getAsInt(), true);
        }
        return null;
    }

    /** What the player picked on the map, else the tracked quest. */
    public static Target target() {
        Target own = MapStore.follow;
        if (own != null) return new Target(own.name(), own.ns(), side(own.ns(), own.x()), own.y(), own.z(), own.quest());
        JsonObject q = tracked();
        return q == null ? null : questTarget(q);
    }

    static boolean beaten(JsonObject site) {
        List<String> bosses = Content.strings(site, "bosses");
        return !bosses.isEmpty() && Content.strings(StoryClient.state, "bosses").containsAll(bosses);
    }
}
