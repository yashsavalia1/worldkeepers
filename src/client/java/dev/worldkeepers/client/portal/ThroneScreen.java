package dev.worldkeepers.client.portal;

import dev.worldkeepers.client.Paper;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.portal.Portals;
import dev.worldkeepers.portal.Throne;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** All worlds on one page. One click and one is there. */
final class ThroneScreen extends Screen {
    private static final int W = 250, H = 164;

    ThroneScreen() {
        super(Component.literal("Where do you want to go?"));
    }

    @Override
    protected void init() {
        int x = (width - W) / 2, y = (height - H) / 2;
        List<String> all = List.copyOf(Design.section("worlds").keySet());
        for (int i = 0; i < all.size(); i++) {
            String ns = all.get(i);
            Button b = addRenderableWidget(Paper.button(Content.str(Design.world(ns), "name", ns), x + 10 + i % 2 * 117, y + 26 + i / 2 * 22, 113, 18, () -> {
                if (ClientPlayNetworking.canSend(Throne.Go.TYPE)) ClientPlayNetworking.send(new Throne.Go(ns));
                onClose();
            }));
            b.active = minecraft.player.isCreative() || Portals.been(Keeper.local, ns);
            if (!b.active) b.setTooltip(Tooltip.create(Component.literal("You haven't been there yet.")));
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        renderTransparentBackground(g);
        Paper.panel(g, (width - W) / 2, (height - H) / 2, W, H);
        Paper.title(g, title.getString(), width / 2, (height - H) / 2 + 8);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
