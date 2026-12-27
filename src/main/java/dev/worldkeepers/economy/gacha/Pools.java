package dev.worldkeepers.economy.gacha;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.combat.Extras;
import dev.worldkeepers.combat.Forge;
import dev.worldkeepers.combat.Relic;
import dev.worldkeepers.combat.Sets;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.enchanting.Enchanting;
import dev.worldkeepers.gear.ToolSteps;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.*;
import java.util.function.Predicate;

import static dev.worldkeepers.core.Content.*;

/** What the four banners of one world hold for one player at this moment. Things they own for good are not in it. */
public final class Pools {
    public static final int MATERIAL = 0, BOOK = 1, GEAR = 2, WEAPON = 3;
    private static final List<String> ARMOR = List.of("set_helmet", "set_chest", "set_legs", "set_boots");
    /** What tells that somebody has a thing for good: the signal and the id of the thing. */
    public static final Map<String, String> LASTING = new HashMap<>();

    static {
        Design.section("worlds").keySet().forEach(Pools::lasting);
    }

    private final ServerPlayer p;
    private final RandomSource random;
    private final String ns;
    private final JsonObject world, plan, prize = obj(Design.section("coins"), "prize");
    private final Map<String, String> kinds = new LinkedHashMap<>();

    public Pools(ServerPlayer p, String ns) {
        this.p = p;
        this.ns = ns;
        random = p.getRandom();
        world = Design.world(ns);
        plan = obj(Design.section("gacha"), ns);
        for (JsonObject r : objects(world, "raws")) if (exists(str(r, "id", ""))) kinds.put(str(r, "id", ""), str(r, "kind", ""));
    }

    private static void lasting(String ns) {
        for (JsonObject u : objects(Design.world(ns), "upgrades")) {
            String track = str(u, "track", ""), id = str(u, "id", "");
            LASTING.put("made:" + id, id);
            LASTING.put((track.equals("tools") ? "tools:" + ns : "set:" + ns + ":" + track) + ":" + integer(u, "step", 0), id);
        }
        farming(ns).forEach(i -> LASTING.put("made:" + i, i));
        ARMOR.forEach(i -> LASTING.put("made:" + ns + ":" + i, ns + ":" + i));
        for (JsonElement w : list(Design.section("weapons"), ns)) LASTING.put("made:" + out(w), out(w));
    }

    private static String out(JsonElement weapon) {
        return str(weapon.getAsJsonArray().get(2).getAsJsonObject(), "out", "");
    }

    private static List<String> farming(String ns) {
        List<String> out = new ArrayList<>();
        for (JsonElement s : list(Design.section("farming"), "steps")) for (JsonElement e : s.getAsJsonArray().get(2).getAsJsonArray()) {
            JsonArray row = e.getAsJsonArray();
            String id = row.get(1).getAsString();
            if (row.get(0).getAsString().equals(ns)) out.add(id.startsWith("farm:") ? "tonifarming" + id.substring(4) : id.contains(":") ? id : ns + ":" + id);
        }
        return out;
    }

    public static boolean exists(String id) {
        ResourceLocation at = ResourceLocation.tryParse(id);
        return at != null && BuiltInRegistries.ITEM.containsKey(at);
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    private static List<ItemStack> stacks(String id, int n) {
        List<ItemStack> out = new ArrayList<>();
        for (int most = item(id).getDefaultMaxStackSize(); n > 0; n -= most) out.add(new ItemStack(item(id), Math.min(n, most)));
        return out;
    }

    private <T> T any(List<T> of) {
        return of.isEmpty() ? null : of.get(random.nextInt(of.size()));
    }

    // ---- what somebody has

    private boolean owns(String id) {
        if (Keeper.of(p).sub(Gacha.KEY).getCompound("got").getBoolean(id) || Extras.has(p, id) || p.getInventory().hasAnyMatching(s -> s.is(item(id)))) return true;
        for (JsonObject u : objects(world, "upgrades")) {
            if (!str(u, "id", "").equals(id)) continue;
            int step = integer(u, "step", 0);
            String track = str(u, "track", "");
            return track.equals("tools") ? p.getInventory().hasAnyMatching(s -> ToolSteps.has(s, ns, step)) : Sets.level(p, ns, track) >= step;
        }
        return false;
    }

    /** The next step of each track that is still missing, of those the test lets through. */
    private List<String> next(Predicate<JsonObject> of) {
        Map<String, String> out = new LinkedHashMap<>();
        for (JsonObject u : objects(world, "upgrades")) {
            String id = str(u, "id", "");
            if (of.test(u) && exists(id) && !owns(id)) out.putIfAbsent(str(u, "track", ""), id);
        }
        return List.copyOf(out.values());
    }

    // ---- the prizes, from common to legendary. Null when nothing of the kind is left.

    private List<ItemStack> portion(List<String> of) {
        String id = any(of.stream().filter(kinds::containsKey).toList());
        return id == null ? null : stacks(id, integer(prize, kinds.get(id), 1));
    }

    private List<String> kind(boolean chests) {
        return kinds.keySet().stream().filter(i -> chests ? kinds.get(i).equals("loot") : prize.has(kinds.get(i)) && !List.of("loot", "scavenge").contains(kinds.get(i))).toList();
    }

    private List<ItemStack> gather() {
        return portion(kind(false));
    }

    /** Things for the next level of weapon or armor. */
    private List<ItemStack> forNext(boolean weapon) {
        List<String> first = weapon ? next(u -> str(u, "track", "").equals("weapon")) : List.of();
        String up = any(!first.isEmpty() ? first : next(u -> !str(u, "track", "").equals("tools")));
        List<ItemStack> out = up == null ? null : portion(strings(obj(plan, "need"), up));
        return out == null ? gather() : out;
    }

    private List<ItemStack> chests() {
        Map<String, Integer> n = new LinkedHashMap<>();
        if (!kind(true).isEmpty()) for (int i = 0; i < 3; i++) n.merge(any(kind(true)), 1, Integer::sum);
        return n.isEmpty() ? null : n.entrySet().stream().flatMap(e -> stacks(e.getKey(), e.getValue()).stream()).toList();
    }

    private List<ItemStack> metal(int times) {
        String id = str(plan, "metal", "");
        return exists(id) ? stacks(id, times * integer(plan, "stack", 1)) : null;
    }

    private List<ItemStack> tool() {
        List<String> farm = farming(ns).stream().filter(i -> exists(i) && !owns(i)).toList();
        List<String> kits = next(u -> strings(plan, "kits").contains(str(u, "id", "")));
        String id = any(farm.isEmpty() || !kits.isEmpty() && random.nextBoolean() ? kits : farm);
        if (id == null) return null;
        List<ItemStack> out = new ArrayList<>(stacks(id, Forge.batch(new ItemStack(item(id))))), more = forNext(false);
        if (more != null) out.addAll(more);
        return out;
    }

    private ItemStack book(String name, int level) {
        return Enchanting.book(p.registryAccess(), name, level);
    }

    private static List<ItemStack> one(ItemStack s) {
        return s == null || s.isEmpty() ? null : List.of(s);
    }

    private List<ItemStack> special() {
        return one(any(objects(obj(Design.section("enchants"), "worlds"), ns).stream().map(e -> book(str(e, "name", ""), 1)).filter(s -> !s.isEmpty()).toList()));
    }

    private List<ItemStack> basic() {
        List<ItemStack> all = new ArrayList<>();
        for (JsonElement e : list(Design.section("enchants"), "basic")) all.add(book(e.getAsJsonArray().get(0).getAsString(), 1));
        return one(any(all.stream().filter(s -> !s.isEmpty()).toList()));
    }

    /** "12 Bottles of Experience": the number stands only in the words of the plan. */
    private List<ItemStack> bottles() {
        String words = objects(plan, "banners").get(BOOK).getAsJsonArray("rows").get(0).getAsJsonArray().get(2).getAsString();
        return List.of(new ItemStack(Items.EXPERIENCE_BOTTLE, Integer.parseInt(words.substring(0, words.indexOf(' ')))));
    }

    /** Below legendary. Never null: with nothing left on a banner it gives what the Material Banner would, and at the very end the gathered things. */
    public List<ItemStack> prize(int banner, int rarity) {
        List<ItemStack> out = switch (banner * 10 + rarity) {
            case 10 -> bottles();
            case 11 -> basic();
            case 12 -> special();
            case 20 -> forNext(false);
            case 21 -> tool();
            case 22 -> {
                String up = any(next(u -> strings(plan, "ups").contains(str(u, "id", ""))));
                yield up == null ? null : stacks(up, Forge.batch(new ItemStack(item(up))));
            }
            case 30 -> random.nextBoolean() ? forNext(true) : random.nextBoolean() ? bottles() : basic();
            default -> null;
        };
        if (out == null) out = rarity == 0 ? gather() : rarity == 1 ? chests() : metal(1);
        return out == null ? List.of() : out;
    }

    /** The big prizes that can still come. Without any left it is the crate, and nothing on the Weapon Banner. */
    public List<GachaNet.Big> big(int banner) {
        List<GachaNet.Big> out = new ArrayList<>();
        if (banner == BOOK) for (JsonObject e : objects(obj(Design.section("enchants"), "worlds"), ns)) {
            int top = integer(e, "levels", 1);
            ItemStack s = book(str(e, "name", ""), top);
            if (!s.isEmpty()) out.add(new GachaNet.Big(str(e, "name", ""), str(e, "name", "") + (top > 1 ? " " + top : ""), 3, List.of(s)));
        }
        if (banner == GEAR) {
            List<List<String>> weapons = new ArrayList<>();
            for (JsonElement e : list(Design.section("weapons"), ns)) {
                JsonArray w = e.getAsJsonArray();
                if (!w.get(1).getAsString().equalsIgnoreCase(Keeper.of(p).tag().getString("class"))) continue;
                // Hammer and shield are one weapon.
                if (w.get(0).getAsString().equals("shield") && !weapons.isEmpty()) weapons.getLast().add(out(e));
                else weapons.add(new ArrayList<>(List.of(out(e))));
            }
            weapons.forEach(w -> gear(out, w.getFirst(), "", w));
            gear(out, "armor", "The whole " + str(obj(world, "gearset"), "name", "") + " armor", ARMOR.stream().map(i -> ns + ":" + i).toList());
        }
        if (banner == WEAPON) {
            for (Extras.Extra x : Extras.ALL.values()) if (winnable(x)) out.add(new GachaNet.Big(x.id(), strength(x) > 0 ? x.name() + ", stronger" : "", x.rank() + 1, List.of(Relic.forge(new ItemStack(item(x.id())), ns))));
            out.sort(Comparator.comparingInt(b -> -b.rarity()));
        } else if (out.isEmpty()) {
            List<ItemStack> crate = new ArrayList<>(Objects.requireNonNullElse(metal(3), List.of()));
            kind(true).forEach(i -> crate.addAll(stacks(i, 2)));
            out.add(new GachaNet.Big("crate", "A big crate", 3, crate));
        }
        return out;
    }

    private void gear(List<GachaNet.Big> out, String key, String name, List<String> ids) {
        List<String> open = ids.stream().filter(i -> exists(i) && !owns(i)).toList();
        if (!open.isEmpty()) out.add(new GachaNet.Big(key, name, 3, open.stream().map(i -> new ItemStack(item(i))).toList()));
    }

    // ---- special weapons

    /** Of their class, from this world or one before it, and new or stronger than theirs. */
    private boolean winnable(Extras.Extra x) {
        int here = Design.layer(ns);
        return x.clazz().equalsIgnoreCase(Keeper.of(p).tag().getString("class")) && exists(x.id()) && Design.layer(x.world()) <= here && strength(x) < here;
    }

    /** The layer of the world their own one is as strong as, 0 if they never had it. */
    private int strength(Extras.Extra x) {
        int kept = Keeper.of(p).sub(Gacha.KEY).getCompound("forged").getInt(x.id());
        List<ItemStack> with = Bags.all(p, item(x.id()));
        if (with.isEmpty() && kept == 0 && !owns(x.id())) return 0;
        return with.stream().mapToInt(s -> s.getOrDefault(CombatSystem.FORGED, 0)).reduce(Math.max(kept, Design.layer(x.world())), Math::max);
    }

    /** The prize is theirs: what they have with them gets stronger, else they get one. Returns what the capsule shows. */
    ItemStack win(String id) {
        boolean with = !Bags.all(p, item(id)).isEmpty();
        ItemStack out = Relic.forge(new ItemStack(item(id)), ns);
        if (with) Bags.change(p, item(id), s -> Relic.forge(s, ns));
        else p.getInventory().placeItemBackInInventory(out.copy());
        CompoundTag t = Keeper.of(p).sub(Gacha.KEY), forged = t.getCompound("forged");
        forged.putInt(id, Design.layer(ns));
        t.put("forged", forged);
        return out;
    }

    boolean raw(String id) {
        return kinds.containsKey(id);
    }
}
