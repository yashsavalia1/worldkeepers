package friends;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexSorting;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.ClientFx;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.story.StoryClient;
import dev.worldkeepers.client.ui.UiClient;
import dev.worldkeepers.client.ui.UiOptions;
import dev.worldkeepers.combat.Accessories;
import dev.worldkeepers.combat.Forge;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.mob.Show;
import dev.worldkeepers.pantry.Quick;
import dev.worldkeepers.ride.Kind;
import dev.worldkeepers.skills.Tree;
import dev.worldkeepers.trades.Fishing;
import dev.worldkeepers.trades.TradesNet;
import friends.mixin.SizeMixin;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector2ic;
import org.joml.Vector3f;

import java.io.File;
import java.io.InputStreamReader;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;

/**
 * Is everything we write readable? Draws every screen and every note of ours with the longest words of all worlds and looks at where each word went:
 * wider than its paper, over other words, off the window, cut short, or too small. A screen that nobody drives here is a fault as well.
 */
public final class Texts {
    /** Capital letters below this height in real pixels count as too small. 7 is the game's own type at its smallest setting, one pixel for each dot of the letter; below that dots are lost. */
    private static final float SMALL = 6.95f;
    private static final String OURS = "dev.worldkeepers.client.", US = "Maximiliane_Oak";

    /** Something drawn, in the pixels of the interface. rim: the part of a paper at its border on which nothing may be written. */
    private record Ink(boolean paper, boolean solid, String what, float x0, float y0, float x1, float y1, float[] clip, String at, float high, float rim) {
        boolean has(float x, float y) {
            return x >= x0 && x <= x1 && y >= y0 && y <= y1;
        }
    }

    private static final class Fault {
        /** Each size with the first page on which it was seen. */
        final Map<String, String> sizes = new TreeMap<>();
        final Set<String> pages = new HashSet<>();
        String kind, at, screen, text = "", page = "", size = "";
        float by;
        int times;
    }

    public static boolean on, dry, inLetters;
    public static String here;
    private static String force;
    private static final List<Ink> INKS = new ArrayList<>();
    private static final Deque<float[]> CLIPS = new ArrayDeque<>();
    private static final Map<String, Fault> FAULTS = new TreeMap<>();
    /** How much is written on each page, to find the fullest. */
    private static final Map<String, Integer> FULL = new HashMap<>();
    private static final Set<String> DRIVEN = new HashSet<>();
    /** How often a page of this name was drawn in this round. */
    private static final Map<String, Integer> ROUND = new HashMap<>();
    /** Names of fish, which stand alone with dots behind them while something nibbles. */
    private static final Set<String> WHOLE = new HashSet<>();
    /** Every line of ours that wrote something. */
    private static final Set<String> SITES = new TreeSet<>();
    private static Set<String> only;
    private static String size = "", screen = "", page = "", dotted;
    private static int pages, words, shown;
    private static NativeImage sheet;
    private static String sheets;

    private Texts() {}

    // ---------------------------------------------------------------- what the mixins tell

    private static String site() {
        String at = StackWalker.getInstance().walk(s -> s.filter(f -> f.getClassName().startsWith(OURS) && !f.getClassName().startsWith(OURS + "Paper") && !f.getMethodName().contains("$friends$"))
                .findFirst().map(f -> f.getClassName().substring(f.getClassName().lastIndexOf('.') + 1) + "." + f.getMethodName() + ":" + f.getLineNumber()).orElse(null));
        return at == null ? force : at;
    }

    private static float[] box(GuiGraphics g, float x0, float y0, float x1, float y1) {
        Matrix4f m = g.pose().last().pose();
        float[] b = {1e9f, 1e9f, -1e9f, -1e9f, (float) Math.hypot(m.m10(), m.m11())};
        for (float[] p : new float[][]{{x0, y0}, {x1, y0}, {x0, y1}, {x1, y1}}) {
            Vector3f v = m.transformPosition(new Vector3f(p[0], p[1], 0));
            b[0] = Math.min(b[0], v.x);
            b[1] = Math.min(b[1], v.y);
            b[2] = Math.max(b[2], v.x);
            b[3] = Math.max(b[3], v.y);
        }
        return b;
    }

    public static void text(GuiGraphics g, String text, int x, int y, int width, int color) {
        if (!inLetters) word(g, text, x, y, x + width - 1, y + 8, 7, color);
    }

    public static void letters(GuiGraphics g, String text, float x, float y, float width, float height, int color) {
        word(g, text, x, y, x + width - height * .25f, y + height, height * .75f, color);
        inLetters = !dry;
    }

    private static void word(GuiGraphics g, String text, float x0, float y0, float x1, float y1, float high, int color) {
        int alpha = color >>> 24;
        if (text.isBlank() || alpha > 3 && alpha < 40) return;
        float[] b = box(g, x0, y0, x1, y1), c = CLIPS.peek();
        // Scrolled out of its list.
        if (c != null && (Math.min(b[3], c[3]) - Math.max(b[1], c[1]) < 3 || b[2] <= c[0] || b[0] >= c[2])) return;
        String at = site();
        if (at == null) return;
        words++;
        SITES.add(at);
        INKS.add(new Ink(false, false, text, b[0], b[1], b[2], b[3], c, at, high * b[4], 0));
    }

    public static void paper(GuiGraphics g, String what, float x0, float y0, float x1, float y1, boolean solid) {
        float[] b = box(g, Math.min(x0, x1), Math.min(y0, y1), Math.max(x0, x1), Math.max(y0, y1));
        float[] c = CLIPS.peek();
        if (c != null) for (int i = 0; i < 4; i++) b[i] = i < 2 ? Math.max(b[i], c[i]) : Math.min(b[i], c[i]);
        if (b[3] - b[1] < 8 || b[2] <= b[0]) return;
        // A band of many strips side by side is one paper.
        Ink last = INKS.isEmpty() ? null : INKS.getLast();
        if (last != null && what.matches("fill|veil") && last.what.matches("fill|veil") && Math.abs(last.y0 - b[1]) < 1.1f && Math.abs(last.y1 - b[3]) < 1.1f && Math.abs(last.x1 - b[0]) < 1.6f) {
            INKS.removeLast();
            b[0] = last.x0;
            solid &= last.solid;
            if (last.what.equals("fill")) what = "fill";
        }
        float in = (what.equals("panel") || what.equals("alert") ? 6 : what.equals("slip") || what.equals("tip") ? 5 : what.matches("fill|veil|sheet") ? 0 : 2) * b[4];
        INKS.add(new Ink(true, solid && !what.equals("frame"), what, b[0], b[1], b[2], b[3], c, "", 0, in));
    }

    public static void clip(int x0, int y0, int x1, int y1) {
        float[] c = {x0, y0, x1, y1}, o = CLIPS.peek();
        CLIPS.push(o == null ? c : new float[]{Math.max(c[0], o[0]), Math.max(c[1], o[1]), Math.min(c[2], o[2]), Math.min(c[3], o[3])});
    }

    public static void unclip() {
        CLIPS.poll();
    }

    /** Paper.cut put dots. */
    public static void cut(String text, String left) {
        String at = site();
        if (at != null) fault("cut", at, text, Minecraft.getInstance().font.width(text) - Minecraft.getInstance().font.width(left));
    }

    /** Cut without even a dot, by one of our own lines. */
    public static void shortened(String text, String left) {
        String caller = StackWalker.getInstance().walk(s -> s.filter(f -> !f.getClassName().startsWith("friends.")).skip(1).map(StackWalker.StackFrame::getClassName).filter(n -> !n.startsWith("net.minecraft.")).findFirst().orElse(""));
        if (caller.startsWith(OURS) && !caller.startsWith(OURS + "Paper")) cut(text, left);
    }

    // ---------------------------------------------------------------- the judge

    private static void fault(String kind, String at, String text, float by) {
        // The parts over the game are drawn together: one of them has its fault once, not in the round of every other.
        Fault f = FAULTS.computeIfAbsent(kind + "|" + (screen.startsWith("HUD") ? "HUD" : screen) + "|" + at, k -> new Fault());
        if (f.screen == null) f.screen = screen;
        f.kind = kind;
        f.at = at;
        f.times++;
        f.sizes.putIfAbsent(size, screen + " / " + page);
        if (f.pages.size() < 400) f.pages.add(page);
        if (by <= f.by && f.times > 1) return;
        f.by = by;
        f.text = text;
        f.page = page;
        f.size = size;
    }

    private static float over(float a0, float a1, float b0, float b1) {
        return Math.min(a1, b1) - Math.max(a0, b0);
    }

    private static void judge() {
        Window win = Minecraft.getInstance().getWindow();
        float w = win.getGuiScaledWidth(), h = win.getGuiScaledHeight(), gui = (float) win.getGuiScale();
        for (int i = 0; i < INKS.size(); i++) {
            Ink t = INKS.get(i);
            if (t.paper) continue;
            if (t.high * gui < SMALL) fault("small", t.at, t.what + "  (" + Math.round(t.high * gui * 10) / 10f + " px high)", SMALL - t.high * gui);
            // Names on the map come in when the map is moved, and the credits roll.
            boolean moves = t.at.startsWith("MapScreen.label"), rolls = t.at.startsWith("CreditsScreen.label");
            float off = moves ? 0 : Math.max(Math.max(-t.x0, t.x1 - w), t.clip == null && !rolls ? Math.max(-t.y0, t.y1 - h - .5f) : 0);
            if (off > .5f) fault("off the window", t.at, t.what, off);
            else if (t.clip != null && !moves && Math.max(t.clip[0] - t.x0, t.x1 - t.clip[2]) > 1) fault("behind the edge of the list", t.at, t.what, Math.max(t.clip[0] - t.x0, t.x1 - t.clip[2]));
            else if (!moves) {
                float y = (t.y0 + t.y1) / 2, out = 0;
                // What is written round a middle may begin beside its paper.
                for (float x : new float[]{(t.x0 + t.x1) / 2, t.x0 + 1}) {
                    Ink p = under(i, x, y);
                    if (p == null) continue;
                    float side = Math.max(p.x0 - t.x0, t.x1 - p.x1) + p.rim, tall = t.clip == null && !rolls ? Math.max(p.y0 - t.y0, t.y1 - p.y1) + p.rim : 0;
                    if (out <= 1) out = Math.max(side, tall);
                }
                if (out > 1) fault("wider than its paper", t.at, t.what, out);
            }
            for (int j = i + 1; screen.equals("HUD layers") && j < INKS.size(); j++) {
                Ink p = INKS.get(j);
                if (p.paper && p.solid && over(t.x0, t.x1, p.x0, p.x1) > 1.5f && over(t.y0, t.y1, p.y0 + p.rim, p.y1 - p.rim) > 1.5f) fault("under a sheet", t.at, t.what + "  UNDER  " + p.what + "  (" + p.at + ")", over(t.y0, t.y1, p.y0, p.y1));
            }
            String s = t.what.stripTrailing();
            if (s.endsWith("...") && s.length() > 6 && !s.endsWith(" ...") && !dotted.contains(s.substring(Math.max(0, s.length() - 9))) && !WHOLE.contains(s.substring(0, s.length() - 3))) fault("cut", t.at, s, 0);
            for (int j = i + 1; j < INKS.size(); j++) {
                Ink o = INKS.get(j);
                if (o.paper) continue;
                float ox = over(t.x0, t.x1, o.x0, o.x1), oy = over(t.y0, t.y1, o.y0, o.y1);
                if (ox < 1.5f || oy < 1.5f || t.what.equals(o.what) && Math.abs(t.x0 - o.x0) < 3 && Math.abs(t.y0 - o.y0) < 3) continue;
                float[] both = {Math.max(t.x0, o.x0), Math.max(t.y0, o.y0), Math.min(t.x1, o.x1), Math.min(t.y1, o.y1)};
                for (float[] c : new float[][]{t.clip, o.clip}) for (int k = 0; c != null && k < 4; k++) both[k] = k < 2 ? Math.max(both[k], c[k]) : Math.min(both[k], c[k]);
                if (both[2] - both[0] < 1.5f || both[3] - both[1] < 1.5f) continue;
                if (!covered(i, both)) fault("over other words", o.at, o.what + "  OVER  " + t.what + "  (" + t.at + ")", Math.min(ox, oy));
            }
        }
    }

    /** The paper a word lies on: the last one that was put there before it. The filled part of a bar is no paper of its own. */
    private static Ink under(int i, float x, float y) {
        for (int k = i - 1; k >= 0; k--) {
            Ink p = INKS.get(k);
            if (!p.paper || p.what.equals("veil") || p.x1 - p.x0 < 16 || !p.has(x, y)) continue;
            boolean part = false;
            for (int m = k - 1; m >= 0 && p.what.equals("fill") && !part; m--) {
                Ink q = INKS.get(m);
                part = q.paper && Math.abs(q.y0 - p.y0) < 1.1f && Math.abs(q.y1 - p.y1) < 1.1f && q.x0 <= p.x0 + .1f && q.x1 > p.x1 + 1;
            }
            if (!part) return p;
        }
        return null;
    }

    /** Something solid was laid between the two, or later over both. */
    private static boolean covered(int from, float[] b) {
        for (int k = from + 1; k < INKS.size(); k++) {
            Ink p = INKS.get(k);
            if (p.paper && p.solid && p.x0 <= b[0] + 1.5f && p.y0 <= b[1] + 1.5f && p.x1 >= b[2] - 1.5f && p.y1 >= b[3] - 1.5f) return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- one page

    private interface Draw {
        void on(GuiGraphics g) throws Exception;
    }

    private static void page(String name, Draw draw) {
        int again = ROUND.merge(screen + " / " + name, 1, Integer::sum);
        page = again == 1 ? name : name + " (" + again + ")";
        String key = screen + " / " + page;
        if (only != null && !only.contains(key)) return;
        Minecraft mc = Minecraft.getInstance();
        GuiGraphics g = new GuiGraphics(mc, mc.renderBuffers().bufferSource());
        INKS.clear();
        CLIPS.clear();
        inLetters = false;
        if (only != null) stage(mc);
        on = true;
        try {
            draw.on(g);
        } catch (Throwable t) {
            Throwable c = t instanceof InvocationTargetException || t instanceof IllegalStateException && t.getCause() != null ? t.getCause() : t;
            StackTraceElement at = Arrays.stream(c.getStackTrace()).filter(e -> e.getClassName().startsWith("dev.worldkeepers") || e.getClassName().equals("friends.Texts")).findFirst().orElse(null);
            fault("BROKEN", at == null ? "?" : at.getClassName().replaceFirst(".*\\.", "") + "." + at.getMethodName() + ":" + at.getLineNumber(), String.valueOf(c), 0);
        }
        on = false;
        pages++;
        if (only != null) {
            g.flush();
            picture(mc, key);
            return;
        }
        judge();
        FULL.merge(key, INKS.stream().filter(i -> !i.paper).mapToInt(i -> i.what.length()).sum(), Math::max);
    }

    /** As the game does it before it draws its interface. */
    private static void stage(Minecraft mc) {
        Window w = mc.getWindow();
        mc.getMainRenderTarget().bindWrite(true);
        RenderSystem.clearColor(.42f, .55f, .62f, 1);
        RenderSystem.clear(16640, Minecraft.ON_OSX);
        RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0, (float) (w.getWidth() / w.getGuiScale()), (float) (w.getHeight() / w.getGuiScale()), 0, 1000, 21000), VertexSorting.ORTHOGRAPHIC_Z);
        var s = RenderSystem.getModelViewStack();
        s.pushMatrix();
        s.identity().translation(0, 0, -11000);
        RenderSystem.applyModelViewMatrix();
        Lighting.setupFor3DItems();
    }

    private static void picture(Minecraft mc, String key) {
        RenderSystem.getModelViewStack().popMatrix();
        RenderSystem.applyModelViewMatrix();
        try (NativeImage i = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            int w = i.getWidth(), h = i.getHeight(), n = shown++ % 6;
            if (sheet == null) sheet = new NativeImage(w * 2, h * 3, true);
            i.copyRect(sheet, 0, 0, n % 2 * w, n / 2 * h, w, h, false, false);
            Worldkeepers.LOG.info("texts sheet {}{} place {}: {}", sheets, (shown + 5) / 6, n + 1, key);
            only.remove(key);
            if (n == 5 || only.isEmpty()) keep();
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void keep() throws java.io.IOException {
        if (sheet == null) return;
        sheet.writeToFile(new File(System.getProperty("harness.out"), "texts_" + sheets + (shown + 5) / 6 + ".png"));
        sheet.close();
        sheet = null;
    }

    // ---------------------------------------------------------------- tools

    private static Class<?> ours(String name) {
        try {
            return Class.forName(OURS + name);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Object make(String name, Object... args) throws Exception {
        for (Constructor<?> c : ours(name).getDeclaredConstructors()) {
            Class<?>[] p = c.getParameterTypes();
            boolean fits = p.length == args.length;
            for (int i = 0; fits && i < p.length; i++) fits = args[i] == null ? !p[i].isPrimitive() : p[i].isPrimitive() || p[i].isInstance(args[i]);
            if (!fits) continue;
            c.setAccessible(true);
            return c.newInstance(args);
        }
        throw new IllegalArgumentException("no constructor of " + name);
    }

    private static Object get(Object of, String name) {
        return Verbs.field(of, name);
    }

    private static void set(Object of, String name, Object value) {
        for (Class<?> c = of instanceof Class<?> k ? k : of.getClass(); c != null; c = c.getSuperclass()) for (Field f : c.getDeclaredFields()) {
            if (!f.getName().equals(name)) continue;
            try {
                f.setAccessible(true);
                f.set(of instanceof Class<?> ? null : of, value);
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
            return;
        }
        throw new IllegalArgumentException(of + " has no " + name);
    }

    /** A method of an object, private or not. */
    private static Object call(Object of, String method, Object... args) throws Exception {
        for (Class<?> c = of.getClass(); c != null; c = c.getSuperclass()) for (var m : c.getDeclaredMethods()) if (m.getName().equals(method) && m.getParameterCount() == args.length) {
            m.setAccessible(true);
            return m.invoke(of, args);
        }
        throw new IllegalArgumentException(of + " has no " + method);
    }

    private static <T extends Screen> T open(Object s) {
        Minecraft mc = Minecraft.getInstance();
        @SuppressWarnings("unchecked") T t = (T) s;
        String n = s.getClass().getName();
        DRIVEN.add(n);
        screen = n.substring(n.lastIndexOf('.') + 1);
        mc.screen = t;
        t.init(mc, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
        return t;
    }

    private static void show(String name, Screen s, double mx, double my) {
        page(name, g -> s.renderWithTooltip(g, (int) mx, (int) my, 0));
    }

    private static void show(String name, Screen s) {
        show(name, s, -999, -999);
    }

    private static JsonObject json(String s) {
        return JsonParser.parseString(s).getAsJsonObject();
    }

    private static JsonArray array(List<String> all) {
        JsonArray a = new JsonArray();
        all.forEach(a::add);
        return a;
    }

    private static List<String> longest(List<String> all, int n) {
        return all.stream().distinct().sorted(Comparator.comparingInt(s -> -s.length())).limit(n).toList();
    }

    private static List<JsonObject> all(String section) {
        return List.copyOf(Content.all(section).values());
    }

    private static String id(JsonObject o) {
        return Content.str(o, "id", "");
    }

    private static List<Item> items() {
        return BuiltInRegistries.ITEM.stream().filter(i -> {
            String ns = BuiltInRegistries.ITEM.getKey(i).getNamespace();
            return ns.equals("worldkeepers") || Content.namespaces().contains(ns);
        }).toList();
    }

    /** Goes down a list that is longer than its frame. */
    private static void scroll(String name, Screen s, Paper.Scroll list) {
        for (int at = 0, n = 0; n < 30; n++, at += Math.max(20, list.h - 14)) {
            set(list, "want", (double) at);
            set(list, "at", (double) at);
            show(name + (n == 0 ? "" : " down " + n), s);
            if (at + list.h >= list.content) return;
        }
    }

    // ---------------------------------------------------------------- somebody who has seen everything

    private static CompoundTag everything(int variant) {
        CompoundTag k = new CompoundTag(), worlds = new CompoundTag(), found = new CompoundTag(), seen = new CompoundTag(), kills = new CompoundTag(), own = new CompoundTag(), bosses = new CompoundTag(), times = new CompoundTag(),
                feats = new CompoundTag(), records = new CompoundTag(), flags = new CompoundTag(), log = new CompoundTag(), trades = new CompoundTag(), book = new CompoundTag(), ride = new CompoundTag(), mounts = new CompoundTag(), points = new CompoundTag(), encores = new CompoundTag();
        Content.namespaces().forEach(ns -> worlds.putBoolean(ns, true));
        Content.all("sites").keySet().forEach(id -> found.putBoolean(id, variant == 0));
        for (String id : Content.all("mobs").keySet()) {
            seen.putBoolean(id, true);
            kills.putInt(id, 1288);
            if (!Content.str(Content.get("mobs", id), "kind", "").contains("boss")) continue;
            bosses.putInt(id, 88);
            encores.putInt(id, 38);
            times.putInt(id, 71880);
        }
        for (Item i : items()) own.putBoolean(BuiltInRegistries.ITEM.getKey(i).toString(), true);
        int n = 0;
        for (JsonObject f : all("feats")) feats.putInt(id(f), n++ % 3 == variant ? Content.integer(f, "count", 1) : (int) Math.ceil(Content.integer(f, "count", 1) * .88));
        Content.all("records").keySet().forEach(id -> records.putDouble(id, 3588.8));
        Tree.ABILITIES.keySet().forEach(a -> flags.putBoolean("ability_" + a, true));
        Content.all("families").keySet().forEach(f -> flags.putBoolean("recipe:" + f, true));
        for (String t : List.of("smith", "cook", "finder")) {
            trades.putInt(t, variant == 0 ? 5 : 3);
            if (variant == 1) flags.putBoolean("trades:" + t + "_ready", true);
        }
        Fishing.fish().values().forEach(l -> l.forEach(f -> {
            CompoundTag c = new CompoundTag();
            c.putDouble("best", f.hi());
            c.putInt("n", 88);
            if (variant == 0 || !f.big()) book.put(f.id(), c);
        }));
        trades.put("book", book);
        for (Kind m : Kind.values()) mounts.putBoolean(m.id, true);
        ride.put("mounts", mounts);
        ride.putInt("glider", 2);
        ride.putInt("hook", 1);
        Tree.SOURCES.forEach(points::putInt);
        log.put("kills", kills);
        log.put("own", own);
        k.put("ui_worlds", worlds);
        k.put("ui_found", found);
        k.put("ui_seen", seen);
        k.put("log", log);
        k.put("bosses", bosses);
        k.put("encores", encores);
        k.put("times", times);
        k.put("feats", feats);
        k.put("records", records);
        k.put("flags", flags);
        k.put("trades", trades);
        k.put("ride", ride);
        k.put("points", points);
        k.putString("title", all("feats").stream().filter(f -> !Content.str(f, "title", "").isEmpty()).max(Comparator.comparingInt(f -> Content.str(f, "title", "").length())).map(Texts::id).orElse(""));
        k.putInt("level", 38);
        k.putString("ability", Tree.ABILITIES.keySet().iterator().next());
        return k;
    }

    private static JsonObject wheres;

    private static JsonObject step(JsonObject quest, JsonObject s, boolean open) {
        String goal = Content.str(s, "goal", ""), id = id(s), ns = id(quest).substring(0, id(quest).indexOf(':'));
        JsonObject o = new JsonObject(), where = Content.obj(wheres, id(quest) + " " + id);
        var count = java.util.regex.Pattern.compile("\\*(\\d+)").matcher(goal);
        int need = count.find() ? Integer.parseInt(count.group(1)) : 1;
        o.addProperty("id", id);
        o.addProperty("goal", goal.replaceFirst(":.*", ""));
        o.addProperty("text", Content.str(s, "text", "") + (goal.startsWith("have:") || goal.startsWith("bring:") ? " (a backpack does not count)" : ""));
        o.addProperty("need", need);
        o.addProperty("have", open ? Math.max(0, need - 1) : need);
        o.addProperty("open", open);
        o.addProperty("done", !open);
        String how = Content.str(where, "how", ""), pin = Content.str(s, "pin", "");
        if (!how.isEmpty()) o.addProperty("how", how);
        if (pin.isEmpty()) pin = goal.startsWith("talk:") || goal.startsWith("boss:") ? goal.substring(5) : goal.contains(">") ? goal.substring(goal.indexOf('>') + 1) : Content.str(where, "at", ns + ":nobody");
        o.addProperty("pin", pin);
        JsonArray at = new JsonArray();
        for (int v : new int[]{-1888 - id.hashCode() % 800, 128, 2888 + id.hashCode() % 700}) at.add(v);
        o.add("at", at);
        return o;
    }

    /** The steps from one to the other. */
    private static JsonObject quest(JsonObject q, boolean open, int from, int to) {
        JsonObject o = new JsonObject();
        String id = id(q);
        o.addProperty("id", id);
        o.addProperty("name", Content.str(q, "name", ""));
        o.addProperty("cat", Content.str(q, "cat", "world"));
        o.addProperty("ns", id.substring(0, id.indexOf(':')));
        o.addProperty("why", Content.str(q, "why", ""));
        o.addProperty("giver", Content.str(q, "giver", ""));
        o.addProperty("state", open ? "active" : "done");
        JsonArray steps = new JsonArray();
        List<JsonObject> all = Content.objects(q, "steps");
        for (int i = from; i < Math.min(to, all.size()); i++) steps.add(step(q, all.get(i), open));
        o.add("steps", steps);
        return o;
    }

    private static void story(JsonObject... quests) {
        JsonObject o = new JsonObject();
        JsonArray q = new JsonArray(), c = new JsonArray();
        for (JsonObject x : quests) q.add(x);
        o.add("quests", q);
        o.addProperty("tracked", quests.length == 0 ? "" : id(quests[0]));
        for (JsonObject x : all("collects")) {
            JsonObject y = new JsonObject();
            int n = Content.list(x, "texts").size();
            y.addProperty("id", id(x));
            y.addProperty("name", Content.str(x, "name", ""));
            y.addProperty("have", Math.max(1, n));
            y.addProperty("need", Math.max(24, n));
            y.add("texts", Content.list(x, "texts"));
            c.add(y);
        }
        o.add("collects", c);
        o.add("met", array(all("npcs").stream().map(Texts::id).toList()));
        o.add("bosses", array(all("mobs").stream().filter(m -> Content.str(m, "kind", "").contains("boss")).map(Texts::id).toList()));
        StoryClient.state = o;
    }

    private static void maps() {
        JsonObject maps = new JsonObject(), map = new JsonObject();
        for (String ns : Content.namespaces()) {
            JsonArray sites = new JsonArray();
            int n = 0;
            for (JsonObject s : Content.objects(Content.file(ns), "sites")) {
                double a = Math.toRadians(Content.num(s, "bearing", 0)), far = Content.num(s, "dist", 0);
                JsonObject o = new JsonObject();
                for (String key : List.of("id", "name", "icon", "hint")) o.addProperty(key, Content.str(s, key, ""));
                o.addProperty("found", n++ % 4 != 3);
                o.addProperty("safe", true);
                o.addProperty("x", (int) (Math.sin(a) * far));
                o.addProperty("y", 64);
                o.addProperty("z", (int) (-Math.cos(a) * far));
                o.add("bosses", array(n % 2 == 0 ? List.of("x:nobody") : List.of()));
                sites.add(o);
            }
            if (sites.isEmpty()) continue;
            JsonObject m = new JsonObject();
            m.addProperty("name", Content.str(Content.world(ns), "name", ns));
            m.addProperty("x", 0);
            m.addProperty("z", 0);
            m.add("sites", sites);
            maps.add(ns, m);
        }
        map.addProperty("save", "texts");
        map.add("maps", maps);
        UiClient.map = map;
        UiClient.others = JsonParser.parseString("[{id:'" + UUID.nameUUIDFromBytes(new byte[]{1}) + "',name:'" + US + "',ns:'firstmark',x:60,z:-90}]").getAsJsonArray();
    }

    // ---------------------------------------------------------------- the screens

    private static void screens() throws Exception {
        Minecraft mc = Minecraft.getInstance();
        CompoundTag was = Keeper.local;
        for (Tree.Clazz c : Tree.CLASSES.values()) {
            Keeper.local = everything(0);
            Screen s = open(make("skills.ClassScreen"));
            show("nothing picked", s);
            set(s, "picked", c);
            call(s, "label");
            show(c.name(), s);
            Keeper.local.putString("class", c.id());
            CompoundTag bar = new CompoundTag(), tree = new CompoundTag();
            List<Tree.Node> nodes = List.copyOf(c.all());
            for (int i = 0; i < 4; i++) bar.putString("" + i, c.branches().get(i % 3).techs().get(i).id());
            nodes.stream().limit(9).forEach(n -> tree.putBoolean(n.id(), true));
            Keeper.local.put("bar", bar);
            Keeper.local.put("tree", tree);
            Screen plan = open(make("skills.SkillScreen"));
            show(c.name(), plan);
            for (int[] at : List.copyOf(((Map<String, int[]>) get(plan, "spots")).values())) show(c.name() + " note", plan, at[0], at[1]);
            for (Tree.Mix m : c.mixes()) {
                int[] at = (int[]) call(plan, "mix", c, m);
                show(c.name() + " bonus of two", plan, at[0], at[1]);
            }
            for (int i = 0; i < Tree.ABILITIES.size(); i++) show("ability", plan, 12 + i * 18, plan.height - 14);
        }
        Keeper.local = everything(0);
        show("no class", open(make("skills.SkillScreen")));
        Keeper.local.put("extra", list(longest(Tree.ABILITIES.values().stream().map(Tree.Ability::name).toList(), 2)));
        Screen wheel = open(make("skills.WheelScreen"));
        show("nothing", wheel);
        for (int i = 0; i < 24; i++) show("pointed at", wheel, wheel.width / 2. + Math.sin(i * Math.PI / 12) * 60, wheel.height / 2. - Math.cos(i * Math.PI / 12) * 60);
        Keeper.local = new CompoundTag();
        show("empty", open(make("skills.WheelScreen")));
        Keeper.local = everything(0);

        for (Kind k : Kind.values()) for (int own = 0; own < 2; own++) for (int glider = 0; glider < 4; glider++) {
            Keeper.local = everything(0);
            CompoundTag ride = Keeper.local.getCompound("ride");
            ride.putInt("glider", glider);
            ride.putInt("hook", own);
            if (own == 0) ride.put("mounts", new CompoundTag());
            Screen s = open(make("ride.StableScreen"));
            set(s, "shown", k);
            show(k.title + (own == 0 ? " missing" : "") + " glider " + glider, s);
        }
        Keeper.local = everything(0);

        for (JsonObject i : all("items")) {
            String lore = Content.str(i, "lore", "");
            if (!Content.str(i, "kind", "").equals("letter") && lore.length() < 90) continue;
            show(id(i), open(make("block.BlockClient$Sheet", make0("dev.worldkeepers.block.Note", new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id(i)))).getHoverName().getString(), lore))));
        }

        Screen options = open(new UiOptions(null));
        show("settings", options);
        for (int i = 0; i < 4; i++) for (Screen parent : new Screen[]{null, options}) {
            Screen s = open(make("ui.DifficultyScreen", parent));
            set(s, "chosen", i);
            show("sheet " + i + (parent == null ? " first time" : ""), s);
        }
        fair();
        maps(mc);
        dress(mc, true);
        journal();
        dress(mc, false);
        for (String t : List.of("People", "Creatures", "Bosses", "Endings")) {
            Class<?> c = ours("title.Gallery");
            Object seen = get(c, "seen");
            set(seen, "people", new TreeSet<>(Content.all("npcs").keySet()));
            set(seen, "creatures", new TreeSet<>(all("mobs").stream().filter(m -> !Content.str(m, "kind", "").contains("boss")).map(Texts::id).toList()));
            set(seen, "bosses", new TreeSet<>(all("mobs").stream().filter(m -> Content.str(m, "kind", "").contains("boss")).map(Texts::id).toList()));
            set(seen, "endings", new TreeSet<>(List.of("inherit", "release", "destroy", "complete")));
            Screen s = open(make("title.Gallery", null, t));
            if (t.equals("Endings")) for (int i = 0; i < 4; i++) show(t, s, 40 + i % 2 * s.width / 2., 60 + i / 2 * s.height / 2.);
            else scroll(t, s, (Paper.Scroll) get(s, "scroll"));
        }
        for (String end : List.of("inherit", "release", "destroy", "complete")) for (String kind : List.of("keep", "free", "share")) {
            Content.namespaces().forEach(ns -> Facts.client.put(ns + ":resolution", kind));
            Screen s = open(make("title.CreditsScreen", json("{id:'" + end + "',name:'" + US + "',days:1412,distance:88812400,meals:18096,deaths:2212,kills:88733}"), null));
            for (float at = s.height * .7f; at < (int) get(s, "total") + s.height; at += s.height * .6f) {
                set(s, "at", at);
                set(s, "before", at);
                show(end + " " + kind, s);
            }
            set(s, "quiet", 80);
            show(end + " last line", s);
        }
        String longQuest = longest(all("quests").stream().map(q -> Content.str(q, "name", "")).toList(), 1).getFirst();
        for (String end : List.of("", "complete")) show("a long world", open(make("title.WkTitle", make0(OURS + "title.TitleClient$Summary", "New World (12)", "A World With A Rather Long Name", 4, Map.of(), end, 88_888_888L, longQuest))));
        work(mc);
        belt(mc);
        talks();
        Keeper.local = was;
    }

    private static Object make0(String name, Object... args) throws Exception {
        for (Constructor<?> c : Class.forName(name).getDeclaredConstructors()) if (c.getParameterCount() == args.length) {
            c.setAccessible(true);
            return c.newInstance(args);
        }
        throw new IllegalArgumentException("no constructor of " + name);
    }

    private static ListTag list(List<String> all) {
        ListTag l = new ListTag();
        all.forEach(s -> l.add(StringTag.valueOf(s)));
        return l;
    }

    private static void fair() throws Exception {
        for (int game = 0; game < 4; game++) for (int state = 0; state < 3; state++) {
            Screen s = open(make("events.FairScreen", game, 7L));
            set(s, "sent", true);
            if (state > 0) set(s, "endsAt", 1L);
            set(s, "won", state == 1);
            show("game " + game + (state == 0 ? "" : state == 1 ? " won" : " lost"), s, s.width / 2., s.height / 2.);
        }
    }

    private static void maps(Minecraft mc) throws Exception {
        Class<?> c = ours("ui.MapScreen");
        for (JsonElement ns : array(Content.namespaces().stream().filter(Content.obj(UiClient.map, "maps")::has).toList())) for (double zoom : new double[]{.25, .5, 1, 2}) {
            here = ns.getAsString();
            set(c, "zoom", zoom);
            Screen s = open(make("ui.MapScreen"));
            set(s, "cx", 0.);
            set(s, "cz", 0.);
            show(here + " x" + zoom, s);
            if (zoom == .5) for (Object m : List.copyOf((List<?>) get(s, "marks"))) show(here + " note", s, (float) get(m, "x"), (float) get(m, "y"));
            if (zoom == .5) scroll(here + " places", s, (Paper.Scroll) get(s, "list"));
        }
        set(c, "zoom", .5);
        here = null;
    }

    /** The accessories with the longest names, or none. */
    private static void dress(Minecraft mc, boolean on) {
        List<ItemStack> all = items().stream().map(ItemStack::new).sorted(Comparator.comparingInt(s -> -s.getHoverName().getString().length())).toList();
        String[] places = Accessories.PLACES;
        for (int i = 0; i < places.length; i++) {
            String place = places[i];
            if (Verbs.run(Accessories.class, "place", mc.player, i) instanceof Container c)
                c.setItem(0, on ? all.stream().filter(s -> s.getItem() instanceof Accessories.Worn && get(s.getItem(), "slot").equals(place)).findFirst().orElse(ItemStack.EMPTY).copy() : ItemStack.EMPTY);
        }
    }

    private static void journal() throws Exception {
        Class<?> c = ours("ui.JournalScreen");
        JsonObject boards = new JsonObject();
        Content.all("records").keySet().forEach(id -> boards.add(id, JsonParser.parseString("[{name:'" + US + "',value:3588.2},{name:'Robin',value:3588.4},{name:'Mika',value:3589}]")));
        set(ours("ui.UiClient"), "boards", boards);
        Map<String, String> facts = new HashMap<>(Facts.client);
        for (int variant = 0; variant < 2; variant++) {
            Keeper.local = everything(variant);
            boolean open = variant == 0;
            story(all("quests").stream().map(q -> quest(q, open, 0, 99)).toArray(JsonObject[]::new));
            for (JsonObject v : all("votes")) Facts.client.put(Content.str(v, "fact", ""), open ? "keep" : Content.obj(v, "share").size() > 0 ? "share" : "free");
            for (String tab : List.of("QUESTS", "PEOPLE", "CHOICES", "FINDS", "CREATURES", "GEAR", "TRADES", "FEATS", "RECORDS", "WORLDS")) {
                if (variant == 1 && List.of("PEOPLE", "FINDS", "GEAR", "RECORDS").contains(tab)) continue;
                Screen s = open(Verbs.run(c, "at", tab, ""));
                Paper.Scroll left = (Paper.Scroll) get(s, "left"), right = (Paper.Scroll) get(s, "right");
                scroll(tab + " list", s, left);
                left.reset();
                for (Object row : List.copyOf((List<?>) get(s, "rows"))) {
                    String id = (String) get(row, "id");
                    set(s, "chosen", id);
                    scroll(tab + " " + id, s, right);
                    right.reset();
                }
            }
        }
        for (String tab : List.of("QUESTS", "PEOPLE", "CHOICES", "FINDS", "CREATURES", "GEAR", "TRADES", "FEATS", "RECORDS", "WORLDS")) {
            Keeper.local = new CompoundTag();
            StoryClient.state = new JsonObject();
            Facts.client.clear();
            show(tab + " empty", open(Verbs.run(c, "at", tab, "")));
        }
        Facts.client.clear();
        Facts.client.putAll(facts);
        Keeper.local = everything(0);
        story();
    }

    /** Forge and anvil, with a bag full of the things that have the longest names. */
    private static void work(Minecraft mc) throws Exception {
        List<ItemStack> bag = new ArrayList<>(), was = new ArrayList<>();
        var inv = mc.player.getInventory();
        for (int i = 0; i < 36; i++) was.add(inv.getItem(i).copy());
        List<Item> gear = items().stream().filter(i -> i instanceof dev.worldkeepers.combat.Tiered).sorted(Comparator.comparingInt(i -> -new ItemStack(i).getHoverName().getString().length())).toList();
        Set<Class<?>> kinds = new HashSet<>();
        for (Item i : gear) if (bag.size() < 30 || kinds.add(i.getClass())) bag.add(new ItemStack(i));
        for (int i = 0; i < 36; i++) inv.setItem(i, i < bag.size() ? bag.get(i) : ItemStack.EMPTY);
        for (Forge.Tab tab : Forge.Tab.values()) {
            Screen s = open(make("combat.ForgeScreen", tab));
            List<List<?>> rows = (List<List<?>>) get(s, "rows");
            for (int i = 0; i < rows.size(); i++) for (int way = 0; way < Math.min(5, rows.get(i).size()); way++) {
                set(s, "picked", i);
                set(s, "way", way);
                set(s, "scroll", Math.min(i, Math.max(0, rows.size() - (int) call(s, "visible"))));
                call(s, "build");
                show(tab + " row " + i + " way " + way, s);
            }
        }
        for (int i = 0; i < 36; i++) inv.setItem(i, ItemStack.EMPTY);
        for (Forge.Tab tab : Forge.Tab.values()) {
            Keeper.local = new CompoundTag();
            show(tab + " empty", open(make("combat.ForgeScreen", tab)));
        }
        show("empty hand", open(make("trades.SmithScreen")));
        Keeper.local = everything(0);
        for (int i = 0; i < 36; i++) inv.setItem(i, bag.get(i % bag.size()).copy());
        CompoundTag last = new CompoundTag();
        last.put("item", bag.getFirst().save(mc.player.registryAccess()));
        Keeper.local.getCompound("trades").put("last", last);
        for (Item i : gear) {
            ItemStack held = new ItemStack(i);
            inv.setItem(inv.selected, held);
            Screen s = open(make("trades.SmithScreen"));
            for (int row = 0; row < ((List<?>) get(s, "rows")).size(); row++) {
                set(s, "picked", row);
                show(held.getHoverName().getString() + " " + row, s);
            }
        }
        for (int i = 0; i < 36; i++) inv.setItem(i, was.get(i));
    }

    private static String pantry() {
        return items().stream().filter(i -> Quick.ours(new ItemStack(i))).map(i -> BuiltInRegistries.ITEM.getKey(i).getPath()).findFirst().orElseThrow();
    }

    private static void belt(Minecraft mc) throws Exception {
        List<String> food = items().stream().map(i -> BuiltInRegistries.ITEM.getKey(i).toString()).filter(i -> i.startsWith("pantry:")).sorted(Comparator.comparingInt(i -> -new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(i))).getHoverName().getString().length())).limit(4).toList();
        CompoundTag pantry = new CompoundTag();
        pantry.put("belt", list(food));
        Keeper.local.put("pantry", pantry);
        Screen s = open(make("pantry.PantryClient$Wheel"));
        show("nothing", s);
        for (int i = 0; i < 4; i++) show("pointed at", s, s.width / 2. + Math.sin(i * Math.PI / 2) * 50, s.height / 2. - Math.cos(i * Math.PI / 2) * 50);
    }

    private static void talks() throws Exception {
        List<String[]> texts = new ArrayList<>();
        for (JsonObject npc : all("npcs")) {
            List<JsonObject> nodes = new ArrayList<>(Content.objects(npc, "talk"));
            for (String idle : longest(Content.strings(npc, "idle"), 1)) nodes.add(json("{name:'idle',text:[],ask:[{text:'What do you have for sale?'},{text:'Goodbye.'}]}"));
            for (JsonObject node : nodes) {
                List<String> text = Content.strings(node, "text"), said = text.isEmpty() ? longest(Content.strings(npc, "idle"), 1) : text;
                JsonObject o = person(npc);
                o.addProperty("text", String.join(" ", said));
                JsonArray ask = new JsonArray();
                Content.objects(node, "ask").stream().sorted(Comparator.comparingInt(a -> -Content.str(a, "text", "").length())).limit(4).forEach(a -> {
                    JsonObject x = new JsonObject();
                    x.addProperty("text", Content.str(a, "text", ""));
                    x.addProperty("icon", ask.size() % 2 == 0 ? "!" : "$");
                    ask.add(x);
                });
                o.add("ask", ask);
                for (boolean large : new boolean[]{false, true}) {
                    if (large && String.join(" ", said).length() < 220 && ask.toString().length() < 420) continue;
                    UiOptions.now.largeTalk = large;
                    Screen s = open(make("story.TalkScreen", o));
                    int lines = ((List<?>) get(s, "lines")).size();
                    for (int from = 0; from < Math.max(1, lines); from += 4) {
                        set(s, "from", from);
                        set(s, "age", 99999);
                        set(s, "answersAge", 99);
                        show(id(npc) + " " + Content.str(node, "name", "") + (large ? " large" : ""), s);
                    }
                    UiOptions.now.largeTalk = false;
                }
            }
            if (Content.list(npc, "shop").isEmpty()) continue;
            JsonObject o = person(npc);
            o.add("trades", Content.list(npc, "shop"));
            for (boolean large : new boolean[]{false, true}) {
                UiOptions.now.largeTalk = large;
                Screen s = open(make("story.ShopScreen", o));
                int rows = Math.max(1, (int) get(s, "rows"));
                for (int at = 0; at < Content.list(npc, "shop").size(); at += rows) {
                    set(s, "scroll", Math.min(at, Math.max(0, Content.list(npc, "shop").size() - rows)));
                    show(id(npc) + (large ? " large" : ""), s);
                }
                UiOptions.now.largeTalk = false;
            }
        }
        for (JsonObject v : all("votes")) for (int kind = 0; kind < 5; kind++) {
            JsonObject o = new JsonObject();
            o.addProperty("id", id(v));
            o.addProperty("question", Content.str(v, "question", ""));
            o.addProperty("alone", kind % 2 == 0);
            o.addProperty("seconds", 58);
            o.addProperty("missing", 3);
            o.addProperty("mine", "keep");
            JsonArray list = new JsonArray();
            for (String key : List.of("keep", "free", "share", "other")) {
                if (Content.obj(v, key).size() == 0) continue;
                JsonObject x = Content.obj(v, key).deepCopy();
                x.addProperty("key", key);
                x.add("by", array(kind % 2 == 1 ? List.of(US, "Robin", "Mika") : List.of()));
                list.add(x);
            }
            o.add("options", list);
            UiOptions.now.largeTalk = kind >= 3;
            Screen s = open(make("story.VoteScreen", o));
            if (kind == 2) set(s, "result", json("{key:'keep',why:'Two and two. The one who asked decides.'}"));
            if (kind == 2) set(s, "after", 40);
            show(id(v) + new String[]{" alone", " together", " decided", " large", " large alone"}[kind], s);
            for (int i = 0; kind >= 3 && i < list.size(); i++) {
                float z = (float) get(s, "zoom");
                show(id(v) + " large, read", s, ((int) call(s, "sheetX", i) + 20) * z, ((int) call(s, "sheetY") + 20) * z);
            }
            UiOptions.now.largeTalk = false;
        }
    }

    private static JsonObject person(JsonObject npc) {
        JsonObject o = new JsonObject();
        o.addProperty("npc", id(npc));
        o.addProperty("entity", -1);
        o.addProperty("name", Content.str(npc, "name", ""));
        o.addProperty("job", Content.str(npc, "job", ""));
        o.addProperty("voice", 1);
        return o;
    }

    // ---------------------------------------------------------------- over the game

    private static void hud(String part, String name) {
        screen = "HUD " + part;
        page(name, g -> Verbs.run(ours("ui.Hud"), "render", g, Minecraft.getInstance(), 0f));
    }

    private static void quiet() {
        Class<?> hud = ours("ui.Hud"), next = ours("ui.Next"), hints = ours("ui.Hints");
        set(hud, "arrived", 240);
        set(hud, "titled", 0);
        set(hud, "showing", null);
        set(hud, "praiseAge", 0);
        set(hud, "roomy", true);
        ((java.util.Collection<?>) get(hud, "PRAISES")).clear();
        set(next, "asked", 0);
        set(next, "gentle", false);
        set(hints, "showing", "");
        set(hints, "age", 50);
    }

    /** The bars of bosses, as the game keeps them. */
    private static Map<UUID, Object> bars() {
        return (Map<UUID, Object>) get(Minecraft.getInstance().gui.getBossOverlay(), "events");
    }

    private static void overlay() throws Exception {
        Minecraft mc = Minecraft.getInstance();
        mc.screen = null;
        Class<?> hud = ours("ui.Hud"), next = ours("ui.Next"), hints = ours("ui.Hints");
        List<String> bosses = longest(all("mobs").stream().filter(m -> Content.str(m, "kind", "").contains("boss")).map(m -> Content.str(m, "name", "")).toList(), 5);
        Map<UUID, Object> bars = bars(), before = new HashMap<>(bars);
        bars.clear();
        quiet();
        List<String> tips = ((List<?>) get(hints, "ALL")).stream().map(h -> (String) get(h, "text")).toList();
        List<JsonObject> quests = all("quests");
        for (JsonObject q : quests) {
            here = id(q).substring(0, id(q).indexOf(':'));
            if (here.equals("links") || here.equals("worldkeepers")) here = "firstmark";
            List<JsonObject> steps = Content.objects(q, "steps");
            // One step is open at a time, or all neighbours that can be done in any order.
            for (int from = 0, to; from < steps.size(); from = to) {
                to = from + 1;
                while (Content.flag(steps.get(from), "any", false) && to < steps.size() && Content.flag(steps.get(to), "any", false)) to++;
                story(quest(q, true, from, to));
                String name = id(q) + " " + id(steps.get(from)) + (to > from + 1 ? " and " + (to - from - 1) + " more" : "");
                set(hud, "questAge", 60);
                hud("tracker, new", name);
                set(hud, "questAge", 400);
                hud("tracker", name);
                for (boolean gentle : new boolean[]{false, true}) {
                    set(next, "asked", 200);
                    set(next, "gentle", gentle);
                    hud("What now?", name);
                }
                quiet();
                bars.put(new UUID(0, 1), new net.minecraft.client.gui.components.LerpingBossEvent(new UUID(0, 1), Component.literal(bosses.get(from % bosses.size())), 1, BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS, false, false, false));
                hud("tracker in a fight", name);
                bars.clear();
            }
        }
        JsonObject longQuest = quests.stream().max(Comparator.comparingInt(q -> Content.objects(q, "steps").stream().mapToInt(s -> Content.str(s, "text", "").length()).max().orElse(0))).orElseThrow();
        int longStep = 0;
        List<JsonObject> steps = Content.objects(longQuest, "steps");
        for (int i = 0; i < steps.size(); i++) if (Content.str(steps.get(i), "text", "").length() > Content.str(steps.get(longStep), "text", "").length()) longStep = i;
        here = id(longQuest).substring(0, id(longQuest).indexOf(':'));
        story(quest(longQuest, true, longStep, longStep + 1));
        set(hud, "questAge", 400);
        for (String t : tips) {
            set(hints, "showing", t);
            hud("hint", t);
        }
        quiet();
        for (JsonObject f : all("feats")) for (String kind : List.of("feat", "near")) {
            praise(hud, kind, json("{have:88,need:100}"), f);
            hud("praise", kind + " " + id(f));
        }
        for (JsonObject r : all("records")) {
            JsonObject o = json("{value:'59 min 48.8 s',old:'59 min 49.2 s'}");
            praise(hud, "record", o, r);
            hud("praise", "record " + id(r));
        }
        quiet();
        List<String[]> names = new ArrayList<>();
        for (JsonObject s : all("sites")) names.add(new String[]{Content.str(s, "name", ""), "Now on your map", ""});
        for (String ns : Content.namespaces()) {
            for (JsonObject z : Content.objects(Content.world(ns), "zones")) names.add(new String[]{Content.str(z, "name", ""), "", ""});
            names.add(new String[]{Content.str(Content.world(ns), "name", ""), Content.str(Content.world(ns), "subtitle", ""), "world"});
        }
        for (String[] n : names) {
            JsonObject o = new JsonObject();
            o.addProperty("name", n[0]);
            o.addProperty("line", n[1]);
            o.addProperty("world", !n[2].isEmpty());
            set(hud, "showing", o);
            set(hud, "nameAge", 45);
            hud("name of a place", n[0]);
            screen = "HUD title";
            page(n[0], g -> UiClient.title(g, Component.literal(n[0]), Component.literal(n[1]), 1));
        }
        quiet();
        // Titles are written in the code of each world. These are the longest of them.
        for (String[] n : new String[][]{{"The Museum of Tomorrow", "It has been waiting for somebody to be early"}, {"No such person.", "Something has crossed you out. You write yourself back in, one letter at a time"}, {"Not yet", "Three courts first. The stair has put you back where you started"},
                {"They do not fight", "Nine people sit down in your way. Carry them aside"}, {"There you are", "Your chair, your cake. One thing here is wrong. Point at it."}, {"The post changes hands", "Speak into the tube to ride the line"}}) {
            screen = "HUD title";
            page(n[0], g -> {
                UiClient.title(g, Component.literal(n[0]), Component.literal(n[1]), 1);
                Verbs.run(hud, "render", g, mc, 0f);
            });
        }
        quiet();
        JsonObject firstmark = Content.world("firstmark");
        for (String ns : Content.namespaces()) {
            if (Content.obj(Content.world(ns), "gauge").size() == 0) continue;
            here = ns;
            for (float v : new float[]{0, 50, 100}) {
                set(hud, "gauge", v);
                set(hud, "lastGauge", v);
                set(hud, "gaugeAge", 0);
                hud("gauge", ns + " at " + (int) v);
            }
        }
        everythingAtOnce(mc);
        layers(mc);
        bubbles();
        toasts(mc);
        lines(mc);
        Class<?> play = ours("mob.Screenplay");
        for (JsonObject m : all("mobs")) {
            if (!Content.str(m, "kind", "").contains("boss")) continue;
            String name = Content.str(m, "name", ""), title = Content.str(m, "title", "");
            screen = "HUD card of a boss";
            for (Show s : List.of(new Show(Show.NAME, 0, name, title, "", 0xFFC24A, 50), new Show(Show.WIN, 0, "BEATEN", name, "59:48  ·  hit 188 times  ·  a new best", 0xFFC24A, 64))) {
                set(play, "card", s);
                set(play, "cardAge", 25);
                page(id(m), g -> Verbs.run(play, "draw", g, 0f));
            }
            set(play, "card", null);
        }
        here = null;
        bars.putAll(before);
        tooltips(mc);
    }

    private static void praise(Class<?> hud, String kind, JsonObject o, JsonObject from) {
        for (String key : List.of("name", "how", "title")) o.addProperty(key, Content.str(from, key, ""));
        ((java.util.Collection<?>) get(hud, "PRAISES")).clear();
        Verbs.run(hud, "praise", kind, o);
        set(hud, "praiseAge", 60);
        set(hud, "roomy", true);
    }

    /** All parts of ours together, as in the middle of play: they must not lie on each other. */
    private static void everythingAtOnce(Minecraft mc) {
        Class<?> hud = ours("ui.Hud");
        for (Tree.Clazz c : Tree.CLASSES.values()) for (String ns : Content.namespaces()) {
            if (Content.obj(Content.world(ns), "gauge").size() == 0) continue;
            here = ns;
            Keeper.local.putString("class", c.id());
            CompoundTag bar = new CompoundTag();
            for (int i = 0; i < 4; i++) bar.putString("" + i, c.branches().get(i % 3).techs().get(i).id());
            Keeper.local.put("bar", bar);
            mc.player.getInventory().setItem(9, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("pantry:" + pantry()))));
            set(hud, "gauge", 100f);
            set(hud, "questAge", 400);
            screen = "HUD all together";
            page(ns + " " + c.name(), g -> HudRenderCallback.EVENT.invoker().onHudRender(g, mc.getTimer()));
        }
        Item was = mc.player.getMainHandItem().getItem();
        for (Item i : items()) {
            if (!(i instanceof dev.worldkeepers.combat.Weapon)) continue;
            mc.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(i));
            screen = "HUD of a weapon";
            page(i.toString(), g -> Verbs.run(ours("combat.CombatClient"), "hud", g));
        }
        mc.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(was));
        try {
            Map<Object, Object> cast = (Map<Object, Object>) get(ours("trades.Lines"), "ALL");
            Object seen = make("trades.Lines$Seen");
            for (List<Fishing.Fish> l : Fishing.fish().values()) for (Fishing.Fish f : l) for (Fishing.State state : Fishing.State.values()) for (int pull : new int[]{0, TradesNet.RUN, TradesNet.HEAVE, TradesNet.SHIVER}) {
                set(seen, "now", new TradesNet.Line(mc.player.getId(), state.ordinal(), Vec3.ZERO, 10, 10, .4f, 5, 5, (f.big() ? TradesNet.BIG : 0) | pull, f.name()));
                cast.put(mc.player.getId(), seen);
                screen = "HUD fishing";
                page(f.id() + " " + state, g -> Verbs.run(ours("trades.Lines"), "hud", g, 0f));
            }
            cast.clear();
        } catch (Exception e) {
            screen = "HUD fishing";
            fault("BROKEN", "Texts", String.valueOf(e), 0);
        }
    }

    private static final List<String> LAYERS = List.of("hint", "place", "title", "feat", "speech", "line", "chat", "beaten", "fight", "What now", "note");

    /** Any four of the things that can come over the game at the same moment, drawn by the game itself with its chat and its line above the hotbar. No word may lie on another one or under a sheet. */
    private static void layers(Minecraft mc) throws Exception {
        Class<?> hud = ours("ui.Hud"), next = ours("ui.Next"), hints = ours("ui.Hints"), play = ours("mob.Screenplay"), story = ours("story.StoryClient"), notes = ours("story.PaperToast");
        String line = "Reordered, Overbuilt Gluepot  Keeps calling for company. Nothing gets through until you hit it from behind.",
                speech = "Go back to Marta, the smith on the east side of Firstmark. She has armour, a weapon and a class for you. Without them the road will win. Press U and follow the light.";
        java.util.Collection<Object> said = (java.util.Collection<Object>) get(story, "LINES");
        Map<UUID, Object> bars = bars();
        String tip = ((List<?>) get(hints, "ALL")).stream().map(h -> (String) get(h, "text")).max(Comparator.comparingInt(String::length)).orElseThrow();
        List<String> places = new ArrayList<>(all("sites").stream().map(s -> Content.str(s, "name", "")).toList());
        for (String ns : Content.namespaces()) for (JsonObject z : Content.objects(Content.world(ns), "zones")) places.add(Content.str(z, "name", ""));
        String place = longest(places, 1).getFirst(), boss = longest(all("mobs").stream().filter(x -> Content.str(x, "kind", "").contains("boss")).map(x -> Content.str(x, "name", "")).toList(), 1).getFirst();
        JsonObject arrives = json("{line:'Now on your map'}");
        arrives.addProperty("name", place);
        screen = "HUD layers";
        page = "how long a line stays";
        mc.gui.setOverlayMessage(Component.literal("x".repeat(3 * 300 / mc.font.width("x")).replaceAll("(.{9}).", "$1 ")), false);
        int stays = ((friends.mixin.LineMixin) mc.gui).friends$time();
        if (stays < 120) fault("gone too soon", "UiClient.rows", "a line of three rows stays " + stays + " ticks", 120 - stays);
        var chat = mc.gui.getChat();
        for (int mask = 1; mask < 1 << LAYERS.size(); mask++) {
            int m = mask;
            java.util.function.Predicate<String> has = s -> (m >> LAYERS.indexOf(s) & 1) == 1;
            if (Integer.bitCount(m) > 4 || has.test("place") && has.test("title") || has.test("hint") && has.test("What now")) continue;
            quiet();
            set(hud, "questAge", 400);
            set(story, "saidAt", -100L);
            set(notes, "liesAt", 0L);
            if (has.test("hint")) set(hints, "showing", tip);
            if (has.test("place")) {
                set(hud, "showing", arrives);
                set(hud, "nameAge", 45);
            }
            if (has.test("feat")) praise(hud, "near", json("{have:88,need:100}"), json("{name:'Everybody Comes Home',how:'Win a fight in which nobody goes down'}"));
            said.clear();
            if (has.test("speech")) Verbs.run(story, "receive", "say", json(new com.google.gson.Gson().toJson(Map.of("name", "Agnes Ironmonger", "text", speech))).toString());
            set(story, "lineAge", 999);
            mc.gui.setOverlayMessage(Component.literal(has.test("line") ? line : ""), false);
            if (!has.test("line")) ((friends.mixin.LineMixin) mc.gui).friends$left(0);
            chat.clearMessages(true);
            if (has.test("chat")) for (int i = 0; i < 8; i++) chat.addMessage(Component.literal("<" + US + "> number " + i + " of the lines in the chat, and they are as long as people write them"));
            set(play, "card", has.test("beaten") ? new Show(Show.WIN, 0, "BEATEN", boss, "59:48  ·  hit 188 times  ·  a new best", 0xFFC24A, 64) : null);
            set(play, "cardAge", 25);
            bars.clear();
            if (has.test("fight")) bars.put(new UUID(0, 1), new net.minecraft.client.gui.components.LerpingBossEvent(new UUID(0, 1), Component.literal(boss), 1, BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS, false, false, false));
            set(next, "asked", has.test("What now") ? 200 : 0);
            screen = "HUD layers";
            page(String.join(" + ", LAYERS.stream().filter(has).toList()), g -> {
                // Everything looks where the others stood in the frame before.
                for (int frame = 0; frame < 4; frame++) {
                    INKS.clear();
                    if (only != null && frame > 0) RenderSystem.clear(16640, Minecraft.ON_OSX);
                    if (has.test("title")) {
                        mc.gui.setTimes(0, 100, 0);
                        mc.gui.setSubtitle(Component.literal("Jump in the air. Look down to gain speed, up to spend it."));
                        mc.gui.setTitle(Component.literal("Paper Glider"));
                    } else mc.gui.clear();
                    mc.gui.render(g, mc.getTimer());
                    if (!has.test("note")) continue;
                    float k = UiClient.notes();
                    var t = (net.minecraft.client.gui.components.toasts.Toast) make("story.PaperToast", "step", "The Second Map", "Right-click Bram in the big inn on the square. Take what he has laid out for you", List.of());
                    g.pose().pushPose();
                    g.pose().translate(g.guiWidth() * (1 - k), Math.max(0, UiClient.corner() - 72 * k), 0);
                    g.pose().scale(k, k, 1);
                    g.pose().translate(g.guiWidth() - t.width(), 0, 800);
                    t.render(g, mc.getToasts(), 1000);
                    g.pose().popPose();
                }
            });
        }
        quiet();
        said.clear();
        bars.clear();
        chat.clearMessages(true);
        mc.gui.clear();
        ((friends.mixin.LineMixin) mc.gui).friends$left(0);
        set(play, "card", null);
        set(story, "saidAt", -100L);
        set(story, "lineAge", 0);
    }

    private static void toast(Minecraft mc, String kind, String title, String text, List<String> gifts) {
        screen = "note on the right";
        page(kind + " " + title, g -> {
            float k = UiClient.notes();
            var t = (net.minecraft.client.gui.components.toasts.Toast) make("story.PaperToast", kind, title, text, gifts);
            g.pose().pushPose();
            g.pose().translate(g.guiWidth() * (1 - k), Math.max(0, UiClient.corner() - 72 * k), 0);
            g.pose().scale(k, k, 1);
            g.pose().translate(g.guiWidth() - t.width(), 0, 800);
            t.render(g, mc.getToasts(), 1000);
            g.pose().popPose();
        });
    }

    private static void toasts(Minecraft mc) {
        for (JsonObject q : all("quests")) {
            String name = Content.str(q, "name", "");
            toast(mc, "start", name, Content.str(q, "why", ""), List.of());
            toast(mc, "done", name, "", Content.strings(q, "reward"));
            List<String> texts = Content.objects(q, "steps").stream().map(s -> Content.str(s, "text", "")).toList();
            for (String s : texts) toast(mc, "step", name, s, List.of());
            toast(mc, "step", name, String.join("\n", longest(texts, 3)), List.of());
        }
        for (JsonObject c : all("collects")) for (String t : longest(Content.strings(c, "texts"), 3)) toast(mc, "collect", Content.str(c, "name", "") + " 12/24", t, List.of(id(c)));
        for (JsonObject v : all("votes")) for (String key : List.of("keep", "free", "share", "other")) if (Content.obj(v, key).size() > 0) toast(mc, "vote", "Already decided", Content.str(Content.obj(v, key), "label", ""), List.of());
        toast(mc, "late", "Lost and found", "Nothing here is yours. You are more careful than most.", List.of());
        toast(mc, "late", "While you were away", "88 quests were finished. Your share is in your bag.", List.of());
    }

    /** What people say while the player walks on. */
    private static void lines(Minecraft mc) {
        Set<String> said = new HashSet<>();
        for (String ns : Content.namespaces()) says(Content.file(ns), said);
        List<String> who = longest(all("npcs").stream().map(n -> Content.str(n, "name", "")).toList(), 1);
        Class<?> c = ours("story.StoryClient");
        java.util.Collection<Object> all = (java.util.Collection<Object>) get(c, "LINES");
        for (String s : longest(List.copyOf(said), 60)) for (boolean large : new boolean[]{false, true}) {
            all.clear();
            Verbs.run(c, "receive", "say", json(new com.google.gson.Gson().toJson(Map.of("name", who.getFirst(), "text", s))).toString());
            set(c, "lineAge", 9999);
            UiOptions.now.largeTalk = large;
            screen = "spoken line";
            page(s, g -> Verbs.run(c, "line", g));
            UiOptions.now.largeTalk = false;
        }
        all.clear();
        set(c, "lineAge", 0);
    }

    private static void says(JsonElement e, Set<String> out) {
        if (e.isJsonObject()) e.getAsJsonObject().entrySet().forEach(x -> says(x.getValue(), out));
        else if (e.isJsonArray()) e.getAsJsonArray().forEach(x -> says(x, out));
        else if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isString() && e.getAsString().startsWith("say:")) out.add(e.getAsString().substring(4));
    }

    /** Speech bubbles over heads that stand close together, as the eye sees them. */
    private static void bubbles() {
        screen = "speech bubbles";
        page = "a crowd";
        var random = new java.util.Random(5);
        for (int crowd = 0; crowd < 500; crowd++) {
            List<float[]> taken = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                float x = random.nextFloat() - .6f, y = random.nextFloat() * .5f, w = .3f + random.nextFloat() * .3f, h = .1f + random.nextFloat() * .15f;
                float[] go = (float[]) Verbs.run(ours("mob.Speeches"), "aside", taken, x, y, x + w, y + h, 1.1f, .55f), at = {x + go[0], y + go[1], x + w + go[0], y + h + go[1]};
                for (float[] t : taken) if (over(at[0], at[2], t[0], t[2]) > 0 && over(at[1], at[3], t[1], t[3]) > 0) fault("over other words", "Speeches.aside", "bubble " + i, over(at[1], at[3], t[1], t[3]));
                if (at[0] < -1.101f || at[2] > 1.101f || at[3] > .551f) fault("off the window", "Speeches.aside", "bubble " + i, 1);
                taken.add(at);
            }
        }
    }

    /** Everything we wrote ourselves with three dots in it. */
    private static void dots(JsonElement e, StringBuilder out) {
        if (e.isJsonObject()) e.getAsJsonObject().entrySet().forEach(x -> dots(x.getValue(), out));
        else if (e.isJsonArray()) e.getAsJsonArray().forEach(x -> dots(x, out));
        else if (e.isJsonPrimitive() && e.getAsString().contains("...")) out.append(e.getAsString()).append('\n');
    }

    /** The game draws these notes itself and never breaks a line. */
    private static void tooltips(Minecraft mc) {
        for (Item i : items()) {
            ItemStack s = new ItemStack(i);
            screen = "tooltip of an item";
            force = "tooltip";
            page(BuiltInRegistries.ITEM.getKey(i).toString(), g -> {
                List<Component> lines = Screen.getTooltipFromItem(mc, s);
                int w = lines.stream().mapToInt(mc.font::width).max().orElse(0), h = lines.size() * 10 + (lines.size() > 1 ? 2 : -2);
                Vector2ic at = DefaultTooltipPositioner.INSTANCE.positionTooltip(g.guiWidth(), g.guiHeight(), g.guiWidth() / 2, g.guiHeight() / 2, w, h);
                paper(g, "tip", at.x() - 9, at.y() - 9, at.x() + w + 9, at.y() + h + 9, true);
                for (int l = 0; l < lines.size(); l++) text(g, lines.get(l).getString(), at.x(), at.y() + l * 10 + (l > 0 ? 2 : 0), mc.font.width(lines.get(l)), -1);
            });
            force = null;
        }
    }

    // ---------------------------------------------------------------- the round

    /** "w", "h", "scale": checks at this size. "pictures", "w", "h", "scale", "full" or "faults": the five fullest pages, or one of each fault, six on a sheet. "report": what was found. */
    static Object run(String[] a) {
        Minecraft mc = Minecraft.getInstance();
        if (a[0].equals("report")) return report();
        if (a[0].equals("start")) {
            FAULTS.clear();
            FULL.clear();
            DRIVEN.clear();
            pages = words = 0;
            return "ready";
        }
        boolean wet = a[0].equals("pictures");
        int o = wet ? 1 : 0, w = Integer.parseInt(a[o]), h = Integer.parseInt(a[o + 1]), scale = Integer.parseInt(a[o + 2]);
        Window win = mc.getWindow();
        SizeMixin z = (SizeMixin) (Object) win;
        int[] was = {win.getScreenWidth(), win.getScreenHeight(), win.getWidth(), win.getHeight(), mc.options.guiScale().get()};
        CompoundTag keeper = Keeper.local;
        JsonObject state = StoryClient.state, map = UiClient.map;
        JsonArray others = UiClient.others;
        Map<String, String> facts = new HashMap<>(Facts.client);
        Screen before = mc.screen;
        long began = System.nanoTime();
        int had = pages;
        List<String> taken = List.of();
        try {
            if (wheres == null) {
                try (var in = new InputStreamReader(Texts.class.getResourceAsStream("/wk_where.json"))) {
                    wheres = JsonParser.parseReader(in).getAsJsonObject();
                }
                StringBuilder all = new StringBuilder();
                for (String ns : Content.namespaces()) dots(Content.file(ns), all);
                dotted = all.toString();
                Fishing.fish().values().forEach(l -> l.forEach(f -> WHOLE.add(f.name())));
            }
            mc.screen = null;
            size(mc, z, w, h, scale);
            size = w + "x" + h + "@" + (int) win.getGuiScale();
            maps();
            Keeper.local = everything(0);
            story();
            dry = true;
            ROUND.clear();
            FULL.clear();
            screens();
            overlay();
            if (wet) {
                sheets = a[4];
                shown = 0;
                if (sheets.equals("faults")) taken = FAULTS.values().stream().map(f -> f.sizes.get(size)).filter(k -> k != null).distinct().toList();
                else {
                    Map<String, String> best = new LinkedHashMap<>();
                    FULL.entrySet().stream().filter(e -> !e.getKey().startsWith("tooltip")).sorted((x, y) -> y.getValue() - x.getValue()).forEach(e -> best.putIfAbsent(e.getKey().split(" / ")[0], e.getKey()));
                    taken = best.values().stream().limit(5).toList();
                }
                only = new HashSet<>(taken);
                dry = false;
                ROUND.clear();
                screens();
                overlay();
                keep();
                only.forEach(k -> Worldkeepers.LOG.info("texts sheet {} without {}", sheets, k));
            }
            return Map.of("size", size, "gui", win.getGuiScaledWidth() + "x" + win.getGuiScaledHeight(), "pages", pages - had, "words", words, "seconds", (System.nanoTime() - began) / 1_000_000_000L, "faults", FAULTS.size(), "pictures", taken.size());
        } catch (Exception e) {
            throw new IllegalStateException(e);
        } finally {
            on = dry = false;
            only = null;
            here = force = null;
            mc.screen = null;
            UiOptions.now.largeTalk = false;
            Keeper.local = keeper;
            StoryClient.state = state;
            UiClient.map = map;
            UiClient.others = others;
            Facts.client.clear();
            Facts.client.putAll(facts);
            z.friends$width(was[0]);
            z.friends$height(was[1]);
            z.friends$pixelsWide(was[2]);
            z.friends$pixelsHigh(was[3]);
            mc.options.guiScale().set(was[4]);
            mc.resizeDisplay();
            mc.screen = before;
        }
    }

    private static void size(Minecraft mc, SizeMixin z, int w, int h, int scale) {
        z.friends$width(w);
        z.friends$height(h);
        z.friends$pixelsWide(w);
        z.friends$pixelsHigh(h);
        mc.options.guiScale().set(scale);
        mc.resizeDisplay();
    }

    /** Every screen of ours that exists, found in the classes themselves. */
    private static List<String> missing() {
        List<String> out = new ArrayList<>();
        for (Path root : FabricLoader.getInstance().getModContainer(Worldkeepers.ID).orElseThrow().getRootPaths()) {
            Path dir = root.resolve("dev/worldkeepers/client");
            if (!Files.exists(dir)) continue;
            try (var files = Files.walk(dir)) {
                for (Path p : files.filter(f -> f.toString().endsWith(".class")).toList()) {
                    String n = "dev.worldkeepers.client." + dir.relativize(p).toString().replaceAll("[/\\\\]", ".").replaceFirst("\\.class$", "");
                    // Pictures and playtests of ours, and what cannot be loaded by hand.
                    if (n.contains(".mixin.") || n.matches(".*\\.(Qa\\w*|\\w*Scenes)(\\$.*)?")) continue;
                    Class<?> c = Class.forName(n, false, Texts.class.getClassLoader());
                    if (Screen.class.isAssignableFrom(c) && !Modifier.isAbstract(c.getModifiers()) && !c.isAnonymousClass() && !DRIVEN.contains(n)) out.add(n);
                }
            } catch (Exception | LinkageError e) {
                out.add("could not look: " + e);
            }
        }
        return out;
    }

    private static Object report() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Fault f : FAULTS.values()) {
            Map<String, Object> o = new LinkedHashMap<>();
            o.put("screen", f.screen);
            o.put("kind", f.kind);
            o.put("at", f.at);
            o.put("by", Math.round(f.by * 10) / 10.);
            o.put("times", f.times);
            o.put("pages", f.pages.size());
            o.put("sizes", f.sizes.keySet());
            o.put("worst", f.size + " " + f.page);
            o.put("text", f.text);
            out.add(o);
        }
        return Map.of("faults", out, "sites", SITES, "missing", missing(), "driven", DRIVEN.size(), "pages", pages, "words", words);
    }
}
