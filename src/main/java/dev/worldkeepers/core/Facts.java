package dev.worldkeepers.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;
import java.util.function.BiFunction;

/** Named values of the save. The only thing worlds share. */
public final class Facts extends SavedData {
    public static final String UNKNOWN = "unknown";
    /** Client copy, kept in step by the server. */
    public static final Map<String, String> client = new HashMap<>();
    /** Set by the story system: (player, full quest id) gives new, locked, done or the open steps, "step:a|step:b". */
    public static BiFunction<ServerPlayer, String, String> questState = (p, q) -> "new";

    public interface Listener {
        void changed(MinecraftServer server, String key, String old, String now);
    }

    private static final List<Listener> LISTENERS = new ArrayList<>();
    private static final Factory<Facts> FACTORY = new Factory<>(Facts::new, Facts::read, null);
    private final Map<String, String> values = new TreeMap<>();

    public static void init() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> Fx.send(handler.player, new Net.FactSync(new HashMap<>(of(server).values))));
    }

    private static Facts read(CompoundTag tag, HolderLookup.Provider lookup) {
        Facts f = new Facts();
        tag.getAllKeys().forEach(k -> f.values.put(k, tag.getString(k)));
        return f;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        values.forEach(tag::putString);
        return tag;
    }

    private static Facts of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "worldkeepers_facts");
    }

    public static String get(MinecraftServer server, String key) {
        return of(server).values.getOrDefault(key, UNKNOWN);
    }

    /** The fact as a number, 0 when it was never set or is not one. */
    public static int number(MinecraftServer server, String key) {
        String s = get(server, key);
        return s.matches("-?\\d{1,9}") ? Integer.parseInt(s) : 0;
    }

    public static Map<String, String> all(MinecraftServer server) {
        return Collections.unmodifiableMap(of(server).values);
    }

    /** Setting to null or "unknown" removes the fact. */
    public static void set(MinecraftServer server, String key, String value) {
        Facts f = of(server);
        String old = get(server, key), now = value == null ? UNKNOWN : value;
        if (old.equals(now)) return;
        if (now.equals(UNKNOWN)) f.values.remove(key);
        else f.values.put(key, now);
        f.setDirty();
        Sched.save();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) Fx.send(p, new Net.FactSync(Map.of(key, now)));
        List.copyOf(LISTENERS).forEach(l -> l.changed(server, key, old, now));
    }

    public static void onChange(Listener listener) {
        LISTENERS.add(listener);
    }

    /** Every entry of a {@code when} object must hold. An empty one always does. Numbers may be compared: ">=2". */
    public static boolean test(JsonObject when, ServerPlayer player) {
        for (Map.Entry<String, JsonElement> e : when.entrySet()) {
            String key = e.getKey();
            JsonElement want = e.getValue();
            boolean ok;
            if (key.startsWith("quest:")) {
                String state = questState.apply(player, key.substring(6));
                ok = Arrays.stream(state.split("\\|")).anyMatch(one -> matches(want, one)) || state.startsWith("step:") && matches(want, "active");
            } else if (key.startsWith("item:")) {
                ok = player.getInventory().countItem(BuiltInRegistries.ITEM.get(ResourceLocation.parse(key.substring(5)))) >= want.getAsInt();
            } else if (key.equals("level")) {
                ok = Keeper.of(player).level() >= want.getAsInt();
            } else if (key.equals("class")) {
                String mine = Keeper.of(player).tag().getString("class");
                ok = matches(want, mine.isEmpty() ? UNKNOWN : mine);
            } else if (key.startsWith("flag:")) {
                ok = Keeper.of(player).flag(key.substring(5)) == want.getAsBoolean();
            } else {
                ok = matches(want, get(player.server, key));
            }
            if (!ok) return false;
        }
        return true;
    }

    /** Facts only, for places without a player. Other keys count as not met. */
    public static boolean test(JsonObject when, MinecraftServer server) {
        return when.entrySet().stream().allMatch(e -> !e.getKey().matches("(quest|item|flag):.*|level|class") && matches(e.getValue(), get(server, e.getKey())));
    }

    private static boolean matches(JsonElement want, String is) {
        if (want.isJsonArray()) {
            for (JsonElement w : want.getAsJsonArray()) if (matches(w, is)) return true;
            return false;
        }
        String w = want.getAsString();
        if (w.startsWith(">") || w.startsWith("<")) return compare(w, is);
        return w.equals("known") ? !is.equals(UNKNOWN) : w.equals(is);
    }

    /** ">=2", ">2", "<=2" or "<2" against a number. A missing fact is 0. */
    private static boolean compare(String want, String is) {
        boolean equal = want.startsWith("=", 1);
        double a = is.matches("-?\\d+(\\.\\d+)?") ? Double.parseDouble(is) : 0, b = Double.parseDouble(want.substring(equal ? 2 : 1).trim());
        return equal && a == b || (want.charAt(0) == '>' ? a > b : a < b);
    }
}
