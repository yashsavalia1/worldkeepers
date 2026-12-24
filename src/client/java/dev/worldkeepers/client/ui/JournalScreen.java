package dev.worldkeepers.client.ui;

import com.google.gson.JsonObject;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.story.StoryClient;
import dev.worldkeepers.client.trades.TradesPage;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Keeper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The notebook. Story first: quests, people, choices, finds. Then the logbook: creatures, gear, feats, records, worlds. */
public final class JournalScreen extends Screen {
    private enum Tab {
        QUESTS("Quests", "quest"), GOALS("Goals", "tree"), ABILITIES("Abilities", "wheel"), PAPERS("Papers", "letter"), PEOPLE("People", "person"), CHOICES("Choices", "scale"), FINDS("Finds", "eye"),
        CREATURES("Creatures", "paw"), GEAR("Gear", "sword"), TRADES("Trades", "bench"), FEATS("Feats", "star"), RECORDS("Records", "crown"), WORLDS("Worlds", "sun");
        final String label, icon;

        Tab(String label, String icon) {
            this.label = label;
            this.icon = icon;
        }
    }

    /** head starts a new group above this row. item: drawn instead of the icon. tail: small, at the right end. */
    private record Row(String id, String label, String icon, String head, boolean faint, String item, String tail) {
        Row(String id, String label, String icon, String head, boolean faint) {
            this(id, label, icon, head, faint, "", "");
        }
    }

    /** One picture tab. Only the open one shows its name. */
    private static final class Mark extends Button {
        private final Tab of;

        Mark(Tab of, int x, int y, int w, Runnable press) {
            super(x, y, w, 17, Component.literal(of.label), b -> press.run(), DEFAULT_NARRATION);
            this.of = of;
            if (tab != of) setTooltip(Tooltip.create(Component.literal(of.label)));
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            boolean on = tab == of;
            Paper.sprite(g, on || isHoveredOrFocused() ? "button_on" : "button", getX(), getY(), width, height);
            Paper.icon(g, of.icon, getX() + Math.min(4, (width - 13) / 2f), getY() + 2, 13, on || isHoveredOrFocused() ? 0xFFFFFFFF : 0xC0FFFFFF);
            if (on && width > 22) g.drawString(Minecraft.getInstance().font, of.label, getX() + 20, getY() + 5, Paper.BLUE, false);
        }
    }

    private static final Map<String, String> CATS = Map.of("main", "The story", "world", "Worlds", "class", "Class", "discovery", "Discoveries", "mastery", "Mastery");
    private static final int LIST = 132;
    private static Tab tab = Tab.QUESTS;

    private final Paper.Scroll left = new Paper.Scroll(), right = new Paper.Scroll();
    private List<Row> rows = List.of();
    private String chosen = "";
    private float yaw = -22;
    private boolean turned;
    private int x, y, w, h;
    private Button track;
    /** The mouse, as far as the right page knows it. */
    private int hx, hy;

    public JournalScreen() {
        super(Component.literal("Journal"));
        GoalsPage.back();
    }

    static JournalScreen at(String tabName, String id) {
        tab = Tab.valueOf(tabName);
        JournalScreen s = new JournalScreen();
        s.chosen = id;
        return s;
    }

    /** The page with armour, set and the seven small places. */
    public static JournalScreen wear() {
        return at("GEAR", "wear:me");
    }

    @Override
    protected void init() {
        w = Math.min(460, width - 16);
        h = Math.min(344, height - 16);
        x = (width - w) / 2;
        y = (height - h) / 2;
        // The gear at the right end takes 30 and keeps 4 free. Narrow windows get narrow tabs, and the name of the open one only where it fits.
        int tx = x + 12, all = Tab.values().length, room = w - 12 - 34, split = room >= all * 23 + 9 ? 9 : 3;
        int gap = room >= all * 23 + split ? 2 : 1, each = Mth.clamp((room - split) / all - gap, 14, 21), name = 28 + font.width(tab.label);
        boolean names = all * (each + gap) + split + name - each <= room;
        for (Tab t : Tab.values()) {
            if (t == Tab.CREATURES) tx += split;
            int tw = names && tab == t ? name : each;
            addRenderableWidget(new Mark(t, tx, y + 10, tw, () -> open(t)));
            tx += tw + gap;
        }
        addRenderableWidget(Paper.button("gear", "", "Settings and difficulty", x + w - 30, y + 10, 18, 17, () -> minecraft.setScreen(new UiOptions(this))));
        left.place(x + 12, y + 34, LIST, h - 46);
        right.place(x + LIST + 24, y + 34, w - LIST - 36, h - 46);
        track = addRenderableWidget(Paper.button("Follow this", x + w - 98, y + h - 29, 84, 17, () -> {
            MapStore.follow = null;
            MapStore.savePins();
            StoryClient.track(chosen);
            StoryClient.state.addProperty("tracked", chosen);
        }));
        fill();
    }

    private void open(Tab t) {
        if (tab == t) return;
        tab = t;
        chosen = "";
        GoalsPage.back();
        left.reset();
        right.reset();
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1));
        rebuildWidgets();
    }

    private void fill() {
        List<Row> out = new ArrayList<>();
        JsonObject state = StoryClient.state;
        switch (tab) {
            case QUESTS -> {
                List<JsonObject> quests = Content.objects(state, "quests");
                for (String cat : List.of("main", "world", "class", "discovery", "mastery")) {
                    String head = CATS.get(cat);
                    for (JsonObject q : quests) {
                        if (!Content.str(q, "cat", "world").equals(cat) || done(q)) continue;
                        out.add(new Row(Content.str(q, "id", ""), Content.str(q, "name", ""), "quest", head, false));
                        head = null;
                    }
                }
                String head = "Finished";
                for (JsonObject q : quests) {
                    if (!done(q)) continue;
                    out.add(new Row(Content.str(q, "id", ""), Content.str(q, "name", ""), "check", head, true));
                    head = null;
                }
            }
            case PEOPLE -> grouped(out, UiClient.met(), "person");
            case CREATURES -> creatures(out);
            case GEAR -> gear(out);
            case GOALS -> GoalsPage.rows().forEach(l -> out.add(new Row(l.id(), l.label(), l.icon(), l.head(), l.faint(), l.item(), l.tail())));
            case ABILITIES -> AbilitiesPage.rows().forEach(l -> out.add(new Row(l.id(), l.label(), l.icon(), l.head(), l.faint(), l.item(), l.tail())));
            case PAPERS -> PapersPage.rows().forEach(l -> out.add(new Row(l.id(), l.label(), l.icon(), l.head(), l.faint(), l.item(), l.tail())));
            case TRADES -> TradesPage.rows().forEach(l -> out.add(new Row(l.id(), l.label(), l.icon(), l.head(), l.faint(), l.item(), l.tail())));
            case FEATS -> {
                List<JsonObject> all = List.copyOf(Content.all("feats").values());
                long close = all.stream().filter(Progress::close).count(), done = all.stream().filter(Progress::earned).count();
                if (close > 0) out.add(new Row("close", "Nearly there", "star", null, false, "", String.valueOf(close)));
                if (done > 0) out.add(new Row("done", "Done", "check", null, false, "", String.valueOf(done)));
                String head = "Where";
                for (String ns : Content.namespaces()) {
                    List<JsonObject> here = Content.objects(Content.file(ns), "feats");
                    if (here.isEmpty() || !Progress.visited(ns)) continue;
                    out.add(new Row(ns, UiClient.worldName(ns), ns.equals("worldkeepers") ? "star" : "map", head, false, "", here.stream().filter(Progress::earned).count() + "/" + here.size()));
                    head = null;
                }
            }
            case RECORDS -> {
                for (String ns : Content.namespaces()) {
                    String head = UiClient.worldName(ns);
                    if (Progress.visited(ns)) for (JsonObject r : Content.objects(Content.file(ns), "records")) {
                        String id = Content.str(r, "id", "");
                        boolean mine = Keeper.local.getCompound("records").contains(id);
                        out.add(new Row(id, Content.str(r, "name", ""), mine ? "crown" : "question", head, !mine));
                        head = null;
                    }
                }
            }
            case WORLDS -> {
                String head = null;
                for (String ns : Progress.worlds()) {
                    boolean been = Progress.visited(ns);
                    int act = Content.integer(Content.world(ns), "act", 0);
                    String group = act == 0 ? "Before it all" : act > 4 ? "After hours" : "Act " + List.of("I", "II", "III", "IV").get(act - 1);
                    out.add(new Row(ns, been ? UiClient.worldName(ns) : "Not seen yet", been ? "sun" : "lock", group.equals(head) ? null : group, !been, "", been ? Progress.percent(Progress.world(ns)) + "%" : ""));
                    head = group;
                }
            }
            case FINDS -> {
                for (JsonObject c : Content.objects(state, "collects")) {
                    boolean full = Content.integer(c, "have", 0) >= Content.integer(c, "need", 1);
                    out.add(new Row(Content.str(c, "id", ""), Content.str(c, "name", ""), full ? "check" : "eye", out.isEmpty() ? "Collections" : null, false));
                }
            }
            case CHOICES -> {
                for (var e : Content.all("votes").entrySet()) {
                    if (!Facts.client.containsKey(Content.str(e.getValue(), "fact", "-"))) continue;
                    String ns = e.getKey().substring(0, e.getKey().indexOf(':'));
                    out.add(new Row(e.getKey(), UiClient.worldName(ns), "scale", out.isEmpty() ? "What you decided" : null, false));
                }
            }
        }
        rows = out;
        if (rows.stream().noneMatch(r -> r.id.equals(chosen))) {
            String tracked = Content.str(StoryClient.state, "tracked", "");
            chosen = rows.isEmpty() ? "" : tab == Tab.QUESTS && rows.stream().anyMatch(r -> r.id.equals(tracked)) ? tracked : rows.getFirst().id;
        }
    }

    private static void grouped(List<Row> out, List<String> ids, String icon) {
        for (String ns : Content.namespaces()) {
            String head = UiClient.worldName(ns);
            for (String id : ids) {
                if (!id.startsWith(ns + ":")) continue;
                out.add(new Row(id, Doll.name(id), icon, head, false));
                head = null;
            }
        }
    }

    private static boolean done(JsonObject q) {
        return Content.str(q, "state", "").equals("done");
    }

    /** Every world that was visited: the great ones, the others, and a question mark for whoever is missing. */
    private static void creatures(List<Row> out) {
        for (String ns : Content.namespaces()) {
            if (!Progress.visited(ns)) continue;
            List<Row> great = new ArrayList<>(), small = new ArrayList<>(), missing = new ArrayList<>();
            for (JsonObject m : Content.objects(Content.file(ns), "mobs")) {
                String id = Content.str(m, "id", "");
                if (Content.str(m, "kind", "mob").equals("npc") || !Progress.seen(id) && !Progress.listed(id) || Progress.part(id)) continue;
                boolean big = Progress.great(id);
                if (!Progress.seen(id)) missing.add(new Row(id, big ? "Somebody large" : "Not met yet", big ? "skull" : "question", null, true));
                else if (big) great.add(new Row(id, Doll.name(id), Progress.wins(id) > 0 ? "check" : "skull", null, false));
                else small.add(new Row(id, Doll.name(id), "paw", null, false));
            }
            int seen = great.size() + small.size(), start = out.size();
            missing.sort(java.util.Comparator.comparing(r -> !r.icon.equals("skull")));
            great.addAll(small);
            great.addAll(missing);
            out.addAll(great);
            if (out.size() > start) {
                Row r = out.get(start);
                out.set(start, new Row(r.id, r.label, r.icon, UiClient.worldName(ns) + "  " + seen + "/" + (out.size() - start), r.faint));
            }
        }
    }

    private static void gear(List<Row> out) {
        out.add(new Row("wear:me", "What you wear", "person", "You", false));
        everywhere(out);
        for (String ns : Content.namespaces()) {
            if (!Progress.visited(ns)) continue;
            JsonObject file = Content.file(ns);
            String head = UiClient.worldName(ns);
            for (JsonObject f : Content.objects(file, "families")) {
                List<String> items = weapons(f);
                if (f.has("relic")) continue;
                out.add(new Row("family:" + Content.str(f, "id", ""), Content.str(f, "name", ""), "", head, false, items.getFirst(), owned(items)));
                head = null;
            }
            for (JsonObject f : Content.objects(file, "families")) {
                if (!f.has("relic")) continue;
                String item = weapons(f).getFirst();
                boolean mine = Progress.owned(item);
                out.add(new Row("family:" + Content.str(f, "id", ""), Content.str(f, "name", ""), "question", head, !mine, mine ? item : "", mine ? "" : ""));
                head = null;
            }
            for (JsonObject a : Content.objects(file, "armours")) {
                List<String> items = suit(a);
                out.add(new Row("armour:" + Content.str(a, "id", ""), Content.str(a, "name", "") + " armour", "", head, false, items.get(1), owned(items)));
                head = null;
            }
            List<String> small = Content.objects(file, "accessories").stream().map(a -> Content.str(a, "id", "")).toList();
            if (!small.isEmpty() && !ns.equals("toolbox")) out.add(new Row("trinkets:" + ns, "Trinkets", "", head, false, small.getFirst(), owned(small)));
        }
    }

    /** Found, made and carried in every world. */
    private static void everywhere(List<Row> out) {
        String head = "Artifacts";
        for (String[] r : new String[][]{{"common", "Common finds"}, {"fine", "Fine finds"}, {"rare", "Rare finds"}, {"legendary", "Legendary finds"}}) {
            List<String> items = artifacts(r[0]);
            if (items.isEmpty()) continue;
            out.add(new Row("artifact:" + r[0], r[1], "", head, false, items.getFirst(), owned(items)));
            head = null;
        }
        head = "Tools";
        for (JsonObject t : Progress.gear("tools")) {
            List<String> items = Content.objects(t, "tools").stream().map(o -> Content.str(o, "item", "")).toList();
            if (items.isEmpty()) continue;
            out.add(new Row("tools:" + Content.str(t, "id", ""), Content.str(t, "name", ""), "", head, false, items.getFirst(), owned(items)));
            head = null;
        }
        List<String> gadgets = gadgets();
        if (!gadgets.isEmpty()) out.add(new Row("gadget:all", "Useful things", "", head, false, gadgets.getFirst(), owned(gadgets)));
    }

    private static List<String> artifacts(String rarity) {
        return Progress.gear("artifact").stream().filter(o -> Content.str(o, "rarity", "common").equals(rarity)).map(o -> Content.str(o, "id", "")).toList();
    }

    private static List<String> gadgets() {
        return Progress.gear("odd").stream().map(o -> Content.str(o, "id", "")).toList();
    }

    private static List<String> weapons(JsonObject family) {
        return Content.objects(family, "weapons").stream().map(w -> Content.str(w, "item", "")).toList();
    }

    private static List<String> suit(JsonObject armour) {
        List<String> out = new ArrayList<>();
        for (String weight : List.of("heavy", "medium", "light")) for (String piece : List.of("helmet", "chestplate", "leggings", "boots")) {
            String id = Content.str(Content.obj(Content.obj(armour, "items"), weight), piece, "");
            if (!id.isEmpty()) out.add(id);
        }
        return out;
    }

    private static String owned(List<String> items) {
        return items.stream().filter(Progress::owned).count() + "/" + items.size();
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        Paper.dim(g);
        Paper.panel(g, x, y, w, h);
        g.fill(x + LIST + 17, y + 36, x + LIST + 18, y + h - 12, 0x602F5D8C);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        if (!turned && !hasFocusOnDoll(mx, my)) yaw = -22 + (float) Math.sin(System.currentTimeMillis() / 1800.0) * 14;
        JsonObject quest = tab == Tab.QUESTS ? quest() : null;
        track.visible = quest != null && !done(quest) && !Content.str(StoryClient.state, "tracked", "").equals(chosen);
        super.render(g, mx, my, partial);
        list(g, mx, my);
        if (rows.isEmpty()) {
            String empty = switch (tab) {
                case QUESTS -> "Nobody has asked you for anything yet. Talk to somebody who looks worried.";
                case PEOPLE -> "You have not talked to anybody yet.";
                case CREATURES -> "Nothing seen yet. They have probably seen you.";
                case FINDS -> "Small things lie in odd corners. Pick one up and it gets a page here.";
                case CHOICES -> "You have not decided anything yet. That will not last.";
                case GEAR -> "Nothing yet. A stick would be a start.";
                case GOALS, ABILITIES, TRADES -> "";
                case PAPERS -> "No letters and no quest things yet. They come here by themselves, not into your bag.";
                case FEATS -> "Nothing to be proud of yet.";
                case RECORDS -> "Nobody has started a clock for you yet. In most worlds somebody will.";
                case WORLDS -> "No world yet. That is unusual.";
            };
            Paper.text(g, empty, right.x, right.y + 4, right.w - 8, Paper.FAINT);
            return;
        }
        Pages.SPOTS.clear();
        Pages.tip = List.of();
        TradesPage.tip = List.of();
        // A page only knows the mouse while it is over it.
        hx = right.over(mx, my) ? mx : -99;
        hy = right.over(mx, my) ? my : -99;
        right.begin(g);
        int top = right.y - right.offset(), end = switch (tab) {
            case QUESTS -> quest == null ? top : quest(g, quest, right.x + 4, top, right.w - 12);
            case PEOPLE, CREATURES -> being(g, right.x + 4, top, right.w - 12);
            case FINDS -> find(g, right.x + 4, top, right.w - 12);
            case CHOICES -> choice(g, right.x + 4, top, right.w - 12);
            case GEAR -> gear(g, right.x + 4, top, right.w - 12, hx, hy);
            case GOALS -> GoalsPage.draw(g, chosen, right.x + 4, head(g, GoalsPage.title(chosen), right.x + 4, top, right.w - 12), right.w - 12, hx, hy);
            case ABILITIES -> AbilitiesPage.draw(g, chosen, right.x + 4, head(g, AbilitiesPage.title(chosen), right.x + 4, top, right.w - 12), right.w - 12, hx, hy);
            case PAPERS -> PapersPage.draw(g, chosen, right.x + 4, head(g, PapersPage.title(chosen), right.x + 4, top, right.w - 12), right.w - 12, hx, hy);
            case TRADES -> TradesPage.draw(g, chosen, right.x + 4, head(g, TradesPage.title(chosen), right.x + 4, top, right.w - 12), right.w - 12, hx, hy);
            case FEATS -> {
                List<JsonObject> show = Content.all("feats").values().stream().filter(f -> chosen.equals("close") ? Progress.close(f) : chosen.equals("done") ? Progress.earned(f) : Progress.ns(Content.str(f, "id", "")).equals(chosen)).toList();
                yield Pages.feats(g, show, right.x + 4, head(g, chosen.equals("close") ? "Nearly there" : chosen.equals("done") ? "Done" : UiClient.worldName(chosen), right.x + 4, top, right.w - 12), right.w - 12, hx, hy);
            }
            case RECORDS -> {
                JsonObject rec = Content.get("records", chosen);
                yield rec == null ? top : Pages.record(g, rec, right.x + 4, head(g, Content.str(rec, "name", ""), right.x + 4, top, right.w - 12), right.w - 12);
            }
            case WORLDS -> world(g, right.x + 4, top, right.w - 12);
        };
        right.content = end - top + (track.visible ? 24 : 4);
        right.end(g);
        // Text would run under the button otherwise.
        if (track.visible) track.render(g, mx, my, partial);
        if (!Pages.tip.isEmpty()) Paper.tooltip(g, Pages.tip, mx, my);
        if (!TradesPage.tip.isEmpty()) Paper.tooltip(g, TradesPage.tip, mx, my);
    }

    private int world(GuiGraphics g, int px, int py, int pw) {
        if (Progress.visited(chosen)) return Pages.world(g, chosen, px, head(g, UiClient.worldName(chosen), px, py, pw), pw);
        int ty = head(g, "Not seen yet", px, py, pw), act = Content.integer(Content.world(chosen), "act", 0);
        return ty + Paper.text(g, act < 2 ? "Its gateway is still wet paint. The story opens it soon." : "Its gateway is still wet paint. Settle two worlds of the act before, and it dries.", px, ty, pw, Paper.FAINT) + 4;
    }

    private int gear(GuiGraphics g, int px, int py, int pw, int mx, int my) {
        int colon = chosen.indexOf(':');
        String kind = chosen.substring(0, colon), id = chosen.substring(colon + 1);
        if (kind.equals("wear")) return Pages.wear(g, px, head(g, "What you wear", px, py, pw), pw, mx, my);
        Map<String, String> notes = new java.util.HashMap<>();
        if (kind.equals("tools")) {
            JsonObject t = Content.get("gear", id);
            if (t == null) return py;
            int ty = head(g, Content.str(t, "name", ""), px, py, pw);
            ty += Paper.text(g, Content.str(t, "text", ""), px, ty, pw, Paper.INK) + 5;
            if (!Content.str(t, "find", "").isEmpty()) ty = Pages.note(g, "gear", Content.str(t, "find", ""), px, ty, pw, Paper.FAINT) + 2;
            Content.objects(t, "tools").forEach(o -> notes.put(Content.str(o, "item", ""), Content.str(o, "text", "")));
            return Pages.shelf(g, Content.objects(t, "tools").stream().map(o -> Content.str(o, "item", "")).toList(), notes, px, ty, pw, mx, my);
        }
        if (!kind.equals("family") && !kind.equals("armour")) {
            List<String> items = switch (kind) {
                case "artifact" -> artifacts(id);
                case "gadget" -> gadgets();
                default -> Content.objects(Content.file(id), "accessories").stream().map(a -> Content.str(a, "id", "")).toList();
            };
            int ty = head(g, rows.stream().filter(r -> r.id.equals(chosen)).map(Row::label).findFirst().orElse("Trinkets"), px, py, pw);
            ty += Paper.text(g, switch (kind) {
                case "artifact" -> "Somebody made each of them for somebody. Right click one to wear it.";
                case "gadget" -> "Made to be used. Hold one and right click.";
                default -> "Small things that do one thing each. Right click one to wear it.";
            }, px, ty, pw, Paper.FAINT) + 6;
            for (String i : items) {
                String find = Content.str(Content.get("gear", i) == null ? new JsonObject() : Content.get("gear", i), "find", "");
                notes.put(i, find.isEmpty() ? Progress.source(i) : find);
            }
            return Pages.shelf(g, items, notes, px, ty, pw, mx, my);
        }
        JsonObject o = Content.get(kind.equals("family") ? "families" : "armours", id);
        if (o == null) return py;
        int ty = head(g, Content.str(o, "name", "") + (kind.equals("armour") ? " armour" : ""), px, py, pw);
        if (o.has("relic")) return Pages.relic(g, o, px, ty, pw, Math.min(112, h - 100), yaw * (turned ? 1 : 1.6f));
        ty += Paper.text(g, Content.str(o, "text", ""), px, ty, pw, Paper.INK) + 5;
        List<String> items = kind.equals("family") ? weapons(o) : suit(o);
        String how = kind.equals("family") ? Progress.forge(o) : "Made at a forge, in three weights.";
        if (!how.isEmpty()) ty = Pages.note(g, "gear", how, px, ty, pw, Paper.FAINT) + 2;
        return Pages.shelf(g, items, Map.of(), px, ty, pw, mx, my);
    }

    private void list(GuiGraphics g, int mx, int my) {
        left.begin(g);
        int ry = left.y - left.offset(), start = ry;
        for (Row r : rows) {
            if (r.head != null) {
                if (ry != start) ry += 5;
                Paper.fitted(g, r.head, left.x + 2, ry + 1, 7, LIST - 6, Paper.BLUE);
                ry += 13;
            }
            boolean on = r.id.equals(chosen);
            if (on) g.fill(left.x, ry, left.x + LIST - 4, ry + 13, 0x382F5D8C);
            else if (left.over(mx, my) && my >= ry && my < ry + 13) g.fill(left.x, ry, left.x + LIST - 4, ry + 13, 0x1C2F5D8C);
            if (r.item.isEmpty()) Paper.icon(g, r.icon, left.x + 1, ry + 1, 11, r.faint ? 0x90FFFFFF : 0xFFFFFFFF);
            else Doll.item(g, Pages.stack(r.item), left.x + 7, ry + 6.5f, 11, 0, false);
            boolean tracked = tab == Tab.QUESTS && r.id.equals(Content.str(StoryClient.state, "tracked", ""));
            Paper.line(g, r.label, left.x + 15, ry + 3, LIST - 22 - (tracked ? 10 : 0) - (r.tail.isEmpty() ? 0 : font.width(r.tail) + 4), r.faint ? Paper.FAINT : Paper.INK);
            if (!r.tail.isEmpty()) g.drawString(font, r.tail, left.x + LIST - 7 - font.width(r.tail), ry + 3, Paper.FAINT, false);
            if (tracked) Paper.icon(g, "flag", left.x + LIST - 15, ry + 1, 11, 0xFFFFFFFF);
            ry += 13;
        }
        left.content = ry - start;
        left.end(g);
    }

    private JsonObject quest() {
        for (JsonObject q : Content.objects(StoryClient.state, "quests")) if (Content.str(q, "id", "").equals(chosen)) return q;
        return null;
    }

    private int head(GuiGraphics g, String text, int px, int py, int pw) {
        float size = Math.min(12, 12 * pw / Math.max(1, Paper.lettersWidth(text, 12)));
        Paper.letters(g, text, px, py + 2, size, Paper.INK);
        g.fill(px - 3, py + 18, px + pw, py + 19, 0x902F5D8C);
        return py + 25;
    }

    private int quest(GuiGraphics g, JsonObject q, int px, int py, int pw) {
        int ty = head(g, Content.str(q, "name", ""), px, py, pw);
        String giver = Content.str(q, "giver", "");
        if (!giver.isEmpty()) {
            Paper.icon(g, "person", px, ty - 2, 11, 0xFFFFFFFF);
            ty += Paper.text(g, "Asked by " + Doll.name(giver) + ", " + UiClient.worldName(giver.substring(0, Math.max(0, giver.indexOf(':')))), px + 14, ty, pw - 14, Paper.FAINT) + 4;
        }
        if (!done(q)) ty = now(g, q, px, ty, pw);
        ty += Paper.text(g, Content.str(q, "why", ""), px, ty, pw, Paper.INK) + 7;
        JsonObject def = Content.get("quests", chosen);
        if (def != null) ty = Pages.rewards(g, Content.strings(def, "reward"), done(q), px, ty, pw, hx, hy);
        for (JsonObject s : Content.objects(q, "steps")) {
            if (!Content.flag(s, "done", false) && !done(q)) continue;
            Paper.icon(g, "check", px, ty - 1, 10, 0xFFFFFFFF);
            ty += Paper.text(g, Content.str(s, "text", ""), px + 14, ty, pw - 16, Paper.FAINT) + 4;
        }
        if (done(q)) {
            Paper.letters(g, "Done", px, ty + 4, 9, Paper.GREEN);
            ty += 18;
        }
        return ty;
    }

    /** The one box that answers "What now?". */
    private int now(GuiGraphics g, JsonObject q, int px, int py, int pw) {
        List<JsonObject> open = UiClient.openSteps(q);
        if (open.isEmpty()) return py;
        String where = Next.where(minecraft, UiClient.questTarget(q));
        int tall = 21 + Paper.height(where, pw - 30) + 4;
        for (JsonObject s : open) tall += Paper.height(Content.str(s, "text", ""), pw - 30) + how(s, pw) + 3 + (Content.integer(s, "need", 1) > 1 ? 11 : 0);
        g.fill(px - 1, py + 1, px + pw - 1, py + tall - 1, 0x26C8973F);
        Paper.frame(g, px - 3, py - 1, pw + 4, tall + 2);
        Paper.letters(g, "What now?", px + 6, py + 6, 7, Paper.RED);
        if (chosen.equals(Content.str(StoryClient.state, "tracked", ""))) Pages.link(g, "I am stuck", px + pw - 8, py + 6, hx, hy, () -> {
            StoryClient.stuck();
            onClose();
        });
        int ty = py + 19;
        for (JsonObject s : open) {
            Paper.icon(g, "quest", px + 5, ty - 1, 10, 0xFFFFFFFF);
            ty += Paper.text(g, Content.str(s, "text", ""), px + 20, ty, pw - 30, Paper.INK);
            if (how(s, pw) > 0) ty += Paper.text(g, Content.str(s, "how", ""), px + 20, ty, pw - 30, Paper.FAINT);
            int need = Content.integer(s, "need", 1), have = Math.min(need, Content.integer(s, "have", 0));
            if (need > 1) {
                Paper.bar(g, px + 20, ty + 1, 70, 7, have / (float) need, Paper.GOLD);
                g.drawString(font, have + " of " + need, px + 95, ty, Paper.INK, false);
                ty += 11;
            }
            ty += 3;
        }
        Paper.icon(g, "arrow", px + 5, ty - 1, 10, 0xFFFFFFFF);
        Paper.text(g, where, px + 20, ty, pw - 30, Paper.GOLD);
        return py + tall + 8;
    }

    private static int how(JsonObject step, int pw) {
        String how = Content.str(step, "how", "");
        return how.isEmpty() ? 0 : Paper.height(how, pw - 30);
    }

    private int being(GuiGraphics g, int px, int py, int pw) {
        JsonObject o = Doll.json(chosen);
        boolean unknown = tab == Tab.CREATURES && !Progress.seen(chosen);
        int ty = head(g, unknown ? "Who is this?" : Doll.name(chosen), px, py, pw), ph = Math.min(112, h - 100);
        Paper.frame(g, px - 2, ty, pw + 2, ph);
        g.fill(px + 2, ty + ph - 16, px + pw - 4, ty + ph - 15, 0x402F5D8C);
        if (!Doll.draw(g, chosen, px + 6, ty + 6, pw - 14, ph - 16, yaw, unknown)) Paper.icon(g, tab == Tab.PEOPLE ? "person" : "paw", px + pw / 2f - 16, ty + ph / 2f - 16, 32, 0xFFFFFFFF);
        ty += ph + 6;
        if (o == null) return ty;
        if (unknown) return Pages.unknown(g, chosen, px, ty, pw);
        String line = Content.str(o, "job", Content.str(o, "title", ""));
        if (!line.isEmpty()) ty += Paper.text(g, line, px, ty, pw, Paper.BLUE) + 3;
        if (tab == Tab.PEOPLE) {
            List<String> idle = Content.strings(o, "idle");
            if (!idle.isEmpty()) ty += Paper.text(g, "\"" + idle.getFirst() + "\"", px, ty, pw, Paper.INK) + 3;
            return ty;
        }
        ty += Paper.text(g, Content.str(o, "text", ""), px, ty, pw, Paper.INK) + 3;
        String weak = "";
        for (String t : Content.strings(o, "traits")) {
            if (t.equals("back_weak")) weak = "Hit it from behind.";
            else if (t.equals("front_armour")) weak = "The front is armoured. Walk round it.";
            else if (t.equals("flees_light")) weak = "It does not like light.";
            else if (t.equals("weak:fire")) weak = "It burns well.";
        }
        if (!weak.isEmpty()) ty += Paper.text(g, weak, px, ty, pw, Paper.RED) + 3;
        return Pages.creature(g, chosen, o, px, ty + 3, pw);
    }

    private int find(GuiGraphics g, int px, int py, int pw) {
        for (JsonObject c : Content.objects(StoryClient.state, "collects")) {
            if (!Content.str(c, "id", "").equals(chosen)) continue;
            int have = Content.integer(c, "have", 0), need = Content.integer(c, "need", 1), ty = head(g, Content.str(c, "name", ""), px, py, pw);
            Paper.bar(g, px, ty, pw - 60, 8, have / (float) Math.max(1, need), have >= need ? Paper.GREEN : Paper.GOLD);
            g.drawString(font, have + " of " + need, px + pw - 54, ty, Paper.INK, false);
            ty += 15;
            JsonObject def = Content.get("collects", chosen);
            if (def != null) ty += Paper.text(g, Content.str(def, "text", ""), px, ty, pw, Paper.FAINT) + 5;
            for (String t : Content.strings(c, "texts")) {
                g.fill(px, ty + 3, px + 3, ty + 4, Paper.BLUE);
                ty += Paper.text(g, t, px + 8, ty, pw - 8, Paper.INK) + 3;
            }
            return ty;
        }
        return py;
    }

    private int choice(GuiGraphics g, int px, int py, int pw) {
        JsonObject v = Content.get("votes", chosen);
        if (v == null) return py;
        String picked = Facts.client.getOrDefault(Content.str(v, "fact", ""), "");
        int ty = head(g, UiClient.worldName(chosen.substring(0, chosen.indexOf(':'))), px, py, pw);
        ty += Paper.text(g, Content.str(v, "question", ""), px, ty, pw, Paper.INK) + 8;
        for (String key : List.of("keep", "free", "share", "other")) {
            JsonObject o = Content.obj(v, key);
            if (o.size() == 0) continue;
            boolean mine = key.equals(picked);
            // The ring's shape says which kind it was: closed, broken, or two linked ones.
            Paper.icon(g, key.equals("keep") ? "circle" : key.equals("free") ? "broken" : key.equals("share") ? "ring2" : "star", px, ty - 2, 12, mine ? 0xFFFFFFFF : 0x60FFFFFF);
            ty += Paper.text(g, Content.str(o, "label", key), px + 16, ty, pw - 16, mine ? Paper.BLUE : Paper.FAINT) + 2;
            if (mine) {
                ty += Paper.text(g, Content.str(o, "what", ""), px + 16, ty, pw - 16, Paper.INK) + 2;
                ty += Paper.text(g, Content.str(o, "pays", ""), px + 16, ty, pw - 16, Paper.RED) + 2;
            }
            ty += 6;
        }
        return ty;
    }

    // ---------------------------------------------------------------- hands

    private boolean hasFocusOnDoll(double mx, double my) {
        return isDragging() && right.over(mx, my);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        setDragging(true);
        if (right.over(mx, my)) for (Pages.Spot s : List.copyOf(Pages.SPOTS)) if (mx >= s.x0() && mx < s.x1() && my >= s.y0() && my < s.y1()) {
            s.press().run();
            if (GoalsPage.turned()) right.reset();
            return true;
        }
        if (!left.over(mx, my)) return true;
        int ry = left.y - left.offset(), start = ry;
        for (Row r : rows) {
            if (r.head != null) ry += ry != start ? 18 : 13;
            if (my >= ry && my < ry + 13) {
                chosen = r.id;
                GoalsPage.back();
                right.reset();
                turned = false;
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.1f));
            }
            ry += 13;
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if ((tab == Tab.PEOPLE || tab == Tab.CREATURES || tab == Tab.GEAR) && right.over(mx, my)) {
            yaw += (float) dx * 2;
            turned = true;
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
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
