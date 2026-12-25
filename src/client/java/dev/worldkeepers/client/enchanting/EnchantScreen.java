package dev.worldkeepers.client.enchanting;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.worldkeepers.enchanting.EnchantMenu;
import dev.worldkeepers.enchanting.Enchants;
import dev.worldkeepers.mixin.enchanting.SlotAccessor;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.*;

/** The menu of the Enchanting Table, in the looks of the game: book and item, search, list with plus and minus, what it costs, one button. */
final class EnchantScreen extends AbstractContainerScreen<EnchantMenu> {
    private static final ResourceLocation SLOT = game("container/slot"), BUTTON = game("widget/button"), LIT = game("widget/button_highlighted"), OFF = game("widget/button_disabled"), OPTION = game("container/enchanting_table/enchantment_slot"), OPTION_OFF = game("container/enchanting_table/enchantment_slot_disabled"), KNOB = game("container/villager/scroller"), KNOB_OFF = game("container/villager/scroller_disabled");
    /** Everything lies on one grid: 8 to the edge, 4 between neighbours. Nine slots with their frame are 162 wide, that makes 178. */
    private static final int WINDOW = 178, EDGE = 8, GAP = 4, RIGHT = WINDOW - EDGE, FIELD = 36, LIST_X = EDGE + FIELD + GAP, LIST_W = RIGHT - LIST_X;
    private static final int SEARCH_Y = 20, SEARCH_H = 12, LIST_Y = SEARCH_Y + SEARCH_H + GAP, ROW = 19, ROW_W = 113, ROWS = 3, KNOB_H = 27, BOTTOM = LIST_Y + 2 + ROWS * ROW, BOOK_H = 22;
    private static final int DARK = 0xFF404040, INK = 0xFF3A3022, GROUND = 0xFF51493A, GREEN = 0xFF80FF20, RED = 0xFFFF7A70;

    private final Map<ResourceLocation, Integer> want = new LinkedHashMap<>();
    private final Magic magic = new Magic();
    List<Enchants.Entry> fits = List.of();
    private List<Enchants.Entry> shown = List.of();
    private ItemStack last = ItemStack.EMPTY;
    private EditBox search;
    private Button all;
    Button go;
    private Enchants.Bill bill = new Enchants.Bill(0, 0, false, false);
    /** Rows more than the smallest window has room for, they grow upwards. */
    private int more, scroll;
    private boolean drags, sent;
    private Enchants.Entry info;
    private Component tip;

    EnchantScreen(EnchantMenu menu, Inventory bag, Component title) {
        super(menu, bag, title);
        imageWidth = WINDOW;
        imageHeight = EnchantMenu.BAG_Y + 75 + EDGE;
    }

    @Override
    protected void init() {
        super.init();
        more = height >= imageHeight + 2 * ROW + 8 ? 2 : 0;
        topPos = (height - imageHeight - more * ROW) / 2 + more * ROW;
        ((SlotAccessor) menu.slots.getFirst()).wk$y(top() - topPos + bookY() + BOOK_H + GAP + 1);
        String was = search == null ? "" : search.getValue();
        search = addRenderableWidget(new EditBox(font, leftPos + LIST_X, top() + SEARCH_Y, LIST_W, SEARCH_H, Component.literal("Search")));
        search.setHint(Component.literal("Search...").withColor(0xA0A0A0));
        search.setMaxLength(40);
        search.setValue(was);
        search.setResponder(s -> {
            scroll = 0;
            show();
        });
        all = addRenderableWidget(new Stone(leftPos + EDGE, topPos + BOTTOM - ROW, FIELD, Component.literal("All"), b -> all()));
        go = addRenderableWidget(new Option(leftPos + EDGE, topPos + BOTTOM + 25, RIGHT - EDGE, b -> {
            sent = true;
            ClientPlayNetworking.send(new EnchantMenu.Wish(menu.containerId, Map.copyOf(want)));
        }));
        show();
    }

    private int top() {
        return topPos - more * ROW;
    }

    private int rows() {
        return ROWS + more;
    }

    /** The field of book and item. The button All follows below it and ends with the list. */
    private int fieldH() {
        return BOTTOM + more * ROW - ROW - GAP - SEARCH_Y;
    }

    /** Where the book begins, counted from the top of the window: with the item below it in the middle of the field. */
    private int bookY() {
        return SEARCH_Y + (fieldH() - BOOK_H - GAP - 18) / 2;
    }

    /** A button lights up under the mouse, or when the keyboard has gone to it. */
    private boolean lit(Button b) {
        return b.active && (b.isHovered() || b.isFocused() && minecraft.getLastInputType().isKeyboard());
    }

    private class Stone extends Button {
        Stone(int x, int y, int w, Component text, OnPress does) {
            super(x, y, w, ROW, text, does, DEFAULT_NARRATION);
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float part) {
            RenderSystem.enableBlend();
            g.blitSprite(!active ? OFF : lit(this) ? LIT : BUTTON, getX(), getY(), width, height);
            g.drawString(font, getMessage(), getX() + (width - font.width(getMessage()) + 1) / 2, getY() + (height - 7) / 2, active ? 0xFFFFFFFF : 0xFFA0A0A0);
        }
    }

    /** An option of the game's own table: orb and levels, strange letters. */
    private final class Option extends Stone {
        Option(int x, int y, int w, OnPress does) {
            super(x, y, w, Component.literal("Enchant"), does);
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float part) {
            boolean poor = bill.news() && !active;
            int x = getX(), y = getY(), at = x + 6;
            option(g, active ? lit(this) ? own("row_over") : OPTION : OPTION_OFF, x, y, width);
            if (bill.news()) {
                g.blitSprite(own(poor ? "orb_off" : "orb"), x + 3, y + 3, 13, 13);
                String n = "" + bill.pay();
                for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) g.drawString(font, n, x + 18 + d[0], y + 6 + d[1], 0xFF000000, false);
                g.drawString(font, n, x + 18, y + 6, poor ? RED : GREEN, false);
                at = x + 18 + font.width(n) + 4;
            }
            g.drawString(font, getMessage(), at, y + 6, poor ? RED : active ? INK : 0xFFA89C84, false);
            letters(g, active ? last.getItem().hashCode() : 5, at + font.width(getMessage()) + 4, y + 6, x + width - 4, active ? 0xFF877A5E : 0xFF6B614C);
        }
    }

    /** The picture of the game is 108 wide, ours are drawn in two parts. Our own ones stretch by themselves. */
    private static void option(GuiGraphics g, ResourceLocation picture, int x, int y, int w) {
        RenderSystem.enableBlend();
        if (picture == OPTION || picture == OPTION_OFF) {
            g.blitSprite(picture, 108, ROW, 0, 0, x, y, 100, ROW);
            g.blitSprite(picture, 108, ROW, 208 - w, 0, x + 100, y, w - 100, ROW);
        } else g.blitSprite(picture, x, y, w, ROW);
    }

    private void letters(GuiGraphics g, long seed, int x, int y, int to, int color) {
        if (to < x + 6) return;
        g.enableScissor(x, y - 1, to, y + 9);
        g.drawString(font, Magic.letters(Magic.words(seed, 30)), x, y, color, false);
        g.disableScissor();
    }

    private Component asks() {
        if (bill.news()) return Component.literal(go.active ? "Enchant" : "Needs level " + bill.need());
        return Component.literal(bill.less() ? "Take off, free" : menu.item().isEmpty() ? "Put in an item" : fits.stream().anyMatch(e -> on(e) > 0) ? "Pick something new" : "Pick an enchantment");
    }

    private static ResourceLocation game(String name) {
        return ResourceLocation.withDefaultNamespace(name);
    }

    private static ResourceLocation own(String name) {
        return ResourceLocation.fromNamespaceAndPath("worldkeepers", "enchanting/" + name);
    }

    // ---- what is picked

    private int on(Enchants.Entry e) {
        return Enchants.level(menu.item(), e.id());
    }

    private int want(Enchants.Entry e) {
        return want.getOrDefault(e.id(), 0);
    }

    private boolean open(Enchants.Entry e, int level) {
        return menu.shelves() >= Enchants.shelves(level, e.levels());
    }

    private boolean may(Enchants.Entry e) {
        int next = want(e) + 1;
        return next <= e.levels() && (next <= on(e) || open(e, next));
    }

    void pick(Enchants.Entry e, int level) {
        if (level <= 0) want.remove(e.id());
        else {
            want.put(e.id(), level);
            Enchants.Entry apart = Enchants.apart(e);
            if (apart != null) want.remove(apart.id());
        }
        show();
    }

    /** Everything as high as the bookshelves allow. Of two that do not go together the first one. */
    void all() {
        for (Enchants.Entry e : fits) {
            Enchants.Entry apart = Enchants.apart(e);
            if (apart != null && want(apart) > 0) continue;
            int level = e.levels();
            while (level > 0 && !open(e, level)) level--;
            if (level > want(e)) pick(e, level);
        }
        show();
    }

    private void show() {
        String q = search == null ? "" : search.getValue().toLowerCase(Locale.ROOT).trim();
        shown = fits.stream().filter(e -> (e.name() + " " + e.gives()).toLowerCase(Locale.ROOT).contains(q)).toList();
        scroll = Mth.clamp(scroll, 0, Math.max(0, shown.size() - rows()));
        if (go == null) return;
        bill = Enchants.bill(fits, menu.item(), want);
        go.active = bill.news() ? minecraft.player.hasInfiniteMaterials() || minecraft.player.experienceLevel >= bill.need() : bill.less();
        go.setMessage(asks());
        all.active = !fits.isEmpty();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        ItemStack now = menu.item();
        if (!ItemStack.matches(now, last)) {
            boolean same = ItemStack.isSameItem(now, last);
            if (!same) scroll = 0;
            if (same && sent) magic.burst(leftPos + EDGE + FIELD / 2f, topPos + menu.slots.getFirst().y + 8, 26, 2.2f);
            sent = false;
            last = now.copy();
            magic.turnPages(same ? 3 : 2);
            fits = menu.fits(now);
            want.clear();
            for (Enchants.Entry e : fits) if (on(e) > 0) want.put(e.id(), on(e));
        }
        // Somebody may have taken a bookshelf away meanwhile.
        for (Enchants.Entry e : fits) while (want(e) > on(e) && !open(e, want(e))) pick(e, want(e) - 1);
        magic.tick(!fits.isEmpty());
        show();
    }

    // ---- drawing

    @Override
    public void render(GuiGraphics g, int x, int y, float part) {
        super.render(g, x, y, part);
        renderTooltip(g, x, y);
    }

    @Override
    protected void renderBg(GuiGraphics g, float part, int mx, int my) {
        int x = leftPos, y = top(), w = imageWidth, h = imageHeight + more * ROW;
        // The window of the game: black line, light from the top left, corners cut.
        g.fill(x + 2, y, x + w - 2, y + h, 0xFF000000);
        g.fill(x, y + 2, x + w, y + h - 2, 0xFF000000);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF000000);
        g.fill(x + 1, y + 2, x + w - 3, y + h - 3, 0xFFFFFFFF);
        g.fill(x + 2, y + 1, x + w - 3, y + 3, 0xFFFFFFFF);
        g.fill(x + 3, y + 3, x + w - 1, y + h - 2, 0xFF555555);
        g.fill(x + 3, y + h - 3, x + w - 2, y + h - 1, 0xFF555555);
        g.fill(x + 3, y + 3, x + w - 3, y + h - 3, 0xFFC6C6C6);
        sunk(g, x + EDGE, y + SEARCH_Y, FIELD, fieldH());
        int middle = x + EDGE + FIELD / 2, book = y + bookY() + BOOK_H / 2;
        g.enableScissor(x + EDGE + 1, y + SEARCH_Y + 1, x + EDGE + FIELD - 1, y + SEARCH_Y + fieldH() - 1);
        magic.flying(g, font, x + EDGE, y + SEARCH_Y, FIELD, fieldH(), middle, book, part);
        g.disableScissor();
        magic.book(g, middle, book, part);
        for (Slot s : menu.slots) g.blitSprite(SLOT, x + s.x - 1, topPos + s.y - 1, 18, 18);
        list(g, mx, my, part);
        magic.sparks(g, part);
    }

    /** Let into the window like a slot. */
    private static void sunk(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w - 1, y + h - 1, 0xFF373737);
        g.fill(x + 1, y + 1, x + w, y + h, 0xFFFFFFFF);
        g.fill(x + w - 1, y, x + w, y + 1, 0xFF8B8B8B);
        g.fill(x, y + h - 1, x + 1, y + h, 0xFF8B8B8B);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, GROUND);
    }

    private void list(GuiGraphics g, int mx, int my, float part) {
        int x = leftPos + LIST_X + 1, y = top() + LIST_Y + 1, h = rows() * ROW;
        info = null;
        tip = null;
        sunk(g, x - 1, y - 1, LIST_W, h + 2);
        g.fill(x + ROW_W, y, x + LIST_W - 2, y + h, 0xFF8B8B8B);
        g.blitSprite(shown.size() > rows() ? KNOB : KNOB_OFF, x + ROW_W + 1, y + knob(), 6, KNOB_H);
        if (menu.item().isEmpty() || shown.isEmpty()) {
            List<FormattedCharSequence> lines = font.split(Component.literal(menu.item().isEmpty() ? "Click an item in your inventory." : "Nothing found."), ROW_W - 8);
            int from = y + (h - lines.size() * 9 + 2) / 2;
            for (int i = 0; i < lines.size(); i++) g.drawString(font, lines.get(i), x + (ROW_W - font.width(lines.get(i)) + 1) / 2, from + i * 9, 0xFFF0E6CC, false);
            return;
        }
        for (int i = 0; i < Math.min(rows(), shown.size()); i++) {
            Enchants.Entry e = shown.get(scroll + i);
            int top = y + i * ROW, level = want(e);
            boolean may = may(e), over = !drags && mx >= x && mx < x + ROW_W && my >= top && my < top + ROW, on = level > 0;
            option(g, on ? own("row_on") : !may ? OPTION_OFF : over ? own("row_over") : OPTION, x, top, ROW_W);
            if (on) magic.glint(g, x + 1, top + 1, ROW_W - 2, ROW - 2, e.id().hashCode(), part);
            sign(g, x + 2, top + 4, "-", on, mx, my);
            sign(g, x + ROW_W - 13, top + 4, "+", may, mx, my);
            RenderSystem.enableBlend();
            if (!on && !may) g.setColor(.5f, .5f, .5f, 1);
            g.blitSprite(own("icon/" + kind(e)), x + 15, top + 4, 10, 10);
            g.setColor(1, 1, 1, 1);
            Component name = Component.literal(e.name()).append(on ? Component.literal(" ").append(Component.translatable("enchantment.level." + level)) : Component.empty());
            List<FormattedCharSequence> lines = font.split(name, ROW_W - 41);
            int from = top + (lines.size() > 1 ? 2 : 6);
            for (int l = 0; l < Math.min(2, lines.size()); l++) {
                g.drawString(font, lines.get(l), x + 27, from + l * 8, on || may ? INK : 0xFFA89C84, false);
                letters(g, e.id().hashCode() + l, x + 27 + font.width(lines.get(l)) + 3, from + l * 8, x + ROW_W - 15, on ? 0xFFC08E2E : may ? 0xFF8C7E61 : 0xFF625845);
            }
            if (!over) continue;
            info = e;
            if (level < e.levels() && !may && mx >= x + ROW_W - 14) tip = Component.literal("The next level needs " + Enchants.shelves(level + 1, e.levels()) + " bookshelves.");
            else if (font.split(Component.literal(e.gives()), RIGHT - EDGE + 1).size() > 2) tip = Component.literal(e.gives());
        }
    }

    private int knob() {
        return 1 + (rows() * ROW - KNOB_H - 2) * scroll / Math.max(1, shown.size() - rows());
    }

    /** Which small picture stands before it. New ones without a line here get that of their item. */
    private static String kind(Enchants.Entry e) {
        return switch (e.id().getPath()) {
            case "density", "mace/teluric_wave", "mace/wind_propulsion" -> "hammer";
            case "strong_helpers", "tough_helpers", "one_more_helper" -> "helper";
            case "protection", "armor/venom_protection" -> "shield";
            case "fire_aspect", "flame", "boots/lava_walker", "bow/explosive_arrow" -> "fire";
            case "bow/eternal_frost", "trident/gungnir_breath" -> "frost";
            case "bow/storm_arrow", "mace/striker" -> "bolt";
            case "sword/poison_aspect" -> "poison";
            case "armor/lifeplus", "sword/life_steal" -> "heart";
            case "looting", "fortune", "chestplate/magnet" -> "loot";
            case "sword/xp_boost", "sword/tears_of_asflors" -> "experience";
            case "helmet/bright_vision", "sword/death_touch" -> "eye";
            case "helmet/auto_feed" -> "food";
            case "leggings/dwarfed", "leggings/oversize" -> "size";
            case "sword/attack_speed", "helmet/voidless", "leggings/fast_swim" -> "boot";
            case "chestplate/builder_arm" -> "tool";
            case "armor/fury" -> "sword";
            default -> {
                Set<String> on = e.kinds();
                yield on.contains("sword") || on.contains("spear") ? "sword" : on.contains("bow") || on.contains("throwing") ? "shot" : on.contains("staff") ? "magic" : on.contains("rod") ? "fish" : on.contains("pickaxe") || on.contains("axe") ? "tool" : on.contains("boots") || on.contains("leggings") ? "boot" : "shield";
            }
        };
    }

    private void sign(GuiGraphics g, int x, int y, String sign, boolean active, int mx, int my) {
        boolean over = active && mx >= x && mx < x + 11 && my >= y && my < y + 11;
        RenderSystem.enableBlend();
        g.blitSprite(!active ? OFF : over ? LIT : BUTTON, x, y, 11, 11);
        g.drawString(font, sign, x + 3, y + 2, active ? 0xFFFFFFFF : 0xFFA0A0A0, active);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        int up = top() - topPos;
        g.drawString(font, title, EDGE, up + EDGE, DARK, false);
        String n = "" + menu.shelves();
        int count = RIGHT - font.width(n) + 1;
        g.drawString(font, n, count, up + EDGE, DARK, false);
        g.blitSprite(own("icon/books"), count - GAP - 8, up + EDGE, 8, 8);
        List<FormattedCharSequence> lines = font.split(Component.literal(info == null ? "Point at an enchantment to see what it does." : info.gives()), RIGHT - EDGE + 1);
        for (int i = 0; i < Math.min(lines.size(), 2); i++) g.drawString(font, lines.get(i), EDGE, BOTTOM + GAP + i * 9, DARK, false);
        g.drawString(font, playerInventoryTitle, EDGE, EnchantMenu.BAG_Y - 11, DARK, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics g, int x, int y) {
        super.renderTooltip(g, x, y);
        boolean poor = bill.news() && minecraft.player.experienceLevel < bill.need();
        if (tip != null) g.renderTooltip(font, font.split(tip, 170), x, y);
        else if (go.isHovered() && bill.news() && !minecraft.player.hasInfiniteMaterials()) g.renderTooltip(font, Component.literal(poor ? "You have level " + minecraft.player.experienceLevel + "." : "Takes " + bill.pay() + " of your " + minecraft.player.experienceLevel + " levels."), x, y);
        else if (x >= leftPos + RIGHT - 24 && x < leftPos + RIGHT && y >= top() + EDGE && y < top() + EDGE + 9) g.renderTooltip(font, List.of(Component.literal("Bookshelves"), Component.literal(Enchants.shelves(2, 9) + " open the levels in between, " + Enchants.shelves(1, 1) + " the highest ones.").withColor(0xA8A8A8)), Optional.empty(), x, y);
    }

    // ---- hands

    /** A click brings an item that fits straight into the slot, and back. */
    @Override
    protected void slotClicked(Slot slot, int id, int button, ClickType type) {
        boolean plain = type == ClickType.PICKUP && button == 0 && slot != null && slot.hasItem() && menu.getCarried().isEmpty();
        super.slotClicked(slot, id, plain && (slot.index == 0 || menu.slots.getFirst().mayPlace(slot.getItem()) && slot.getItem().getCount() == 1) ? 0 : button, plain && (slot.index == 0 || menu.slots.getFirst().mayPlace(slot.getItem()) && slot.getItem().getCount() == 1) ? ClickType.QUICK_MOVE : type);
    }

    private boolean inList(double mx, double my) {
        return mx >= leftPos + LIST_X + 1 && mx < leftPos + RIGHT - 1 && my >= top() + LIST_Y + 1 && my < top() + LIST_Y + 1 + rows() * ROW;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!inList(mx, my)) {
            if (search.isFocused() && !search.isMouseOver(mx, my)) setFocused(null);
            return super.mouseClicked(mx, my, button);
        }
        setFocused(null);
        int x = (int) mx - leftPos - LIST_X - 1, i = scroll + ((int) my - top() - LIST_Y - 1) / ROW;
        if (x >= ROW_W) {
            drags = true;
            drag(my);
        } else if (i < shown.size()) {
            Enchants.Entry e = shown.get(i);
            int by = x < 14 && want(e) > 0 ? -1 : x >= ROW_W - 14 && may(e) ? 1 : 0;
            if (by != 0) {
                pick(e, want(e) + by);
                if (by > 0) {
                    magic.burst((float) mx, (float) my, 9, 1.4f);
                    magic.turnPages(1);
                }
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
            }
        }
        return true;
    }

    private void drag(double my) {
        scroll = Mth.clamp((int) Math.round((my - top() - LIST_Y - 2 - KNOB_H / 2.) / (rows() * ROW - KNOB_H - 2) * (shown.size() - rows())), 0, Math.max(0, shown.size() - rows()));
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (!drags) return super.mouseDragged(mx, my, button, dx, dy);
        drag(my);
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        drags = false;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (!inList(mx, my)) return super.mouseScrolled(mx, my, sx, sy);
        scroll = Mth.clamp(scroll - (int) Math.signum(sy), 0, Math.max(0, shown.size() - rows()));
        return true;
    }

    @Override
    protected boolean hasClickedOutside(double mx, double my, int left, int top, int button) {
        return super.hasClickedOutside(mx, my, left, top, button) && !(mx >= leftPos && mx < leftPos + imageWidth && my >= top() && my < topPos + imageHeight);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 256) return super.keyPressed(key, scan, mods);
        return search.keyPressed(key, scan, mods) || search.canConsumeInput() || super.keyPressed(key, scan, mods);
    }
}
