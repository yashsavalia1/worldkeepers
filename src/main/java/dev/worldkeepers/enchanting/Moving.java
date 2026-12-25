package dev.worldkeepers.enchanting;

import dev.worldkeepers.combat.Forge;
import dev.worldkeepers.combat.Sets;
import dev.worldkeepers.core.Design;
import net.minecraft.world.item.ItemStack;

/** At the forge: a piece of a set takes all enchantments of the same kind of piece of another set, for free. The old one stays, without them. Extra weapons keep theirs. */
final class Moving {
    private Moving() {}

    /** Worlds of one layer can be played in any order, so between them it goes both ways. */
    static Forge.Done move(ItemStack to, ItemStack from) {
        String there = Sets.worldOf(to), here = Sets.worldOf(from);
        if (there.isEmpty() || here.isEmpty() || there.equals(here) || !from.isEnchanted() || Design.layer(there) < Design.layer(here)) return null;
        if (!Enchants.kinds(to.getItem()).equals(Enchants.kinds(from.getItem())) || !Enchanting.moves(from, to)) return null;
        ItemStack now = to.copy(), left = from.copy();
        Enchanting.move(left, now);
        return new Forge.Done(now, left);
    }
}
