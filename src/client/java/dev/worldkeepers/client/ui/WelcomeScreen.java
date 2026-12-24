package dev.worldkeepers.client.ui;

import dev.worldkeepers.client.Paper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** One short page before anything else. Every player sees it once. */
public final class WelcomeScreen extends Screen {
    private final Runnable read;
    private String[] lines;
    private int x, y, w, h;

    public WelcomeScreen(Runnable read) {
        super(Component.literal("Welcome to Worldkeepers"));
        this.read = read;
    }

    private static String key(net.minecraft.client.KeyMapping k) {
        return k.getTranslatedKeyMessage().getString();
    }

    @Override
    protected void init() {
        lines = new String[]{
            "The land around Firstmark is turning into blank paper. Find out why, and stop it.",
            "Your goal: follow the story through ten other worlds. Beat their bosses. What they drop makes your weapon and armour better.",
            "The box on the left always says what to do next. A light shows you where.",
            "Lost? Press " + key(UiClient.NOW) + ". Map: " + key(UiClient.MAP) + ". Journal: " + key(UiClient.JOURNAL) + ".",
            "First: go to the big inn on the square and right-click Bram."};
        w = Math.min(300, width - 12);
        h = 24 + 26;
        for (String s : lines) h += Paper.height(s, w - 24) + 5;
        x = (width - w) / 2;
        y = Math.max(2, (height - h) / 2);
        addRenderableWidget(Paper.button("Begin", width / 2 - 50, Math.min(y + h - 23, height - 20), 100, 16, this::onClose));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        renderTransparentBackground(g);
        Paper.panel(g, x, y, w, h);
        Paper.fitted(g, "Welcome to Worldkeepers", x + 12, y + 9, 9, w - 24, Paper.BLUE);
        int ty = y + 25;
        for (int i = 0; i < lines.length; i++) ty += Paper.text(g, lines[i], x + 12, ty, w - 24, i == lines.length - 1 ? Paper.RED : Paper.INK) + 5;
    }

    @Override
    public void onClose() {
        read.run();
        Minecraft.getInstance().setScreen(null);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
