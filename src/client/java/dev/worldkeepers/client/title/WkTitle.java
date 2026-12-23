package dev.worldkeepers.client.title;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.ui.UiOptions;
import dev.worldkeepers.core.Sounds;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

/** The last exhibit of the museum: Firstmark as it stands in your newest save. */
final class WkTitle extends TitleScreen {
    private static final int LEFT = 14, WIDE = 156;
    private static final String[] ACTS = {"Prologue", "Act I", "Act II", "Act III", "Act IV"};
    private static final String PRINT = "Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.";
    private static boolean opened;

    private final boolean fixed;
    private TitleClient.Summary save;
    private SquareScene scene;
    /** Where this save was left, or null. It takes turns with the square. */
    private LastPlace place;
    private long start = -1;
    private float mx, my;
    private int top;

    /** save: only for pictures, otherwise null. */
    WkTitle(TitleClient.Summary save) {
        fixed = save != null;
        this.save = save;
        if (!fixed) return;
        scene = new SquareScene(save);
        place = LastPlace.of(save.level());
    }

    @Override
    protected void init() {
        if (save == null) {
            TitleClient.newest(minecraft).exceptionally(e -> TitleClient.Summary.NONE).thenAcceptAsync(s -> {
                save = s;
                scene = new SquareScene(s);
                place = LastPlace.of(s.level());
                if (minecraft.screen == this) rebuildWidgets();
            }, minecraft);
            return;
        }
        if (start < 0) {
            // The drawing takes its time once. Coming back from a menu it is simply there.
            start = Util.getMillis() - (opened ? 1500 : 0);
            opened = true;
        }
        int panel = Math.min(222, height - 12);
        top = Math.max(6, (height - panel) / 3);
        boolean tight = panel < 200, tiny = panel < 150;
        int gap = tiny ? 12 : tight ? 13 : 17, y = top + (tiny ? 28 : tight ? 44 : 68);
        boolean played = save.level() != null;
        if (played) {
            line("Continue", y, () -> minecraft.createWorldOpenFlows().openWorld(save.level(), () -> minecraft.setScreen(new TitleScreen())));
            y += tiny ? 26 : tight ? 36 : 41;
            // A new one to come back to: what this one knows may be deleted or renamed by then.
            line("Worlds", y, () -> minecraft.setScreen(new SelectWorldScreen(new WkTitle(null))));
        } else line("Begin", y, () -> CreateWorldScreen.openFresh(minecraft, this));
        line("Friends", y += gap, () -> minecraft.setScreen(minecraft.options.skipMultiplayerWarning ? new JoinMultiplayerScreen(this) : new SafetyScreen(this)));
        line("Gallery", y += gap, () -> minecraft.setScreen(new Gallery(this)));
        line("Options", y += gap, () -> minecraft.setScreen(new OptionsScreen(this, minecraft.options)));
        line("Quit", y + gap, minecraft::stop);
        int by = Math.min(top + panel - 21, height - 22);
        addRenderableWidget(Paper.button("gear", "", "What the screen shows", LEFT + 12, by, 16, 16, () -> minecraft.setScreen(new UiOptions(this))));
        addRenderableWidget(Paper.button("flag", "", "Language", LEFT + 31, by, 16, 16, () -> minecraft.setScreen(new LanguageSelectScreen(this, minecraft.options, minecraft.getLanguageManager()))));
        addRenderableWidget(Paper.button("eye", "", "Accessibility", LEFT + 50, by, 16, 16, () -> minecraft.setScreen(new AccessibilityOptionsScreen(this, minecraft.options))));
    }

    private void line(String text, int y, Runnable press) {
        addRenderableWidget(new Line(text, LEFT + 10, y, press));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        try {
            draw(g, mouseX, mouseY, partial);
        } catch (Exception e) {
            Worldkeepers.LOG.error("The drawn title screen failed, the normal one takes over", e);
            RenderSystem.setShaderColor(1, 1, 1, 1);
            TitleClient.broken = true;
            minecraft.tell(() -> minecraft.setScreen(new TitleScreen()));
        }
    }

    private void draw(GuiGraphics g, int mouseX, int mouseY, float partial) throws Exception {
        if (scene == null || start < 0) {
            Paper.sheet(g, 0, 0, width, height, 0, 0);
            return;
        }
        float t = (Util.getMillis() - start) / 1000f;
        mx = Mth.lerp(.06f, mx, Mth.clamp(mouseX * 2f / width - 1, -1, 1));
        my = Mth.lerp(.06f, my, Mth.clamp(mouseY * 2f / height - 1, -1, 1));
        float photo = place == null ? 0 : photo(t);
        if (photo < 1) scene.render(g, 0, 0, width, height, t, mx, my);
        if (photo > 0) {
            place.render(g, width, height, t, mx, my, photo);
            SquareScene.papers(g, width, height, t);
        }
        Paper.panel(g, LEFT, top, WIDE, Math.min(222, height - top - 6));
        RenderSystem.enableBlend();
        int panel = Math.min(222, height - 12);
        boolean tight = panel < 200, tiny = panel < 150;
        if (!tiny) g.blit(Paper.tex("title/logo"), LEFT + 9, top + 9, tight ? 96 : 138, tight ? 40 : 58, 0, 0, 624, 264, 624, 264);
        if (save.level() != null && !tiny) {
            int y = top + (tight ? 60 : 85), w = WIDE - 34;
            Paper.line(g, save.name(), LEFT + 24, y, w, Paper.INK);
            long minutes = save.ticks() / 1200;
            Paper.line(g, (save.ending().isEmpty() ? ACTS[Mth.clamp(save.act(), 0, 4)] : "After the end") + ", " + (minutes >= 60 ? minutes / 60 + " h" : minutes + " min"), LEFT + 24, y + 10, w, Paper.FAINT);
        }
        for (var c : children()) if (c instanceof AbstractButton b) b.render(g, mouseX, mouseY, partial);
        int room = Math.max(40, width - LEFT - WIDE - 40), pw = Math.min(room, font.width(PRINT)), ph = Paper.height(PRINT, pw);
        g.fill(width - pw - 10, height - ph - 7, width - 3, height - 3, 0xC0F5F0E4);
        Paper.text(g, PRINT, width - pw - 6, height - ph - 4, pw, 0xFF5C564B);
    }

    /** How much of the last place is seen: half a minute of it, then twenty seconds of the square. */
    private static float photo(float t) {
        float turn = t % 54;
        return Math.min(Mth.clamp(turn / 2.5f, 0, 1), Mth.clamp((34 - turn) / 3, 0, 1));
    }

    @Override
    public void tick() {}

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        for (var c : children()) {
            if (!c.mouseClicked(x, y, button)) continue;
            setFocused(c);
            return true;
        }
        if (scene == null || start < 0 || !scene.pet(x, y, (Util.getMillis() - start) / 1000f)) return false;
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.WOLF_AMBIENT, .8f, .5f));
        return true;
    }

    @Override
    public Music getBackgroundMusic() {
        SoundEvent theme = Sounds.get("music.title");
        return theme.getLocation().getPath().contains("title") ? new Music(Holder.direct(theme), 20, 400, true) : super.getBackgroundMusic();
    }

    /** One hand-lettered line of the menu. */
    private final class Line extends AbstractButton {
        private final Runnable press;
        private float slide;

        Line(String text, int x, int y, Runnable press) {
            super(x, y, WIDE - 22, 16, Component.literal(text));
            this.press = press;
        }

        @Override
        public void onPress() {
            press.run();
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
            boolean on = isHoveredOrFocused();
            slide = Mth.lerp(.25f, slide, on ? 1 : 0);
            String text = getMessage().getString();
            float wide = Paper.lettersWidth(text, 11);
            Paper.letters(g, text, getX() + 4 + slide * 7, getY() + 3, 11, on ? Paper.BLUE : Paper.INK);
            if (slide > .05f) {
                Paper.icon(g, "quest", getX() - 5 + slide * 3, getY() + 4, 9, (int) (slide * 255) << 24 | 0xFFFFFF);
                g.fill(getX() + 11, getY() + 16, getX() + 11 + (int) ((wide + 6) * slide), getY() + 17, Paper.RED);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) {
            defaultButtonNarrationText(out);
        }
    }
}
