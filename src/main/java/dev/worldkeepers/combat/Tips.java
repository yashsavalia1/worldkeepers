package dev.worldkeepers.combat;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** The words on set pieces, client side. */
public final class Tips {
    private static final int CAN = 0xFFE08A, NOT_YET = 0x8C8C8C;

    private Tips() {}

    public static void wrap(List<Component> out, String text, int color) {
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

    /** All it can do, and in grey what comes next. */
    static void set(List<Component> out, String ns, String track, ItemStack s) {
        int level = Sets.level(s);
        if (Sets.home(s)) out.add(Component.literal("30% stronger here, in its own world").withStyle(ChatFormatting.GREEN));
        if (track.equals("armor")) out.add(Component.literal("With two pieces or more:").withStyle(ChatFormatting.GRAY));
        for (int i = 1; i <= level; i++) {
            if (i == 2 && track.equals("armor")) out.add(Component.literal("With all four pieces at the level:").withStyle(ChatFormatting.GRAY));
            wrap(out, Sets.gives(ns, track, i), CAN);
        }
        if (level < Sets.MOST) wrap(out, "Level " + (level + 1) + ", at a forge with " + Forge.itemName(Sets.needs(ns, track, level + 1)) + ": " + Sets.gives(ns, track, level + 1), NOT_YET);
    }
}
