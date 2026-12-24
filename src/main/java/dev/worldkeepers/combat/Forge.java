package dev.worldkeepers.combat;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.block.BlockSystem;
import dev.worldkeepers.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.*;
import java.util.function.UnaryOperator;

/** Everything the forge can do. Client and server make the same list from the same data, and the server checks again. */
public final class Forge {
    public enum Tab {WEAPONS, ARMOUR, UPGRADE, SEATS, RECIPES}

    public record Cost(String item, int need) {}

    /** The first step of every weapon, paid with what Firstmark has, so that nobody meets the first boss with a beginner's weapon. */
    public static final Cost FIRST = new Cost("firstmark:firstmark_steel", 3);

    /** group: rows with the same group are one line in the list, with several ways to pay. lock: why it cannot be done yet, or null. */
    public record Option(String key, Tab tab, String group, String way, ItemStack result, List<Cost> cost, String lock) {}

    private static Map<String, String> sources;

    private Forge() {}

    static void init() {
        Hooks.use("worldkeepers:forge", (p, level, pos, stack) -> {
            learn(p);
            Fx.send(p, new CombatNet.OpenForge());
            return true;
        });
    }

    // ---- what is open

    /** Null when the tier is open, else what is missing in plain words. */
    public static String lock(int tier, UnaryOperator<String> facts) {
        return switch (tier) {
            case 0, 1, 2 -> null;
            case 3 -> settled(1, 2, facts, "Act I");
            case 4 -> settled(2, 2, facts, "Act II");
            case 5 -> settled(3, 1, facts, "Act III");
            default -> facts.apply("empty_throne:resolution").equals(Facts.UNKNOWN) && facts.apply("worldkeepers:ending").equals(Facts.UNKNOWN) ? "Opens after the end of the story." : null;
        };
    }

    private static String settled(int act, int need, UnaryOperator<String> facts, String name) {
        int n = 0;
        for (String ns : Content.namespaces()) if (Content.integer(Content.world(ns), "act", -1) == act && !facts.apply(ns + ":resolution").equals(Facts.UNKNOWN)) n++;
        String told = facts.apply("worldkeepers:resolved_act" + act);
        if (told.matches("\\d+")) n = Math.max(n, Integer.parseInt(told));
        return n >= need ? null : "Settle " + need + (need == 1 ? " world" : " worlds") + " of " + name + " (" + n + "/" + need + ").";
    }

    /** Whoever has held a family's material knows the family. Blueprints set the flag "recipe:<family id>". */
    static void learn(ServerPlayer p) {
        CompoundTag flags = Keeper.of(p).sub("flags");
        boolean fresh = false;
        for (Family f : CombatSystem.FAMILIES.values()) {
            String key = "recipe:" + f.id;
            if (flags.getBoolean(key) || materials(f).stream().noneMatch(c -> carried(p, c.item) > 0)) continue;
            flags.putBoolean(key, true);
            fresh = true;
        }
        if (fresh) Keeper.of(p).sync();
    }

    private static boolean knows(CompoundTag keeper, Family f) {
        return f.home == 0 || keeper.getCompound("flags").getBoolean("recipe:" + f.id);
    }

    // ---- the list

    private static List<Cost> materials(Family f) {
        List<Cost> out = new ArrayList<>();
        add(out, f.json, "boss", 2);
        add(out, f.json, "metal", 8);
        add(out, f.json, "puzzle", f instanceof Genesis ? 3 : 1);
        return out;
    }

    private static void add(List<Cost> out, JsonObject json, String key, int n) {
        String id = Content.str(json, key, "");
        if (!id.isEmpty() && BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(id))) out.add(new Cost(id, n));
    }

    private static List<Cost> basic(Family f, int metal) {
        String id = Content.str(f.json, "metal", "");
        if (id.isEmpty() || !BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(id))) id = "minecraft:iron_ingot";
        return List.of(new Cost(id, metal), new Cost("minecraft:stick", 2));
    }

    public static List<Option> options(Player p, CompoundTag keeper, UnaryOperator<String> facts) {
        List<Option> out = new ArrayList<>();
        CombatSystem.WEAPONS.forEach((id, w) -> {
            if (w.family instanceof Relic) {
                if (Relic.owned(keeper, id) && carried(p, id) == 0) out.add(remake(id, w, Relic.best(keeper, id)));
            } else if (knows(keeper, w.family)) out.add(new Option("w:" + id, Tab.WEAPONS, id, "", new ItemStack(w), w.family.home == 0 ? basic(w.family, 4) : materials(w.family), lock(w.family.home, facts)));
        });
        Armour.ALL.forEach((id, a) -> {
            Family f = home(id);
            int home = CombatSystem.tier(new ItemStack(a));
            if (f == null || !knows(keeper, f)) return;
            out.add(new Option("a:" + id, Tab.ARMOUR, id, "", new ItemStack(a), home == 0 ? basic(f, metal(a)) : piece(f, a), lock(home, facts)));
        });
        Inventory inv = p.getInventory();
        List<Option> parts = new ArrayList<>();
        for (int slot = 0; slot < inv.getContainerSize(); slot++) {
            ItemStack s = inv.getItem(slot);
            if (s.getItem() instanceof Tiered && CombatSystem.tier(s) < 6) upgrades(out, s, slot, facts);
            if (s.getItem() instanceof Weapon || s.getItem() instanceof Armour.Piece) parts.add(new Option("q:" + slot, Tab.UPGRADE, "q" + slot, "", s.copy(), List.of(new Cost("worldkeepers:coin", 10 + 8 * CombatSystem.tier(s))), null));
            int seats = seats(s);
            for (int i = 0; i < seats; i++) seat(out, p, s, slot, i);
        }
        out.addAll(parts);
        var recipes = BlockSystem.recipes("forge");
        for (int i = 0; i < recipes.size(); i++) {
            var r = recipes.get(i);
            ItemStack result = r.result();
            List<Cost> cost = r.ingredients().stream().map(x -> new Cost(BuiltInRegistries.ITEM.getKey(x.getItem()).toString(), x.getCount())).toList();
            if (!result.isEmpty() && cost.stream().noneMatch(c -> c.item.equals("minecraft:air"))) out.add(new Option("r:" + i, Tab.RECIPES, "r" + i, "", result, cost, null));
        }
        return out;
    }

    /** One that was lost, as good as it was. Its world's materials pay for it, or coins where the world has none. */
    private static Option remake(String id, Weapon w, int tier) {
        ItemStack again = new ItemStack(w);
        again.set(CombatSystem.TIER, tier);
        Family f = home(id);
        List<Cost> cost = f == null || f.home == 0 ? List.of() : materials(f);
        if (cost.isEmpty()) cost = List.of(new Cost("worldkeepers:coin", 40), new Cost("minecraft:iron_ingot", 8));
        return new Option("w:" + id, Tab.WEAPONS, id, "", again, cost, null);
    }

    private static void upgrades(List<Option> out, ItemStack s, int slot, UnaryOperator<String> facts) {
        int next = CombatSystem.tier(s) + 1;
        ItemStack result = s.copy();
        result.set(CombatSystem.TIER, next);
        // Ascended has no act of its own: the last one pays for it.
        int from = Math.min(next, 5);
        if (next == 1 && s.getItem() instanceof Weapon) out.add(new Option("u:" + slot + ":first", Tab.UPGRADE, "u" + slot, itemName(FIRST.item), result, List.of(FIRST), null));
        for (Family f : CombatSystem.FAMILIES.values()) {
            if (f.home != from || f instanceof Relic) continue;
            List<Cost> own = ((Tiered) s.getItem()).cost(f);
            List<Cost> cost = new ArrayList<>(s.getItem() instanceof Armour.Piece a ? piece(f, a) : own != null ? own : materials(f));
            if (next == 6 && BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse("museum:unspent_hour"))) cost.add(new Cost("museum:unspent_hour", 1));
            if (!cost.isEmpty()) out.add(new Option("u:" + slot + ":" + f.id, Tab.UPGRADE, "u" + slot, itemName(cost.getFirst().item), result, cost, lock(next, facts)));
        }
    }

    private static int metal(Armour.Piece a) {
        return switch (a.getType()) {
            case HELMET, BOOTS -> 3;
            case CHESTPLATE -> 6;
            default -> 5;
        };
    }

    private static List<Cost> piece(Family f, Armour.Piece a) {
        List<Cost> out = new ArrayList<>();
        add(out, f.json, "metal", metal(a));
        if (a.getType() == net.minecraft.world.item.ArmorItem.Type.CHESTPLATE) add(out, f.json, "boss", 1);
        return out;
    }

    /** The family whose materials make this world's armour. */
    private static Family home(String armour) {
        String ns = armour.substring(0, armour.indexOf(':'));
        for (Family f : CombatSystem.FAMILIES.values()) if (f.id.startsWith(ns + ":") && !(f instanceof Relic)) return f;
        return ns.equals("firstmark") ? CombatSystem.FAMILIES.get("worldkeepers:keeper") : null;
    }

    static int seats(ItemStack s) {
        if (s.getItem() instanceof Weapon w) return w.family instanceof Genesis ? 2 : 0;
        return s.getItem() instanceof Armour.Piece a && a.getType() == net.minecraft.world.item.ArmorItem.Type.CHESTPLATE && Effects.id(Content.str(a.json, "effect", "")).equals("workshop:extra_seat") ? 1 : 0;
    }

    private static void seat(List<Option> out, Player p, ItemStack s, int slot, int i) {
        List<String> now = Genesis.seats(s);
        String group = "s" + slot + ":" + i;
        Set<String> seen = new LinkedHashSet<>();
        for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
            ItemStack m = p.getInventory().getItem(k);
            String id = BuiltInRegistries.ITEM.getKey(m.getItem()).toString();
            if (m.isEmpty() || id.equals(now.get(i)) || Genesis.fits(id) == null || !seen.add(id)) continue;
            out.add(new Option("s:" + slot + ":" + i + ":" + id, Tab.SEATS, group, itemName(id), seated(s, i, id), List.of(new Cost(id, 1)), null));
        }
        if (!now.get(i).isEmpty()) out.add(new Option("s:" + slot + ":" + i + ":", Tab.SEATS, group, "Take out", seated(s, i, ""), List.of(), null));
        else if (seen.isEmpty()) out.add(new Option("s:" + slot + ":" + i + ":", Tab.SEATS, group, "", s.copy(), List.of(), "Holds one thing from any world: metal, or what a boss or a puzzle left you. You get it back."));
    }

    private static ItemStack seated(ItemStack s, int i, String id) {
        ItemStack out = s.copy();
        List<String> seats = Genesis.seats(s);
        seats.set(i, id);
        out.set(CombatSystem.SEATS, List.copyOf(seats));
        return out;
    }

    // ---- words

    public static String itemName(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id))).getHoverName().getString();
    }

    /** Where a material comes from, as short as possible. */
    public static String where(String id) {
        if (sources == null) {
            Map<String, String> out = new HashMap<>(Map.of("worldkeepers:coin", "Sell something, or beat somebody"));
            for (String ns : Content.namespaces()) {
                String world = Content.str(Content.world(ns), "name", "");
                String in = world.isEmpty() ? "" : ", " + world;
                for (JsonObject b : Content.objects(Content.file(ns), "blocks")) if (Content.list(b, "ore").size() > 0) out.putIfAbsent(Content.list(b, "ore").get(0).getAsString(), "Ore" + in);
                for (JsonObject m : Content.objects(Content.file(ns), "mobs")) for (String key : new String[]{"first", "drops"}) for (JsonElement d : Content.list(m, key)) {
                    if (d instanceof JsonArray a && !a.isEmpty()) out.putIfAbsent(a.get(0).getAsString(), Content.str(m, "name", "?") + in);
                }
                for (JsonObject r : Content.objects(Content.file(ns), "recipes")) out.putIfAbsent(Content.str(r, "out", ""), (Content.str(r, "at", "hand").equals("cook") ? "Smelt it" : "Craft it") + in);
                Content.obj(Content.file(ns), "loot").entrySet().forEach(e -> e.getValue().getAsJsonArray().forEach(x -> out.putIfAbsent(x.getAsJsonArray().get(0).getAsString(), "Chests" + in)));
            }
            sources = out;
        }
        String known = sources.get(id), world = Content.str(Content.world(id.substring(0, id.indexOf(':'))), "name", "");
        return known != null ? known : world.isEmpty() ? "" : world;
    }

    /** The off hand counts as well. {@link #pay} takes from the same places. */
    public static int carried(Player p, String id) {
        return p.getInventory().countItem(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
    }

    public static void pay(Player p, List<Cost> cost) {
        for (Cost c : cost) {
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(c.item));
            p.getInventory().clearOrCountMatchingItems(s -> s.is(item), c.need, p.inventoryMenu.getCraftSlots());
        }
    }

    /** Still called by the tour in client/ui/QaStart. */
    public static int count(Player p, String id) {
        return carried(p, id);
    }

    public static boolean pays(Player p, Option o) {
        return o.lock == null && (p.getAbilities().instabuild || o.cost.stream().allMatch(c -> carried(p, c.item) >= c.need));
    }

    // ---- the work

    /** Does one option for real. Nothing is taken before the result is certain. */
    static boolean make(ServerPlayer p, String key) {
        if (!p.isAlive() || p.isSpectator() || !near(p)) return false;
        Option o = options(p, Keeper.of(p).tag(), k -> Facts.get(p.server, k)).stream().filter(x -> x.key.equals(key)).findFirst().orElse(null);
        if (o == null || o.result.isEmpty() || !pays(p, o)) return false;
        Inventory inv = p.getInventory();
        String[] part = key.split(":", 4);
        ItemStack result = o.result.copy();
        if (!p.getAbilities().instabuild) pay(p, o.cost);
        boolean reroll = part[0].equals("q");
        if (reroll) Quirks.roll(result, p.getRandom(), .4f);
        switch (o.tab) {
            case UPGRADE -> inv.setItem(Integer.parseInt(part[1]), result);
            case SEATS -> {
                String old = Genesis.seats(inv.getItem(Integer.parseInt(part[1]))).get(Integer.parseInt(part[2]));
                inv.setItem(Integer.parseInt(part[1]), result);
                if (!old.isEmpty()) inv.placeItemBackInInventory(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(old))));
            }
            default -> {
                result.onCraftedBy(p.level(), p, result.getCount());
                inv.placeItemBackInInventory(result.copy());
            }
        }
        String id = BuiltInRegistries.ITEM.getKey(result.getItem()).toString();
        if (o.tab != Tab.SEATS && !reroll) Hooks.signal(p, "craft:" + id, o.tab == Tab.UPGRADE ? 1 : o.result.getCount());
        if (o.tab == Tab.UPGRADE && !reroll) Hooks.signal(p, "worldkeepers:upgraded");
        learn(p);
        if (o.tab != Tab.SEATS) works(p);
        p.inventoryMenu.broadcastChanges();
        Strike.sound(p, p.position(), SoundEvents.ANVIL_USE, .7f, 1.1f);
        Strike.sound(p, p.position(), SoundEvents.SMITHING_TABLE_USE, 1, 1);
        Strike.puff(p, p.position().add(p.getLookAngle().scale(1.5)).add(0, 1.2, 0), ParticleTypes.LAVA, 8, .3, 0);
        if (o.tab != Tab.SEATS) Strike.say(p, p.getEyePosition().add(p.getLookAngle().scale(2)), reroll ? Quirks.of(result).getFirst().note().toUpperCase(Locale.ROOT) + "!" : o.tab == Tab.UPGRADE ? Balance.TIERS[CombatSystem.tier(result)].toUpperCase(Locale.ROOT) + "!" : "CLANG!", 0xF2B45A, 1.2f);
        return true;
    }

    /** The tenth piece of work: the forge returns the favour. */
    private static void works(ServerPlayer p) {
        CompoundTag tag = Keeper.of(p).tag();
        tag.putInt("forged", tag.getInt("forged") + 1);
        Weapon gift = CombatSystem.WEAPONS.get("worldkeepers:makers_mark");
        // Owning it is only noticed once it is carried, so the gift has to be marked as made here.
        if (tag.getInt("forged") < 10 || gift == null || tag.getBoolean("forge_gift") || Relic.owned(tag, "worldkeepers:makers_mark")) return;
        tag.putBoolean("forge_gift", true);
        dev.worldkeepers.story.StorySystem.give(p, new ItemStack(gift));
        p.sendSystemMessage(net.minecraft.network.chat.Component.literal("A note lies on the forge. \"Ten pieces, and not one came back. That's my mark. Hit things with it. M.\""));
    }

    /** The screen only opens at a forge, so work only happens at one. */
    private static boolean near(ServerPlayer p) {
        if (Boolean.getBoolean("fabric-api.gametest")) return true;
        for (var pos : net.minecraft.core.BlockPos.withinManhattan(p.blockPosition(), 8, 6, 8)) {
            JsonObject b = Content.get("blocks", BuiltInRegistries.BLOCK.getKey(p.level().getBlockState(pos).getBlock()).toString());
            if (b != null && Content.str(b, "use", "").equals("worldkeepers:forge")) return true;
        }
        return p.isCreative();
    }
}
