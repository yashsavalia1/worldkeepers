package dev.worldkeepers.client.story;

import com.google.gson.JsonObject;
import com.mojang.math.Axis;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.ui.UiOptions;
import dev.worldkeepers.core.Content;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** One sheet of paper for each way out. Alone: hold for three seconds. Together: everybody picks, the majority decides. */
final class VoteScreen extends ZoomScreen {
    private static final int HOLD = 60, GAP = 6;
    /** The ballot this player put away. It goes on without the screen. */
    static String closed = "";

    private JsonObject vote;
    private JsonObject result;
    private int holding = -1, held, after;

    VoteScreen(JsonObject vote) {
        super(Component.literal(Content.str(vote, "question", "")));
        this.vote = vote;
    }

    /** The four endings are not the three stances, and three of them can be changed later. */
    private boolean last() {
        return Content.str(vote, "id", "").equals("empty_throne:ending");
    }

    boolean same(JsonObject o) {
        return Content.str(o, "id", "").equals(Content.str(vote, "id", ""));
    }

    void update(JsonObject o) {
        if (result == null) vote = o;
    }

    void result(JsonObject o) {
        result = o;
        holding = -1;
    }

    private List<JsonObject> options() {
        return Content.objects(vote, "options");
    }

    private boolean alone() {
        return Content.flag(vote, "alone", true);
    }

    private int sheetWidth() {
        int n = Math.max(1, options().size());
        return Math.min(150, (width - 16 - (n - 1) * GAP) / n);
    }

    private int sheetX(int i) {
        int n = options().size();
        return (width - n * sheetWidth() - (n - 1) * GAP) / 2 + i * (sheetWidth() + GAP);
    }

    private int sheetHeight() {
        return Math.min(186, height - 60);
    }

    private int sheetY() {
        return (height - sheetHeight() + 46) / 2;
    }

    private int at(double mx, double my) {
        for (int i = 0; i < options().size(); i++) if (mx >= sheetX(i) && mx < sheetX(i) + sheetWidth() && my >= sheetY() && my < sheetY() + sheetHeight()) return i;
        return -1;
    }

    @Override
    public void tick() {
        if (result != null) {
            if (++after > (Content.str(result, "key", "").isEmpty() ? 70 : 50)) onClose();
            return;
        }
        if (holding < 0) held = 0;
        else {
            if (held % 10 == 0) StoryClient.sound("sfx.clock_tick", .7f + held / (float) HOLD, .7f);
            if (++held >= HOLD) {
                pick(holding);
                holding = -1;
            }
        }
    }

    private void pick(int i) {
        JsonObject o = new JsonObject();
        o.addProperty("id", Content.str(options().get(i), "key", ""));
        StoryClient.send("pick", o);
        StoryClient.sound("sfx.choice", 1, .7f);
    }

    void press(int i) {
        if (result != null || i < 0 || i >= options().size()) return;
        if (alone()) holding = i;
        else pick(i);
    }

    @Override
    protected void draw(GuiGraphics g, int mx, int my, float partial) {
        g.fill(0, 0, width + 1, height + 1, 0x80000000);
        String note = result != null ? Content.str(result, "why", "") : alone() ? (last() ? "Hold a sheet to choose. Only \"Release the gods\" is final." : "This cannot be undone. Hold a sheet to choose.") : Content.integer(vote, "missing", 0) + " still thinking, " + Content.integer(vote, "seconds", 0) + " s";
        float size = Math.min(10, 10 * (width - 60) / Math.max(1, Paper.lettersWidth(title.getString(), 10)));
        int top = sheetY() - 46, w = Math.max((int) Paper.lettersWidth(title.getString(), size), font.width(note)) + 32;
        Paper.panel(g, (width - w) / 2, top, w, 38);
        Paper.letters(g, title.getString(), (width - Paper.lettersWidth(title.getString(), size)) / 2, top + 9, size, Paper.INK);
        g.drawString(font, note, (width - font.width(note)) / 2, top + 22, 0xFF5F5A52, false);
        List<JsonObject> all = options();
        int over = result != null ? -1 : holding >= 0 ? holding : at(mx, my), big = UiOptions.now.largeTalk ? over : -1;
        for (int i = 0; i < all.size(); i++) if (i != big) sheet(g, all.get(i), i, over == i, partial);
        if (big < 0) return;
        // The sheets fill the window already, so the one being read comes closer.
        float s = Mth.clamp((height - 8f) / sheetHeight(), 1, 1.5f), hw = sheetWidth() * s / 2 + 4, hh = sheetHeight() * s / 2 + 4, x = sheetX(big) + sheetWidth() / 2f, y = sheetY() + sheetHeight() / 2f;
        g.pose().pushPose();
        g.pose().translate(Mth.clamp(x, hw, width - hw), Mth.clamp(y, hh, Math.max(hh, height - hh)), 100);
        g.pose().scale(s, s, 1);
        g.pose().translate(-x, -y, 0);
        sheet(g, all.get(big), big, false, partial);
        g.pose().popPose();
    }

    private void sheet(GuiGraphics g, JsonObject o, int i, boolean over, float partial) {
        int x = sheetX(i), y = sheetY() - (over ? 3 : 0), w = sheetWidth(), h = sheetHeight();
        String key = Content.str(o, "key", "");
        boolean mine = key.equals(Content.str(vote, "mine", ""));
        g.fill(x + 3, y + 3, x + w + 3, y + h + 3, 0x50000000);
        Paper.panel(g, x, y, w, h);
        if (mine) g.renderOutline(x + 1, y + 1, w - 2, h - 2, Paper.RED);
        shape(g, key, x + w / 2, y + 20, Paper.BLUE);
        String stance = last() ? "" : key.equals("other") ? "NONE OF THESE" : key.toUpperCase(java.util.Locale.ROOT);
        g.drawString(font, stance, x + (w - font.width(stance)) / 2, y + 35, Paper.BLUE, false);
        int tw = w - 20;
        String label = Content.str(o, "label", ""), what = Content.str(o, "what", ""), pays = Content.str(o, "pays", "");
        float small = 47 + Paper.height(label, tw) + Paper.height(what, tw) + Paper.height(pays, tw) + 17 > h - 24 ? .75f : 1;
        int wide = (int) (tw / small), ty = 0;
        g.pose().pushPose();
        g.pose().translate(x + 10, y + 47, 0);
        g.pose().scale(small, small, 1);
        ty += Paper.text(g, label, 0, ty, wide, Paper.INK) + 3;
        ty += Paper.text(g, what, 0, ty, wide, 0xFF5F5A52) + 4;
        g.drawString(font, "Who pays", 0, ty, Paper.RED, false);
        Paper.text(g, pays, 0, ty + 10, wide, Paper.INK);
        g.pose().popPose();
        int by = y + h - 22;
        if (alone()) {
            float full = holding == i ? Math.min(1, (held + partial) / HOLD) : 0;
            g.fill(x + 10, by, x + w - 10, by + 12, 0xFFDDD5C3);
            g.fill(x + 10, by, x + 10 + (int) ((w - 20) * full), by + 12, Paper.BLUE);
            String hold = holding == i ? "Keep holding" : "Hold  [" + (i + 1) + "]";
            g.drawString(font, hold, x + (w - font.width(hold)) / 2, by + 2, full > .5 ? Paper.PAPER : Paper.INK, false);
        } else {
            String names = String.join(", ", Content.strings(o, "by"));
            Paper.line(g, names.isEmpty() ? "[" + (i + 1) + "]" : names, x + 10, by + 2, tw, names.isEmpty() ? Paper.FAINT : Paper.RED);
        }
        if (result != null && key.equals(Content.str(result, "key", ""))) {
            float in = 1 + Math.max(0, 4 - after - partial) * .6f;
            g.pose().pushPose();
            g.pose().translate(x + w / 2f, y + h / 2f, 200);
            g.pose().mulPose(Axis.ZP.rotationDegrees(-14));
            g.pose().scale(1.7f * in, 1.7f * in, 1);
            int half = font.width("DECIDED") / 2;
            g.fill(-half - 5, -8, half + 5, 8, 0xE0EFE9DC);
            g.renderOutline(-half - 5, -8, half * 2 + 10, 16, Paper.RED);
            g.drawString(font, "DECIDED", -half, -4, Paper.RED, false);
            g.pose().popPose();
        }
    }

    /** The museum's signs: a closed ring, a broken ring, two linked rings. The fourth is an empty square. */
    private static void shape(GuiGraphics g, String key, int x, int y, int color) {
        switch (key) {
            case "keep" -> ring(g, x, y, 0, 360, color);
            case "free" -> ring(g, x, y, -20, 270, color);
            case "share" -> {
                ring(g, x - 6, y, 0, 360, color);
                ring(g, x + 6, y, 0, 360, color);
            }
            default -> g.renderOutline(x - 9, y - 9, 18, 18, color);
        }
    }

    private static void ring(GuiGraphics g, int x, int y, int from, int to, int color) {
        for (int a = from; a < to; a += 5) {
            int px = Math.round(x + Mth.cos(a * Mth.DEG_TO_RAD) * 9 - 1), py = Math.round(y + Mth.sin(a * Mth.DEG_TO_RAD) * 9 - 1);
            g.fill(px, py, px + 2, py + 2, color);
        }
    }

    @Override
    protected void layout() {}

    @Override
    protected boolean press(double mx, double my) {
        press(at(mx, my));
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        holding = -1;
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_4) {
            if (holding < 0) press(key - GLFW.GLFW_KEY_1);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean keyReleased(int key, int scan, int mods) {
        if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_4) holding = -1;
        return super.keyReleased(key, scan, mods);
    }

    @Override
    public void onClose() {
        if (result == null) {
            closed = alone() ? "" : Content.str(vote, "id", "");
            if (alone()) StoryClient.send("pick", new JsonObject());
        }
        super.onClose();
    }
}
