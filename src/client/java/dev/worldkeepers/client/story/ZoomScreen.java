package dev.worldkeepers.client.story;

import dev.worldkeepers.client.ui.UiOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Large windows with a small GUI scale get twice the size, so that text stays readable. width and height are the small ones. */
public abstract class ZoomScreen extends Screen {
    protected float zoom = 1;

    protected ZoomScreen(Component title) {
        super(title);
    }

    /** The next smaller scale in whole screen pixels, so that letters stay crisp. */
    public static float whole(float scale) {
        float gui = (float) Minecraft.getInstance().getWindow().getGuiScale();
        return Math.max(1, (float) Math.floor(gui * scale + .01f)) / gui;
    }

    protected abstract void layout();

    protected abstract void draw(GuiGraphics g, int mx, int my, float partial);

    /** How much larger this screen may get for somebody who wants large talk. */
    protected float large() {
        return 1;
    }

    protected boolean press(double mx, double my) {
        return false;
    }

    @Override
    protected final void init() {
        zoom = Math.max(1, height / 260);
        width = (int) (width / zoom);
        height = (int) (height / zoom);
        if (UiOptions.now.largeTalk) {
            float more = whole(zoom * large()) / zoom;
            zoom *= more;
            width = (int) (width / more);
            height = (int) (height / more);
        }
        layout();
    }

    @Override
    public final void render(GuiGraphics g, int mx, int my, float partial) {
        g.pose().pushPose();
        g.pose().scale(zoom, zoom, 1);
        draw(g, (int) (mx / zoom), (int) (my / zoom), partial);
        g.pose().popPose();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {}

    /** Widgets, without a second background. */
    protected void widgets(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
    }

    @Override
    public final boolean mouseClicked(double mx, double my, int button) {
        return super.mouseClicked(mx / zoom, my / zoom, button) || press(mx / zoom, my / zoom);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        return super.mouseReleased(mx / zoom, my / zoom, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
