package dev.worldkeepers.client.ui;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.combat.Forge;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Keeper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What all pages of the journal draw with. Every method draws from px, py on and returns where it ended. */
final class Pages {
    /** head starts a new group above this row. item: drawn instead of the icon. tail: small, at the right end. */
    record Row(String id, String label, String icon, String head, boolean faint, String item, String tail) {}

    /** What a click on the page does, filled while drawing: x0, y0, x1, y1. */
    record Spot(int x0, int y0, int x1, int y1, Runnable press) {}

    static final List<Spot> SPOTS = new ArrayList<>();
    /** A note for the mouse, drawn after the page. */
    static List<String> tip = List.of();
    static final int SOFT = 0xFF5C564B;
    private static final Map<String, ItemStack> STACKS = new HashMap<>();
    private static final boolean EMI = FabricLoader.getInstance().isModLoaded("emi");

    private Pages() {}

    static ItemStack stack(String id) {
        return STACKS.computeIfAbsent(id, k -> {
            var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(k));
            return new ItemStack(item == Items.AIR ? Items.PAPER : item);
        });
    }

    static String name(String id) {
        return stack(id).getHoverName().getString();
    }

    static boolean visited(String ns) {
        return ns.equals("firstmark") || Keeper.local.getCompound("ui_worlds").contains(ns);
    }

    /** The world the player is in. In a place that is no world of the plan it is the first one. */
    static String here() {
        String ns = UiClient.here();
        return Design.world(ns).size() == 0 ? "firstmark" : ns;
    }

    /** The worlds this player has been in: the one they are in, then the others from the newest to the first. */
    static List<String> worlds() {
        List<String> out = new ArrayList<>();
        for (JsonElement e : Design.section("worlds").asMap().values()) {
            String ns = Content.str(e.getAsJsonObject(), "id", "");
            if (visited(ns)) out.addFirst(ns);
        }
        out.remove(here());
        out.addFirst(here());
        return out;
    }

    static int have(String item) {
        Player p = Minecraft.getInstance().player;
        return p == null ? 0 : Forge.carried(p, item);
    }

    static List<Forge.Cost> missing(List<Forge.Cost> all) {
        return all.stream().filter(c -> have(c.item()) < c.need()).toList();
    }

    private static final Map<String, String> TABLE = Map.of("craft", "Craft it at a crafting table.", "loose", "Craft it at a crafting table.", "smelt", "Melt it in a furnace.", "blast", "Melt it in a blast furnace.", "smoke", "Put it in a smoker.");

    private static final Map<String, JsonObject> MADE = new HashMap<>();

    /** The recipe of the plan for a thing, in whatever world it stands, or null. */
    private static JsonObject made(String item) {
        if (MADE.isEmpty()) {
            for (String section : new String[]{"worlds", "gates"}) for (JsonElement w : Design.section(section).asMap().values()) for (JsonObject r : Content.objects(w.getAsJsonObject(), "recipes")) MADE.putIfAbsent(Content.str(r, "out", ""), r);
            for (JsonElement w : Design.section("weapons").asMap().values()) for (JsonElement e : w.getAsJsonArray()) {
                JsonObject r = e.getAsJsonArray().get(2).getAsJsonObject();
                MADE.putIfAbsent(Content.str(r, "out", ""), r);
            }
        }
        return MADE.get(item);
    }

    static List<Forge.Cost> parts(String item) {
        List<Forge.Cost> out = new ArrayList<>();
        JsonObject r = made(item);
        if (r != null) for (JsonElement in : Content.list(r, "ins")) out.add(new Forge.Cost(in.getAsJsonArray().get(0).getAsString(), in.getAsJsonArray().get(1).getAsInt()));
        return out;
    }

    /** At what one makes a thing, in plain words. "" for what is not made. */
    static String table(String item) {
        JsonObject r = made(item);
        if (r == null) return "";
        String how = Content.str(r, "how", "craft");
        if (TABLE.containsKey(how)) return TABLE.get(how);
        for (JsonElement w : Design.section("worlds").asMap().values()) for (JsonObject m : Content.objects(w.getAsJsonObject(), "machines"))
            if (Content.str(m, "how", "").equals(how)) return "You need this: " + name(Content.str(m, "id", "")) + ". " + Content.str(m, "text", "");
        return EMI ? "Click it to see how it is made." : "";
    }

    /** Where a thing comes from: gathered, or what it is made from. */
    static String where(String item) {
        String known = Forge.where(item);
        if (!known.isEmpty()) return known;
        List<Forge.Cost> parts = parts(item);
        return parts.isEmpty() ? "" : "Made from " + String.join(", ", parts.stream().map(c -> c.need() + " " + name(c.item())).toList()) + ".";
    }

    // ---------------------------------------------------------------- items

    /** Opens the recipe book at this thing. */
    static void recipe(String item) {
        if (EMI) Recipes.open(stack(item));
    }

    /** A thing under the mouse says what it is, and a click opens it. */
    static void touch(GuiGraphics g, String item, int x, int y, int w, int h, int mx, int my) {
        if (mx >= x && mx < x + w && my >= y && my < y + h) {
            g.fill(x, y, x + w, y + h, 0x1C2F5D8C);
            List<String> say = new ArrayList<>(List.of(name(item)));
            String where = where(item);
            if (!where.isEmpty()) say.add(where);
            if (EMI) say.add("Click: open its recipe");
            tip = say;
        }
        if (EMI) SPOTS.add(new Spot(x, y, x + w, y + h, () -> recipe(item)));
    }

    /** What a thing needs: a picture, how many one has, and where the rest comes from. */
    static int costs(GuiGraphics g, List<Forge.Cost> all, int px, int py, int pw, int mx, int my) {
        for (Forge.Cost c : all) {
            int have = Math.min(have(c.item()), c.need());
            boolean full = have >= c.need();
            String count = have + " of " + c.need();
            int wide = Minecraft.getInstance().font.width(count);
            touch(g, c.item(), px, py, pw, 17, mx, my);
            g.renderItem(stack(c.item()), px, py);
            Paper.line(g, name(c.item()), px + 20, py + 1, pw - 28 - wide, Paper.INK);
            g.drawString(Minecraft.getInstance().font, count, px + pw - 4 - wide, py + 1, full ? Paper.GREEN : Paper.RED, false);
            Paper.bar(g, px + 20, py + 11, pw - 24, 5, have / (float) c.need(), full ? Paper.GREEN : Paper.GOLD);
            py += 19;
            String where = full ? "" : where(c.item());
            if (!where.isEmpty()) py += Paper.text(g, where, px + 20, py, pw - 24, SOFT);
            py += 3;
        }
        return py;
    }

    /** One thing to make: its picture and name, at what, and all it needs. */
    static int make(GuiGraphics g, String item, int px, int py, int pw, int mx, int my) {
        List<Forge.Cost> parts = parts(item);
        touch(g, item, px, py, pw, 20, mx, my);
        g.renderItem(stack(item), px + 1, py + 2);
        Paper.line(g, name(item), px + 22, py + 6, pw - 24, Paper.INK);
        py += 23;
        String table = table(item), where = where(item);
        if (parts.isEmpty()) return where.isEmpty() ? py : py + Paper.text(g, where, px, py, pw, SOFT) + 3;
        py += Paper.text(g, (missing(parts).isEmpty() ? "You have everything for it. " : "") + table, px, py, pw, missing(parts).isEmpty() ? Paper.GREEN : SOFT) + 4;
        return costs(g, parts, px, py, pw, mx, my);
    }

    /** Things side by side with the name in a note at the mouse. dark: those one does not have. */
    static int shelf(GuiGraphics g, List<String> items, List<String> dark, int px, int py, int pw, int mx, int my) {
        int cols = Math.max(1, pw / 22);
        for (int i = 0; i < items.size(); i++) {
            int x = px + i % cols * 22, y = py + i / cols * 22;
            Paper.frame(g, x, y, 21, 21);
            Doll.item(g, stack(items.get(i)), x + 10.5f, y + 10.5f, 16, 0, dark.contains(items.get(i)));
            touch(g, items.get(i), x + 1, y + 1, 19, 19, mx, my);
        }
        return py + (items.size() + cols - 1) / cols * 22 + 3;
    }

    // ---------------------------------------------------------------- words

    static int head(GuiGraphics g, String text, int px, int py, int pw) {
        float size = Math.min(12, 12 * pw / Math.max(1, Paper.lettersWidth(text, 12)));
        Paper.letters(g, text, px, py + 2, size, Paper.INK);
        g.fill(px - 3, py + 18, px + pw, py + 19, 0x902F5D8C);
        return py + 25;
    }

    /** A small blue headline inside a page. */
    static int part(GuiGraphics g, String text, int px, int py, int pw) {
        Paper.fitted(g, text, px, py + 3, 7, pw, Paper.BLUE);
        return py + 15;
    }

    static int note(GuiGraphics g, String icon, String text, int px, int py, int pw, int color) {
        Paper.icon(g, icon, px, py - 1, 11, 0xFFFFFFFF);
        return py + Paper.text(g, text, px + 15, py, pw - 15, color) + 4;
    }

    /** Blue underlined words that can be clicked, ending at right. */
    static void link(GuiGraphics g, String text, int right, int y, int mx, int my, Runnable press) {
        int w = Minecraft.getInstance().font.width(text), x = right - w;
        boolean on = mx >= x - 3 && mx < right + 3 && my >= y - 3 && my < y + 11;
        g.drawString(Minecraft.getInstance().font, text, x, y, on ? Paper.RED : Paper.BLUE, false);
        g.fill(x, y + 9, right, y + 10, on ? Paper.RED : 0x902F5D8C);
        SPOTS.add(new Spot(x - 3, y - 3, right + 3, y + 11, press));
    }

    /** The same, beginning at px. Returns the y below. */
    static int linkLeft(GuiGraphics g, String text, int px, int y, int mx, int my, Runnable press) {
        link(g, text, px + Minecraft.getInstance().font.width(text), y, mx, my, press);
        return y + 15;
    }
}
