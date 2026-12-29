package dev.worldkeepers.client.ui;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.Armour;
import dev.worldkeepers.combat.Sets;
import dev.worldkeepers.core.Balance;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.ride.Mount;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.Arrays;

/** Health and armor above the hotbar, in place of the game's hearts and armor icons. The owner's picture is build/hud/bars.png, drawn by build/hud/draw.py: every pixel here is one of its pixels, except the flash of a hit, which is Minecraft's. */
public final class Bars {
    /** Main color, light upper edge, dark lower edge. */
    enum Ink {
        RED(0xFFC8402F, 0xFFE4705A, 0xFF96291D),
        POISON(0xFF6F9A3A, 0xFFA3C566, 0xFF4B6D24),
        WITHER(0xFF56494A, 0xFF85767A, 0xFF3B3032),
        FROZEN(0xFF6FB6D6, 0xFFBCE4F2, 0xFF44819F),
        STEEL(0xFF7F9BB5, 0xFFB4C9DA, 0xFF52708C),
        SADDLE(0xFF8B5A2B, 0xFFBF8A52, 0xFF5C3918);

        final int main, light, dark, stripe;

        Ink(int main, int light, int dark) {
            this.main = main;
            this.light = light;
            this.dark = dark;
            stripe = 0xFF000000 | (main >> 16 & 255) * 9 / 10 << 16 | (main >> 8 & 255) * 9 / 10 << 8 | (main & 255) * 9 / 10;
        }
    }

    private static final int INK = 0xFF2B2A28, PAPER = 0xFFEFE9DC, SHADE = 0xFFD6CDB9, WHITE = 0xFFFBF7EC, GOLD = 0xFFE0A92E, GOLD_LIGHT = 0xFFF6D470, GOLD_DARK = 0xFF9A7223;
    /** Of the picture of one bar. The bar begins at LEFT, its symbol reaches out to the left of it. */
    private static final int LEFT = 5, LONG = 78, WIDE = LEFT + LONG, HIGH = 10, ROOM = LONG - 2;
    private static final String[] HEART = {".kkk...kkk.", "kllrk.krrrk", "klrrrkrrrrk", "klrrrrrrrdk", "krrrrrrrrdk", ".krrrrrrdk.", "..krrrrdk..", "...krrdk...", "....kdk....", ".....k....."},
            SHIELD = {"kkkkkkkkk", "klllkrrdk", "klrrkrrdk", "klrrkrrdk", "kkkkkkkkk", "krrrkddrk", "krrrkdrdk", ".krrkdrk.", "..krkdk..", "...kkk..."},
            HORSE = {".....k..k..", "....klkklk.", "...klrrrrdk", "..klkrrrrdk", ".klrrrrrrdk", "klrrrrrrrdk", "krrrrkrrrdk", "krrkk.krrdk", ".kk...krrdk", "......kkkkk"};
    private static final String[] DIGITS = {"####.##.##.####", ".#.##..#..#.###", "###..#####..###", "###..#.##..####", "#.##.####..#..#", "####..###..####", "####..####.####", "###..#..#.#..#.", "####.#####.####", "####.####..####"};
    private static final String PLUS = "....#.###.#....";

    private Bars() {}

    // ---- what the game asks for. x, y: where its own hearts would begin

    /** lost, blink: what the game would flash its hearts with. */
    public static void player(GuiGraphics g, Player p, int x, int y, double lost, boolean blink) {
        double[] armor = armor(p);
        if (armor[0] > 0) armor(g, x + 3, y - 11, armor[0], armor[1], armor[2]);
        Ink ink = p.hasEffect(MobEffects.POISON) ? Ink.POISON : p.hasEffect(MobEffects.WITHER) ? Ink.WITHER : p.isFullyFrozen() ? Ink.FROZEN : Ink.RED;
        health(g, x + 3, y - 1, ink, p.getHealth(), Math.max(p.getMaxHealth(), p.getHealth()), p.getAbsorptionAmount(), blink || UiOptions.now.calm ? lost : 0, blink && !UiOptions.now.calm);
    }

    /** A living animal under the player. Our own mounts never lose health, and what else of ours carries somebody is a lift or a mob that has caught them. */
    public static boolean animal(LivingEntity e) {
        return e != null && e.showVehicleHealth() && !(e instanceof Mount) && !(e instanceof WkMob);
    }

    /** The animal one rides, above the hunger bar. right: where that one ends. */
    public static void animal(GuiGraphics g, LivingEntity e, int right, int y) {
        animal(g, right - LONG, y - 11, e.getHealth(), Math.max(e.getMaxHealth(), e.getHealth()));
    }

    /** {what the worn armor is worth here, what it would be worth at home, the best set of this world}, in the points the damage is counted with. */
    static double[] armor(Player p) {
        double[] worth = Armour.worth(p);
        return new double[]{worth[0], worth[1], best(Worldkeepers.ns(p.level()))};
    }

    /** A full bar: the set of this world at its last level. A world without a set takes the best set this player has begun. */
    private static double best(String ns) {
        JsonObject worlds = Design.section("worlds");
        if (worlds.has(ns)) return Balance.grown(Balance.armor(Balance.step(ns)), Sets.MOST, true);
        int step = 0;
        for (String w : worlds.keySet()) if (Sets.level(Keeper.local, w, "armor") > 0) step = Math.max(step, Balance.step(w));
        return Balance.grown(Balance.armor(step), Sets.MOST, false);
    }

    // ---- the pictures. x, y: the upper left corner of the bar itself

    static void health(GuiGraphics g, int x, int y, Ink ink, double hp, double max, double gold, double lost, boolean flash) {
        double all = max + gold;
        int[] px = new int[WIDE * HIGH];
        int rim = flash ? 0xFFFFFFFF : INK, n = bar(px, 0, ink, hp / all, 0, 0, rim), part = part(gold / all);
        for (int j = 0; j < HIGH - 2; j++) for (int i = n + 1; i < part((hp + lost) / all); i++) px[at(1 + i, 1 + j)] = pale(j == 0 ? ink.light : j == HIGH - 3 ? ink.dark : ink.main);
        if (gold > 0) for (int j = 0; j < HIGH - 2; j++) {
            for (int i = 0; i < part; i++) px[at(1 + ROOM - part + i, 1 + j)] = j == 0 ? GOLD_LIGHT : j == HIGH - 3 || (i + j) % 5 == 0 ? GOLD_DARK : GOLD;
            px[at(ROOM - part, 1 + j)] = rim;
        }
        String text = Mth.ceil(hp) + (gold > 0 ? "+" + Mth.ceil(gold) : "");
        label(px, end(hp / all, n, text), 2, text);
        art(px, 0, HEART, ink, rim);
        draw(g, x - LEFT, y, px);
    }

    static void animal(GuiGraphics g, int x, int y, double hp, double max) {
        int[] px = new int[WIDE * HIGH];
        String text = String.valueOf(Mth.ceil(hp));
        label(px, end(hp / max, bar(px, 1, Ink.SADDLE, hp / max, 0, 0, INK), text), 3, text);
        art(px, 0, HORSE, Ink.SADDLE, INK);
        draw(g, x - LEFT, y - 1, px);
    }

    /** Where the number ends: in the colored part, or at the far end when that is too short. */
    private static int end(double share, int n, String text) {
        return share > .35 && n - 1 - text.length() * 4 > 5 ? n - 1 : LONG - 3;
    }

    static void armor(GuiGraphics g, int x, int y, double here, double home, double full) {
        int[] px = new int[WIDE * HIGH];
        int n = bar(px, 1, Ink.STEEL, here / full, (home - here) / full, Ink.RED.main, INK);
        for (int q = 1; q < 4; q++) for (int j = 2; j < HIGH - 1; j++) px[at(q * LONG / 4, j)] = INK;
        label(px, Math.max(16, n - 1), 3, String.valueOf(Math.round(here)));
        art(px, 1, SHIELD, Ink.STEEL, INK);
        draw(g, x - LEFT, y - 1, px);
    }

    private static int at(int x, int y) {
        return y * WIDE + LEFT + x;
    }

    private static int part(double share) {
        return (int) Math.rint(ROOM * Mth.clamp(share, 0, 1));
    }

    /** From line top to the lower edge. Returns how many pixels are full. */
    private static int bar(int[] px, int top, Ink ink, double share, double gone, int stripes, int rim) {
        int n = part(share), end = part(share + Math.max(0, gone)), last = HIGH - top - 3;
        for (int j = -1; j <= last + 1; j++) for (int i = -1; i <= ROOM; i++) {
            boolean edge = i < 0 || j < 0 || i == ROOM || j > last || i == n && n > 0;
            px[at(i + 1, top + 1 + j)] = edge ? rim
                    : i < n ? j == 0 ? ink.light : j == last ? ink.dark : (i + j) % 5 == 0 ? ink.stripe : ink.main
                    : i < end ? (i + j) % 3 == 0 ? stripes : PAPER
                    : j == 0 ? SHADE : PAPER;
        }
        return n;
    }

    /** Dark on paper, white with a shadow on color, and white with a rim where it lies on both. */
    private static void label(int[] px, int right, int y, String text) {
        int x = right - text.length() * 4 + 1, light = 0, n = 0;
        int[] dots = new int[text.length() * 15];
        for (int c = 0; c < text.length(); c++) {
            String digit = text.charAt(c) == '+' ? PLUS : DIGITS[text.charAt(c) - '0'];
            for (int i = 0; i < 15; i++) if (digit.charAt(i) == '#') {
                dots[n] = at(x + c * 4 + i % 3, y + i / 3);
                if (light(px[dots[n++]])) light++;
            }
        }
        dots = Arrays.copyOf(dots, n);
        boolean paper = light == n, both = light > 0 && !paper;
        if (!paper) for (int d : dots) {
            if (both) for (int j = -1; j < 2; j++) for (int i = -1; i < 2; i++) px[d + j * WIDE + i] = INK;
            else if (!light(px[d + WIDE + 1])) px[d + WIDE + 1] = INK;
        }
        for (int d : dots) px[d] = paper ? INK : WHITE;
    }

    private static boolean light(int c) {
        return (c >> 16 & 255) + (c >> 8 & 255) + (c & 255) > 550;
    }

    /** As much lighter as Minecraft's flashing hearts are. */
    private static int pale(int c) {
        int p = 0xFF000000;
        for (int b = 0; b < 24; b += 8) p |= (c >> b & 255) + (255 - (c >> b & 255)) * 3 / 5 << b;
        return p;
    }

    private static void art(int[] px, int x, String[] rows, Ink ink, int rim) {
        for (int j = 0; j < rows.length; j++) for (int i = 0; i < rows[j].length(); i++) {
            char c = rows[j].charAt(i);
            if (c != '.') px[j * WIDE + x + i] = c == 'k' ? rim : c == 'l' ? ink.light : c == 'r' ? ink.main : ink.dark;
        }
    }

    private static void draw(GuiGraphics g, int x, int y, int[] px) {
        g.drawManaged(() -> {
            for (int j = 0; j < HIGH; j++) for (int i = 0, from = 0; i < WIDE; i++) {
                int c = px[j * WIDE + i];
                if (i + 1 < WIDE && px[j * WIDE + i + 1] == c) continue;
                if (c != 0) g.fill(x + from, y + j, x + i + 1, y + j + 1, c);
                from = i + 1;
            }
        });
    }
}
