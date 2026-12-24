package dev.worldkeepers.enchanting;

import dev.worldkeepers.combat.Forge;
import dev.worldkeepers.combat.Sets;
import dev.worldkeepers.core.Design;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.*;

/** At the forge: all enchantments of an old set piece go over to the same kind of piece of a newer set, for free. Extra weapons keep theirs. */
final class Moving implements Forge.Source {
    private record Pair(ItemStack from, ItemStack to) {}

    /** The best target of every enchanted set piece. Worlds of one layer can be played in any order, so between them it goes both ways. */
    private static Map<String, Pair> pairs(Player p) {
        List<ItemStack> all = new ArrayList<>();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (!Sets.worldOf(p.getInventory().getItem(i)).isEmpty()) all.add(p.getInventory().getItem(i));
        Map<String, Pair> out = new LinkedHashMap<>();
        for (ItemStack from : all) {
            if (!from.isEnchanted()) continue;
            String world = Sets.worldOf(from);
            all.stream().filter(to -> !Sets.worldOf(to).equals(world) && Design.layer(Sets.worldOf(to)) >= Design.layer(world) && Enchants.kinds(to.getItem()).equals(Enchants.kinds(from.getItem())) && Enchanting.moves(from, to))
                    .max(Comparator.comparingInt(to -> Design.layer(Sets.worldOf(to))))
                    .ifPresent(to -> out.putIfAbsent("move:" + BuiltInRegistries.ITEM.getKey(from.getItem()) + ">" + BuiltInRegistries.ITEM.getKey(to.getItem()), new Pair(from, to)));
        }
        return out;
    }

    @Override
    public List<Forge.Job> jobs(Player p, CompoundTag keeper) {
        List<Forge.Job> out = new ArrayList<>();
        pairs(p).forEach((key, pair) -> {
            ItemStack then = pair.to.copy();
            Enchanting.move(pair.from.copy(), then);
            StringJoiner names = new StringJoiner(", ", "From " + pair.from.getHoverName().getString() + " to " + pair.to.getHoverName().getString() + ", for free: ", ".");
            pair.from.getEnchantments().entrySet().stream().filter(e -> !Enchanting.stays(e.getKey(), pair.to)).forEach(e -> names.add(Enchantment.getFullname(e.getKey(), e.getIntValue()).getString()));
            out.add(new Forge.Job(key, pair.from, then, "Move enchantments", names.toString(), List.of(), "Move them"));
        });
        return out;
    }

    @Override
    public boolean work(ServerPlayer p, Forge.Job job) {
        Pair pair = pairs(p).get(job.key());
        if (pair == null) return false;
        Enchanting.move(pair.from, pair.to);
        return true;
    }
}
