package dev.worldkeepers.client.ui;

import com.google.gson.JsonObject;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.ui.Pages.Row;
import dev.worldkeepers.combat.Forge;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.portal.Portals;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Every portal one can build from the worlds one knows: the frame as a picture, and what is missing. */
final class PortalPage {
    /** The last world has no portal. Its throne takes one to all of them. */
    private static final String THRONE = "empty_throne:world_throne";

    private PortalPage() {}

    /** Where the lit portal of this kind stands in a world, "x y z", or null. */
    static String lit(String ns, Portals.Frame f) {
        return Facts.client.get(ns + ":portal_" + f.id());
    }

    static List<Row> rows() {
        List<Row> out = new ArrayList<>();
        for (Portals.Frame f : Portals.FRAMES) {
            if (!Portals.been(Keeper.local, f.home())) continue;
            boolean lit = lit(f.home(), f) != null;
            out.add(new Row(f.id(), f.name(), lit ? "check" : "gate", out.isEmpty() ? "Ways to the next worlds" : null, false, "", lit ? "open" : ""));
        }
        if (Portals.been(Keeper.local, "empty_throne")) out.add(new Row(THRONE, Design.name(THRONE), "crown", null, false, "", Pages.have(THRONE) > 0 ? "yours" : ""));
        return out;
    }

    private static int throne(GuiGraphics g, int px, int py, int pw, int mx, int my) {
        int ty = Pages.head(g, Design.name(THRONE), px, py, pw);
        for (JsonObject i : Content.objects(Design.world("empty_throne"), "items")) if (Content.str(i, "id", "").equals(THRONE)) ty += Paper.text(g, Content.str(i, "use", ""), px, ty, pw, Paper.INK) + 6;
        return Pages.make(g, THRONE, px, ty, pw, mx, my);
    }

    static int draw(GuiGraphics g, String id, int px, int py, int pw, int mx, int my) {
        if (id.equals(THRONE)) return throne(g, px, py, pw, mx, my);
        Portals.Frame f = Portals.FRAMES.stream().filter(o -> o.id().equals(id)).findFirst().orElse(null);
        if (f == null) return py;
        boolean lit = lit(f.home(), f) != null, one = f.keys().size() == 1;
        int ty = Pages.head(g, f.name(), px, py, pw);
        ty += Paper.text(g, "It stands in " + Portals.the(f.home()) + " and leads to " + String.join(", ", f.keys().stream().map(k -> Portals.the(k.to())).toList()).replaceFirst(", ([^,]*)$", " or $1") + ".", px, ty, pw, Paper.INK) + 5;
        Map<String, Integer> need = new HashMap<>(), left = new HashMap<>();
        for (String row : f.grid()) for (char c : row.toCharArray()) if (f.blocks().containsKey(c)) need.merge(f.blocks().get(c), 1, Integer::sum);
        need.keySet().forEach(b -> left.put(b, lit ? 999 : Pages.have(b)));
        int cell = Math.min(18, (pw - 8) / f.width()), x0 = px + (pw - cell * f.width()) / 2, tall = f.grid().size() * cell;
        Paper.frame(g, px - 2, ty, pw + 2, tall + 10);
        // From the ground up, the way one builds it: what one carries is drawn whole, the rest pale.
        for (int r = f.grid().size() - 1; r >= 0; r--) for (int c = 0; c < f.width(); c++) {
            char what = f.grid().get(r).charAt(c);
            int x = x0 + c * cell, y = ty + 5 + r * cell;
            if (what == '.') g.fill(x, y, x + cell, y + cell, lit ? 0x907FB0D0 : 0x202F5D8C);
            String block = f.blocks().get(what);
            if (block == null) continue;
            boolean has = left.merge(block, -1, Integer::sum) >= 0;
            g.pose().pushPose();
            g.pose().translate(x, y, 0);
            g.pose().scale(cell / 16f, cell / 16f, 1);
            g.renderItem(Pages.stack(block), 0, 0);
            g.pose().popPose();
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            if (!has) g.fill(x, y, x + cell, y + cell, 0xB0EFE9DC);
            g.renderOutline(x, y, cell, cell, has ? 0x602F5D8C : 0x90B5402F);
            g.pose().popPose();
            if (mx >= x && mx < x + cell && my >= y && my < y + cell) Pages.tip = List.of(Pages.name(block), has ? "You have this one." : "You still need this one.");
        }
        ty += tall + 15;
        if (lit) ty = Pages.note(g, "check", "It is built and open. Walk in.", px, ty, pw, Paper.GREEN) + 2;
        else {
            ty = Pages.note(g, "gear", f.keys().getFirst().how(), px, ty, pw, Paper.INK);
            ty = Pages.note(g, "eye", "Click the frame with the key at any time. It shows you which blocks are still missing.", px, ty, pw, Pages.SOFT) + 2;
            ty = Pages.part(g, "The blocks", px, ty, pw);
            ty = Pages.costs(g, need.entrySet().stream().sorted(Map.Entry.comparingByKey()).map(e -> new Forge.Cost(e.getKey(), e.getValue())).toList(), px, ty, pw, mx, my);
        }
        ty = Pages.part(g, one ? "The key" : "The keys: each one leads to another world", px, ty, pw);
        for (Portals.Key k : f.keys()) {
            if (!one) ty += Paper.text(g, UiClient.worldName(k.to()), px, ty, pw, Paper.BLUE) + 2;
            ty = Pages.have(k.item()) > 0 ? Pages.costs(g, List.of(new Forge.Cost(k.item(), 1)), px, ty, pw, mx, my) : Pages.make(g, k.item(), px, ty, pw, mx, my);
        }
        return ty;
    }
}
