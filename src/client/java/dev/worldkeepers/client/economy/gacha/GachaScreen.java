package dev.worldkeepers.client.economy.gacha;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.math.Axis;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.economy.Marks;
import dev.worldkeepers.economy.gacha.GachaNet;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** The three banners, and the capsules when somebody has pulled. */
final class GachaScreen extends Screen {
    private static final int W = 312, H = 222, INK = 0xFF404040, SOFT = 0xFF606060;
    private static final Map<String, Integer> LIGHTS = Map.of("white", 0xFFF4F4F4, "green", 0xFF55C04A, "blue", 0xFF4A86E0, "gold", 0xFFFFC02A);
    /** Half the width of a capsule in each of its twelve rows. */
    private static final int[] ROUND = {2, 4, 5, 5, 6, 6, 6, 6, 5, 5, 4, 2};
    /** Ticks: the lever, between two capsules, their way, the light, and for all but the last of ten. */
    private static final int LEVER = 10, GAP = 3, ROLL = 9, GLOW = 20, SHORT = 10, OPEN = 6;
    private static int banner;

    private final JsonObject coins = Design.section("coins");
    private GachaNet.Show now;
    private boolean playing;
    private int time;

    GachaScreen(GachaNet.Show m) {
        super(Component.literal(Content.list(Content.obj(Design.section("coins"), "lucky"), m.ns()).get(0).getAsString()));
        begin(m);
    }

    private void begin(GachaNet.Show m) {
        now = m;
        playing = !m.capsules().isEmpty();
        time = 0;
        if (playing) sound(SoundEvents.LEVER_CLICK, .8f);
    }

    void take(GachaNet.Show m) {
        begin(m);
        rebuildWidgets();
    }

    private static void sound(SoundEvent s, float pitch) {
        net.minecraft.client.Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(s, pitch, .6f));
    }

    private int x() {
        return (width - W) / 2;
    }

    private int y() {
        return (height - H) / 2;
    }

    private GachaNet.Banner at() {
        return now.banners().get(banner);
    }

    private JsonObject plan(int i) {
        return Content.objects(Content.obj(Design.section("gacha"), now.ns()), "banners").get(i);
    }

    private GachaNet.Big picked() {
        return at().big().stream().filter(b -> b.key().equals(at().pick())).findFirst().orElse(at().big().getFirst());
    }

    @Override
    protected void init() {
        int x = x(), y = y();
        if (playing) {
            addRenderableWidget(Button.builder(Component.literal(time >= end() ? "OK" : "Skip"), b -> done()).bounds(x + W / 2 - 50, y + H - 27, 100, 20).build());
            return;
        }
        for (int i = 0; i < now.banners().size(); i++) {
            int n = i, w = (W - 16) / now.banners().size();
            Button tab = addRenderableWidget(Button.builder(Component.literal(Content.str(plan(i), "name", "")), b -> {
                banner = n;
                rebuildWidgets();
            }).bounds(x + 8 + i * w, y + 20, w - 2, 18).build());
            tab.active = i != banner;
        }
        if (at().big().size() > 1) for (int d : new int[]{-1, 1}) addRenderableWidget(Button.builder(Component.literal(d < 0 ? "<" : ">"), b -> pick(d)).bounds(d < 0 ? x + 8 : x + 86, y + 68, 14, 20).build());
        int ten = Content.integer(coins, "ten", 10);
        long price = Content.integer(plan(banner), "price", 0);
        for (int n : new int[]{1, ten}) {
            Button b = addRenderableWidget(Button.builder(Component.literal((n == 1 ? "Pull once: " : "Pull " + n + " times: ") + Marks.text(n * price)), k -> send(n)).bounds(n == 1 ? x + 8 : x + W / 2 + 2, y + H - 27, W / 2 - 10, 20).build());
            b.active = now.marks() >= n * price;
        }
    }

    private void pick(int d) {
        List<GachaNet.Big> all = at().big();
        String key = all.get(Math.floorMod(all.indexOf(picked()) + d, all.size())).key();
        List<GachaNet.Banner> banners = new java.util.ArrayList<>(now.banners());
        banners.set(banner, new GachaNet.Banner(at().left(), at().sure(), key, all));
        now = new GachaNet.Show(now.ns(), now.marks(), banners, List.of());
        ClientPlayNetworking.send(new GachaNet.Pull(banner, 0, key));
    }

    private void send(int n) {
        children().forEach(c -> {
            if (c instanceof Button b) b.active = false;
        });
        ClientPlayNetworking.send(new GachaNet.Pull(banner, n, at().pick()));
    }

    // ---- drawing

    private static void box(GuiGraphics g, int x, int y, int w, int h, int fill, int light, int dark) {
        g.fill(x, y, x + w, y + h, dark);
        g.fill(x, y, x + w - 1, y + h - 1, light);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        renderTransparentBackground(g);
        g.fill(x() - 1, y() - 1, x() + W + 1, y() + H + 1, 0xFF000000);
        box(g, x(), y(), W, H, 0xFFC6C6C6, 0xFFFFFFFF, 0xFF555555);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        if (playing) capsules(g, mx, my, partial);
        else machine(g, mx, my);
    }

    private void machine(GuiGraphics g, int mx, int my) {
        int x = x(), y = y();
        String have = "You have " + Marks.text(now.marks());
        g.drawString(font, title, x + 8, y + 7, INK, false);
        g.drawString(font, have, x + W - 8 - font.width(have), y + 7, INK, false);
        GachaNet.Big big = picked();
        String name = name(big.name(), big.items());
        Paper.centered(g, "Your big prize", x + 8, y + 44, 92, INK);
        box(g, x + 28, y + 54, 52, 52, 0xFF8B8B8B, 0xFF373737, 0xFFFFFFFF);
        item(g, big.items(), x + 54, y + 80, 3);
        int dy = y + 110;
        for (FormattedCharSequence line : font.split(Component.literal(name), 92)) {
            g.drawString(font, line, x + 54 - font.width(line) / 2, dy, INK, false);
            dy += 9;
        }
        chances(g, x + 108, y + 44, W - 116, 122);
        List<Integer> left = at().left();
        dy = y + H - 52;
        JsonArray rows = Content.list(plan(banner), "rows");
        StringBuilder sure = new StringBuilder();
        for (int i = 0; i < left.size(); i++) if (left.get(i) > 0) {
            String what = rows.get(i).getAsJsonArray().get(0).getAsString();
            sure.append(sure.isEmpty() ? "" : "  ").append(what).append(left.get(i) == 1 ? ": sure in the next pull." : ": sure within " + left.get(i) + " pulls.");
        }
        Paper.line(g, sure.toString(), x + 8, dy, W - 16, INK);
        if (at().big().size() > 1) Paper.line(g, at().sure() ? "The next gold light is your big prize for sure." : "Half of all gold lights are your big prize. If one isn't, the next one is.", x + 8, dy + 11, W - 16, INK);
        if (mx >= x + 28 && mx < x + 80 && my >= y + 54 && my < y + 106) tip(g, name, big.items(), mx, my);
    }

    /** What is in the machine, and how likely. Written smaller where the words need more room. */
    private void chances(GuiGraphics g, int x, int y, int w, int h) {
        JsonArray rows = Content.list(plan(banner), "rows");
        float k = 1;
        while (k > .6f && tall(rows, (int) (w / k) - 12) * k > h) k -= .05f;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(k, k, 1);
        int dy = 0;
        for (int i = 0; i < rows.size(); i++) {
            capsule(g, 5, dy + 5, .8f, light(i), 0, 0);
            for (FormattedCharSequence line : font.split(words(rows, i), (int) (w / k) - 12)) {
                g.drawString(font, line, 13, dy, INK, false);
                dy += 9;
            }
            dy += 4;
        }
        g.pose().popPose();
    }

    private int tall(JsonArray rows, int w) {
        int out = 0;
        for (int i = 0; i < rows.size(); i++) out += font.split(words(rows, i), w).size() * 9 + 4;
        return out;
    }

    private static Component words(JsonArray rows, int i) {
        JsonArray r = rows.get(i).getAsJsonArray();
        return Component.literal(r.get(0).getAsString() + " " + r.get(1).getAsInt() + "%: ").append(Component.literal(r.get(2).getAsString()).withColor(SOFT & 0xFFFFFF));
    }

    private int light(int rarity) {
        return LIGHTS.getOrDefault(Content.str(Content.obj(coins, "light"), Content.list(coins, "rarity").get(rarity).getAsJsonArray().get(0).getAsString(), ""), 0xFFFFFFFF);
    }

    private static String name(String name, List<ItemStack> items) {
        return !name.isEmpty() ? name : items.isEmpty() ? "Your marks back" : (items.getFirst().getCount() > 1 ? items.getFirst().getCount() + " " : "") + items.getFirst().getHoverName().getString() + (items.size() > 1 ? " and more" : "");
    }

    private void tip(GuiGraphics g, String name, List<ItemStack> items, int mx, int my) {
        if (items.size() == 1) g.renderTooltip(font, items.getFirst(), mx, my);
        else g.renderComponentTooltip(font, java.util.stream.Stream.concat(java.util.stream.Stream.of(Component.literal(name)), items.stream().map(s -> Component.literal(s.getCount() + " " + s.getHoverName().getString()).withColor(0xA0A0A0))).collect(Collectors.toList()), mx, my);
    }

    private void item(GuiGraphics g, List<ItemStack> items, int cx, int cy, float k) {
        if (items.isEmpty()) return;
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().scale(k, k, k);
        g.renderItem(items.getFirst(), -8, -8);
        g.pose().popPose();
    }

    /** Twelve dots wide. open 0 to 1 pulls the halves apart. */
    private static void capsule(GuiGraphics g, float cx, float cy, float k, int color, float turn, float open) {
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(turn));
        g.pose().scale(k, k, 1);
        for (int i = 0; i < 12; i++) {
            int y = i - 6 + Math.round((i < 6 ? -1 : 1) * open * 7), r = ROUND[i], edge = i == 0 || i == 11 ? r : r - 1;
            g.fill(-r, y, r, y + 1, 0xFF2A2A2A);
            if (i > 0 && i < 11) g.fill(-edge, y, edge, y + 1, i < 6 ? color : 0xFFFFFFFF);
            if (i == 2) g.fill(-3, y, -1, y + 1, 0xA0FFFFFF);
        }
        g.pose().popPose();
    }

    // ---- the capsules

    /** When the light of capsule i goes on. */
    private int glows(int i) {
        return LEVER + now.capsules().size() * GAP + ROLL + i * (SHORT + OPEN);
    }

    private int opens(int i) {
        return glows(i) + (i == now.capsules().size() - 1 ? GLOW : SHORT);
    }

    private int end() {
        return opens(now.capsules().size() - 1) + OPEN;
    }

    private void done() {
        if (time < end()) {
            time = end();
            rebuildWidgets();
        } else {
            playing = false;
            rebuildWidgets();
        }
    }

    @Override
    public void tick() {
        if (!playing || time >= end()) return;
        time++;
        for (int i = 0; i < now.capsules().size(); i++) {
            int rarity = now.capsules().get(i).rarity();
            if (time == LEVER + i * GAP) sound(SoundEvents.WOOD_HIT, 1.2f + i % 3 * .15f);
            if (time == glows(i)) sound(SoundEvents.AMETHYST_BLOCK_CHIME, .7f + rarity * .25f);
            if (time == opens(i)) sound(rarity == 3 ? SoundEvents.PLAYER_LEVELUP : SoundEvents.CHICKEN_EGG, 1);
        }
        if (time == end()) rebuildWidgets();
    }

    private void capsules(GuiGraphics g, int mx, int my, float partial) {
        int n = now.capsules().size(), x = x(), y = y(), columns = Math.min(5, n), wide = (W - 16) / columns, high = n > 5 ? 66 : 120;
        float t = time >= end() ? end() : time + partial, k = n == 1 ? 4 : 2;
        // The machine and its lever.
        item(g, List.of(new ItemStack(BuiltInRegistries.BLOCK.get(Worldkeepers.id("capsule_machine")))), x + W / 2, y + 26, 2);
        g.pose().pushPose();
        g.pose().translate(x + W / 2f + 24, y + 34, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(20 + 110 * Mth.sin(Mth.clamp(t / LEVER, 0, 1) * Mth.PI)));
        g.fill(-1, -16, 1, 0, 0xFF555555);
        g.fill(-3, -20, 3, -14, 0xFFFFC02A);
        g.pose().popPose();
        for (int i = 0; i < n; i++) {
            GachaNet.Capsule c = now.capsules().get(i);
            float cx = x + 8 + wide * (i % columns + .5f), cy = y + 76 + i / columns * high + (n == 1 ? 24 : 0), way = Mth.clamp((t - LEVER - i * GAP) / ROLL, 0, 1);
            if (way <= 0) continue;
            float px = Mth.lerp(way, x + W / 2f, cx), py = Mth.lerp(way, y + 40, cy) - Math.abs(Mth.sin(way * Mth.PI * 2)) * 8 * (1 - way), open = Mth.clamp((t - opens(i)) / OPEN, 0, 1);
            boolean lit = t >= glows(i);
            if (lit) Paper.glow(g, px, py, 12 * k * (1 + .1f * Mth.sin(t * .5f)), light(c.rarity()) & 0xFFFFFF | (open < 1 ? 0xC0000000 : 0x70000000));
            if (open < 1) capsule(g, px, py, k, lit ? light(c.rarity()) : 0xFFD0483C, (1 - way) * -720, open);
            if (open < .5f) continue;
            item(g, c.items(), (int) px, (int) py, k);
            capsule(g, px - 10 * k, py - 7 * k, k / 3, light(c.rarity()), 0, 0);
            String name = name(c.name(), c.items());
            int row = (int) (cy + 9 * k) + 2;
            List<FormattedCharSequence> lines = font.split(Component.literal(name), n == 1 ? 200 : wide - 4);
            if (lines.size() < 3) for (FormattedCharSequence line : lines) {
                g.drawString(font, line, (int) cx - font.width(line) / 2, row, INK, false);
                row += 9;
            }
            else Paper.centered(g, name, (int) cx - wide / 2 + 2, row + 5, wide - 4, INK);
            if (open >= 1 && !c.items().isEmpty() && Math.abs(mx - cx) < 9 * k && Math.abs(my - cy) < 9 * k) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                tip(g, name, c.items(), mx, my);
                g.pose().popPose();
            }
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
