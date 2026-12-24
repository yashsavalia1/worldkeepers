package dev.worldkeepers.client.story;

import com.google.gson.JsonObject;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.economy.EconomyClient;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.economy.Marks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Left what somebody sells and how much of it is left today, right what they pay for the same things. */
public final class ShopScreen extends ZoomScreen {
    private static final int ROW = 24;
    private int WIDTH = 400;

    /** wants: what is given for it in a swap, empty for what is sold. once: an extra weapon. */
    private record Row(int i, ItemStack item, long price, long back, int left, int have, String wants, boolean once) {}

    private final List<Row> all = new ArrayList<>();
    private final List<Button> buy = new ArrayList<>(), sell = new ArrayList<>(), swap = new ArrayList<>();
    private String who, name, job, says;
    private long spends;
    private int rows, scroll, cool;

    public ShopScreen(JsonObject o) {
        super(Component.literal(Content.str(o, "name", "")));
        read(o);
    }

    private void read(JsonObject o) {
        who = Content.str(o, "who", "");
        name = Content.str(o, "name", "");
        job = Content.str(o, "job", "");
        spends = (long) Content.num(o, "spends", 0);
        all.clear();
        says = "";
        for (JsonObject r : Content.objects(o, "trades")) {
            says = Content.str(r, "says", "");
            all.add(new Row(Content.integer(r, "i", 0), StoryClient.stack(Content.str(r, "item", "")), 0, 0, 1, Content.flag(r, "ready", false) ? 1 : 0, Content.str(r, "wants", ""), Content.flag(r, "once", false)));
        }
        for (JsonObject r : Content.objects(o, "rows")) {
            all.add(new Row(Content.integer(r, "i", 0), StoryClient.stack(Content.str(r, "item", "") + "*" + Content.integer(r, "n", 1)), (long) Content.num(r, "price", 0), (long) Content.num(r, "back", 0), Content.integer(r, "left", 0), Content.integer(r, "have", 0), "", false));
        }
    }

    /** After every trade the same shop comes again with new numbers. False when it is another one. */
    public boolean update(JsonObject o) {
        if (!Content.str(o, "who", "").equals(who)) return false;
        int before = all.size();
        read(o);
        cool = 0;
        if (all.size() != before) init(minecraft, minecraft.getWindow().getGuiScaledWidth(), minecraft.getWindow().getGuiScaledHeight());
        return true;
    }

    private int x() {
        return (width - WIDTH) / 2;
    }

    private int y() {
        return (height - rows * ROW - 78) / 2;
    }

    /** Where the right side begins. */
    private int half() {
        return x() + WIDTH * 58 / 100;
    }

    @Override
    protected void layout() {
        WIDTH = Math.min(400, Math.max(200, width - 8));
        rows = Math.min(all.size(), Math.max(1, (height - 84) / ROW));
        scroll = Mth.clamp(scroll, 0, Math.max(0, all.size() - rows));
        buy.clear();
        sell.clear();
        swap.clear();
        for (int i = 0; i < rows; i++) {
            int row = i;
            buy.add(addRenderableWidget(Paper.button("Buy", half() - 46, y() + 47 + i * ROW, 38, 18, () -> trade("buy", row + scroll))));
            sell.add(addRenderableWidget(Paper.button("Sell", x() + WIDTH - 50, y() + 47 + i * ROW, 38, 18, () -> trade("sell", row + scroll))));
            swap.add(addRenderableWidget(Paper.button("Trade", x() + WIDTH - 58, y() + 47 + i * ROW, 46, 18, () -> trade("trade", row + scroll))));
        }
        addRenderableWidget(Paper.button("Done", x() + WIDTH - 62, y() + 54 + rows * ROW, 50, 17, this::onClose));
    }

    private void trade(String kind, int i) {
        if (cool > 0 || i < 0 || i >= all.size()) return;
        cool = 10;
        EconomyClient.send(kind, all.get(i).i, hasShiftDown() ? 64 : 1);
    }

    @Override
    public void tick() {
        if (cool > 0) cool--;
    }

    @Override
    public void removed() {
        EconomyClient.send("close", 0, 0);
    }

    @Override
    protected void draw(GuiGraphics g, int mx, int my, float partial) {
        int x = x() + 12, y = y(), half = half(), right = half + 6;
        g.fill(0, 0, width + 1, height + 1, 0x50000000);
        Paper.panel(g, x(), y, WIDTH, rows * ROW + 78);
        Paper.named(g, name, job, x, y + 11, half - x - 6);
        Paper.line(g, "You have " + Marks.text(EconomyClient.all), right, y + 12, x() + WIDTH - 12 - right, Paper.GOLD);
        boolean sells = all.isEmpty() || all.getLast().wants.isEmpty();
        if (sells) Paper.line(g, "You buy", x, y + 31, half - x - 6, Paper.BLUE);
        if (sells) Paper.line(g, "You sell", right, y + 31, x() + WIDTH - 12 - right, Paper.BLUE);
        for (int i = 0; i < rows; i++) {
            Row r = all.get(i + scroll);
            boolean trade = !r.wants.isEmpty();
            buy.get(i).visible = sell.get(i).visible = !trade;
            swap.get(i).visible = trade;
            swap.get(i).active = cool == 0 && r.have > 0;
            buy.get(i).active = cool == 0 && r.left > 0 && EconomyClient.all >= r.price;
            sell.get(i).active = cool == 0 && r.have >= r.item.getCount() && spends >= r.back;
        }
        widgets(g, mx, my, partial);
        ItemStack tip = ItemStack.EMPTY;
        for (int i = 0; i < rows; i++) {
            Row r = all.get(i + scroll);
            int at = y + 44 + i * ROW, wide = half - 50 - x - 22;
            g.fill(x, at, x() + WIDTH - 12, at + 1, 0x302F5D8C);
            g.renderItem(r.item, x, at + 4);
            g.renderItemDecorations(font, r.item, x, at + 4);
            if (mx >= x && mx < x + 16 && my >= at + 4 && my < at + 20) tip = r.item;
            if (!r.wants.isEmpty()) {
                Paper.line(g, r.item.getHoverName().getString() + (r.once ? " (only once)" : ""), x + 22, at + 4, WIDTH - 110, Paper.INK);
                Paper.line(g, "for " + r.wants, x + 22, at + 14, WIDTH - 110, r.have > 0 ? Paper.INK : Paper.RED);
                continue;
            }
            Paper.line(g, r.item.getHoverName().getString(), x + 22, at + 4, wide, Paper.INK);
            g.fill(half - 1, at + 1, half, at + ROW, 0x302F5D8C);
            int price = coins(g, r.price, x + 22, at + 14, EconomyClient.all >= r.price ? Paper.INK : Paper.RED);
            Paper.line(g, r.left > 0 ? r.left + " left today" : "none left today", x + 28 + price, at + 14, wide - price - 6, r.left > 0 ? Paper.FAINT : Paper.RED);
            wide = x() + WIDTH - 54 - right;
            int back = r.item.getCount() == 1 ? 0 : 6 + number(g, r.item.getCount() + " for", right, at + 4);
            coins(g, r.back, right + back, at + 4, Paper.INK);
            Paper.line(g, "you have " + r.have, right, at + 14, wide, r.have >= r.item.getCount() ? Paper.INK : Paper.FAINT);
        }
        int end = y + 58 + rows * ROW, wide = WIDTH - 90;
        if (!sells) Paper.line(g, says, x, end - 3, wide, Paper.INK);
        else Paper.line(g, spends > 0 ? name + " spends " + Marks.text(spends) + " more on you today." : name + " has bought enough from you today.", x, end - 8, wide, Paper.INK);
        if (says.isEmpty() || sells) Paper.line(g, all.size() > rows ? "Scroll for more. Shift: as many as possible." : "Shift: as many as possible.", x, end + 3, wide, Paper.FAINT);
        if (!tip.isEmpty()) g.renderTooltip(font, tip, mx, my);
    }

    private int number(GuiGraphics g, String text, int x, int y) {
        g.drawString(font, text, x, y, Paper.INK, false);
        return font.width(text);
    }

    /** A sum as numbers with small marks before them. Returns the width. */
    private int coins(GuiGraphics g, long copper, int x, int y, int color) {
        int at = x;
        for (int k = 0; k < Marks.WORTH.length; k++) {
            long n = copper / Marks.WORTH[k];
            copper %= Marks.WORTH[k];
            if (n == 0) continue;
            g.pose().pushPose();
            g.pose().translate(at, y - 1, 0);
            g.pose().scale(.6f, .6f, 1);
            g.renderItem(new ItemStack(Marks.item(Marks.KINDS.get(k))), 0, 0);
            g.pose().popPose();
            g.drawString(font, String.valueOf(n), at + 11, y, color, false);
            at += 15 + font.width(String.valueOf(n));
        }
        return at - x - 4;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        scroll = Mth.clamp(scroll - (int) Math.signum(dy), 0, Math.max(0, all.size() - rows));
        return true;
    }

    /** All marks in the Purse, and buttons that take some out. */
    public static final class Purse extends ZoomScreen {
        private static final int W = 230, H = 146;
        private static final int[] TAKE = {1, 10};
        private final List<Button> take = new ArrayList<>();
        private Button in;

        public Purse() {
            super(new ItemStack(Marks.item(Marks.PURSE)).getHoverName());
        }

        private int x() {
            return (width - W) / 2;
        }

        private int y() {
            return (height - H) / 2;
        }

        @Override
        protected void layout() {
            take.clear();
            for (int k = 0; k < Marks.WORTH.length; k++) for (int b = 0; b < TAKE.length; b++) {
                int kind = k, n = TAKE[b];
                take.add(addRenderableWidget(Paper.button("Take " + n, x() + W - 104 + b * 47, y() + 41 + k * 24, 45, 18, () -> EconomyClient.send("out", kind, n))));
            }
            in = addRenderableWidget(Paper.button("Put all in", x() + 12, y() + H - 27, 70, 17, () -> EconomyClient.send("in", 0, 0)));
            addRenderableWidget(Paper.button("Done", x() + W - 62, y() + H - 27, 50, 17, this::onClose));
        }

        @Override
        protected void draw(GuiGraphics g, int mx, int my, float partial) {
            int x = x() + 12, y = y();
            long left = EconomyClient.purse;
            g.fill(0, 0, width + 1, height + 1, 0x50000000);
            Paper.panel(g, x(), y, W, H);
            Paper.named(g, title.getString(), "", x, y + 11, 80);
            Paper.line(g, Marks.text(left), x, y + 26, W - 24, Paper.GOLD);
            for (int i = 0; i < take.size(); i++) take.get(i).active = left >= (long) Marks.WORTH[i / TAKE.length] * TAKE[i % TAKE.length];
            in.active = EconomyClient.all > left;
            widgets(g, mx, my, partial);
            for (int k = 0; k < Marks.WORTH.length; k++) {
                ItemStack s = new ItemStack(Marks.item(Marks.KINDS.get(k)));
                int at = y + 38 + k * 24;
                g.fill(x, at, x() + W - 12, at + 1, 0x302F5D8C);
                g.renderItem(s, x, at + 4);
                g.drawString(font, String.valueOf(left / Marks.WORTH[k]), x + 20, at + 4, Paper.INK, false);
                Paper.line(g, s.getHoverName().getString(), x + 20, at + 14, W - 24 - 20 - 96, Paper.FAINT);
                left %= Marks.WORTH[k];
            }
        }
    }
}
