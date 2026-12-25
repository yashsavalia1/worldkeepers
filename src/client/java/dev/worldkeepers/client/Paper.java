package dev.worldkeepers.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.worldkeepers.Worldkeepers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

/**
 * The one look of every screen: pale paper, blue construction lines, ink. Pictures come from tools/gui.py.
 * Panels draw their deckled edge up to 4 px outside the rectangle you give.
 */
public final class Paper {
    public static final int PAPER = 0xFFEFE9DC, INK = 0xFF2B2A28, BLUE = 0xFF2F5D8C, RED = 0xFFB5402F, FAINT = 0xFF857E71, GOLD = 0xFF9A7223, GREEN = 0xFF4E7D3A, WHITE = 0xFFFBF7EC;

    private static final ResourceLocation LETTERS = tex("letters"), ICONS = tex("icons"), SHEET = tex("paper"), BLUEPRINT = tex("blueprint"), GLOW = tex("glow");
    private static JsonObject letters;
    private static final Map<Character, int[]> GLYPHS = new HashMap<>();
    private static final Map<String, Integer> ICON_INDEX = new HashMap<>();
    private static final Map<String, float[]> ICON_MIDDLE = new HashMap<>();

    private Paper() {}

    public static ResourceLocation tex(String name) {
        return Worldkeepers.id("textures/gui/" + name + ".png");
    }

    // ---------------------------------------------------------------- sheets

    /** A sheet with a drawn border. Keep content 10 px away from the edge. */
    public static void panel(GuiGraphics g, int x, int y, int w, int h) {
        ground(g, "panel", x, y, w, h);
    }

    /** A small plain note, for the HUD and for lists. */
    public static void slip(GuiGraphics g, int x, int y, int w, int h, float alpha) {
        g.setColor(1, 1, 1, alpha);
        ground(g, "slip", x, y, w, h);
        g.setColor(1, 1, 1, 1);
    }

    /** A red note for something that is wrong or urgent. Text on it is {@link #WHITE}. */
    public static void alert(GuiGraphics g, int x, int y, int w, int h) {
        ground(g, "alert", x, y, w, h);
    }

    /** ImmediatelyFast collects what the HUD draws and sorts it by texture: without a cut before and after it, a sheet covers its own icons. */
    private static void ground(GuiGraphics g, String name, int x, int y, int w, int h) {
        g.flush();
        sprite(g, name, x - 4, y - 4, w + 8, h + 8);
        g.flush();
    }

    /** Only the blue lines, for pictures and lists inside a panel. */
    public static void frame(GuiGraphics g, int x, int y, int w, int h) {
        sprite(g, "frame", x, y, w, h);
    }

    /** Any sprite of textures/gui/sprites. */
    public static void sprite(GuiGraphics g, String name, int x, int y, int w, int h) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.blitSprite(Worldkeepers.id(name), x, y, w, h);
    }

    /** The whole screen as a drawing board. Drawing on it moves with sx, sy. */
    public static void sheet(GuiGraphics g, int x, int y, int w, int h, float sx, float sy) {
        g.blit(SHEET, x, y, w, h, sx, sy, w, h, 320, 320);
    }

    public static void blueprint(GuiGraphics g, int x, int y, int w, int h) {
        g.blit(BLUEPRINT, x, y, w, h, 0, 0, w, h, 320, 320);
    }

    /** Darkens the world behind a screen. */
    public static void dim(GuiGraphics g) {
        g.fill(0, 0, g.guiWidth(), g.guiHeight(), 0xA0141A22);
    }

    /** A soft round light. */
    public static void glow(GuiGraphics g, float x, float y, float radius, int argb) {
        tint(g, argb);
        RenderSystem.enableBlend();
        g.pose().pushPose();
        g.pose().translate(x - radius, y - radius, 0);
        g.pose().scale(radius / 32, radius / 32, 1);
        g.blit(GLOW, 0, 0, 0, 0, 64, 64, 64, 64);
        g.pose().popPose();
        g.setColor(1, 1, 1, 1);
    }

    private static void tint(GuiGraphics g, int argb) {
        g.setColor((argb >> 16 & 255) / 255f, (argb >> 8 & 255) / 255f, (argb & 255) / 255f, (argb >>> 24) / 255f);
    }

    // ---------------------------------------------------------------- text

    /** Wrapped text. Returns the height used. */
    public static int text(GuiGraphics g, String text, int x, int y, int width, int color) {
        Font font = Minecraft.getInstance().font;
        int dy = 0;
        for (var line : font.split(Component.literal(text), width)) {
            g.drawString(font, line, x, y + dy, color, false);
            dy += 10;
        }
        return dy;
    }

    /** Height {@link #text} would use. */
    public static int height(String text, int width) {
        return Minecraft.getInstance().font.split(Component.literal(text), width).size() * 10;
    }

    /** One line in a narrow place. What is too long is written smaller, and what is still too long in small rows around the middle of the line. Nothing is ever cut. */
    public static void line(GuiGraphics g, String text, int x, int y, int width, int color) {
        line(g, text, x, y, width, color, false);
    }

    /** The same, each row in the middle of the width. */
    public static void centered(GuiGraphics g, String text, int x, int y, int width, int color) {
        line(g, text, x, y, width, color, true);
    }

    private static void line(GuiGraphics g, String text, int x, int y, int width, int color, boolean middle) {
        Font font = Minecraft.getInstance().font;
        int wide = font.width(text);
        if (wide <= width) {
            g.drawString(font, text, middle ? x + (width - wide) / 2 : x, y, color, false);
            return;
        }
        width = Math.max(24, width);
        float k = width / (float) wide;
        List<FormattedCharSequence> rows = List.of(Component.literal(text).getVisualOrderText());
        // Half size is one real pixel for each dot of a letter at the smallest setting of the interface. Below that it cannot be read.
        if (k < .7f) for (k = .75f; k >= .5f; k -= .05f) if ((rows = font.split(Component.literal(text), (int) (width / k))).size() <= 2) break;
        k = Math.max(.5f, k);
        g.pose().pushPose();
        g.pose().translate(x, y + 4 - rows.size() * 4.5f * k, 0);
        g.pose().scale(k, k, 1);
        for (int i = 0; i < rows.size(); i++) g.drawString(font, rows.get(i), middle ? (int) ((width / k - font.width(rows.get(i))) / 2) : 0, i * 9, color, false);
        g.pose().popPose();
    }

    /** Drawn letters in one line, smaller when they are wider than the place. */
    public static float fitted(GuiGraphics g, String text, float x, float y, float height, float width, int argb) {
        float size = Math.min(height, height * width / Math.max(1, lettersWidth(text, height)));
        return letters(g, text, x, y + (height - size) / 2, size, argb);
    }

    /** A name in drawn letters and beside it what somebody does. The name gives way first. */
    public static void named(GuiGraphics g, String name, String job, int x, int y, int width) {
        float size = Math.min(9, 9 * width / Math.max(1, lettersWidth(name, 9)));
        int need = job.isEmpty() ? 0 : (int) Math.min(width * .45f, Minecraft.getInstance().font.width(job) * .75f) + 8;
        while (size > 5.5f && lettersWidth(name, size) + need > width) size -= .25f;
        int wide = (int) Math.ceil(letters(g, name, x, y + (9 - size) / 2, size, INK)) + 8;
        if (!job.isEmpty()) line(g, job, x + wide, y + 1, width - wide, BLUE);
    }

    /** Headline in drawn letters, 10 px high. */
    public static void title(GuiGraphics g, String text, int centerX, int y) {
        letters(g, text, centerX - lettersWidth(text, 10) / 2f, y - 1, 10, INK);
    }

    /** Drawn letters. height is that of a capital. Lower case becomes small capitals. Returns the width. */
    public static float letters(GuiGraphics g, String text, float x, float y, float height, int argb) {
        load();
        if (!drawable(text)) {
            Font font = Minecraft.getInstance().font;
            g.pose().pushPose();
            g.pose().translate(x, y, 0);
            g.pose().scale(height / 8, height / 8, 1);
            g.drawString(font, text, 0, 0, argb, false);
            g.pose().popPose();
            return font.width(text) * height / 8;
        }
        int cap = letters.get("cap").getAsInt(), pad = letters.get("pad").getAsInt(), h = letters.get("h").getAsInt(), tw = letters.get("tw").getAsInt(), th = letters.get("th").getAsInt();
        float k = height / cap;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        tint(g, argb);
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(k, k, 1);
        int cx = 0;
        for (char c : text.toCharArray()) {
            int[] q = GLYPHS.get(c);
            if (q != null) g.blit(LETTERS, cx - pad, -pad, q[0], q[1], q[2], h, tw, th);
            cx += advance(c);
        }
        g.pose().popPose();
        g.setColor(1, 1, 1, 1);
        return cx * k;
    }

    public static float lettersWidth(String text, float height) {
        load();
        if (!drawable(text)) return Minecraft.getInstance().font.width(text) * height / 8;
        int w = 0;
        for (char c : text.toCharArray()) w += advance(c);
        return w * height / letters.get("cap").getAsInt();
    }

    private static int advance(char c) {
        int[] q = GLYPHS.get(c);
        return q == null ? 13 : q[2] - 2 * letters.get("pad").getAsInt() + 9;
    }

    private static boolean drawable(String text) {
        return !GLYPHS.isEmpty() && text.chars().allMatch(c -> c == ' ' || GLYPHS.containsKey((char) c));
    }

    private static void load() {
        if (letters != null) return;
        letters = new JsonObject();
        letters.addProperty("cap", 32);
        try (Reader a = Minecraft.getInstance().getResourceManager().openAsReader(Worldkeepers.id("textures/gui/letters.json"));
             Reader b = Minecraft.getInstance().getResourceManager().openAsReader(Worldkeepers.id("textures/gui/icons.json"))) {
            letters = JsonParser.parseReader(a).getAsJsonObject();
            letters.getAsJsonObject("g").entrySet().forEach(e -> {
                JsonArray q = e.getValue().getAsJsonArray();
                GLYPHS.put(e.getKey().charAt(0), new int[]{q.get(0).getAsInt(), q.get(1).getAsInt(), q.get(2).getAsInt()});
            });
            JsonArray names = JsonParser.parseReader(b).getAsJsonArray();
            for (int i = 0; i < names.size(); i++) ICON_INDEX.put(names.get(i).getAsString(), i);
            try (var in = Minecraft.getInstance().getResourceManager().open(ICONS); NativeImage all = NativeImage.read(in)) {
                for (int i = 0; i < names.size(); i++) ICON_MIDDLE.put(names.get(i).getAsString(), middle(all, i % 8 * 32, i / 8 * 32));
            }
        } catch (Exception e) {
            Worldkeepers.LOG.warn("No drawn letters", e);
        }
    }

    /** Where the middle of what is drawn lies in a cell of 32 x 32. */
    private static float[] middle(NativeImage all, int x0, int y0) {
        int left = 32, top = 32, right = 0, low = 0;
        for (int i = 0; i < 1024; i++) if ((all.getPixelRGBA(x0 + i % 32, y0 + i / 32) >>> 24) > 60) {
            left = Math.min(left, i % 32);
            right = Math.max(right, i % 32 + 1);
            top = Math.min(top, i / 32);
            low = Math.max(low, i / 32 + 1);
        }
        return new float[]{(left + right) / 2f, (top + low) / 2f};
    }

    // ---------------------------------------------------------------- icons, bars, tooltips

    /**
     * 16 x 16. tower house city temple mine camp gate skull ruin tree boat bridge well stone star quest pin player arrow chest person lamp key door gear
     * sword heart question check cross moon sun crown map bell book flag shop farm bone cloud eye paw wheel scale letter circle ring2 broken note bench lock eraser.
     * Unknown names draw a tower.
     */
    public static void icon(GuiGraphics g, String name, int x, int y) {
        icon(g, name, x, y, 16, 0xFFFFFFFF);
    }

    public static void icon(GuiGraphics g, String name, float x, float y, float size, int tint) {
        load();
        int i = ICON_INDEX.getOrDefault(name, 0), th = (ICON_INDEX.size() + 7) / 8 * 32;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        tint(g, tint);
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(size / 32, size / 32, 1);
        g.blit(ICONS, 0, 0, i % 8 * 32, i / 8 * 32, 32, 32, 256, th);
        g.pose().popPose();
        g.setColor(1, 1, 1, 1);
    }

    /** A measured bar, filled from the left. frac 0..1. */
    public static void bar(GuiGraphics g, int x, int y, int w, int h, float frac, int argb) {
        g.fill(x, y, x + w, y + h, 0xFFFBF7EC);
        int f = Math.round(Mth.clamp(frac, 0, 1) * (w - 2));
        g.fill(x + 1, y + 1, x + 1 + f, y + h - 1, argb);
        if (f > 0 && h > 4) g.fill(x + 1, y + 1, x + 1 + f, y + 2, 0x50FFFFFF);
        for (int i = 1; i < 4; i++) g.fill(x + w * i / 4, y + h - 2, x + w * i / 4 + 1, y + h, 0x902F5D8C);
        g.renderOutline(x, y, w, h, BLUE);
    }

    /** A note at the mouse that stays on the screen. The first line is the headline. */
    public static void tooltip(GuiGraphics g, List<String> lines, int mx, int my) {
        if (lines.isEmpty()) return;
        Font font = Minecraft.getInstance().font;
        List<FormattedCharSequence> out = new ArrayList<>();
        int heads = 0;
        for (int i = 0; i < lines.size(); i++) {
            out.addAll(font.split(Component.literal(lines.get(i)), 180));
            if (i == 0) heads = out.size();
        }
        int w = out.stream().mapToInt(font::width).max().orElse(0) + 14, h = out.size() * 10 + 12;
        int x = mx + 10 + w > g.guiWidth() ? Math.max(4, mx - w - 6) : mx + 10, y = Mth.clamp(my - 6, 4, Math.max(4, g.guiHeight() - h - 4));
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        sprite(g, "tip", x - 4, y - 4, w + 8, h + 8);
        for (int i = 0; i < out.size(); i++) g.drawString(font, out.get(i), x + 7, y + 7 + i * 10, i < heads ? INK : 0xFF5C564B, false);
        g.pose().popPose();
    }

    // ---------------------------------------------------------------- widgets

    public static Button button(String label, int x, int y, int w, int h, Runnable press) {
        return new Sketch(label, null, () -> false, x, y, w, h, press);
    }

    /** With an icon left of the label. An empty label makes a square icon button with the hint as its tooltip. */
    public static Button button(String icon, String label, String hint, int x, int y, int w, int h, Runnable press) {
        Button b = new Sketch(label.isEmpty() ? "" : label, icon, () -> false, x, y, w, h, press);
        if (!hint.isEmpty()) b.setTooltip(Tooltip.create(Component.literal(hint)));
        return b;
    }

    /** One of several, drawn pressed while selected says so. */
    public static Button tab(String label, int x, int y, int w, int h, BooleanSupplier selected, Runnable press) {
        return new Sketch(label, null, selected, x, y, w, h, press);
    }

    /** Ink on white with a red line while you write. */
    public static EditBox field(int x, int y, int w, int h, String hint) {
        EditBox box = new EditBox(Minecraft.getInstance().font, x + 5, y + (h - 8) / 2, w - 10, 10, Component.literal(hint)) {
            @Override
            public void renderWidget(GuiGraphics g, int mx, int my, float partial) {
                int x = getX() - 5, y = getY() - (h - 8) / 2;
                sprite(g, isFocused() ? "field_on" : "field", x, y, w, h);
                // Vanilla draws a shadow under every text. Dark text on white is only readable without it.
                Font font = Minecraft.getInstance().font;
                String shown = getValue();
                while (font.width(shown) > w - 14) shown = shown.substring(1);
                if (shown.isEmpty()) g.drawString(font, hint, x + 5, y + (h - 8) / 2, FAINT, false);
                else g.drawString(font, shown, x + 5, y + (h - 8) / 2, INK, false);
                int hidden = getValue().length() - shown.length(), at = Mth.clamp(getCursorPosition() - hidden, 0, shown.length());
                if (isFocused() && net.minecraft.Util.getMillis() / 400 % 2 == 0) {
                    int cx = x + 5 + font.width(shown.substring(0, at));
                    g.fill(cx, y + (h - 8) / 2 - 1, cx + 1, y + (h - 8) / 2 + 9, RED);
                }
            }

            @Override
            public boolean isMouseOver(double mx, double my) {
                int x = getX() - 5, y = getY() - (h - 8) / 2;
                return visible && mx >= x && mx < x + w && my >= y && my < y + h;
            }
        };
        box.setBordered(false);
        box.setMaxLength(48);
        return box;
    }

    /** Draws a vanilla button in our style, without text when label is null. blue: white lines on a blueprint instead of ink on paper. */
    public static void skin(GuiGraphics g, Component label, int x, int y, int w, int h, boolean active, boolean hover, boolean blue) {
        sprite(g, (blue ? "blue" : "button") + (!active ? "_off" : hover ? "_on" : ""), x, y, w, h);
        if (label != null) middle(g, null, 0, 0, label, x, y, w, h, blue ? active ? 0xFFFFFFFF : 0xFF9DB2C4 : active ? INK : FAINT);
    }

    /** What stands on a button: a picture, words or both, together in the exact middle. icon may be null, the label empty. */
    public static void middle(GuiGraphics g, String icon, int size, int tint, Component label, int x, int y, int w, int h, int color) {
        load();
        Font font = Minecraft.getInstance().font;
        // A letter has an empty column behind it and stands in 7 rows.
        int full = font.width(label), gap = size > 0 && full > 0 ? 3 : 0, wide = full == 0 ? 0 : Math.min(full - 1, w - 6 - size - gap);
        float left = x + (w - size - gap - wide) / 2f, k = (float) Minecraft.getInstance().getWindow().getGuiScale();
        if (icon != null) {
            float[] at = ICON_MIDDLE.getOrDefault(icon, new float[]{16, 16});
            icon(g, icon, left + size / 2f - at[0] * size / 32, y + h / 2f - at[1] * size / 32, size, tint);
        }
        if (full == 0) return;
        g.pose().pushPose();
        g.pose().translate(Math.round((left + size + gap) * k) / k, Math.round((y + (h - 7) / 2f) * k) / k, 0);
        if (full - 1 > wide) centered(g, label.getString(), 0, 0, wide, color);
        else g.drawString(font, label, 0, 0, color, false);
        g.pose().popPose();
    }

    private static final class Sketch extends Button {
        private final String icon;
        private final BooleanSupplier selected;

        Sketch(String label, String icon, BooleanSupplier selected, int x, int y, int w, int h, Runnable press) {
            super(x, y, w, h, Component.literal(label), b -> press.run(), DEFAULT_NARRATION);
            this.icon = icon;
            this.selected = selected;
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            boolean on = selected.getAsBoolean();
            sprite(g, !active ? "button_off" : on || isHoveredOrFocused() ? "button_on" : "button", getX(), getY(), width, height);
            middle(g, icon, icon == null ? 0 : Math.min(16, height - 2), active ? 0xFFFFFFFF : 0x80FFFFFF, getMessage(), getX(), getY(), width, height, !active ? FAINT : on ? BLUE : INK);
        }
    }

    /** A list that is longer than its frame. Call wheel from mouseScrolled, begin and end around drawing, and shift content by {@link #offset}. */
    public static final class Scroll {
        private double want, at;
        public int content;
        public int x, y, w, h;

        public void place(int x, int y, int w, int h) {
            this.x = x;
            this.y = y;
            this.w = Math.max(1, w);
            this.h = Math.max(1, h);
        }

        public void reset() {
            want = at = 0;
        }

        public int offset() {
            return (int) Math.round(at);
        }

        public boolean over(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }

        public boolean wheel(double mx, double my, double amount) {
            if (!over(mx, my)) return false;
            want = Mth.clamp(want - amount * 24, 0, Math.max(0, content - h));
            return true;
        }

        public void begin(GuiGraphics g) {
            want = Mth.clamp(want, 0, Math.max(0, content - h));
            at = Math.abs(want - at) < .5 ? want : Mth.lerp(.35, at, want);
            g.enableScissor(x, y, x + w, y + h);
        }

        public void end(GuiGraphics g) {
            g.disableScissor();
            if (content <= h) return;
            int bar = Math.max(12, h * h / content), top = y + (int) ((h - bar) * at / Math.max(1, content - h));
            g.fill(x + w - 2, y, x + w - 1, y + h, 0x402F5D8C);
            g.fill(x + w - 3, top, x + w, top + bar, BLUE);
        }
    }
}
