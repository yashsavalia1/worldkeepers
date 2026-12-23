package dev.worldkeepers.combat;

import dev.worldkeepers.core.Balance;
import dev.worldkeepers.core.Facts;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Anything the forge can lift by a tier. */
public interface Tiered {
    int[] COLORS = {0xE8E4DA, 0x9FD49A, 0x7FB6F0, 0xC79BF2, 0xF2B45A, 0xF27E7E, 0x8EF0E4};
    String[] ADDS = {"", "A better edge.", "The family's gift.", "Holds its charge.", "Letting go also helps your friends.", "Once per fight it goes all out.", "That one time, the charge stays."};

    /** What one tier costs with this family's materials. Null: as much as a weapon. */
    default List<Forge.Cost> cost(Family family) {
        return null;
    }

    /** The line under the name at the forge. Null: the usual one. */
    default String line(ItemStack stack) {
        return null;
    }

    static void wrap(List<Component> out, String text, int color) {
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (line.length() + word.length() > 46) {
                out.add(Component.literal(line.toString()).withStyle(s -> s.withColor(color)));
                line.setLength(0);
            }
            line.append(line.isEmpty() ? "" : " ").append(word);
        }
        if (!line.isEmpty()) out.add(Component.literal(line.toString()).withStyle(s -> s.withColor(color)));
    }

    static void next(List<Component> out, int tier, boolean weapon) {
        if (tier >= 6) return;
        String lock = Forge.lock(tier + 1, k -> Facts.client.getOrDefault(k, Facts.UNKNOWN));
        wrap(out, "Next at the forge: " + Balance.TIERS[tier + 1] + ". " + (weapon ? ADDS[tier + 1] : "Stronger.") + (lock == null ? "" : " " + lock), 0x8FA9C4);
    }
}
