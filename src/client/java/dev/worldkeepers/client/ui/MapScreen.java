package dev.worldkeepers.client.ui;

import com.google.gson.JsonObject;
import com.mojang.math.Axis;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Keeper;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** One drawn sheet per world. */
public final class MapScreen extends Screen {
    private static final int SIDE = 108;
    private static double zoom = .5;

    /** Something on the sheet that can be pointed at. */
    private record Mark(float x, float y, float r, List<String> note, UiClient.Target target, MapStore.Pin pin) {}

    private final List<Mark> marks = new ArrayList<>();
    private final List<int[]> labels = new ArrayList<>();
    private final Paper.Scroll list = new Paper.Scroll();
    private final List<JsonObject> rows = new ArrayList<>();
    private String ns;
    private double cx, cz;
    private float wantZoom = (float) zoom;
    private int x, y, w, h;
    private double downX, downY;
    private boolean dragged;
    private EditBox naming;
    private int pinX, pinZ;

    public MapScreen() {
        super(Component.literal("Map"));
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
        String name = UiClient.worldName(ns);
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
        double ax = Content.num(map, "x", 0), az = Content.num(map, "z", 0);
        Paper.icon(g, "bench", sx(ax) - 6, sy(az) - 6, 12, 0xFFFFFFFF);
        marks.add(new Mark(sx(ax), sy(az), 6, List.of("Where you arrived"), new UiClient.Target("Arrival", ns, (int) ax, minecraft.player.getBlockY(), (int) az, false), null));
        for (JsonObject s : Content.objects(map, "sites")) {
            int wx = Content.integer(s, "x", 0), wz = Content.integer(s, "z", 0);
            float px = sx(wx), py = sy(wz);
            String name = Content.str(s, "name", ""), hint = Content.str(s, "hint", "");
            boolean found = Content.flag(s, "found", false), beaten = UiClient.beaten(s);
            List<String> note = new ArrayList<>(List.of(name));
            if (!hint.isEmpty()) note.add(hint);
            UiClient.Target t = new UiClient.Target(name, ns, wx, Content.integer(s, "y", 64), wz, false);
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
            if (here) note.add(far(wx, wz));
            note.add("Click: show on the compass");
            marks.add(new Mark(px, py, 9, note, t, null));
        }
        // Ask the Way: somebody pointed somewhere.
        CompoundTag search = Keeper.local.getCompound("search");
        String about = search.getString("id");
        if (search.contains("x") && !Keeper.local.getCompound("ui_found").contains(about) && (about.contains(":") ? about.substring(0, about.indexOf(':')) : UiClient.here()).equals(ns)) {
            int wx = search.getInt("x"), wz = search.getInt("z");
            float px = sx(wx), py = sy(wz);
            ring(g, px, py, Math.max(9, (float) (search.getInt("r") * zoom)));
            Paper.icon(g, "eye", px - 6, py - 6, 12, 0xD0FFFFFF);
            List<String> note = new ArrayList<>(List.of("Somebody showed you the way", "Something lies in this circle."));
            if (here) note.add(far(wx, wz));
            note.add("Click: show on the compass");
            marks.add(new Mark(px, py, 9, note, new UiClient.Target("Where they pointed", ns, wx, minecraft.player.getBlockY(), wz, false), null));
        }
        for (MapStore.Pin p : MapStore.pins) {
            if (!p.ns().equals(ns)) continue;
            float px = sx(p.x()), py = sy(p.z());
            Paper.icon(g, "pin", px - 7, py - 14, 14, 0xFFFFFFFF);
            label(g, p.name(), px, py + 1, Paper.INK);
            List<String> note = new ArrayList<>(List.of(p.name()));
            if (here) note.add(far(p.x(), p.z()));
            note.add("Click: show on the compass");
            note.add("Right click: remove");
            marks.add(new Mark(px, py - 7, 8, note, new UiClient.Target(p.name(), ns, p.x(), minecraft.player.getBlockY(), p.z(), false), p));
        }
        if (target != null && target.ns().equals(ns)) {
            float px = sx(target.x()), py = sy(target.z());
            if (!edge(g, px, py)) {
                float pulse = (System.currentTimeMillis() % 1400) / 1400f;
                circle(g, px, py, 7 + pulse * 9, (int) ((1 - pulse) * 230) << 24 | Paper.RED & 0xFFFFFF, 1);
                if (target.quest()) Paper.icon(g, "quest", px - 7, py - 7, 14, 0xFFFFFFFF);
                else circle(g, px, py, 10, Paper.RED, 1);
            }
            if (target.quest()) marks.add(new Mark(px, py, 7, List.of("Your quest", target.name(), here ? far(target.x(), target.z()) : ""), null, null));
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
        if (naming != null) {
            Paper.line(g, "Name:", 18, fy, 40, Paper.INK);
            return;
        }
        if (mx >= x && mx < x + w && my >= y && my < y + h) {
            long wx = Math.round(cx + (mx - x - w / 2.0) / zoom), wz = Math.round(cz + (my - y - h / 2.0) / zoom);
            Paper.line(g, wx + ", " + wz + "   Right click: set a pin", 18, fy, w, Paper.FAINT);
        } else if (ns.equals(UiClient.here())) {
            Paper.line(g, "Arrival: " + far(Content.integer(map(), "x", 0), Content.integer(map(), "z", 0)), 18, fy, w, Paper.FAINT);
        }
        String scale = Math.round(40 / zoom) + " m";
        int right = x + w - 4;
        g.fill(right - 40, fy + 6, right, fy + 7, Paper.INK);
        g.fill(right - 40, fy + 3, right - 39, fy + 9, Paper.INK);
        g.fill(right - 1, fy + 3, right, fy + 9, Paper.INK);
        g.drawString(font, scale, right - 44 - font.width(scale), fy, Paper.INK, false);
    }

    private void side(GuiGraphics g, int mx, int my) {
        int sx = list.x;
        rows.clear();
        Content.objects(map(), "sites").forEach(rows::add);
        rows.sort((a, b) -> Boolean.compare(Content.flag(b, "found", false), Content.flag(a, "found", false)));
        long found = rows.stream().filter(r -> Content.flag(r, "found", false)).count();
        Paper.letters(g, "Places", sx, 34, 8, Paper.BLUE);
        String count = found + " found";
        g.drawString(font, count, sx + SIDE - 4 - font.width(count), 35, Paper.FAINT, false);
        list.content = rows.size() * 13;
        list.begin(g);
        for (int i = 0; i < rows.size(); i++) {
            JsonObject r = rows.get(i);
            int ry = list.y + i * 13 - list.offset();
            boolean known = Content.flag(r, "found", false);
            if (list.over(mx, my) && my >= ry && my < ry + 13) g.fill(sx, ry, sx + SIDE - 8, ry + 12, 0x302F5D8C);
            Paper.icon(g, known ? Content.str(r, "icon", "tower") : "question", sx, ry, 12, 0xFFFFFFFF);
            Paper.line(g, Content.str(r, "name", ""), sx + 15, ry + 2, SIDE - 24, UiClient.beaten(r) ? Paper.GREEN : known ? Paper.INK : Paper.FAINT);
        }
        if (rows.isEmpty()) Paper.text(g, "Nothing yet. Walk, and it draws itself.", sx, list.y + 2, SIDE - 10, Paper.FAINT);
        list.end(g);
        int ly = height - 104;
        g.fill(sx, ly - 5, sx + SIDE - 4, ly - 4, 0x602F5D8C);
        String[][] legend = {{"player", "You"}, {"quest", "Your quest"}, {"pin", "Your pins"}, {"check", "Arena, beaten"}, {"question", "Only heard of"}, {"bench", "Arrival"}};
        for (int i = 0; i < legend.length; i++) {
            Paper.icon(g, legend[i][0], sx, ly + i * 14 - 1, 11, 0xFFFFFFFF);
            Paper.line(g, legend[i][1], sx + 15, ly + i * 14 + 1, SIDE - 18, Paper.INK);
        }
    }

    // ---------------------------------------------------------------- hands

    private Mark at(double mx, double my) {
        Mark best = null;
        for (Mark m : marks) if ((m.target != null || m.pin != null) && Math.hypot(m.x - mx, m.y - my) < m.r + 2 && (best == null || Math.hypot(m.x - mx, m.y - my) < Math.hypot(best.x - mx, best.y - my))) best = m;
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
                JsonObject r = rows.get(i);
                cx = Content.num(r, "x", 0);
                cz = Content.num(r, "z", 0);
                return true;
            }
        }
        if (button != 1 || !onSheet(mx, my)) return onSheet(mx, my);
        Mark m = at(mx, my);
        if (m != null && m.pin != null) {
            MapStore.pins.remove(m.pin);
            if (m.target.equals(MapStore.follow)) MapStore.follow = null;
            MapStore.savePins();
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
            if (m != null && m.target != null) {
                MapStore.follow = m.target.equals(MapStore.follow) ? null : m.target;
                MapStore.savePins();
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
                String name = naming.getValue().isBlank() ? "Pin " + (MapStore.pins.size() + 1) : naming.getValue().trim();
                MapStore.pins.add(new MapStore.Pin(name, ns, pinX, pinZ));
                MapStore.savePins();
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
