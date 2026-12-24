package dev.worldkeepers.client.ui;

import com.google.gson.JsonObject;
import com.mojang.math.Axis;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.travel.TravelClient;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Keeper;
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
import java.util.List;
import java.util.UUID;

/** One drawn sheet per world. Opened at a lit lamp or with the Travel Stone, a click on a lit lamp goes there. */
public final class MapScreen extends Screen {
    private static final int SIDE = 108;
    private static double zoom = .5;

    /** What a click makes a pin of. auto: which mark of the map it is. */
    private record Spot(String auto, String name, int x, int y, int z) {}

    /** Something on the sheet that can be pointed at. lamp: the key of a lit Waystation. */
    private record Mark(float x, float y, float r, List<String> note, Spot spot, MapStore.Pin pin, String lamp) {}

    /** One line of the list at the side. */
    private record Row(String icon, int tint, String name, int color, String ns, int x, int z, String lamp) {}

    private final List<Mark> marks = new ArrayList<>();
    private final List<int[]> labels = new ArrayList<>();
    private final Paper.Scroll list = new Paper.Scroll();
    private final List<Row> rows = new ArrayList<>();
    /** The lamp one travels from, "stone" for the Travel Stone, or "" when one only looks. */
    private final String from;
    private final boolean big;
    /** The pin whose buttons are shown: its number, or the mark it is just being made from. */
    private int chosen;
    private String wanted = "";
    private final List<Button> tools = new ArrayList<>();
    private Button light;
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
        list.place(sx, 50, SIDE - 4, Math.max(30, height - 50 - 112));
        if (worlds().size() > 1) {
            addRenderableWidget(Paper.button("<", 14, 12, 14, 14, () -> turn(-1)));
            addRenderableWidget(Paper.button(">", 30, 12, 14, 14, () -> turn(1)));
        }
        addRenderableWidget(Paper.button("player", "", "Back to me", x + w - 20, y + h - 20, 17, 17, this::home));
        addRenderableWidget(Paper.button("+", x + w - 20, y + h - 58, 17, 17, () -> wantZoom = Math.min(2, wantZoom * 2)));
        addRenderableWidget(Paper.button("-", x + w - 20, y + h - 39, 17, 17, () -> wantZoom = Math.max(.125f, wantZoom / 2)));
        naming = null;
        tools.clear();
        int right = x + w, by = height - 26;
        tools.add(light = Paper.button("Light", right - 156, by, 34, 17, () -> pin("on")));
        tools.add(Paper.button("Color", right - 120, by, 36, 17, () -> pin("color")));
        tools.add(Paper.button("Share", right - 82, by, 36, 17, () -> pin("share")));
        tools.add(Paper.button("Remove", right - 44, by, 44, 17, () -> pin("drop")));
        light.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("The beam of light in the world, on or off")));
        tools.get(2).setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal("Your friends get this pin too")));
        tools.forEach(this::addRenderableWidget);
    }

    /** As if this pin was clicked. */
    public void choose(int pin) {
        chosen = pin;
    }

    /** The chosen pin, or null. */
    private MapStore.Pin chosen() {
        for (MapStore.Pin p : MapStore.pins) if (p.id() == chosen && chosen > 0 || !wanted.isEmpty() && p.auto().equals(wanted)) return p;
        return null;
    }

    private void pin(String what) {
        MapStore.Pin p = chosen();
        if (p == null) return;
        CompoundTag t = new CompoundTag();
        t.putInt("i", p.id());
        TravelClient.ask(what, t);
    }

    /** The pin of a mark of the map, or null. */
    private static MapStore.Pin of(Spot s) {
        for (MapStore.Pin p : MapStore.pins) if (s != null && !s.auto.isEmpty() && p.auto().equals(s.auto)) return p;
        return null;
    }

    private void add(String name, String auto, int wx, int wy, int wz) {
        CompoundTag t = new CompoundTag();
        t.putString("n", name.length() > 24 ? name.substring(0, 24) : name);
        t.putString("ns", ns);
        t.putString("auto", auto);
        t.putInt("x", wx);
        t.putInt("y", wy);
        t.putInt("z", wz);
        TravelClient.ask("pin", t);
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
        MapStore.Pin picked = naming == null && !travels() ? chosen() : null;
        tools.forEach(b -> b.visible = picked != null);
        if (picked != null) light.setMessage(Component.literal(picked.on() ? "Off" : "On"));
        Paper.letters(g, name, worlds().size() > 1 ? 52 : 18, 14, 11, Paper.INK);
        Paper.sheet(g, x, y, w, h, (float) (cx * zoom), (float) (cz * zoom));
        g.enableScissor(x, y, x + w, y + h);
        MapStore.show(g, ns, cx, cz, zoom, x, y, w, h);
        marks.clear();
        labels.clear();
        Mark hover = drawMarks(g, mx, my, partial);
        g.disableScissor();
        Paper.frame(g, x - 3, y - 3, w + 6, h + 6);
        foot(g, mx, my);
        side(g, mx, my);
        for (var c : children()) if (c instanceof net.minecraft.client.gui.components.Renderable r) r.render(g, mx, my, partial);
        if (hover != null && naming == null) Paper.tooltip(g, hover.note, mx, my);
    }

    // ---------------------------------------------------------------- the sheet

    private Mark drawMarks(GuiGraphics g, int mx, int my, float partial) {
        JsonObject map = map();
        boolean here = ns.equals(UiClient.here());
        UiClient.Target target = UiClient.target();
        int ax = UiClient.side(ns, Content.integer(map, "x", 0)), az = Content.integer(map, "z", 0);
        Paper.icon(g, "bench", sx(ax) - 6, sy(az) - 6, 12, 0xFFFFFFFF);
        marks.add(new Mark(sx(ax), sy(az), 6, tips(here, ax, az, "Where you arrived"), new Spot("arrival:" + ns, "Arrival", ax, minecraft.player.getBlockY(), az), null, ""));
        for (JsonObject s : Content.objects(map, "sites")) {
            int wx = UiClient.side(ns, Content.integer(s, "x", 0)), wz = Content.integer(s, "z", 0);
            float px = sx(wx), py = sy(wz);
            String name = Content.str(s, "name", ""), hint = Content.str(s, "hint", "");
            boolean found = Content.flag(s, "found", false), beaten = UiClient.beaten(s);
            List<String> note = new ArrayList<>(List.of(name));
            if (!hint.isEmpty()) note.add(hint);
            if (found) {
                float size = 16;
                Paper.icon(g, Content.str(s, "icon", "tower"), px - 8, py - 8, size, 0xFFFFFFFF);
                if (beaten) Paper.icon(g, "check", px + 1, py + 1, 9, 0xFFFFFFFF);
                label(g, name, px, py + 9, beaten ? Paper.GREEN : Paper.INK);
                if (!Content.strings(s, "bosses").isEmpty()) note.add(beaten ? "Beaten. The arena stone lets you try again." : "Something large lives here.");
                if (Content.flag(s, "safe", false)) note.add("Safe ground.");
            } else {
                float r = (float) (56 * zoom);
                ring(g, px, py, Math.max(9, r));
                Paper.icon(g, "question", px - 6, py - 6, 12, 0xC0FFFFFF);
                label(g, name, px, py + 8, Paper.FAINT);
                note.add("Heard of. Somewhere in this circle.");
            }
            note.addAll(tips(here, wx, wz));
            marks.add(new Mark(px, py, 9, note, new Spot("site:" + Content.str(s, "id", ""), name, wx, Content.integer(s, "y", 64), wz), null, ""));
        }
        // The crafted map of a world knows the next dungeon of each kind and the last boss.
        for (JsonObject d : places()) {
            int x0 = Content.integer(d, "x", 0), wx = UiClient.side(ns, x0), wz = Content.integer(d, "z", 0), count = Content.integer(d, "count", 0);
            if (marks.stream().anyMatch(m -> m.spot != null && m.spot.auto.startsWith("site:") && Math.hypot(m.spot.x - wx, m.spot.z - wz) < 40)) continue;
            float px = sx(wx), py = sy(wz);
            boolean done = Content.flag(d, "done", false);
            String name = Content.str(d, "name", "");
            Paper.icon(g, icon(d), px - 7, py - 7, 14, 0xFFFFFFFF);
            if (done) Paper.icon(g, "check", px + 1, py + 1, 9, 0xFFFFFFFF);
            label(g, name, px, py + 8, done ? Paper.GREEN : Paper.INK);
            List<String> note = tips(here, wx, wz, name);
            if (count > 0) note.add(1, "You cleared " + count + " of these.");
            marks.add(new Mark(px, py, 8, note, new Spot("world:" + ns + "/" + Content.str(d, "id", "") + "@" + x0 + "," + wz, name, wx, Content.integer(d, "y", 64), wz), null, ""));
        }
        // Dungeons that stand many times in a world, each one this player has found.
        for (Tag o : Keeper.local.getCompound("travel").getList("found", Tag.TAG_COMPOUND)) {
            CompoundTag d = (CompoundTag) o;
            if (!d.getString("ns").equals(ns)) continue;
            int wx = UiClient.side(ns, d.getInt("x")), wz = d.getInt("z");
            float px = sx(wx), py = sy(wz);
            if (marks.stream().anyMatch(m -> m.spot != null && m.spot.auto.matches("(site|world):.*") && Math.hypot(m.spot.x - wx, m.spot.z - wz) < 40)) continue;
            boolean won = d.getBoolean("won");
            Paper.icon(g, "door", px - 7, py - 7, 14, 0xFFFFFFFF);
            if (won) Paper.icon(g, "check", px + 1, py + 1, 9, 0xFFFFFFFF);
            label(g, d.getString("n"), px, py + 8, won ? Paper.GREEN : Paper.INK);
            List<String> note = tips(here, wx, wz, d.getString("n"));
            if (won) note.add(1, "You beat this one.");
            marks.add(new Mark(px, py, 8, note, new Spot("found:" + d.getString("id") + "@" + d.getInt("x") + "," + wz, d.getString("n"), wx, d.getInt("y"), wz), null, ""));
        }
        for (TravelClient.Portal o : TravelClient.portals()) {
            if (!o.ns().equals(ns)) continue;
            int wx = UiClient.side(ns, o.x());
            Paper.icon(g, "gate", sx(wx) - 7, sy(o.z()) - 7, 14, 0xFFFFFFFF);
            marks.add(new Mark(sx(wx), sy(o.z()), 8, tips(here, wx, o.z(), o.name()), new Spot("portal:" + ns + ":" + o.x() + "," + o.z(), o.name(), wx, o.y(), o.z()), null, ""));
        }
        for (CompoundTag l : TravelClient.lamps) {
            if (!l.getString("ns").equals(ns)) continue;
            boolean lit = l.getBoolean("lit");
            int wx = UiClient.side(ns, l.getInt("x")), wz = l.getInt("z");
            float px = sx(wx), py = sy(wz), size = l.getBoolean("big") ? 15 : 12;
            if (lit) Paper.glow(g, px, py, size * .9f, 0x90FFD27A);
            Paper.icon(g, "lamp", px - size / 2, py - size / 2, size, lit ? 0xFFFFFFFF : 0xB0707070);
            if (travels() && lit) label(g, l.getString("n"), px, py + size / 2 + 1, Paper.INK);
            List<String> note = new ArrayList<>(List.of(l.getString("n"), !lit ? "Dark. Light it with a torch." : l.getBoolean("home") ? "The Home Lamp of " + l.getString("by") + "." : "A lit Waystation."));
            if (travels()) note.add(!lit ? "You can't get there yet." : l.getString("key").equals(from) ? "You are here." : "Click: go there");
            else note.addAll(tips(here, wx, wz));
            marks.add(new Mark(px, py, 8, note, new Spot("lamp:" + l.getString("key"), l.getString("n"), wx, l.getInt("y"), wz), null, lit ? l.getString("key") : ""));
        }
        CompoundTag death = Keeper.local.getCompound("travel").getCompound("death");
        if (death.getString("ns").equals(ns)) {
            float px = sx(UiClient.side(ns, death.getInt("x"))), py = sy(death.getInt("z"));
            Paper.icon(g, "skull", px - 6, py - 6, 12, 0xFFFFFFFF);
            List<String> note = new ArrayList<>(List.of("You died here", "The pin goes once you're back there."));
            if (here) note.add(far(death.getInt("x"), death.getInt("z")));
            marks.add(new Mark(px, py, 7, note, null, null, ""));
        }
        // Ask the Way: somebody pointed somewhere.
        CompoundTag search = Keeper.local.getCompound("search");
        String about = search.getString("id");
        if (search.contains("x") && !Keeper.local.getCompound("ui_found").contains(about) && (about.contains(":") ? about.substring(0, about.indexOf(':')) : UiClient.here()).equals(ns)) {
            int wx = search.getInt("x"), wz = search.getInt("z");
            float px = sx(wx), py = sy(wz);
            ring(g, px, py, Math.max(9, (float) (search.getInt("r") * zoom)));
            Paper.icon(g, "eye", px - 6, py - 6, 12, 0xD0FFFFFF);
            List<String> note = tips(here, wx, wz, "Somebody showed you the way", "Something lies in this circle.");
            marks.add(new Mark(px, py, 9, note, new Spot("way:" + about, "Where they pointed", wx, minecraft.player.getBlockY(), wz), null, ""));
        }
        // A mark that has a beam gets a dot in the color of the beam.
        for (Mark m : marks) if (of(m.spot) instanceof MapStore.Pin p) dot(g, m.x + 6, m.y - 7, p);
        for (MapStore.Pin p : MapStore.pins) {
            if (!p.ns().equals(ns) || !p.auto().isEmpty() && marks.stream().anyMatch(m -> m.spot != null && m.spot.auto.equals(p.auto()))) continue;
            int wx = UiClient.side(ns, p.x());
            float px = sx(wx), py = sy(p.z());
            Paper.icon(g, "pin", px - 7, py - 14, 14, p.on() ? 0xFFFFFFFF : 0x90FFFFFF);
            dot(g, px, py - 9, p);
            label(g, p.name(), px, py + 1, Paper.INK);
            List<String> note = tips(here, wx, p.z(), p.name());
            if (!p.from().isEmpty()) note.add(1, "From " + p.from());
            note.add("Right click: remove");
            marks.add(new Mark(px, py - 7, 8, note, null, p, ""));
        }
        if (target != null && target.ns().equals(ns)) {
            float px = sx(target.x()), py = sy(target.z());
            if (!edge(g, px, py)) {
                float pulse = (System.currentTimeMillis() % 1400) / 1400f;
                circle(g, px, py, 7 + pulse * 9, (int) ((1 - pulse) * 230) << 24 | Paper.RED & 0xFFFFFF, 1);
                if (target.quest()) Paper.icon(g, "quest", px - 7, py - 7, 14, 0xFFFFFFFF);
                else circle(g, px, py, 10, Paper.RED, 1);
            }
            if (target.quest()) marks.add(new Mark(px, py, 7, List.of("Your quest", target.name(), here ? far(target.x(), target.z()) : ""), null, null, ""));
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
            label(g, Content.str(o, "name", ""), px, py + 6, Paper.BLUE);
        }
        if (here) {
            g.pose().pushPose();
            g.pose().translate(sx(minecraft.player.getX()), sy(minecraft.player.getZ()), 0);
            g.pose().mulPose(Axis.ZP.rotationDegrees(minecraft.player.getViewYRot(partial) + 180));
            Paper.icon(g, "player", -7, -7, 14, 0xFFFFFFFF);
            g.pose().popPose();
        }
        if (mx < x || mx >= x + w || my < y || my >= y + h) return null;
        Mark best = null;
        for (Mark m : marks) if (Math.hypot(m.x - mx, m.y - my) < m.r + 2 && (best == null || Math.hypot(m.x - mx, m.y - my) < Math.hypot(best.x - mx, best.y - my))) best = m;
        return best;
    }

    private List<String> tips(boolean here, int wx, int wz, String... first) {
        List<String> out = new ArrayList<>(List.of(first));
        if (here) out.add(far(wx, wz));
        if (!travels()) out.add("Click: beam of light, color, share");
        return out;
    }

    /** For a place of the plan, by its kind. */
    private static String icon(JsonObject place) {
        return switch (Content.str(place, "kind", "")) {
            case "town" -> "city";
            case "dungeon" -> "door";
            case "boss" -> "crown";
            default -> "eye";
        };
    }

    /** What the crafted map of the world on the sheet knows, empty without that map. */
    private List<JsonObject> places() {
        if (!Content.flag(UiClient.world, "map", false) || !Content.str(UiClient.world, "ns", "").equals(ns)) return List.of();
        return Content.objects(UiClient.world, "places").stream().filter(d -> d.has("x")).toList();
    }

    private void dot(GuiGraphics g, float px, float py, MapStore.Pin p) {
        int x0 = Math.round(px) - 2, y0 = Math.round(py) - 2, r = p == chosen() ? 2 : 1;
        g.fill(x0 - r, y0 - r, x0 + 4 + r, y0 + 4 + r, r > 1 ? Paper.RED : Paper.INK);
        g.fill(x0, y0, x0 + 4, y0 + 4, p.on() ? 0xFF000000 | p.rgb() : 0xFF8A857A);
    }

    /** Names step aside for names that are already there. */
    private void label(GuiGraphics g, String text, float px, float py, int color) {
        if (zoom < .2 || text.isEmpty()) return;
        // A name at the edge moves in as far as its place is still on the sheet.
        int tw = font.width(text), lx = Math.round(px - tw / 2f), ly = Math.round(py);
        if (px < x || px >= x + w || py < y || py >= y + h + 8) return;
        lx = Mth.clamp(lx, x + 4, Math.max(x + 4, x + w - tw - 4));
        ly = Math.min(ly, y + h - 11);
        // The three buttons lie in the corner.
        if (lx + tw > x + w - 24 && ly > y + h - 70) lx = x + w - 26 - tw;
        for (int[] r : labels) if (lx < r[0] + r[2] && lx + tw > r[0] && ly < r[1] + 9 && ly + 9 > r[1]) return;
        labels.add(new int[]{lx, ly, tw});
        g.fill(lx - 2, ly - 1, lx + tw + 1, ly + 9, 0xB8F5F0E4);
        g.drawString(font, text, lx, ly, color, false);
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
            Paper.line(g, "Name:", 18, fy, 40, Paper.INK);
            return;
        }
        if (chosen() instanceof MapStore.Pin p && !travels()) {
            g.fill(18, fy - 1, 27, fy + 8, 0xFF000000 | p.rgb());
            Paper.line(g, p.name(), 31, fy, w - 172, Paper.INK);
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
                rows.add(new Row(known ? Content.str(r, "icon", "tower") : "question", 0xFFFFFFFF, Content.str(r, "name", ""), UiClient.beaten(r) ? Paper.GREEN : known ? Paper.INK : Paper.FAINT, ns, Content.integer(r, "x", 0), Content.integer(r, "z", 0), ""));
            }
            count = all.stream().filter(r -> Content.flag(r, "found", false)).count() + " found";
            for (JsonObject d : places()) {
                String name = Content.str(d, "name", "");
                if (rows.stream().noneMatch(r -> r.name.equals(name))) rows.add(new Row(icon(d), 0xFFFFFFFF, name, Content.flag(d, "done", false) ? Paper.GREEN : Paper.INK, ns, UiClient.side(ns, Content.integer(d, "x", 0)), Content.integer(d, "z", 0), ""));
            }
            if (!places().isEmpty()) count = rows.size() + "";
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
            rows.add(new Row("lamp", 0xFFFFFFFF, other ? UiClient.worldName(l.getString("ns")) : l.getString("n"), other ? Paper.BLUE : Paper.INK, l.getString("ns"), l.getInt("x"), l.getInt("z"), l.getString("key")));
        }
    }

    // ---------------------------------------------------------------- hands

    private Mark at(double mx, double my) {
        Mark best = null;
        for (Mark m : marks) if ((m.spot != null || m.pin != null) && Math.hypot(m.x - mx, m.y - my) < m.r + 2 && (best == null || Math.hypot(m.x - mx, m.y - my) < Math.hypot(best.x - mx, best.y - my))) best = m;
        return best;
    }

    private boolean onSheet(double mx, double my) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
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
                return true;
            }
        }
        if (button != 1 || !onSheet(mx, my)) return onSheet(mx, my);
        if (travels()) return true;
        Mark m = at(mx, my);
        if (m != null && m.pin != null) {
            CompoundTag t = new CompoundTag();
            t.putInt("i", m.pin.id());
            TravelClient.ask("drop", t);
        } else if (m == null) name((int) Math.round(cx + (mx - x - w / 2.0) / zoom), (int) Math.round(cz + (my - y - h / 2.0) / zoom));
        return true;
    }

    private void name(int wx, int wz) {
        if (naming != null) removeWidget(naming);
        pinX = wx;
        pinZ = wz;
        naming = addRenderableWidget(Paper.field(50, height - 26, Math.min(170, w - 50), 17, "Name it, then Enter"));
        naming.setMaxLength(24);
        setFocused(naming);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (button == 0 && !dragged && onSheet(mx, my) && Math.hypot(mx - downX, my - downY) < 4 && getChildAt(mx, my).isEmpty()) {
            Mark m = at(mx, my);
            chosen = 0;
            wanted = "";
            if (m != null && travels()) {
                if (!m.lamp.isEmpty() && !m.lamp.equals(from)) go(m.lamp);
            } else if (m != null) {
                if (m.pin != null) chosen = m.pin.id();
                else {
                    wanted = m.spot.auto;
                    if (of(m.spot) == null) add(m.spot.name, wanted, m.spot.x, m.spot.y, m.spot.z);
                }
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
        wantZoom = (float) Mth.clamp(wantZoom * Math.pow(1.35, sy), .125, 2);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (naming != null) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                boolean near = ns.equals(UiClient.here()) && minecraft.level.hasChunk(pinX >> 4, pinZ >> 4);
                add(naming.getValue().trim(), "", pinX, near ? minecraft.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pinX, pinZ) : minecraft.player.getBlockY(), pinZ);
            }
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_ESCAPE) {
                removeWidget(naming);
                naming = null;
                return true;
            }
            return naming.keyPressed(key, scan, modifiers) || true;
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
        MapStore.saveTiles();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
