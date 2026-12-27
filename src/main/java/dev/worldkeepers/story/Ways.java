package dev.worldkeepers.story;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.boss.Bosses;
import dev.worldkeepers.combat.Forge;
import dev.worldkeepers.combat.Sets;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.economy.Marks;
import dev.worldkeepers.economy.Shops;
import dev.worldkeepers.gear.ToolSteps;
import dev.worldkeepers.portal.Portals;
import dev.worldkeepers.world.WorldSystem;
import dev.worldkeepers.worlds.LastMigration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.util.*;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static dev.worldkeepers.core.Content.*;

/** Where an open step leads right now: to the place, the table or the machine of the next thing to do. */
public final class Ways {
    /** at: null for no marker. pin: a person, "world/place" or a point, "" for a block. label: the name of a block. line: what to do now, "" when the step says it all. */
    public record Way(GlobalPos at, String pin, String label, String line) {}

    private record Raw(String ns, JsonObject json) {}

    private record Near(int tick, GlobalPos at) {}

    /** How a recipe of the plan is made: the block it needs, and in plain words. %s: what goes in. */
    private static final Map<String, String[]> HOW = Map.ofEntries(
            how("craft", "minecraft:crafting_table", "craft it at a crafting table"), how("loose", "minecraft:crafting_table", "craft it at a crafting table"),
            how("smelt", "minecraft:furnace", "melt %s in a furnace"), how("blast", "minecraft:blast_furnace", "melt %s in a blast furnace"), how("smoke", "minecraft:smoker", "smoke %s in a smoker"),
            how("cut", "farmersdelight:cutting_board", "put %s on a Cutting Board and right-click it with a knife"), how("cook", "farmersdelight:cooking_pot", "right-click a Cooking Pot over a fire, put everything in, wait and take it out on the right"),
            how("mill", "create:millstone", "throw %s on top of a Millstone, wait, then right-click with an empty hand to take it out"), how("press", "create:mechanical_press", "lay %s on a Depot under a Mechanical Press, wait and take it back"), how("wash", "create:encased_fan", "throw %s into the wind of an Encased Fan that blows through water, wait and pick it up"),
            how("compact", "create:basin", "throw everything into a Basin under a Mechanical Press, wait, then right-click the Basin with an empty hand"), how("mix", "create:mechanical_mixer", "throw everything into a Basin under a Mechanical Mixer, wait, then right-click the Basin with an empty hand"), how("saw", "create:mechanical_saw", "throw %s onto a Mechanical Saw that points up, and pick it up beside it"),
            how("heat", "create:blaze_burner", "throw everything into a Basin between a burning Blaze Burner and a Mechanical Mixer, wait, then right-click the Basin with an empty hand"), how("superheat", "create:blaze_burner", "feed the Blaze Burner a Blaze Cake, throw everything into the Basin above it, wait, then right-click the Basin with an empty hand"),
            how("bigcraft", "create:mechanical_crafter", "right-click the front of each Mechanical Crafter with one part. It falls out when all are in"), how("drain", "create:item_drain", "right-click an Item Drain with %s. A pipe takes the liquid out"), how("fill", "create:spout", "lay %s on a Depot under a full Spout, wait and take it back. A pipe fills the Spout"),
            how("deploy", "create:deployer", "lay %s on a Depot under a Deployer and right-click its hand with the other part. Then take it off the Depot"), how("haunt", "sleeping_kingdom:dream_fire", "throw %s into the wind of a fan that blows through a Dream Fire, wait and pick it up"), how("crush", "create:crushing_wheel", "throw %s between two Crushing Wheels from above. It falls out below"),
            how("polish", "", "hold %s in one hand and Red Sand Paper in the other, then hold right-click"), how("assembly", "", "send %s past a Deployer and a Mechanical Press, a few times"));

    /** Where things come from that the plan takes for granted. */
    private static final Map<String, String> PLAIN = Map.ofEntries(
            Map.entry("minecraft:string", "from spiders and scarecrows at night"), Map.entry("minecraft:stick", "craft it from two planks"), Map.entry("minecraft:smooth_stone", "melt stone in a furnace"),
            Map.entry("minecraft:stone_bricks", "craft them from four stone"), Map.entry("minecraft:lapis_lazuli", "blue ore, mine it deep underground"), Map.entry("minecraft:gold_ingot", "melt gold ore in a furnace"),
            Map.entry("minecraft:diamond", "mine it deep in the Overworld"), Map.entry("minecraft:charcoal", "burn logs in a furnace"), Map.entry("minecraft:water_bucket", "fill a bucket with water"),
            Map.entry("minecraft:lava_bucket", "fill a bucket with lava"), Map.entry("minecraft:potato", "grow it, or find it in village fields"), Map.entry("minecraft:bone_meal", "craft it from bones"),
            Map.entry("minecraft:brown_mushroom", "pick it in dark woods and caves"), Map.entry("minecraft:calcite", "white rock, mine it anywhere in the Clock Museum"), Map.entry("minecraft:campfire", "craft it from sticks, coal and logs"),
            Map.entry("minecraft:crafting_table", "craft it from four planks"), Map.entry("minecraft:dark_oak_log", "chop dark oak trees"), Map.entry("minecraft:dirt", "dig it up anywhere in the Overworld"),
            Map.entry("minecraft:feather", "from chickens and other birds"), Map.entry("minecraft:glass_bottle", "craft it from three glass"), Map.entry("minecraft:honey_bottle", "use a glass bottle on a full beehive"),
            Map.entry("minecraft:iron_bars", "craft them from six Iron Ingots"), Map.entry("minecraft:lantern", "craft it from a torch and Iron Nuggets"), Map.entry("minecraft:red_dye", "craft it from red flowers"),
            Map.entry("minecraft:yellow_dye", "craft it from yellow flowers"), Map.entry("minecraft:sand", "dig it up at any beach in the Overworld"), Map.entry("minecraft:spruce_planks", "craft them from spruce logs"),
            Map.entry("minecraft:leather", "from cows"), Map.entry("minecraft:torch", "craft it from a stick and coal"), Map.entry("minecraft:oak_planks", "craft them from oak logs"),
            Map.entry("create:andesite_alloy", "craft it from Andesite and Iron Nuggets"), Map.entry("create:andesite_casing", "use Andesite Alloy on a log without bark"), Map.entry("create:brass_casing", "use a Brass Ingot on a log without bark"),
            Map.entry("create:copper_casing", "use a Copper Ingot on a log without bark"), Map.entry("create:brass_hand", "craft it from Andesite Alloy and Brass Sheets"), Map.entry("create:cogwheel", "craft it from a Shaft and planks"),
            Map.entry("create:large_cogwheel", "craft it from a Shaft and two planks"), Map.entry("create:electron_tube", "craft it from Polished Rose Quartz and an Iron Sheet"), Map.entry("create:fluid_pipe", "craft it from Copper Sheets and a Copper Ingot"),
            Map.entry("create:honey", "drain Honey Bottles on an Item Drain"), Map.entry("create:iron_sheet", "put an Iron Ingot under a Mechanical Press"), Map.entry("create:shaft", "craft it from two Andesite Alloy"),
            Map.entry("create:whisk", "craft it from Andesite Alloy and Iron Sheets"), Map.entry("farmersdelight:milk_bottle", "use a glass bottle on a cow"), Map.entry("farmersdelight:onion", "wild onions grow in the Overworld, plant them at home"),
            Map.entry("farmersdelight:tomato", "wild tomatoes grow in the Overworld, plant them at home"), Map.entry("farmersdelight:pie_crust", "craft it from Wheat and a Milk Bottle"), Map.entry("farmersdelight:wheat_dough", "craft it from Wheat and a Water Bucket"));

    /** Steps without a place that want something done. */
    private static final Map<String, String> DO = Map.of("trial", "Any enemies will do.", "did:potato_cannon", "Any enemies will do.", "did:ride", "Right-click with the whistle in your hand.", "use", "Right-click with it in your hand.",
            "trial:sleeping_kingdom", "Any enemies in the dream will do.");
    /** The sentence of a source that says where, not what it looks like. */
    private static final Pattern SOURCE = Pattern.compile("(?i)\\b(mine|dig|pick|chop|fish|search|take|open|cut|grow|grows|plant|break|use|from|deep|in the|on the|under|drops?|falls apart|breaks into|near|around)\\b");
    /** "on the town square" out of "The smithy on the town square". */
    private static final Pattern SPOT = Pattern.compile("\\b(on|in|at) (?!.*\\b(on|in|at)\\b).*");
    private static final String CANE = "minecraft:sugar_cane";
    private static final String BACK = " Go there through the portal.";
    private static final int AGAIN = 100, SEE = 2;

    private static final Map<String, Near> NEAR = new HashMap<>();

    private Ways() {}

    private static Map.Entry<String, String[]> how(String how, String block, String words) {
        return Map.entry(how, new String[]{block, words});
    }

    static void clear() {
        NEAR.clear();
    }

    // ------------------------------------------------------------ a step

    static Way of(ServerPlayer p, JsonObject quest, JsonObject step) {
        String pin = str(step, "pin", ""), id = str(quest, "id", ":"), ns = id.substring(0, id.indexOf(':'));
        // Somebody has words of their own for this step.
        if (step.has("say")) return to(p, pin, "");
        Save.Book b = Quests.book(p, quest);
        Save.Quest q = Quests.get(p, quest);
        for (Quests.Want w : Quests.wants(quest, step)) if (!Quests.met(b, q, str(step, "id", ""), w)) return want(p, ns, w, pin, b, w.n() - w.keys().stream().mapToInt(k -> Quests.value(b, q, str(step, "id", ""), k)).max().orElse(0));
        return to(p, pin, "");
    }

    private static Way want(ServerPlayer p, String ns, Quests.Want w, String pin, Save.Book b, int left) {
        String key = w.keys().getFirst(), kind = key.contains(":") ? key.substring(0, key.indexOf(':')) : key, arg = key.substring(key.indexOf(':') + 1);
        switch (kind) {
            case "mapped" -> {
                String map = arg + ":world_map";
                return Forge.carried(p, map) > 0 ? new Way(null, "", "", "Right-click the " + name(map) + ".") : thing(p, ns, map, 1, new HashSet<>(), "");
            }
            case "storage" -> {
                String line = switch (arg) {
                    case "terminal" -> "Put an Inventory Connector against two touching chests. Put the Storage Terminal on the connector.";
                    case "cable" -> "Put the cable end on a chest in another room. Run the cable back to your Inventory Connector.";
                    case "hopper" -> "Put an Inventory Cable on your Inventory Connector, the hopper on the cable and a chest on the hopper. Then put something in that chest.";
                    default -> "Hold the Advanced Wireless Terminal and right-click to open your list.";
                };
                return new Way(null, "", "", line);
            }
            case "craft", "got" -> {
                Raw raw = raw(ns, arg);
                // One is enough to grow more of it.
                if (raw != null && str(raw.json, "kind", "").equals("crop") && Forge.carried(p, arg) > 0) return to(p, pin, name(arg) + ": plant it, wait and harvest it.");
                return thing(p, ns, arg, left, new HashSet<>(), "");
            }
            case "weapon", "armor" -> {
                int level = Sets.level(p, arg, kind);
                return level == 0 ? thing(p, ns, kind.equals("weapon") ? arm(p, arg) : arg + ":set_chest", 1, new HashSet<>(), "") : forge(p, ns, Sets.needs(arg, kind, level + 1));
            }
            case "tools" -> {
                int step = 1;
                while (step < w.n() && ToolSteps.owns(p, arg, step)) step++;
                return forge(p, ns, Sets.needs(arg, "tools", step));
            }
            case "won", "chest", "place" -> {
                return place(p, ns, arg, "", new HashSet<>());
            }
            case "kill" -> {
                return pin.isEmpty() ? creature(p, arg, "") : to(p, pin, "");
            }
            case "find" -> {
                String world = arg.substring(0, arg.indexOf('/')), what = arg.substring(arg.indexOf('/') + 1);
                Save save = Save.of(p.server);
                Set<BlockPos> been = new HashSet<>();
                for (Save.Spot s : save.spots) if (s.kind().equals("find") && s.ns().equals(world) && b.found.contains(s.key())) been.add(s.pos());
                GlobalPos at = nearest(p, world, stands(p, world, "find:" + what).stream().filter(o -> !been.contains(o)).toList());
                return at == null ? to(p, pin, "") : new Way(at, "", "", "");
            }
            case "enchanted", "bookshelf" -> {
                String shelf = "minecraft:bookshelf";
                if (kind.equals("bookshelf") && Forge.carried(p, shelf) == 0) return thing(p, ns, shelf, left, new HashSet<>(), "");
                return new Way(nearest(p, ns, stands(p, ns, "enchanting")), "", "Enchanting Table", "");
            }
            case "lamp" -> {
                if (Forge.carried(p, "minecraft:torch") == 0) return plain(p, ns, "minecraft:torch", "");
                GlobalPos at = nearest(p, arg, stands(p, arg, "waystation"));
                return at == null ? to(p, pin, "") : new Way(at, "", "Road House", "");
            }
            case "portal" -> {
                return portal(p, ns, w.keys(), b);
            }
            case "use" -> {
                return Forge.carried(p, arg) == 0 ? thing(p, ns, arg, 1, new HashSet<>(), "") : new Way(null, "", "", DO.get("use"));
            }
            default -> {
                return to(p, pin, pin.isEmpty() ? DO.getOrDefault(key, DO.getOrDefault(kind, "")) : "");
            }
        }
    }

    /** To a pin of the plan. */
    private static Way to(ServerPlayer p, String pin, String line) {
        GlobalPos at = Quests.where(p, pin);
        int cut = pin.indexOf('/');
        if (at != null || cut < 0) return new Way(at, at == null ? "" : pin, "", line);
        // Not a building but a piece of land, like the Foggy Lawns.
        String world = pin.substring(0, cut);
        for (JsonObject o : objects(Design.world(world), "places")) if (str(o, "id", "").equals(pin.substring(cut + 1))) return land(p, world, z -> str(z, "name", "").equals(str(o, "name", "")), line);
        return new Way(null, "", "", line);
    }

    // ------------------------------------------------------------ places

    /** To a place, or to what one needs to get in. */
    private static Way place(ServerPlayer p, String ns, String full, String line, Set<String> seen) {
        String world = full.substring(0, full.indexOf('/'));
        for (JsonObject o : objects(Design.world(world), "places")) if (str(o, "id", "").equals(full.substring(full.indexOf('/') + 1))) for (String need : strings(o, "need")) {
            if (need.startsWith("beat:") || !seen.add(need)) continue;
            Bosses.Boss boss = Bosses.of(full);
            if (boss != null && boss.last() ? Summons.here(p, boss) || Summons.ready(p, boss) : has(p, need)) continue;
            return thing(p, ns, need, 1, seen, need);
        }
        return to(p, full, line);
    }

    private static boolean has(ServerPlayer p, String item) {
        Save save = Save.of(p.server);
        return Forge.carried(p, item) > 0 || ever(save.own(p), item) > 0;
    }

    /** How many there ever were, found or crafted. Only counted for what a quest waits for. */
    private static int ever(Save.Book b, String item) {
        return Quests.value(b, null, "", "got:" + item);
    }

    private static Way creature(ServerPlayer p, String mob, String line) {
        return land(p, mob.substring(0, mob.indexOf(':')), z -> lives(z, mob), line);
    }

    /** To the nearest land of a kind. Whoever stands in it already gets words only. */
    private static Way land(ServerPlayer p, String world, Predicate<JsonObject> kind, String line) {
        if (Worldkeepers.ns(p.level()).equals(world)) {
            JsonObject here = WorldSystem.zone(p.serverLevel(), p.blockPosition());
            if (here != null && kind.test(here)) return new Way(null, "", "", (line + (WorldSystem.siteAt(p.serverLevel(), p.blockPosition(), 0) == null ? " You are in the right place." : " Go right outside.")).strip());
        }
        GlobalPos best = null;
        String name = "";
        double far = Double.MAX_VALUE;
        for (JsonObject zone : objects(Content.world(world), "zones")) {
            if (!kind.test(zone)) continue;
            JsonObject where = obj(zone, "where");
            List<GlobalPos> all = new ArrayList<>();
            for (String place : strings(where, "places")) all.add(Quests.where(p, world + "/" + place));
            if (str(where, "type", "").equals("ring")) all.add(town(p.server, world));
            if (name.isEmpty()) name = str(zone, "name", "");
            for (GlobalPos at : all) {
                double d = at == null ? Double.MAX_VALUE : at.dimension() == p.level().dimension() ? at.pos().distSqr(p.blockPosition()) : 1e12;
                if (d >= far) continue;
                far = d;
                best = at;
                name = str(zone, "name", "");
            }
        }
        return new Way(best, "", best == null ? "" : name, !line.isEmpty() || name.isEmpty() ? line : "Go to " + Quests.low(name) + ".");
    }

    private static boolean lives(JsonObject zone, String mob) {
        return zone != null && objects(zone, "spawns").stream().anyMatch(s -> str(s, "mob", "").equals(mob));
    }

    /** Build the frame: first what it is made of, then a key, then in words how. */
    private static Way portal(ServerPlayer p, String ns, List<String> targets, Save.Book b) {
        List<String> to = targets.stream().map(k -> k.substring(k.indexOf(':') + 1)).toList();
        JsonObject world = ns.startsWith("gate") ? obj(Design.section("gates"), ns) : Design.world(ns), first = null;
        Set<String> keys = new LinkedHashSet<>();
        for (JsonObject o : objects(world, "portals")) {
            if (!to.contains(str(o, "to", ""))) continue;
            if (first == null) first = o;
            keys.addAll(strings(o, "light"));
        }
        if (first == null) return new Way(null, "", "", "");
        for (JsonElement e : list(first, "blocks")) {
            JsonArray block = e.getAsJsonArray();
            String id = block.get(0).getAsString();
            // What stands in the frame already is no longer in the bag, so everything ever had counts.
            int left = block.get(1).getAsInt() - Math.max(Forge.carried(p, id), ever(b, id));
            if (left > 0) return thing(p, ns, id, left, new HashSet<>(), "");
        }
        if (keys.stream().noneMatch(k -> Forge.carried(p, k) > 0)) return thing(p, ns, keys.iterator().next(), 1, new HashSet<>(), "");
        return new Way(null, "", "", str(first, "how", ""));
    }

    // ------------------------------------------------------------ things

    /** What the plan calls this class's weapon of a world. */
    private static String arm(ServerPlayer p, String ns) {
        String mine = Keeper.of(p).tag().getString("class");
        for (JsonElement w : list(Design.section("weapons"), ns)) if (w.getAsJsonArray().get(1).getAsString().equalsIgnoreCase(mine)) return str(w.getAsJsonArray().get(2).getAsJsonObject(), "out", "");
        return ns + ":set_weapon";
    }

    /** With the upgrade in the bag to the forge, else to what the upgrade is made of. */
    private static Way forge(ServerPlayer p, String ns, String kit) {
        if (Forge.carried(p, kit) == 0) return thing(p, ns, kit, 1, new HashSet<>(), "");
        return new Way(nearest(p, "worldkeepers:forge", ns), "", "Forge", name(kit) + ": put it into the forge with " + (kit.contains(":tools_") ? "a tool, one for each tool." : kit.contains(":armor_") ? "a piece of your armor, one for each piece." : "your weapon."));
    }

    /** The first thing that is missing for so many of an item, down to what one has to gather. */
    private static Way thing(ServerPlayer p, String ns, String item, int n, Set<String> seen, String via) {
        seen.add(item);
        Raw raw = raw(ns, item);
        if (raw != null) return gather(p, ns, item, raw, seen, via);
        JsonObject r = recipe(ns, item);
        if (r == null) return plain(p, ns, item, via);
        int times = Math.ceilDiv(Math.max(1, n), Math.max(1, integer(r, "n", 1)));
        for (JsonElement e : list(r, "ins")) {
            String in = e.getAsJsonArray().get(0).getAsString();
            int left = e.getAsJsonArray().get(1).getAsInt() * times - Forge.carried(p, in);
            if (left > 0 && !seen.contains(in)) return thing(p, ns, in, left, seen, via.isEmpty() ? in : via);
        }
        return make(p, ns, item, r, seen, via);
    }

    /** What the thing a step waits for is made of, for the tests. */
    static Map<String, Integer> parts(ServerPlayer p, String ns, String key) {
        String kind = key.substring(0, Math.max(0, key.indexOf(':'))), arg = key.substring(key.indexOf(':') + 1);
        Map<String, Integer> out = new LinkedHashMap<>();
        JsonObject r = kind.equals("got") && raw(ns, arg) == null ? recipe(ns, arg) : kind.equals("weapon") ? recipe(ns, arm(p, arg)) : null;
        if (kind.equals("tools") || kind.equals("armor")) out.put(Sets.needs(arg, kind, 1), 1);
        if (r != null) for (JsonElement e : list(r, "ins")) out.merge(e.getAsJsonArray().get(0).getAsString(), e.getAsJsonArray().get(1).getAsInt(), Integer::sum);
        out.remove("");
        return out;
    }

    /** Ordinary things: to somebody here who sells them, if one can pay, else to a chest that holds them, else to the seller all the same. */
    private static Way plain(ServerPlayer p, String ns, String item, String via) {
        String world = ns.startsWith("gate") ? "workshop" : ns, words = PLAIN.getOrDefault(item, "");
        JsonObject who = seller(world, item);
        String line = head(item, via) + words + "." + sold(who), id = str(who, "id", "");
        if (!who.isEmpty() && price(world + "/" + str(who, "plan", ""), item) <= Marks.has(p)) return to(p, id, line);
        // The plan names the easy places first.
        for (JsonObject o : objects(Design.world(world), "places")) for (JsonElement e : list(obj(Design.section("spoils"), world), str(o, "id", ""))) if (e.getAsJsonObject().has(item)) return to(p, world + "/" + str(o, "id", ""), line);
        if (!who.isEmpty()) return to(p, id, line);
        for (String w : behind(world)) if (!w.equals(Worldkeepers.ns(p.level())) && words.contains(Portals.the(w))) return new Way(town(p.server, w), "", "", line + BACK);
        return new Way(null, "", "", line);
    }

    /** Somebody of the plan, "ns/person", as the game knows them. */
    private static JsonObject person(String who) {
        String ns = who.substring(0, who.indexOf('/'));
        return objects(Content.file(ns), "npcs").stream().filter(n -> str(n, "plan", "").equals(who.substring(ns.length() + 1))).findFirst().orElseGet(JsonObject::new);
    }

    /** What one asks for it, a huge number if one does not sell it. */
    private static long price(String who, String item) {
        return Shops.offers(who).stream().filter(o -> o.item().equals(item) && o.price() > 0).mapToLong(Shops.Offer::price).findFirst().orElse(Long.MAX_VALUE);
    }

    /** Somebody of this world who sells it, or nobody. */
    private static JsonObject seller(String world, String item) {
        return Shops.people().stream().filter(who -> who.startsWith(world + "/") && price(who, item) < Long.MAX_VALUE).findFirst().map(Ways::person).orElseGet(JsonObject::new);
    }

    /** " Joan, the town guard at the town gate, sells it.", or "". */
    private static String sold(JsonObject who) {
        if (who.isEmpty()) return "";
        String id = str(who, "id", ":"), where = str(who, "where", "").split("[,.]")[0];
        Matcher spot = SPOT.matcher(where);
        boolean place = objects(Design.world(id.substring(0, id.indexOf(':'))), "places").stream().anyMatch(o -> str(o, "name", "").equals(where));
        return " " + str(who, "name", "") + ", " + Quests.low(str(who, "job", "")) + " " + (spot.find() ? spot.group() : "at " + (place ? where : Quests.low(where))) + ", sells it.";
    }

    /** Everything is in the bag: to the table or the machine. */
    private static Way make(ServerPlayer p, String ns, String item, JsonObject r, Set<String> seen, String via) {
        String[] how = HOW.getOrDefault(str(r, "how", "craft"), HOW.get("craft"));
        String in = list(r, "ins").isEmpty() ? "it" : name(list(r, "ins").get(0).getAsJsonArray().get(0).getAsString()), line = head(item, via) + how[1].replace("%s", in) + ".", block = how[0];
        String part = switch (str(r, "how", "")) {
            case "drain", "fill" -> "mechanical_pump";
            case "assembly" -> "deployer";
            case "haunt" -> "encased_fan";
            default -> block.startsWith("create:") ? block.substring(7) : "";
        };
        if (!part.isEmpty()) {
            GlobalPos slot = WorldSystem.locate(p.server, ns + ":fit_" + part);
            if (slot != null) {
                ServerLevel level = p.server.getLevel(slot.dimension());
                String machine = "create:" + part;
                String label = name(machine);
                if (level != null && (!level.isLoaded(slot.pos()) || !is(level, slot.pos(), machine))) {
                    String where = switch (part) {
                        case "mechanical_pump" -> "between the pipes";
                        case "mechanical_press" -> "between the shafts with a Depot below it";
                        case "deployer" -> "on the shaft with its hand above your Depot";
                        default -> ns.equals("sleeping_kingdom") ? "on the gearbox facing the Depot" : "on the shaft facing the water";
                    };
                    String build = Forge.carried(p, machine) > 0 ? "Put your " : "Build and place your ";
                    return new Way(slot, "", label, build + label + " " + where + ".");
                }
                if (machine.equals(block) || block.isEmpty()) return new Way(slot, "", label, line);
            }
        }
        if (block.isEmpty()) return new Way(null, "", "", line);
        GlobalPos at = nearest(p, block, ns);
        if (at != null) return new Way(at, "", name(block), line);
        if (Forge.carried(p, block) > 0) return new Way(null, "", "", "Put down your " + name(block) + ". " + line);
        // No such machine stands anywhere, so that is what comes first.
        return seen.contains(block) ? new Way(null, "", "", line) : thing(p, ns, block, 1, seen, block);
    }

    /** What nobody makes: to where it lies, grows or walks. */
    private static Way gather(ServerPlayer p, String ns, String item, Raw raw, Set<String> seen, String via) {
        for (String need : strings(raw.json, "need")) {
            if (need.matches("tools\\d")) {
                int step = need.charAt(5) - '0';
                if (!ToolSteps.owns(p, raw.ns, step)) return forge(p, ns, Sets.needs(raw.ns, "tools", step));
            } else if (need.contains(":") && !has(p, need) && seen.add(need)) return thing(p, ns, need, 1, seen, need);
        }
        // Whoever went back for it is in the right world already.
        String here = Worldkeepers.ns(p.level()), home = raw.ns.equals(here) ? here : ns.startsWith("gate") ? "workshop" : ns;
        boolean away = !raw.ns.equals(home);
        // What one has to find oneself does not count when it is bought.
        JsonObject who = seen.size() > 1 ? seller(home, item) : new JsonObject();
        if (away && !who.isEmpty()) return to(p, str(who, "id", ""), head(item, via) + sold(who).strip() + " It comes from " + Portals.the(raw.ns) + ".");
        String line = head(item, via) + source(raw.json) + (away ? " That is in " + Portals.the(raw.ns) + "." + BACK : ""), where = str(raw.json, "where", ""), text = str(raw.json, "how", "") + " " + where, best = "";
        // In the garden in town, wild, or planted by a player.
        GlobalPos cane = item.equals(CANE) && !away ? nearest(p, CANE, raw.ns) : null;
        if (cane != null) return new Way(cane, "", name(item), line + sold(who));
        for (JsonObject o : objects(Design.world(raw.ns), "places")) {
            String id = str(o, "id", ""), name = str(o, "name", "").replaceFirst("^The ", "");
            if (id.equals(where)) return place(p, ns, raw.ns + "/" + id, line, seen);
            if (!name.isEmpty() && text.contains(name)) best = raw.ns + "/" + id;
        }
        if (!best.isEmpty()) return place(p, ns, best, line, seen);
        if (str(raw.json, "kind", "").equals("drop")) for (JsonObject m : objects(Content.file(raw.ns), "mobs")) for (JsonElement d : list(m, "drops")) if (d.getAsJsonArray().get(0).getAsString().equals(item)) return creature(p, str(m, "id", ""), line);
        // The light shows the portal when the place is in another world.
        if (away) return new Way(town(p.server, raw.ns), "", "", line);
        return who.isEmpty() ? new Way(null, "", "", line) : to(p, str(who, "id", ""), line + sold(who));
    }

    /** This world, then every world one has behind oneself, the last one first. */
    private static List<String> behind(String ns) {
        List<String> out = new ArrayList<>();
        double layer = num(Design.section("layer"), ns, 1);
        for (String w : Design.section("worlds").keySet()) if (!w.equals(ns) && num(Design.section("layer"), w, 9) < layer) out.addFirst(w);
        out.addFirst(ns);
        return out;
    }

    /** Where to look a thing up: the world of the quest, the world of the thing, the worlds behind. */
    private static Set<String> worlds(String ns, String item) {
        Set<String> out = new LinkedHashSet<>(List.of(ns, item.substring(0, item.indexOf(':'))));
        out.addAll(behind(ns));
        return out;
    }

    private static Raw raw(String ns, String item) {
        for (String w : worlds(ns, item)) for (JsonObject o : objects(Design.world(w), "raws")) if (str(o, "id", "").equals(item)) return new Raw(w, o);
        return null;
    }

    private static JsonObject recipe(String ns, String item) {
        for (String w : worlds(ns, item)) {
            for (JsonObject o : objects(w.startsWith("gate") ? obj(Design.section("gates"), w) : Design.world(w), "recipes")) if (str(o, "out", "").equals(item)) return o;
            for (JsonElement e : list(Design.section("weapons"), w)) if (str(e.getAsJsonArray().get(2).getAsJsonObject(), "out", "").equals(item)) return e.getAsJsonArray().get(2).getAsJsonObject();
        }
        return null;
    }

    // ------------------------------------------------------------ words

    private static String name(String item) {
        return Design.name(item).equals(item) ? Forge.itemName(item) : Design.name(item);
    }

    /** "Coal (for Firstmark Steel): " */
    private static String head(String item, String via) {
        return name(item) + (via.isEmpty() || via.equals(item) ? "" : " (for " + name(via) + ")") + ": ";
    }

    /** "mine it in the hills." Whoever fishes also has to know the rod. */
    private static String source(JsonObject raw) {
        String[] all = str(raw, "how", "").split("(?<=[.!?]) ");
        String best = all[0];
        for (String s : all) if (SOURCE.matcher(s).find()) {
            best = s;
            break;
        }
        Matcher count = Pattern.compile(": (one|for|three)\\b.*").matcher(best);
        if (count.find()) best = best.substring(0, count.start()) + ".";
        if (str(raw, "kind", "").equals("fish") && all.length > 1 && all[0].equals(best)) best += " " + all[1];
        return Quests.low(best);
    }

    // ------------------------------------------------------------ tables and machines

    /** The middle of the town of a world, null before it exists. */
    static GlobalPos town(MinecraftServer server, String ns) {
        // This town walks.
        WorldSystem.Site site = ns.equals("last_migration") ? LastMigration.here(server) : WorldSystem.site(server, str(obj(Content.file(ns), "town"), "site", ""));
        return site == null ? null : GlobalPos.of(Worldkeepers.dimension(ns), site.center());
    }

    /** Blocks and marks of the town of a world, from the drawings, see tools/bridge_quests.py. */
    private static List<BlockPos> stands(ServerPlayer p, String ns, String what) {
        JsonObject town = obj(Content.file(ns.startsWith("gate") ? "workshop" : ns), "town");
        // This town walks.
        WorldSystem.Site site = ns.equals("last_migration") ? LastMigration.here(p.server) : WorldSystem.site(p.server, str(town, "site", ""));
        if (site == null) return List.of();
        List<BlockPos> out = new ArrayList<>();
        for (JsonElement e : list(obj(town, "stands"), what.equals(CANE) ? "find:sugar_cane" : what)) {
            JsonArray a = e.getAsJsonArray();
            out.add(site.center().offset(new BlockPos(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt()).rotate(site.rotation())));
        }
        return out;
    }

    private static GlobalPos nearest(ServerPlayer p, String ns, List<BlockPos> all) {
        ServerLevel level = Worldkeepers.level(p.server, ns.startsWith("gate") ? "workshop" : ns);
        if (level == null || all.isEmpty()) return null;
        BlockPos from = p.level() == level ? p.blockPosition() : BlockPos.ZERO;
        return GlobalPos.of(level.dimension(), Collections.min(all, Comparator.comparingDouble(a -> a.distSqr(from))));
    }

    /** The nearest block of a kind: what players put up around here, what they put up earlier, the town of this world, then the towns of the worlds before. */
    private static GlobalPos nearest(ServerPlayer p, String block, String quest) {
        String key = p.getUUID() + block, here = Worldkeepers.ns(p.level());
        Near old = NEAR.get(key);
        int now = p.server.getTickCount();
        if (old != null && now - old.tick < AGAIN && (old.at == null || old.at.dimension() == p.level().dimension() && is(p.serverLevel(), old.at.pos(), block))) return old.at;
        GlobalPos at = search(p, block, here);
        // The marker does not jump to and fro between two that are equally far.
        if (old != null && old.at != null && at != null && old.at.dimension() == at.dimension() && at.dimension() == p.level().dimension() && is(p.serverLevel(), old.at.pos(), block)
                && Math.sqrt(old.at.pos().distSqr(p.blockPosition())) < Math.sqrt(at.pos().distSqr(p.blockPosition())) + 6) at = old.at;
        if (at == null) for (String w : behind(quest)) if (at == null) at = nearest(p, w, stands(p, w, block));
        NEAR.put(key, new Near(now, at));
        return at;
    }

    private static GlobalPos search(ServerPlayer p, String block, String here) {
        ServerLevel level = p.serverLevel();
        CompoundTag mine = Keeper.of(p).sub("stands");
        // A town of an older version may lack what the drawing has now.
        List<BlockPos> all = new ArrayList<>(stands(p, here, block).stream().filter(o -> is(level, o, block)).toList());
        BlockPos own = around(p, block);
        String name = here + " " + block;
        if (own != null) mine.putLong(name, own.asLong());
        else if (mine.contains(name) && !is(level, BlockPos.of(mine.getLong(name)), block)) mine.remove(name);
        if (mine.contains(name)) all.add(BlockPos.of(mine.getLong(name)));
        return nearest(p, here, all);
    }

    /** Also true for land that is not loaded. */
    private static boolean is(ServerLevel level, BlockPos at, String block) {
        return !level.isLoaded(at) || level.getBlockState(at).is(BuiltInRegistries.BLOCK.get(ResourceLocation.parse(block)));
    }

    /** The nearest one players put up in the loaded land close by. A look at the list of kinds in each part of a chunk is enough to skip it. */
    private static BlockPos around(ServerPlayer p, String id) {
        ServerLevel level = p.serverLevel();
        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
        BlockPos me = p.blockPosition(), best = null;
        boolean cane = id.equals(CANE);
        int see = cane ? 6 : SEE;
        for (int cx = -see; cx <= see; cx++) for (int cz = -see; cz <= see; cz++) {
            LevelChunk chunk = level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(me.getX()) + cx, SectionPos.blockToSectionCoord(me.getZ()) + cz);
            if (chunk == null) continue;
            for (int sy = -1; sy <= 1; sy++) {
                int y = SectionPos.blockToSectionCoord(me.getY()) + sy, i = level.getSectionIndexFromSectionY(y);
                if (i < 0 || i >= chunk.getSectionsCount()) continue;
                LevelChunkSection part = chunk.getSection(i);
                if (part.hasOnlyAir() || !part.maybeHas(s -> s.is(block))) continue;
                for (int k = 0; k < 4096; k++) {
                    if (!part.getBlockState(k & 15, k >> 8, k >> 4 & 15).is(block)) continue;
                    BlockPos at = new BlockPos(chunk.getPos().getMinBlockX() + (k & 15), SectionPos.sectionToBlockCoord(y) + (k >> 8), chunk.getPos().getMinBlockZ() + (k >> 4 & 15));
                    if ((best == null || at.distSqr(me) < best.distSqr(me)) && (cane || !WorldSystem.ours(level, at))) best = at;
                }
            }
        }
        return best;
    }
}
