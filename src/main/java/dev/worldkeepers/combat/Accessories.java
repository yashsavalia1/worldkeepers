package dev.worldkeepers.combat;

import com.google.gson.JsonObject;
import dev.emi.trinkets.api.SlotReference;
import dev.emi.trinkets.api.Trinket;
import dev.emi.trinkets.api.TrinketEnums;
import dev.emi.trinkets.api.TrinketInventory;
import dev.emi.trinkets.api.TrinketsApi;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.gear.Artifacts;
import dev.worldkeepers.ride.Ride;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

import java.util.*;

/** Seven small things worn next to the armour, in the places of the Trinkets mod. They stay with their owner through death. */
public final class Accessories {
    /** What fits where, in the order of {@link #ids}. */
    public static final String[] PLACES = {"amulet", "ring", "ring", "belt", "charm", "charm", "charm"};
    public static final int SLOTS = PLACES.length;
    /** Group and slot of Trinkets for each place. A group each, because only the first place of a group is always on show. */
    private static final String[][] AT = {{"amulet", "amulet"}, {"ring", "ring"}, {"ring2", "ring"}, {"belt", "belt"}, {"charm", "charm"}, {"charm2", "charm"}, {"charm3", "charm"}};
    public static final Map<String, Worn> ALL = new LinkedHashMap<>();
    /** Plain items of the plan that have a place too. */
    private static final Map<String, String> MORE = Map.of("firstmark:purse", "purse", "firstmark:money_amulet", "amulet");

    private Accessories() {}

    static {
        TrinketsApi.registerTrinketPredicate(Worldkeepers.id("place"), (stack, ref, who) -> {
            Ride.Gear tool = Ride.gear(stack);
            if (tool != null) return TriState.of(tool.key().equals(ref.inventory().getSlotType().getGroup()));
            String more = MORE.get(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            if (more != null) return TriState.of(more.equals(ref.inventory().getSlotType().getGroup()));
            return !(stack.getItem() instanceof Worn w) ? TriState.DEFAULT : TriState.of(fits(w, ref) && !twice(w, ref, who));
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> move(handler.player));
    }

    /** After all items are there. They stay with their owner through death, like everything worn. */
    public static void init() {
        MORE.keySet().forEach(id -> BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).ifPresent(item -> TrinketsApi.registerTrinket(item, new Trinket() {
            @Override
            public TrinketEnums.DropRule getDropRule(ItemStack stack, SlotReference ref, LivingEntity who) {
                return TrinketEnums.DropRule.KEEP;
            }
        })));
    }

    /** Puts on what lies in this place of the bag. What was worn there comes back into the bag. */
    public static boolean wear(ServerPlayer p, String key, int from) {
        ItemStack held = p.getInventory().getItem(from), old = tool(p, key);
        if (old == null || held.isEmpty() || old.is(held.getItem())) return false;
        old = old.copy();
        tool(p, key, held.split(1));
        if (!old.isEmpty()) p.getInventory().placeItemBackInInventory(old);
        Fx.sound(p.level(), p.position(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1, 1.2f);
        return true;
    }

    public static final class Worn extends Item implements Trinket {
        /** slot: charm, ring, amulet or belt. */
        public final String id, effect, slot;
        public final JsonObject json;

        Worn(JsonObject json) {
            super(new Properties().stacksTo(1).fireResistant());
            this.json = json;
            id = Content.str(json, "id", "");
            effect = Content.str(json, "effect", "");
            slot = Content.str(json, "slot", "charm");
            ALL.put(id, this);
            TrinketsApi.registerTrinket(this, this);
        }

        @Override
        public boolean canEquip(ItemStack stack, SlotReference ref, LivingEntity who) {
            return fits(this, ref) && !twice(this, ref, who);
        }

        @Override
        public TrinketEnums.DropRule getDropRule(ItemStack stack, SlotReference ref, LivingEntity who) {
            return TrinketEnums.DropRule.KEEP;
        }

        @Override
        public Holder<SoundEvent> getEquipSound(ItemStack stack, SlotReference ref, LivingEntity who) {
            return SoundEvents.ARMOR_EQUIP_GOLD;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (player instanceof ServerPlayer p) {
                boolean worn = equip(p, hand == InteractionHand.MAIN_HAND ? p.getInventory().selected : Inventory.SLOT_OFFHAND, -1);
                p.displayClientMessage(Component.literal(worn ? "You wear it now. You find it next to your picture in the inventory." : "You already wear one."), true);
                return worn ? InteractionResultHolder.success(p.getItemInHand(hand)) : InteractionResultHolder.fail(stack);
            }
            return InteractionResultHolder.consume(stack);
        }

        @Override
        public Component getName(ItemStack stack) {
            return Artifacts.name(this, stack, super.getName(stack));
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> out, TooltipFlag flag) {
            Artifacts.tooltip(this, stack, out);
        }
    }

    private static boolean fits(Worn w, SlotReference ref) {
        for (int i = 0; i < SLOTS; i++) if (AT[i][0].equals(ref.inventory().getSlotType().getGroup()) && AT[i][1].equals(ref.inventory().getSlotType().getName())) return PLACES[i].equals(w.slot);
        return false;
    }

    /** The same thing in another place. */
    private static boolean twice(Worn w, SlotReference ref, LivingEntity who) {
        for (int i = 0; i < SLOTS; i++) {
            TrinketInventory t = place(who, i);
            if (t != null && t != ref.inventory() && t.getItem(0).is(w)) return true;
        }
        return false;
    }

    /** Null while the places of this creature are not known yet. */
    private static TrinketInventory place(LivingEntity who, int i) {
        return place(who, AT[i][0], AT[i][1]);
    }

    private static TrinketInventory place(LivingEntity who, String group, String name) {
        TrinketInventory t = TrinketsApi.getTrinketComponent(who).map(c -> c.getInventory().get(group)).map(g -> g.get(name)).orElse(null);
        return t == null || t.getContainerSize() == 0 ? null : t;
    }

    /** What sits in the place "glider" or "hook", null while the places are not known yet. */
    public static ItemStack tool(LivingEntity who, String key) {
        TrinketInventory t = place(who, key, key);
        return t == null ? null : t.getItem(0);
    }

    public static void tool(LivingEntity who, String key, ItemStack stack) {
        TrinketInventory t = place(who, key, key);
        if (t == null) return;
        t.setItem(0, stack);
        t.markUpdate();
    }

    /** What is worn, in the order of {@link #PLACES}. Both sides, for every player one can see. */
    public static List<ItemStack> stacks(LivingEntity who) {
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < SLOTS; i++) {
            TrinketInventory t = place(who, i);
            out.add(t == null ? ItemStack.EMPTY : t.getItem(0));
        }
        return out;
    }

    /** Item ids, "" for an empty place. */
    public static List<String> ids(Player p) {
        return new ArrayList<>(stacks(p).stream().map(s -> s.getItem() instanceof Worn w ? w.id : "").toList());
    }

    static List<String> effects(Player p) {
        return new ArrayList<>(stacks(p).stream().filter(s -> s.getItem() instanceof Worn).map(s -> ((Worn) s.getItem()).effect).toList());
    }

    /** A copy to look at. On the server every change is worn at once. */
    static Container of(Player p) {
        SimpleContainer c = new SimpleContainer(SLOTS) {
            @Override
            public boolean canPlaceItem(int slot, ItemStack stack) {
                return stack.getItem() instanceof Worn w && w.slot.equals(PLACES[slot]) && !ids(p).contains(w.id);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        };
        List<ItemStack> now = stacks(p);
        for (int i = 0; i < SLOTS; i++) c.setItem(i, now.get(i));
        if (p instanceof ServerPlayer s) c.addListener(next -> {
            for (int i = 0; i < SLOTS; i++) if (!ItemStack.matches(stacks(s).get(i), next.getItem(i))) set(s, i, next.getItem(i));
        });
        return c;
    }

    private static boolean set(LivingEntity who, int i, ItemStack stack) {
        TrinketInventory t = place(who, i);
        if (t == null) return false;
        t.setItem(0, stack);
        t.markUpdate();
        return true;
    }

    /** slot -1: the first free place, else the first that fits, and what was there comes back. */
    static boolean equip(ServerPlayer p, int from, int slot) {
        if (from < 0 || from >= p.getInventory().getContainerSize() || slot >= SLOTS) return false;
        ItemStack stack = p.getInventory().getItem(from);
        if (!(stack.getItem() instanceof Worn w) || ids(p).contains(w.id)) return false;
        if (slot >= 0 && !PLACES[slot].equals(w.slot)) slot = -1;
        List<ItemStack> now = stacks(p);
        for (int i = 0; i < SLOTS && slot < 0; i++) if (PLACES[i].equals(w.slot) && now.get(i).isEmpty()) slot = i;
        for (int i = 0; i < SLOTS && slot < 0; i++) if (PLACES[i].equals(w.slot)) slot = i;
        if (slot < 0 || !set(p, slot, stack.copyWithCount(1))) return false;
        stack.shrink(1);
        if (!now.get(slot).isEmpty()) {
            if (stack.isEmpty()) p.getInventory().setItem(from, now.get(slot));
            else p.getInventory().placeItemBackInInventory(now.get(slot));
        }
        Fx.sound(p.level(), p.position(), SoundEvents.ARMOR_EQUIP_GOLD.value(), 1, 1.3f);
        return true;
    }

    static boolean unequip(ServerPlayer p, int slot) {
        if (slot < 0 || slot >= SLOTS || stacks(p).get(slot).isEmpty()) return false;
        ItemStack old = stacks(p).get(slot);
        if (!set(p, slot, ItemStack.EMPTY)) return false;
        p.getInventory().placeItemBackInInventory(old);
        Fx.sound(p.level(), p.position(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1, 1.2f);
        return true;
    }

    /** Characters from before kept a list of item ids. */
    public static void move(ServerPlayer p) {
        CompoundTag tag = Keeper.of(p).tag();
        if (!tag.contains("accessories", 9)) return;
        ListTag old = tag.getList("accessories", 8);
        tag.remove("accessories");
        for (int i = 0; i < old.size(); i++) {
            ResourceLocation id = ResourceLocation.tryParse(old.getString(i));
            if (id == null || old.getString(i).isEmpty() || !(BuiltInRegistries.ITEM.get(id) instanceof Worn w)) continue;
            boolean worn = ids(p).contains(w.id);
            for (int k = 0; k < SLOTS && !worn; k++) if (PLACES[k].equals(w.slot) && stacks(p).get(k).isEmpty()) worn = set(p, k, new ItemStack(w));
            if (!worn) p.getInventory().placeItemBackInInventory(new ItemStack(w));
        }
        Keeper.of(p).sync();
    }
}
