package dev.worldkeepers.story;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.portal.Portals;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;

import java.util.*;

import static dev.worldkeepers.core.Content.*;

/** Nobody stays stuck: the button "I am stuck", where one wakes, and keys that stay with their owner after a death. */
public final class Rescue {
    /** A world's own help with a puzzle or a scene. Returns what it did in one short sentence, or null. */
    public interface Fixer {
        String fix(ServerPlayer player, String quest, String step);
    }

    private static final int AGAIN = 20 * 60;
    private static final Map<String, Fixer> FIXERS = new HashMap<>();
    /** Keys, and what calls a boss: kept on death. */
    private static final Set<String> KEYS = new HashSet<>();
    private static final Map<UUID, Integer> ASKED = new HashMap<>();

    private Rescue() {}

    /** Called from the init() of a world. ns: whose quests it helps with. */
    public static void add(String ns, Fixer fixer) {
        FIXERS.put(ns, fixer);
    }

    static void init() {
        ServerPlayerEvents.AFTER_RESPAWN.register((old, now, alive) -> {
            restore(now);
            if (!alive) up(now, 60);
        });
    }

    /** Says where the things lie, seen from where one wakes: not before the way there is over, which takes long on a slow computer. */
    private static void up(ServerPlayer p, int ticks) {
        Sched.in(ticks, () -> {
            if (!p.isAlive() || p.hasDisconnected()) return;
            if (WorldSystem.travels(p)) {
                up(p, 20);
                return;
            }
            String text = fell(p);
            if (!text.isEmpty()) StorySystem.toast(p, "late", "Up again", text, List.of());
        });
    }

    /** Where somebody without a bed wakes: where one arrives in this world. */
    public static String wake(ServerPlayer old, String ns) {
        return ns;
    }

    static void index() {
        KEYS.clear();
        all("items").forEach((id, i) -> {
            if (str(i, "kind", "").equals("key")) KEYS.add(id);
        });
        for (String part : List.of("worlds", "gates")) Design.section(part).entrySet().forEach(w -> objects(w.getValue().getAsJsonObject(), "items").forEach(i -> {
            if (Set.of("key", "summon").contains(str(i, "type", ""))) KEYS.add(str(i, "id", ""));
        }));
    }

    /** Once a second. */
    static void second(ServerPlayer p) {
        if (p.isAlive()) restore(p);
    }

    // ------------------------------------------------------------ death

    /** Before a bag is emptied by death: keys stay with their owner. */
    public static void die(ServerPlayer p) {
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.isEmpty() || !KEYS.contains(BuiltInRegistries.ITEM.getKey(s.getItem()).toString())) continue;
            later(p, s);
            inv.setItem(i, ItemStack.EMPTY);
        }
    }

    /** A gift for somebody who is dead right now. The whole stack is kept, with all that was done to it. */
    static void later(ServerPlayer p, ItemStack s) {
        if (s.isEmpty()) return;
        ListTag kept = Keeper.of(p).tag().getList("kept", Tag.TAG_COMPOUND);
        for (ItemStack rest = s.copy(); !rest.isEmpty(); ) kept.add(rest.split(rest.getMaxStackSize()).save(p.registryAccess()));
        Keeper.of(p).tag().put("kept", kept);
    }

    private static void restore(ServerPlayer p) {
        CompoundTag tag = Keeper.of(p).tag();
        if (!tag.contains("kept")) return;
        ListTag kept = tag.getList("kept", Tag.TAG_COMPOUND);
        tag.remove("kept");
        kept.forEach(t -> StorySystem.give(p, ItemStack.parseOptional(p.registryAccess(), (CompoundTag) t)));
    }

    // ------------------------------------------------------------ "I am stuck"

    /** Says where the followed quest goes on and puts people back who are missing. Asked again within a minute it takes the player there. */
    public static List<String> stuck(ServerPlayer p) {
        List<String> said = new ArrayList<>();
        if (!p.isAlive() || p.isSpectator()) return said;
        if (p.isInWall()) {
            WorldSystem.warp(p, p.serverLevel(), p.blockPosition());
            said.add("You were inside a wall. Not any more.");
        }
        Quests.check(p.server);
        Quests.follow(p);
        String followed = Keeper.of(p).tag().getString("tracked"), next = followed.equals(Quests.NONE) ? Quests.next(p) : followed;
        JsonObject json = next == null ? null : get("quests", next);
        if (json == null) return answer(p, "Nothing is open", said);
        Save.Quest q = Quests.get(p, json);
        List<JsonObject> left = q == null ? List.of() : Quests.left(json, q);
        String id = str(json, "id", ""), giver = str(json, "giver", "");
        Ways.Way way = left.isEmpty() ? null : Ways.of(p, json, left.getFirst());
        Fixer world = FIXERS.get(Quests.world(json));
        String did = world == null || left.isEmpty() ? null : world.fix(p, id, str(left.getFirst(), "id", ""));
        if (did == null && appear(p, giver)) did = str(get("npcs", giver), "name", giver) + " had wandered off and is back.";
        if (did != null) said.add(did);
        said.add(left.isEmpty() ? str(get("npcs", giver), "name", giver) + " has something new for you." : Summons.text(p, left.getFirst()));
        if (way != null && !way.line().isEmpty()) said.add(way.line());
        GlobalPos at = way == null ? Quests.where(p, giver) : way.at();
        if (at == null) return answer(p, str(json, "name", id), said);
        Integer last = ASKED.get(p.getUUID());
        String ns = Quests.world(json);
        ServerLevel level = p.server.getLevel(at.dimension());
        if (last != null && p.server.getTickCount() - last < AGAIN && level != null && (ns.equals("firstmark") || Portals.been(p, ns))) {
            ASKED.remove(p.getUUID());
            WorldSystem.warp(p, level, at.pos());
            said.add("This way.");
        } else {
            ASKED.put(p.getUUID(), p.server.getTickCount());
            said.add(way(p, at) + " Ask again within a minute to be taken there.");
        }
        return answer(p, str(json, "name", id), said);
    }

    private static List<String> answer(ServerPlayer p, String title, List<String> said) {
        if (said.isEmpty()) said.add("No one is waiting for you. Look at your map.");
        StorySystem.toast(p, "late", title, String.join(" ", said), List.of());
        return said;
    }

    private static String way(ServerPlayer p, GlobalPos at) {
        ServerLevel there = p.server.getLevel(at.dimension());
        if (there != p.level()) return "It is in " + (there == null ? "another world" : str(world(Worldkeepers.ns(there)), "name", "another world")) + ".";
        BlockPos to = at.pos(), me = p.blockPosition();
        int dx = to.getX() - me.getX(), dz = to.getZ() - me.getZ(), dy = to.getY() - me.getY();
        // Where a world lies twice, side by side, the way is within the half in which the player is.
        int half = WorldSystem.mirror(Worldkeepers.ns(p.level()));
        if (half > 0 && to.getX() > half / 2 != me.getX() > half / 2) dx += dx < 0 ? half : -half;
        long far = Math.round(Math.sqrt((double) dx * dx + (double) dz * dz));
        String[] names = {"south", "south-west", "west", "north-west", "north", "north-east", "east", "south-east"};
        String dir = names[Math.floorMod(Math.round(Math.atan2(-dx, dz) / Math.PI * 4), 8)];
        String high = Math.abs(dy) < 8 ? "" : dy > 0 ? ", " + dy + " up" : ", " + -dy + " down";
        return far < 12 ? "It is right here" + high + "." : "It is " + far + " blocks " + dir + high + ".";
    }

    /** Where this player died last, seen from here. */
    static String fell(ServerPlayer p) {
        GlobalPos at = p.getLastDeathLocation().orElse(null);
        if (at == null) return "";
        boolean kept = p.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY);
        return (kept ? "You kept your items. The place where you died: " : "What you carried lies where you fell. ") + way(p, at);
    }

    /** Puts somebody back whose place is near, loaded and empty. */
    private static boolean appear(ServerPlayer p, String who) {
        GlobalPos at = Quests.where(p, who);
        ServerLevel level = p.serverLevel();
        if (at == null || at.dimension() != level.dimension() || !at.pos().closerThan(p.blockPosition(), 48) || !level.isLoaded(at.pos())) return false;
        for (ServerLevel l : p.server.getAllLevels()) if (MobSystem.find(l, who) != null) return false;
        MobSystem.place(level, who, at.pos());
        return true;
    }

    static void clear() {
        ASKED.clear();
        Ways.clear();
    }
}
