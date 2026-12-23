package dev.worldkeepers.client.story;

import com.google.gson.JsonObject;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.core.Content;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Trades never run out. Shift makes as many as fit into one go. */
final class ShopScreen extends ZoomScreen {
    private static final int ROW = 24;
    private int WIDTH = 300;

    private record Trade(ItemStack pay, ItemStack get) {}

    private final List<Trade> trades = new ArrayList<>();
    private final List<Button> buttons = new ArrayList<>();
    private final String job;
    private int rows, scroll, cool;

    ShopScreen(JsonObject o) {
        super(Component.literal(Content.str(o, "name", "")));
        job = Content.str(o, "job", "");
        Content.list(o, "trades").forEach(t -> {
            if (!t.isJsonArray() || t.getAsJsonArray().size() < 2) return;
            trades.add(new Trade(StoryClient.stack(t.getAsJsonArray().get(0).getAsString()), StoryClient.stack(t.getAsJsonArray().get(1).getAsString())));
        });
    }

    private int x() {
        return (width - WIDTH) / 2;
    }

    private int y() {
        return (height - rows * ROW - 58) / 2;
    }

    @Override
    protected void layout() {
        WIDTH = Math.min(300, Math.max(180, width - 8));
        rows = trades.isEmpty() ? 0 : Math.max(1, Math.min(trades.size(), Math.max(1, (height - 74) / ROW)));
        scroll = Mth.clamp(scroll, 0, Math.max(0, trades.size() - rows));
        buttons.clear();
        for (int i = 0; i < rows; i++) {
            int row = i;
            buttons.add(addRenderableWidget(Paper.button("Trade", x() + WIDTH - 66, y() + 31 + i * ROW, 54, 18, () -> buy(row + scroll))));
        }
        addRenderableWidget(Paper.button("Thank you", x() + WIDTH - 82, y() + 34 + rows * ROW, 70, 17, this::onClose));
    }

    private int owned(ItemStack s) {
        return minecraft.player == null ? 0 : minecraft.player.getInventory().countItem(s.getItem());
    }

    @Override
    public void tick() {
        if (cool > 0) cool--;
    }

    private void buy(int i) {
        if (cool > 0 || i < 0 || i >= trades.size()) return;
        cool = 8;
        JsonObject o = new JsonObject();
        o.addProperty("i", i);
        Trade t = trades.get(i);
        o.addProperty("n", hasShiftDown() ? Mth.clamp(t.get.getMaxStackSize() / t.get.getCount(), 1, 64) : 1);
        StoryClient.send("buy", o);
    }

    @Override
    protected void draw(GuiGraphics g, int mx, int my, float partial) {
        g.fill(0, 0, width + 1, height + 1, 0x50000000);
        Paper.panel(g, x(), y(), WIDTH, rows * ROW + 58);
        float wide = Paper.letters(g, title.getString(), x() + 12, y() + 11, 9, Paper.INK);
        g.drawString(font, job, x() + 20 + (int) wide, y() + 12, Paper.BLUE, false);
        String more = trades.size() > rows ? "Scroll for more. Shift: a whole stack" : "Shift: a whole stack";
        g.drawString(font, more, x() + 12, y() + 39 + rows * ROW, Paper.FAINT, false);
        for (int i = 0; i < rows; i++) buttons.get(i).active = cool == 0 && i + scroll < trades.size() && owned(trades.get(i + scroll).pay) >= trades.get(i + scroll).pay.getCount();
        widgets(g, mx, my, partial);
        ItemStack tip = ItemStack.EMPTY;
        for (int i = 0; i < rows && i + scroll < trades.size(); i++) {
            Trade t = trades.get(i + scroll);
            int y = y() + 30 + i * ROW, x = x() + 12;
            if (i > 0) g.fill(x, y - 1, x + WIDTH - 24, y, 0x302F5D8C);
            int have = owned(t.pay);
            item(g, t.pay, x, y + 2);
            g.drawString(font, "you have " + have, x + 22, y + 6, have >= t.pay.getCount() ? 0xFF5F5A52 : Paper.RED, false);
            g.drawString(font, ">", x + 92, y + 6, Paper.BLUE, false);
            item(g, t.get, x + 104, y + 2);
            g.drawString(font, font.plainSubstrByWidth(t.get.getHoverName().getString(), Math.max(20, WIDTH - 198)), x + 126, y + 6, Paper.INK, false);
            if (my >= y + 2 && my < y + 18) tip = mx >= x && mx < x + 16 ? t.pay : mx >= x + 104 && mx < x + 120 ? t.get : tip;
        }
        if (!tip.isEmpty()) g.renderTooltip(font, tip, mx, my);
    }

    private void item(GuiGraphics g, ItemStack s, int x, int y) {
        g.renderItem(s, x, y);
        g.renderItemDecorations(font, s, x, y);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        scroll = Mth.clamp(scroll - (int) Math.signum(dy), 0, Math.max(0, trades.size() - rows));
        return true;
    }
}
