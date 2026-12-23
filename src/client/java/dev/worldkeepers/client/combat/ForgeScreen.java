package dev.worldkeepers.client.combat;

import dev.worldkeepers.client.Paper;
import dev.worldkeepers.combat.*;
import dev.worldkeepers.core.Balance;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Keeper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.*;

/** The forge: what to make on the left, what it needs on the right. */
public final class ForgeScreen extends Screen {
    private static final String[] TABS = {"Weapons", "Armour", "Upgrade", "Seats", "Recipes"};
    private static final String[] EMPTY = {"No metal, no weapons. Bring some, from any world.", "No metal, no armour. Bring some. You will want it.", "Bring me something of yours. I make it better, not prettier.", "Only the Genesis weapons and the Apron have seats. Bring one.", "Nothing to put together yet."};
    private static final int ROW = 18, LIST = 150;

    private Forge.Tab tab;
    private List<List<Forge.Option>> rows = List.of();
    private int picked, way, scroll, x, y, w, h, age, done;

    public ForgeScreen(Forge.Tab tab) {
        super(Component.literal("Forge"));
        this.tab = tab;
    }

    @Override
    protected void init() {
        w = Math.min(width - 12, 410);
        h = Math.min(height - 10, 226);
        x = (width - w) / 2;
        y = (height - h) / 2;
        load();
        build();
    }

    private void load() {
        Map<String, List<Forge.Option>> by = new LinkedHashMap<>();
        for (Forge.Option o : Forge.options(minecraft.player, Keeper.local, k -> Facts.client.getOrDefault(k, Facts.UNKNOWN))) if (o.tab() == tab) by.computeIfAbsent(o.group(), k -> new ArrayList<>()).add(o);
        rows = new ArrayList<>(by.values());
        // What can be made now comes first.
        if (tab != Forge.Tab.SEATS) rows.sort(Comparator.comparing(r -> r.stream().noneMatch(o -> Forge.pays(minecraft.player, o))));
        picked = Math.clamp(picked, 0, Math.max(0, rows.size() - 1));
        way = rows.isEmpty() ? 0 : Math.clamp(way, 0, rows.get(picked).size() - 1);
        scroll = Math.clamp(scroll, 0, Math.max(0, rows.size() - visible()));
    }

    private int visible() {
        return (h - 36) / ROW;
    }

    private Forge.Option now() {
        return rows.isEmpty() ? null : rows.get(picked).get(way);
    }

    private void build() {
        clearWidgets();
        int tw = (w - 16) / TABS.length;
        for (int i = 0; i < TABS.length; i++) {
            Forge.Tab t = Forge.Tab.values()[i];
            var b = Paper.button(TABS[i], x + 8 + i * tw, y + 7, tw - 3, 15, () -> {
                tab = t;
                picked = way = scroll = 0;
                load();
                build();
            });
            b.active = t != tab;
            addRenderableWidget(b);
        }
        Forge.Option o = now();
        if (o == null) return;
        List<Forge.Option> ways = rows.get(picked);
        int bx = x + LIST + 18;
        if (ways.size() > 1) {
            int each = Math.min(92, (w - LIST - 26) / Math.min(3, ways.size()));
            int from = Math.clamp(way - 1, 0, Math.max(0, ways.size() - 3));
            for (int i = from; i < Math.min(ways.size(), from + 3); i++) {
                int n = i;
                var b = Paper.button(font.plainSubstrByWidth(ways.get(i).way(), each - 8), bx + (i - from) * each, y + h - 45, each - 3, 14, () -> {
                    way = n;
                    build();
                });
                b.active = i != way;
                addRenderableWidget(b);
            }
        }
        String label = switch (tab) {
            case UPGRADE -> o.key().startsWith("q:") ? "Swap the old parts" : "Make it " + Balance.TIERS[CombatSystem.tier(o.result())];
            case SEATS -> o.key().endsWith(":") ? "Take it out" : "Put it in";
            default -> "Forge it";
        };
        var make = Paper.button(label, bx, y + h - 27, w - LIST - 28, 18, () -> {
            if (done > 0 || now() == null) return;
            ClientPlayNetworking.send(new CombatNet.Make(now().key()));
            done = 8;
        });
        make.active = done == 0 && Forge.pays(minecraft.player, o);
        addRenderableWidget(make);
    }

    @Override
    public void tick() {
        if (minecraft.player == null) return;
        if (done > 0) done--;
        if (++age % 5 != 0) return;
        Forge.Option old = now();
        load();
        // The same thing stays picked while the list reorders.
        if (old != null) for (int i = 0; i < rows.size(); i++) if (rows.get(i).getFirst().group().equals(old.group())) {
            picked = i;
            for (int j = 0; j < rows.get(i).size(); j++) if (rows.get(i).get(j).key().equals(old.key())) way = j;
            break;
        }
        way = rows.isEmpty() ? 0 : Math.clamp(way, 0, rows.get(picked).size() - 1);
        build();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        g.fill(0, 0, width, height, 0x90101418);
        Paper.panel(g, x, y, w, h);
        g.fill(x + LIST + 11, y + 28, x + LIST + 12, y + h - 8, 0x602F5D8C);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        if (rows.isEmpty()) {
            Paper.text(g, EMPTY[tab.ordinal()], x + 14, y + 36, LIST - 10, Paper.FAINT);
            return;
        }
        ItemStack tip = ItemStack.EMPTY;
        for (int i = 0; i < visible() && i + scroll < rows.size(); i++) {
            Forge.Option o = rows.get(i + scroll).getFirst();
            int ry = y + 28 + i * ROW;
            boolean over = mx >= x + 8 && mx < x + LIST + 8 && my >= ry && my < ry + ROW, can = rows.get(i + scroll).stream().anyMatch(q -> Forge.pays(minecraft.player, q));
            if (i + scroll == picked) g.fill(x + 7, ry, x + LIST + 8, ry + ROW - 1, 0xFFDCE6EE);
            else if (over) g.fill(x + 7, ry, x + LIST + 8, ry + ROW - 1, 0x60DCE6EE);
            g.renderItem(o.result(), x + 9, ry);
            g.drawString(font, font.plainSubstrByWidth(name(o), LIST - 26), x + 29, ry + 5, can ? Paper.INK : Paper.FAINT, false);
        }
        if (rows.size() > visible()) {
            int track = visible() * ROW, bar = Math.max(10, track * visible() / rows.size());
            int by = y + 28 + (track - bar) * scroll / Math.max(1, rows.size() - visible());
            g.fill(x + LIST + 8, by, x + LIST + 10, by + bar, Paper.BLUE);
        }
        Forge.Option o = now();
        int dx = x + LIST + 18, dw = w - LIST - 28, ty = y + 30;
        g.pose().pushPose();
        g.pose().translate(dx, ty, 0);
        g.pose().scale(1.5f, 1.5f, 1);
        g.renderItem(o.result(), 0, 0);
        g.pose().popPose();
        if (mx >= dx && mx < dx + 24 && my >= ty && my < ty + 24) tip = o.result();
        g.drawString(font, font.plainSubstrByWidth(o.result().getHoverName().getString() + (o.result().getCount() > 1 ? " x" + o.result().getCount() : ""), dw - 30), dx + 30, ty + 2, Paper.INK, false);
        g.drawString(font, font.plainSubstrByWidth(line(o), dw - 30), dx + 30, ty + 13, Paper.BLUE, false);
        ty += 29;
        if (o.lock() != null) ty += Paper.text(g, o.lock(), dx, ty, dw, Paper.RED) + 3;
        else if (o.result().getItem() instanceof Weapon v && !v.family.does(v.type).isEmpty() && o.cost().size() < 4) ty += Paper.text(g, v.family.does(v.type), dx, ty, dw, Paper.INK) + 3;
        for (Forge.Cost c : o.cost()) {
            if (ty > y + h - 62) break;
            int have = Forge.carried(minecraft.player, c.item());
            boolean enough = have >= c.need() || minecraft.player.getAbilities().instabuild;
            ItemStack icon = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(c.item())));
            g.renderItem(icon, dx, ty);
            if (mx >= dx && mx < dx + dw && my >= ty && my < ty + 18) tip = icon;
            g.drawString(font, font.plainSubstrByWidth(have + "/" + c.need() + " " + icon.getHoverName().getString(), dw - 22), dx + 20, ty, enough ? Paper.INK : Paper.RED, false);
            g.drawString(font, font.plainSubstrByWidth(Forge.where(c.item()), dw - 22), dx + 20, ty + 9, Paper.FAINT, false);
            ty += 20;
        }
        if (done > 0) g.fill(x + 3, y + 3, x + w - 3, y + h - 3, done * 14 << 24 | 0xFFD890);
        if (!tip.isEmpty()) g.renderTooltip(font, tip, mx, my);
    }

    private String name(Forge.Option o) {
        String n = o.result().getHoverName().getString();
        return tab == Forge.Tab.SEATS ? (o.group().endsWith("1") ? "2: " : "1: ") + n : o.key().startsWith("q:") ? "Parts: " + n : n;
    }

    private String line(Forge.Option o) {
        ItemStack s = o.result();
        if (o.key().startsWith("q:")) return "Old parts. Somebody's habits included.";
        if (tab == Forge.Tab.SEATS) return "Seat " + (o.group().endsWith("1") ? 2 : 1) + (o.way().isEmpty() ? "" : ": " + o.way());
        int tier = CombatSystem.tier(s);
        if (!(s.getItem() instanceof Tiered t)) return "";
        if (t.line(s) != null) return t.line(s);
        if (s.getItem() instanceof Armour.Piece a) return Balance.TIERS[tier] + ", all four take off " + (tab == Forge.Tab.UPGRADE ? Armour.stops(a.weight, tier - 1) + " to " : "") + Armour.stops(a.weight, tier);
        if (!(s.getItem() instanceof Weapon v)) return Balance.TIERS[tier] + " armour";
        long now = Math.round(Balance.weapon(tier) * v.type.power);
        return Balance.TIERS[tier] + ", " + (tab == Forge.Tab.UPGRADE ? Math.round(Balance.weapon(tier - 1) * v.type.power) + " to " + now : now) + " damage";
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (mx >= x + 8 && mx < x + LIST + 8 && my >= y + 28) {
            int i = (int) ((my - y - 28) / ROW) + scroll;
            if (i < rows.size() && i - scroll < visible()) {
                picked = i;
                way = 0;
                for (int j = 0; j < rows.get(i).size(); j++) if (Forge.pays(minecraft.player, rows.get(i).get(j))) {
                    way = j;
                    break;
                }
                build();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        scroll = Math.clamp(scroll - (int) Math.signum(dy) * 2, 0, Math.max(0, rows.size() - visible()));
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
