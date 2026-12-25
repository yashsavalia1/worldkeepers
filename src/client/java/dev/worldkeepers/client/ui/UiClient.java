package dev.worldkeepers.client.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.mixin.ui.ActionLine;
import dev.worldkeepers.client.mob.Screenplay;
import dev.worldkeepers.client.story.StoryClient;
import dev.worldkeepers.client.title.CreditsScreen;
import dev.worldkeepers.client.title.Gallery;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.ui.UiSystem;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientWorldEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.List;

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
    /** The world the player is in, for map and journal: {ns, map: they made its map, places:[{id, name, kind, level, count, done, x, y, z}]}. x, y, z: the next one of its kind. count: how many this player has cleared. */
    public static JsonObject world = new JsonObject();

    private static final boolean EMI = FabricLoader.getInstance().isModLoaded("emi");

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
        ItemNotes.init();
        ClientWorldEvents.AFTER_CLIENT_WORLD_CHANGE.register((mc, level) -> {
            Hud.arrive();
            moved = true;
            Next.arrive();
        });
        WorldRenderEvents.LAST.register(Next::render);
        ClientPlayNetworking.registerGlobalReceiver(UiSystem.News.TYPE, (p, ctx) -> receive(p.kind(), JsonParser.parseString(p.json()).getAsJsonObject()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> mc.execute(() -> {
            MapStore.leave();
            Atlas.forget();
            map = new JsonObject();
            others = new JsonArray();
            world = new JsonObject();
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
            if (EMI) Recipes.tick(mc);
            if (!mc.isPaused()) {
                Hud.tick(mc);
                Hints.tick(mc);
                Next.follow(mc);
            }
            if (mc.player.tickCount % 100 == 0) Gallery.collect();
        });
        // A crafted map in the hand opens the sheet of its world.
        UseItemCallback.EVENT.register((p, level, hand) -> {
            var stack = p.getItemInHand(hand);
            var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (!level.isClientSide || !id.getPath().equals("world_map") || Content.world(id.getNamespace()).isEmpty()) return InteractionResultHolder.pass(stack);
            Minecraft mc = Minecraft.getInstance();
            mc.execute(() -> mc.setScreen(MapScreen.of(id.getNamespace())));
            return InteractionResultHolder.success(stack);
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
            case "world" -> {
                world = json;
                Atlas.cleared(json);
            }
            case "atlas" -> Atlas.receive(json);
            case "unroll" -> {
                Minecraft mc = Minecraft.getInstance();
                String ns = Content.str(json, "ns", "");
                Runnable open = () -> mc.setScreen(MapScreen.unroll(ns));
                // Whoever has just crafted it still stands at the crafting table.
                if (mc.player != null && mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) {
                    mc.player.closeContainer();
                    open.run();
                } else Hud.later(open);
            }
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

    /** Words on a small sheet over something in the world. at is where the sheet points. */
    public record Note(net.minecraft.world.phys.Vec3 at, List<String> lines) {}

    /** Whoever wants such sheets adds a supplier once. It is asked every frame, and only sheets within 12 blocks in plain sight are drawn. */
    public static final List<java.util.function.Supplier<List<Note>>> NOTES = new java.util.ArrayList<>();
    /** Whether the entity with this number has a speech bubble, so that no sign covers the words. */
    public static java.util.function.IntPredicate speaks = id -> false;
    /** Where speech bubbles were seen last: left, lower, right and upper edge, each from -1 to 1 across the window. */
    public static List<float[]> bubbles = List.of();

    /** What lies over the world now, in GUI pixels: tracker, small map, notes, titles, chat, whoever speaks, and the hearts. */
    public static List<float[]> lies(Minecraft mc) {
        float k = Hud.scale(), w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        float[] map = Next.map(mc);
        List<float[]> all = new java.util.ArrayList<>();
        all.add(new float[]{0, h - StoryClient.aboveHearts(mc), w, h});
        if (Hud.covered > 7) all.add(new float[]{0, 0, Hud.wide * k, Hud.covered * k});
        if (map != null) all.add(new float[]{map[0] - 4, 0, w, map[3] + 14});
        if (Hud.naming() && Hud.written != null) all.add(new float[]{Hud.written[0] * k, Hud.written[1] * k, Hud.written[2] * k, Hud.written[3] * k});
        if (chat > 0) all.add(new float[]{0, chat, 330, h - 40 - lift()});
        for (float[] r : new float[][]{dev.worldkeepers.client.story.PaperToast.lies(), StoryClient.sheet(mc), AbilityCard.lies()}) if (r != null) all.add(r);
        return all;
    }

    /** Where notes begin at the right edge, in GUI pixels: under the small map and what is written below it. */
    public static float corner() {
        float[] map = Next.map(Minecraft.getInstance());
        return map == null ? 72 : Math.max(72, map[3] + 14);
    }

    /** GUI pixels the chat goes up, so that it lies on no other words. */
    public static int lift() {
        Minecraft mc = Minecraft.getInstance();
        int low = low(mc), hearts = StoryClient.hearts(mc);
        if (((ActionLine) mc.gui).worldkeepers$left() <= 0) return Math.max(low, hearts);
        return low > 0 ? low + action * 10 + 6 : Math.max(hearts, 26 + action * 10);
    }

    /** The sheet of whoever speaks, or the name of a boss. */
    private static int low(Minecraft mc) {
        return Math.max(StoryClient.lift(mc), Math.max(0, Screenplay.rises() - 34));
    }

    private static int action = 1;
    private static float[] actionRect;
    private static long actionAt;

    /** Something that is told in the middle, by a title, a voice or the line above the hotbar, reaches into this. */
    public static boolean told(float[] r) {
        float k = Hud.scale();
        float[] title = Hud.naming() ? Hud.written : null, line = System.currentTimeMillis() - actionAt > 150 ? null : actionRect;
        if (title != null) title = new float[]{title[0] * k, title[1] * k, title[2] * k, title[3] * k};
        Minecraft mc = Minecraft.getInstance();
        float[] boss = Screenplay.stands(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
        for (float[] t : new float[][]{title, line, boss, StoryClient.sheet(mc)}) if (t != null && t[0] < r[2] && t[2] > r[0] && t[1] < r[3] && t[3] > r[1]) return true;
        return false;
    }

    /** In how many rows the line above the hotbar is written. */
    public static int rows(Component text) {
        Minecraft mc = Minecraft.getInstance();
        return mc.font.split(text, Math.min(320, mc.getWindow().getGuiScaledWidth() - 24)).size();
    }

    /** The line above the hotbar on a dark strip, in as many rows as it needs, above whoever speaks and beside what stands at the left edge. x 0 is the middle. */
    public static void action(GuiGraphics g, Font font, Component text, int color) {
        int low = low(Minecraft.getInstance()), width = Math.min(320, g.guiWidth() - 24), base = 6 - (low > 0 ? low - 25 : 0), middle = 0;
        var rows = font.split(text, width);
        float top = g.guiHeight() - 71 + base - rows.size() * 10, left = beside(top), right = until(top), half = rows.stream().mapToInt(font::width).max().orElse(0) / 2f + 6;
        if (left > g.guiWidth() / 2f - half || right < g.guiWidth() / 2f + half) {
            rows = font.split(text, Math.max(80, Math.min(width, (int) (right - left) - 16)));
            middle = (int) (left + right - g.guiWidth()) / 2;
        }
        action = rows.size();
        actionAt = System.currentTimeMillis();
        int wide = rows.stream().mapToInt(font::width).max().orElse(0), y = base - rows.size() * 10;
        actionRect = new float[]{g.guiWidth() / 2f + middle - wide / 2f - 4, g.guiHeight() - 71 + y, g.guiWidth() / 2f + middle + wide / 2f + 4, g.guiHeight() - 65 + y + rows.size() * 10};
        g.fill(middle - wide / 2 - 4, y - 3, middle + wide / 2 + 4, y + rows.size() * 10 + 1, (color >>> 24) * 170 / 255 << 24 | 0x0B0A0C);
        for (int i = 0; i < rows.size(); i++) g.drawString(font, rows.get(i), middle - font.width(rows.get(i)) / 2, y + i * 10, color);
    }

    /** A title waits as long as there is no room for it. */
    public static boolean crowded() {
        return Hud.crowded;
    }

    /** Where the chat begins at the top, in GUI pixels. 0 without one. */
    public static float chat;

    /** How far down our things at the left edge reach, or the name of a place, in GUI pixels. */
    public static float under() {
        return Math.max(Hud.naming() && Hud.written != null ? Hud.written[3] : 0, Hud.covered > 7 ? Hud.covered : 0) * Hud.scale();
    }

    /** Where our things at the right edge begin. The whole width when they end above y. */
    public static float until(float y) {
        float k = Hud.scale();
        return Hud.gauged != null && Hud.gauged[3] * k > y ? Hud.gauged[0] * k : Minecraft.getInstance().getWindow().getGuiScaledWidth();
    }

    /** How far they reach to the right. 0 when they end above y. */
    public static float beside(float y) {
        float k = Hud.scale();
        return Hud.covered > 7 && Hud.covered * k > y ? Hud.wide * k : 0;
    }

    /** What our compass covers at the top, in GUI pixels, or null. For mods that draw there too. */
    public static net.minecraft.client.renderer.Rect2i top() {
        return Hud.top;
    }

    public static void minimap(net.minecraft.client.gui.GuiGraphics g, double ps, double pc, double zoom, int w, int h, boolean circle) {
        Next.minimap(g, ps, pc, zoom, w, h, circle);
    }

    /** The person or creature the next step is about. It gets an outline. */
    public static boolean marked(net.minecraft.world.entity.Entity e) {
        return Next.marked(e);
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

    /** "What now?" without the key. */
    public static void next() {
        Next.show();
    }

    /** The quest the player follows, or null. */
    static JsonObject tracked() {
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

    /** Where one step lies, null while nobody knows. */
    static Target stepTarget(JsonObject quest, JsonObject step) {
        JsonArray at = Content.list(step, "at");
        if (at.size() < 3) return null;
        String pin = Content.str(step, "pin", ""), ns = pin.contains(":") ? pin.substring(0, pin.indexOf(':')) : Content.str(quest, "ns", "firstmark");
        if (ns.equals("links") || ns.equals("worldkeepers")) ns = "firstmark";
        return new Target(Content.str(step, "text", ""), ns, side(ns, at.get(0).getAsInt()), at.get(1).getAsInt(), at.get(2).getAsInt(), true);
    }

    /** The nearest open step in this world, else the first one anywhere. */
    static Target questTarget(JsonObject quest) {
        Minecraft mc = Minecraft.getInstance();
        Target best = null;
        for (JsonObject s : openSteps(quest)) {
            Target t = stepTarget(quest, s);
            if (t == null) continue;
            boolean here = t.ns.equals(here());
            if (best == null || here && (!best.ns.equals(t.ns) || mc.player != null && t.distance(mc) < best.distance(mc))) best = t;
        }
        return best;
    }

    /** Where the next step of the followed quest lies. */
    public static Target target() {
        JsonObject q = tracked();
        return q == null ? null : questTarget(q);
    }

    static boolean beaten(JsonObject site) {
        List<String> bosses = Content.strings(site, "bosses");
        return !bosses.isEmpty() && Content.strings(StoryClient.state, "bosses").containsAll(bosses);
    }
}
