package dev.worldkeepers.client.oldworlds;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.oldworlds.OldWorlds;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.concurrent.CompletableFuture;

/** Comes before a world from an older version is opened. */
public final class OldWorldScreen extends Screen {
    private static final String HEAD = "This world is from an older version";
    private final String id;
    private final Runnable back;
    private final String[] lines;
    private volatile int percent = -1;
    private String error = "";
    private int x, y, w, h;

    public OldWorldScreen(String id, String name, Runnable back) {
        super(Component.literal(HEAD));
        this.id = id;
        this.back = back;
        lines = new String[]{
            "Worldkeepers has new worlds, items and quests now. They need a new world.",
            "Your old world \"" + (name.isBlank() ? id : name) + "\" stays on the disk as it is.",
            "You can open a copy of it. Things that no longer exist are missing there."};
    }

    @Override
    protected void init() {
        w = Math.min(300, width - 12);
        h = 24 + 40;
        for (String s : lines) h += Paper.height(s, w - 24) + 5;
        x = (width - w) / 2;
        y = Math.max(2, (height - h) / 2);
        int by = Math.min(y + h - 25, height - 20), all = w - 24, first = all * 38 / 100, second = all * 42 / 100;
        add("Make a new world", x + 12, by, first, () -> CreateWorldScreen.openFresh(minecraft, this));
        add("Open a copy anyway", x + 12 + first + 4, by, second, this::copy);
        add("Back", x + 12 + first + second + 8, by, all - first - second - 8, back);
    }

    private void add(String label, int x, int y, int w, Runnable press) {
        Button b = Paper.button(label, x, y, w, 16, press);
        b.active = percent < 0;
        addRenderableWidget(b);
    }

    void copy() {
        percent = 0;
        error = "";
        rebuildWidgets();
        CompletableFuture.supplyAsync(() -> {
            try {
                return OldWorlds.copy(minecraft.getLevelSource(), id, p -> percent = p);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }, Util.ioPool()).whenCompleteAsync((copy, e) -> {
            if (e == null) {
                minecraft.createWorldOpenFlows().openWorld(copy, back);
                return;
            }
            Worldkeepers.LOG.error("The copy of {} failed", id, e);
            percent = -1;
            error = "The copy didn't work. Is the disk full? Your old world is unharmed.";
            rebuildWidgets();
        }, minecraft);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        Paper.sheet(g, 0, 0, width, height, 0, 0);
        Paper.panel(g, x, y, w, h);
        Paper.fitted(g, HEAD, x + 12, y + 9, 9, w - 24, Paper.BLUE);
        int ty = y + 25;
        for (String s : lines) ty += Paper.text(g, s, x + 12, ty, w - 24, Paper.INK) + 5;
        if (percent >= 0) Paper.line(g, "Making the copy: " + percent + " of 100", x + 12, ty, w - 24, Paper.BLUE);
        else if (!error.isEmpty()) Paper.line(g, error, x + 12, ty, w - 24, Paper.RED);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return percent < 0;
    }

    @Override
    public void onClose() {
        back.run();
    }
}
