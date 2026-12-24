package dev.worldkeepers.trades;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.combat.Blows;
import dev.worldkeepers.core.*;
import dev.worldkeepers.events.EventsSystem;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.Worldkeepers;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Map;

/** The three trades: five steps each, a deed before every step, and three people in Firstmark who teach. */
public final class TradesSystem {
    public static final String NS = "trades:";
    public static final List<String> TRADES = List.of("smith", "cook", "finder");
    private static final Map<String, String> TEACHER = Map.of("smith", "marta", "cook", "bram", "finder", "nettie");
    private static final int PATIENCE = 6000;
    /** Clicks that a trade answers before the block itself does. A forge would open its own page first. */
    static final ResourceLocation FIRST = Worldkeepers.id("trades_first");
    private static boolean told;

    private TradesSystem() {}

    public static void init() {
        TradesNet.init();
        UseBlockCallback.EVENT.addPhaseOrdering(FIRST, Event.DEFAULT_PHASE);
        Smith.init();
        Cook.init();
        Finder.init();
        Fishing.init();
        Kept.init();
        ServerLifecycleEvents.SERVER_STARTING.register(s -> lines());
        ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> flags(h.player));
        Hooks.onSignal(TradesSystem::heard);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 20 != 3) return;
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                Smith.watch(p);
                boolean open = !EventsSystem.fresh(p);
                if (open != Keeper.of(p).flag(NS + "open")) {
                    Keeper.of(p).flag(NS + "open", open);
                    Keeper.of(p).sync();
                }
                for (String trade : TRADES) waiting(p, trade);
            }
        });
    }

    // ---- where somebody stands

    public static CompoundTag mine(ServerPlayer p) {
        return Keeper.of(p).sub("trades");
    }

    /** A compound inside of ours, live. */
    static CompoundTag part(CompoundTag t, String key) {
        if (!t.contains(key, 10)) t.put(key, new CompoundTag());
        return t.getCompound(key);
    }

    public static boolean knows(ServerPlayer p, String trade, int step) {
        return mine(p).getInt(trade) >= step;
    }

    public static JsonObject lesson(String trade, int n) {
        return Content.get("gear", NS + trade + "_" + n);
    }

    public static String teacher(String trade) {
        return Content.str(Content.get("npcs", "firstmark:" + TEACHER.get(trade)), "name", "");
    }

    /** One thing done towards the next step. at: the step it belongs to, from 0. key: the same key counts once, "" always counts. */
    public static void deed(ServerPlayer p, String trade, int at, String key) {
        CompoundTag t = mine(p);
        JsonObject next = lesson(trade, at + 1);
        if (t.getInt(trade) != at || next == null) return;
        CompoundTag seen = part(t, trade + "_seen");
        int need = Content.integer(next, "need", 1);
        String k = key.isEmpty() ? "n" + seen.size() : key;
        if (seen.size() >= need) return;
        if (seen.contains(k)) {
            if (t.getInt(trade) > 0 || t.getBoolean(trade + "_heard")) tell(p, title(trade) + ": that one is counted already. " + Content.str(next, "deed", ""));
            return;
        }
        seen.putBoolean(k, true);
        // Counted all the same, but nobody is told about a trade they have never heard of.
        boolean heard = t.getInt(trade) > 0 || t.getBoolean(trade + "_heard");
        if (seen.size() < need) {
            if (!heard) return;
            // In the chat: a chest is open in front of the other line, or it says something of its own.
            p.sendSystemMessage(Component.literal(title(trade) + ": " + seen.size() + " of " + need + ". " + Content.str(next, "deed", "")).withColor(0xE8E4DA));
            Keeper.of(p).sync();
            return;
        }
        Keeper.of(p).flag(NS + trade + "_ready", true);
        Keeper.of(p).sync();
        if (!heard) return;
        p.sendSystemMessage(Component.literal(title(trade) + ": done. Talk to " + teacher(trade) + " in Firstmark for the next lesson. If you are far away, it comes by letter.").withColor(0xF2C14E));
        sound(p, "sfx.quest_step", .8f, 1);
    }

    private static String title(String trade) {
        return Character.toUpperCase(trade.charAt(0)) + trade.substring(1);
    }

    /** Whoever cannot get to Firstmark gets a letter. No step hangs on a road that is closed. */
    private static void waiting(ServerPlayer p, String trade) {
        if (!Keeper.of(p).flag(NS + trade + "_ready") || !p.isAlive()) return;
        CompoundTag t = mine(p);
        int wait = t.getInt(trade + "_wait") + 20;
        t.putInt(trade + "_wait", wait);
        if (wait >= PATIENCE && EventsSystem.turn(p)) learn(p, trade, true);
    }

    public static boolean learn(ServerPlayer p, String trade, boolean letter) {
        CompoundTag t = mine(p);
        int n = t.getInt(trade) + 1;
        JsonObject s = lesson(trade, n);
        if (s == null || !Keeper.of(p).flag(NS + trade + "_ready")) return false;
        t.putInt(trade, n);
        t.remove(trade + "_seen");
        t.remove(trade + "_wait");
        flags(p);
        if (letter) {
            String words = Content.objects(Content.get("npcs", NS + "lines_" + TEACHER.get(trade)), "talk").stream().filter(x -> Content.str(x, "name", "").equals(trade + "_lesson_" + n)).map(x -> String.join(" ", Content.strings(x, "text"))).findFirst().orElse("");
            p.sendSystemMessage(Component.literal("A letter from " + teacher(trade) + ": \"" + words + "\"").withColor(0xE8D8B0));
            sound(p, "sfx.paper", 1, 1);
        }
        for (String g : Content.strings(s, "gift")) give(p, StorySystem.stack(g));
        p.sendSystemMessage(Component.literal("You learned: " + Content.str(s, "name", "") + ". ").withColor(0xF2C14E).append(Component.literal(Content.str(s, "text", "")).withColor(0xE8E4DA)));
        Blows.say(p, p.position().add(0, p.getBbHeight() + .5, 0), Content.str(s, "name", "").toUpperCase(java.util.Locale.ROOT) + "!", 0xF2C14E, 1.2f);
        sound(p, "sfx.level_up", 1, 1);
        if (n == 5) {
            Feats.earn(p, NS + trade);
            Feats.count(p, NS + "three", 1);
        }
        return true;
    }

    /** What the talks ask for: one flag for the step. */
    public static void flags(ServerPlayer p) {
        Keeper k = Keeper.of(p);
        for (String trade : TRADES) {
            int at = mine(p).getInt(trade);
            for (int i = 0; i <= 5; i++) k.flag(NS + trade + "_at_" + i, i == at);
            JsonObject next = lesson(trade, at + 1);
            if (next == null || part(mine(p), trade + "_seen").size() < Content.integer(next, "need", 1)) k.flag(NS + trade + "_ready", false);
        }
        k.sync();
    }

    private static void heard(ServerPlayer p, String id, int count) {
        if (id.startsWith(NS + "learn_")) learn(p, id.substring(13), false);
        else if (id.startsWith(NS + "errand_")) {
            String trade = id.substring(14);
            JsonObject next = lesson(trade, mine(p).getInt(trade) + 1);
            mine(p).putBoolean(trade + "_heard", true);
            if (next != null) p.sendSystemMessage(Component.literal(title(trade) + ": " + Content.str(next, "deed", "") + " Your journal (J) counts along, under Trades.").withColor(0xF2C14E));
        }
        else if (id.equals("trades:rod")) {
            if (mine(p).getBoolean("rod")) return;
            mine(p).putBoolean("rod", true);
            give(p, new ItemStack(Items.FISHING_ROD));
        } else if (id.startsWith("chest:")) Finder.chest(p);
        else if (id.startsWith("craft:")) {
            Smith.made(p, id.substring(6));
            Cook.made(p, id.substring(6), count);
        } else if (id.startsWith("kill:")) Smith.beat(p, id.substring(5));
    }

    /** Marta, Bram and Nettie get their lessons as one more answer in whatever they are talking about. */
    private static void lines() {
        if (told) return;
        told = true;
        TEACHER.forEach((trade, who) -> {
            JsonObject from = Content.get("npcs", NS + "lines_" + who), to = Content.get("npcs", "firstmark:" + who);
            if (from == null || to == null) return;
            JsonArray talk = Content.list(to, "talk"), ours = Content.list(Content.objects(from, "talk").getFirst(), "ask");
            for (JsonElement e : talk) {
                JsonObject node = e.getAsJsonObject();
                String when = Content.obj(node, "when").toString();
                // Where they hand something over for the first time, nothing may lead past it.
                if (!Content.str(node, "name", "").isEmpty() || when.contains("\"step:") || when.matches(".*\"flag:[^\"]*\":false.*")) continue;
                JsonArray old = Content.list(node, "ask"), all = new JsonArray();
                if (!old.isEmpty()) all.add(old.get(0));
                all.addAll(ours);
                for (int i = 1; i < old.size(); i++) all.add(old.get(i));
                if (old.isEmpty()) all.add(goodbye());
                node.add("ask", all);
            }
            for (JsonObject n : Content.objects(from, "talk")) if (Content.str(n, "name", "").startsWith(trade)) talk.add(n);
            to.add("talk", talk);
        });
    }

    private static JsonObject goodbye() {
        JsonObject o = new JsonObject();
        o.addProperty("text", "Goodbye.");
        o.add("do", new JsonArray());
        o.add("when", new JsonObject());
        return o;
    }

    // ---- small things all of us need

    static void tell(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }

    static void sound(ServerPlayer p, String id, float volume, float pitch) {
        Fx.sound(p.serverLevel(), p.position(), Sounds.get(id), volume, pitch);
    }

    static String name(String item) {
        return StorySystem.stack(item).getHoverName().getString();
    }

    static String id(ItemStack s) {
        return BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
    }

    /** Into the pack. What does not fit is kept until there is room, so nothing lies in the lava. */
    static void give(ServerPlayer p, ItemStack s) {
        if (s.isEmpty()) return;
        if (p.isAlive()) p.getInventory().add(s);
        if (s.isEmpty()) return;
        boolean first = Kept.of(p.server).waiting(p.getUUID()) == 0;
        String name = s.getHoverName().getString();
        Kept.of(p.server).owe(p.server, p.getUUID(), s, "");
        if (first) p.sendSystemMessage(Component.literal("Your pockets are full. " + name + " is kept for you, and comes as soon as there is room.").withColor(0xF2C14E));
        else tell(p, "Your pockets are full. That is kept for you as well.");
    }
}
