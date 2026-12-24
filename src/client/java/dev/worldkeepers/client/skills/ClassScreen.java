package dev.worldkeepers.client.skills;

import dev.worldkeepers.client.Paper;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.skills.Tree;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.List;

/** Six sheets on a table. Take one. */
final class ClassScreen extends Screen {
    private static final int W = 410, H = 226, CARD = 60;
    private final List<Tree.Clazz> all = List.copyOf(Tree.CLASSES.values());
    private Tree.Clazz picked = Tree.of(Keeper.local);
    private Button take;
    private int x, y;

    ClassScreen() {
        super(Component.literal("Choose a class"));
    }

    @Override
    protected void init() {
        x = (width - W) / 2;
        y = (height - H) / 2;
        take = addRenderableWidget(Paper.button("", x + W - 142, y + H - 24, 134, 16, () -> {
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
        return x + 8 + i % 3 * 132;
    }

    private int cardY(int i) {
        return y + 19 + i / 3 * (CARD + 3);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (int i = 0; i < all.size(); i++) {
            if (mx < cardX(i) || mx >= cardX(i) + 128 || my < cardY(i) || my >= cardY(i) + CARD) continue;
            picked = all.get(i);
            label();
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.2f));
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        renderTransparentBackground(g);
        Paper.panel(g, x, y, W, H);
        Paper.title(g, "How do you want to fight?", width / 2, y + 7);
        for (int i = 0; i < all.size(); i++) {
            Tree.Clazz c = all.get(i);
            int cx = cardX(i), cy = cardY(i);
            boolean over = mx >= cx && mx < cx + 128 && my >= cy && my < cy + CARD, on = c == picked;
            g.fill(cx, cy, cx + 128, cy + CARD, on ? 0xFFFFFBF0 : over ? 0xFFF8F3E6 : 0xFFE6DFCF);
            g.renderOutline(cx, cy, 128, CARD, on ? c.color() : Paper.FAINT);
            g.fill(cx, cy, cx + 3, cy + CARD, c.color());
            g.renderItem(SkillClient.icon(c.icon()), cx + 7, cy + 5);
            g.drawString(font, c.name(), cx + 28, cy + 5, Paper.INK, false);
            g.drawString(font, String.join(", ", c.weapons()), cx + 28, cy + 15, Paper.FAINT, false);
            Paper.text(g, c.line(), cx + 8, cy + 26, 116, Paper.INK);
            int dx = cx + 8;
            for (Tree.Branch b : c.branches()) {
                g.pose().pushPose();
                g.pose().translate(dx, cy + 49, 0);
                g.pose().scale(.75f, .75f, 1);
                g.drawString(font, b.name(), 0, 0, c.color(), false);
                g.pose().popPose();
                dx += font.width(b.name()) * 3 / 4 + 7;
            }
        }
        int ty = y + 21 + 2 * (CARD + 3);
        g.hLine(x + 8, x + W - 9, ty - 3, Paper.BLUE);
        if (picked == null) Paper.text(g, "You can hold every weapon. Your class makes one kind of weapon yours, and gives you techniques for it. You can change it here whenever you like, and get all your points back.", x + 10, ty + 2, W - 20, Paper.INK);
        else {
            int dy = ty + 1;
            for (Tree.Branch b : picked.branches()) {
                g.drawString(font, b.name() + ".", x + 10, dy, picked.color(), false);
                dy += Paper.text(g, b.techs().getFirst().text().split("(?<=\\.) ")[0], x + 78, dy, W - 88, Paper.INK) + 2;
            }
            g.drawString(font, "Later: " + picked.heavy() + ". Changing is free.", x + 10, y + H - 19, Paper.FAINT, false);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
