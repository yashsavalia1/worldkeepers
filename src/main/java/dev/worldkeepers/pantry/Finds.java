package dev.worldkeepers.pantry;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.Blows;
import dev.worldkeepers.core.*;
import dev.worldkeepers.events.EventsSystem;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditions;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

import java.util.*;

import static dev.worldkeepers.pantry.PantrySystem.*;

/** Where each idea is from, and with that where it turns up: in the chests of its world, and on Pell's coat once the road there is open. */
public final class Finds {
    /** The dish of a world comes last. */
    public static final Map<String, List<String>> HOME = new LinkedHashMap<>();
    /** Seldom in a chest. */
    private static final Set<String> RARE = Set.of("weather_vane", "hiring_contract", "camera", "time_treacle", "ten_ago", "pocket_house", "copy_stamp", "ore_whistle", "tidy_bag", "music_box", "excuse_note");
    private static JsonArray goods;
    private static String open = "?";

    static {
        home("firstmark", "confetti tea_for_two scarecrow pocket_cage treasure_map hiring_contract weather_vane merchant_bell long_lunch");
        home("museum", "bee_jar soap_bar mouse_tonic time_treacle ten_ago camera hour_sandwich");
        home("workshop", "glue_bomb wall_card block_paint pocket_house copy_stamp builders_lunch");
        home("buried_sun", "storm_jar mirror_dust listeners_squash camp_kettle ore_whistle volcano_curry");
        home("last_migration", "shadow_cordial bottled_argument one_way_door rally_banner recall_chalk lottery_ticket zipline_kit tidy_bag road_dumplings");
        home("sleeping_kingdom", "hen_dream trampoline music_box pillow_pancakes");
        home("bone_orchard", "giant_broth ghost_milk twin_cordial bounce_shroom marrow_roast");
        home("borrowed_moon", "moonshine upside_bulb teacup_hole eviction_notice pond_bottle moon_mousse");
        home("seventh_expedition", "siege_order chain_letter back_pay iron_ration");
        home("false_heaven", "statue_syrup excuse_note breath_sponge");
        home("empty_throne", "pepper_mill banquet");
    }

    private Finds() {}

    private static void home(String ns, String ids) {
        HOME.put(ns, List.of(ids.split(" ")));
    }

    static void init() {
        Hooks.onSignal((p, id, n) -> {
            boolean chest = id.startsWith("chest:"), kill = id.startsWith("kill:");
            if (!chest && !kill || EventsSystem.fresh(p) || p.getRandom().nextFloat() > (chest ? .15f : .05f)) return;
            Blows.later(p, chest ? 6 : 1, o -> {
                ItemStack s = toy(o);
                word(o.serverLevel(), top(o), "+ " + s.getHoverName().getString() + (s.getCount() > 1 ? " x" + s.getCount() : ""), GOLD, .9f);
                sound(o, "sfx.pop", .8f, 1.4f);
                Item item = s.getItem();
                if (known(o, BuiltInRegistries.ITEM.getKey(item).getPath())) o.sendSystemMessage(Component.literal("New: ").append(s.getHoverName()).append(". ").withColor(GOLD)
                        .append(Component.literal(good(item)).withColor(0xE8E4DA)));
                give(o, s);
            });
        });
        // Chests of the Overworld hold what people of the Overworld thought of, and a little of what came through the first two doors.
        LootTableEvents.MODIFY.register((key, table, source, lookup) -> {
            if (!source.isBuiltin() || !key.location().getNamespace().equals("minecraft") || !key.location().getPath().startsWith("chests/")) return;
            LootPool.Builder pool = LootPool.lootPool().setRolls(ConstantValue.exactly(1)).when(LootItemRandomChanceCondition.randomChance(.15f)).when(() -> KNOWS_THE_GAME);
            for (String ns : List.of("firstmark", "museum", "workshop")) for (String id : HOME.get(ns)) if (!RARE.contains(id)) pool.add(LootItem.lootTableItem(stack(id, 1).getItem()).setWeight(ns.equals("firstmark") ? 3 : 1));
            table.withPool(pool);
        });
        JsonObject pell = Content.get("npcs", NS + "pell");
        if (pell != null) goods = Content.list(pell, "shop").deepCopy();
        ServerLifecycleEvents.SERVER_STARTING.register(s -> open = "?");
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 20 != 0) return;
            for (ServerPlayer p : server.getPlayerList().getPlayers()) if (p.isAlive() && !p.isSpectator()) {
                String ns = Worldkeepers.ns(p.level());
                if (HOME.containsKey(ns) && !ns.equals("firstmark") && !isOpen(server, ns)) Facts.set(server, "pantry:road_" + ns, "open");
                Papers.near(p);
                parcel(p);
            }
            if (pell != null) stock(server, pell);
        });
    }

    /** What it does, and which click. */
    private static String good(Item item) {
        String how = how(item), lore = item instanceof dev.worldkeepers.block.WkItem w ? Content.str(w.def, "lore", "") : "";
        return lore + (how == null ? "" : " " + how);
    }

    /** The Overworld's own chests ask who opens them. The condition is never written down, so it borrows a type. */
    private static final LootItemCondition KNOWS_THE_GAME = new LootItemCondition() {
        @Override
        public LootItemConditionType getType() {
            return LootItemConditions.RANDOM_CHANCE;
        }

        @Override
        public boolean test(LootContext c) {
            return c.getParamOrNull(LootContextParams.THIS_ENTITY) instanceof ServerPlayer p && !EventsSystem.fresh(p);
        }
    };

    private static boolean isOpen(MinecraftServer server, String ns) {
        return ns.equals("firstmark") || Facts.get(server, "pantry:road_" + ns).equals("open");
    }

    private static List<String> roads(MinecraftServer server) {
        return HOME.keySet().stream().filter(ns -> isOpen(server, ns)).toList();
    }

    /** The newest road first. */
    private static void stock(MinecraftServer server, JsonObject pell) {
        List<String> roads = roads(server);
        if (roads.toString().equals(open)) return;
        open = roads.toString();
        JsonArray all = new JsonArray();
        for (String ns : roads.reversed()) for (JsonElement t : goods) if (HOME.get(ns).stream().anyMatch(id -> t.getAsJsonArray().get(1).getAsString().startsWith(NS + id + "*"))) all.add(t);
        pell.add("shop", all);
    }

    /** Everything Pell can ever have. */
    public static String goods() {
        return String.valueOf(goods);
    }

    /** One line for the tooltip, or null. */
    public static String where(Item item) {
        var id = BuiltInRegistries.ITEM.getKey(item);
        if (!id.getNamespace().equals("pantry")) return null;
        for (var e : HOME.entrySet()) {
            int i = e.getValue().indexOf(id.getPath());
            if (i >= 0) return Content.str(Content.world(e.getKey()), "name", e.getKey()) + (i == e.getValue().size() - 1 ? ". Cooked, or in a chest there." : ". In chests there, or from Pell Quickly.");
        }
        return null;
    }

    /** Which click it wants, or null when it does nothing or already says so. Asked for the things of every world. */
    public static String how(Item item) {
        if (!(item instanceof dev.worldkeepers.block.WkItem w) || Content.str(w.def, "use", "").isEmpty() || item.components().has(net.minecraft.core.component.DataComponents.FOOD)) return null;
        if ((Content.str(w.def, "lore", "") + Content.str(w.def, "text", "")).toLowerCase(java.util.Locale.ROOT).contains("click")) return null;
        var id = BuiltInRegistries.ITEM.getKey(item);
        return id.getNamespace().equals("pantry") ? PantrySystem.HOW.getOrDefault(id.getPath(), "Right click uses it.") : "Right click uses it.";
    }

    /** One kind, one or two of it: mostly from here, sometimes carried in from another open road. */
    static ItemStack toy(ServerPlayer p) {
        var r = p.getRandom();
        List<String> roads = roads(p.server);
        String here = Worldkeepers.ns(p.level());
        List<String> all = HOME.get(HOME.containsKey(here) && r.nextInt(4) > 0 ? here : roads.get(r.nextInt(roads.size())));
        String id = all.get(r.nextInt(all.size()));
        if (RARE.contains(id) && r.nextInt(4) > 0) id = all.getFirst();
        return stack(id, stack(id, 1).getMaxStackSize() == 1 || RARE.contains(id) ? 1 : 1 + r.nextInt(2));
    }

    /** A thing that comes by parcel: what it is good for, and how many bosses come first. */
    private record Sample(String id, int n, int bosses, String good) {}

    private static final List<Sample> SAMPLES = List.of(
            new Sample("bee_jar", 2, 1, "Good in a fight: throw it at enemies, and five bees sting them for you."),
            new Sample("tea_for_two", 2, 1, "Good when you are hurt: drink it and it heals you, more with a friend or a pet near you."),
            new Sample("treasure_map", 1, 1, "Good for loot: use it, walk to the X, dig there and open the chest."),
            new Sample("scarecrow", 1, 3, "Good when there are too many: enemies hit it and not you, then it blows up."),
            new Sample("pocket_cage", 2, 3, "Good for help: throw it at a small or weak enemy to catch it. Throw it again, and it fights for you for a minute."),
            new Sample("merchant_bell", 1, 3, "Good for shopping: ring it, and Pell Quickly comes and sells you more things like the ones in the parcels."));

    /** One kind at a time, in a quiet minute, never before the first boss. */
    public static void parcel(ServerPlayer p) {
        CompoundTag t = Keeper.of(p).sub("pantry");
        int had = t.getInt("parcels");
        if (had >= SAMPLES.size() || Keeper.of(p).sub("bosses").size() < SAMPLES.get(had).bosses || !EventsSystem.turn(p)) return;
        t.putInt("parcels", had + 1);
        Sample in = SAMPLES.get(had);
        ItemStack s = stack(in.id, in.n);
        word(p.serverLevel(), top(p), "PARCEL!", GOLD, 1.8f);
        sound(p, "sfx.slide_down", 1, 1.2f);
        Blows.later(p, 10, o -> sound(o, "sfx.thud", 1, 1.2f));
        p.sendSystemMessage(Component.literal("A free sample from Pell Quickly: ").append(s.getHoverName()).append(in.n > 1 ? " x" + in.n + ". " : ". ").withColor(GOLD).append(Component.literal(in.good + " Each one works once.").withColor(0xE8E4DA)));
        known(p, in.id);
        give(p, s);
        if (had == 0) p.sendSystemMessage(Component.translatable("Press %s to use one from the belt, hold it to choose.", Component.keybind("Use from the belt (hold for the wheel)")).withColor(0xA0A8B8));
    }

    /** True the first time this player sees one of these. */
    private static boolean known(ServerPlayer p, String id) {
        CompoundTag seen = mine(p, "seen");
        if (seen.getBoolean(id)) return false;
        seen.putBoolean(id, true);
        return true;
    }
}
