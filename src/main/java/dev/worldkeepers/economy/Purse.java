package dev.worldkeepers.economy;

import com.google.gson.JsonObject;
import dev.worldkeepers.combat.Accessories;
import dev.worldkeepers.core.Design;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** The Purse in the hand, in its place and on the screen. What lies in it is kept by {@link Marks}. */
public final class Purse {
    /** What each game was last told: all marks, and those in the Purse. */
    private static final Map<UUID, long[]> TOLD = new HashMap<>();

    private Purse() {}

    static void init() {
        Accessories.init();
        UseItemCallback.EVENT.register((player, level, hand) -> {
            ItemStack held = player.getItemInHand(hand);
            boolean purse = held.is(Marks.item(Marks.PURSE)), amulet = held.is(Marks.item(Marks.AMULET));
            if (held.isEmpty() || !purse && !amulet) return InteractionResultHolder.pass(held);
            if (player instanceof ServerPlayer p) {
                int from = hand == InteractionHand.MAIN_HAND ? p.getInventory().selected : Inventory.SLOT_OFFHAND;
                boolean on = Accessories.wear(p, purse ? "purse" : "amulet", from);
                if (purse) open(p);
                else p.displayClientMessage(Component.literal(on ? "You wear it now. " + Design.name(Marks.AMULET) + ": your marks are safe." : "You already wear one."), true);
            }
            return InteractionResultHolder.success(player.getItemInHand(hand));
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> TOLD.remove(handler.player.getUUID()));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> TOLD.remove(handler.player.getUUID()));
        ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(p -> {
            if (p.tickCount % 4 != 0 || !p.isAlive() || p.isSpectator()) return;
            if (Marks.purse(p)) Marks.collect(p, false);
            long[] now = {Marks.has(p), Marks.inPurse(p)}, told = TOLD.put(p.getUUID(), now);
            if (told == null || told[0] != now[0] || told[1] != now[1]) MoneyNet.send(p, "sum", sum(now[0], now[1]));
        }));
    }

    private static JsonObject sum(long all, long purse) {
        JsonObject o = new JsonObject();
        o.addProperty("all", all);
        o.addProperty("purse", purse);
        return o;
    }

    static void tell(ServerPlayer p, String kind) {
        long[] now = {Marks.has(p), Marks.inPurse(p)};
        TOLD.put(p.getUUID(), now);
        MoneyNet.send(p, kind, sum(now[0], now[1]));
    }

    static void open(ServerPlayer p) {
        Marks.collect(p, false);
        tell(p, "purse");
    }

    /** A right-click with an empty pointer on a Purse that lies in any slot. True means handled. */
    public static boolean clicked(ItemStack stack, ItemStack pointer, ClickAction how, Player player) {
        if (how != ClickAction.SECONDARY || !pointer.isEmpty() || stack.isEmpty() || !stack.is(Marks.item(Marks.PURSE))) return false;
        if (player instanceof ServerPlayer p) open(p);
        return true;
    }

    static void takeOut(ServerPlayer p, int kind, int n) {
        if (Marks.takeOut(p, kind, n)) tell(p, "sum");
    }

    static void putIn(ServerPlayer p) {
        if (!Marks.purse(p)) return;
        Marks.collect(p, true);
        tell(p, "sum");
    }
}
