package dev.worldkeepers.client.ui;

import com.google.gson.JsonObject;
import dev.worldkeepers.boss.Bosses;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.travel.TravelClient;
import dev.worldkeepers.client.ui.Pages.Row;
import dev.worldkeepers.combat.Extras;
import dev.worldkeepers.combat.Forge;
import dev.worldkeepers.combat.Sets;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Keeper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The world the player is in: its dungeons, the places to search and the final boss. */
final class WorldPage {
    private static final Map<String, String> HEADS = new LinkedHashMap<>();

    static {
        HEADS.put("dungeon", "Dungeons");
        HEADS.put("boss", "Final boss");
        HEADS.put("small", "Places to search");
        HEADS.put("town", "Town");
    }

    private WorldPage() {}

    private static JsonObject place(String ns, String id) {
        for (JsonObject p : Content.objects(Design.world(ns), "places")) if (Content.str(p, "id", "").equals(id)) return p;
        return null;
    }

    /** What the server knows about it: where the next one is, how many are done. Empty until it says so. */
    private static JsonObject news(String ns, String id) {
        if (Content.str(UiClient.world, "ns", "").equals(ns)) for (JsonObject p : Content.objects(UiClient.world, "places")) if (Content.str(p, "id", "").equals(id)) return p;
        return new JsonObject();
    }

    private static int wins(String ns, String id) {
        Bosses.Boss b = Bosses.of(ns + "/" + id);
        return b == null ? 0 : b.mobs().stream().mapToInt(m -> Keeper.local.getCompound("bosses").getInt(m)).max().orElse(0);
    }

    static List<Row> rows() {
        String ns = Pages.here();
        List<Row> out = new ArrayList<>(List.of(new Row("world", UiClient.worldName(ns), "sun", null, false, "", "")));
        HEADS.forEach((kind, title) -> {
            String head = title;
            for (JsonObject p : Content.objects(Design.world(ns), "places")) {
                if (!Content.str(p, "kind", "").equals(kind)) continue;
                String id = Content.str(p, "id", "");
                boolean done = wins(ns, id) > 0 || Content.integer(news(ns, id), "count", 0) > 0;
                int level = Content.integer(p, "level", 0);
                out.add(new Row(id, Content.str(p, "name", ""), done ? "check" : switch (kind) {
                    case "dungeon" -> "door";
                    case "boss" -> "crown";
                    case "town" -> "house";
                    default -> "eye";
                }, head, false, "", level > 0 && !kind.equals("small") ? "level " + level : ""));
                head = null;
            }
        });
        return out;
    }

    static int draw(GuiGraphics g, String id, int px, int py, int pw, int mx, int my) {
        String ns = Pages.here();
        JsonObject world = Design.world(ns), p = place(ns, id);
        return p == null ? world(g, ns, world, px, py, pw, mx, my) : place(g, ns, p, px, py, pw, mx, my);
    }

    // ---------------------------------------------------------------- the whole world

    private static int world(GuiGraphics g, String ns, JsonObject world, int px, int py, int pw, int mx, int my) {
        int ty = Pages.head(g, UiClient.worldName(ns), px, py, pw);
        ty += Paper.text(g, Content.str(world, "problem", ""), px, ty, pw, Paper.INK) + 6;
        String map = ns + ":world_map";
        boolean has = Content.flag(UiClient.world, "map", false) || Pages.have(map) > 0;
        ty = Pages.part(g, "How this world goes", px, ty, pw);
        ty = Pages.note(g, has ? "check" : "circle", has ? "You have the map. Press " + UiClient.MAP.getTranslatedKeyMessage().getString() + " to see the dungeons and the boss." : "Craft the " + Pages.name(map) + ". It shows the dungeons and the boss.", px, ty, pw, Paper.INK);
        if (!has) ty = Pages.make(g, map, px + 15, ty, pw - 15, mx, my);
        int weapon = SetPage.level(ns, "weapon"), armor = SetPage.level(ns, "armor"), least = Math.min(weapon, armor);
        ty = Pages.note(g, least > 0 ? "check" : "circle", "Make the " + Sets.name(ns) + " weapon and armor.", px, ty, pw, Paper.INK);
        List<JsonObject> all = Content.objects(world, "places").stream().filter(o -> Content.str(o, "kind", "").equals("dungeon")).toList();
        long won = all.stream().filter(o -> wins(ns, Content.str(o, "id", "")) > 0).count();
        ty = Pages.note(g, won == all.size() ? "check" : "circle", "Beat the dungeons. You have beaten " + won + " of " + all.size() + ".", px, ty, pw, Paper.INK);
        ty = Pages.note(g, least >= Sets.MOST ? "check" : "circle", "Bring weapon and armor to level 5. " + yours(weapon, armor), px, ty, pw, Paper.INK);
        Bosses.Boss last = Bosses.last(ns);
        if (last != null) {
            boolean beaten = last.mobs().stream().anyMatch(m -> Keeper.local.getCompound("bosses").getInt(m) > 0);
            ty = Pages.note(g, beaten ? "check" : "circle", "Craft the " + last.summon().getHoverName().getString() + ", call the boss with it and beat " + last.name().replaceFirst("^The ", "the ") + ".", px, ty, pw, Paper.INK);
        }
        List<String> tips = Content.strings(world, "tips");
        if (tips.isEmpty()) return ty;
        ty = Pages.part(g, "Good to know", px, ty + 2, pw);
        for (String t : tips) ty = Pages.note(g, "star", t, px, ty, pw, Pages.SOFT);
        return ty;
    }

    private static String yours(int weapon, int armor) {
        return weapon + armor == 0 ? "You have neither of them yet." : "Yours: weapon " + (weapon == 0 ? "none" : weapon) + ", armor " + (armor == 0 ? "none" : armor) + ".";
    }

    // ---------------------------------------------------------------- one place

    private static int place(GuiGraphics g, String ns, JsonObject p, int px, int py, int pw, int mx, int my) {
        String id = Content.str(p, "id", ""), kind = Content.str(p, "kind", ""), name = Content.str(p, "name", "");
        int ty = Pages.head(g, name, px, py, pw), level = Content.integer(p, "level", 0), wins = wins(ns, id);
        ty += Paper.text(g, Content.str(p, "inside", ""), px, ty, pw, Paper.INK) + 5;
        boolean fight = kind.equals("dungeon") || kind.equals("boss");
        if (fight && level > 0) {
            int weapon = SetPage.level(ns, "weapon"), armor = SetPage.level(ns, "armor");
            boolean ready = Math.min(weapon, armor) >= level;
            ty = Pages.note(g, "sword", "Good with the " + Sets.name(ns) + " Set at level " + level + ". " + yours(weapon, armor), px, ty, pw, ready ? Paper.GREEN : Paper.RED);
        }
        ty = way(g, ns, p, px, ty, pw, mx, my);
        List<Forge.Cost> need = Content.strings(p, "need").stream().filter(n -> n.contains(":")).map(n -> new Forge.Cost(n, 1)).toList();
        if (!need.isEmpty()) {
            ty = Pages.part(g, kind.equals("boss") ? "This calls the boss" : "You need this to get in", px, ty, pw);
            for (Forge.Cost c : need) ty = Pages.have(c.item()) > 0 ? Pages.costs(g, List.of(c), px, ty, pw, mx, my) : Pages.make(g, c.item(), px, ty, pw, mx, my);
        }
        String boss = Content.str(p, "boss", "");
        if (!boss.isEmpty()) {
            ty = Pages.part(g, kind.equals("boss") ? "Final boss: " + boss : "Miniboss: " + boss, px, ty, pw);
            Bosses.Boss b = Bosses.of(ns + "/" + id);
            if (b != null && !b.mobs().isEmpty()) {
                Paper.frame(g, px - 2, ty, pw + 2, 74);
                int each = (pw - 12) / b.mobs().size();
                for (int i = 0; i < b.mobs().size(); i++) if (!Doll.draw(g, b.mobs().get(i), px + 6 + i * each, ty + 5, each, 64, -22, false)) Paper.icon(g, "skull", px + 6 + i * each + each / 2f - 12, ty + 25, 24, 0xFFFFFFFF);
                ty += 80;
            }
            ty = Pages.note(g, "star", Content.str(p, "trick", ""), px, ty, pw, Paper.INK);
            ty = Pages.note(g, wins > 0 ? "check" : "circle", wins == 0 ? "Not beaten yet." : wins == 1 ? "You have beaten it." : "You have beaten it " + wins + " times.", px, ty, pw, wins > 0 ? Paper.GREEN : Paper.FAINT);
        }
        return loot(g, ns, id, fight, px, ty, pw, mx, my);
    }

    /** How far the next one is, and a light on it for whoever wants one. */
    private static int way(GuiGraphics g, String ns, JsonObject p, int px, int ty, int pw, int mx, int my) {
        String id = Content.str(p, "id", ""), name = Content.str(p, "name", ""), kind = Content.str(p, "kind", "");
        JsonObject news = news(ns, id);
        int count = Content.integer(news, "count", 0);
        if (count > 0 && kind.equals("dungeon")) ty = Pages.note(g, "check", count == 1 ? "You have cleared one of them. There are more." : "You have cleared " + count + " of them. There are more.", px, ty, pw, Paper.GREEN);
        if (!news.has("x")) return ty;
        int x = Content.integer(news, "x", 0), y = Content.integer(news, "y", 64), z = Content.integer(news, "z", 0);
        ty = Pages.note(g, "arrow", (kind.equals("dungeon") ? "The next one: " : "") + Next.where(Minecraft.getInstance(), new UiClient.Target(name, ns, UiClient.side(ns, x), y, z, false)), px, ty, pw, Paper.GOLD);
        String auto = "world:" + ns + "/" + id + "@" + x + "," + z;
        if (MapStore.pins.stream().anyMatch(o -> o.auto().equals(auto))) return Pages.note(g, "pin", "A beam of light stands there. The map takes it away.", px, ty, pw, Paper.FAINT) + 2;
        return Pages.linkLeft(g, "Put a beam of light there", px + 15, ty, mx, my, () -> {
            CompoundTag t = new CompoundTag();
            t.putString("n", name.length() > 24 ? name.substring(0, 24) : name);
            t.putString("ns", ns);
            t.putString("auto", auto);
            t.putInt("x", x);
            t.putInt("y", y);
            t.putInt("z", z);
            TravelClient.ask("pin", t);
        });
    }

    /** What the plan puts here: things to gather and scavenge, chests, the drop of the boss, metal and extra weapons. */
    private static int loot(GuiGraphics g, String ns, String id, boolean fight, int px, int ty, int pw, int mx, int my) {
        Map<String, String> all = new LinkedHashMap<>();
        for (JsonObject raw : Content.objects(Design.world(ns), "raws")) if (Content.str(raw, "where", "").equals(id)) all.put(Content.str(raw, "id", ""), Content.str(raw, "how", ""));
        var piles = Content.list(Content.obj(Design.section("spoils"), ns), id);
        if (!piles.isEmpty()) for (String metal : piles.get(0).getAsJsonObject().keySet()) all.putIfAbsent(metal, "In the chests, and more from the miniboss.");
        for (Extras.Extra x : Extras.ALL.values()) if (x.world().equals(ns) && x.where().equals(id) && (x.way().equals("boss") || x.way().equals("chest"))) all.put(x.id(), "Extra weapon. " + Extras.how(x.id()));
        if (all.isEmpty()) return ty;
        ty = Pages.part(g, fight ? "What lies there" : "What you find", px, ty + 2, pw);
        for (var e : all.entrySet()) {
            int tall = Math.max(18, 11 + Paper.height(e.getValue(), pw - 24) + 2);
            Pages.touch(g, e.getKey(), px, ty, pw, tall - 1, mx, my);
            g.renderItem(Pages.stack(e.getKey()), px, ty);
            Paper.line(g, Pages.name(e.getKey()), px + 20, ty, pw - 24, Paper.INK);
            Paper.text(g, e.getValue(), px + 20, ty + 10, pw - 24, Pages.SOFT);
            ty += tall + 2;
        }
        return ty;
    }
}
