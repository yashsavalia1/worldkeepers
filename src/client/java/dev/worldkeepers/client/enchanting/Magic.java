package dev.worldkeepers.client.enchanting;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.BookModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;

/** What moves in the menu of the Enchanting Table: the book, the strange letters that fly to it, sparkles. */
final class Magic {
    private static final ResourceLocation BOOK = ResourceLocation.withDefaultNamespace("textures/entity/enchanting_table_book.png"), LETTERS = ResourceLocation.withDefaultNamespace("alt");

    private record Spark(float x, float y, float dx, float dy, int born, int life, int color) {}

    private final RandomSource random = RandomSource.create();
    private final List<Spark> sparks = new ArrayList<>();
    private BookModel model;
    private int time;
    private float flip, oFlip, flipT, flipA, open, oOpen;

    static Component letters(String text) {
        return Component.literal(text).withStyle(s -> s.withFont(LETTERS));
    }

    /** Always the same words for the same seed. */
    static String words(long seed, int length) {
        RandomSource r = RandomSource.create(seed);
        StringBuilder s = new StringBuilder();
        for (int i = 0, left = 3 + r.nextInt(5); i < length; i++) {
            if (left-- == 0) {
                s.append(' ');
                left = 3 + r.nextInt(5);
            } else s.append((char) ('a' + r.nextInt(26)));
        }
        return s.toString();
    }

    void tick(boolean opened) {
        time++;
        oFlip = flip;
        oOpen = open;
        open = Mth.clamp(open + (opened ? .2f : -.2f), 0, 1);
        flipA += (Mth.clamp((flipT - flip) * .4f, -.2f, .2f) - flipA) * .9f;
        flip += flipA;
        sparks.removeIf(s -> time - s.born > s.life);
    }

    void turnPages(int about) {
        flipT += about + random.nextInt(3);
    }

    void burst(float x, float y, int count, float speed) {
        for (int i = 0; i < count; i++) {
            double way = random.nextDouble() * Math.PI * 2, far = (.3 + random.nextDouble()) * speed;
            sparks.add(new Spark(x, y, (float) (Math.cos(way) * far), (float) (Math.sin(way) * far), time, 10 + random.nextInt(14), random.nextBoolean() ? 0xFFFFFF : 0xFFF0A0));
        }
    }

    void sparks(GuiGraphics g, float part) {
        g.pose().pushPose();
        g.pose().translate(0, 0, 250);
        for (Spark s : sparks) {
            float age = time - s.born + part, left = 1 - age / s.life, slow = age * (1 - age / s.life * .4f);
            if (left > 0) star(g, Math.round(s.x + s.dx * slow), Math.round(s.y + s.dy * slow), s.color, left);
        }
        g.pose().popPose();
    }

    private static void star(GuiGraphics g, int x, int y, int color, float bright) {
        int c = color | (int) (bright * 255) << 24, arm = color | (int) (bright * 110) << 24;
        g.fill(x, y, x + 1, y + 1, c);
        if (bright < .4) return;
        g.fill(x - 1, y, x, y + 1, arm);
        g.fill(x + 1, y, x + 2, y + 1, arm);
        g.fill(x, y - 1, x + 1, y, arm);
        g.fill(x, y + 1, x + 1, y + 2, arm);
    }

    /** A band of light passes now and then, and a few stars twinkle. */
    void glint(GuiGraphics g, int x, int y, int w, int h, int seed, float part) {
        float now = time + part;
        int band = (int) ((now * 2.5f + y) % 320) - 20;
        for (int row = 0; row < h; row++) {
            int from = Mth.clamp(band - row, 0, w), to = Mth.clamp(band - row + 9, 0, w);
            if (to > from) g.fill(x + from, y + row, x + to, y + row + 1, 0x28FFFFFF);
        }
        for (int i = 0; i < 3; i++) {
            float t = now / 34 + i * .37f + (seed & 15) / 16f;
            RandomSource r = RandomSource.create(seed * 31L + i * 7919L + Mth.floor(t) * 104729L);
            r.nextInt();
            star(g, x + 2 + r.nextInt(w - 4), y + 2 + r.nextInt(h - 4), 0xFFFBE0, Mth.sin(Mth.frac(t) * Mth.PI) * .8f);
        }
    }

    /** The letters rise from the floor of the well and vanish in the book. */
    void flying(GuiGraphics g, Font font, int x, int y, int w, int h, int bookX, int bookY, float part) {
        int count = 6 + h / 14;
        for (int i = 0; i < count; i++) {
            float t = (time + part) / 90 + (float) i / count, on = Mth.frac(t);
            RandomSource r = RandomSource.create(i * 7919L + Mth.floor(t) * 104729L);
            r.nextInt();
            int fromX = x + 2 + r.nextInt(w - 10), fromY = y + h - 9;
            float px = Mth.lerp(on * on, fromX, bookX - 3), py = Mth.lerp(on, fromY, bookY - 4);
            int alpha = (int) (Mth.sin(on * Mth.PI) * (70 + 110 * Mth.lerp(part, oOpen, open)));
            if (alpha > 8) g.drawString(font, letters("" + (char) ('a' + r.nextInt(26))), Math.round(px), Math.round(py), alpha << 24 | 0xD8C79C, false);
        }
    }

    /** The book of the game's own menu, its middle at x and y. */
    void book(GuiGraphics g, int x, int y, float part) {
        if (model == null) model = new BookModel(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.BOOK));
        float o = Mth.lerp(part, oOpen, open), f = Mth.lerp(part, oFlip, flip);
        g.flush();
        Lighting.setupForEntityInInventory();
        g.pose().pushPose();
        g.pose().translate(x + (1 - o) * .5f, y + 1, 100);
        g.pose().scale(-36, 36, 36);
        g.pose().mulPose(Axis.XP.rotationDegrees(25));
        g.pose().translate((1 - o) * .2f, (1 - o) * .1f, (1 - o) * .25f);
        g.pose().mulPose(Axis.YP.rotationDegrees(-(1 - o) * 90 - 90));
        g.pose().mulPose(Axis.XP.rotationDegrees(180));
        model.setupAnim(0, Mth.clamp(Mth.frac(f + .25f) * 1.6f - .3f, 0, 1), Mth.clamp(Mth.frac(f + .75f) * 1.6f - .3f, 0, 1), o);
        model.renderToBuffer(g.pose(), g.bufferSource().getBuffer(model.renderType(BOOK)), 0xF000F0, OverlayTexture.NO_OVERLAY);
        g.flush();
        g.pose().popPose();
        Lighting.setupFor3DItems();
    }
}
