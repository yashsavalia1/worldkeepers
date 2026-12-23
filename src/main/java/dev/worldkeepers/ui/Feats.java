package dev.worldkeepers.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Feats, titles and best lists. Saved with the character: "feats" id to progress, "records" id to value, "title" the feat whose title is worn. */
public final class Feats {
    /** Who wears which title right now, on the server and on every client. */
    public static final Map<UUID, String> WORN = new ConcurrentHashMap<>();

    private Feats() {}

    static void init() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            wearing(handler.player);
            tellTitles(server);
            UiSystem.send(handler.player, "boards", Boards.of(server).json());
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> WORN.remove(handler.player.getUUID()));
    }

    // ---------------------------------------------------------------- feats

    public static void earn(ServerPlayer p, String id) {
        reach(p, id, Integer.MAX_VALUE);
    }

    /** True the moment it is complete. */
    public static boolean count(ServerPlayer p, String id, int more) {
        return reach(p, id, Keeper.of(p).sub("feats").getInt(id) + more);
    }

    /** Raises the progress to value, never lowers it. True the moment it is complete. */
    public static boolean reach(ServerPlayer p, String id, int value) {
        JsonObject f = Content.get("feats", id);
        if (f == null) return false;
        CompoundTag t = Keeper.of(p).sub("feats");
        int need = Content.integer(f, "count", 1), had = t.getInt(id), now = Math.min(need, value);
        if (had >= need || now <= had) return false;
        t.putInt(id, now);
        Keeper.of(p).sync();
        if (now < need) {
            int close = close(need);
            if (had < close && now >= close && !Content.flag(f, "secret", false)) UiSystem.send(p, "near", news(id, f, now, need));
            return false;
        }
        UiSystem.send(p, "feat", news(id, f, now, need));
        Fx.near(p.serverLevel(), p.position(), 32, new dev.worldkeepers.core.Net.Popup(p.position().add(0, p.getBbHeight() + .6, 0), Content.str(f, "name", ""), 0xF2C14E, .8f));
        p.serverLevel().sendParticles(ParticleTypes.WAX_ON, p.getX(), p.getY() + 1, p.getZ(), 24, .5, .7, .5, 2);
        for (ServerPlayer o : p.server.getPlayerList().getPlayers()) if (o != p) o.sendSystemMessage(Component.literal(p.getGameProfile().getName() + ": " + Content.str(f, "name", "")).withColor(0xF2C14E));
        Hooks.signal(p, "feat:" + id);
        return true;
    }

    /** From here on it is nearly there. Small counts have no such moment. */
    public static int close(int need) {
        return need < 4 ? need : (int) Math.ceil(need * .8);
    }

    private static JsonObject news(String id, JsonObject f, int have, int need) {
        JsonObject o = new JsonObject();
        o.addProperty("id", id);
        o.addProperty("name", Content.str(f, "name", ""));
        o.addProperty("how", Content.str(f, "how", ""));
        o.addProperty("title", Content.str(f, "title", ""));
        o.addProperty("have", have);
        o.addProperty("need", need);
        return o;
    }

    public static boolean has(ServerPlayer p, String id) {
        JsonObject f = Content.get("feats", id);
        return f != null && Keeper.of(p).sub("feats").getInt(id) >= Content.integer(f, "count", 1);
    }

    // ---------------------------------------------------------------- titles

    /** feat: whose title to wear, empty for none. */
    static void wear(ServerPlayer p, String feat) {
        if (!feat.isEmpty() && (!has(p, feat) || Content.str(Content.get("feats", feat), "title", "").isEmpty())) return;
        Keeper.of(p).tag().putString("title", feat);
        Keeper.of(p).sync();
        wearing(p);
        tellTitles(p.server);
    }

    private static void wearing(ServerPlayer p) {
        String id = Keeper.of(p).tag().getString("title"), title = id.isEmpty() || !has(p, id) ? "" : Content.str(Content.get("feats", id), "title", "");
        if (title.isEmpty()) WORN.remove(p.getUUID());
        else WORN.put(p.getUUID(), title);
    }

    private static void tellTitles(MinecraftServer server) {
        JsonObject o = new JsonObject();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) o.addProperty(p.getUUID().toString(), WORN.getOrDefault(p.getUUID(), ""));
        for (ServerPlayer p : server.getPlayerList().getPlayers()) UiSystem.send(p, "titles", o);
    }

    /** " the Unburnt" or ", Keeper of the Kettle", empty without a title. */
    public static String behind(UUID player) {
        String t = WORN.getOrDefault(player, "");
        return t.isEmpty() ? "" : t.startsWith("the ") || t.startsWith("of ") ? " " + t : ", " + t;
    }

    // ---------------------------------------------------------------- records

    /** True if it is a new best. */
    public static boolean record(ServerPlayer p, String id, double value) {
        JsonObject r = Content.get("records", id);
        CompoundTag t = Keeper.of(p).sub("records");
        boolean low = r != null && Content.flag(r, "low", false), first = !t.contains(id), best = first || (low ? value < t.getDouble(id) : value > t.getDouble(id));
        if (!best) return false;
        double old = t.getDouble(id);
        t.putDouble(id, value);
        Keeper.of(p).sync();
        if (r == null) return true;
        Boards b = Boards.of(p.server);
        int place = b.enter(id, p, value, low);
        JsonObject o = new JsonObject();
        o.addProperty("name", Content.str(r, "name", ""));
        o.addProperty("value", format(r, value));
        o.addProperty("old", first ? "" : format(r, old));
        o.addProperty("place", place);
        UiSystem.send(p, "record", o);
        JsonObject all = b.json();
        for (ServerPlayer q : p.server.getPlayerList().getPlayers()) UiSystem.send(q, "boards", all);
        Hooks.signal(p, "record:" + id);
        return true;
    }

    /** A value the way the list writes it: "1:07.4", "42 points". */
    public static String format(JsonObject record, double v) {
        String unit = Content.str(record, "unit", "points");
        if (unit.equals("seconds")) return v >= 60 ? String.format(Locale.ROOT, "%d:%04.1f", (int) (v / 60), Math.floor(v % 60 * 10) / 10) : String.format(Locale.ROOT, "%.1f s", v);
        return (v == Math.rint(v) ? String.valueOf((long) v) : String.format(Locale.ROOT, "%.1f", v)) + " " + unit;
    }

    /** The five best of every list, one line per player. Belongs to the save. */
    static final class Boards extends SavedData {
        private record Line(UUID who, String name, double value) {}

        private final Map<String, List<Line>> lists = new java.util.TreeMap<>();

        static Boards of(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(Boards::new, Boards::read, DataFixTypes.LEVEL), Worldkeepers.ID + "_records");
        }

        private static Boards read(CompoundTag tag, HolderLookup.Provider lookup) {
            Boards b = new Boards();
            for (String id : tag.getAllKeys()) {
                CompoundTag list = tag.getCompound(id);
                List<Line> lines = new ArrayList<>();
                for (String who : list.getAllKeys()) lines.add(new Line(UUID.fromString(who), list.getCompound(who).getString("name"), list.getCompound(who).getDouble("value")));
                b.lists.put(id, lines);
                b.sort(id, Content.flag(Content.get("records", id) == null ? new JsonObject() : Content.get("records", id), "low", false));
            }
            return b;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
            lists.forEach((id, lines) -> {
                CompoundTag list = new CompoundTag();
                for (Line l : lines) {
                    CompoundTag t = new CompoundTag();
                    t.putString("name", l.name);
                    t.putDouble("value", l.value);
                    list.put(l.who.toString(), t);
                }
                tag.put(id, list);
            });
            return tag;
        }

        private void sort(String id, boolean low) {
            Comparator<Line> by = Comparator.comparingDouble(Line::value);
            lists.get(id).sort(low ? by : by.reversed());
        }

        /** The place on the list, 1 is the top. */
        int enter(String id, ServerPlayer p, double value, boolean low) {
            List<Line> lines = lists.computeIfAbsent(id, k -> new ArrayList<>());
            lines.removeIf(l -> l.who.equals(p.getUUID()));
            lines.add(new Line(p.getUUID(), p.getGameProfile().getName(), value));
            sort(id, low);
            setDirty();
            return 1 + (int) java.util.stream.IntStream.range(0, lines.size()).filter(i -> lines.get(i).who.equals(p.getUUID())).findFirst().orElse(0);
        }

        JsonObject json() {
            JsonObject o = new JsonObject();
            lists.forEach((id, lines) -> {
                JsonArray a = new JsonArray();
                for (Line l : lines.subList(0, Math.min(5, lines.size()))) {
                    JsonObject e = new JsonObject();
                    e.addProperty("name", l.name);
                    e.addProperty("value", l.value);
                    a.add(e);
                }
                o.add(id, a);
            });
            return o;
        }
    }
}
