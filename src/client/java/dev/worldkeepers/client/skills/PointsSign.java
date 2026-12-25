package dev.worldkeepers.client.skills;

import dev.worldkeepers.client.Paper;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.skills.Tree;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;

/** Stays above the action bar for as long as there are points one can spend. */
final class PointsSign {
    private static int points;

    private PointsSign() {}

    static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player != null && mc.player.tickCount % 10 == 0) points = Tree.canBuy(Keeper.local) ? Tree.free(Keeper.local) : 0;
        });
        HudRenderCallback.EVENT.register((g, delta) -> draw(g));
    }

    private static void draw(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (points < 1 || mc.player == null || mc.options.hideGui || mc.player.isSpectator() || mc.getDebugOverlay().showDebugScreen() || mc.screen != null && !(mc.screen instanceof ChatScreen)) return;
        String key = SkillClient.keyName(SkillClient.PLAN), text = points + (points == 1 ? " skill point" : " skill points");
        int cap = mc.font.width(key) + 5, w = cap + mc.font.width(text) + 9, x = g.guiWidth() - w - 3, y = SkillClient.top - 25;
        g.fill(x, y, x + w, y + 13, 0xF0EFE9DC);
        g.renderOutline(x, y, w, 13, Paper.GOLD);
        g.fill(x + 2, y + 2, x + 2 + cap, y + 11, Paper.BLUE);
        g.drawString(mc.font, key, x + 5, y + 3, 0xFFFFFFFF, false);
        g.drawString(mc.font, text, x + cap + 5, y + 3, Paper.INK, false);
    }
}
