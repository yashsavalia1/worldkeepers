package dev.worldkeepers.client.ui;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.story.StoryClient;
import dev.worldkeepers.client.ui.Pages.Row;
import dev.worldkeepers.combat.Extras;
import dev.worldkeepers.combat.Forge;
import dev.worldkeepers.combat.Sets;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.economy.Income;
import dev.worldkeepers.economy.Marks;
import dev.worldkeepers.portal.Portals;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** The way through this world quest by quest, and what one can do beside it. */
final class QuestPage {
    /** So many heads fit beside a step. */
    private static final int HEADS = 4;

    private QuestPage() {}

    /** What the server says about a quest, or null when it has not begun. */
    static JsonObject state(String id) {
        for (JsonObject q : Content.objects(StoryClient.state, "quests")) if (Content.str(q, "id", "").equals(id)) return q;
        return null;
    }

    static boolean done(JsonObject q) {
        return q != null && Content.str(q, "state", "").equals("done");
    }

    static List<Row> rows() {
        List<Row> out = new ArrayList<>();
        String ns = Pages.here();
        List<JsonObject> all = Content.objects(Content.file(ns), "quests");
        for (boolean main : new boolean[]{true, false}) {
            String head = main ? "Your way through " + Portals.the(ns) : "Side quests, at any time";
            int n = 0;
            for (JsonObject def : all) {
                if (Content.str(def, "cat", "").equals("main") != main) continue;
                String id = Content.str(def, "id", "");
                JsonObject q = state(id);
                n++;
                out.add(new Row(id, (main ? n + ". " : "") + Content.str(def, "name", ""), done(q) ? "check" : q == null ? "lock" : Content.flag(q, "offer", false) ? "person" : "quest", head, q == null || done(q), "", ""));
                head = null;
            }
        }
        String head = "Also open";
        for (JsonObject q : Content.objects(StoryClient.state, "quests")) {
            String id = Content.str(q, "id", "");
            if (done(q) || out.stream().anyMatch(r -> r.id().equals(id))) continue;
            out.add(new Row(id, Content.str(q, "name", ""), "quest", head, false, "", ""));
            head = null;
        }
        return out;
    }

    // ---------------------------------------------------------------- what to craft

    /** The first weapon of the player's class in this set. */
    static String arm(String ns) {
        String mine = Keeper.local.getString("class");
        for (JsonElement w : Content.list(Design.section("weapons"), ns)) if (w.getAsJsonArray().get(1).getAsString().equalsIgnoreCase(mine)) return Content.str(w.getAsJsonArray().get(2).getAsJsonObject(), "out", "");
        return ns + ":set_weapon";
    }

    /** The pieces of an armor that are not in the bag and not worn. The first one stands for the next thing to make. */
    static String piece(String ns) {
        for (String p : List.of("set_chest", "set_legs", "set_helmet", "set_boots")) if (BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(ns + ":" + p)) && Pages.have(ns + ":" + p) == 0) return ns + ":" + p;
        return ns + ":set_chest";
    }

    /** The thing that brings a set or the tools of a world to the next step, or "" when nothing is left. */
    static String next(String ns, String track) {
        if (track.equals("tools")) {
            for (int n = 1; n <= 3; n++) if (!Keeper.local.getCompound("tools").getBoolean(ns + ":" + n)) return Sets.needs(ns, "tools", n);
            return "";
        }
        int level = Sets.level(Keeper.local, ns, track);
        return level >= Sets.MOST ? "" : level > 0 ? Sets.needs(ns, track, level + 1) : track.equals("weapon") ? arm(ns) : piece(ns);
    }

    /** What an open step wants somebody to make or get, or "". */
    static String thing(JsonObject quest, JsonObject step) {
        List<String> items = Content.strings(step, "items");
        if (!items.isEmpty()) return items.getFirst();
        for (JsonObject s : Content.objects(Content.get("quests", Content.str(quest, "id", "")), "steps")) {
            if (!Content.str(s, "id", "").equals(Content.str(step, "id", ""))) continue;
            for (String want : Content.strings(s, "want")) {
                String[] many = want.split("\\*"), k = many[0].split(":");
                if (k.length != 2 || !List.of("weapon", "armor", "tools").contains(k[0])) continue;
                return SetPage.level(k[1], k[0]) >= (many.length > 1 ? Integer.parseInt(many[1]) : 1) ? "" : next(k[1], k[0]);
            }
        }
        return "";
    }

    // ---------------------------------------------------------------- the page

    static int draw(GuiGraphics g, String id, int px, int py, int pw, int mx, int my) {
        JsonObject q = state(id), def = Content.get("quests", id);
        if (q == null && def == null) return py;
        boolean done = done(q), offer = q != null && Content.flag(q, "offer", false);
        int ty = Pages.head(g, Content.str(q == null ? def : q, "name", ""), px, py, pw);
        JsonObject who = Content.get("npcs", Content.str(q == null ? def : q, "giver", ""));
        if (who != null) ty = Pages.note(g, "person", Content.str(who, "name", "") + ", " + low(Content.str(who, "job", "")) + ". " + Content.str(who, "where", ""), px, ty, pw, Paper.FAINT);
        String says = Content.str(def == null ? q : def, "why", "");
        if (!says.isEmpty()) ty += Paper.text(g, "\"" + says + "\"", px, ty, pw, Paper.INK) + 6;
        if (q == null) {
            List<String> first = Content.strings(def, "after").stream().filter(a -> !done(state(a))).map(a -> Content.str(Content.get("quests", a), "name", "")).filter(s -> !s.isEmpty()).toList();
            if (!first.isEmpty()) ty = Pages.note(g, "lock", "First comes: " + String.join(", ", first) + ".", px, ty, pw, Paper.RED) + 2;
        } else if (!done) ty = now(g, q, px, ty, pw, mx, my);
        if (def != null) {
            ty = Pages.part(g, done ? "What you did" : "What there is to do", px, ty, pw);
            for (JsonObject s : Content.objects(def, "steps")) {
                String step = Content.str(s, "id", "");
                JsonObject mine = offer || q == null ? null : Content.objects(q, "steps").stream().filter(o -> Content.str(o, "id", "").equals(step)).findFirst().orElse(null);
                boolean over = done || mine != null && Content.flag(mine, "done", false);
                List<JsonObject> friends = Content.objects(StoryClient.state, "friends").stream().filter(o -> Content.str(Content.obj(o, "at"), id, "").equals(step)).limit(HEADS).toList();
                int room = friends.size() * 10, top = ty;
                ty = Pages.note(g, over ? "check" : "circle", Content.str(s, "text", ""), px, ty, pw - room, over ? Paper.FAINT : Paper.INK);
                for (int i = 0; i < friends.size(); i++) head(g, friends.get(i), px + pw - room + i * 10 + 2, top, mx, my);
                String by = mine == null ? "" : Content.str(mine, "by", "");
                if (!by.isEmpty()) ty += Paper.text(g, by, px + 15, ty - 2, pw - 15, Paper.BLUE) + 2;
            }
            ty = pay(g, def, id, done, px, ty + 2, pw, mx, my);
        }
        return ty;
    }

    /** A friend who is at this step. */
    private static void head(GuiGraphics g, JsonObject friend, int x, int y, int mx, int my) {
        UUID id = UUID.fromString(Content.str(friend, "id", ""));
        var net = Minecraft.getInstance().getConnection();
        var info = net == null ? null : net.getPlayerInfo(id);
        PlayerFaceRenderer.draw(g, info == null ? DefaultPlayerSkin.get(id) : info.getSkin(), x, y, 8);
        if (mx >= x && mx < x + 8 && my >= y && my < y + 8) Pages.tip = List.of(Content.str(friend, "name", "") + " is at this step.");
    }

    private static String low(String s) {
        return s.isEmpty() ? s : Character.toLowerCase(s.charAt(0)) + s.substring(1);
    }

    /** The one box that answers "What now?". */
    private static int now(GuiGraphics g, JsonObject q, int px, int py, int pw, int mx, int my) {
        List<JsonObject> open = UiClient.openSteps(q);
        if (open.isEmpty()) return py;
        int end = box(g, q, open, px, py, pw, mx, my, false);
        g.fill(px - 1, py + 1, px + pw - 1, end - 1, 0x26C8973F);
        Paper.frame(g, px - 3, py - 1, pw + 4, end - py + 2);
        return box(g, q, open, px, py, pw, mx, my, true) + 8;
    }

    /** Measures without drawing first: the frame has to lie under the words. */
    private static int box(GuiGraphics g, JsonObject q, List<JsonObject> open, int px, int py, int pw, int mx, int my, boolean draw) {
        if (draw) {
            Paper.letters(g, "What now?", px + 6, py + 6, 7, Paper.RED);
            if (Content.str(q, "id", "").equals(Content.str(StoryClient.state, "tracked", ""))) Pages.link(g, "I am stuck", px + pw - 8, py + 6, mx, my, () -> {
                StoryClient.stuck();
                Minecraft.getInstance().setScreen(null);
            });
        }
        int ty = py + 19, tw = pw - 30;
        for (JsonObject s : open) {
            String text = Content.str(s, "text", "");
            if (draw) {
                Paper.icon(g, "quest", px + 5, ty - 1, 10, 0xFFFFFFFF);
                Paper.text(g, text, px + 20, ty, tw, Paper.INK);
            }
            ty += Paper.height(text, tw) + 2;
            int need = Content.integer(s, "need", 1), have = Math.min(need, Content.integer(s, "have", 0));
            if (need > 1) {
                if (draw) {
                    Paper.bar(g, px + 20, ty + 1, 70, 7, have / (float) need, Paper.GOLD);
                    g.drawString(Minecraft.getInstance().font, have + " of " + need, px + 95, ty, Paper.INK, false);
                }
                ty += 12;
            }
            String thing = thing(q, s);
            if (thing.isEmpty()) continue;
            // The height of the things does not depend on where they are drawn, so they measure themselves off the page.
            ty = draw ? Pages.make(g, thing, px + 20, ty + 1, tw, mx, my) : height(thing, ty + 1, tw);
        }
        String where = Next.where(Minecraft.getInstance(), UiClient.questTarget(q));
        if (draw) {
            Paper.icon(g, "arrow", px + 5, ty - 1, 10, 0xFFFFFFFF);
            Paper.text(g, where, px + 20, ty, tw, Paper.GOLD);
        }
        return ty + Paper.height(where, tw) + 4;
    }

    /** The y at which {@link Pages#make} ends. */
    private static int height(String item, int y, int pw) {
        List<Forge.Cost> parts = Pages.parts(item);
        String where = Pages.where(item);
        y += 23;
        if (parts.isEmpty()) return where.isEmpty() ? y : y + Paper.height(where, pw) + 3;
        y += Paper.height((Pages.missing(parts).isEmpty() ? "You have everything for it. " : "") + Pages.table(item), pw) + 4;
        for (Forge.Cost c : parts) {
            String from = Pages.have(c.item()) >= c.need() ? "" : Pages.where(c.item());
            y += 22 + (from.isEmpty() ? 0 : Paper.height(from, pw - 24));
        }
        return y;
    }

    /** What a quest pays: the words of the plan, the things, the special weapon, marks and experience. */
    private static int pay(GuiGraphics g, JsonObject def, String id, boolean done, int px, int py, int pw, int mx, int my) {
        int ty = Pages.part(g, done ? "You got" : "You get", px, py, pw);
        String gives = Content.str(def, "gives", ""), ns = id.substring(0, id.indexOf(':')), key = id.substring(id.indexOf(':') + 1);
        if (!gives.isEmpty()) ty = Pages.note(g, "chest", gives + (gives.endsWith(".") ? "" : "."), px, ty, pw, Paper.INK);
        for (Extras.Extra x : Extras.at("quest", ns + "/" + key)) {
            if (!done && !x.clazz().equals(Keeper.local.getString("class"))) {
                ty = Pages.note(g, "star", "One free pull on the Weapon Banner.", px, ty, pw, Paper.INK);
                continue;
            }
            g.renderItem(Pages.stack(x.id()), px - 2, ty - 2);
            Paper.line(g, "Special weapon: " + x.name(), px + 18, ty + 3, pw - 18, Paper.INK);
            Pages.touch(g, x.id(), px - 2, ty - 2, pw, 17, mx, my);
            ty += 18;
        }
        long marks = Design.world(ns).size() == 0 ? 0 : Income.quest(ns, key);
        if (marks > 0) ty = Pages.note(g, "shop", Marks.text(marks), px, ty, pw, Paper.INK);
        int xp = Content.integer(def, "xp", 0);
        return xp > 0 ? Pages.note(g, "star", xp + " XP for your own level", px, ty, pw, Paper.INK) : ty;
    }
}
