package dev.worldkeepers.client.trades;

import com.google.gson.JsonObject;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.trades.TradesSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The page of the journal for trades. The journal asks for the rows and lets this draw what is picked. */
public final class TradesPage {
    /** The same parts as a row of the journal. head: a heading above it, or null. item: drawn instead of the icon. tail: at the right end. */
    public record Line(String id, String label, String icon, String head, boolean faint, String item, String tail) {}

    private static final Map<String, String[]> LOOK = Map.of("cook", new String[]{"The Cook", "trades:long_pot"}, "finder", new String[]{"The Finder", "trades:twig"});

    private static final Map<String, String> GOOD = Map.of("cook", "Get more out of food: extra dishes, faster eating, and food that helps friends in a fight.", "finder", "Find buried treasure, get lost gear back, and get more out of chests.");

    private TradesPage() {}

    private static CompoundTag mine() {
        return Keeper.local.getCompound("trades");
    }

    public static List<Line> rows() {
        List<Line> out = new ArrayList<>();
        for (String t : TradesSystem.TRADES) out.add(new Line("trade:" + t, LOOK.get(t)[0], "", out.isEmpty() ? "Two trades" : null, false, LOOK.get(t)[1], mine().getInt(t) + "/5"));
        return out;
    }

    /** The heading of a row's page. */
    public static String title(String id) {
        return rows().stream().filter(l -> l.id.equals(id)).map(Line::label).findFirst().orElse("");
    }

    /** Draws one row's page and returns where it ends. */
    public static int draw(GuiGraphics g, String id, int px, int py, int pw, int mx, int my) {
        return id.startsWith("trade:") ? trade(g, id.substring(6), px, py, pw) : py;
    }

    private static int trade(GuiGraphics g, String trade, int px, int py, int pw) {
        int at = mine().getInt(trade), ty = py;
        boolean ready = Keeper.local.getCompound("flags").getBoolean("trades:" + trade + "_ready");
        boolean open = Keeper.local.getCompound("flags").getBoolean("trades:open");
        ty += Paper.text(g, GOOD.get(trade) + (open ? " Talk to " + TradesSystem.teacher(trade) + " in Firstmark to learn it." : " " + TradesSystem.teacher(trade) + " in Firstmark teaches it, after your first boss."), px, ty, pw, open ? Paper.INK : Paper.FAINT) + 5;
        for (int n = 1; n <= 5; n++) {
            JsonObject s = TradesSystem.lesson(trade, n);
            boolean has = n <= at, next = n == at + 1;
            Paper.icon(g, has ? "check" : next ? "star" : "lock", px, ty - 1, 11, 0xFFFFFFFF);
            Paper.line(g, has || next ? Content.str(s, "name", "") : "?", px + 16, ty, pw - 16, has ? Paper.GREEN : next ? Paper.BLUE : Paper.FAINT);
            ty += 11;
            if (has) ty += Paper.text(g, Content.str(s, "text", ""), px + 16, ty, pw - 16, Paper.INK) + 3;
            if (next) {
                int need = Content.integer(s, "need", 1), n2 = Math.min(need, mine().getCompound(trade + "_seen").size());
                ty += Paper.text(g, ready ? "Done. Talk to " + TradesSystem.teacher(trade) + " in Firstmark. If you are far away, it comes by letter." : "To do: " + Content.str(s, "deed", ""), px + 16, ty, pw - 16, ready ? Paper.RED : Paper.INK) + 2;
                if (!ready && need > 1) {
                    for (int i = 0; i < need; i++) g.fill(px + 16 + i * 11, ty, px + 25 + i * 11, ty + 4, i < n2 ? Paper.BLUE : 0x402F5D8C);
                    ty += 7;
                }
                ty += Paper.text(g, "You get: " + Content.str(s, "text", ""), px + 16, ty, pw - 16, Paper.FAINT) + 2;
            }
            ty += 3;
        }
        return ty;
    }
}
