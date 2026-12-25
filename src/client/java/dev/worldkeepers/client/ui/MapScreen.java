package dev.worldkeepers.client.ui;

import com.google.gson.JsonObject;
import com.mojang.math.Axis;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.travel.TravelClient;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.travel.Pins;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** One drawn sheet per world. Opened at a lit lamp or with the Travel Stone, a click on a lit lamp goes there. */
public final class MapScreen extends Screen {
    private static final int SIDE = 108;
    private static final float LEAST = .06f;
    private static double zoom = .5;
    /** The zoom from before the whole land was shown, for the next look with the key. */
    private double before;
    /** Fits the zoom once, when the size of the sheet is known. */
    private boolean whole;

    /** Something on the sheet that can be pointed at. spot: what one can navigate to, without a key the quest. lamp: the key of a lit Waystation. */
    private record Mark(float x, float y, float r, List<String> note, MapStore.Goal spot, String lamp) {}

    /** One line of the list at the side. */
    private record Row(String icon, int tint, String name, int color, String ns, int x, int z, String lamp, String key) {}

    private final List<Mark> marks = new ArrayList<>();
    private final List<int[]> labels = new ArrayList<>();
    private final Paper.Scroll list = new Paper.Scroll();
    private final List<Row> rows = new ArrayList<>();
    /** The lamp one travels from, "stone" for the Travel Stone, or "" when one only looks. */
    private final String from;
    private final boolean big;
    /** The key of what was clicked last. Its name and its buttons stand under the sheet. */
    private String chosen = "";
    private final List<Button> tools = new ArrayList<>();
    private Button way;
    private String ns;
    private double cx, cz;
    private float wantZoom = (float) zoom;
    private int x, y, w, h;
    private double downX, downY;
    private boolean dragged;
    private EditBox naming;
    private int pinX, pinZ;

    public MapScreen() {
        this("", false);
    }

    public MapScreen(String from, boolean big) {
        super(Component.literal("Map"));
        this.from = from;
        this.big = big;
        ns = UiClient.here();
        var p = net.minecraft.client.Minecraft.getInstance().player;
        if (p != null) {
            cx = p.getX();
            cz = p.getZ();
        }
    }

    /** Of a crafted map: its whole world at once. */
    static MapScreen of(String ns) {
        MapScreen s = new MapScreen();
        s.whole = true;
        if (!ns.equals(s.ns) && Content.obj(UiClient.map, "maps").has(ns)) {
            s.ns = ns;
            s.cx = Content.num(s.map(), "x", 0);
            s.cz = Content.num(s.map(), "z", 0);
        }
        return s;
    }

    /** Just crafted: the land unrolls and the places appear one after the other. */
    static MapScreen unroll(String ns) {
        MapScreen s = of(ns);
        if (!UiOptions.now.calm) s.began = System.currentTimeMillis();
        s.told = System.currentTimeMillis();
        return s;
    }

    /** When the show began, 0 without one, and when the line about the number of places was first seen. */
    private long began, told;
    private int rang;
    private static final int ROLL = 1100;
    private final Map<String, Integer> order = new HashMap<>();
    /** Names are written after all signs, the important ones first. */
    private record Word(String text, float x, float y, int color, int rank) {}
    private final List<Word> words = new ArrayList<>();
    /** What the button for the next upgrade said, until something else is clicked. */
    private String tip = "";

    /** How big a sign is by now, 0 as long as it has not appeared. */
    private float grown(String key) {
        if (began == 0) return 1;
        Integer i = order.get(key);
        if (i == null) return 1;
        float t = (System.currentTimeMillis() - began - ROLL - i * pause()) / 160f;
        return t <= 0 ? 0 : t >= 1 ? 1 : 1.7f - .7f * t;
    }

    private float pause() {
        return Math.min(140, 3200f / Math.max(1, order.size()));
    }

    /** Sound for each new sign, and the end of the show. */
    private void play() {
        if (began == 0) return;
        if (order.isEmpty()) {
            List<MapStore.Land> all = MapStore.lands(ns).stream().filter(l -> l.key().matches("(world|site|field|gate|portal):.*")).sorted(java.util.Comparator.comparingDouble(l -> Math.hypot(l.x() - minecraft.player.getX(), l.z() - minecraft.player.getZ()))).toList();
            for (MapStore.Land l : all) order.putIfAbsent(l.key(), order.size());
            minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, .7f));
        }
        long t = System.currentTimeMillis() - began - ROLL;
        int now = t < 0 ? 0 : (int) Math.min(order.size(), t / pause() + 1), step = Math.max(1, Math.round(90 / pause()));
        if (now / step > rang) {
            rang = now / step;
            minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(dev.worldkeepers.core.Sounds.get("sfx.map_ping"), .8f + .7f * now / Math.max(1, order.size()), .3f));
        }
        if (t > order.size() * pause() + 200) {
            began = 0;
            told = System.currentTimeMillis();
        }
    }

    /** For pictures: the sign whose key begins like this counts as the one under the mouse. */
    static String point = "";

    /** Zoomed out until everything the crafted map shows is on the sheet. */
    private void fit() {
        before = zoom;
        double x0 = cx, x1 = cx, z0 = cz, z1 = cz;
        for (MapStore.Land l : MapStore.lands(ns)) {
            if (l.key().startsWith("found:")) continue;
            x0 = Math.min(x0, l.x());
            x1 = Math.max(x1, l.x());
            z0 = Math.min(z0, l.z());
            z1 = Math.max(z1, l.z());
        }
        cx = (x0 + x1) / 2;
        cz = (z0 + z1) / 2;
        wantZoom = (float) Mth.clamp(Math.min((w - 24) / Math.max(1, x1 - x0), (h - 24) / Math.max(1, z1 - z0)), LEAST, .5);
        zoom = wantZoom;
    }

    private JsonObject map() {
        return Content.obj(Content.obj(UiClient.map, "maps"), ns);
    }

    private List<String> worlds() {
        List<String> out = new ArrayList<>(Content.namespaces().stream().filter(Content.obj(UiClient.map, "maps")::has).toList());
        if (!out.contains(ns)) out.add(ns);
        return out;
    }

    @Override
    protected void init() {
        x = 16;
        y = 32;
        w = Math.max(40, width - SIDE - 38);
        h = Math.max(40, height - 32 - 28);
        int sx = width - SIDE - 12;
        list.place(sx, 50, SIDE - 4, Math.max(30, height - 50 - 134));
        upgrade = addRenderableWidget(Paper.button("Next upgrade", sx, height - 129, SIDE - 4, 17, this::upgrade));
        upgrade.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Marks the nearest place that has what you still need")));
        if (worlds().size() > 1) {
            addRenderableWidget(Paper.button("<", 14, 12, 14, 14, () -> turn(-1)));
            addRenderableWidget(Paper.button(">", 30, 12, 14, 14, () -> turn(1)));
        }
        addRenderableWidget(Paper.button("player", "", "Back to me", x + w - 20, y + h - 20, 17, 17, this::home));
        addRenderableWidget(Paper.button("+", x + w - 20, y + h - 58, 17, 17, () -> wantZoom = Math.min(2, wantZoom * 2)));
        addRenderableWidget(Paper.button("-", x + w - 20, y + h - 39, 17, 17, () -> wantZoom = Math.max(LEAST, wantZoom / 2)));
        if (whole) fit();
        whole = false;
        naming = null;
        tools.clear();
        int right = x + w, by = height - 26;
        tools.add(way = Paper.button("Navigate", right - 173, by, 50, 17, () -> {
            if (picked() instanceof Mark m) TravelClient.goal(m.spot);
        }));
        tools.add(Paper.button("Color", right - 121, by, 35, 17, () -> pin("color", "")));
        tools.add(Paper.button("Share", right - 84, by, 38, 17, () -> pin("share", "")));
        tools.add(Paper.button("Remove", right - 44, by, 44, 17, () -> pin("drop", "")));
        way.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("A light stands there, and the small map shows the way")));
        tools.get(2).setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Your friends get this pin too")));
        tools.get(3).setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Or press D")));
        tools.forEach(this::addRenderableWidget);
    }

    private Button upgrade;

    /** Leads to the nearest place that has what the next upgrade still needs. */
    private void upgrade() {
        Atlas.Tip t = Atlas.next(ns);
        tip = t.text();
        chosen = "";
        if (t.to() == null) return;
        cx = UiClient.side(ns, t.to().x());
        cz = t.to().z();
        wantZoom = Math.max(wantZoom, .25f);
        if (!goal(t.to().key())) TravelClient.goal(t.to());
    }

    /** As if this was clicked: "pin:3", or the key of a landmark. */
    public void choose(String key) {
        chosen = key;
    }

    private Mark picked() {
        for (Mark m : marks) if (!chosen.isEmpty() && m.spot != null && m.spot.key().equals(chosen)) return m;
        return null;
    }

    /** The chosen pin, or null. */
    private MapStore.Pin chosen() {
        for (MapStore.Pin p : MapStore.pins) if (p.key().equals(chosen)) return p;
        return null;
    }

    private void pin(String what, String name) {
        MapStore.Pin p = chosen();
        if (p == null) return;
        CompoundTag t = new CompoundTag();
        t.putInt("i", p.id());
        t.putString("n", name);
        TravelClient.ask(what, t);
    }

    private static boolean goal(String key) {
        return MapStore.goal != null && MapStore.goal.key().equals(key);
    }

    private void go(String lamp) {
        CompoundTag t = new CompoundTag();
        t.putString("from", from);
        t.putString("to", lamp);
        TravelClient.ask("go", t);
        onClose();
    }

    private boolean travels() {
        return !from.isEmpty();
    }

    private void turn(int by) {
        List<String> all = worlds();
        ns = all.get(Math.floorMod(all.indexOf(ns) + by, all.size()));
        list.reset();
        if (ns.equals(UiClient.here())) home();
        else {
            cx = Content.num(map(), "x", 0);
            cz = Content.num(map(), "z", 0);
        }
    }

    private void home() {
        ns = UiClient.here();
        if (minecraft.player == null) return;
        cx = minecraft.player.getX();
        cz = minecraft.player.getZ();
    }

    private float sx(double wx) {
        return (float) (x + w / 2.0 + (wx - cx) * zoom);
    }

    private float sy(double wz) {
        return (float) (y + h / 2.0 + (wz - cz) * zoom);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        Paper.dim(g);
        Paper.panel(g, 6, 6, width - 12, height - 12);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        zoom = Math.abs(zoom - wantZoom) < .002 ? wantZoom : Mth.lerp(.25, zoom, wantZoom);
        renderBackground(g, mx, my, partial);
        if (minecraft.player == null) return;
        String name = travels() ? "Where to? Click a lit lamp." : UiClient.worldName(ns);
        Mark picked = naming == null && !travels() ? picked() : null;
        boolean pin = picked != null && chosen() != null;
        upgrade.visible = !travels() && Atlas.has(ns);
        tools.forEach(b -> b.visible = pin);
        way.visible = picked != null;
        way.setX(x + w - (pin ? 173 : 50));
        way.setMessage(Component.literal(goal(chosen) ? "Stop" : "Navigate"));
        Paper.letters(g, name, worlds().size() > 1 ? 52 : 18, 14, 11, Paper.INK);
        Paper.sheet(g, x, y, w, h, (float) (cx * zoom), (float) (cz * zoom));
        play();
        float open = began == 0 ? 1 : Mth.clamp((System.currentTimeMillis() - began) / (float) ROLL, 0, 1);
        open = 1 - (1 - open) * (1 - open);
        int half = Math.round(w / 2f * open), mid = x + w / 2;
        g.enableScissor(open < 1 ? mid - half : x, y, open < 1 ? mid + half : x + w, y + h);
        Atlas.show(g, ns, cx, cz, zoom, x, y, w, h);
        MapStore.show(g, ns, cx, cz, zoom, x, y, w, h);
        marks.clear();
        labels.clear();
        words.clear();
        Mark hover = drawMarks(g, mx, my, partial);
        g.disableScissor();
        if (open < 1) for (int side = -1; side <= 1; side += 2) {
            // The two rolls it comes off.
            int rx = mid + side * half - 5;
            g.fill(rx, y - 2, rx + 10, y + h + 2, 0xFFCDBF9F);
            g.fill(rx, y - 2, rx + 2, y + h + 2, 0xFF8D7B58);
            g.fill(rx + 8, y - 2, rx + 10, y + h + 2, 0xFF8D7B58);
            g.fill(rx + 4, y - 2, rx + 5, y + h + 2, 0xFFF2EAD6);
        }
        Paper.frame(g, x - 3, y - 3, w + 6, h + 6);
        if (told > 0 && open >= 1) {
            long age = System.currentTimeMillis() - told;
            long n = MapStore.lands(ns).stream().filter(l -> l.key().matches("(world|site|field|gate|portal):.*")).count();
            if (began == 0 && age > 6000) told = 0;
            else if (n > 0) {
                String line = n + " places are on your map now.";
                int tw = font.width(line), lx = x + (w - tw) / 2;
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                Paper.slip(g, lx - 8, y + 6, tw + 16, 19, 1);
                g.drawString(font, line, lx, y + 12, Paper.INK, false);
                g.pose().popPose();
            }
        }
        foot(g, mx, my);
        side(g, mx, my);
        if (naming != null) {
            // Beside its pin, wherever that is moved.
            if (fresh() instanceof MapStore.Pin p) chosen = p.key();
            naming.setPosition(Mth.clamp(Math.round(sx(pinX)) + 10, x + 2, Math.max(x + 2, x + w - 132)) + 5, Mth.clamp(Math.round(sy(pinZ)) - 16, y + 2, y + h - 19) + 4);
        }
        for (var c : children()) if (c instanceof net.minecraft.client.gui.components.Renderable r) r.render(g, mx, my, partial);
        if (hover != null && naming == null) Paper.tooltip(g, hover.note, point.isEmpty() ? mx : (int) hover.x, point.isEmpty() ? my : (int) hover.y);
    }

    // ---------------------------------------------------------------- the sheet

    private Mark drawMarks(GuiGraphics g, int mx, int my, float partial) {
        boolean here = ns.equals(UiClient.here());
        UiClient.Target target = UiClient.target();
        // Far out there are many, so they are smaller.
        float near = (float) Mth.clamp(zoom / .3, .62, 1);
        for (MapStore.Land l : MapStore.lands(ns)) {
            float grown = grown(l.key()), px = sx(l.x()), py = sy(l.z()), size = l.size() * grown * (l.key().matches("(world|field|gate):.*") ? near : 1);
            if (grown == 0 || px < x - 20 || px > x + w + 20 || py < y - 20 || py > y + h + 20) continue;
            boolean lamp = l.key().startsWith("lamp:"), heard = l.icon().equals("question"), lit = lamp && !l.dark();
            String key = lamp ? l.key().substring(5) : "";
            if (heard) ring(g, px, py, Math.max(9, (float) (56 * zoom)));
            if (lit) Paper.glow(g, px, py, size * .9f, 0x90FFD27A);
            Paper.icon(g, l.icon(), px - size / 2, py - size / 2, size, l.dark() ? 0xB0707070 : heard ? 0xC0FFFFFF : 0xFFFFFFFF);
            if (l.done()) Paper.icon(g, "check", px + 1, py + 1, Math.max(6, size * .6f), 0xFFFFFFFF);
            if (lamp ? travels() && lit : !l.key().matches("(arrival|portal):.*")) label(g, l.name(), px, py + size / 2 + (goal(l.key()) ? 5 : 1), l.done() ? Paper.GREEN : heard ? Paper.FAINT : Paper.INK, l.key().startsWith("site:") || l.icon().equals("crown") || l.icon().equals("city") ? 1 : l.icon().equals("door") ? 2 : l.icon().equals("gate") ? 3 : 4);
            List<String> note = new ArrayList<>(List.of(l.name()));
            note.addAll(l.note());
            if (travels() && lamp) note.add(!lit ? "You can't get there yet." : key.equals(from) ? "You are here." : "Click: go there");
            else note.addAll(tips(here, l.key(), l.x(), l.z()));
            marks.add(new Mark(px, py, size / 2 + 1, note, new MapStore.Goal(l.key(), l.name(), ns, l.x(), l.y(), l.z(), l.icon(), 0), lit ? key : ""));
        }
        for (MapStore.Land l : MapStore.people(ns)) {
            float px = sx(l.x()), py = sy(l.z());
            Next.news(g, px, py, 7);
            label(g, l.name(), px, py + (goal(l.key()) ? 13 : 10), Paper.BLUE, 0);
            List<String> note = new ArrayList<>(List.of(l.name()));
            note.addAll(l.note());
            note.addAll(tips(here, l.key(), l.x(), l.z()));
            marks.add(new Mark(px, py, 9, note, new MapStore.Goal(l.key(), l.name(), ns, l.x(), l.y(), l.z(), "person", 0), ""));
        }
        CompoundTag death = Keeper.local.getCompound("travel").getCompound("death");
        if (death.getString("ns").equals(ns)) {
            float px = sx(UiClient.side(ns, death.getInt("x"))), py = sy(death.getInt("z"));
            Paper.icon(g, "skull", px - 6, py - 6, 12, 0xFFFFFFFF);
            List<String> note = new ArrayList<>(List.of("You died here", "The pin goes once you're back there."));
            if (here) note.add(far(death.getInt("x"), death.getInt("z")));
            marks.add(new Mark(px, py, 7, note, null, ""));
        }
        // Ask the Way: somebody pointed somewhere.
        CompoundTag search = Keeper.local.getCompound("search");
        String about = search.getString("id");
        if (search.contains("x") && !Keeper.local.getCompound("ui_found").contains(about) && (about.contains(":") ? about.substring(0, about.indexOf(':')) : UiClient.here()).equals(ns)) {
            int wx = search.getInt("x"), wz = search.getInt("z");
            float px = sx(wx), py = sy(wz);
            ring(g, px, py, Math.max(9, (float) (search.getInt("r") * zoom)));
            Paper.icon(g, "eye", px - 6, py - 6, 12, 0xD0FFFFFF);
            List<String> note = tips(here, "way:" + about, wx, wz, "Somebody showed you the way", "Something lies in this circle.");
            marks.add(new Mark(px, py, 9, note, new MapStore.Goal("way:" + about, "Where they pointed", ns, wx, minecraft.player.getBlockY(), wz, "eye", 0), ""));
        }
        for (MapStore.Pin p : MapStore.pins) {
            if (!p.ns().equals(ns)) continue;
            int wx = UiClient.side(ns, p.x());
            float px = sx(wx), py = sy(p.z());
            Paper.icon(g, "pin", px - 7, py - 14, 14, 0xFFFFFFFF);
            dot(g, px, py - 9, p);
            label(g, p.name(), px, py + (goal(p.key()) ? 5 : 1), Paper.INK, 0);
            List<String> note = tips(here, p.key(), wx, p.z(), p.name());
            if (!p.from().isEmpty()) note.add(1, "From " + p.from());
            note.add("Right click: remove");
            marks.add(new Mark(px, py - 7, 8, note, new MapStore.Goal(p.key(), p.name(), ns, p.x(), p.y(), p.z(), "pin", p.rgb()), ""));
        }
        if (target != null && target.ns().equals(ns)) {
            float px = sx(target.x()), py = sy(target.z());
            if (!edge(g, px, py)) {
                pulse(g, px, py, Paper.RED);
                Paper.icon(g, "quest", px - 7, py - 7, 14, 0xFFFFFFFF);
            }
            List<String> note = new ArrayList<>(List.of("Your quest", target.name()));
            if (here) note.add(far(target.x(), target.z()));
            if (MapStore.goal != null && !travels()) note.add("Click: follow the quest again");
            marks.add(new Mark(px, py, 7, note, new MapStore.Goal("", target.name(), ns, 0, 0, 0, "quest", 0), ""));
        }
        MapStore.Goal goal = MapStore.goal;
        if (goal != null && goal.ns().equals(ns)) {
            int wx = UiClient.side(ns, goal.x());
            float px = sx(wx), py = sy(goal.z());
            // The next dungeon of a kind can be another one by now.
            if (marks.stream().noneMatch(m -> m.spot != null && m.spot.key().equals(goal.key()))) {
                Paper.icon(g, "flag", px - 7, py - 7, 14, 0xFFFFFFFF);
                label(g, goal.name(), px, py + 8, Paper.INK, 0);
                marks.add(new Mark(px, py, 8, tips(here, goal.key(), wx, goal.z(), goal.name()), goal, ""));
            }
            if (!edge(g, px, py)) pulse(g, px, goal.key().startsWith("pin:") ? py - 7 : py, goal.rgb());
        }
        for (var e : UiClient.others) {
            JsonObject o = e.getAsJsonObject();
            if (!Content.str(o, "ns", "").equals(ns) || Content.str(o, "id", "").equals(minecraft.player.getUUID().toString())) continue;
            float px = sx(Content.num(o, "x", 0)), py = sy(Content.num(o, "z", 0));
            UUID id;
            try {
                id = UUID.fromString(Content.str(o, "id", ""));
            } catch (IllegalArgumentException bad) {
                continue;
            }
            var info = minecraft.getConnection() == null ? null : minecraft.getConnection().getPlayerInfo(id);
            g.fill((int) px - 5, (int) py - 5, (int) px + 5, (int) py + 5, Paper.INK);
            PlayerFaceRenderer.draw(g, info == null ? DefaultPlayerSkin.get(id) : info.getSkin(), (int) px - 4, (int) py - 4, 8);
            label(g, Content.str(o, "name", ""), px, py + 6, Paper.BLUE, 0);
        }
        words.sort(java.util.Comparator.comparingInt(Word::rank));
        words.forEach(o -> write(g, o));
        if (here) {
            g.pose().pushPose();
            g.pose().translate(sx(minecraft.player.getX()), sy(minecraft.player.getZ()), 0);
            g.pose().mulPose(Axis.ZP.rotationDegrees(minecraft.player.getViewYRot(partial) + 180));
            Paper.icon(g, "player", -7, -7, 14, 0xFFFFFFFF);
            g.pose().popPose();
        }
        if (!point.isEmpty()) return marks.stream().filter(m -> m.spot != null && m.spot.key().startsWith(point)).min(java.util.Comparator.comparingDouble(m -> Math.hypot(m.x - x - w / 2., m.y - y - h / 2.))).orElse(null);
        if (mx < x || mx >= x + w || my < y || my >= y + h) return null;
        Mark best = null;
        for (Mark m : marks) if (Math.hypot(m.x - mx, m.y - my) < m.r + 2 && (best == null || Math.hypot(m.x - mx, m.y - my) < Math.hypot(best.x - mx, best.y - my))) best = m;
        return best;
    }

    private List<String> tips(boolean here, String key, int wx, int wz, String... first) {
        List<String> out = new ArrayList<>(List.of(first));
        if (here) out.add(far(wx, wz));
        if (!travels()) out.add(key.startsWith("pin:") ? "Click: navigate, color, share" : goal(key) ? "Click: stop navigating" : "Click: navigate here");
        return out;
    }

    private static void pulse(GuiGraphics g, float px, float py, int rgb) {
        float beat = (System.currentTimeMillis() % 1400) / 1400f;
        circle(g, px, py, 7 + beat * 9, (int) ((1 - beat) * 230) << 24 | rgb & 0xFFFFFF, 1);
        circle(g, px, py, 10, 0xFF000000 | rgb, 1);
    }

    private void dot(GuiGraphics g, float px, float py, MapStore.Pin p) {
        int x0 = Math.round(px) - 2, y0 = Math.round(py) - 2, r = p == chosen() ? 2 : 1;
        g.fill(x0 - r, y0 - r, x0 + 4 + r, y0 + 4 + r, r > 1 ? Paper.RED : Paper.INK);
        g.fill(x0, y0, x0 + 4, y0 + 4, 0xFF000000 | p.rgb());
    }

    /** Names step aside for names that are already there. */
    private void label(GuiGraphics g, String text, float px, float py, int color, int rank) {
        if (text.isEmpty() || rank > 1 && zoom < .2) return;
        words.add(new Word(text, px, py, color, rank));
    }

    private void write(GuiGraphics g, Word o) {
        String text = o.text;
        float px = o.x, py = o.y;
        int color = o.color;
        // A name at the edge moves in as far as its place is still on the sheet.
        int tw = font.width(text), lx = Math.round(px - tw / 2f), ly = Math.round(py);
        if (px < x || px >= x + w || py < y || py >= y + h + 8) return;
        lx = Mth.clamp(lx, x + 4, Math.max(x + 4, x + w - tw - 4));
        // The three buttons lie in the corner.
        if (lx + tw > x + w - 24 && ly > y + h - 70) lx = x + w - 26 - tw;
        if (!free(lx, ly, tw, px, py)) {
            // Above its own sign, when there is something below it.
            Mark own = null;
            for (Mark m : marks) if (Math.abs(m.x - px) < 1 && m.y < py && m.y > py - m.r - 14) own = m;
            int up = own == null ? ly : Math.round(own.y - own.r) - 9;
            if (own != null && free(lx, up, tw, px, py)) ly = up;
            else if (o.rank > 1) return;
            else {
                ly = Math.min(ly, y + h - 11);
                for (int[] r : labels) if (lx < r[0] + r[2] && lx + tw > r[0] && ly < r[1] + 9 && ly + 9 > r[1]) return;
            }
        }
        labels.add(new int[]{lx, ly, tw});
        g.fill(lx - 2, ly - 1, lx + tw + 1, ly + 9, 0xB8F5F0E4);
        g.drawString(font, text, lx, ly, color, false);
    }

    /** Whether a name fits here without lying on another one or on somebody else's sign. px, py: where its own hangs. */
    private boolean free(int lx, int ly, int tw, float px, float py) {
        if (ly < y + 2 || ly > y + h - 11) return false;
        for (int[] r : labels) if (lx < r[0] + r[2] && lx + tw > r[0] && ly < r[1] + 9 && ly + 9 > r[1]) return false;
        for (Mark m : marks) if (!(Math.abs(m.x - px) < 1 && m.y < py && m.y > py - m.r - 14) && m.x + m.r * .6 > lx && m.x - m.r * .6 < lx + tw && m.y + m.r * .6 > ly && m.y - m.r * .6 < ly + 9) return false;
        return true;
    }

    private void ring(GuiGraphics g, float px, float py, float r) {
        int n = Math.max(18, (int) (r * 1.6f)) / 2 * 2;
        for (int i = 0; i < n; i++) {
            if (i % 3 == 2) continue;
            double a = i * Math.PI * 2 / n;
            int dx = Math.round(px + (float) Math.cos(a) * r), dy = Math.round(py + (float) Math.sin(a) * r);
            g.fill(dx, dy, dx + 2, dy + 1, 0xC0B5402F);
        }
    }

    private static void circle(GuiGraphics g, float px, float py, float r, int color, int thick) {
        int n = (int) (r * 7);
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            int dx = Math.round(px + (float) Math.cos(a) * r), dy = Math.round(py + (float) Math.sin(a) * r);
            g.fill(dx, dy, dx + thick, dy + thick, color);
        }
    }

    /** A target off the sheet becomes an arrow at its border. */
    private boolean edge(GuiGraphics g, float px, float py) {
        if (px > x + 4 && px < x + w - 4 && py > y + 4 && py < y + h - 4) return false;
        g.pose().pushPose();
        g.pose().translate(Mth.clamp(px, x + 11, x + w - 11), Mth.clamp(py, y + 11, y + h - 11), 0);
        g.pose().mulPose(Axis.ZP.rotation((float) (Math.atan2(py - (y + h / 2f), px - (x + w / 2f)) + Math.PI / 2)));
        Paper.icon(g, "arrow", -7, -7, 14, 0xFFFFFFFF);
        g.pose().popPose();
        return true;
    }

    private String far(int wx, int wz) {
        if (minecraft.player == null) return "";
        double dx = wx - minecraft.player.getX(), dz = wz - minecraft.player.getZ();
        return Math.round(Math.hypot(dx, dz)) + " m " + bearing(dx, dz);
    }

    static String bearing(double dx, double dz) {
        String[] names = {"north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"};
        return names[Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(dx, -dz)) / 45), 8)];
    }

    // ---------------------------------------------------------------- around it

    private void foot(GuiGraphics g, int mx, int my) {
        int fy = height - 21;
        String scale = Math.round(40 / zoom) + " m";
        int room = w - 56 - font.width(scale);
        if (naming != null) {
            Paper.line(g, "Enter: this name. Esc: keep the pin as it is.", 18, fy, w, Paper.FAINT);
            return;
        }
        if (!tip.isEmpty()) {
            Paper.icon(g, "gear", 16, fy - 2, 12, 0xFFFFFFFF);
            Paper.line(g, tip, 31, fy, w - 20, Paper.INK);
            return;
        }
        if (picked() instanceof Mark m && !travels()) {
            MapStore.Pin p = chosen();
            if (p != null) g.fill(18, fy - 1, 27, fy + 8, 0xFF000000 | p.rgb());
            else Paper.icon(g, m.spot.icon(), 16, fy - 2, 12, 0xFFFFFFFF);
            int free = w - 15 - (p == null ? 56 : 179);
            if (free > 40) Paper.line(g, m.spot.name(), 31, fy, free, Paper.INK);
            return;
        }
        if (mx >= x && mx < x + w && my >= y && my < y + h) {
            long wx = Math.round(cx + (mx - x - w / 2.0) / zoom), wz = Math.round(cz + (my - y - h / 2.0) / zoom);
            Paper.line(g, travels() ? "Friends and animals beside you come along" : wx + ", " + wz + "   Right click: set a pin", 18, fy, room, Paper.FAINT);
        } else if (ns.equals(UiClient.here())) {
            Paper.line(g, "Arrival: " + far(Content.integer(map(), "x", 0), Content.integer(map(), "z", 0)), 18, fy, room, Paper.FAINT);
        }
        int right = x + w - 4;
        g.fill(right - 40, fy + 6, right, fy + 7, Paper.INK);
        g.fill(right - 40, fy + 3, right - 39, fy + 9, Paper.INK);
        g.fill(right - 1, fy + 3, right, fy + 9, Paper.INK);
        g.drawString(font, scale, right - 44 - font.width(scale), fy, Paper.INK, false);
    }

    private void side(GuiGraphics g, int mx, int my) {
        int sx = list.x;
        rows.clear();
        String count;
        if (travels()) {
            lampRows();
            count = rows.size() + " lit";
        } else {
            List<JsonObject> all = Content.objects(map(), "sites").stream().sorted((a, b) -> Boolean.compare(Content.flag(b, "found", false), Content.flag(a, "found", false))).toList();
            for (JsonObject r : all) {
                boolean known = Content.flag(r, "found", false);
                rows.add(new Row(known ? Atlas.icon(ns, r) : "question", 0xFFFFFFFF, Content.str(r, "name", ""), UiClient.beaten(r) ? Paper.GREEN : known ? Paper.INK : Paper.FAINT, ns, Content.integer(r, "x", 0), Content.integer(r, "z", 0), "", "site:" + Content.str(r, "id", "")));
            }
            count = all.stream().filter(r -> Content.flag(r, "found", false)).count() + " found";
            for (JsonObject d : MapStore.places(ns)) {
                String name = Content.str(d, "name", "");
                if (rows.stream().noneMatch(r -> r.name.equals(name))) rows.add(new Row(MapStore.icon(d), 0xFFFFFFFF, name, Content.flag(d, "done", false) ? Paper.GREEN : Paper.INK, ns, UiClient.side(ns, Content.integer(d, "x", 0)), Content.integer(d, "z", 0), "", "world:" + ns + "/" + Content.str(d, "id", "") + "@" + Content.integer(d, "x", 0) + "," + Content.integer(d, "z", 0)));
            }
            if (!MapStore.places(ns).isEmpty()) count = rows.size() + "";
        }
        Paper.letters(g, travels() ? "Lamps" : "Places", sx, 34, 8, Paper.BLUE);
        g.drawString(font, count, sx + SIDE - 4 - font.width(count), 35, Paper.FAINT, false);
        list.content = rows.size() * 13;
        list.begin(g);
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            int ry = list.y + i * 13 - list.offset();
            if (list.over(mx, my) && my >= ry && my < ry + 13) g.fill(sx, ry, sx + SIDE - 8, ry + 12, 0x302F5D8C);
            Paper.icon(g, r.icon, sx, ry, 12, r.tint);
            Paper.line(g, r.name, sx + 15, ry + 2, SIDE - 24, r.color);
        }
        if (rows.isEmpty()) Paper.text(g, travels() ? "No other lamp is lit yet. Light the dark ones with a torch." : "Nothing yet. Walk, and it draws itself.", sx, list.y + 2, SIDE - 10, Paper.FAINT);
        list.end(g);
        int ly = height - 104;
        g.fill(sx, ly - 5, sx + SIDE - 4, ly - 4, 0x602F5D8C);
        String[][] legend = {{"player", "You"}, {"quest", "Your quest"}, {"pin", "Your pins"}, {"lamp", "Waystation"}, {"check", "Beaten"}, {"question", "Only heard of"}};
        for (int i = 0; i < legend.length; i++) {
            Paper.icon(g, legend[i][0], sx, ly + i * 14 - 1, 11, 0xFFFFFFFF);
            Paper.line(g, legend[i][1], sx + 15, ly + i * 14 + 1, SIDE - 18, Paper.INK);
        }
    }

    /** Every lit lamp one can go to from here, this world first, then the towns of the others. */
    private void lampRows() {
        String here = UiClient.here();
        for (boolean abroad : new boolean[]{false, true}) for (CompoundTag l : TravelClient.lamps) {
            boolean other = !l.getString("ns").equals(here);
            if (other != abroad || !l.getBoolean("lit") || l.getString("key").equals(from) || other && !(big && l.getBoolean("big"))) continue;
            rows.add(new Row("lamp", 0xFFFFFFFF, other ? UiClient.worldName(l.getString("ns")) : l.getString("n"), other ? Paper.BLUE : Paper.INK, l.getString("ns"), l.getInt("x"), l.getInt("z"), l.getString("key"), ""));
        }
    }

    // ---------------------------------------------------------------- hands

    private Mark at(double mx, double my) {
        Mark best = null;
        for (Mark m : marks) if (m.spot != null && Math.hypot(m.x - mx, m.y - my) < m.r + 2 && (best == null || Math.hypot(m.x - mx, m.y - my) < Math.hypot(best.x - mx, best.y - my))) best = m;
        return best;
    }

    private boolean onSheet(double mx, double my) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (naming != null && !naming.isMouseOver(mx, my)) named(true);
        if (super.mouseClicked(mx, my, button)) return true;
        began = 0;
        tip = "";
        downX = mx;
        downY = my;
        dragged = false;
        if (list.over(mx, my)) {
            int i = (int) (my - list.y + list.offset()) / 13;
            if (i >= 0 && i < rows.size()) {
                Row r = rows.get(i);
                if (!r.lamp.isEmpty()) go(r.lamp);
                cx = r.x;
                cz = r.z;
                chosen = r.key;
                return true;
            }
        }
        if (button != 1 || !onSheet(mx, my)) return onSheet(mx, my);
        if (travels()) return true;
        if (at(mx, my) instanceof Mark m && m.spot.key().startsWith("pin:")) {
            chosen = m.spot.key();
            pin("drop", "");
        } else set((int) Math.round(cx + (mx - x - w / 2.0) / zoom), (int) Math.round(cz + (my - y - h / 2.0) / zoom));
        return true;
    }

    /** A pin, there at once with the name of the place it is at, or "Pin 3". A better name can follow. */
    private void set(int wx, int wz) {
        boolean near = ns.equals(UiClient.here()) && minecraft.level.hasChunk(wx >> 4, wz >> 4);
        CompoundTag t = new CompoundTag();
        double reach = Math.max(32, 9 / zoom);
        for (MapStore.Land l : MapStore.lands(ns)) {
            double far = Math.hypot(l.x() - wx, l.z() - wz);
            if (far >= reach || l.key().startsWith("arrival:")) continue;
            reach = far;
            t.putString("n", l.name());
        }
        t.putString("ns", ns);
        t.putInt("x", wx);
        t.putInt("y", near ? minecraft.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, wx, wz) : minecraft.player.getBlockY());
        t.putInt("z", wz);
        TravelClient.ask("pin", t);
        minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, 1.2f));
        // Without room for another pin there is nothing to name.
        if (MapStore.pins.size() >= Pins.KEPT) return;
        pinX = wx;
        pinZ = wz;
        naming = addRenderableWidget(Paper.field(0, 0, 130, 17, "Name it, or press Esc"));
        naming.setMaxLength(24);
        setFocused(naming);
    }

    /** The pin that was just set, as soon as the server has it. */
    private MapStore.Pin fresh() {
        for (MapStore.Pin p : MapStore.pins) if (p.ns().equals(ns) && p.x() == pinX && p.z() == pinZ) return p;
        return null;
    }

    private void named(boolean take) {
        String name = naming.getValue().trim();
        removeWidget(naming);
        naming = null;
        setFocused(null);
        if (!(fresh() instanceof MapStore.Pin p)) return;
        chosen = p.key();
        if (take && !name.isEmpty()) pin("call", name);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (button == 0 && !dragged && onSheet(mx, my) && Math.hypot(mx - downX, my - downY) < 4 && getChildAt(mx, my).isEmpty()) {
            Mark m = at(mx, my);
            chosen = "";
            if (m != null && travels()) {
                if (!m.lamp.isEmpty() && !m.lamp.equals(from)) go(m.lamp);
            } else if (m != null) {
                chosen = m.spot.key();
                if (chosen.isEmpty()) TravelClient.goal(null);
                else if (chosen() == null) TravelClient.goal(m.spot);
                minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, 1.2f));
            }
        }
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (!onSheet(downX, downY)) return super.mouseDragged(mx, my, button, dx, dy);
        if (Math.hypot(mx - downX, my - downY) > 3) dragged = true;
        cx -= dx / zoom;
        cz -= dy / zoom;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (list.wheel(mx, my, sy)) return true;
        wantZoom = (float) Mth.clamp(wantZoom * Math.pow(1.35, sy), LEAST, 2);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (naming != null) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_ESCAPE) {
                named(key != GLFW.GLFW_KEY_ESCAPE);
                return true;
            }
            return naming.keyPressed(key, scan, modifiers) || true;
        }
        // The delete key of a Mac is what others call backspace.
        if ((key == GLFW.GLFW_KEY_D || key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE) && chosen() != null && !travels()) {
            pin("drop", "");
            chosen = "";
            return true;
        }
        if (UiClient.MAP.matches(key, scan)) {
            onClose();
            return true;
        }
        if (UiClient.JOURNAL.matches(key, scan)) {
            minecraft.setScreen(new JournalScreen());
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void removed() {
        if (before > 0) zoom = before;
        MapStore.saveTiles();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
