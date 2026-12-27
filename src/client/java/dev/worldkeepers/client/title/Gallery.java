package dev.worldkeepers.client.title;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.story.StoryClient;
import dev.worldkeepers.client.ui.Doll;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.ui.UiSystem;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/** Everybody met in any save, and the endings seen. worldkeepers/gallery.json */
public final class Gallery extends Screen {
    private static final class Seen {
        TreeSet<String> people = new TreeSet<>(), creatures = new TreeSet<>(), bosses = new TreeSet<>(), endings = new TreeSet<>();
    }

    private static final Path FILE = FabricLoader.getInstance().getGameDir().resolve("worldkeepers/gallery.json");
    private static final List<String> TABS = List.of("People", "Creatures", "Bosses", "Endings");
    static final Map<String, String> NAMES = Map.of("inherit", "Inherit the throne", "release", "Release the gods", "destroy", "Destroy the throne", "complete", "Complete the work");
    private static Seen seen = load();

    private final Screen parent;
    private final Paper.Scroll scroll = new Paper.Scroll();
    private String tab = "People";

    Gallery(Screen parent, String tab) {
        this(parent);
        this.tab = tab;
    }

    Gallery(Screen parent) {
        super(Component.literal("Gallery"));
        this.parent = parent;
    }

    private static Seen load() {
        try {
            Seen s = Files.exists(FILE) ? new Gson().fromJson(Files.readString(FILE), Seen.class) : null;
            return s == null || s.people == null || s.creatures == null || s.bosses == null || s.endings == null ? new Seen() : s;
        } catch (Exception e) {
            Worldkeepers.LOG.warn("Gallery starts empty: {}", e.toString());
            return new Seen();
        }
    }

    /** Takes over what this save knows. */
    public static void collect() {
        boolean news = seen.people.removeIf(id -> Content.get("mobs", id) != null) | seen.people.addAll(dev.worldkeepers.client.ui.UiClient.met()) | seen.bosses.addAll(Content.strings(StoryClient.state, "bosses"));
        for (String id : Keeper.local.getCompound("ui_seen").getAllKeys()) {
            JsonObject o = Content.get("mobs", id);
            if (o != null && !Content.str(o, "kind", "mob").contains("boss")) news |= seen.creatures.add(id);
        }
        if (news) save();
    }

    public static void ending(String id) {
        if (UiSystem.ENDINGS.contains(id) && seen.endings.add(id)) save();
    }

    private static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, new Gson().toJson(seen));
        } catch (Exception e) {
            Worldkeepers.LOG.warn("Gallery not saved: {}", e.toString());
        }
    }

    @Override
    protected void init() {
        int tw = Math.min(80, (width - 100) / 4);
        for (int i = 0; i < 4; i++) {
            String name = TABS.get(i);
            addRenderableWidget(Paper.tab(name, 20 + i * (tw + 3), 18, tw, 16, () -> tab.equals(name), () -> {
                tab = name;
                scroll.reset();
            }));
        }
        addRenderableWidget(Paper.button("Back", width - 66, 18, 46, 16, this::onClose));
        scroll.place(20, 54, width - 40, height - 74);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        Paper.sheet(g, 0, 0, width, height, 0, 0);
        Paper.panel(g, 8, 8, width - 16, height - 16);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        if (tab.equals("Endings")) {
            endings(g, mx, my);
            return;
        }
        Collection<String> ids = tab.equals("People") ? seen.people : tab.equals("Creatures") ? seen.creatures : seen.bosses;
        long all = tab.equals("People") ? Content.all("npcs").size() : Content.all("mobs").values().stream().filter(o -> !Content.str(o, "id", "").matches("worldkeepers:(helper|pet|call|totem|trap|road|shot)_.*") && Content.str(o, "kind", "mob").contains("boss") == tab.equals("Bosses") && !Content.str(o, "kind", "mob").equals("npc")).count();
        Paper.line(g, ids.size() + " of " + Math.max(all, ids.size()) + ", over all your worlds", 20, 41, width - 40, Paper.FAINT);
        if (ids.isEmpty()) Paper.text(g, "These frames are waiting. Go and meet somebody.", 20, 62, width - 60, Paper.INK);
        int cw = tab.equals("Bosses") ? 104 : 74, ch = tab.equals("Bosses") ? 112 : 88, cols = Math.max(1, (scroll.w - 6) / cw), i = 0;
        scroll.content = (ids.size() + cols - 1) / cols * ch;
        scroll.begin(g);
        for (String id : ids) {
            int x = scroll.x + i % cols * cw, y = scroll.y + i++ / cols * ch - scroll.offset();
            if (y > scroll.y + scroll.h || y + ch < scroll.y) continue;
            boolean on = scroll.over(mx, my) && mx >= x && mx < x + cw && my >= y && my < y + ch;
            Paper.frame(g, x, y, cw - 6, ch - 16);
            Doll.draw(g, id, x + 5, y + 5, cw - 16, ch - 26, on ? System.currentTimeMillis() % 7200 / 20f : -22, false);
            Paper.centered(g, Doll.name(id), x, y + ch - 12, cw - 6, Paper.INK);
        }
        scroll.end(g);
    }

    private int[] card(int i) {
        int w = (width - 52) / 2, h = Math.min((height - 84) / 2, w * 9 / 16);
        return new int[]{20 + i % 2 * (w + 12), 40 + i / 2 * (h + 16), w, h};
    }

    private void endings(GuiGraphics g, int mx, int my) {
        for (int i = 0; i < 4; i++) {
            String id = UiSystem.ENDINGS.get(i);
            int[] c = card(i);
            boolean known = seen.endings.contains(id);
            try {
                new SquareScene(known ? new TitleClient.Summary("", "", 4, Map.of(), id, 0, "") : TitleClient.Summary.NONE).render(g, c[0], c[1], c[2], c[3], 30, 0, 0);
            } catch (Exception e) {
                Paper.sheet(g, c[0], c[1], c[2], c[3], 0, 0);
            }
            Paper.frame(g, c[0] - 2, c[1] - 2, c[2] + 4, c[3] + 4);
            boolean on = known && mx >= c[0] && mx < c[0] + c[2] && my >= c[1] && my < c[1] + c[3];
            Paper.line(g, known ? NAMES.get(id) + (on ? ": see it again" : "") : "Not seen yet", c[0], c[1] + c[3] + 4, c[2], known ? on ? Paper.BLUE : Paper.INK : Paper.FAINT);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button) || !tab.equals("Endings")) return true;
        for (int i = 0; i < 4; i++) {
            int[] c = card(i);
            String id = UiSystem.ENDINGS.get(i);
            if (!seen.endings.contains(id) || mx < c[0] || mx >= c[0] + c[2] || my < c[1] || my >= c[1] + c[3]) continue;
            JsonObject o = new JsonObject();
            o.addProperty("id", id);
            minecraft.setScreen(new CreditsScreen(o, this));
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        return scroll.wheel(mx, my, sy);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
