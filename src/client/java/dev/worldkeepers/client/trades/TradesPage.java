package dev.worldkeepers.client.trades;

import com.google.gson.JsonObject;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.trades.Fishing;
import dev.worldkeepers.trades.TradesSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The page of the journal for trades and the catch. The journal asks for the rows and lets this draw what is picked. */
public final class TradesPage {
    /** The same parts as a row of the journal. head: a heading above it, or null. item: drawn instead of the icon. tail: at the right end. */
    public record Line(String id, String label, String icon, String head, boolean faint, String item, String tail) {}

    private static final Map<String, String[]> LOOK = Map.of("smith", new String[]{"The Smith", "worldkeepers:forge"}, "cook", new String[]{"The Cook", "trades:long_pot"}, "finder", new String[]{"The Finder", "trades:twig"});

    private static final Map<String, String> GOOD = Map.of("smith", "Get more out of weapons and armour: take old ones apart, turn them into others, and combine them.",
            "cook", "Get more out of food: extra dishes, faster eating, and food that helps friends in a fight.", "finder", "Find buried treasure, get lost gear back, and get more out of chests.");

    private TradesPage() {}

    private static CompoundTag mine() {
        return Keeper.local.getCompound("trades");
    }

    public static List<Line> rows() {
        List<Line> out = new ArrayList<>();
        for (String t : TradesSystem.TRADES) out.add(new Line("trade:" + t, LOOK.get(t)[0], "", out.isEmpty() ? "Three trades" : null, false, LOOK.get(t)[1], mine().getInt(t) + "/5"));
        out.add(new Line("rod", "The Rod", "", "The catch, " + Fishing.kinds(mine()) + "/" + Fishing.all(), false, "minecraft:fishing_rod", Fishing.notches(mine()) + "/5"));
        CompoundTag book = mine().getCompound("book");
        Fishing.fish().forEach((ns, all) -> {
            List<String> caught = all.stream().map(Fishing.Fish::id).filter(book::contains).toList();
            boolean here = !caught.isEmpty() || seen(ns);
            out.add(new Line("water:" + ns, here ? world(ns) : "Not seen yet", here ? "question" : "lock", null, !here, caught.isEmpty() ? "" : caught.getFirst(), here ? caught.size() + "/" + all.size() : ""));
        });
        return out;
    }

    /** The heading of a row's page. */
    public static String title(String id) {
        return rows().stream().filter(l -> l.id.equals(id)).map(Line::label).findFirst().orElse("");
    }

    private static boolean seen(String ns) {
        return ns.equals("firstmark") || Keeper.local.getCompound("ui_worlds").contains(ns);
    }

    private static String world(String ns) {
        return Content.str(Content.world(ns), "name", "Firstmark");
    }

    private static ItemStack stack(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
    }

    /** Draws one row's page and returns where it ends. */
    public static int draw(GuiGraphics g, String id, int px, int py, int pw, int mx, int my) {
        if (id.startsWith("trade:")) return trade(g, id.substring(6), px, py, pw);
        if (id.startsWith("water:")) return water(g, id.substring(6), px, py, pw, mx, my);
        return id.equals("rod") ? rod(g, px, py, pw) : py;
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

    private static int rod(GuiGraphics g, int px, int py, int pw) {
        int now = Fishing.notches(mine()), ty = py;
        ty += Paper.text(g, "Right click water with a fishing rod. Worlds without water have something else to fish in. When it bites, right click. Then hold right click while the fish rests, and let go while it runs. When it gives up, pull at once: that counts three times.", px, ty, pw, Paper.INK) + 6;
        for (int n = 1; n <= 5; n++) {
            boolean has = n <= now;
            int need = n == 5 ? Fishing.all() : Fishing.NOTCHES[n - 1];
            Paper.icon(g, has ? "check" : "lock", px, ty - 1, 11, 0xFFFFFFFF);
            ty += Paper.text(g, has ? Fishing.carved(n) : "A notch at " + need + " kinds. You have " + Fishing.kinds(mine()) + ".", px + 16, ty, pw - 16, has ? Paper.INK : Paper.FAINT) + 5;
        }
        return ty;
    }

    private static int water(GuiGraphics g, String ns, int px, int py, int pw, int mx, int my) {
        Fishing.Water w = Fishing.water(ns);
        CompoundTag book = mine().getCompound("book");
        int ty = py;
        if (!seen(ns)) return ty + Paper.text(g, "You have not been there with a rod.", px, ty, pw, Paper.FAINT);
        ty += Paper.text(g, w.name() + ". " + w.hint(), px, ty, pw, Paper.FAINT) + 5;
        for (Fishing.Fish f : Fishing.fish().get(ns)) {
            CompoundTag line = book.getCompound(f.id());
            boolean has = book.contains(f.id());
            if (f.big()) g.fill(px - 2, ty - 2, px + pw, ty + 19, 0x209A7223);
            if (has) g.renderItem(stack(f.id()), px, ty);
            else Paper.icon(g, "question", px + 2, ty + 2, 12, 0xFFFFFFFF);
            Paper.line(g, has ? f.name() : f.big() ? "Something very big" : "?", px + 21, ty, pw - 21, has ? f.big() ? Paper.GOLD : Paper.INK : Paper.FAINT);
            String likes = "Likes " + stack(f.likes()).getHoverName().getString();
            Paper.line(g, has ? Fishing.spans(line.getDouble("best")) + (line.getInt("n") > 1 ? ", caught " + line.getInt("n") : "") + ". " + likes : likes, px + 21, ty + 9, pw - 21, Paper.FAINT);
            if (has && mx >= px && mx < px + pw && my >= ty && my < ty + 19) tip = List.of(f.name(), f.lore());
            ty += 21;
        }
        return ty + 2;
    }

    /** What to show beside the pointer. Whoever draws the page empties it before and draws it after. */
    public static List<String> tip = List.of();
}
