package dev.worldkeepers.combat;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.worldkeepers.core.*;
import dev.worldkeepers.gear.ToolSteps;
import dev.worldkeepers.storage.Backpack;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.*;

/** Where things get better, like a smithing table: a thing, what goes onto it, what comes out. Everything stands on the things themselves, nobody's bag changes. */
public final class Forge {
    public record Cost(String item, int need) {}

    /** out: what one takes. left: what lies beside it afterwards, null when one of it is used up. */
    public record Done(ItemStack out, ItemStack left) {}

    /** What becomes of a thing and what is put to it, null when the two do not fit. Changes neither. */
    public interface Rule {
        Done of(ItemStack thing, ItemStack add);
    }

    private static final List<Rule> RULES = new ArrayList<>();
    private static final Set<String> UPGRADES = new HashSet<>();
    private static Map<String, String> from;

    private Forge() {}

    /** Call it in an init() that runs on both sides. */
    public static void add(Rule rule) {
        RULES.add(rule);
    }

    static void init() {
        ForgeMenu.init();
        for (String ns : Design.section("worlds").keySet()) for (JsonObject u : Content.objects(Design.world(ns), "upgrades")) UPGRADES.add(Content.str(u, "id", ""));
        add(Forge::set);
        add(Forge::backpack);
        Hooks.use("worldkeepers:forge", (p, level, pos, stack) -> {
            p.openMenu(new SimpleMenuProvider((id, bag, who) -> new ForgeMenu(id, bag, ContainerLevelAccess.create(level, pos)), Component.literal("Forge")));
            return true;
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            four(handler.player);
            counted(handler.player);
        });
    }

    /** What lies in both slots makes this, or null. */
    public static Done combine(ItemStack thing, ItemStack add) {
        if (thing.isEmpty() || add.isEmpty()) return null;
        for (Rule r : RULES) if (r.of(thing, add) instanceof Done d) return d;
        return null;
    }

    /** Weapons and armor of a set, tools and backpacks. */
    static boolean thing(ItemStack s) {
        return !Sets.worldOf(s).isEmpty() || ToolSteps.Kind.of(s) != null || !Backpack.upgrade(s).isEmpty();
    }

    /** The upgrades, and an older weapon or piece of armor that gives its enchantments away. */
    static boolean adds(ItemStack s) {
        String id = BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
        return UPGRADES.contains(id) || Backpack.UPS.get().contains(id) || !Sets.worldOf(s).isEmpty() && s.isEnchanted();
    }

    /** One level at a time. */
    private static Done set(ItemStack thing, ItemStack add) {
        String ns = Sets.worldOf(thing);
        int level = Sets.level(thing);
        if (ns.isEmpty() || level >= Sets.MOST || !add.is(Sets.item(Sets.needs(ns, Sets.trackOf(thing), level + 1)))) return null;
        ItemStack out = thing.copyWithCount(1);
        out.set(CombatSystem.LEVEL, level + 1);
        return new Done(out, null);
    }

    /** One size bigger, with everything in it. */
    private static Done backpack(ItemStack thing, ItemStack add) {
        String up = Backpack.upgrade(thing);
        return up.isEmpty() || !add.is(Sets.item(up)) ? null : new Done(Backpack.next(thing), null);
    }

    /** Somebody took it out of the forge. */
    static void taken(ServerPlayer p, ItemStack out) {
        Sets.took(p, out);
        ToolSteps.notice(p, List.of(out));
        Strike.puff(p, p.position().add(p.getLookAngle().scale(1.5)).add(0, 1.2, 0), ParticleTypes.LAVA, 8, .3, 0);
        Hooks.signal(p, "worldkeepers:upgraded");
    }

    /** Until 0.4.2 one upgrade was enough for all four tools or pieces of armor. Now each takes its own, so whoever has some gets four for one, once. */
    private static void four(ServerPlayer p) {
        if (Keeper.of(p).flag("forge:four")) return;
        Keeper.of(p).flag("forge:four", true);
        for (Container bag : List.of(p.getInventory(), p.getEnderChestInventory())) for (int i = 0; i < bag.getContainerSize(); i++) {
            ItemStack s = bag.getItem(i);
            if (batch(s) == 1) continue;
            int more = s.getCount() * 3, here = Math.min(more, s.getMaxStackSize() - s.getCount());
            s.grow(here);
            if (more > here) p.getInventory().placeItemBackInInventory(s.copyWithCount(more - here));
        }
    }

    /** The first 0.4.3 did not count what was taken out by Shift-click, so what somebody carries counts once. */
    static void counted(ServerPlayer p) {
        if (Keeper.of(p).flag("forge:counted")) return;
        Keeper.of(p).flag("forge:counted", true);
        for (Container bag : List.of(p.getInventory(), p.getEnderChestInventory())) for (int i = 0; i < bag.getContainerSize(); i++) Sets.took(p, bag.getItem(i));
    }

    /** How many of an upgrade are made at once: one for each tool or each piece of armor. */
    public static int batch(ItemStack s) {
        String id = BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
        return UPGRADES.contains(id) && !id.contains(":weapon_up_") ? 4 : 1;
    }

    // ---- words

    public static String itemName(String id) {
        return id.isEmpty() ? "" : new ItemStack(Sets.item(id)).getHoverName().getString();
    }

    /** Where a thing comes from, in the words of the plan. */
    public static String where(String id) {
        if (from == null) {
            Map<String, String> out = new HashMap<>();
            for (var w : Design.section("worlds").entrySet()) for (JsonObject raw : Content.objects(w.getValue().getAsJsonObject(), "raws")) out.putIfAbsent(Content.str(raw, "id", ""), Content.str(raw, "how", ""));
            from = out;
        }
        String known = from.get(id);
        if (known != null) return known;
        List<Cost> parts = parts(id);
        if (parts.isEmpty()) return "";
        StringJoiner out = new StringJoiner(", ", "Made from ", ".");
        parts.forEach(c -> out.add(c.need + " " + itemName(c.item)));
        return out.toString();
    }

    /** What the plan makes a thing from. Empty for what is not made. */
    public static List<Cost> parts(String id) {
        String ns = id.substring(0, Math.max(0, id.indexOf(':')));
        List<JsonObject> all = new ArrayList<>(Content.objects(Design.world(ns), "recipes"));
        for (JsonElement w : Content.list(Design.section("weapons"), ns)) all.add(w.getAsJsonArray().get(2).getAsJsonObject());
        for (JsonObject r : all) {
            if (!Content.str(r, "out", "").equals(id)) continue;
            List<Cost> out = new ArrayList<>();
            for (JsonElement in : Content.list(r, "ins")) out.add(new Cost(in.getAsJsonArray().get(0).getAsString(), in.getAsJsonArray().get(1).getAsInt()));
            return out;
        }
        return List.of();
    }

    // ---- paying

    /** The off hand counts as well. {@link #pay} takes from the same places. */
    public static int carried(Player p, String id) {
        return p.getInventory().countItem(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
    }

    /** Takes nothing from somebody in creative mode. */
    public static void pay(Player p, List<Cost> cost) {
        if (p.getAbilities().instabuild) return;
        for (Cost c : cost) {
            Item item = Sets.item(c.item);
            p.getInventory().clearOrCountMatchingItems(s -> s.is(item), c.need, p.inventoryMenu.getCraftSlots());
        }
    }
}
