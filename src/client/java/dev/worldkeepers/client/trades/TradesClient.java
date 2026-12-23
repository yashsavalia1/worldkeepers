package dev.worldkeepers.client.trades;

import dev.worldkeepers.client.ui.QaTrades;
import dev.worldkeepers.combat.Quirks;
import dev.worldkeepers.trades.Finder;
import dev.worldkeepers.trades.Fishing;
import dev.worldkeepers.trades.Smith;
import dev.worldkeepers.trades.TradesNet;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Started by WorldkeepersClient. */
public final class TradesClient {
    private static boolean held;

    private TradesClient() {}

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(TradesNet.Open.TYPE, (o, ctx) -> ctx.client().setScreen(new SmithScreen()));
        ClientPlayNetworking.registerGlobalReceiver(TradesNet.Line.TYPE, (l, ctx) -> Lines.take(l));
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> Lines.clear());
        WorldRenderEvents.AFTER_ENTITIES.register(Lines::render);
        HudRenderCallback.EVENT.register((g, delta) -> Lines.hud(g, delta.getGameTimeDeltaPartialTick(false)));
        ClientTickEvents.START_CLIENT_TICK.register(TradesClient::keys);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> Lines.tick());
        ItemTooltipCallback.EVENT.register((s, ctx, flag, out) -> {
            if (Finder.labelled(s)) out.add(line("Wears a label. It comes back once when it is lost.", 0xF2C14E));
            for (String q : Smith.asleep(s)) if (Quirks.ALL.get(q) != null) out.add(line("Asleep: " + Quirks.ALL.get(q).note(), 0x9A94A8));
            if (ctx.registries() != null) {
                var other = Smith.other(s, ctx.registries());
                if (!other.isEmpty()) out.add(line("On the other end: " + other.getHoverName().getString() + ". Crouch and swap hands to turn it over.", 0x8FE07A));
            }
            double size = Fishing.size(s);
            if (size > 0) out.add(line(Fishing.spans(size) + (Fishing.by(s).isEmpty() ? "" : ", landed by " + Fishing.by(s)), 0xF2C14E));
        });
        if (System.getProperty("harness.out") != null) QaTrades.init();
    }

    private static Component line(String text, int color) {
        return Component.literal(text).withStyle(st -> st.withItalic(false).withColor(color));
    }

    private static void keys(Minecraft mc) {
        if (mc.player == null) return;
        // Before the game sees it, and only for a handle with two ends.
        if (mc.screen == null && mc.player.isShiftKeyDown() && !Smith.other(mc.player.getMainHandItem(), mc.player.registryAccess()).isEmpty()) {
            boolean flip = false;
            while (mc.options.keySwapOffhand.consumeClick()) flip = true;
            if (flip) ClientPlayNetworking.send(new TradesNet.Work("flip"));
        }
        boolean on = Fishing.busy && mc.screen == null && mc.options.keyUse.isDown();
        if (on != held && Fishing.busy) ClientPlayNetworking.send(new TradesNet.Reel(on));
        // The click that threw the line is still down when the line appears.
        held = Fishing.busy ? on : mc.options.keyUse.isDown();
    }
}
