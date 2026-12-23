package dev.worldkeepers.combat;

import com.google.gson.JsonObject;
import dev.worldkeepers.core.Balance;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.mob.WkMob;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.*;

/** One set per world in three weights. The game's own armour points only fill the bar on the screen, the numbers are ours. */
public final class Armour {
    /** taken: share of a hit that gets through, with gear of the attacker's own tier. */
    public enum Weight {
        HEAVY(.5f, Map.of(ArmorItem.Type.HELMET, 3, ArmorItem.Type.CHESTPLATE, 8, ArmorItem.Type.LEGGINGS, 6, ArmorItem.Type.BOOTS, 3)),
        MEDIUM(.62f, Map.of(ArmorItem.Type.HELMET, 2, ArmorItem.Type.CHESTPLATE, 6, ArmorItem.Type.LEGGINGS, 5, ArmorItem.Type.BOOTS, 2)),
        LIGHT(.75f, Map.of(ArmorItem.Type.HELMET, 1, ArmorItem.Type.CHESTPLATE, 4, ArmorItem.Type.LEGGINGS, 3, ArmorItem.Type.BOOTS, 1));

        final float taken;
        final Map<ArmorItem.Type, Integer> bar;

        Weight(float taken, Map<ArmorItem.Type, Integer> bar) {
            this.taken = taken;
            this.bar = bar;
        }

        String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        String text() {
            return switch (this) {
                case HEAVY -> "Heavy: takes the most off a hit. Your dash is shorter.";
                case MEDIUM -> "Medium: takes off less, and nothing slows down.";
                case LIGHT -> "Light: takes off the least. Techniques come back a quarter faster.";
            };
        }
    }

    public static final Map<String, Piece> ALL = new LinkedHashMap<>();
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final float[] SHARE = {.15f, .4f, .3f, .15f};

    private Armour() {}

    public static final class Piece extends ArmorItem implements Tiered {
        public final JsonObject json;
        public final Weight weight;
        public final String set, name;

        Piece(Holder<ArmorMaterial> material, Type type, JsonObject json, Weight weight, int home) {
            super(material, type, new Properties().stacksTo(1).fireResistant().component(CombatSystem.TIER, home));
            this.json = json;
            this.weight = weight;
            set = Content.str(json, "id", "");
            name = Content.str(json, weight.id(), "");
        }

        @Override
        public Component getName(ItemStack stack) {
            return Component.empty().append(super.getName(stack)).append(Quirks.note(stack)).withStyle(s -> s.withColor(COLORS[CombatSystem.tier(stack)]).withItalic(false));
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> out, TooltipFlag flag) {
            int tier = CombatSystem.tier(stack);
            out.add(Component.literal(Balance.TIERS[tier] + " armour").withStyle(ChatFormatting.GRAY));
            Quirks.lines(stack, out);
            Tiered.wrap(out, weight.text(), 0xA8A8A8);
            Tiered.wrap(out, "All four: " + stops(weight, tier) + " off every hit of our creatures.", 0xA8A8A8);
            String text = Content.str(json, "text", "");
            if (!text.isEmpty()) Tiered.wrap(out, "Three pieces: " + text, 0xFFE08A);
            if (type == Type.CHESTPLATE && Effects.id(Content.str(json, "effect", "")).equals("workshop:extra_seat")) {
                List<String> seats = stack.getOrDefault(CombatSystem.SEATS, List.of());
                Tiered.wrap(out, "Seat: " + (seats.isEmpty() ? "empty, fill it at the forge" : Forge.itemName(seats.getFirst())), 0xFFE08A);
            }
            Tiered.next(out, tier, tier < 6 ? "All four: " + stops(weight, tier + 1) + "." : "");
        }
    }

    static void register() {
        Content.each("armours", (ns, json) -> {
            int home = Balance.tier(Content.integer(json, "act", 0)) - (ns.equals("firstmark") || ns.equals("worldkeepers") ? 1 : 0);
            JsonObject items = Content.obj(json, "items");
            String path = Content.str(json, "id", "").substring(ns.length() + 1);
            for (Weight w : Weight.values()) {
                ResourceLocation id = ResourceLocation.fromNamespaceAndPath(ns, path + "_" + w.id());
                Holder<ArmorMaterial> material = Registry.registerForHolder(BuiltInRegistries.ARMOR_MATERIAL, id, new ArmorMaterial(w.bar, 12,
                        w == Weight.HEAVY ? SoundEvents.ARMOR_EQUIP_IRON : w == Weight.MEDIUM ? SoundEvents.ARMOR_EQUIP_CHAIN : SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.EMPTY, List.of(new ArmorMaterial.Layer(id)), 0, 0));
                JsonObject row = Content.obj(items, w.id());
                for (ArmorItem.Type t : new ArmorItem.Type[]{ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS}) {
                    String item = Content.str(row, t.getName(), id + "_" + t.getName());
                    ALL.put(item, CombatSystem.item(item, new Piece(material, t, json, w, home)));
                }
            }
        });
    }

    private static List<ItemStack> worn(Player p) {
        List<ItemStack> out = new ArrayList<>();
        for (EquipmentSlot slot : SLOTS) if (p.getItemBySlot(slot).getItem() instanceof Piece) out.add(p.getItemBySlot(slot));
        return out;
    }

    private static String most(Player p, java.util.function.Function<Piece, String> of) {
        Map<String, Integer> count = new HashMap<>();
        for (ItemStack s : worn(p)) if (count.merge(of.apply((Piece) s.getItem()), 1, Integer::sum) >= 3) return of.apply((Piece) s.getItem());
        return "";
    }

    static String weight(Player p) {
        return most(p, a -> a.weight.id());
    }

    /** The effect id of the set worn with at least three pieces, or "". */
    static String set(Player p) {
        return most(p, a -> Content.str(a.json, "effect", ""));
    }

    /** The chest piece whose seat is filled, for the Apron. */
    static String seat(Player p) {
        List<String> seats = p.getItemBySlot(EquipmentSlot.CHEST).getOrDefault(CombatSystem.SEATS, List.of());
        return seats.isEmpty() ? "" : seats.getFirst();
    }

    /** What gets through one piece's share of the body. */
    public static float taken(Weight weight, int tier, boolean ourCreature) {
        if (!ourCreature) return weight.taken * (float) Math.pow(.93, tier);
        float threat = tier == 0 ? .9f : (float) Balance.threat(tier - 1);
        return Math.min(1, weight.taken * 1.2f / threat);
    }

    /** Against our creatures the game's own armour counts by its points: iron like a Basic medium set, diamond and netherite a little below an Enhanced and a Rare one. */
    static float stopped(float points, float toughness) {
        return (1 - taken(Weight.MEDIUM, 0, true)) * (points + toughness / 4) / 15;
    }

    /** The line for armour that is not ours, or null. */
    public static String label(Item item) {
        if (!(item instanceof ArmorItem a) || a instanceof Piece || a.getType() == ArmorItem.Type.BODY) return null;
        ArmorMaterial m = a.getMaterial().value();
        int points = 0;
        for (ArmorItem.Type t : Weight.MEDIUM.bar.keySet()) points += m.getDefense(t);
        return points == 0 ? null : "All four: " + Math.round(100 * stopped(points, 4 * m.toughness())) + "% off every hit of the Worldkeepers creatures.";
    }

    /** In the words of the tooltip and the forge. */
    public static String stops(Weight weight, int tier) {
        return Math.round(100 - 100 * taken(weight, tier, true)) + "%";
    }

    /** What armour will let through. For whoever has to know before its turn comes. */
    public static float left(Player p, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_ARMOR)) return amount;
        Float ours = absorb(p, source, amount);
        return ours != null ? ours : CombatRules.getDamageAfterAbsorb(p, amount, source, p.getArmorValue(), (float) p.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
    }

    /** Null when the game shall do its own sum: nothing of ours is worn, and it was none of our creatures. */
    public static Float absorb(Player p, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_ARMOR)) return null;
        float keep = 1, rest = p.getArmorValue();
        boolean ours = source.getEntity() instanceof WkMob, any = false;
        for (int i = 0; i < 4; i++) {
            ItemStack s = p.getItemBySlot(SLOTS[i]);
            if (!(s.getItem() instanceof ArmorItem worn) || !ours && !(worn instanceof Piece)) continue;
            any = true;
            rest -= worn.getDefense();
            keep -= worn instanceof Piece a ? SHARE[i] * (1 - taken(a.weight, CombatSystem.tier(s), ours)) : stopped(worn.getDefense(), worn.getToughness());
        }
        if (!any) return null;
        return CombatRules.getDamageAfterAbsorb(p, amount, source, Math.max(0, rest), (float) p.getAttributeValue(Attributes.ARMOR_TOUGHNESS)) * keep;
    }
}
