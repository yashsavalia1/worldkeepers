package dev.worldkeepers.client.ui;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.ui.Pages.Row;
import dev.worldkeepers.combat.Sets;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Keeper;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

/** Weapon, armor and tools of every world somebody has been in: how good they are, and what the next step needs. */
final class SetPage {
    private SetPage() {}

    static int level(String ns, String track) {
        if (!track.equals("tools")) return Sets.level(Keeper.local, ns, track);
        int n = 0;
        for (int i = 1; i <= 3; i++) if (Keeper.local.getCompound("tools").getBoolean(ns + ":" + i)) n++;
        return n;
    }

    private static String word(String track) {
        return track.equals("weapon") ? "Weapon" : track.equals("armor") ? "Armor" : "Tools";
    }

    static List<Row> rows() {
        List<Row> out = new ArrayList<>();
        for (String ns : Pages.worlds()) {
            String head = Sets.name(ns) + " Set, " + UiClient.worldName(ns);
            for (String track : new String[]{"weapon", "armor", "tools"}) {
                int level = level(ns, track), most = track.equals("tools") ? 3 : Sets.MOST;
                out.add(new Row(ns + ":" + track, word(track), "", head, level == 0, track.equals("weapon") ? QuestPage.arm(ns) : track.equals("armor") ? ns + ":set_chest" : ns + ":tools_kit_1", level == 0 ? "not yet" : level + " of " + most));
                head = null;
            }
        }
        return out;
    }

    static int draw(GuiGraphics g, String id, int px, int py, int pw, int mx, int my) {
        int cut = id.indexOf(':');
        String ns = id.substring(0, cut), track = id.substring(cut + 1), next = QuestPage.next(ns, track);
        boolean tools = track.equals("tools");
        int level = level(ns, track), most = tools ? 3 : Sets.MOST, ty = Pages.head(g, tools ? "Tools of " + UiClient.worldName(ns).replaceFirst("^The ", "the ") : Sets.name(ns) + " " + word(track), px, py, pw);
        for (int i = 1; i <= most; i++) {
            int x = px + (i - 1) * 16;
            g.fill(x, ty, x + 13, ty + 9, i <= level ? Paper.GREEN : 0x302F5D8C);
            g.renderOutline(x, ty, 13, 9, Paper.BLUE);
        }
        Paper.line(g, tools ? level + " of 3 upgrades" : level == 0 ? "You don't have it yet" : "Level " + level + " of " + most, px + most * 16 + 5, ty + 1, pw - most * 16 - 6, Paper.INK);
        ty += 17;
        if (next.isEmpty()) ty = Pages.note(g, "check", tools ? "You have all of them. The tools keep their powers in every world." : "This is as good as it gets. The next world has a better set.", px, ty, pw, Paper.GREEN) + 3;
        else {
            ty = Pages.part(g, level == 0 && !tools ? "Make it" : tools ? "The next upgrade" : "For level " + (level + 1), px, ty, pw);
            boolean kit = tools || level > 0;
            if (kit && Pages.have(next) > 0) {
                Pages.touch(g, next, px, ty, pw, 18, mx, my);
                g.renderItem(Pages.stack(next), px, ty + 1);
                ty += Math.max(19, Paper.text(g, "You carry the " + Pages.name(next) + ". Take it to a forge and click the forge.", px + 21, ty + 1, pw - 22, Paper.GREEN) + 3);
            } else {
                ty = Pages.make(g, next, px, ty, pw, mx, my);
                if (kit) ty = Pages.note(g, "gear", "Then take it to a forge.", px, ty, pw, Pages.SOFT);
            }
            ty += 3;
        }
        ty = Pages.part(g, "What it can do", px, ty, pw);
        for (int i = 1; i <= most; i++) {
            String gives = tools ? tool(ns, i) : Sets.gives(ns, track, i);
            boolean has = tools ? Keeper.local.getCompound("tools").getBoolean(ns + ":" + i) : i <= level;
            ty = Pages.note(g, has ? "check" : "lock", (tools ? "" : "Level " + i + ": ") + gives, px, ty, pw, has ? Paper.INK : Paper.FAINT);
        }
        JsonObject set = Content.obj(Design.world(ns), "gearset");
        for (String more : new String[]{"home", "explore"}) if (!tools && !Content.str(set, more, "").isEmpty()) ty = Pages.note(g, "house", Content.str(set, more, ""), px, ty, pw, Pages.SOFT);
        if (tools) return ty;
        List<String> pieces = new ArrayList<>();
        if (track.equals("weapon")) for (JsonElement w : Content.list(Design.section("weapons"), ns)) pieces.add(Content.str(w.getAsJsonArray().get(2).getAsJsonObject(), "out", ""));
        else for (String p : new String[]{"set_helmet", "set_chest", "set_legs", "set_boots"}) pieces.add(ns + ":" + p);
        ty = Pages.part(g, track.equals("weapon") ? "All weapons of this set share the level" : "The four pieces", px, ty + 2, pw);
        return Pages.shelf(g, pieces, pieces.stream().filter(p -> Pages.have(p) == 0).toList(), px, ty, pw, mx, my);
    }

    private static String tool(String ns, int step) {
        for (JsonObject u : Content.objects(Design.world(ns), "upgrades")) if (Content.str(u, "track", "").equals("tools") && Content.integer(u, "step", 0) == step) return Content.str(u, "gives", "");
        return "";
    }
}
