package dev.worldkeepers.client.combat;

import dev.worldkeepers.client.Paper;
import dev.worldkeepers.combat.ForgeMenu;
import dev.worldkeepers.combat.Sets;
import dev.worldkeepers.gear.ToolSteps;
import dev.worldkeepers.mixin.enchanting.SlotAccessor;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** The forge, a picture on a page of the sketchbook: three slots in a row, the middle one on the anvil in front of the hearth. The fire wakes when two things fit, and the hammer comes down when one takes the result. */
final class ForgeScreen extends AbstractContainerScreen<ForgeMenu> {
    /** How much taller than the window of an anvil. The scene lies between x 7 and 169. */
    private static final int MORE = 42, LEFT = 7, TOP = 17, WIDE = 162, HIGH = 70, MIDDLE = LEFT + WIDE / 2, ROW = TOP + 27, COALS = TOP + HIGH - 8;
    private static final int LIT = 0xFFE88A2C, GOLD = 0xFFFFC44A;
    /** The mouth of the hearth: half as wide as this, round at the top. */
    private static final int MOUTH = 36;

    /** Flat pictures, a letter for each pixel. The anvil is the same on both sides, so only its left half stands here. */
    private static final String[] ANVIL = {"KKKKKKKKKKKKKK", "KLLLLLLLLLLLLL", "KMMMMMMMMMMMMM", "KMMMMMMMMMMMMM", "KDDDDMMMMMMMMM", ".KKKKDDMMMMMMM", ".....KKDDMMMMM", ".......KDDMMMM", "........KDDMMM", "........KDDMMM", ".......KDDMMMM", "....KKKDMMMMMM", "...KLLLLLLLLLL", "...KMMMMMMMMMM", "...KKKKKKKKKKK"},
        HAMMER = {".KKKKK............", "KLLLMMK...........", "KLMMMDK...........", "KLMMMDK...........", "KLMMMDKKKKKKKKKKKK", "KLMMMDKBBBBBBBBBBK", "KLMMMDKWWWWWWWWWWK", "KLMMMDKKKKKKKKKKKK", "KLMMMDK...........", "KMMMDDK...........", ".KKKKK............"};

    private static final class Spark {
        float x, y, vx, vy;
        int age, most;
    }

    private final List<Spark> sparks = new ArrayList<>();
    private final RandomSource random = RandomSource.create();
    /** 0 cold to 1 white hot, and what it was a tick ago. */
    private float heat, heatO;
    private int ticks, struck = -99;

    ForgeScreen(ForgeMenu menu, Inventory bag, Component title) {
        super(menu, bag, title);
        imageHeight = 166 + MORE;
        inventoryLabelY = 73 + MORE;
        titleLabelY = 6;
        for (int i = ForgeMenu.BAG; i < menu.slots.size(); i++) ((SlotAccessor) menu.slots.get(i)).wk$y(menu.slots.get(i).y + MORE);
        menu.struck = out -> {
            struck = ticks;
            for (int i = 0; i < 34; i++) spark(MIDDLE, ROW + 8, 2.8f, 22);
        };
    }

    private boolean ready() {
        return menu.getSlot(2).hasItem();
    }

    @Override
    protected void containerTick() {
        ticks++;
        heatO = heat;
        heat = Mth.lerp(.12f, heat, ticks - struck < 12 ? 1.15f : ready() ? 1 : menu.wrong() ? 0 : menu.getSlot(0).hasItem() || menu.getSlot(1).hasItem() ? .45f : .22f);
        if (random.nextFloat() < heat * .3f) spark(LEFT + 10 + random.nextInt(WIDE - 20), COALS - 2, .5f, 39);
        sparks.removeIf(s -> ++s.age > s.most);
        for (Spark s : sparks) {
            s.x += s.vx;
            s.y += s.vy;
            s.vy += s.most > 38 ? -.004f : .16f;
            s.vx *= .97f;
        }
    }

    private void spark(float x, float y, float force, int most) {
        Spark s = new Spark();
        s.x = x;
        s.y = y;
        s.vx = (random.nextFloat() - .5f) * force * 1.6f;
        s.vy = -random.nextFloat() * force - .3f;
        s.most = most + random.nextInt(12);
        sparks.add(s);
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void render(GuiGraphics g, int mx, int my, float part) {
        super.render(g, mx, my, part);
        renderTooltip(g, mx, my);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        Paper.letters(g, "Forge", LEFT, 3, 10, Paper.BLUE);
        g.drawString(font, playerInventoryTitle, LEFT + 1, inventoryLabelY, Paper.FAINT, false);
    }

    @Override
    protected void renderBg(GuiGraphics g, float part, int mx, int my) {
        int x = leftPos, y = topPos;
        Paper.panel(g, x - 5, y - 7, imageWidth + 10, imageHeight + 10);
        g.flush();
        g.enableScissor(x + LEFT, y + TOP, x + LEFT + WIDE, y + TOP + HIGH);
        scene(g, x, y, Mth.lerp(part, heatO, heat), part);
        g.disableScissor();
        Paper.frame(g, x + LEFT - 2, y + TOP - 2, WIDE + 4, HIGH + 4);
        for (int i = ForgeMenu.BAG; i < menu.slots.size(); i++) {
            int sx = x + menu.slots.get(i).x, sy = y + menu.slots.get(i).y;
            g.fill(sx - 1, sy - 1, sx + 17, sy + 17, 0x702F5D8C);
            g.fill(sx, sy, sx + 16, sy + 16, 0xFFE3DBC9);
        }
        words(g, x, y);
    }

    private static TextureAtlasSprite block(String name) {
        return net.minecraft.client.Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(ResourceLocation.withDefaultNamespace("block/" + name));
    }

    private void tile(GuiGraphics g, String name, int x, int y, float light, float alpha) {
        g.blit(x, y, 0, 16, 16, block(name), light, light, light, alpha);
    }

    private void scene(GuiGraphics g, int x, int y, float hot, float part) {
        float time = ticks + part, warm = Mth.clamp(hot, 0, 1);
        for (int tx = 0; tx < WIDE; tx += 16) for (int ty = 0; ty < HIGH; ty += 16) tile(g, "stone_bricks", x + LEFT + tx, y + TOP + ty, .5f + .12f * warm, 1);
        g.flush();
        // Fire light on the wall, strongest beside the hearth.
        int light = (int) (warm * 95) << 24 | 0xFF7A1E;
        g.fillGradient(x + LEFT, y + TOP + 18, x + LEFT + WIDE, y + TOP + HIGH, 0x00FF7A1E, light);
        g.flush();
        for (int row = 2; row < HIGH; row++) {
            int up = MOUTH + 2 - row, half = up > 0 ? (int) Math.round(Math.sqrt(MOUTH * MOUTH - up * up)) : MOUTH, stone = row / 7 % 2 == 0 ? 0xFF57535A : 0xFF4A464D;
            int left = x + MIDDLE - half, right = x + MIDDLE + half, at = y + TOP + row;
            g.fill(left - 5, at, right + 5, at + 1, row % 7 == 0 ? 0xFF2A272C : stone);
            float deep = Mth.clamp((row - 8f) / (HIGH - 14), 0, 1) * (.35f + .65f * warm);
            g.fill(left, at, right, at + 1, 0xFF000000 | (int) (22 + 205 * deep) << 16 | (int) (14 + 82 * deep * deep) << 8 | (int) (14 + 8 * deep));
        }
        g.flush();
        g.enableScissor(x + MIDDLE - MOUTH, y + TOP, x + MIDDLE + MOUTH, y + TOP + HIGH);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        for (int i = 0; i < 5; i++) tile(g, i % 2 == 0 ? "fire_0" : "fire_1", x + MIDDLE - 40 + i * 16, y + COALS - Math.round(5 + 11 * warm), 1, .5f + .5f * warm);
        for (int i = 0; i < 5; i++) tile(g, "magma", x + MIDDLE - 40 + i * 16, y + COALS, .55f + .45f * warm, 1);
        g.flush();
        g.disableScissor();
        channel(g, x, y, menu.getSlot(0), 1, hot, time);
        channel(g, x, y, menu.getSlot(1), -1, hot, time);
        if (ready()) Paper.glow(g, x + MIDDLE, y + ROW + 8, 30, (int) (120 + 40 * Mth.sin(time * .2f)) << 24 | 0xFFB050);
        art(g, ANVIL, x + MIDDLE - 14, y + ROW + 19, true);
        float since = time - struck;
        art(g, HAMMER, x + MIDDLE - 3, y + TOP + 5 + (since < 2 ? 7 : since < 4 ? 3 : ready() ? Math.round(Mth.sin(time * .16f)) : 0), false);
        frame(g, x, y, menu.getSlot(0), menu.getSlot(0).hasItem() ? LIT : Paper.BLUE);
        frame(g, x, y, menu.getSlot(1), menu.getSlot(1).hasItem() ? LIT : Paper.BLUE);
        frame(g, x, y, menu.getSlot(2), ready() ? GOLD : Paper.BLUE);
        if (menu.wrong()) cross(g, x + menu.getSlot(2).x + 3, y + menu.getSlot(2).y + 3);
        ghosts(g, x, y);
        g.pose().pushPose();
        g.pose().translate(0, 0, 420);
        for (Spark s : sparks) {
            float left = 1 - (s.age + part) / s.most;
            int px = Math.round(x + s.x), py = Math.round(y + s.y);
            g.fill(px, py, px + 1, py + 1, (int) (Mth.clamp(left * 1.6f, 0, 1) * 255) << 24 | (left > .7f ? 0xFFF3B0 : left > .35f ? 0xFFA030 : 0xD04010));
        }
        g.pose().popPose();
        g.flush();
    }

    /** Melted metal runs from a slot to the anvil. dir: 1 to the right, -1 to the left. */
    private void channel(GuiGraphics g, int x, int y, Slot from, int dir, float hot, float time) {
        int a = x + (dir > 0 ? from.x + 19 : MIDDLE + 11), b = x + (dir > 0 ? MIDDLE - 11 : from.x - 3), y0 = y + ROW + 6;
        g.fill(a, y0 - 1, b, y0 + 5, 0xFF141214);
        g.fill(a, y0, b, y0 + 4, 0xFF2C2628);
        float full = ready() ? Mth.clamp((hot - .45f) * 2.4f, 0, 1) : 0;
        int long_ = Math.round((b - a) * full);
        if (long_ <= 0) return;
        g.flush();
        g.enableScissor(dir > 0 ? a : b - long_, y0, dir > 0 ? a + long_ : b, y0 + 4);
        for (int px = a - 16; px < b + 16; px += 16) tile(g, "lava_still", px + Math.floorMod(Math.round(time * .4f * dir), 16), y0 - 6, 1, 1);
        g.disableScissor();
    }

    /** A card of paper, lit when something lies on it. */
    private void frame(GuiGraphics g, int x, int y, Slot s, int rim) {
        int sx = x + s.x, sy = y + s.y;
        g.fill(sx - 3, sy - 3, sx + 19, sy + 19, 0xFF1B1A1C);
        g.fill(sx - 2, sy - 2, sx + 18, sy + 18, rim);
        g.fill(sx - 1, sy - 1, sx + 17, sy + 17, 0xFF1B1A1C);
        g.fill(sx, sy, sx + 16, sy + 16, Paper.PAPER);
    }

    private static void cross(GuiGraphics g, int x, int y) {
        for (int shade = 1; shade >= 0; shade--) for (int i = 0; i < 10; i++) for (int at : new int[]{i, 9 - i}) g.fill(x + at - (at == 9 ? 1 : 0), y + i + shade, x + at + (at == 9 ? 1 : 2), y + i + 1 + shade, shade == 1 ? 0xFF4A120C : 0xFFE0392B);
    }

    /** What goes where, as long as it is empty: one after the other, like at the smithing table. */
    private void ghosts(GuiGraphics g, int x, int y) {
        String[] thing = {"slot_sword", "slot_pickaxe", "armor_slot_helmet", "slot_axe", "armor_slot_chestplate", "slot_shovel", "armor_slot_leggings", "slot_hoe", "armor_slot_boots"};
        for (int i = 0; i < 2; i++) {
            Slot s = menu.getSlot(i);
            if (!s.hasItem()) g.blit(x + s.x, y + s.y, 0, 16, 16, net.minecraft.client.Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(ResourceLocation.withDefaultNamespace("item/empty_" + (i == 0 ? thing[ticks / 30 % thing.length] : "slot_ingot"))), .55f, .6f, .7f, .9f);
        }
        g.flush();
    }

    private static void art(GuiGraphics g, String[] rows, int x, int y, boolean mirrored) {
        for (int py = 0; py < rows.length; py++) for (int px = 0, wide = rows[py].length(); px < (mirrored ? wide * 2 : wide); px++) {
            int color = switch (rows[py].charAt(px < wide ? px : wide * 2 - 1 - px)) {
                case 'K' -> 0xFF18161A;
                case 'L' -> 0xFFA9ABB2;
                case 'M' -> 0xFF6E7078;
                case 'D' -> 0xFF484A52;
                case 'B' -> 0xFF9A6A38;
                case 'W' -> 0xFF6B4522;
                default -> 0;
            };
            if (color != 0) g.fill(x + px, y + py, x + px + 1, y + py + 1, color);
        }
    }

    /** One line that says what comes out, one that says what is better, or what is missing. */
    private void words(GuiGraphics g, int x, int y) {
        ItemStack thing = menu.getSlot(0).getItem(), out = menu.getSlot(2).getItem();
        String first, then = "";
        int color = Paper.INK;
        if (!out.isEmpty()) {
            String ns = Sets.worldOf(out);
            first = out.getHoverName().getString();
            color = Paper.GREEN;
            if (!ns.isEmpty() && Sets.level(out) > Sets.level(thing)) then = Sets.gives(ns, Sets.trackOf(out), Sets.level(out));
            else if (!ns.isEmpty()) then = "Takes over all enchantments.";
            else then = ToolSteps.gives(menu.getSlot(1).getItem());
        } else if (menu.wrong()) {
            first = "These two don't fit together.";
            color = Paper.RED;
            then = next(thing);
        } else if (!thing.isEmpty()) {
            first = thing.getHoverName().getString();
            then = next(thing);
        } else first = "Put in a weapon, armor or tool, and its upgrade.";
        int ty = y + TOP + HIGH + 4;
        for (FormattedCharSequence l : font.split(Component.literal(first), WIDE).stream().limit(1).toList()) g.drawString(font, l, x + LEFT + 1, ty, color, false);
        List<FormattedCharSequence> more = font.split(Component.literal(then), WIDE);
        for (int i = 0; i < Math.min(1, more.size()); i++) g.drawString(font, more.get(i), x + LEFT + 1, ty + 11 + i * 9, Paper.FAINT, false);
    }

    private static String next(ItemStack thing) {
        String ns = Sets.worldOf(thing);
        if (!ns.isEmpty()) return Sets.level(thing) >= Sets.MOST ? "This is the highest level." : "Next: " + dev.worldkeepers.combat.Forge.itemName(Sets.needs(ns, Sets.trackOf(thing), Sets.level(thing) + 1));
        String tool = ToolSteps.next(thing);
        return tool.isEmpty() ? "" : "Next: " + tool;
    }
}
