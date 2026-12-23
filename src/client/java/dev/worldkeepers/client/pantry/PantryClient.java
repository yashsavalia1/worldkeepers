package dev.worldkeepers.client.pantry;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.ui.UiOptions;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.pantry.Finds;
import dev.worldkeepers.pantry.Foods;
import dev.worldkeepers.pantry.PantrySystem;
import dev.worldkeepers.pantry.Quick;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.ToggleKeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.MapColor;

import java.util.ArrayList;
import java.util.List;

/** The quick key, its wheel, and the camera's eye. */
public final class PantryClient {
    static final KeyMapping QUICK = KeyBindingHelper.registerKeyBinding(new ToggleKeyMapping("Use from the belt (hold for the wheel)", InputConstants.KEY_I, "Worldkeepers", () -> UiOptions.now.toggle));
    private static int chosen, held;
    private static boolean snap;
    /** Opens the wheel without a finger on the key. */
    static boolean wheelForPicture;

    private PantryClient() {}

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(Quick.Snap.TYPE, (m, ctx) -> snap = true);
        // Here the hand and the bars are not drawn yet.
        WorldRenderEvents.LAST.register(ctx -> {
            if (!snap) return;
            snap = false;
            try (NativeImage img = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())) {
                ClientPlayNetworking.send(new Quick.Film(develop(img)));
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(PantryClient::tick);
        HudRenderCallback.EVENT.register((g, delta) -> hud(g));
        ItemTooltipCallback.EVENT.register((s, ctx, type, lines) -> {
            String gift = Foods.gift(s.getItem());
            if (gift != null) lines.add(Math.min(lines.size(), 1), Component.literal(gift).withColor(0xE0A050));
            String armour = dev.worldkeepers.combat.Armour.label(s.getItem());
            if (armour != null) lines.add(Math.min(lines.size(), 1), Component.literal(armour).withColor(0xA8A8A8));
            String how = Finds.how(s.getItem());
            if (how != null) lines.add(Component.literal(how).withColor(0xE0A050));
            String where = Finds.where(s.getItem());
            if (where != null) lines.add(Component.literal(where).withColor(0x8A8FA0));
        });
        PantryScenes.init();
    }

    private static void tick(Minecraft mc) {
        if (mc.player == null) return;
        if (wheelForPicture && mc.screen == null) mc.setScreen(new Wheel());
        boolean tapped = QUICK.consumeClick();
        if (mc.screen == null && QUICK.isDown()) {
            if (++held == (UiOptions.now.toggle ? 1 : 5)) mc.setScreen(new Wheel());
            return;
        }
        if (mc.screen == null && (held > 0 && held < 5 || held == 0 && tapped)) use(chosen);
        held = 0;
    }

    private static void use(int slot) {
        chosen = slot;
        if (ClientPlayNetworking.canSend(Quick.Press.TYPE)) ClientPlayNetworking.send(new Quick.Press("use", slot, ""));
    }

    private static ItemStack icon(String id) {
        return id.isEmpty() ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
    }

    private static int count(String id) {
        var item = icon(id).getItem();
        return Minecraft.getInstance().player.getInventory().countItem(item);
    }

    /** The chosen one, small, right of the hotbar. */
    private static void hud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.player.isSpectator()) return;
        String id = Quick.belt(mc.player, Keeper.local).get(chosen);
        if (id.isEmpty() || count(id) == 0) return;
        int x = mc.getWindow().getGuiScaledWidth() / 2 + 98, y = mc.getWindow().getGuiScaledHeight() - 20;
        ItemStack s = icon(id).copyWithCount(count(id));
        g.fill(x - 1, y - 1, x + 17, y + 17, 0x90201C2C);
        g.renderOutline(x - 2, y - 2, 20, 20, 0xC0F2C14E);
        g.renderItem(s, x, y);
        g.renderItemDecorations(mc.font, s, x, y);
        // Inside its frame: the first technique can begin right beside it.
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        Paper.line(g, QUICK.getTranslatedKeyMessage().getString().toUpperCase(java.util.Locale.ROOT), x, y, 16, 0xFFF2C14E);
        g.pose().popPose();
    }

    /** The middle square, 128 pixels wide, in the colours a map knows. What is lost at one pixel is passed on to the next. */
    static byte[] develop(NativeImage img) {
        int w = img.getWidth(), h = img.getHeight(), side = Math.min(w, h), ox = (w - side) / 2, oy = (h - side) / 2;
        List<int[]> palette = new ArrayList<>();
        for (int i = 1; i < 62; i++) {
            MapColor c = MapColor.byId(i);
            for (MapColor.Brightness b : MapColor.Brightness.values()) {
                int v = c.calculateRGBColor(b);
                palette.add(new int[]{v & 255, v >> 8 & 255, v >> 16 & 255, c.getPackedId(b)});
            }
        }
        float[][][] px = new float[128][129][3];
        for (int y = 0; y < 128; y++) for (int x = 0; x < 128; x++) {
            int n = 0;
            for (int yy = oy + y * side / 128; yy < oy + Math.max((y + 1) * side / 128, y * side / 128 + 1); yy += 2) for (int xx = ox + x * side / 128; xx < ox + Math.max((x + 1) * side / 128, x * side / 128 + 1); xx += 2) {
                int v = img.getPixelRGBA(Math.min(w - 1, xx), Math.min(h - 1, yy));
                for (int k = 0; k < 3; k++) px[y][x][k] += v >> 8 * k & 255;
                n++;
            }
            for (int k = 0; k < 3; k++) px[y][x][k] /= Math.max(1, n);
        }
        byte[] out = new byte[16384];
        for (int y = 0; y < 128; y++) for (int x = 0; x < 128; x++) {
            float[] v = px[y][x];
            int[] best = palette.getFirst();
            float least = Float.MAX_VALUE;
            for (int[] c : palette) {
                float r = c[0] - v[0], g = c[1] - v[1], b = c[2] - v[2], d = r * r * .9f + g * g * 1.6f + b * b * .6f;
                if (d < least) {
                    least = d;
                    best = c;
                }
            }
            out[y * 128 + x] = (byte) best[3];
            for (int k = 0; k < 3; k++) {
                float e = (v[k] - best[k]) * .8f;
                px[y][x + 1][k] += e * 7 / 16;
                if (y == 127) continue;
                if (x > 0) px[y + 1][x - 1][k] += e * 3 / 16;
                px[y + 1][x][k] += e * 5 / 16;
                px[y + 1][x + 1][k] += e / 16;
            }
        }
        return out;
    }

    /** Point and let go: used. Click with the right button: something else goes onto that part. */
    static final class Wheel extends Screen {
        private int over = -1;
        /** The press that opened the wheel is over. */
        private boolean released;

        Wheel() {
            super(Component.literal("Belt"));
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float partial) {
            int cx = width / 2, cy = height / 2, r = 58;
            double dx = mx - cx, dy = my - cy;
            over = Math.hypot(dx, dy) < 18 ? -1 : Math.floorMod((int) Math.round((Math.atan2(dy, dx) + Math.PI / 2) / (Math.PI / 2)), 4);
            List<String> belt = Quick.belt(minecraft.player, Keeper.local);
            for (int i = 0; i < 4; i++) {
                int x = cx + (int) (Math.cos(Math.PI / 2 * (i - 1)) * r) - 15, y = cy + (int) (Math.sin(Math.PI / 2 * (i - 1)) * r) - 15;
                Paper.panel(g, x, y, 30, 30);
                g.renderOutline(x, y, 30, 30, i == over ? Paper.RED : i == chosen ? Paper.GOLD : Paper.BLUE);
                if (belt.get(i).isEmpty()) continue;
                ItemStack s = icon(belt.get(i));
                int n = count(belt.get(i));
                g.renderItem(s, x + 7, y + 7);
                if (n > 1) {
                    g.pose().pushPose();
                    g.pose().translate(0, 0, 200);
                    g.drawString(font, String.valueOf(n), x + 28 - font.width(String.valueOf(n)), y + 20, Paper.INK, false);
                    g.pose().popPose();
                }
                float rest = minecraft.player.getCooldowns().getCooldownPercent(s.getItem(), partial);
                if (rest > 0 || n == 0) g.fill(x + 2, y + 2 + (n == 0 ? 0 : (int) (26 * (1 - rest))), x + 28, y + 28, 0x90EFE9DC);
            }
            String title = over < 0 ? UiOptions.now.toggle ? "Point and press again" : "Point and let go" : belt.get(over).isEmpty() ? "Empty" : icon(belt.get(over)).getHoverName().getString();
            // Above the wheel: some names are longer than the way between two icons.
            int w = font.width(title) + 14, ty = cy - r - 40;
            Paper.panel(g, cx - w / 2, ty, w, 18);
            g.drawString(font, title, cx - w / 2 + 7, ty + 5, Paper.INK, false);
            g.drawCenteredString(font, "Right click: put something else here", cx, cy + r + 22, 0xFFE8E4DA);
        }

        private void close(boolean pick) {
            if (pick && over >= 0) use(over);
            onClose();
        }

        @Override
        public void tick() {
            InputConstants.Key key = KeyBindingHelper.getBoundKeyOf(QUICK);
            released |= key.getType() != InputConstants.Type.KEYSYM || !InputConstants.isKeyDown(minecraft.getWindow().getWindow(), key.getValue());
            if (!wheelForPicture && !UiOptions.now.toggle && released && key.getType() == InputConstants.Type.KEYSYM) close(true);
        }

        /** Without holding: the second press takes what is pointed at, or the chosen one. */
        @Override
        public boolean keyPressed(int key, int scan, int mods) {
            if (!UiOptions.now.toggle || !released || !QUICK.matches(key, scan)) return super.keyPressed(key, scan, mods);
            if (over < 0) over = chosen;
            close(true);
            return true;
        }

        @Override
        public void removed() {
            // A key that toggles would still count as pressed.
            if (UiOptions.now.toggle && QUICK.isDown()) QUICK.setDown(true);
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (button != 1) {
                close(true);
                return true;
            }
            if (over < 0) return true;
            // The next kind in the pack that is not on the belt yet.
            List<String> belt = Quick.belt(minecraft.player, Keeper.local), all = new ArrayList<>();
            for (ItemStack s : minecraft.player.getInventory().items) {
                String id = BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
                if (Quick.ours(s) && !all.contains(id)) all.add(id);
            }
            if (all.isEmpty()) return true;
            int at = all.indexOf(belt.get(over));
            for (int i = 1; i <= all.size(); i++) {
                String next = all.get(Math.floorMod(at + i, all.size()));
                if (belt.contains(next) && all.size() > 4) continue;
                ClientPlayNetworking.send(new Quick.Press("set", over, next));
                break;
            }
            return true;
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }
}
