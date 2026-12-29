package dev.worldkeepers.client.ui;

import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.story.StoryClient;
import dev.worldkeepers.client.trades.TradesPage;
import dev.worldkeepers.client.ui.Pages.Row;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.story.Quests;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.List;
import java.util.function.Supplier;

/** The journal: what to do next, where, and what it takes. A list on the left, one page on the right. */
public final class JournalScreen extends Screen {
    private interface Page {
        /** Draws from px, py on and returns where it ended. */
        int draw(GuiGraphics g, String id, int px, int py, int pw, int mx, int my);
    }

    private enum Tab {
        QUESTS("Quests", "quest", QuestPage::rows, QuestPage::draw, "Nobody has asked you for anything yet."),
        WORLD("This world", "map", WorldPage::rows, WorldPage::draw, ""),
        SETS("Your sets", "sword", SetPage::rows, SetPage::draw, ""),
        PORTALS("Portals", "gate", PortalPage::rows, PortalPage::draw, "No portals known yet."),
        EXTRAS("Special weapons", "star", ExtraPage::rows, ExtraPage::draw, ""),
        TRADES("Trades", "bench", () -> TradesPage.rows().stream().map(l -> new Row(l.id(), l.label(), l.icon(), l.head(), l.faint(), l.item(), l.tail())).toList(), (g, id, px, py, pw, mx, my) -> TradesPage.draw(g, id, px, Pages.head(g, TradesPage.title(id), px, py, pw), pw, mx, my), ""),
        KEYS("Keys", "wheel", AbilitiesPage::rows, (g, id, px, py, pw, mx, my) -> AbilitiesPage.draw(g, id, px, Pages.head(g, AbilitiesPage.title(id), px, py, pw), pw, mx, my), "");
        final String label, icon, empty;
        final Supplier<List<Row>> rows;
        final Page page;

        Tab(String label, String icon, Supplier<List<Row>> rows, Page page, String empty) {
            this.label = label;
            this.icon = icon;
            this.rows = rows;
            this.page = page;
            this.empty = empty;
        }
    }

    /** One tab with its picture. In a narrow window only the open one shows its name. */
    private final class Mark extends Button {
        final Tab of;
        final boolean named;

        Mark(Tab of, int x, int y, int w, boolean named) {
            super(x, y, w, 17, Component.literal(of.label), b -> open(of, ""), DEFAULT_NARRATION);
            this.of = of;
            this.named = named;
            if (!named) setTooltip(Tooltip.create(Component.literal(of.label)));
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            boolean on = tab == of;
            Paper.sprite(g, on || isHoveredOrFocused() ? "button_on" : "button", getX(), getY(), width, height);
            Paper.middle(g, of.icon, 13, on || isHoveredOrFocused() ? 0xFFFFFFFF : 0xC0FFFFFF, named ? getMessage() : Component.empty(), getX(), getY(), width, height, on ? Paper.RED : Paper.BLUE);
        }
    }

    private static final int LIST = 138;
    private static Tab tab = Tab.QUESTS;

    private final Paper.Scroll left = new Paper.Scroll(), right = new Paper.Scroll();
    private List<Row> rows = List.of();
    private String chosen = "";
    private int x, y, w, h, ticks;
    private Button track;
    /** Brings the chosen row into view once. */
    private boolean seek = true;

    public JournalScreen() {
        super(Component.literal("Journal"));
    }

    static JournalScreen at(String tabName, String id) {
        tab = Tab.valueOf(tabName);
        JournalScreen s = new JournalScreen();
        s.chosen = id;
        return s;
    }

    /** From one page to another. */
    static void go(String tabName, String id) {
        if (Minecraft.getInstance().screen instanceof JournalScreen s) s.open(Tab.valueOf(tabName), id);
    }

    @Override
    protected void init() {
        w = Math.min(470, width - 16);
        h = Math.min(344, height - 16);
        x = (width - w) / 2;
        y = (height - h) / 2;
        // The gear at the right end takes 30 and keeps 4 free. All names, or the name of the open tab, or pictures alone, whatever fits.
        Tab[] all = Tab.values();
        int tx = x + 12, room = w - 12 - 34, names = 0, gap = 3;
        for (Tab t : all) names += 24 + font.width(t.label) + gap;
        boolean every = names <= room, one = all.length * (21 + gap) + 3 + font.width(tab.label) <= room;
        for (Tab t : all) {
            boolean named = every || one && t == tab;
            int tw = named ? 24 + font.width(t.label) : 21;
            addRenderableWidget(new Mark(t, tx, y + 10, tw, named));
            tx += tw + gap;
        }
        addRenderableWidget(Paper.button("gear", "", "Settings and difficulty", x + w - 30, y + 10, 18, 17, () -> minecraft.setScreen(new UiOptions(this))));
        // The list gives way in a narrow window.
        int list = Math.min(LIST, (w - 36) * 2 / 5);
        left.place(x + 12, y + 34, list, h - 46);
        right.place(x + list + 24, y + 34, w - list - 36, h - 46);
        track = addRenderableWidget(Paper.button("Follow this", x + w - 98, y + h - 29, 84, 17, () -> {
            String id = followed() ? Quests.NONE : chosen;
            StoryClient.track(id);
            StoryClient.state.addProperty("tracked", id);
        }));
        fill();
    }

    private boolean followed() {
        return Content.str(StoryClient.state, "tracked", "").equals(chosen);
    }

    private void open(Tab t, String id) {
        if (tab == t && id.isEmpty()) return;
        tab = t;
        chosen = id;
        seek = true;
        left.reset();
        right.reset();
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1));
        rebuildWidgets();
    }

    private void fill() {
        rows = tab.rows.get();
        if (rows.isEmpty() || rows.stream().anyMatch(r -> r.id().equals(chosen))) return;
        String tracked = Content.str(StoryClient.state, "tracked", "");
        chosen = tab == Tab.QUESTS && rows.stream().anyMatch(r -> r.id().equals(tracked)) ? tracked : rows.getFirst().id();
    }

    /** Things change while one reads: somebody finishes a quest, a friend beats a dungeon. */
    @Override
    public void tick() {
        if (++ticks % 20 == 0) fill();
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        Paper.dim(g);
        Paper.panel(g, x, y, w, h);
        g.fill(right.x - 7, y + 36, right.x - 6, y + h - 12, 0x602F5D8C);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        var quest = tab == Tab.QUESTS ? QuestPage.state(chosen) : null;
        track.visible = quest != null && !QuestPage.done(quest);
        track.setMessage(net.minecraft.network.chat.Component.literal(followed() ? "Stop following" : "Follow this"));
        super.render(g, mx, my, partial);
        list(g, mx, my);
        if (rows.isEmpty()) {
            Paper.text(g, tab.empty, right.x, right.y + 4, right.w - 8, Paper.FAINT);
            return;
        }
        Pages.SPOTS.clear();
        Pages.tip = List.of();
        // A page only knows the mouse while it is over it.
        boolean over = right.over(mx, my) && !(track.visible && track.isMouseOver(mx, my));
        right.begin(g);
        int top = right.y - right.offset(), end = tab.page.draw(g, chosen, right.x + 4, top, right.w - 12, over ? mx : -99, over ? my : -99);
        right.content = end - top + (track.visible ? 24 : 4);
        right.end(g);
        // Text would run under the button otherwise.
        if (track.visible) track.render(g, mx, my, partial);
        if (!Pages.tip.isEmpty()) Paper.tooltip(g, Pages.tip, mx, my);
    }

    private void list(GuiGraphics g, int mx, int my) {
        left.begin(g);
        int ry = left.y - left.offset(), start = ry, wide = left.w - 4;
        double at = 0;
        for (Row r : rows) {
            if (r.head() != null) {
                if (ry != start) ry += 5;
                Paper.fitted(g, r.head(), left.x + 2, ry + 1, 7, wide - 2, Paper.BLUE);
                ry += 13;
            }
            boolean on = r.id().equals(chosen);
            if (on) at = ry - start - left.h / 2.;
            if (on) g.fill(left.x, ry, left.x + wide, ry + 13, 0x382F5D8C);
            else if (left.over(mx, my) && my >= ry && my < ry + 13) g.fill(left.x, ry, left.x + wide, ry + 13, 0x1C2F5D8C);
            if (r.item().isEmpty()) Paper.icon(g, r.icon(), left.x + 1, ry + 1, 11, r.faint() ? 0x90FFFFFF : 0xFFFFFFFF);
            else Doll.item(g, Pages.stack(r.item()), left.x + 7, ry + 6.5f, 11, 0, r.faint());
            boolean tracked = tab == Tab.QUESTS && r.id().equals(Content.str(StoryClient.state, "tracked", ""));
            Paper.line(g, r.label(), left.x + 15, ry + 3, wide - 18 - (tracked ? 10 : 0) - (r.tail().isEmpty() ? 0 : font.width(r.tail()) + 4), r.faint() ? Paper.FAINT : Paper.INK);
            if (!r.tail().isEmpty()) g.drawString(font, r.tail(), left.x + wide - 3 - font.width(r.tail()), ry + 3, Paper.FAINT, false);
            if (tracked) Paper.icon(g, "flag", left.x + wide - 11, ry + 1, 11, 0xFFFFFFFF);
            ry += 13;
        }
        left.content = ry - start;
        left.end(g);
        if (seek && at > 0) left.wheel(left.x, left.y, -at / 24);
        seek = false;
    }

    // ---------------------------------------------------------------- hands

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        if (right.over(mx, my)) for (Pages.Spot s : List.copyOf(Pages.SPOTS)) if (mx >= s.x0() && mx < s.x1() && my >= s.y0() && my < s.y1()) {
            s.press().run();
            return true;
        }
        if (!left.over(mx, my)) return true;
        int ry = left.y - left.offset(), start = ry;
        for (Row r : rows) {
            if (r.head() != null) ry += ry != start ? 18 : 13;
            if (my >= ry && my < ry + 13 && !r.id().equals(chosen)) {
                chosen = r.id();
                right.reset();
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.1f));
            }
            ry += 13;
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        return left.wheel(mx, my, sy) || right.wheel(mx, my, sy);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (UiClient.JOURNAL.matches(key, scan)) {
            onClose();
            return true;
        }
        if (UiClient.MAP.matches(key, scan)) {
            minecraft.setScreen(new MapScreen());
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
