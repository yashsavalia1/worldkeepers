package dev.worldkeepers.combat;

import com.google.gson.JsonObject;
import dev.worldkeepers.core.Balance;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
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

/** The armor of every set and of the beginning. The game's own armor points only fill the bar on the screen, the numbers are ours. */
public final class Armour {
    /** Only a look and how much of the bar it fills. */
    private static final Map<String, Map<ArmorItem.Type, Integer>> BARS = Map.of(
            "heavy", Map.of(ArmorItem.Type.HELMET, 3, ArmorItem.Type.CHESTPLATE, 8, ArmorItem.Type.LEGGINGS, 6, ArmorItem.Type.BOOTS, 3),
            "medium", Map.of(ArmorItem.Type.HELMET, 2, ArmorItem.Type.CHESTPLATE, 6, ArmorItem.Type.LEGGINGS, 5, ArmorItem.Type.BOOTS, 2),
            "light", Map.of(ArmorItem.Type.HELMET, 1, ArmorItem.Type.CHESTPLATE, 4, ArmorItem.Type.LEGGINGS, 3, ArmorItem.Type.BOOTS, 1));
    /** Armor of the plan that lets three quarters of a hit of the first world through. */
    private static final double SCALE = 7.44;
    /** All four pieces of what one begins with. */
    private static final double FIRST = 9;

    public static final Map<String, Piece> ALL = new LinkedHashMap<>();
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final float[] SHARE = {.15f, .4f, .3f, .15f};

    private Armour() {}

    public static final class Piece extends ArmorItem {
        public final JsonObject json;
        /** The world whose set it belongs to, or "". */
        public final String world;
        final int step;

        Piece(Holder<ArmorMaterial> material, Type type, JsonObject json, String ns) {
            super(material, type, new Properties().stacksTo(1).fireResistant());
            this.json = json;
            world = json.has("set") ? ns : "";
            step = Balance.step(ns);
        }

        /** All four pieces like this one. */
        double strength(ItemStack s) {
            return world.isEmpty() ? FIRST * Sets.share(s) : Sets.strength(s, Balance.armor(step));
        }

        @Override
        public Component getName(ItemStack stack) {
            if (world.isEmpty()) return super.getName(stack);
            return Component.literal(Design.name(BuiltInRegistries.ITEM.getKey(this).toString()) + ", Level " + Sets.level(stack)).withStyle(s -> s.withItalic(false));
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> out, TooltipFlag flag) {
            out.add(Component.literal("All four pieces: " + Math.round(strength(stack)) + " armor").withStyle(ChatFormatting.GRAY));
            Tips.here(out, "armor", stack);
            if (!world.isEmpty()) Tips.set(out, world, "armor", stack);
        }
    }

    static void register() {
        Content.each("armours", (ns, json) -> {
            JsonObject items = Content.obj(json, "items");
            String path = Content.str(json, "id", "").substring(ns.length() + 1);
            for (String cut : items.keySet()) {
                ResourceLocation id = ResourceLocation.fromNamespaceAndPath(ns, path + "_" + cut);
                Holder<ArmorMaterial> material = Registry.registerForHolder(BuiltInRegistries.ARMOR_MATERIAL, id, new ArmorMaterial(BARS.get(cut), 12,
                        cut.equals("heavy") ? SoundEvents.ARMOR_EQUIP_IRON : cut.equals("medium") ? SoundEvents.ARMOR_EQUIP_CHAIN : SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.EMPTY, List.of(new ArmorMaterial.Layer(id)), 0, 0));
                JsonObject row = Content.obj(items, cut);
                for (ArmorItem.Type t : new ArmorItem.Type[]{ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS}) {
                    String item = Content.str(row, t.getName(), id + "_" + t.getName());
                    ALL.put(item, CombatSystem.item(item, new Piece(material, t, json, ns)));
                }
            }
        });
    }

    /** The effect ids of all armor worn with at least two pieces. */
    static List<String> effects(Player p) {
        Map<String, Integer> count = new LinkedHashMap<>();
        for (EquipmentSlot slot : SLOTS) if (p.getItemBySlot(slot).getItem() instanceof Piece a) count.merge(Content.str(a.json, "effect", ""), 1, Integer::sum);
        return count.entrySet().stream().filter(e -> e.getValue() >= 2 && !e.getKey().isEmpty()).map(Map.Entry::getKey).toList();
    }

    /** Points of the plan, the four pieces added up. The game's own armor counts by its points: all of iron is a little weaker than what one begins with, netherite as strong as the set of world 2. */
    static double worn(Player p) {
        return worth(p)[0];
    }

    /** For the bar on the screen, on both sides: what the worn armor is worth here, and what it would be worth if none of it were old in this world. The first number is the one that stops hits. */
    public static double[] worth(Player p) {
        double here = 0, full = 0;
        for (int i = 0; i < 4; i++) {
            ItemStack s = p.getItemBySlot(SLOTS[i]);
            double one = s.getItem() instanceof Piece a ? SHARE[i] * a.strength(s) : s.getItem() instanceof ArmorItem a ? foreign(a.getDefense(), a.getToughness()) : 0;
            here += one;
            full += one / Sets.share(s);
        }
        return new double[]{here, full};
    }

    private static double foreign(float points, float toughness) {
        return (points + toughness) * .58;
    }

    /** What our creatures get through that much armor, 1 is everything. */
    public static float taken(double armor) {
        return armor <= 0 ? 1 : (float) Math.min(1, SCALE / armor);
    }

    /** The line for armour that is not ours, or null. */
    public static String label(Item item) {
        if (!(item instanceof ArmorItem a) || a instanceof Piece || a.getType() == ArmorItem.Type.BODY) return null;
        ArmorMaterial m = a.getMaterial().value();
        int points = 0;
        for (ArmorItem.Type t : BARS.get("medium").keySet()) points += m.getDefense(t);
        return points == 0 ? null : "All four pieces: " + Math.round(foreign(points, 4 * m.toughness())) + " armor against the creatures of the Worldkeepers.";
    }

    /** What armour will let through. For whoever has to know before its turn comes. */
    public static float left(Player p, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_ARMOR)) return amount;
        Float ours = absorb(p, source, amount);
        return ours != null ? ours : CombatRules.getDamageAfterAbsorb(p, amount, source, p.getArmorValue(), (float) p.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
    }

    /** Null when the game shall do its own sum: it was none of our creatures. */
    public static Float absorb(Player p, DamageSource source, float amount) {
        return source.is(DamageTypeTags.BYPASSES_ARMOR) || !(source.getEntity() instanceof WkMob) ? null : (Float) (amount * taken(worn(p)));
    }
}
