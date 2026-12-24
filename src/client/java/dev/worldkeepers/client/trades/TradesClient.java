package dev.worldkeepers.client.trades;

import dev.worldkeepers.client.ui.QaTrades;
import dev.worldkeepers.trades.Catch;
import dev.worldkeepers.trades.Finder;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.network.chat.Component;

/** Started by WorldkeepersClient. */
public final class TradesClient {
    private TradesClient() {}

    public static void init() {
        ItemTooltipCallback.EVENT.register((s, ctx, flag, out) -> {
            if (Finder.labelled(s)) out.add(line("Wears a label. It comes back once when it is lost.", 0xF2C14E));
            if (!Catch.by(s).isEmpty()) out.add(line("Landed by " + Catch.by(s), 0xF2C14E));
        });
        if (System.getProperty("harness.out") != null) QaTrades.init();
    }

    private static Component line(String text, int color) {
        return Component.literal(text).withStyle(st -> st.withItalic(false).withColor(color));
    }
}
