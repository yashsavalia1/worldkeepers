package dev.worldkeepers.enchanting;

import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.combat.Sets;
import dev.worldkeepers.combat.Weapon;
import dev.worldkeepers.gear.ToolSteps;
import net.fabricmc.fabric.api.item.v1.EnchantingContext;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.List;

/** What the anvil refuses, and why in one line. The menu asks before it makes something, the screen asks to say it. The rest is the game's own anvil, see AnvilMenuMixin. */
public final class Anvil {
    public static final String NEVER = "This never breaks", UNFIT = "Doesn't fit this item", ARROWS = "This needs no arrows", HIGHEST = "Already at the highest level", BETTER = "Already has a better one",
            NOTHING = "Nothing to add", OTHER = "These don't go together", WHOLE = "Not damaged", SWAP = "Swap them, better one first", BOTH = "Each has its own upgrades";

    private Anvil() {}

    /** Why this enchantment can't be on this item, or null. */
    public static String unfit(Holder<Enchantment> e, ItemStack s) {
        DataComponentMap does = e.value().effects();
        // Fabric's question, not the game's: Create's cardboard sword takes less than other swords.
        boolean may = s.canBeEnchantedWith(e, EnchantingContext.ACCEPTABLE);
        if (!s.isDamageableItem() && (does.has(EnchantmentEffectComponents.ITEM_DAMAGE) || does.has(EnchantmentEffectComponents.REPAIR_WITH_XP))) return NEVER;
        if (s.getItem() instanceof Weapon) {
            if (does.has(EnchantmentEffectComponents.AMMO_USE) && may) return ARROWS;
            if (does.has(EnchantmentEffectComponents.TRIDENT_RETURN_ACCELERATION) || does.has(EnchantmentEffectComponents.TRIDENT_SPIN_ATTACK_STRENGTH)) return UNFIT;
        }
        return may ? null : UNFIT;
    }

    /** Why these two make nothing, or null. free: in creative mode everything goes on everything, as in Minecraft. */
    public static String why(ItemStack one, ItemStack two, boolean free) {
        if (one.isEmpty() || two.isEmpty()) return null;
        boolean book = two.has(DataComponents.STORED_ENCHANTMENTS);
        if (!book && one.getItem().isValidRepairItem(one, two)) return !one.isDamageableItem() ? NEVER : one.isDamaged() ? null : WHOLE;
        if (!book && !one.is(two.getItem())) return OTHER;
        if (!book && better(two, one)) return better(one, two) ? BOTH : SWAP;
        free |= one.is(Items.ENCHANTED_BOOK);
        ItemEnchantments on = EnchantmentHelper.getEnchantmentsForCrafting(one);
        String why = NOTHING;
        for (var e : EnchantmentHelper.getEnchantmentsForCrafting(two).entrySet()) {
            Holder<Enchantment> add = e.getKey();
            int now = on.getLevel(add), most = add.value().getMaxLevel();
            String no = free ? null : unfit(add, one);
            if (no == null) for (Holder<Enchantment> o : on.keySet()) if (!o.equals(add) && !Enchantment.areCompatible(add, o)) no = "Can't go with " + o.value().description().getString();
            if (no == null) no = now >= most ? HIGHEST : now > e.getIntValue() ? BETTER : null;
            if (no == null) return null;
            if (why.equals(NOTHING)) why = no;
        }
        return !book && one.isDamageableItem() && one.isDamaged() ? null : why;
    }

    /** a has a set level, a strength or an upgrade that b would not get from it. */
    private static boolean better(ItemStack a, ItemStack b) {
        if (Sets.level(a) > Sets.level(b) || a.getOrDefault(CombatSystem.FORGED, 0) > b.getOrDefault(CombatSystem.FORGED, 0)) return true;
        if (!b.getOrDefault(ToolSteps.STEPS, List.<String>of()).containsAll(a.getOrDefault(ToolSteps.STEPS, List.<String>of()))) return true;
        // Line, bobber, hook and bait of a rod of Tide.
        return a.getComponentsPatch().entrySet().stream().anyMatch(c -> c.getValue().isPresent() && BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(c.getKey()).getNamespace().equals("tide") && !c.getValue().get().equals(b.get(c.getKey())));
    }
}
