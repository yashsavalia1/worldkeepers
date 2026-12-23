package dev.worldkeepers.client.title;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.core.Content;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The square of Firstmark as it stands in a story. Pictures and measures come from tools/gui.py. */
final class SquareScene {
    private record Part(String name, float x, float y, float w, float h, float depth, List<float[]> lights) {}

    /** From how many settled worlds on a part has colour. */
    private static final Map<String, Integer> FROM = Map.ofEntries(Map.entry("shop", 0), Map.entry("stone", 0), Map.entry("bench", 1), Map.entry("sign", 1), Map.entry("ground", 2), Map.entry("inn", 3),
            Map.entry("lamp", 3), Map.entry("stall", 4), Map.entry("smithy", 5), Map.entry("tree", 6), Map.entry("city", 7), Map.entry("hills", 8), Map.entry("meadow", 0), Map.entry("people", 0));
    private static final float[][] CHIMNEYS = {{324, 114}, {404, 106}, {518, 106}, {662, 121}};
    private static List<Part> parts;

    private final TitleClient.Summary save;
    private float ox, oy, k, wakeUntil = -1;

    SquareScene(TitleClient.Summary save) {
        this.save = save;
    }

    private static List<Part> parts() throws Exception {
        if (parts != null) return parts;
        List<Part> out = new ArrayList<>();
        try (Reader r = Minecraft.getInstance().getResourceManager().openAsReader(Worldkeepers.id("textures/gui/title/scene.json"))) {
            for (var e : JsonParser.parseReader(r).getAsJsonArray()) {
                JsonObject o = e.getAsJsonObject();
                JsonArray b = o.getAsJsonArray("box");
                List<float[]> lights = new ArrayList<>();
                for (var l : o.getAsJsonArray("lights")) {
                    JsonArray a = l.getAsJsonArray();
                    lights.add(new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat(), a.get(3).getAsFloat()});
                }
                out.add(new Part(Content.str(o, "name", ""), b.get(0).getAsFloat(), b.get(1).getAsFloat(), b.get(2).getAsFloat(), b.get(3).getAsFloat(), (float) Content.num(o, "depth", 1), lights));
            }
        }
        return parts = out;
    }

    /** t: seconds since the screen opened. mx, my: mouse as -1..1. */
    void render(GuiGraphics g, int x, int y, int w, int h, float t, float mx, float my) throws Exception {
        String end = save.ending();
        boolean dusk = end.equals("inherit"), night = end.equals("destroy"), dawn = end.equals("release"), full = end.equals("complete");
        int progress = save.progress();
        float drawn = Mth.clamp(t / 2.2f, 0, 1), colour = Mth.clamp((t - 1.6f) / 1.8f, 0, 1);
        k = Math.max(w / 640f, h / 360f);
        ox = x + w - 672 * k;
        oy = y + h / 2f - 198 * k;
        Paper.sheet(g, x, y, w, h, 0, 0);
        g.enableScissor(x, y, x + (int) (w * drawn), y + h);
        float sky = colour * Mth.clamp(progress - 8, 0, 1);
        if (sky > 0) {
            int top = dusk ? 0x3B3358 : night ? 0x0E1630 : dawn ? 0x9FD0DE : 0xAFD0E0, low = dusk ? 0xE59A62 : night ? 0x34486F : dawn ? 0xF8E6BE : 0xF3EBD4, a = Math.max(1, (int) (sky * 255)) << 24;
            g.fillGradient(x, y, x + w, y + (int) (h * .72f), a | top, a | low);
        }
        heavens(g, t, dusk, night, colour * (progress >= 0 ? 1 : 0));
        int tint = dusk ? 0xDCB3B8 : night ? 0x7488BC : 0xFFFFFF;
        Set<String> without = dawn ? Set.of("ground", "city", "tree", "shop", "inn", "smithy", "sign", "bench", "stall", "people", "lamp") : full ? Set.of("meadow") : Set.of("meadow", "people");
        for (Part p : parts()) {
            if (without.contains(p.name)) continue;
            float sway = (float) Math.sin(t * .13) * 3 * p.depth, dx = ox + (sway - mx * 9 * p.depth) * k, dy = oy - my * 4 * p.depth * k;
            float c = colour * (progress >= FROM.getOrDefault(p.name, 0) ? 1 : 0);
            if (c < 1) picture(g, p, "line", dx, dy, 0xFFFFFFFF);
            if (c > 0) picture(g, p, "colour", dx, dy, (int) (c * 255) << 24 | tint);
            lights(g, p, dx, dy, t, dusk || night, c);
            if (p.name.equals("smithy") && c > 0) for (float[] q : CHIMNEYS) smoke(g, q, dx, dy, t, c);
            if (p.name.equals("ground") && !night) dog(g, 283, 268, sway, mx, my, t, false, colour * (progress >= 0 ? 1 : 0), tint);
            if (p.name.equals("stone") && dawn) dog(g, 452, 326, sway, mx, my, t, true, colour, tint);
            if (p.name.equals("smithy") && full) lanterns(g, dx, dy, t, colour);
        }
        if (progress >= 0 && end.isEmpty()) {
            float reach = Mth.lerp(progress / 10f, .70f, .97f), breath = (float) Math.sin(t * .4) * 3, uh = h + 8, uw = uh * 300 / 396;
            blit(g, "title/unfinishing", x + w * reach + breath, y - 4, uw, uh, 300, 396, 0, 300, (int) (colour * 255) << 24 | 0xFFFFFF);
        }
        for (int i = 0; i < 16; i++) paper(g, x, y, w, h, t, i, night);
        g.disableScissor();
        if (drawn < 1) g.fill(x + (int) (w * drawn), y, x + (int) (w * drawn) + 1, y + h, 0x802F5D8C);
    }

    private static void blit(GuiGraphics g, String name, float x, float y, float w, float h, int tw, int th, int u, int uw, int argb) {
        ResourceLocation id = Paper.tex(name);
        g.setColor((argb >> 16 & 255) / 255f, (argb >> 8 & 255) / 255f, (argb & 255) / 255f, (argb >>> 24) / 255f);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(w / uw, h / th, 1);
        g.blit(id, 0, 0, u, 0, uw, th, tw, th);
        g.pose().popPose();
        g.setColor(1, 1, 1, 1);
    }

    private void picture(GuiGraphics g, Part p, String mode, float dx, float dy, int argb) {
        int tw = Math.round(p.w * 3), th = Math.round(p.h * 3);
        blit(g, "title/" + p.name + "_" + mode, dx + p.x * k, dy + p.y * k, p.w * k, p.h * k, tw, th, 0, tw, argb);
    }

    /** The shop has a light in the window. Always. */
    private void lights(GuiGraphics g, Part p, float dx, float dy, float t, boolean dark, float c) {
        boolean shop = p.name.equals("shop"), lamp = p.name.equals("lamp");
        for (int i = 0; i < p.lights.size(); i++) {
            float[] l = p.lights.get(i);
            boolean on = shop && i >= p.lights.size() - 2 || p.name.equals("smithy") && i == 0 && c > 0 || p.name.equals("people") || dark && c > 0 && (i * 7 + p.name.length()) % 5 != 0;
            if (!on || t < 1.2f) continue;
            float flicker = .82f + .1f * (float) Math.sin(t * 5 + i * 2) * (float) Math.sin(t * 3.1 + i), cx = dx + (l[0] + l[2] / 2) * k, cy = dy + (l[1] + l[3] / 2) * k;
            g.fill((int) (dx + l[0] * k), (int) (dy + l[1] * k), (int) (dx + (l[0] + l[2]) * k), (int) (dy + (l[1] + l[3]) * k), (int) (150 * flicker) << 24 | 0xFFD36B);
            Paper.glow(g, cx, cy, Math.max(l[2], l[3]) * k * (dark ? 1.9f : 1.3f), (int) ((dark ? 120 : 80) * flicker) << 24 | 0xFFC04A);
        }
        if (lamp && t > 1.4f) {
            float on = Math.min(1, (t - 1.4f) * 2) * (t < 1.9f && (int) (t * 20) % 3 == 0 ? .2f : 1), beat = .92f + .08f * (float) Math.sin(t * 4);
            Paper.glow(g, dx + 366 * k, dy + 193 * k, 44 * k * beat, (int) (on * (dark ? 190 : 120)) << 24 | 0xFFC95C);
            Paper.glow(g, dx + 366 * k, dy + 193 * k, 9 * k, (int) (on * 235) << 24 | 0xFFF0B8);
        }
    }

    private void smoke(GuiGraphics g, float[] at, float dx, float dy, float t, float c) {
        for (int i = 0; i < 5; i++) {
            float age = (t * .22f + i / 5f + at[0] * .01f) % 1;
            Paper.glow(g, dx + (at[0] + age * 16 + (float) Math.sin(age * 6 + i) * 3) * k, dy + (at[1] - age * 42) * k, (4 + age * 11) * k, (int) (c * 90 * (1 - age)) << 24 | 0xF2EEE6);
        }
    }

    private void heavens(GuiGraphics g, float t, boolean dusk, boolean night, float c) {
        if (c <= 0) return;
        int a = (int) (c * 255);
        String sun = save.resolved().getOrDefault("buried_sun", "");
        if (dusk) {
            Paper.glow(g, ox + 330 * k, oy + 58 * k, 60 * k, (int) (c * 130) << 24 | 0xFFE9B0);
            Paper.glow(g, ox + 330 * k, oy + 58 * k, 7 * k, a << 24 | 0xFFFFFF);
        } else if (night) {
            for (int i = 0; i < 9; i++) {
                float px = ox + (250 + i * 49 + (float) Math.sin(t * .2 + i * 2) * 9) * k, py = oy + (44 + (i * 37 % 60) + (float) Math.cos(t * .17 + i) * 7) * k, glow = i % 4 == 1 ? .5f + .5f * (float) Math.sin(t * 7 + i) : 1;
                g.fill((int) px, (int) (py + 5 * k), (int) px + 1, (int) (py + (24 + i % 3 * 7) * k), (int) (c * 110) << 24 | 0xBFD0E8);
                Paper.glow(g, px, py, 17 * k, (int) (c * 120 * glow) << 24 | 0xFFD98A);
                Paper.icon(g, "lamp", px - 6 * k, py - 6 * k, 12 * k, a << 24 | 0xFFFFFF);
            }
        } else if (!sun.isEmpty() || !save.ending().isEmpty()) {
            float r = sun.equals("free") ? 34 : 62;
            Paper.glow(g, ox + 382 * k, oy + 62 * k, r * k, (int) (c * 170) << 24 | 0xFFDF8E);
            Paper.glow(g, ox + 382 * k, oy + 62 * k, r * .36f * k, a << 24 | 0xFFF6D8);
        }
        if (save.resolved().containsKey("borrowed_moon") && !night) Paper.icon(g, "moon", ox + 590 * k, oy + 44 * k, 24 * k, (int) (c * 170) << 24 | 0xF0F0FF);
    }

    /** Ten small lamps on a line from roof to roof. */
    private void lanterns(GuiGraphics g, float dx, float dy, float t, float c) {
        for (int i = 0; i <= 60; i++) {
            float f = i / 60f, px = 306 + f * 300, py = 112 + 34 * (1 - (2 * f - 1) * (2 * f - 1)) + (float) Math.sin(t + f * 9);
            g.fill((int) (dx + px * k), (int) (dy + py * k), (int) (dx + px * k) + 1, (int) (dy + py * k) + 1, (int) (c * 200) << 24 | 0x22252B);
            if (i % 6 != 3) continue;
            Paper.glow(g, dx + px * k, dy + (py + 6) * k, 13 * k, (int) (c * 130) << 24 | 0xFFC95C);
            Paper.icon(g, "lamp", dx + (px - 5) * k, dy + py * k, 10 * k, (int) (c * 255) << 24 | 0xFFFFFF);
        }
    }

    /** Inch sleeps, breathes, and sometimes lifts his head. */
    private void dog(GuiGraphics g, float px, float py, float sway, float mx, float my, float t, boolean young, float c, int tint) {
        boolean up = young || t < wakeUntil || t % 23 > 19.5f;
        int pose = up ? 2 : (int) (t / 1.5f) % 2;
        float x = ox + (px + sway - mx * 9 * .6f) * k, y = oy + (py - my * 2.4f) * k;
        dogBox = new float[]{x, y, 44 * k, 27 * k};
        if (c < 1) blit(g, "title/inch_line", x, y, 44 * k, 27 * k, 396, 81, pose * 132, 132, 0xFFFFFFFF);
        if (c > 0) blit(g, "title/inch_colour", x, y, 44 * k, 27 * k, 396, 81, pose * 132, 132, (int) (c * 255) << 24 | tint);
    }

    private float[] dogBox;

    boolean pet(double mx, double my, float t) {
        if (dogBox == null || mx < dogBox[0] || my < dogBox[1] || mx > dogBox[0] + dogBox[2] || my > dogBox[1] + dogBox[3]) return false;
        wakeUntil = t + 4;
        return true;
    }

    static void papers(GuiGraphics g, int w, int h, float t) {
        for (int i = 0; i < 16; i++) paper(g, 0, 0, w, h, t, i, false);
    }

    private static void paper(GuiGraphics g, int x, int y, int w, int h, float t, int i, boolean night) {
        float speed = 5 + i % 5 * 2.3f, px = x + Mth.positiveModulo(i * 137.5f + t * speed, w + 40) - 20, py = y + Mth.positiveModulo(i * 71.3f + t * speed * .45f, h + 20) - 10 + (float) Math.sin(t * .8 + i) * 8;
        g.pose().pushPose();
        g.pose().translate(px, py, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(t * (i % 2 == 0 ? 14 : -11) + i * 40));
        g.pose().scale(1, (float) Math.cos(t * .9 + i * 1.7), 1);
        int s = 1 + i % 3;
        g.fill(-s, -s, s, s, night ? 0x70C8D6EE : 0xB0FFFFFF);
        if (s > 1) g.fill(-s, 0, s, 1, 0x602F5D8C);
        g.pose().popPose();
    }
}
