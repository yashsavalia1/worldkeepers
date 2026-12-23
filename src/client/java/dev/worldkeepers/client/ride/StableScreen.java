package dev.worldkeepers.client.ride;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.math.Axis;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.mob.MobClient;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.ride.Kind;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/** Who comes along, and in which colour. Below it, what hangs on the belt. */
final class StableScreen extends Screen {
    private static final int W = 400, H = 214;
    private static final int[] DYES = {0xC0563A, 0xE8762C, 0xF2B950, 0x7C9A4E, 0x4E8C7A, 0x4A78C8, 0x7A5CA8, 0xD88AA8, 0xF4F0EA, 0x3A3C46};
    private Kind shown = Kind.of(Keeper.local.getCompound("ride").getString("mount"));
    private Button come;
    private final long opened = Util.getMillis();
    private int x, y;

    StableScreen() {
        super(Component.literal("Who comes along?"));
    }

    static boolean owned(Kind k) {
        return Keeper.local.getCompound("ride").getCompound("mounts").getBoolean(k.id);
    }

    static int tint() {
        var belt = Keeper.local.getCompound("ride");
        return belt.contains("tint") ? belt.getInt("tint") : DYES[0];
    }

    @Override
    protected void init() {
        x = (width - W) / 2;
        y = (height - H) / 2;
        come = addRenderableWidget(Paper.button("Whistle", x + W - 92, y + 140, 84, 16, () -> {
            RideClient.send("choose", shown.id, 1, Vec3.ZERO);
            onClose();
        }));
        come.active = owned(shown);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (int i = 0; i < Kind.values().length; i++) if (mx >= x + 8 && mx < x + 118 && my >= y + 22 + i * 15 && my < y + 36 + i * 15) {
            shown = Kind.values()[i];
            come.active = owned(shown);
            click();
            return true;
        }
        for (int i = 0; i < DYES.length; i++) if (mx >= dyeX(i) && mx < dyeX(i) + 13 && my >= y + 143 && my < y + 156) {
            // Shown at once, the server confirms.
            Keeper.local.getCompound("ride").putInt("tint", DYES[i]);
            RideClient.send("tint", "", DYES[i], Vec3.ZERO);
            click();
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    private int dyeX(int i) {
        return x + 126 + i * 17;
    }

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.2f));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        renderTransparentBackground(g);
        Paper.panel(g, x, y, W, H);
        Paper.title(g, "Who comes along?", width / 2, y + 7);
        for (int i = 0; i < Kind.values().length; i++) {
            Kind k = Kind.values()[i];
            int ry = y + 22 + i * 15;
            boolean over = mx >= x + 8 && mx < x + 118 && my >= ry && my < ry + 14;
            g.fill(x + 8, ry, x + 118, ry + 14, k == shown ? 0xFFFFFBF0 : over ? 0xFFF8F3E6 : 0xFFE6DFCF);
            if (k == shown) g.renderOutline(x + 8, ry, 110, 14, Paper.GOLD);
            g.drawString(font, owned(k) ? k.title : "?", x + 13, ry + 3, owned(k) ? Paper.INK : Paper.FAINT, false);
        }
        g.fill(x + 124, y + 22, x + W - 8, y + 104, 0xFFDCE6EC);
        g.renderOutline(x + 124, y + 22, W - 132, 82, Paper.BLUE);
        g.enableScissor(x + 125, y + 23, x + W - 9, y + 103);
        body(g, x + 124 + (W - 132) / 2, y + 97);
        g.disableScissor();
        String place = Content.str(Content.world(shown.world), "name", "the Overworld");
        Paper.text(g, owned(shown) ? shown.move : shown.keeper + " looks after it, in " + (shown == Kind.GOOSE ? "the Overworld" : place) + ". Settle things there first.", x + 126, y + 109, W - 136, Paper.INK);
        if (owned(shown)) g.drawString(font, "From " + shown.keeper + ", " + shown.trade + ".", x + 126, y + 130, Paper.FAINT, false);
        for (int i = 0; i < DYES.length; i++) {
            g.fill(dyeX(i), y + 143, dyeX(i) + 13, y + 156, 0xFF000000 | DYES[i]);
            if (DYES[i] == tint()) g.renderOutline(dyeX(i) - 1, y + 142, 15, 15, Paper.INK);
        }
        var belt = Keeper.local.getCompound("ride");
        g.hLine(x + 8, x + W - 9, y + 163, Paper.BLUE);
        int glider = belt.getInt("glider");
        g.drawString(font, "On the belt", x + 10, y + 169, Paper.BLUE, false);
        Paper.text(g, switch (glider) {
            case 0 -> "No glider yet. One turns up at level 3, or make one from paper, sticks and string.";
            case 1 -> "Paper glider, one flap. Better: a Silk Canvas, or two settled worlds.";
            case 2 -> "Silk glider, two flaps. Better: a Storm Canvas, or five settled worlds.";
            default -> "Storm glider, three flaps. Nothing flies further.";
        }, x + 74, y + 169, W - 84, Paper.INK);
        Paper.text(g, belt.getInt("hook") > 0 ? "Hook on a line: " + RideClient.HOOK.getTranslatedKeyMessage().getString() + (dev.worldkeepers.client.ui.UiOptions.now.toggle ? ". Press to swing and again to let go, twice quickly to be pulled." : ". Tap to be pulled, hold to swing.") : "No hook yet. One waits behind the first big door, or make one from iron and string.", x + 74, y + 190, W - 84, Paper.INK);
    }

    private void body(GuiGraphics g, int cx, int cy) {
        float t = Util.getMillis() / 50f;
        boolean has = owned(shown);
        g.pose().pushPose();
        g.pose().translate(cx, cy, 120);
        float s = shown == Kind.SNAIL || shown == Kind.CENTIPEDE || shown == Kind.BED ? 19 : 15.5f;
        g.pose().scale(s, -s, s);
        g.pose().mulPose(Axis.XP.rotationDegrees(14));
        Lighting.setupForEntityInInventory();
        float yaw = 35 + (float) Math.sin(t * .03) * 35;
        String id = "worldkeepers:mount_" + shown.id;
        MobClient.draw(id, g.pose(), g.bufferSource(), 0xF000F0, t, t * .6f, has ? .7f : 0, yaw, has ? -1 : 0xFF15171C);
        MobClient.draw(id + "_cloth", g.pose(), g.bufferSource(), 0xF000F0, t, t * .6f, has ? .7f : 0, yaw, has ? 0xFF000000 | tint() : 0xFF15171C);
        g.flush();
        Lighting.setupFor3DItems();
        g.pose().popPose();
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (!RideClient.MOUNT.matches(key, scan) || Util.getMillis() - opened < 400) return super.keyPressed(key, scan, mods);
        onClose();
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
