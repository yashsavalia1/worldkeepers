package dev.worldkeepers.client.combat;

import dev.worldkeepers.client.Paper;
import dev.worldkeepers.combat.CombatNet;
import dev.worldkeepers.combat.Forge;
import dev.worldkeepers.core.Keeper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** The forge: what one has on the left, what it needs to get better on the right, one button. */
public final class ForgeScreen extends Screen {
    private static final int ROW = 20, LIST = 168;

    private List<Forge.Job> jobs = List.of();
    private String picked = "";
    private int scroll, x, y, w, h, age, done;

    public ForgeScreen() {
        super(Component.literal("Forge"));
    }

    @Override
    protected void init() {
        w = Math.min(width - 12, 420);
        h = Math.min(height - 10, 216);
        x = (width - w) / 2;
        y = (height - h) / 2;
        load();
    }

    private void load() {
        jobs = Forge.jobs(minecraft.player, Keeper.local);
        if (jobs.stream().noneMatch(j -> j.key().equals(picked))) picked = jobs.stream().filter(j -> Forge.pays(minecraft.player, j)).findFirst().or(() -> jobs.stream().findFirst()).map(Forge.Job::key).orElse("");
        scroll = Math.clamp(scroll, 0, Math.max(0, jobs.size() - visible()));
        clearWidgets();
        Forge.Job job = now();
        if (job == null || job.button().isEmpty()) return;
        var make = Paper.button(job.button(), x + LIST + 18, y + h - 27, w - LIST - 28, 18, () -> {
            if (done > 0 || now() == null) return;
            ClientPlayNetworking.send(new CombatNet.Make(now().key()));
            done = 8;
        });
        make.active = done == 0 && Forge.pays(minecraft.player, job);
        addRenderableWidget(make);
    }

    private int visible() {
        return (h - 36) / ROW;
    }

    private Forge.Job now() {
        return jobs.stream().filter(j -> j.key().equals(picked)).findFirst().orElse(null);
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
        Paper.line(g, "Forge", x + 14, y + 11, LIST - 10, Paper.BLUE);
        g.fill(x + LIST + 11, y + 10, x + LIST + 12, y + h - 8, 0x602F5D8C);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        Forge.Job job = now();
        if (job == null) {
            Paper.text(g, "Here your weapons, armor and tools get better. Craft your first set at a crafting table and come back with it.", x + 14, y + 30, LIST - 10, Paper.INK);
            return;
        }
        ItemStack tip = ItemStack.EMPTY;
        for (int i = 0; i < visible() && i + scroll < jobs.size(); i++) {
            Forge.Job row = jobs.get(i + scroll);
            int ry = y + 27 + i * ROW;
            boolean over = mx >= x + 8 && mx < x + LIST + 8 && my >= ry && my < ry + ROW;
            if (row == job) g.fill(x + 7, ry, x + LIST + 8, ry + ROW - 1, 0xFFDCE6EE);
            else if (over) g.fill(x + 7, ry, x + LIST + 8, ry + ROW - 1, 0x60DCE6EE);
            g.renderItem(row.now(), x + 9, ry + 1);
            boolean can = Forge.pays(minecraft.player, row);
            Paper.line(g, row.title(), x + 29, ry + 6, LIST - (can ? 34 : 26), can ? Paper.GREEN : row.button().isEmpty() ? Paper.FAINT : Paper.INK);
            if (can) Paper.line(g, "!", x + LIST + 2, ry + 6, 6, Paper.GREEN);
        }
        int dx = x + LIST + 18, dw = w - LIST - 28, ty = y + 12;
        g.renderItem(job.now(), dx, ty);
        if (in(mx, my, dx, ty)) tip = job.now();
        if (!job.then().isEmpty()) {
            Paper.line(g, ">", dx + 21, ty + 5, 8, Paper.BLUE);
            g.renderItem(job.then(), dx + 30, ty);
            if (in(mx, my, dx + 30, ty)) tip = job.then();
        }
        ItemStack shown = job.then().isEmpty() ? job.now() : job.then();
        Paper.line(g, shown.getHoverName().getString(), dx + 52, ty + 5, dw - 52, Paper.INK);
        ty += 22;
        ty += Paper.text(g, job.text(), dx, ty, dw, Paper.INK) + 5;
        for (Forge.Cost c : job.cost()) {
            int have = Forge.carried(minecraft.player, c.item());
            if (cost(g, c, have, dx, ty, dw) && in(mx, my, dx, ty)) tip = icon(c.item());
            ty += 20;
            if (have >= c.need() || minecraft.player.getAbilities().instabuild) continue;
            // Not there yet, so this is how to get it.
            List<Forge.Cost> parts = Forge.parts(c.item());
            Paper.line(g, parts.isEmpty() ? Forge.where(c.item()) : "Craft it from:", dx, ty, dw, Paper.FAINT);
            ty += 11;
            int each = Math.min(dw, dw / 2), n = 0;
            for (Forge.Cost part : parts) {
                int px = dx + n % 2 * each, py = ty + n / 2 * 19;
                n++;
                if (py > y + h - 47) break;
                int got = Forge.carried(minecraft.player, part.item());
                g.renderItem(icon(part.item()), px, py);
                Paper.line(g, got + "/" + part.need() + " " + Forge.itemName(part.item()), px + 18, py + 5, each - 20, got >= part.need() ? Paper.GREEN : Paper.RED);
                if (!in(mx, my, px, py)) continue;
                g.renderComponentTooltip(font, List.of(Component.literal(Forge.itemName(part.item())), Component.literal(Forge.where(part.item())).withColor(0xB8B0A0)), mx, my);
            }
            ty += (n + 1) / 2 * 19;
        }
        if (done > 0) g.fill(x + 3, y + 3, x + w - 3, y + h - 3, done * 14 << 24 | 0xFFD890);
        if (!tip.isEmpty()) g.renderTooltip(font, tip, mx, my);
    }

    private boolean cost(GuiGraphics g, Forge.Cost c, int have, int dx, int ty, int dw) {
        boolean enough = have >= c.need() || minecraft.player.getAbilities().instabuild;
        g.renderItem(icon(c.item()), dx, ty);
        Paper.line(g, Forge.itemName(c.item()), dx + 20, ty, dw - 22, Paper.INK);
        Paper.line(g, "You have " + have + " of " + c.need(), dx + 20, ty + 10, dw - 22, enough ? Paper.GREEN : Paper.RED);
        return true;
    }

    private static ItemStack icon(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
    }

    private static boolean in(int mx, int my, int x, int y) {
        return mx >= x && mx < x + 18 && my >= y && my < y + 18;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (mx >= x + 8 && mx < x + LIST + 8 && my >= y + 27) {
            int i = (int) ((my - y - 27) / ROW) + scroll;
            if (i < jobs.size() && i - scroll < visible()) {
                picked = jobs.get(i).key();
                load();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        scroll = Math.clamp(scroll - (int) Math.signum(dy) * 2, 0, Math.max(0, jobs.size() - visible()));
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
