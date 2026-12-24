package dev.worldkeepers.story;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.Accessories;
import dev.worldkeepers.core.Facts;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.core.Sched;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

import static dev.worldkeepers.core.Content.*;

/**
 * Nothing is lost for good and nobody stays stuck. Remembers every one-of-a-kind item a player has held, gives it back
 * (verb {@code lost}, a person in the Museum) and puts the open step right when a player presses "I am stuck".
 */
public final class Rescue {
    /** A world's own help with a puzzle or a scene. Returns what it did in one short sentence, or null. */
    public interface Fixer {
        String fix(ServerPlayer player, String quest, String step);
    }

    private static final String COIN = "worldkeepers:coin", STONE = "worldkeepers:return_stone";
    private static final int FEE = 10, AGAIN = 20 * 60;
    private static final Map<String, Fixer> FIXERS = new HashMap<>();
    /** Items of the story: free, and kept on death. */
    private static final Set<String> KEYS = new HashSet<>();
    /** Accessories: a small fee, so that nobody copies them. Relics are made again at the forge. */
    private static final Set<String> PRECIOUS = new HashSet<>();
    /** What gets used up is bought, made or won again. Handed out free it would never run out. */
    private static final Set<String> STOCK = new HashSet<>();
    private static final Map<UUID, Integer> ASKED = new HashMap<>();
    /** What only the answers nobody gave would have brought, listed by tools/reach.py oneway. */
    private static final List<String> SHELF = new ArrayList<>();
    private static final String KEEPER = "museum:lost_property";
    private static JsonArray ownShop;

    private Rescue() {}

    /** Called from the init() of a world. ns: whose quests it helps with. */
    public static void add(String ns, Fixer fixer) {
        FIXERS.put(ns, fixer);
    }

    static void init() {
        // A decorated pot swallows what one holds, and those of the story cannot be broken. Nothing of ours goes in.
        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((who, level, hand, hit) -> level.getBlockState(hit.getBlockPos()).is(net.minecraft.world.level.block.Blocks.DECORATED_POT)
            && !who.getItemInHand(hand).isEmpty() && !net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(who.getItemInHand(hand).getItem()).getNamespace().equals("minecraft")
            ? net.minecraft.world.InteractionResult.FAIL : net.minecraft.world.InteractionResult.PASS);
        Hooks.doer("lost", (p, arg) -> lost(p));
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

    /** Places in the valley where no monsters come up, and the lit spot in each where one wakes. */
    private static final Map<String, String> HAVENS = Map.of("firstmark:old_waystation", "point:firstmark:old_waystation", "firstmark:reed_crossing", "point:firstmark:crossing",
            "firstmark:nethercote", "point:firstmark:nethercote_green");

    /** Where somebody without a bed wakes: in the valley the nearest haven they have come by, if the city is not nearer, elsewhere the arrival. */
    public static String wake(ServerPlayer old, String ns) {
        if (!ns.equals("firstmark") || !Worldkeepers.ns(old.level()).equals(ns)) return ns;
        CompoundTag seen = Keeper.of(old).sub("seen"), by = Keeper.of(old).sub("havens");
        return WorldSystem.sites(old.server, ns).stream().filter(s -> s.id().equals("firstmark:city") || HAVENS.containsKey(s.id()) && (by.getBoolean(s.id()) || seen.getBoolean("site:" + s.id())))
                .min(Comparator.comparingDouble(s -> s.center().distSqr(old.blockPosition()))).map(s -> HAVENS.getOrDefault(s.id(), ns)).orElse(ns);
    }

    static void index() {
        KEYS.clear();
        PRECIOUS.clear();
        all("items").forEach((id, i) -> {
            if (Set.of("key", "curio", "letter", "tool").contains(str(i, "kind", "")) && !id.equals(COIN)) KEYS.add(id);
        });
        PRECIOUS.addAll(all("accessories").keySet());
        Set<String> made = new HashSet<>();
        each("recipes", (ns, r) -> made.add(str(r, "out", "")));
        STOCK.clear();
        all("items").forEach((id, i) -> {
            int stack = integer(i, "stack", 64);
            if (stack > 1 && (id.startsWith("pantry:") || stack < 64 && !str(i, "kind", "").equals("key") || made.contains(id))) STOCK.add(id);
        });
        SHELF.clear();
        try (var in = Rescue.class.getResourceAsStream("/wk_shelf.json")) {
            if (in != null) JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray().forEach(id -> SHELF.add(id.getAsString()));
        } catch (IOException e) {
            Worldkeepers.LOG.error("wk_shelf.json", e);
        }
        if (ownShop == null && get("npcs", KEEPER) != null) ownShop = list(get("npcs", KEEPER), "shop").deepCopy();
    }

    /** After the end the things of the other answers stand on Mr. Ollerton's shelf, so nothing is out of reach for good. */
    static void shelf(MinecraftServer server) {
        JsonObject man = get("npcs", KEEPER);
        if (man == null || ownShop == null) return;
        JsonArray shop = ownShop.deepCopy();
        if (!Facts.get(server, "empty_throne:ending").equals(Facts.UNKNOWN)) for (String id : SHELF) {
            JsonArray trade = new JsonArray();
            trade.add(COIN + "*" + FEE);
            if (!StorySystem.known(id)) continue;
            trade.add(id + (StorySystem.stack(id).getItem() instanceof BlockItem ? "*16" : "*1"));
            shop.add(trade);
        }
        man.add("shop", shop);
    }

    // ------------------------------------------------------------ what was held

    private static String id(ItemStack s) {
        return BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
    }

    /** From now on this item can be asked for. */
    static void held(ServerPlayer p, ItemStack s) {
        String id = id(s);
        if (s.isEmpty() || STOCK.contains(id) || !KEYS.contains(id) && !PRECIOUS.contains(id)) return;
        CompoundTag had = Keeper.of(p).sub("had");
        if (!had.contains(id)) had.putBoolean(id, true);
        if (Save.of(p.server).had.add(id)) Save.of(p.server).setDirty();
    }

    /** Handed over on purpose. */
    static void parted(ServerPlayer p, String id) {
        if (StorySystem.count(p, id) > 0) return;
        Keeper.of(p).sub("had").remove(id);
        Papers.gone(p, id);
    }

    /** Once a second. */
    static void second(ServerPlayer p) {
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (!inv.getItem(i).isEmpty()) held(p, inv.getItem(i));
        if (p.isAlive()) restore(p);
        Papers.second(p);
        // The first road leads by a few steps beside the waystation, so walking by is enough.
        WorldSystem.Site by = WorldSystem.siteAt(p.serverLevel(), p.blockPosition(), 24);
        if (by != null && HAVENS.containsKey(by.id())) Keeper.of(p).sub("havens").putBoolean(by.id(), true);
    }

    static boolean owns(ServerPlayer p, String id) {
        var item = BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(id));
        if (StorySystem.count(p, id) > 0 || p.getEnderChestInventory().countItem(item) > 0 || p.containerMenu.getCarried().is(item)) return true;
        if (Accessories.stacks(p).stream().anyMatch(s -> s.is(item))) return true;
        // Waiting for a respawn or for the end of a shift is not lost.
        for (ListTag waiting : List.of(Keeper.of(p).tag().getList("kept", Tag.TAG_COMPOUND), Keeper.of(p).sub("night").getList("later", Tag.TAG_COMPOUND)))
            for (Tag t : waiting) if (((CompoundTag) t).getString("id").equals(id)) return true;
        return false;
    }

    /** What this player held once, or what somebody in this save held and an open step asks for, and has no more. */
    static List<String> missing(ServerPlayer p) {
        Set<String> out = new LinkedHashSet<>();
        needed(p, null).forEach((id, n) -> out.add(id));
        for (String id : new TreeSet<>(Keeper.of(p).sub("had").getAllKeys())) if (StorySystem.known(id) && !owns(p, id)) out.add(id);
        return List.copyOf(out);
    }

    /** A thing of the story that is not used up and made again. */
    static boolean unique(String id) {
        return KEYS.contains(id) && !STOCK.contains(id);
    }

    static int missing(ServerPlayer p, Shares.Need need) {
        return need.n() == 1 && owns(p, need.item()) ? 0 : need.n() - StorySystem.count(p, need.item()) - p.getEnderChestInventory().countItem(StorySystem.stack(need.item()).getItem());
    }

    /** One-of-a-kind items that open steps ask for and this player has not. quest null: all quests. */
    private static Map<String, Integer> needed(ServerPlayer p, String quest) {
        Map<String, Integer> out = new LinkedHashMap<>();
        Save save = Save.of(p.server);
        save.quests.forEach((q, state) -> {
            if (quest != null && !quest.equals(q)) return;
            for (JsonObject s : Quests.open(get("quests", q), state)) {
                for (Shares.Need n : Shares.needs(q, s)) if ((Shares.known(save, n) || save.had.contains(n.item())) && missing(p, n) > 0) out.merge(n.item(), missing(p, n), Math::max);
                // What the step is done with, once this player has held it.
                String part = str(s, "part", "");
                if (!part.isEmpty() && Keeper.of(p).sub("had").contains(part) && !owns(p, part)) out.merge(part, 1, Math::max);
            }
        });
        return out;
    }

    /** The lost property office. Returns what came back. */
    public static List<String> lost(ServerPlayer p) {
        Map<String, Integer> need = needed(p, null);
        List<String> back = new ArrayList<>(), wait = new ArrayList<>();
        for (String id : missing(p)) {
            if (PRECIOUS.contains(id)) {
                if (StorySystem.count(p, COIN) < FEE) {
                    wait.add(name(id));
                    continue;
                }
                StorySystem.take(p, COIN, FEE);
            }
            StorySystem.give(p, StorySystem.stack(id + "*" + need.getOrDefault(id, 1)));
            back.add(id);
        }
        String text = back.isEmpty() ? "" : "Back again: " + String.join(", ", back.stream().map(Rescue::name).toList()) + ".";
        if (!wait.isEmpty()) text += (text.isEmpty() ? "" : " ") + "Still on the shelf: " + String.join(", ", wait) + ". Storage is " + FEE + " coins each.";
        StorySystem.toast(p, "late", "Lost and found", text.isEmpty() ? "Nothing here is yours. You are more careful than most." : text, back);
        return back;
    }

    private static String name(String id) {
        return StorySystem.stack(id).getHoverName().getString();
    }

    // ------------------------------------------------------------ death

    /** Before a bag is emptied by death: things of the story stay with their owner. */
    public static void die(ServerPlayer p) {
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.isEmpty() || !KEYS.contains(id(s))) continue;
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

    /**
     * Looks at the followed quest, puts right what is missing and says what it did and where to go.
     * Asked again within a minute it takes the player to the place of the step.
     */
    public static List<String> stuck(ServerPlayer p) {
        List<String> said = new ArrayList<>();
        if (!p.isAlive() || p.isSpectator()) return said;
        MinecraftServer server = p.server;
        if (p.isInWall()) {
            WorldSystem.warp(p, p.serverLevel(), p.blockPosition());
            said.add("You were inside a wall. Not any more.");
        }
        Save save = Save.of(server);
        String quest = Keeper.of(p).tag().getString("tracked");
        if (!save.quests.containsKey(quest) || save.quests.get(quest).done) quest = open(p, save);
        if (quest == null) {
            said.add(next(p));
            return answer(p, "Nothing is open", said, null);
        }
        Quests.check(server, p);
        Quests.track(p, quest);
        JsonObject json = get("quests", quest);
        needed(p, quest).forEach((id, n) -> {
            StorySystem.give(p, StorySystem.stack(id + "*" + n));
            said.add("You had lost " + name(id) + ". Here it is.");
        });
        if (!owns(p, STONE) && StorySystem.known(STONE)) {
            StorySystem.give(p, StorySystem.stack(STONE));
            said.add("And a new return stone.");
        }
        String target = null;
        for (JsonObject step : Quests.open(json, save.quests.get(quest))) {
            String sid = str(step, "id", ""), pin = Quests.pin(p, quest, step);
            Fixer world = FIXERS.get(quest.substring(0, quest.indexOf(':')));
            String did = world == null ? null : world.fix(p, quest, sid);
            if (did == null) did = fix(p, step);
            if (did != null) said.add(did);
            if (target == null && !pin.isEmpty() && Quests.where(server, pin) != null) target = pin;
        }
        Quests.check(server, p);
        if (save.quests.get(quest).done || target == null) return answer(p, str(json, "name", quest), said, null);
        Integer last = ASKED.get(p.getUUID());
        if (last != null && server.getTickCount() - last < AGAIN && open(server, target)) {
            ASKED.remove(p.getUUID());
            GlobalPos home = MobSystem.home(server, target);
            if (home == null) WorldSystem.warp(p, target);
            else WorldSystem.warp(p, server.getLevel(home.dimension()), home.pos());
            said.add("This way.");
        } else {
            ASKED.put(p.getUUID(), server.getTickCount());
            said.add(way(p, target) + " Ask again within a minute and you are taken there.");
        }
        return answer(p, str(json, "name", quest), said, target);
    }

    private static List<String> answer(ServerPlayer p, String title, List<String> said, String target) {
        if (said.isEmpty()) said.add("Nothing is broken here. Read the step again, slowly.");
        StorySystem.toast(p, "late", title, String.join(" ", said), List.of());
        return said;
    }

    /** A main quest before all others. */
    static String open(ServerPlayer p, Save save) {
        String any = null;
        for (var e : save.quests.entrySet()) {
            JsonObject json = get("quests", e.getKey());
            if (json == null || e.getValue().done) continue;
            if (str(json, "cat", "").equals("main")) return e.getKey();
            if (any == null) any = e.getKey();
        }
        return any;
    }

    /** Somebody who has something new for this player, the main story first. */
    private static String next(ServerPlayer p) {
        String who = null;
        for (var e : all("quests").entrySet()) {
            String giver = str(e.getValue(), "giver", "");
            if (giver.isEmpty() || !Quests.state(p, e.getKey()).equals("new") || !open(p.server, giver) || Quests.gone(p.server, giver)) continue;
            boolean main = str(e.getValue(), "cat", "").equals("main");
            if (who == null || main) who = giver;
            if (main) break;
        }
        return who == null ? "Nobody is waiting for you. Go and see something." : str(get("npcs", who), "name", who) + " has something for you. " + way(p, who);
    }

    private static boolean open(MinecraftServer server, String id) {
        String ns = id.substring(0, id.indexOf(':'));
        return ns.equals("firstmark") || ns.equals("links") || Facts.get(server, ns + ":gate").equals("open");
    }

    /** "Stoke, 120 blocks north-east" or the world it lies in. */
    private static String way(ServerPlayer p, String id) {
        GlobalPos at = Quests.where(p.server, id);
        return at == null ? "" : way(p, at);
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
        return (kept ? "You still have your things. This is where you fell: " : "What you carried lies where you fell. ") + way(p, at);
    }

    /** What the engine can repair by itself for one step. */
    private static String fix(ServerPlayer p, JsonObject step) {
        Quests.Goal g = Quests.goal(step);
        switch (g.kind()) {
            case "talk", "bring" -> {
                String who = g.kind().equals("talk") ? g.id() : g.extra();
                if (appear(p, who, false)) return str(get("npcs", who), "name", who) + " had wandered off and is back.";
            }
            case "boss" -> {
                if (appear(p, g.id(), true)) return str(get("mobs", g.id()), "name", g.id()) + " is up again.";
            }
            case "visit" -> {
                WorldSystem.Site site = WorldSystem.site(p.server, g.id());
                BlockPos at = WorldSystem.find(p.server, g.id()), me = p.blockPosition();
                if (at == null || Worldkeepers.dimension(g.id().split(":")[0]) != p.level().dimension()) return null;
                boolean here = site != null && site.box() != null ? site.box().inflatedBy(24).isInside(me) : Math.abs(at.getX() - me.getX()) < 20 && Math.abs(at.getZ() - me.getZ()) < 20 && Math.abs(at.getY() - me.getY()) < 24;
                if (!here) return null;
                Hooks.signal(p, "visit:" + g.id());
                return "Close enough. That counts.";
            }
            default -> {
                String who = str(step, "pin", "");
                if (get("npcs", who) != null && appear(p, who, false)) return str(get("npcs", who), "name", who) + " had wandered off and is back.";
            }
        }
        return null;
    }

    /** Puts somebody back whose place is near, loaded and empty. */
    private static boolean appear(ServerPlayer p, String who, boolean boss) {
        GlobalPos at = Quests.where(p.server, who);
        ServerLevel level = p.serverLevel();
        if (at == null || at.dimension() != level.dimension() || !at.pos().closerThan(p.blockPosition(), 48) || !level.isLoaded(at.pos())) return false;
        for (ServerLevel l : p.server.getAllLevels()) if (MobSystem.find(l, who) != null) return false;
        if (boss) MobSystem.wake(p, who);
        else if (Quests.gone(p.server, who)) return false;
        else MobSystem.place(level, who, at.pos());
        return true;
    }

    static void clear() {
        ASKED.clear();
    }
}
