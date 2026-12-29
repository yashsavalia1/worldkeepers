package dev.worldkeepers.client.economy;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.client.story.ShopScreen;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.economy.Marks;
import dev.worldkeepers.economy.MoneyNet;
import dev.worldkeepers.economy.Shops;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public final class EconomyClient {
    /** What the server last said, in copper: all marks, bag and Purse together, and those in the Purse. */
    public static long all, purse;

    private EconomyClient() {}

    /** All marks of the own player, bag and Purse together. */
    public static long marks() {
        return all;
    }

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(MoneyNet.Out.TYPE, (m, ctx) -> receive(m.kind(), JsonParser.parseString(m.json()).getAsJsonObject()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> all = purse = 0);
        Scenes.add("market", mc -> server(mc, p -> {
            Marks.give(p, 23456);
            Shops.open(p, "firstmark/joan");
        }), 30);
        Scenes.add("market_late", mc -> server(mc, p -> Shops.open(p, "empty_throne/nora")), 30);
        for (String cook : new String[]{"museum/winnie", "borrowed_moon/joss", "empty_throne/bess"}) Scenes.add("market_" + cook.split("/")[1], mc -> server(mc, p -> Shops.open(p, cook)), 30);
        Scenes.add("market_trade", mc -> server(mc, p -> Shops.open(p, "firstmark/tolly")), 30);
        Scenes.add("market_fair", mc -> server(mc, p -> Shops.open(p, "events:nutt")), 30);
        Scenes.add("purse", mc -> {
            all = 1023456;
            purse = 1023406;
            show(new ShopScreen.Purse());
        }, 10);
    }

    private static void server(Minecraft mc, java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> run) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> run.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    public static void send(String kind, int i, int n) {
        if (ClientPlayNetworking.canSend(MoneyNet.In.TYPE)) ClientPlayNetworking.send(new MoneyNet.In(kind, i, n));
    }

    private static void receive(String kind, JsonObject o) {
        if (kind.equals("shop")) {
            if (!(Minecraft.getInstance().screen instanceof ShopScreen s && s.update(o))) show(new ShopScreen(o));
            return;
        }
        all = (long) Content.num(o, "all", 0);
        purse = (long) Content.num(o, "purse", 0);
        if (kind.equals("purse")) show(new ShopScreen.Purse());
    }

    private static void show(Screen screen) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.containerMenu != mc.player.inventoryMenu) mc.player.closeContainer();
        mc.setScreen(screen);
    }
}
