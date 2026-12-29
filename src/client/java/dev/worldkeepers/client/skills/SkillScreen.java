package dev.worldkeepers.client.skills;

import dev.worldkeepers.client.Paper;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.skills.Tree;
import dev.worldkeepers.skills.Tree.Node;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

import java.util.*;

/** Left the character, right the class as a construction plan, below what is ready at hand. */
final class SkillScreen extends Screen {
    private static final Map<String, String> SOURCES = Map.of("level", "Levels", "dungeon", "Dungeons", "final", "Final bosses", "class", "Class trials");
    private static final Map<String, String> HOW = Map.of("level", "1 point per level. Get XP from quests, fights, new places and crafting something new.",
            "dungeon", "1 point for the first boss of each kind of dungeon.",
            "final", "1 point for the first win against each final boss.",
            "class", "1 point for the class trial of each world. The last one gives " + (1 + Tree.ALL_TRIALS) + ".");
    private static final int LEFT = 124, TOP = 16, FOOT = 34, BIG = 20, CAN = 0xFF4F7A3A;
    private final Map<String, int[]> spots = new LinkedHashMap<>();
    /** The plan keeps its proportions on large screens: height of a branch, upper and right end. */
    private int row, top, edge;
    private Tree.Clazz drawn;
    private Node hovered, dragged;
    private boolean moved, sure;
    /** Where the lines of the points stand: the first one and the way to the next. */
    private int lines, step, arms;
    private Button reset;

    SkillScreen() {
        super(Component.literal("Skill tree"));
    }

    private static CompoundTag me() {
        return Keeper.local;
    }

    @Override
    protected void init() {
        drawn = null;
        if (!SkillClient.practises()) return;
        addRenderableWidget(Paper.button("Change class", 8, height - FOOT - 36, LEFT - 16, 15, () -> minecraft.setScreen(new ClassScreen())));
        reset = addRenderableWidget(Paper.button("Hand points back", 8, height - FOOT - 19, LEFT - 16, 15, () -> {
            if (sure) SkillClient.send("reset", "", 0);
            sure = !sure;
            reset.setMessage(Component.literal(sure ? "Sure? Click again" : "Hand points back"));
        }));
    }

    /** Where every node of the plan lies, centre points. */
    private void place(Tree.Clazz c) {
        if (c == drawn) return;
        drawn = c;
        spots.clear();
        if (c == null) return;
        row = Math.min((height - TOP - FOOT) / 3, 84);
        top = TOP + (height - TOP - FOOT - row * 3) / 2;
        int rows = row * 3, bw = Math.min(width - LEFT - 94, 440), x0 = LEFT + 16 + (width - LEFT - 94 - bw) / 2, bx = x0 + 34;
        edge = bx + bw + 44;
        for (Node n : c.all()) {
            if (n.kind() == Tree.Kind.TRUNK) {
                spots.put(n.id(), new int[]{x0, top + 18 + n.step() * (rows - 32) / 3});
                continue;
            }
            int b = 0;
            while (!c.branches().get(b).id().equals(n.branch())) b++;
            int y = top + b * row + row / 2 + 7;
            double x;
            int dy = 0;
            if (n.kind() == Tree.Kind.TECH) x = new double[]{0, .28, .58, 1}[n.step()];
            else {
                int s = n.step();
                x = s < 2 ? .14 : s < 5 ? .43 : s < 8 ? .73 : .85;
                dy = s < 2 ? s * 18 - 9 : s < 5 ? (s - 3) * 14 : s < 8 ? (s - 6) * 14 : (s - 8) * 18 - 9;
            }
            spots.put(n.id(), new int[]{bx + 10 + (int) (x * (bw - 20)), y + dy});
        }
    }

    private Node nodeAt(double mx, double my) {
        if (drawn == null) return null;
        for (Node n : drawn.all()) {
            int[] s = spots.get(n.id());
            int r = n.kind() == Tree.Kind.SMALL ? 7 : 11;
            if (Math.abs(mx - s[0]) <= r && Math.abs(my - s[1]) <= r) return n;
        }
        return null;
    }

    private int slotX(int i) {
        return width - 8 - (4 - i) * 25;
    }

    private int slotAt(double mx, double my) {
        for (int i = 0; i < 4; i++) if (mx >= slotX(i) && mx < slotX(i) + 21 && my >= height - 25 && my < height - 4) return i;
        return -1;
    }

    private Tree.Ability abilityAt(double mx, double my) {
        int i = (int) ((mx - 8) / 18);
        return mx < 8 || my < height - 23 || my > height - 5 || i >= Tree.ABILITIES.size() ? null : List.copyOf(Tree.ABILITIES.values()).get(i);
    }

    private static boolean knows(Tree.Ability a) {
        return me().getCompound("flags").getBoolean("ability_" + a.id());
    }

    private void play(SoundEvent sound, float pitch) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch));
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (SkillClient.PLAN.matches(key, scan)) {
            onClose();
            return true;
        }
        for (int i = 0; i < 4; i++) if (SkillClient.SLOTS[i].matches(key, scan) && hovered != null && hovered.active() && Tree.owns(me(), hovered.id())) {
            SkillClient.send("bar", hovered.id(), i);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        Node n = nodeAt(mx, my);
        int slot = slotAt(mx, my);
        Tree.Ability a = abilityAt(mx, my);
        if (slot >= 0) {
            Node in = drawn == null ? null : drawn.nodes().get(me().getCompound("bar").getString("" + slot));
            if (button == 1) SkillClient.send("bar", "", slot);
            else dragged = in;
            moved = true;
        } else if (a != null) {
            if (knows(a)) SkillClient.send("pick", a.id(), 0);
            play(knows(a) ? SoundEvents.BOOK_PAGE_TURN : SoundEvents.VILLAGER_NO, 1.3f);
        } else if (n != null) {
            if (button == 1) SkillClient.send("undo", n.id(), 0);
            else if (Tree.why(me(), n.id()) == null) SkillClient.send("buy", n.id(), 0);
            else if (Tree.owns(me(), n.id()) && n.active()) {
                dragged = n;
                moved = false;
            } else play(SoundEvents.VILLAGER_NO, 1.4f);
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragged != null) moved = true;
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (dragged != null) {
            int slot = slotAt(mx, my);
            CompoundTag bar = me().getCompound("bar");
            // A plain click takes the first free place, or the last one.
            if (!moved) for (slot = 0; slot < 3 && !bar.getString("" + slot).isEmpty() && !bar.getString("" + slot).equals(dragged.id()); ) slot++;
            if (slot >= 0) {
                SkillClient.send("bar", dragged.id(), slot);
                play(SoundEvents.UI_STONECUTTER_TAKE_RESULT, 1.2f);
            }
            dragged = null;
        }
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        renderTransparentBackground(g);
        Tree.Clazz c = Tree.of(me());
        place(c);
        hovered = nodeAt(mx, my);
        g.fill(0, 0, width, height, Paper.PAPER);
        for (int x = LEFT; x < width; x += 12) g.vLine(x, 0, height - FOOT, (x - LEFT) % 60 == 0 ? 0x302F5D8C : 0x162F5D8C);
        for (int y = 0; y < height - FOOT; y += 12) g.hLine(LEFT, width, y, y % 60 == 0 ? 0x302F5D8C : 0x162F5D8C);
        g.renderOutline(2, 2, width - 4, height - 4, Paper.BLUE);
        g.vLine(LEFT, 2, height - FOOT, Paper.BLUE);
        g.hLine(2, width - 3, height - FOOT, Paper.BLUE);
        sheet(g, c);
        if (c == null) Paper.text(g, "No class yet. Hit a target in Marta's yard to choose one.", LEFT + 30, height / 2 - 20, width - LEFT - 60, Paper.INK);
        else plan(g, c);
        foot(g, c, mx, my);
    }

    private void sheet(GuiGraphics g, Tree.Clazz c) {
        CompoundTag k = me();
        // In a low window the lines move together, or the seven small places lie under the buttons.
        int gap = height < 252 ? 10 : 13;
        step = height < 252 ? 9 : 10;
        int y = 8, level = Tree.points(k, "level");
        g.drawString(font, minecraft.player.getName().getString(), 8, y, Paper.INK, false);
        g.drawString(font, "Level " + level + (c == null ? "" : ", " + c.name()), 8, y += 11, c == null ? Paper.INK : c.color(), false);
        y += 11;
        g.fill(8, y, LEFT - 8, y + 4, 0xFFD5CDBB);
        float part = level >= Tree.MAX_LEVEL ? 1 : (float) k.getDouble("xp") / Tree.xpFor(level);
        g.fill(8, y, 8 + (int) ((LEFT - 16) * Math.min(1, part)), y + 4, Paper.GOLD);
        int free = Tree.free(k);
        g.drawString(font, free + (free == 1 ? " point" : " points") + " to spend", 8, y += 8, free > 0 ? Paper.RED : Paper.FAINT, false);
        y += 3;
        lines = y + step;
        for (var s : Tree.SOURCES.entrySet()) count(g, y += step, SOURCES.get(s.getKey()), Tree.points(k, s.getKey()) + "/" + s.getValue());
        count(g, y += step, "Still to get", "" + Tree.left(k));
        y += gap;
        if (c != null) {
            int mastery = (Tree.owns(k, "mastery1") ? 10 : 0) + (Tree.owns(k, "mastery2") ? 10 : 0) + (Tree.owns(k, "mastery3") ? 10 : 0);
            if (height >= 252) {
                g.drawString(font, "Weapon damage", 8, y, Paper.FAINT, false);
                y += step;
            }
            arms = y;
            row(g, y, String.join(", ", c.weapons().stream().map(SkillScreen::called).toList()), 100 + mastery);
            row(g, y += step, called(c.heavy()), Tree.owns(k, "mastery3") ? 100 + mastery : 70);
            row(g, y += step, "Other weapons", 70);
            y += gap;
        }
        // Amulet, two rings, belt; below them three charms.
        List<String> worn = dev.worldkeepers.combat.Accessories.ids(minecraft.player);
        for (int i = 0; i < 7; i++) {
            int bx = 8 + (i < 4 ? i : i - 4) * 22, by = y + (i < 4 ? 0 : 21);
            g.renderOutline(bx, by, 19, 19, Paper.BLUE);
            ResourceLocation id = i < worn.size() && !worn.get(i).isEmpty() ? ResourceLocation.tryParse(worn.get(i)) : null;
            if (id != null) g.renderItem(new ItemStack(BuiltInRegistries.ITEM.get(id)), bx + 2, by + 2);
        }
    }

    /** "greatsword" is what the code calls it. */
    static String called(String type) {
        return type.equals("throwing") ? "Throwing Knives" : Character.toUpperCase(type.charAt(0)) + type.substring(1);
    }

    private void count(GuiGraphics g, int y, String name, String n) {
        g.drawString(font, name, 8, y, Paper.INK, false);
        g.drawString(font, n, LEFT - 8 - font.width(n), y, Paper.FAINT, false);
    }

    private void row(GuiGraphics g, int y, String name, int percent) {
        String n = percent + "%";
        Paper.line(g, name, 8, y, LEFT - 20 - font.width(n), Paper.INK);
        g.drawString(font, n, LEFT - 8 - font.width(n), y, percent >= 100 ? 0xFF4F7A3A : Paper.RED, false);
    }

    private void plan(GuiGraphics g, Tree.Clazz c) {
        if (Tree.trained(me())) Paper.title(g, "The " + c.name() + ". " + c.line(), (LEFT + width) / 2, 6);
        else Paper.fitted(g, Tree.owns(me(), "basic") ? Tree.canBuy(me()) ? "2. Click a green square on the right: your first technique" : SkillClient.practises() ? "Not enough points. Click Hand points back on the left, then start again" : "Not enough points. Right-click Marta, then hand your points back" : "1. Click the green square on the left: Basic Training", LEFT + 10, 6, 8, width - LEFT - 20, Paper.RED);
        List<Node> trunk = c.all().stream().filter(n -> n.kind() == Tree.Kind.TRUNK).toList();
        for (int i = 1; i < 4; i++) link(g, trunk.get(i - 1), trunk.get(i));
        for (int b = 0; b < 3; b++) {
            Tree.Branch br = c.branches().get(b);
            int[] first = spots.get(br.techs().getFirst().id()), root = spots.get("basic");
            boolean on = Tree.owns(me(), br.techs().getFirst().id());
            int bend = root[0] + 17;
            wire(g, root[0], root[1], bend, root[1], on);
            wire(g, bend, root[1], bend, first[1], on);
            wire(g, bend, first[1], first[0], first[1], on);
            for (int i = 1; i < 4; i++) link(g, br.techs().get(i - 1), br.techs().get(i));
            for (Node s : br.small()) {
                int[] at = spots.get(s.id()), line = spots.get(br.techs().getFirst().id());
                if (at[1] != line[1]) wire(g, at[0], at[1], at[0], line[1], Tree.owns(me(), s.id()));
            }
            g.drawString(font, br.name(), first[0] - 10, first[1] - 26, c.color(), false);
            g.drawString(font, br.habit() + ".", first[0] - 4 + font.width(br.name()), first[1] - 26, Paper.FAINT, false);
        }
        for (Node n : c.all()) node(g, c, n);
        for (int i = 0; i < 3; i++) {
            Tree.Mix mix = c.mixes().get(i);
            int[] at = mix(c, mix);
            diamond(g, at[0], at[1], 5, Tree.mixed(me(), mix) ? Paper.GOLD : Paper.PAPER, Paper.BLUE);
        }
    }

    /** Bonuses of two branches stand at the edge, between the two. */
    private int[] mix(Tree.Clazz c, Tree.Mix m) {
        int a = 0, b = 0;
        for (int i = 0; i < 3; i++) {
            if (c.branches().get(i).id().equals(m.a())) a = i;
            if (c.branches().get(i).id().equals(m.b())) b = i;
        }
        return new int[]{edge - (Math.abs(a - b) == 2 ? 12 : 24), top + (a + b + 1) * row / 2 + 7};
    }

    private void link(GuiGraphics g, Node a, Node b) {
        int[] p = spots.get(a.id()), q = spots.get(b.id());
        wire(g, p[0], p[1], q[0], q[1], Tree.owns(me(), b.id()));
    }

    private static void wire(GuiGraphics g, int x0, int y0, int x1, int y1, boolean on) {
        int color = on ? Paper.BLUE : 0x602F5D8C;
        if (y0 == y1) g.fill(Math.min(x0, x1), y0 - (on ? 1 : 0), Math.max(x0, x1) + 1, y0 + 1, color);
        else g.fill(x0 - (on ? 1 : 0), Math.min(y0, y1), x0 + 1, Math.max(y0, y1), color);
    }

    private static void diamond(GuiGraphics g, int x, int y, int r, int fill, int edge) {
        for (int i = -r; i <= r; i++) {
            int w = r - Math.abs(i);
            g.fill(x - w, y + i, x + w + 1, y + i + 1, edge);
            if (w > 0) g.fill(x - w + 1, y + i, x + w, y + i + 1, fill);
        }
    }

    private void node(GuiGraphics g, Tree.Clazz c, Node n) {
        int[] s = spots.get(n.id());
        boolean own = Tree.owns(me(), n.id()), can = !own && Tree.why(me(), n.id()) == null, over = n == hovered;
        if (n.kind() == Tree.Kind.SMALL) {
            diamond(g, s[0], s[1], over ? 6 : 5, own ? c.color() : can ? 0xFFFFFFFF : 0xFFE0D9C9, can ? CAN : own ? Paper.INK : Paper.FAINT);
            return;
        }
        int r = BIG / 2, x = s[0] - r, y = s[1] - r;
        g.fill(x, y, x + BIG, y + BIG, own ? 0xFFFFFBF0 : can ? 0xFFFFFFFF : 0xFFDDD6C6);
        g.renderItem(SkillClient.icon(n.icon()), x + 2, y + 2);
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        if (!own) g.fill(x, y, x + BIG, y + BIG, can ? 0x30EFE9DC : 0xA8E4DCCB);
        g.renderOutline(x, y, BIG, BIG, can ? CAN : own ? c.color() : over ? Paper.INK : Paper.FAINT);
        if (own) g.renderOutline(x - 1, y - 1, BIG + 2, BIG + 2, c.color());
        if (!own) {
            String cost = "" + n.cost();
            g.fill(x + BIG - font.width(cost) - 1, y + BIG - 8, x + BIG + 1, y + BIG + 1, can ? CAN : Paper.FAINT);
            g.drawString(font, cost, x + BIG - font.width(cost), y + BIG - 7, 0xFFFFFFFF, false);
        }
        g.pose().popPose();
    }

    private void foot(GuiGraphics g, Tree.Clazz c, int mx, int my) {
        int y = height - 23, i = 0;
        for (Tree.Ability a : Tree.ABILITIES.values()) {
            int x = 8 + i++ * 18;
            boolean on = a.id().equals(me().getString("ability"));
            g.fill(x, y, x + 17, y + 17, on ? 0xFFFFFFFF : 0xFFE6DFCF);
            g.renderItem(SkillClient.icon(a.icon()), x, y);
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            if (!knows(a)) g.fill(x, y, x + 17, y + 17, 0xD0E0D9C9);
            g.renderOutline(x, y, 17, 17, on ? Paper.GOLD : knows(a) ? Paper.BLUE : Paper.FAINT);
            g.pose().popPose();
        }
        g.drawString(font, SkillClient.keyName(SkillClient.ABILITY) + ": from class trials", 8, y - 9, Paper.FAINT, false);
        for (int s = 0; s < 4; s++) {
            Node n = c == null ? null : c.nodes().get(me().getCompound("bar").getString("" + s));
            SkillClient.slot(g, slotX(s), height - 25, n == null ? null : n.id(), n == null ? null : n.icon(), SkillClient.keyName(SkillClient.SLOTS[s]), dragged != null && slotAt(mx, my) == s);
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        Tree.Clazz c = Tree.of(me());
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        if (dragged != null && moved) g.renderItem(SkillClient.icon(dragged.icon()), mx - 8, my - 8);
        else if (hovered != null) {
            String why = Tree.why(me(), hovered.id());
            boolean own = Tree.owns(me(), hovered.id());
            note(g, mx, my, hovered.name(), hovered.text(), own ? (hovered.active() ? "Drag it to a key." : "Works by itself.") : why == null ? "Click to learn. Costs " + hovered.cost() + "." : why, own ? Paper.BLUE : why == null ? 0xFF4F7A3A : Paper.RED);
        } else if (abilityAt(mx, my) != null) {
            Tree.Ability a = abilityAt(mx, my);
            note(g, mx, my, a.name(), a.text(), knows(a) ? "Click to choose." : "The class trial of " + Content.str(Design.world(a.world()), "name", "another world") + " teaches this.", knows(a) ? 0xFF4F7A3A : Paper.RED);
        } else if (mx < LEFT && my >= lines && my < lines + step * (SOURCES.size() + 1)) {
            int i = (my - lines) / step;
            String id = i < Tree.SOURCES.size() ? List.copyOf(Tree.SOURCES.keySet()).get(i) : "";
            int left = id.isEmpty() ? Tree.left(me()) : Tree.SOURCES.get(id) - Tree.points(me(), id);
            note(g, mx, my, id.isEmpty() ? "Skill points" : SOURCES.get(id), id.isEmpty() ? "You start with " + Tree.START + " points. Get more from levels, dungeons, final bosses and class trials." : HOW.get(id),
                    left == 0 ? "You have them all." : left == 1 ? "1 point left to get." : left + " points left to get.", left == 0 ? 0xFF4F7A3A : Paper.BLUE);
        } else if (c != null && mx < LEFT && my >= arms && my < arms + step * 3) {
            boolean all = Tree.owns(me(), "mastery3");
            note(g, mx, my, "Weapon damage", "How much damage you do with each weapon. Every Weapon Mastery adds 10% for the weapons of your class.",
                    all ? "You have every Weapon Mastery." : "Weapon Mastery III adds the " + called(c.heavy()) + " to your class.", all ? 0xFF4F7A3A : Paper.BLUE);
        } else if (c != null) for (Tree.Mix m : c.mixes()) {
            int[] at = mix(c, m);
            if (Math.abs(mx - at[0]) < 7 && Math.abs(my - at[1]) < 7) note(g, mx, my, c.branch(m.a()).name() + " + " + c.branch(m.b()).name(), m.text(), Tree.mixed(me(), m) ? "At work." : "Needs the second technique of both.", Tree.mixed(me(), m) ? 0xFF4F7A3A : Paper.RED);
        }
        g.pose().popPose();
    }

    private void note(GuiGraphics g, int mx, int my, String title, String text, String last, int color) {
        int w = 156, lines = font.split(Component.literal(text), w - 14).size() + font.split(Component.literal(last), w - 14).size(), h = 22 + lines * 10;
        int x = mx + 12 + w > width ? mx - w - 8 : mx + 12, y = Math.clamp(my - 8, 2, Math.max(2, height - h - 2));
        Paper.panel(g, x, y, w, h);
        g.drawString(font, title, x + 7, y + 6, Paper.INK, false);
        int dy = y + 17;
        dy += Paper.text(g, text, x + 7, dy, w - 14, 0xFF55524C);
        Paper.text(g, last, x + 7, dy, w - 14, color);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
