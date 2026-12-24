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
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.*;

/** The menu of the Enchanting Table, as drawn on the quest map page: item, search, list with plus and minus, what it costs, one button. */
final class EnchantScreen extends AbstractContainerScreen<EnchantMenu> {
    private static final ResourceLocation SLOT = ResourceLocation.withDefaultNamespace("container/slot"), BUTTON = ResourceLocation.withDefaultNamespace("widget/button"), LIT = ResourceLocation.withDefaultNamespace("widget/button_highlighted"), OFF = ResourceLocation.withDefaultNamespace("widget/button_disabled");
    private static final int LEFT = 31, WIDE = 156, ROW = 14, LIST = 32, ROWS = 4, BAR = 6;

    private final Map<ResourceLocation, Integer> want = new LinkedHashMap<>();
    private List<Enchants.Entry> fits = List.of(), shown = List.of();
    private ItemStack last = ItemStack.EMPTY;
    private EditBox search;
    private Button all, go;
    /** Rows more than the smallest window has room for, they grow upwards. */
    private int more, scroll;
    private boolean drags;
    private String info = "";

    EnchantScreen(EnchantMenu menu, Inventory bag, Component title) {
        super(menu, bag, title);
        imageWidth = 196;
        imageHeight = 230;
    }

    @Override
    protected void init() {
        super.init();
        more = Mth.clamp((height - imageHeight - 6) / ROW, 0, 5);
        topPos = (height - imageHeight - more * ROW) / 2 + more * ROW;
        ((SlotAccessor) menu.slots.getFirst()).wk$y(EnchantMenu.ITEM_Y - more * ROW);
        String was = search == null ? "" : search.getValue();
        search = addRenderableWidget(new EditBox(font, leftPos + LEFT, top() + 17, WIDE, 13, Component.literal("Search")));
        search.setHint(Component.literal("Search...").withColor(0xA0A0A0));
        search.setMaxLength(40);
        search.setValue(was);
        search.setResponder(s -> {
            scroll = 0;
            show();
        });
        all = addRenderableWidget(Button.builder(Component.literal("All"), b -> all()).bounds(leftPos + 9, topPos + 117, 26, 18).build());
        go = addRenderableWidget(Button.builder(Component.literal("Enchant"), b -> ClientPlayNetworking.send(new EnchantMenu.Wish(menu.containerId, Map.copyOf(want)))).bounds(leftPos + 37, topPos + 117, 150, 18).build());
        show();
    }

    private int top() {
        return topPos - more * ROW;
    }

    private int rows() {
        return ROWS + more;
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

    private void pick(Enchants.Entry e, int level) {
        if (level <= 0) want.remove(e.id());
        else {
            want.put(e.id(), level);
            Enchants.Entry apart = Enchants.apart(e);
            if (apart != null) want.remove(apart.id());
        }
        show();
    }

    /** Everything as high as the bookshelves allow. Of two that do not go together the first one. */
    private void all() {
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
        Enchants.Bill bill = Enchants.bill(fits, menu.item(), want);
        boolean free = minecraft.player.hasInfiniteMaterials();
        int have = minecraft.player.experienceLevel;
        go.active = bill.news() ? free || have >= bill.need() : bill.less();
        all.active = !fits.isEmpty();
        MutableComponent text = Component.literal(bill.news() ? "Enchant: " : bill.less() ? "Take off, free" : "Enchant");
        if (bill.news()) text.append(number(bill.pay(), free || have >= bill.pay())).append(bill.pay() == 1 ? " level, needs " : " levels, needs ").append(number(bill.need(), free || have >= bill.need()));
        go.setMessage(text);
    }

    private static Component number(int n, boolean enough) {
        return Component.literal("" + n).withColor(enough ? 0x80FF20 : 0xFF7070);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        ItemStack now = menu.item();
        if (!ItemStack.matches(now, last)) {
            if (!ItemStack.isSameItem(now, last)) scroll = 0;
            last = now.copy();
            info = "";
            fits = menu.fits(now);
            want.clear();
            for (Enchants.Entry e : fits) if (on(e) > 0) want.put(e.id(), on(e));
        }
        // Somebody may have taken a bookshelf away meanwhile.
        for (Enchants.Entry e : fits) while (want(e) > on(e) && !open(e, want(e))) pick(e, want(e) - 1);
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
        for (Slot s : menu.slots) g.blitSprite(SLOT, x + s.x - 1, topPos + s.y - 1, 18, 18);
        list(g, mx, my);
    }

    private void list(GuiGraphics g, int mx, int my) {
        int x = leftPos + LEFT, y = top() + LIST, h = rows() * ROW;
        g.fill(x - 1, y - 1, x + WIDE + 1, y + h + 1, 0xFF373737);
        g.fill(x, y, x + WIDE + 1, y + h + 1, 0xFFFFFFFF);
        g.fill(x, y, x + WIDE, y + h, 0xFF2B2418);
        if (menu.item().isEmpty() || shown.isEmpty()) {
            g.drawWordWrap(font, Component.literal(menu.item().isEmpty() ? "Click an item in your inventory." : "Nothing found."), x + 6, y + 6, WIDE - 12, 0xFFE8E0CC);
            return;
        }
        boolean bar = shown.size() > rows();
        int w = WIDE - (bar ? BAR : 0);
        g.enableScissor(x, y, x + WIDE, y + h);
        for (int i = 0; i < Math.min(rows(), shown.size()); i++) {
            Enchants.Entry e = shown.get(scroll + i);
            int top = y + i * ROW, level = want(e);
            boolean may = may(e), over = mx >= x && mx < x + w && my >= top && my < top + ROW;
            int[] c = level > 0 ? new int[]{0xFF5F5490, 0xFF8F83C4, 0xFF352D58, 0xFFFFFF80} : may ? new int[]{0xFFA08E6A, 0xFFC9B78F, 0xFF5C4F36, 0xFF2B2418} : new int[]{0xFF6E6350, 0xFF857A64, 0xFF453D2E, 0xFFC4B99E};
            g.fill(x, top, x + w, top + ROW, c[2]);
            g.fill(x, top, x + w - 1, top + ROW - 1, c[1]);
            g.fill(x + 1, top + 1, x + w - 1, top + ROW - 1, c[0]);
            sign(g, x + 1, top + 1, "-", level > 0, mx, my);
            sign(g, x + w - 13, top + 1, "+", may, mx, my);
            Component name = Component.literal(e.name()).append(level > 0 ? Component.literal(" ").append(Component.translatable("enchantment.level." + level)) : Component.empty());
            g.drawString(font, name, x + (w - font.width(name)) / 2, top + 3, c[3], level > 0);
            if (over) info = e.name() + ": " + e.gives() + (want(e) < e.levels() && !may ? " The next level needs " + Enchants.shelves(want(e) + 1, e.levels()) + " bookshelves." : "");
        }
        if (bar) {
            int size = Math.max(10, h * rows() / shown.size()), at = y + (h - size) * scroll / (shown.size() - rows());
            g.fill(x + w, y, x + WIDE, y + h, 0xFF000000);
            g.fill(x + w, at, x + WIDE, at + size, 0xFF808080);
            g.fill(x + w, at, x + WIDE - 1, at + size - 1, 0xFFC0C0C0);
        }
        g.disableScissor();
    }

    private void sign(GuiGraphics g, int x, int y, String sign, boolean active, int mx, int my) {
        boolean over = active && mx >= x && mx < x + 12 && my >= y && my < y + 12;
        RenderSystem.enableBlend();
        g.blitSprite(!active ? OFF : over ? LIT : BUTTON, x, y, 12, 12);
        g.drawString(font, sign, x + 4, y + 2, active ? 0xFFFFFFFF : 0xFFA0A0A0, active);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        int up = -more * ROW;
        g.drawString(font, title, 9, up + 6, 0x404040, false);
        String n = "" + menu.shelves();
        g.drawString(font, n, 187 - font.width(n), up + 6, 0x404040, false);
        g.renderItem(new ItemStack(Items.BOOKSHELF), 187 - font.width(n) - 18, up + 1);
        List<FormattedCharSequence> lines = font.split(Component.literal(info.isEmpty() ? "Point at an enchantment to see what it does." : info), 178);
        for (int i = 0; i < Math.min(lines.size(), 3); i++) g.drawString(font, lines.get(i), 9, 91 + i * 8, 0x404040, false);
        g.drawString(font, playerInventoryTitle, BAG_LABEL_X, 138, 0x404040, false);
    }

    private static final int BAG_LABEL_X = EnchantMenu.BAG_X;

    @Override
    protected void renderTooltip(GuiGraphics g, int x, int y) {
        super.renderTooltip(g, x, y);
        if (x >= leftPos + 160 && x < leftPos + 190 && y >= top() + 2 && y < top() + 16) g.renderTooltip(font, List.of(Component.literal("Bookshelves"), Component.literal(Enchants.shelves(2, 9) + " open the levels in between, " + Enchants.shelves(1, 1) + " the highest ones.").withColor(0xA8A8A8)), Optional.empty(), x, y);
    }

    // ---- hands

    /** A click brings an item that fits straight into the slot, and back. */
    @Override
    protected void slotClicked(Slot slot, int id, int button, ClickType type) {
        boolean plain = type == ClickType.PICKUP && button == 0 && slot != null && slot.hasItem() && menu.getCarried().isEmpty();
        super.slotClicked(slot, id, plain && (slot.index == 0 || menu.slots.getFirst().mayPlace(slot.getItem()) && slot.getItem().getCount() == 1) ? 0 : button, plain && (slot.index == 0 || menu.slots.getFirst().mayPlace(slot.getItem()) && slot.getItem().getCount() == 1) ? ClickType.QUICK_MOVE : type);
    }

    private boolean inList(double mx, double my) {
        return mx >= leftPos + LEFT && mx < leftPos + LEFT + WIDE && my >= top() + LIST && my < top() + LIST + rows() * ROW;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!inList(mx, my)) {
            if (search.isFocused() && !search.isMouseOver(mx, my)) setFocused(null);
            return super.mouseClicked(mx, my, button);
        }
        setFocused(null);
        int x = (int) mx - leftPos - LEFT, w = WIDE - (shown.size() > rows() ? BAR : 0), i = scroll + ((int) my - top() - LIST) / ROW;
        if (x >= w) {
            drags = true;
            drag(my);
        } else if (i < shown.size()) {
            Enchants.Entry e = shown.get(i);
            int by = x < 14 && want(e) > 0 ? -1 : x >= w - 14 && may(e) ? 1 : 0;
            if (by != 0) {
                pick(e, want(e) + by);
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
            }
        }
        return true;
    }

    private void drag(double my) {
        int h = rows() * ROW, size = Math.max(10, h * rows() / Math.max(1, shown.size()));
        scroll = Mth.clamp((int) Math.round((my - top() - LIST - size / 2.) / Math.max(1, h - size) * (shown.size() - rows())), 0, Math.max(0, shown.size() - rows()));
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
        return super.hasClickedOutside(mx, my, left, top, button) && !(mx >= leftPos && mx < leftPos + imageWidth && my >= top() && my < topPos);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 256) return super.keyPressed(key, scan, mods);
        return search.keyPressed(key, scan, mods) || search.canConsumeInput() || super.keyPressed(key, scan, mods);
    }
}
