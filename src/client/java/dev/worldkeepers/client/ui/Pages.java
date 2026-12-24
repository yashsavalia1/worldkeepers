package dev.worldkeepers.client.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.combat.Accessories;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.ui.UiSystem;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The right-hand pages of the logbook part. Every method draws from px, py on and returns where it ended. */
final class Pages {
    private static final Map<String, ItemStack> STACKS = new HashMap<>();
    /** What a click on the page does, filled while drawing: x0, y0, x1, y1. */
    record Spot(int x0, int y0, int x1, int y1, Runnable press) {}

    static final List<Spot> SPOTS = new ArrayList<>();
    /** A note for the mouse, drawn after the page. */
    static List<String> tip = List.of();

    private Pages() {}

    static ItemStack stack(String id) {
        return STACKS.computeIfAbsent(id, k -> new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(k))));
    }

    private static Font font() {
        return Minecraft.getInstance().font;
    }

    private static float turn() {
        return System.currentTimeMillis() % 9000 / 25f;
    }

    static int note(GuiGraphics g, String icon, String text, int px, int py, int pw, int color) {
        Paper.icon(g, icon, px, py - 1, 11, 0xFFFFFFFF);
        return py + Paper.text(g, text, px + 15, py, pw - 15, color) + 4;
    }

    /** What a quest pays: a picture, how much, and in the note at the mouse what it is good for. */
    static int rewards(GuiGraphics g, List<String> rewards, boolean got, int px, int py, int pw, int mx, int my) {
        List<GoalsPage.Gift> gifts = rewards.stream().map(GoalsPage::gift).filter(java.util.Objects::nonNull).toList();
        if (gifts.isEmpty()) return py;
        int cols = pw >= 210 ? 2 : 1, cw = (pw - 8) / cols, tall = 19 + (gifts.size() + cols - 1) / cols * 19;
        g.fill(px - 1, py + 1, px + pw - 1, py + tall + 3, 0x182F5D8C);
        Paper.letters(g, got ? "You got" : "Your reward", px + 5, py + 6, 7, Paper.BLUE);
        for (int i = 0; i < gifts.size(); i++) {
            GoalsPage.Gift o = gifts.get(i);
            int x = px + 5 + i % cols * cw, y = py + 17 + i / cols * 19;
            if (o.item().isEmpty()) Paper.icon(g, o.icon(), x + 1, y + 1, 14, 0xFFFFFFFF);
            else g.renderItem(o.item(), x, y);
            Paper.line(g, o.name(), x + 20, y + 5, cw - 26, Paper.INK);
            if (mx >= x && mx < x + cw - 4 && my >= y && my < y + 18) tip = o.good().isEmpty() ? List.of(o.name()) : List.of(o.name(), o.good());
        }
        return py + tall + 9;
    }

    // ---------------------------------------------------------------- creatures

    /** Below the picture: numbers, drops, home. */
    static int creature(GuiGraphics g, String id, JsonObject o, int px, int py, int pw) {
        boolean great = Progress.great(id);
        int kills = Math.max(Progress.log("kills").getInt(id), Progress.wins(id)), encores = Keeper.local.getCompound("encores").getInt(id), ticks = Keeper.local.getCompound("times").getInt(id);
        int ty = py;
        List<String[]> facts = new ArrayList<>();
        facts.add(new String[]{great ? "Beaten" : "Kills", kills == 0 ? "not yet" : kills + (kills == 1 ? " time" : " times")});
        if (great) {
            facts.add(new String[]{"Best time", ticks == 0 ? "none yet" : ticks >= 1200 ? "%d:%02d".formatted(ticks / 1200, ticks / 20 % 60) : ticks / 20 + " s"});
            facts.add(new String[]{"Shown again", encores == 0 ? "none yet" : String.valueOf(encores)});
        }
        int cw = pw / Math.max(3, facts.size());
        for (int i = 0; i < facts.size(); i++) {
            Paper.line(g, facts.get(i)[0], px + i * cw, ty, cw - 4, Paper.FAINT);
            Paper.line(g, facts.get(i)[1], px + i * cw, ty + 10, cw - 4, kills == 0 ? Paper.FAINT : Paper.INK);
        }
        ty += 25;
        ty = note(g, "map", Progress.home(id), px, ty, pw, Paper.INK);
        if (great && kills > 0) ty = note(g, "bell", "The stone at its place shows the same fight again. Sneak while you ring, and the museum shows it once more: harder, and better paid.", px, ty, pw, Paper.FAINT);
        List<String> drops = new ArrayList<>();
        for (String key : new String[]{"first", "drops"}) for (JsonElement e : Content.list(o, key)) {
            String item = e.getAsJsonArray().get(0).getAsString();
            if (!drops.contains(item)) drops.add(item);
        }
        if (drops.isEmpty()) return ty;
        if (kills == 0) return note(g, "chest", "It carries " + (drops.size() == 1 ? "something" : Progress.count(drops.size()) + " kinds of things") + ". Beat it to see what.", px, ty, pw, Paper.FAINT);
        Paper.icon(g, "chest", px, ty + 2, 11, 0xFFFFFFFF);
        int x = px + 15;
        for (String item : drops) {
            if (x + 18 > px + pw) {
                x = px + 15;
                ty += 18;
            }
            g.renderItem(stack(item), x, ty);
            x += 18;
        }
        return ty + 22;
    }

    /** Somebody not met yet. */
    static int unknown(GuiGraphics g, String id, int px, int py, int pw) {
        int ty = py + Paper.text(g, Progress.great(id) ? "You have not met. It would remember." : "You have not met yet.", px, py, pw, Paper.INK) + 5;
        return note(g, "question", Progress.home(id), px, ty, pw, Paper.FAINT);
    }

    // ---------------------------------------------------------------- weapons, armour, trinkets

    /** A relic on its own page. */
    static int relic(GuiGraphics g, JsonObject family, int px, int py, int pw, int ph, float yaw) {
        JsonObject relic = Content.obj(family, "relic"), weapon = Content.objects(family, "weapons").getFirst();
        String item = Content.str(weapon, "item", "");
        boolean owned = Progress.owned(item);
        Paper.frame(g, px - 2, py, pw + 2, ph);
        Paper.glow(g, px + pw / 2f, py + ph / 2f, ph * .8f, owned ? 0x50FFD27A : 0x302F5D8C);
        Doll.item(g, stack(item), px + pw / 2f, py + ph / 2f, ph * .95f, yaw, !owned);
        int ty = py + ph + 7;
        String type = Content.str(weapon, "type", "");
        ty += Paper.text(g, owned ? "Relic, " + type + ". There is only one." : "Relic, " + type + ". Not in your hands yet.", px, ty, pw, Paper.BLUE) + 3;
        if (owned) {
            ty = note(g, "star", Content.str(relic, "skill", ""), px, ty, pw, Paper.RED) - 2;
            ty += Paper.text(g, Content.str(family, "text", ""), px, ty, pw, Paper.INK) + 5;
        }
        String lore = Content.str(relic, "lore", "");
        if (!lore.isEmpty()) ty += Paper.text(g, "\"" + lore + "\"", px, ty, pw, Paper.FAINT) + 5;
        return owned ? ty : note(g, "question", Progress.source(item), px, ty, pw, Paper.INK);
    }

    /** Several things side by side: a weapon family, the armour of a world, its trinkets. */
    static int shelf(GuiGraphics g, List<String> items, Map<String, String> notes, int px, int py, int pw, int mx, int my) {
        int cols = Math.max(3, pw / 62), cw = pw / cols, ch = 58;
        for (int i = 0; i < items.size(); i++) {
            String id = items.get(i);
            int x = px + i % cols * cw, y = py + i / cols * ch;
            boolean owned = Progress.owned(id), on = mx >= x && mx < x + cw - 4 && my >= y && my < y + ch - 4;
            Paper.frame(g, x - 2, y, cw - 2, ch - 4);
            if (on) g.fill(x, y + 2, x + cw - 6, y + ch - 6, 0x202F5D8C);
            Doll.item(g, stack(id), x + (cw - 6) / 2f, y + (ch - 4) / 2f, 38, on ? turn() : 0, !owned);
            if (owned) Paper.icon(g, "check", x + cw - 16, y + 2, 10, 0xFFFFFFFF);
            if (on) {
                tip = new ArrayList<>(List.of(Progress.itemName(id), owned ? Progress.text(id) : notes.getOrDefault(id, "")));
                tip.removeIf(String::isEmpty);
            }
        }
        return py + (items.size() + cols - 1) / cols * ch + 2;
    }

    private static final String[] PLACES = {"Amulet", "Ring", "Ring", "Belt", "Charm", "Charm", "Charm"};

    /** You, the seven small places, the set of the armour and what belongs together. */
    static int wear(GuiGraphics g, int px, int py, int pw, int mx, int my) {
        var player = Minecraft.getInstance().player;
        if (player == null) return py;
        List<String> ids = Accessories.ids(player);
        int doll = Math.min(92, pw / 3), row = 18, tall = Math.max(118, ids.size() * row + 2), rx = px + doll + 10, rw = pw - doll - 10;
        Paper.frame(g, px - 2, py, doll + 2, tall);
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, px, py + 6, px + doll - 2, py + tall - 6, (int) (tall * .4f), .1f, mx < 0 ? px + doll : mx, mx < 0 ? py + 30 : my, player);
        for (int i = 0; i < ids.size(); i++) {
            int y = py + i * row;
            String id = ids.get(i);
            boolean on = mx >= rx && mx < rx + rw && my >= y && my < y + row;
            Paper.sprite(g, "field", rx, y, 17, 17);
            if (on) g.fill(rx + 18, y, rx + rw, y + row - 1, 0x1C2F5D8C);
            Paper.line(g, ids.size() == PLACES.length ? PLACES[i] : (i + 1) + ".", rx + 21, y + 5, 36, Paper.FAINT);
            if (id.isEmpty()) {
                Paper.line(g, "free", rx + 60, y + 5, rw - 60, 0xFFB5AD9C);
                continue;
            }
            g.renderItem(stack(id), rx, y);
            Paper.line(g, Progress.itemName(id), rx + 60, y + 5, rw - 60, Paper.INK);
            JsonObject o = Content.get("accessories", id);
            if (on && o != null) tip = List.of(Content.str(o, "name", ""), Content.str(o, "text", ""));
        }
        int ty = py + tall + 7;
        String set = "";
        for (JsonObject a : Content.all("armours").values()) for (JsonElement weight : Content.obj(a, "items").asMap().values()) {
            int worn = 0;
            for (ItemStack s : player.getArmorSlots()) if (!s.isEmpty() && weight.getAsJsonObject().asMap().values().stream().anyMatch(e -> e.getAsString().equals(BuiltInRegistries.ITEM.getKey(s.getItem()).toString()))) worn++;
            if (worn == 4) set = Content.str(a, "name", "") + ": " + Content.str(a, "text", "");
            else if (worn > 1 && set.isEmpty()) set = Content.str(a, "name", "") + ", " + worn + " of 4. The whole set can do something.";
        }
        ty = note(g, "flag", set.isEmpty() ? "No armour of a set. Four pieces of one weight and one name do more than protect." : set, px, ty, pw, set.isEmpty() ? Paper.FAINT : Paper.INK);
        boolean any = false;
        for (JsonObject p : Progress.gear("pair")) {
            boolean a = ids.contains(Content.str(p, "a", "")), b = ids.contains(Content.str(p, "b", ""));
            if (!a && !b) continue;
            any = true;
            String other = Progress.itemName(Content.str(p, a ? "b" : "a", ""));
            ty = note(g, "ring2", a && b ? Content.str(p, "name", "") + ": " + Content.str(p, "text", "") : Progress.itemName(Content.str(p, a ? "a" : "b", "")) + " and " + other + ". " + Content.str(p, "hint", "They would like each other."), px, ty, pw, a && b ? Paper.GOLD : Paper.FAINT);
        }
        return any ? ty : note(g, "ring2", "Some small things belong together. Wear both and see.", px, ty, pw, Paper.FAINT);
    }

    // ---------------------------------------------------------------- feats

    private static void wear(String feat) {
        Keeper.local.putString("title", feat);
        if (ClientPlayNetworking.canSend(UiSystem.Ask.TYPE)) ClientPlayNetworking.send(new UiSystem.Ask("title", feat));
        Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(dev.worldkeepers.core.Sounds.get("sfx.stamp"), 1, .6f));
    }

    static int feats(GuiGraphics g, List<JsonObject> feats, int px, int py, int pw, int mx, int my) {
        String worn = Keeper.local.getString("title"), name = Minecraft.getInstance().getUser().getName();
        JsonObject now = Content.get("feats", worn);
        String title = now == null ? "" : Content.str(now, "title", "");
        String full = name + (title.isEmpty() ? "" : title.startsWith("the ") || title.startsWith("of ") ? " " + title : ", " + title);
        int ty = py;
        Paper.icon(g, "crown", px, ty - 2, 12, title.isEmpty() ? 0x70FFFFFF : 0xFFFFFFFF);
        Paper.line(g, full, px + 16, ty, pw - 60, title.isEmpty() ? Paper.FAINT : Paper.GOLD);
        if (!title.isEmpty()) link(g, "take it off", px + pw - 2, ty, mx, my, () -> wear(""));
        ty += 15;
        for (JsonObject f : feats) {
            String id = Content.str(f, "id", ""), own = Content.str(f, "title", "");
            boolean done = Progress.earned(f), hidden = !done && Content.flag(f, "secret", false);
            int need = Content.integer(f, "count", 1), have = Math.min(need, Progress.feat(id));
            String how = hidden ? "Nobody will tell you how. That is the point." : Content.str(f, "how", "");
            int tall = 15 + Paper.height(how, pw - 30) + (!done && !hidden && need > 1 ? 11 : 0) + (own.isEmpty() || hidden ? 0 : 11);
            g.fill(px - 2, ty, px + pw, ty + tall + 2, done ? 0x24C8973F : 0x0E2F5D8C);
            Paper.icon(g, hidden ? "question" : "star", px + 2, ty + 4, 18, done ? 0xFFFFFFFF : 0x48FFFFFF);
            int y = ty + 4;
            Paper.line(g, hidden ? "A secret" : Content.str(f, "name", ""), px + 26, y, pw - 30, done ? Paper.INK : 0xFF5C564B);
            y += 11;
            y += Paper.text(g, how, px + 26, y, pw - 30, Paper.FAINT);
            if (!done && !hidden && need > 1) {
                Paper.bar(g, px + 26, y + 1, Math.min(110, pw - 80), 7, have / (float) need, Paper.GOLD);
                g.drawString(font(), have + " of " + need, px + 32 + Math.min(110, pw - 80), y + 1, Paper.INK, false);
                y += 11;
            }
            if (!own.isEmpty() && !hidden) {
                Paper.line(g, "Title: " + own, px + 26, y, pw - 80, done ? Paper.GOLD : Paper.FAINT);
                if (done && !id.equals(worn)) link(g, "wear it", px + pw - 4, y, mx, my, () -> wear(id));
                else if (id.equals(worn)) g.drawString(font(), "worn", px + pw - 4 - font().width("worn"), y, Paper.GREEN, false);
            }
            ty += tall + 6;
        }
        return ty;
    }

    /** Blue underlined words that can be clicked, ending at right. */
    static void link(GuiGraphics g, String text, int right, int y, int mx, int my, Runnable press) {
        int w = font().width(text), x = right - w;
        boolean on = mx >= x - 3 && mx < right + 3 && my >= y - 3 && my < y + 11;
        g.drawString(font(), text, x, y, on ? Paper.RED : Paper.BLUE, false);
        g.fill(x, y + 9, right, y + 10, on ? Paper.RED : 0x902F5D8C);
        SPOTS.add(new Spot(x - 3, y - 3, right + 3, y + 11, press));
    }

    // ---------------------------------------------------------------- records

    static int record(GuiGraphics g, JsonObject r, int px, int py, int pw) {
        String id = Content.str(r, "id", "");
        boolean mine = Keeper.local.getCompound("records").contains(id);
        int ty = py;
        Paper.line(g, UiClient.worldName(Progress.ns(id)), px, ty, pw, Paper.BLUE);
        ty += 15;
        Paper.icon(g, "crown", px, ty - 1, 22, mine ? 0xFFFFFFFF : 0x48FFFFFF);
        Paper.line(g, "Your best", px + 28, ty, pw - 28, Paper.FAINT);
        Paper.letters(g, mine ? Feats.format(r, Keeper.local.getCompound("records").getDouble(id)) : "Not tried yet", px + 28, ty + 11, 10, mine ? Paper.INK : Paper.FAINT);
        ty += 32;
        ty += Paper.text(g, Content.flag(r, "low", false) ? "Less is better. The clock has no opinion, it just counts." : "More is better. Somebody writes it down.", px, ty, pw, Paper.FAINT) + 8;
        JsonArray board = Content.list(UiClient.boards, id);
        if (board.isEmpty()) return ty;
        Paper.letters(g, "In this world", px, ty, 7, Paper.BLUE);
        ty += 13;
        for (int i = 0; i < board.size(); i++) {
            JsonObject line = board.get(i).getAsJsonObject();
            String value = Feats.format(r, Content.num(line, "value", 0));
            if (i % 2 == 0) g.fill(px - 2, ty - 2, px + pw, ty + 10, 0x142F5D8C);
            g.drawString(font(), (i + 1) + ".", px, ty, Paper.FAINT, false);
            Paper.line(g, Content.str(line, "name", ""), px + 16, ty, pw - 22 - font().width(value), i == 0 ? Paper.GOLD : Paper.INK);
            g.drawString(font(), value, px + pw - 2 - font().width(value), ty, Paper.INK, false);
            ty += 12;
        }
        return ty;
    }

    // ---------------------------------------------------------------- worlds

    static int world(GuiGraphics g, String ns, int px, int py, int pw) {
        List<Progress.Need> all = Progress.world(ns);
        JsonObject world = Content.world(ns);
        int percent = Progress.percent(all), ty = py;
        ty += Paper.text(g, Content.str(world, "subtitle", ""), px, ty, pw, Paper.FAINT) + 6;
        String big = percent + "%";
        Paper.letters(g, big, px, ty, 15, percent == 100 ? Paper.GREEN : Paper.INK);
        int bx = px + (int) Paper.lettersWidth("100%", 15) + 8;
        Paper.bar(g, bx, ty + 3, pw - (bx - px), 11, percent / 100f, percent == 100 ? Paper.GREEN : Paper.GOLD);
        ty += 26;
        for (Progress.Need n : all) {
            boolean full = n.have() >= n.need();
            Paper.icon(g, full ? "check" : n.icon(), px, ty - 2, 12, 0xFFFFFFFF);
            String count = n.have() + "/" + n.need();
            int cw = font().width(count);
            Paper.line(g, n.name(), px + 17, ty, pw - 24 - cw, full ? Paper.GREEN : Paper.INK);
            g.drawString(font(), count, px + pw - cw, ty, full ? Paper.GREEN : Paper.INK, false);
            ty += 10;
            if (!full) ty += Paper.text(g, n.words(), px + 17, ty, pw - 24 - cw, Paper.FAINT);
            ty += 5;
        }
        if (percent == 100) ty += Paper.text(g, "Nothing is left to do here. Come anyway.", px, ty, pw, Paper.GREEN);
        return ty;
    }
}
