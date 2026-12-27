package dev.worldkeepers.client.ui;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.ui.Pages.Row;
import dev.worldkeepers.combat.Extras;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Keeper;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

/** Every special weapon of the worlds one knows, what it does and how to get it. */
final class ExtraPage {
    private ExtraPage() {}

    static boolean has(String id) {
        return Keeper.local.getCompound("relics").contains(id);
    }

    static List<Row> rows() {
        List<Row> out = new ArrayList<>();
        for (boolean mine : new boolean[]{true, false}) for (String ns : Pages.worlds()) {
            String head = UiClient.worldName(ns);
            for (Extras.Extra x : Extras.ALL.values()) {
                if (!x.world().equals(ns) || mine != x.clazz().equals(Keeper.local.getString("class"))) continue;
                out.add(new Row(x.id(), x.name(), "", head, !has(x.id()), x.id(), has(x.id()) ? "yours" : ""));
                head = null;
            }
        }
        return out;
    }

    static int draw(GuiGraphics g, String id, int px, int py, int pw, int mx, int my) {
        Extras.Extra x = Extras.ALL.get(id);
        if (x == null) return py;
        JsonObject plan = new JsonObject();
        for (JsonElement e : Content.list(Design.section("rare"), x.world())) if (Content.str(e.getAsJsonObject(), "id", "").equals(id)) plan = e.getAsJsonObject();
        boolean has = has(id);
        int ty = Pages.head(g, x.name(), px, py, pw);
        Paper.frame(g, px - 2, ty, pw + 2, 74);
        Paper.glow(g, px + pw / 2f, ty + 37, 58, has ? 0x50FFD27A : 0x302F5D8C);
        Doll.item(g, Pages.stack(id), px + pw / 2f, ty + 37, 60, -22, false);
        ty += 81;
        ty = Pages.note(g, has ? "check" : "circle", has ? "You have it." : "You don't have it yet.", px, ty, pw, has ? Paper.GREEN : Paper.FAINT);
        ty += Paper.text(g, x.rarity() + " · " + x.owner(), px, ty, pw, Paper.INK) + 3;
        ty += Paper.text(g, "Use it for: " + x.best(), px, ty, pw, Paper.INK) + 6;
        ty += Paper.text(g, Content.str(plan, "does", ""), px, ty, pw, Paper.INK) + 6;
        ty = Pages.part(g, "How to get it", px, ty, pw);
        ty = Pages.note(g, "star", Extras.how(id), px, ty, pw, Paper.INK);
        if (has) return ty;
        if (x.way().equals("craft")) return Pages.make(g, id, px, ty, pw, mx, my);
        if (!x.clazz().equals(Keeper.local.getString("class"))) ty += Paper.text(g, "Your class gets a free pull on the Weapon Banner instead.", px, ty, pw, Paper.INK) + 4;
        if (!x.wants().isEmpty()) return Pages.costs(g, x.wants(), px, ty, pw, mx, my);
        boolean quest = x.way().equals("quest");
        if (!x.world().equals(Pages.here()) || !quest && !x.way().equals("boss") && !x.way().equals("chest")) return ty;
        return Pages.linkLeft(g, quest ? "Show me the quest" : "Show me the place", px + 15, ty, mx, my, () -> JournalScreen.go(quest ? "QUESTS" : "WORLD", quest ? x.world() + ":" + x.where() : x.where()));
    }
}
