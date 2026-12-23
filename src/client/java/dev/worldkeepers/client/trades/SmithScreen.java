package dev.worldkeepers.client.trades;

import dev.worldkeepers.client.Paper;
import dev.worldkeepers.combat.Forge;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.trades.Smith;
import dev.worldkeepers.trades.TradesNet;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** What a smith can do with the thing in the hand: a list on the left, what comes out of it on the right. */
final class SmithScreen extends Screen {
    private static final int ROW = 18, LIST = 138;
    private List<Smith.Work> rows = List.of();
    private int picked, scroll, x, y, w, h, age, done;
    /** Taking apart asks twice. */
    private boolean sure;

    SmithScreen() {
        super(Component.literal("Anvil"));
    }

    @Override
    protected void init() {
        w = Math.min(width - 12, 410);
        h = Math.min(height - 10, 226);
        x = (width - w) / 2;
        y = (height - h) / 2;
        load();
    }

    private void load() {
        String was = now() == null ? "" : now().key();
        rows = Smith.list(minecraft.player, Keeper.local.getCompound("trades"));
        for (int i = 0; i < rows.size(); i++) if (rows.get(i).key().equals(was)) picked = i;
        picked = Math.clamp(picked, 0, Math.max(0, rows.size() - 1));
        scroll = Math.clamp(scroll, 0, Math.max(0, rows.size() - visible()));
        clearWidgets();
        Smith.Work o = now();
        if (o == null) return;
        String label = switch (o.key().split(":")[0]) {
            case "apart" -> sure ? "Yes, take it apart" : "Take it apart";
            case "again" -> "Put it together";
            case "habit" -> "Move the habit";
            case "two" -> "Put it on the handle";
            case "split" -> "Take it off";
            default -> "Turn it into this";
        };
        var b = Paper.button(label, x + LIST + 18, y + h - 27, w - LIST - 28, 18, () -> {
            if (now().key().equals("apart") && !sure) {
                sure = true;
                load();
                return;
            }
            if (done > 0 || now() == null) return;
            ClientPlayNetworking.send(new TradesNet.Work(now().key()));
            sure = false;
            done = 8;
        });
        b.active = done == 0 && Smith.pays(minecraft.player, o);
        addRenderableWidget(b);
    }

    private int visible() {
        return (h - 40) / ROW;
    }

    private Smith.Work now() {
        return picked < rows.size() ? rows.get(picked) : null;
    }

    @Override
    public void tick() {
        if (minecraft.player == null) return;
        if (done > 0) done--;
        if (++age % 5 == 0) load();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        g.fill(0, 0, width, height, 0x90101418);
        Paper.panel(g, x, y, w, h);
        g.fill(x + LIST + 11, y + 28, x + LIST + 12, y + h - 8, 0x602F5D8C);
    }

    private static ItemStack picture(Smith.Work o) {
        return o.result().isEmpty() && !o.gain().isEmpty() ? o.gain().getFirst() : o.result();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        ItemStack held = minecraft.player.getMainHandItem(), tip = ItemStack.EMPTY;
        Paper.line(g, held.isEmpty() ? "Nothing in the hand" : held.getHoverName().getString(), x + 12, y + 12, w - 24, Paper.BLUE);
        if (rows.isEmpty()) {
            Paper.text(g, "Hold a weapon or a piece of armour. A relic stays what it is.", x + 14, y + 36, LIST - 10, Paper.FAINT);
            return;
        }
        for (int i = 0; i < visible() && i + scroll < rows.size(); i++) {
            Smith.Work o = rows.get(i + scroll);
            int ry = y + 30 + i * ROW;
            boolean over = mx >= x + 8 && mx < x + LIST + 8 && my >= ry && my < ry + ROW;
            if (i + scroll == picked) g.fill(x + 7, ry, x + LIST + 8, ry + ROW - 1, 0xFFDCE6EE);
            else if (over) g.fill(x + 7, ry, x + LIST + 8, ry + ROW - 1, 0x60DCE6EE);
            g.renderItem(picture(o), x + 9, ry);
            Paper.line(g, o.name(), x + 29, ry + 5, LIST - 24, Smith.pays(minecraft.player, o) ? Paper.INK : Paper.FAINT);
        }
        if (rows.size() > visible()) {
            int track = visible() * ROW, bar = Math.max(10, track * visible() / rows.size());
            int by = y + 30 + (track - bar) * scroll / Math.max(1, rows.size() - visible());
            g.fill(x + LIST + 8, by, x + LIST + 10, by + bar, Paper.BLUE);
        }
        Smith.Work o = now();
        int dx = x + LIST + 18, dw = w - LIST - 28, ty = y + 30;
        g.pose().pushPose();
        g.pose().translate(dx, ty, 0);
        g.pose().scale(1.5f, 1.5f, 1);
        g.renderItem(picture(o), 0, 0);
        g.pose().popPose();
        if (mx >= dx && mx < dx + 24 && my >= ty && my < ty + 24) tip = picture(o);
        Paper.line(g, o.name(), dx + 30, ty + 2, dw - 30, Paper.INK);
        if (!o.result().isEmpty()) Paper.line(g, o.result().getHoverName().getString(), dx + 30, ty + 13, dw - 30, Paper.BLUE);
        ty += 30;
        ty += Paper.text(g, o.lock() != null ? o.lock() : o.text(), dx, ty, dw, o.lock() != null ? Paper.RED : Paper.INK) + 5;
        if (!o.gain().isEmpty()) {
            Paper.line(g, "You get", dx, ty, dw, Paper.FAINT);
            ty += 11;
            for (int i = 0; i < o.gain().size(); i++) {
                ItemStack s = o.gain().get(i);
                int gx = dx + i % 6 * 22;
                g.renderItem(s, gx, ty);
                g.renderItemDecorations(font, s, gx, ty);
                if (mx >= gx && mx < gx + 18 && my >= ty && my < ty + 18) tip = s;
            }
            ty += 22;
        }
        for (Forge.Cost c : o.cost()) {
            if (ty > y + h - 48) break;
            int have = Forge.carried(minecraft.player, c.item());
            ItemStack icon = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(c.item())));
            g.renderItem(icon, dx, ty);
            if (mx >= dx && mx < dx + dw && my >= ty && my < ty + 18) tip = icon;
            Paper.line(g, have + "/" + c.need() + " " + icon.getHoverName().getString(), dx + 20, ty + 4, dw - 22, have >= c.need() || minecraft.player.getAbilities().instabuild ? Paper.INK : Paper.RED);
            ty += 19;
        }
        if (done > 0) g.fill(x + 3, y + 3, x + w - 3, y + h - 3, done * 14 << 24 | 0xFFD890);
        if (!tip.isEmpty()) g.renderTooltip(font, tip, mx, my);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (mx >= x + 8 && mx < x + LIST + 8 && my >= y + 30) {
            int i = (int) ((my - y - 30) / ROW) + scroll;
            if (i < rows.size() && i - scroll < visible()) {
                picked = i;
                sure = false;
                load();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        scroll = Math.clamp(scroll - (int) Math.signum(dy), 0, Math.max(0, rows.size() - visible()));
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
