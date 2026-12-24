package dev.worldkeepers.enchanting;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/** Enchanting as in design/enchants.py: one picks what one wants, nothing is random. What the others call. */
public final class Enchanting {
    private Enchanting() {}

    public static void init() {
        EnchantMenu.init();
        Town.init();
        Hits.init();
        dev.worldkeepers.combat.Forge.add(new Moving());
        PayloadTypeRegistry.playC2S().register(EnchantMenu.Wish.TYPE, EnchantMenu.Wish.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(EnchantMenu.Wish.TYPE, (wish, c) -> {
            if (c.player().containerMenu instanceof EnchantMenu m && m.containerId == wish.menu() && m.stillValid(c.player())) m.enchant(c.player(), wish.want());
        });
    }

    /** What opens at every Enchanting Table. */
    public static MenuProvider menu(Level level, BlockPos pos) {
        return new SimpleMenuProvider((id, bag, p) -> new EnchantMenu(id, bag, ContainerLevelAccess.create(level, pos)), Component.literal("Enchant"));
    }

    /** The level of an enchantment by its name in the plan: "Tough Helpers". 0 when it is not on the item. */
    public static int level(ItemStack stack, String name) {
        Enchants.Entry e = Enchants.named(name);
        return e == null ? 0 : Enchants.level(stack, e.id());
    }

    /** An enchanted book by the name in the plan, at most at the highest level. EMPTY when this game does not have it. */
    public static ItemStack book(HolderLookup.Provider access, String name, int level) {
        Enchants.Entry e = Enchants.named(name);
        Holder<Enchantment> h = e == null ? null : Enchants.holder(access, e);
        return h == null ? ItemStack.EMPTY : EnchantedBookItem.createForEnchantment(new EnchantmentInstance(h, Math.clamp(level, 1, e.levels())));
    }

    /** The free books of a place, "firstmark/fort", at their highest level. */
    public static List<ItemStack> books(HolderLookup.Provider access, String place) {
        List<ItemStack> out = new ArrayList<>();
        for (var x : dev.worldkeepers.core.Content.list(dev.worldkeepers.core.Design.section("enchants"), "special")) {
            var e = x.getAsJsonArray();
            if ((e.get(0).getAsString() + "/" + e.get(6).getAsString()).equals(place)) out.add(book(access, e.get(2).getAsString(), 99));
        }
        out.removeIf(ItemStack::isEmpty);
        return out;
    }

    /** Whether moving would change anything. */
    public static boolean moves(ItemStack from, ItemStack to) {
        return !merged(from, to).equals(to.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
    }

    /** Moves the enchantments from an old piece to a new one of the same kind, for free. Of what both have, the higher level counts. What the new one cannot take stays. */
    public static void move(ItemStack from, ItemStack to) {
        ItemEnchantments.Mutable left = new ItemEnchantments.Mutable(from.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
        left.removeIf(e -> !stays(e, to));
        to.set(DataComponents.ENCHANTMENTS, merged(from, to));
        from.set(DataComponents.ENCHANTMENTS, left.toImmutable());
    }

    /** Whether the target has the one that does the opposite. */
    static boolean stays(Holder<Enchantment> e, ItemStack to) {
        ResourceLocation id = e.unwrapKey().orElseThrow().location();
        Enchants.Entry apart = Enchants.ALL.containsKey(id) ? Enchants.apart(Enchants.ALL.get(id)) : null;
        return apart != null && Enchants.level(to, apart.id()) > 0;
    }

    private static ItemEnchantments merged(ItemStack from, ItemStack to) {
        ItemEnchantments.Mutable on = new ItemEnchantments.Mutable(to.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
        for (var e : from.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).entrySet()) {
            if (!stays(e.getKey(), to)) on.upgrade(e.getKey(), e.getIntValue());
        }
        return on.toImmutable();
    }
}
