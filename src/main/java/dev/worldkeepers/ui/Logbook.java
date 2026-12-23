package dev.worldkeepers.ui;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.mob.Difficulty;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.player.Inventory;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** What the logbook counts: "kills" per creature and "own" for gear that was ever in the bag. Also the feats that belong to no single world. */
final class Logbook {
    private static final class Bout {
        final String boss;
        final long since;
        boolean clean = true;

        Bout(String boss, long since) {
            this.boss = boss;
            this.since = since;
        }
    }

    private static final String NS = Worldkeepers.ID + ":";
    private static final Map<UUID, Bout> BOUTS = new HashMap<>();
    private static final Set<String> GEAR = new HashSet<>(), RELICS = new HashSet<>();
    /** Counted something since the last sync. */
    private static final Set<UUID> DIRTY = new HashSet<>();

    private Logbook() {}

    static void init() {
        Content.each("families", (ns, f) -> Content.objects(f, "weapons").forEach(w -> {
            GEAR.add(Content.str(w, "item", ""));
            if (f.has("relic")) RELICS.add(Content.str(w, "item", ""));
        }));
        Content.each("armours", (ns, a) -> Content.obj(a, "items").entrySet().forEach(w -> w.getValue().getAsJsonObject().entrySet().forEach(e -> GEAR.add(e.getValue().getAsString()))));
        Content.each("accessories", (ns, a) -> GEAR.add(Content.str(a, "id", "")));
        Content.objects(Content.file("toolbox"), "items").forEach(i -> GEAR.add(Content.str(i, "id", "")));
        Hooks.onSignal(Logbook::signal);
        ServerLivingEntityEvents.AFTER_DAMAGE.register((e, source, base, taken, blocked) -> {
            if (e instanceof ServerPlayer p && taken > 0 && !blocked && BOUTS.containsKey(p.getUUID())) BOUTS.get(p.getUUID()).clean = false;
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> BOUTS.remove(handler.player.getUUID()));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer p : List.copyOf(server.getPlayerList().getPlayers())) {
                int beat = p.tickCount + p.getId();
                if (beat % 20 == 3) gear(p);
                if (beat % 100 == 13) standing(p);
            }
        });
    }

    private static CompoundTag log(ServerPlayer p, String key) {
        CompoundTag log = Keeper.of(p).sub("log");
        if (!log.contains(key, 10)) log.put(key, new CompoundTag());
        return log.getCompound(key);
    }

    /** Package-visible for the test. */
    static void gear(ServerPlayer p) {
        CompoundTag own = log(p, "own");
        Inventory bag = p.getInventory();
        boolean news = DIRTY.remove(p.getUUID());
        for (int i = 0; i < bag.getContainerSize(); i++) {
            if (bag.getItem(i).isEmpty()) continue;
            String id = BuiltInRegistries.ITEM.getKey(bag.getItem(i).getItem()).toString();
            if (!GEAR.contains(id) || own.contains(id)) continue;
            own.putBoolean(id, true);
            news = true;
        }
        if (news) Keeper.of(p).sync();
    }

    private static void signal(ServerPlayer p, String id, int n) {
        if (id.startsWith("fight:")) BOUTS.put(p.getUUID(), new Bout(id.substring(6), p.level().getGameTime()));
        else if (id.startsWith("boss:")) won(p, id.substring(5));
        else if (id.startsWith("kill:") && !id.startsWith("kill:minecraft:")) {
            CompoundTag kills = log(p, "kills");
            kills.putInt(id.substring(5), kills.getInt(id.substring(5)) + n);
            Feats.count(p, NS + "pest_control", n);
            Feats.count(p, NS + "nobody_left", n);
            DIRTY.add(p.getUUID());
        } else if (id.startsWith("encore:")) {
            Feats.count(p, NS + "again_louder", 1);
            Feats.count(p, NS + "standing_ovation", 1);
        } else if (id.equals("elite")) Feats.count(p, NS + "name_taker", n);
        else if (id.equals("thief")) Feats.count(p, NS + "stop_thief", n);
        else if (id.equals("ride:walljump")) Feats.count(p, NS + "stairs_are_slow", n);
        else if (id.equals("ride:updraft")) Feats.count(p, NS + "free_heating", n);
        else if (id.startsWith("record:")) Feats.reach(p, NS + "own_handwriting", Keeper.of(p).sub("records").size());
    }

    private static void won(ServerPlayer p, String boss) {
        Bout b = BOUTS.remove(p.getUUID());
        boolean great = Content.str(Content.get("mobs", boss) == null ? new JsonObject() : Content.get("mobs", boss), "kind", "").equals("boss");
        if (b != null && b.boss.equals(boss)) {
            if (b.clean) Feats.earn(p, NS + "not_a_scratch");
            if (great && p.level().getGameTime() - b.since < 20 * 60) Feats.earn(p, NS + "places_to_be");
        }
        if (great && Difficulty.of(p.server) == Difficulty.MERCILESS) Feats.count(p, NS + "no_mercy_asked", 1);
        if (great && p.getHealth() <= 2) Feats.earn(p, NS + "half_a_heart");
        if (great && p.getArmorValue() == 0) Feats.earn(p, NS + "dressed_down");
    }

    /** Feats that are a sum of what the character already knows. */
    static void standing(ServerPlayer p) {
        Keeper k = Keeper.of(p);
        Feats.reach(p, NS + "good_boots", k.sub("ui_found").size());
        Feats.reach(p, NS + "better_boots", k.sub("ui_found").size());
        Feats.reach(p, NS + "all_doors", k.sub("ui_worlds").size());
        int people = 0;
        for (String id : k.sub("met").getAllKeys()) if (Content.get("npcs", id) != null) people++;
        Feats.reach(p, NS + "good_with_names", people);
        Feats.reach(p, NS + "bestiary", k.sub("ui_seen").size());
        Feats.reach(p, NS + "great_and_down", k.sub("bosses").size());
        Feats.reach(p, NS + "nothing_left_standing", k.sub("bosses").size());
        CompoundTag own = log(p, "own");
        int relics = (int) RELICS.stream().filter(own::contains).count();
        Feats.reach(p, NS + "odd_collection", relics);
        Feats.reach(p, NS + "needs_a_bigger_wall", relics);
        Feats.reach(p, NS + "walks_it_off", p.getStats().getValue(Stats.CUSTOM.get(Stats.DEATHS)));
        Map<String, Integer> choices = new HashMap<>();
        for (String ns : Content.namespaces()) choices.merge(Facts.get(p.server, ns + ":resolution"), 1, Integer::sum);
        Feats.reach(p, NS + "hold_on", choices.getOrDefault("keep", 0));
        Feats.reach(p, NS + "let_go", choices.getOrDefault("free", 0));
        Feats.reach(p, NS + "go_halves", choices.getOrDefault("share", 0));
    }
}
