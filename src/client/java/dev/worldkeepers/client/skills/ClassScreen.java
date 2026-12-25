package dev.worldkeepers.client.skills;

import com.mojang.math.Axis;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.skills.Tree;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Locale;

/** The six classes side by side, each with its first weapon. Below them what the chosen one can do. */
final class ClassScreen extends Screen {
    private static final int GAP = 4, PAD = 10, TOP = 22;
    private final List<Tree.Clazz> all = List.copyOf(Tree.CLASSES.values());
    private Tree.Clazz picked = Tree.of(Keeper.local);
    private Button take;
    /** The sheet, a card, the picture on it. lines: there is room for the short text on the cards. */
    private int x, y, w, h, wide, tall, size, text;
    private boolean lines;

    ClassScreen() {
        super(Component.literal("Choose a class"));
    }

    @Override
    protected void init() {
        w = Math.min(width - 8, 470);
        wide = (w - 2 * PAD - 5 * GAP) / 6;
        w = wide * 6 + 5 * GAP + 2 * PAD;
        lines = wide >= 60;
        size = Math.min(wide - 10, height < 260 ? 42 : 58);
        text = 0;
        if (lines) for (Tree.Clazz c : all) text = Math.max(text, Paper.height(c.line(), wide - 8));
        tall = size + 20 + (lines ? text + 3 : 0);
        int below = 0;
        for (Tree.Clazz c : all) below = Math.max(below, details(null, c, 0));
        h = Math.min(height - 4, TOP + tall + 6 + below + 27);
        x = (width - w) / 2;
        y = (height - h) / 2;
        take = addRenderableWidget(Paper.button("", x + w - PAD - 130, y + h - 24, 130, 16, () -> {
            SkillClient.send("class", picked.id(), 0);
            // The first time the weapon in the hand comes first, the plan can wait.
            minecraft.setScreen(Tree.of(Keeper.local) == null ? null : new SkillScreen());
        }));
        label();
    }

    private void label() {
        boolean same = picked != null && picked.id().equals(Keeper.local.getString("class"));
        take.active = picked != null && !same;
        take.setMessage(Component.literal(picked == null ? "Pick a class first" : same ? "That is you" : "Become " + ("AEIOU".indexOf(picked.name().charAt(0)) >= 0 ? "an " : "a ") + picked.name()));
    }

    private int cardX(int i) {
        return x + PAD + i * (wide + GAP);
    }

    private int cardAt(double mx, double my) {
        for (int i = 0; i < all.size(); i++) if (mx >= cardX(i) && mx < cardX(i) + wide && my >= y + TOP && my < y + TOP + tall) return i;
        return -1;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int i = cardAt(mx, my);
        if (i < 0) return super.mouseClicked(mx, my, button);
        pick(i);
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.2f));
        return true;
    }

    void pick(int i) {
        picked = all.get(i);
        label();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        renderTransparentBackground(g);
        Paper.panel(g, x, y, w, h);
        Paper.title(g, "How do you want to fight?", width / 2, y + 8);
        int over = cardAt(mx, my);
        for (int i = 0; i < all.size(); i++) card(g, all.get(i), cardX(i), y + TOP, i == over);
        Tree.Clazz c = picked == null && over >= 0 ? all.get(over) : picked;
        int ty = y + TOP + tall + 6, room = w - 2 * PAD - 136;
        if (c != null) details(g, c, ty);
        else Paper.text(g, "You can hold every weapon. Your class makes one kind of weapon yours, and gives you techniques for it. You can change it here whenever you like, and get all your points back.", x + PAD, ty, w - 2 * PAD, Paper.INK);
        String free = (c == null ? "" : "Later also: " + c.heavy().toLowerCase(Locale.ROOT) + ". ") + "Changing is free.";
        Paper.text(g, free, x + PAD, y + h - 15 - Paper.height(free, room) / 2, room, Paper.FAINT);
    }

    private void card(GuiGraphics g, Tree.Clazz c, int cx, int cy, boolean over) {
        boolean on = c == picked;
        g.fill(cx, cy, cx + wide, cy + tall, on ? 0xFFFFFBF0 : over ? 0xFFF8F3E6 : 0xFFE6DFCF);
        g.renderOutline(cx, cy, wide, tall, on || over ? c.color() : Paper.FAINT);
        g.fill(cx, cy, cx + wide, cy + 3, c.color());
        if (on) g.renderOutline(cx - 1, cy - 1, wide + 2, tall + 2, c.color());
        arms(g, c, cx + wide / 2f, cy + 5 + size / 2f);
        // All six names in the same size.
        float k = Math.min(1, (wide - 4f) / all.stream().mapToInt(o -> font.width(o.name())).max().orElse(1));
        g.pose().pushPose();
        g.pose().translate(cx + (wide - font.width(c.name()) * k) / 2, cy + size + 12 - 4 * k, 0);
        g.pose().scale(k, k, 1);
        g.drawString(font, c.name(), 0, 0, Paper.INK, false);
        g.pose().popPose();
        if (!lines) return;
        int ly = cy + size + 20;
        for (var row : font.split(Component.literal(c.line()), wide - 8)) {
            g.drawString(font, row, cx + (wide - font.width(row)) / 2, ly, Paper.FAINT, false);
            ly += 10;
        }
    }

    /** What the class holds, around this point: one weapon, two knives, or the hammer with the shield before it. */
    private void arms(GuiGraphics g, Tree.Clazz c, float cx, float cy) {
        ItemStack first = SkillClient.icon(c.icon());
        if (c.weapons().contains("shield")) {
            arm(g, first, cx - size * .08f, cy - size * .06f, size * .92f, 0, 0);
            arm(g, SkillClient.icon("firstmark:set_shield"), cx + size * .2f, cy + size * .2f, size * .56f, 0, 60);
        } else if (c.weapons().contains("daggers")) {
            arm(g, first, cx - size * .13f, cy, size * .82f, -90, 0);
            arm(g, first, cx + size * .13f, cy, size * .82f, 0, 60);
        } else arm(g, first, cx, cy, size, 0, 0);
    }

    private static void arm(GuiGraphics g, ItemStack s, float cx, float cy, float size, float turn, float front) {
        float k = size / 16;
        g.pose().pushPose();
        g.pose().translate(cx, cy, front);
        g.pose().mulPose(Axis.ZP.rotationDegrees(turn));
        g.pose().scale(k, k, k);
        // Items are drawn 150 before the page. That would grow with them.
        g.pose().translate(-8, -8, -150 + 150 / k);
        g.renderItem(s, 0, 0);
        g.pose().popPose();
    }

    /** Returns the height. Without g it only measures. */
    private int details(GuiGraphics g, Tree.Clazz c, int ty) {
        int top = ty, room = w - 2 * PAD, names = 0;
        if (!lines) {
            if (g != null) Paper.text(g, c.line(), x + PAD, ty, room, Paper.INK);
            ty += Paper.height(c.line(), room) + 2;
        }
        for (Tree.Branch b : c.branches()) names = Math.max(names, font.width(b.name()) + 8);
        for (Tree.Branch b : c.branches()) {
            Tree.Node first = b.techs().getFirst();
            String[] says = first.text().split("(?<=\\.) ");
            String what = first.name() + ": " + says[0] + (says[0].length() < 30 && says.length > 1 ? " " + says[1] : "");
            if (g != null) {
                g.drawString(font, b.name(), x + PAD, ty, c.color(), false);
                Paper.text(g, what, x + PAD + names, ty, room - names, Paper.INK);
            }
            ty += Paper.height(what, room - names) + 2;
        }
        return ty - 2 - top;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
