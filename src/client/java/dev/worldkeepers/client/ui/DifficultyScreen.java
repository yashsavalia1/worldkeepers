package dev.worldkeepers.client.ui;

import dev.worldkeepers.client.Paper;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.mob.Difficulty;
import dev.worldkeepers.ui.UiSystem;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

/** Four sheets on the table. Opens once per save for whoever runs it, and from the settings at any time. */
public class DifficultyScreen extends Screen {
    enum Pick {
        GENTLE("Gentle", "heart", "For the story. The worlds lean lightly, and most people win every fight.", Paper.GREEN),
        FAIR("Fair", "sword", "Real fights with fair warnings. Most people win most bosses.", Paper.BLUE),
        CRUEL("Cruel", "skull", "For people who know the worlds. They lean hard, and most people lose more bosses than they win.", 0xFFB56A1E),
        MERCILESS("Merciless", "crown", "Most people lose most bosses here, good players too. Not for a first journey.", Paper.RED);

        final String label, icon, text;
        final int color;

        Pick(String label, String icon, String text, int color) {
            this.label = label;
            this.icon = icon;
            this.text = text;
            this.color = color;
        }
    }

    private final Screen parent;
    /** Nobody has decided yet: closing the screen means Fair. */
    private final boolean first;
    private final boolean may;
    private final float[] lift = new float[4];
    private int chosen, over = -1, y, w, h;
    private boolean sent;

    public DifficultyScreen(Screen parent) {
        super(Component.literal("Difficulty"));
        this.parent = parent;
        Minecraft mc = Minecraft.getInstance();
        first = parent == null;
        may = may(mc);
        chosen = current().ordinal();
    }

    /** The host, and whoever may use commands. The server checks it again. */
    static boolean may(Minecraft mc) {
        return mc.hasSingleplayerServer() || mc.player != null && mc.player.hasPermissions(2);
    }

    static Pick current() {
        try {
            return Pick.valueOf(Facts.client.getOrDefault(Difficulty.FACT, "fair").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return Pick.FAIR;
        }
    }

    @Override
    protected void init() {
        w = Math.max(28, Math.min(124, (width - 32) / 4));
        h = Math.max(36, Math.min(138, height - 78));
        y = Math.max(22, Math.min((height - h) / 2 + 6, height - h - 46));
        addRenderableWidget(Paper.button(may ? "Begin like this" : "Back", width / 2 - 60, Math.min(y + h + 24, height - 22), 120, 18, this::decide)).setMessage(Component.literal(!may ? "Back" : first ? "Begin like this" : "So be it"));
    }

    private int left(int i) {
        return width / 2 - (w * 4 + 24) / 2 + i * (w + 8);
    }

    private void send(Pick p) {
        if (sent || !may) return;
        sent = true;
        Facts.client.put(Difficulty.FACT, p.name().toLowerCase(Locale.ROOT));
        if (ClientPlayNetworking.canSend(UiSystem.Ask.TYPE)) ClientPlayNetworking.send(new UiSystem.Ask("difficulty", p.name().toLowerCase(Locale.ROOT)));
    }

    private void decide() {
        if (first || Pick.values()[chosen] != current()) send(Pick.values()[chosen]);
        minecraft.setScreen(parent);
    }

    /** The first look at the world begins when the paper is gone. */
    @Override
    public void removed() {
        if (first) Hud.look();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        Paper.dim(g);
        g.fill(0, y + h + 4, width, height, 0xC0141A22);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        String title = "How hard may the worlds lean?";
        Paper.letters(g, title, (width - Paper.lettersWidth(title, 16)) / 2, y - 40, 16, Paper.WHITE);
        String line = may ? first ? "You can change your mind at any time, in the journal under the wheel." : "It changes at once, for everybody here." : "The one who runs this world decides. You can look.";
        g.drawString(font, line, (width - font.width(line)) / 2, y - 18, 0xFFC9D6E2, false);
        over = -1;
        for (int i = 0; i < 4; i++) {
            Pick p = Pick.values()[i];
            int x = left(i);
            boolean on = i == chosen, hover = may && mx >= x && mx < x + w && my >= y && my < y + h;
            if (hover) over = i;
            lift[i] = Mth.lerp(.25f, lift[i], on ? 7 : hover ? 3 : 0);
            int top = y - Math.round(lift[i]);
            Paper.panel(g, x, top, w, h);
            g.fill(x + 8, top + 10, x + w - 8, top + 13, p.color);
            Paper.icon(g, p.icon, x + w / 2f - 14, top + 18, 28, on ? 0xFFFFFFFF : 0xB0FFFFFF);
            float size = Math.min(12, 12 * (w - 18) / Paper.lettersWidth(p.label, 12));
            Paper.letters(g, p.label, x + (w - Paper.lettersWidth(p.label, size)) / 2, top + 52, size, on ? p.color : Paper.INK);
            Paper.text(g, p.text, x + 11, top + 70, w - 19, Paper.INK);
            if (p == Pick.FAIR) {
                g.fill(x + 8, top + h - 21, x + w - 8, top + h - 8, p.color);
                Paper.centered(g, "Recommended", x + 10, top + h - 18, w - 20, Paper.WHITE);
            }
            if (on) {
                g.renderOutline(x + 4, top + 4, w - 8, h - 8, p.color);
                Paper.icon(g, "check", x + w - 20, top + 14, 13, 0xFFFFFFFF);
            } else if (!hover) g.fill(x, top, x + w, top + h, 0x28141A22);
        }
        sums(g);
    }

    /** What it means in numbers, for the sheet that is meant right now. */
    private void sums(GuiGraphics g) {
        Difficulty d = Difficulty.valueOf(Pick.values()[over >= 0 ? over : chosen].name());
        String line = "Creatures hit " + percent(d.damage) + ", last " + percent(d.health) + ". Finds " + percent(d.loot) + ". Bosses strike twice " + percent(d.chain) + ".";
        g.drawString(font, line, (width - font.width(line)) / 2, y + h + 10, 0xFFF2DFA8, false);
    }

    private static String percent(float f) {
        return Math.round(f * 100) + "%";
    }

    private void pick(int i) {
        if (!may || i == chosen) return;
        chosen = Mth.clamp(i, 0, 3);
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.2f - chosen * .12f));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        if (over >= 0) pick(over);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT) {
            pick(chosen + (key == GLFW.GLFW_KEY_LEFT ? -1 : 1));
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    /** Escape. */
    @Override
    public void onClose() {
        if (first) send(Pick.FAIR);
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }
}
