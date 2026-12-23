package dev.worldkeepers.ui;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.mob.Difficulty;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/** Server half of map, journal, HUD, title screen and credits. */
public final class UiSystem {
    /** One line of news for the client. kind: map, others, area, ending, difficulty, titles, boards, feat, near, record. */
    public record News(String kind, String json) implements CustomPacketPayload {
        public static final Type<News> TYPE = new Type<>(Worldkeepers.id("ui"));
        public static final StreamCodec<RegistryFriendlyByteBuf, News> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeUtf(p.kind);
            buf.writeUtf(p.json, 1 << 19);
        }, buf -> new News(buf.readUtf(), buf.readUtf(1 << 19)));

        @Override
        public Type<News> type() {
            return TYPE;
        }
    }

    /** "off": no raids, fairs, hunts or rare weather in this save. */
    public static final String EVENTS = "worldkeepers:events";

    /** One wish from a client. kind: difficulty, title, events. */
    public record Ask(String kind, String arg) implements CustomPacketPayload {
        public static final Type<Ask> TYPE = new Type<>(Worldkeepers.id("ui_ask"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Ask> CODEC = StreamCodec.of((buf, p) -> {
            buf.writeUtf(p.kind, 16);
            buf.writeUtf(p.arg, 128);
        }, buf -> new Ask(buf.readUtf(16), buf.readUtf(128)));

        @Override
        public Type<Ask> type() {
            return TYPE;
        }
    }

    /** Written next to level.dat, read by the title screen. */
    public static final String SUMMARY = "worldkeepers.json";
    public static final List<String> ENDINGS = List.of("inherit", "release", "destroy", "complete");
    private static final String ENDING = "empty_throne:ending";

    private UiSystem() {}

    public static void init() {
        PayloadTypeRegistry.playS2C().register(News.TYPE, News.CODEC);
        PayloadTypeRegistry.playC2S().register(Ask.TYPE, Ask.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Ask.TYPE, (a, ctx) -> ask(ctx.player(), a.kind(), a.arg()));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer p = handler.player;
            // The first seconds belong to the picture of the world.
            if (undecided(server) && decides(p)) Sched.in(40, () -> {
                if (!p.hasDisconnected() && undecided(server)) send(p, "difficulty", new JsonObject());
            });
        });
        Places.init();
        Feats.init();
        Logbook.init();
        ServerLifecycleEvents.AFTER_SAVE.register((server, flush, force) -> writeSummary(server));
        Hooks.doer("ending", UiSystem::ending);
    }

    static void send(ServerPlayer player, String kind, JsonObject json) {
        Fx.send(player, new News(kind, json.toString()));
    }

    public static String head(String ns) {
        return Places.head(ns);
    }

    /** Writes down now what the logbook would notice within a second. */
    public static void look(ServerPlayer p) {
        Logbook.gear(p);
        Logbook.standing(p);
    }

    public static void ask(ServerPlayer p, String kind, String arg) {
        switch (kind) {
            case "difficulty" -> decide(p, arg);
            case "title" -> Feats.wear(p, arg);
            case "events" -> {
                if (decides(p) && (arg.equals("on") || arg.equals("off"))) Facts.set(p.server, EVENTS, arg);
            }
            default -> {}
        }
    }

    private static boolean undecided(MinecraftServer server) {
        return Facts.get(server, Difficulty.FACT).equals(Facts.UNKNOWN);
    }

    /** The host, and whoever may use commands. */
    static boolean decides(ServerPlayer p) {
        return p.server.isSingleplayerOwner(p.getGameProfile()) || p.hasPermissions(2);
    }

    static void decide(ServerPlayer p, String name) {
        Difficulty d;
        try {
            d = Difficulty.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return;
        }
        if (!decides(p) || !undecided(p.server) && Difficulty.of(p.server) == d) return;
        Difficulty.set(p.server, d);
        String line = switch (d) {
            case GENTLE -> "The worlds lean on you lightly now. Somebody has put corks on the sharp things.";
            case FAIR -> "The worlds lean on you as on everybody now. They warn you first.";
            case CRUEL -> "The worlds lean hard now. The soup is on the left.";
            case MERCILESS -> "The worlds lean with their whole weight now. It was nice knowing you.";
        };
        for (ServerPlayer o : p.server.getPlayerList().getPlayers()) o.sendSystemMessage(Component.literal(o == p ? line : p.getGameProfile().getName() + " decided. " + line).withColor(d == Difficulty.MERCILESS ? 0xFF7A66 : 0xF2C14E));
    }

    /** Opens the credits for one player. endingId: inherit, release, destroy or complete. Also remembers the ending of this save. */
    public static void ending(ServerPlayer player, String endingId) {
        if (Facts.get(player.server, ENDING).equals(Facts.UNKNOWN)) Facts.set(player.server, ENDING, endingId);
        JsonObject o = new JsonObject();
        o.addProperty("id", endingId);
        o.addProperty("name", player.getGameProfile().getName());
        o.addProperty("days", player.server.overworld().getGameTime() / 24000 + 1);
        var stats = player.getStats();
        long cm = 0, meals = 0;
        for (ResourceLocation id : BuiltInRegistries.CUSTOM_STAT) if (id.getPath().endsWith("_one_cm")) cm += stats.getValue(Stats.CUSTOM.get(id));
        for (var item : BuiltInRegistries.ITEM) if (item.components().has(DataComponents.FOOD)) meals += stats.getValue(Stats.ITEM_USED.get(item));
        o.addProperty("distance", cm / 100);
        o.addProperty("meals", meals);
        o.addProperty("deaths", stats.getValue(Stats.CUSTOM.get(Stats.DEATHS)));
        o.addProperty("kills", stats.getValue(Stats.CUSTOM.get(Stats.MOB_KILLS)));
        send(player, "ending", o);
    }

    /** keep, free or share per settled world. */
    static Map<String, String> resolved(Map<String, String> facts) {
        Map<String, String> out = new TreeMap<>();
        facts.forEach((k, v) -> {
            if (k.endsWith(":resolution")) out.put(k.substring(0, k.indexOf(':')), v);
        });
        return out;
    }

    /** Prologue 0, then I to IV. Two settled worlds of an act open the next one. */
    public static int act(Map<String, String> facts) {
        var done = resolved(facts).keySet();
        if (done.contains("false_heaven") || facts.containsKey(ENDING)) return 4;
        if (done.stream().filter(List.of("bone_orchard", "borrowed_moon", "seventh_expedition")::contains).count() >= 2) return 3;
        if (done.stream().filter(List.of("buried_sun", "last_migration", "sleeping_kingdom")::contains).count() >= 2) return 2;
        return done.contains("workshop") || done.stream().anyMatch(ns -> !ns.equals("firstmark") && !ns.equals("museum") && !ns.equals("links")) ? 1 : 0;
    }

    static JsonObject summary(MinecraftServer server) {
        Map<String, String> facts = Facts.all(server);
        JsonObject o = new JsonObject(), worlds = new JsonObject();
        resolved(facts).forEach(worlds::addProperty);
        o.addProperty("act", act(facts));
        o.add("resolved", worlds);
        o.addProperty("ending", facts.getOrDefault(ENDING, ""));
        o.addProperty("ticks", server.overworld().getGameTime());
        String quest = "";
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            for (var q : Content.all("quests").values()) {
                String state = Facts.questState.apply(p, q.get("id").getAsString());
                if (quest.isEmpty() && Content.str(q, "cat", "").equals("main") && (state.equals("active") || state.startsWith("step:"))) quest = Content.str(q, "name", "");
            }
        }
        o.addProperty("quest", quest);
        return o;
    }

    private static void writeSummary(MinecraftServer server) {
        Path file = server.getWorldPath(LevelResource.ROOT).resolve(SUMMARY);
        try {
            Files.writeString(file, summary(server).toString());
        } catch (Exception e) {
            Worldkeepers.LOG.warn("No summary for the title screen: {}", e.toString());
        }
    }
}
