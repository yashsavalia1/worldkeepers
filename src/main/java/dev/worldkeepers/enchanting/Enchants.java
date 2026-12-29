package dev.worldkeepers.enchanting;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.Armour;
import dev.worldkeepers.combat.Weapon;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.tags.TagEntry;
import net.minecraft.tags.TagLoader;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.*;

/** The list of the plan (design/enchants.py) and how it gets over the data of the game and of NeoEnchant+ while they load. Nothing of that mod is copied. */
public final class Enchants {
    public record Entry(ResourceLocation id, String name, Set<String> kinds, int levels, String gives) {}

    public record Bill(int pay, int need, boolean news, boolean less) {}

    static final String NEO = "enchantplus";
    /** In the order of the list. */
    public static final Map<ResourceLocation, Entry> ALL = new LinkedHashMap<>();
    private static final Map<String, Entry> NAMES = new HashMap<>();
    private static final Set<ResourceLocation> CUT = new HashSet<>();
    private static final JsonObject PLAN = Design.section("enchants");
    private static final int[][] PRICE = new int[3][2];
    private static final int[] SHELVES = new int[3];
    /** Bookshelves the first town starts with. */
    static final int TOWN = Content.integer(PLAN, "town", 0);

    static {
        for (JsonElement e : Content.list(PLAN, "basic")) add("", e.getAsJsonArray(), 0);
        for (JsonElement e : Content.list(PLAN, "special")) add(e.getAsJsonArray().get(1).getAsString(), e.getAsJsonArray(), 2);
        for (String id : Content.obj(PLAN, "cut").keySet()) CUT.add(ResourceLocation.fromNamespaceAndPath(NEO, id));
        for (int i = 0; i < 3; i++) {
            SHELVES[i] = Content.list(PLAN, "shelves").get(i).getAsInt();
            for (int j = 0; j < 2; j++) PRICE[i][j] = Content.list(PLAN, "price").get(i).getAsJsonArray().get(j).getAsInt();
        }
    }

    /** Those that are not in the plan. One finds them on books and things of the game and of other mods. */
    private static final Map<String, String> OTHERS = Map.ofEntries(
            Map.entry("create:capacity", "The backtank holds more air."),
            Map.entry("create:potato_recovery", "Now and then a shot of the potato cannon uses up nothing."),
            Map.entry("farmersdelight:backstabbing", "More damage from behind."),
            Map.entry("minecraft:aqua_affinity", "You dig as fast under water as on land."),
            Map.entry("minecraft:bane_of_arthropods", "More damage to spiders and other insects. Slows them."),
            Map.entry("minecraft:binding_curse", "A curse: once you wear it, you can't take it off."),
            Map.entry("minecraft:blast_protection", "Explosions hurt you less."),
            Map.entry("minecraft:breach", "Goes through part of a mob's armor."),
            Map.entry("minecraft:channeling", "Calls lightning in a thunderstorm."),
            Map.entry("minecraft:depth_strider", "You walk faster under water."),
            Map.entry("minecraft:fire_protection", "Fire hurts you less."),
            Map.entry("minecraft:frost_walker", "Water freezes under your feet."),
            Map.entry("minecraft:impaling", "More damage to sea animals."),
            Map.entry("minecraft:infinity", "You only need one arrow."),
            Map.entry("minecraft:knockback", "Your hits push mobs away."),
            Map.entry("minecraft:loyalty", "A thrown trident comes back to you."),
            Map.entry("minecraft:mending", "Experience repairs it."),
            Map.entry("minecraft:multishot", "The crossbow shoots 3 arrows at once."),
            Map.entry("minecraft:piercing", "Arrows go through more mobs."),
            Map.entry("minecraft:projectile_protection", "Arrows and other shots hurt you less."),
            Map.entry("minecraft:punch", "Shots push mobs away."),
            Map.entry("minecraft:quick_charge", "The crossbow is loaded faster."),
            Map.entry("minecraft:respiration", "You can stay under water longer."),
            Map.entry("minecraft:riptide", "Thrown tridents pull you along in water or rain."),
            Map.entry("minecraft:smite", "More damage to skeletons, zombies and ghosts."),
            Map.entry("minecraft:soul_speed", "You walk faster on soul sand and soul soil."),
            Map.entry("minecraft:sweeping_edge", "Your swings hurt the mobs next to your target more."),
            Map.entry("minecraft:swift_sneak", "You move faster while you crouch."),
            Map.entry("minecraft:thorns", "Mobs that hit you get hurt."),
            Map.entry("minecraft:unbreaking", "It lasts longer."),
            Map.entry("minecraft:vanishing_curse", "A curse: it is gone when you die."),
            Map.entry("minecraft:wind_burst", "Hits from above throw you back up."));

    /** Which of our mobs, in the plan, and the game's group that Smite, Bane of Arthropods and Impaling ask for. */
    static final Map<String, String> FOES = Map.of("undead", "sensitive_to_smite", "bugs", "sensitive_to_bane_of_arthropods", "sea", "sensitive_to_impaling");

    private Enchants() {}

    /** What an enchantment does in one short sentence, or "" when nobody has written one. */
    public static String gives(ResourceLocation id) {
        Entry e = ALL.get(id);
        return e != null ? e.gives : OTHERS.getOrDefault(id.toString(), "");
    }

    private static void add(String neo, JsonArray e, int at) {
        String name = e.get(at).getAsString(), path = name.toLowerCase(Locale.ROOT).replace(' ', '_');
        boolean basic = at == 0 && e.size() < 5;
        ResourceLocation id = !neo.isEmpty() ? ResourceLocation.fromNamespaceAndPath(NEO, neo) : basic ? ResourceLocation.withDefaultNamespace(path) : Worldkeepers.id(path);
        Set<String> kinds = new LinkedHashSet<>();
        e.get(at + 1).getAsJsonArray().forEach(k -> kinds.add(k.getAsString()));
        Entry x = new Entry(id, name, kinds, e.get(at + 2).getAsInt(), e.get(at + 3).getAsString());
        ALL.put(id, x);
        NAMES.put(name, x);
    }

    /** By the name in the plan. Null when there is none. */
    public static Entry named(String name) {
        return NAMES.get(name);
    }

    // ---- what fits, what it costs

    /** The kinds of the plan an item belongs to. */
    static Set<String> kinds(Item item) {
        return switch (item) {
            case Weapon w -> Set.of(w.type.id());
            case ArmorItem a -> Set.of(a.getType().getName());
            case SwordItem s -> Set.of("sword");
            case PickaxeItem t -> Set.of("pickaxe");
            case AxeItem t -> Set.of("axe");
            case ShovelItem t -> Set.of("shovel");
            case HoeItem t -> Set.of("hoe");
            case BowItem t -> Set.of("bow");
            case CrossbowItem t -> Set.of("crossbow");
            case TridentItem t -> Set.of("spear");
            case MaceItem t -> Set.of("hammer");
            case ShieldItem t -> Set.of("shield");
            case FishingRodItem t -> Set.of("rod");
            default -> Set.of();
        };
    }

    public static Holder<Enchantment> holder(HolderLookup.Provider access, Entry e) {
        return access.lookupOrThrow(Registries.ENCHANTMENT).get(ResourceKey.create(Registries.ENCHANTMENT, e.id)).orElse(null);
    }

    /** Everything one may pick for this item, in the order of the list. */
    public static List<Entry> fits(HolderLookup.Provider access, ItemStack stack) {
        if (stack.isEmpty() || kinds(stack.getItem()).isEmpty()) return List.of();
        return ALL.values().stream().filter(e -> holder(access, e) instanceof Holder<Enchantment> h && h.value().canEnchant(stack)).toList();
    }

    public static int level(ItemStack stack, ResourceLocation id) {
        ItemEnchantments on = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (!on.isEmpty()) for (var e : on.entrySet()) if (e.getKey().is(id)) return e.getIntValue();
        return 0;
    }

    private static int step(int level, int highest) {
        return level >= highest ? 2 : level == 1 ? 0 : 1;
    }

    public static int shelves(int level, int highest) {
        return SHELVES[step(level, highest)];
    }

    /** The one that does the opposite, or null. */
    public static Entry apart(Entry e) {
        for (JsonElement p : Content.list(PLAN, "apart")) {
            String a = p.getAsJsonArray().get(0).getAsString(), b = p.getAsJsonArray().get(1).getAsString();
            if (a.equals(e.name)) return named(b);
            if (b.equals(e.name)) return named(a);
        }
        return null;
    }

    /** One pays for what is new or higher. Several add up, and one needs the most expensive one and at least the sum. */
    public static Bill bill(List<Entry> fits, ItemStack stack, Map<ResourceLocation, Integer> want) {
        int pay = 0, need = 0;
        boolean news = false, less = false;
        for (Entry e : fits) {
            int now = level(stack, e.id), then = want.getOrDefault(e.id, 0);
            less |= then < now;
            if (then <= now) continue;
            news = true;
            int[] price = PRICE[step(then, e.levels)];
            pay += price[1];
            need = Math.max(need, price[0]);
        }
        return new Bill(pay, Math.max(need, pay), news, less);
    }

    // ---- while the game loads its data

    private static ResourceLocation tag(Entry e) {
        return Worldkeepers.id("enchant/" + e.id.getPath());
    }

    /** Files nobody shall find: what the plan leaves out, and what only makes sense with it. */
    public static <T> Map<ResourceLocation, T> without(Map<ResourceLocation, T> files) {
        files.entrySet().removeIf(f -> gone(f.getKey(), f.getValue()));
        return files;
    }

    private static boolean gone(ResourceLocation file, Object of) {
        String path = file.getPath();
        if (file.getNamespace().equals(NEO)) {
            if (path.startsWith("enchantment/")) return CUT.contains(file.withPath(path.substring(12, path.length() - 5)));
            return path.startsWith("advancement/") && !path.endsWith("/actions/bright_vision.json") || path.matches("predicate/enchantments/(vein_miner|miningplus)\\.json");
        }
        return path.matches("loot_table/(blocks/(trial_)?spawner|chest/.*)\\.json") && of instanceof Resource r && r.sourcePackId().contains("neoenchant");
    }

    /** Which items take what, and no tag that still names what is gone. */
    public static void tags(String folder, Map<ResourceLocation, List<TagLoader.EntryWithSource>> tags) {
        if (folder.equals(Registries.tagsDirPath(Registries.ENCHANTMENT))) {
            Set<String> cut = new HashSet<>();
            CUT.forEach(id -> cut.add(id.toString()));
            // An entry only tells its id as text, "?" at the end when it is not required.
            tags.values().forEach(l -> l.removeIf(e -> cut.contains(e.entry().toString().replace("?", ""))));
        }
        if (folder.equals(Registries.tagsDirPath(Registries.BLOCK))) into(tags, ResourceLocation.withDefaultNamespace("anvil"), BuiltInRegistries.BLOCK.getKey(Town.ANVIL));
        if (folder.equals(Registries.tagsDirPath(Registries.ENTITY_TYPE))) FOES.forEach((of, tag) -> Content.strings(PLAN, of).forEach(id -> into(tags, ResourceLocation.withDefaultNamespace(tag), ResourceLocation.parse(id))));
        if (!folder.equals(Registries.tagsDirPath(Registries.ITEM))) return;
        ALL.values().forEach(e -> tags.put(tag(e), new ArrayList<>()));
        JsonObject groups = Content.obj(PLAN, "groups");
        for (Item item : BuiltInRegistries.ITEM) {
            Set<String> kinds = kinds(item);
            // Those of the game are in there already.
            if (item instanceof Weapon || item instanceof Armour.Piece) for (String group : groups.keySet()) if (!Collections.disjoint(Content.strings(groups, group), kinds)) into(tags, ResourceLocation.withDefaultNamespace(group), BuiltInRegistries.ITEM.getKey(item));
            if (!kinds.isEmpty()) for (Entry e : ALL.values()) if (!Collections.disjoint(e.kinds, kinds)) into(tags, tag(e), BuiltInRegistries.ITEM.getKey(item));
        }
    }

    private static void into(Map<ResourceLocation, List<TagLoader.EntryWithSource>> tags, ResourceLocation tag, ResourceLocation id) {
        tags.computeIfAbsent(tag, k -> new ArrayList<>()).add(new TagLoader.EntryWithSource(TagEntry.element(id), Worldkeepers.ID));
    }

    /** Name, levels, items and values of the plan on top of what a mod or the game says. */
    public static JsonElement patch(ResourceLocation id, JsonElement json) {
        Entry e = ALL.get(id);
        JsonObject o = json.getAsJsonObject().deepCopy();
        // Any number of books goes on one item. Only the pairs of the plan stay apart, below.
        o.remove("exclusive_set");
        if (e == null) return o;
        if (!id.getNamespace().equals("minecraft")) o.add("description", read("{text:'" + e.name + "'}"));
        o.addProperty("supported_items", "#" + tag(e));
        o.remove("primary_items");
        o.addProperty("max_level", e.levels);
        o.addProperty("anvil_cost", 1);
        // A grindstone gives back about three quarters of this in experience. More than 20 for a first level, and one could make experience out of nothing.
        JsonObject least = Content.obj(o, "min_cost");
        if (e.levels > 1 && Content.integer(least, "base", 0) > 20) least.addProperty("base", 20);
        Entry apart = apart(e);
        if (apart != null) o.addProperty("exclusive_set", apart.id.toString());
        values(e.id.getPath(), o);
        return o;
    }

    private static void values(String path, JsonObject o) {
        switch (path) {
            // One percent for each level and piece, all together about what Sharpness V adds.
            case "protection" -> {
                Content.list(effects(o), "minecraft:damage_protection").get(0).getAsJsonObject().getAsJsonObject("effect").add("value", linear(.25));
                o.add("slots", read("['armor','hand']"));
            }
            case "armor/venom_protection" -> o.add("slots", read("['armor','hand']"));
            case "boots/agility" -> amount(o, .04);
            case "sword/attack_speed" -> amount(o, .08);
            case "sword/reach" -> amount(o, .5);
            // Both are in Hits, the attack attribute hardly counts there.
            case "armor/fury" -> o.add("effects", new JsonObject());
            case "bow/explosive_arrow" -> {
                for (JsonElement x : Content.list(Content.list(effects(o), "minecraft:hit_block").get(0).getAsJsonObject().getAsJsonObject("effect"), "effects")) if (x.getAsJsonObject().has("block_interaction")) x.getAsJsonObject().addProperty("block_interaction", "none");
            }
            // The mod leaves the magma there for ever, Hits lets it melt again.
            case "boots/lava_walker" -> effects(o).remove("minecraft:location_changed");
            case "helmet/voidless" -> o.add("effects", new JsonObject());
            case "leggings/dwarfed" -> Content.list(effects(o), "minecraft:attributes").remove(1);
            case "leggings/oversize" -> {
                for (String of : new String[]{"entity", "block"}) {
                    JsonObject reach = read("{operation:'add_value',id:'worldkeepers:big_" + of + "',attribute:'minecraft:player." + of + "_interaction_range'}").getAsJsonObject();
                    reach.add("amount", linear(.25));
                    Content.list(effects(o), "minecraft:attributes").add(reach);
                }
            }
            default -> {}
        }
    }

    private static JsonObject effects(JsonObject o) {
        return o.getAsJsonObject("effects");
    }

    private static void amount(JsonObject o, double each) {
        Content.list(effects(o), "minecraft:attributes").get(0).getAsJsonObject().add("amount", linear(each));
    }

    private static JsonElement linear(double each) {
        return read("{type:'minecraft:linear',base:" + each + ",per_level_above_first:" + each + "}");
    }

    private static JsonElement read(String json) {
        return JsonParser.parseString(json);
    }
}
