package dev.worldkeepers.economy.gacha;

import com.tiviacz.travelersbackpack.components.BackpackContainerContents;
import com.tiviacz.travelersbackpack.init.ModDataComponents;
import dev.worldkeepers.storage.Backpack;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Everything somebody has with them: inventory, ender chest, and the backpacks on their back and in both of them. */
final class Bags {
    private static final boolean PACKS = FabricLoader.getInstance().isModLoaded("travelersbackpack");

    private Bags() {}

    static List<ItemStack> all(ServerPlayer p, Item item) {
        List<ItemStack> out = new ArrayList<>();
        each(p, item, out::add, false);
        return out;
    }

    /** Changes every one of this item. */
    static void change(ServerPlayer p, Item item, Consumer<ItemStack> how) {
        each(p, item, how, true);
    }

    private static void each(ServerPlayer p, Item item, Consumer<ItemStack> how, boolean write) {
        List<ItemStack> packs = new ArrayList<>();
        if (PACKS) packs.add(Backpack.worn(p));
        for (Container bag : List.of(p.getInventory(), p.getEnderChestInventory())) for (int i = 0; i < bag.getContainerSize(); i++) {
            ItemStack s = bag.getItem(i);
            if (s.is(item)) how.accept(s);
            else if (PACKS) packs.add(s);
        }
        if (PACKS) packs.forEach(s -> Pack.each(s, item, how, write));
        if (write) p.inventoryMenu.broadcastChanges();
    }

    /** Loaded only with the mod. */
    private static final class Pack {
        static void each(ItemStack pack, Item item, Consumer<ItemStack> how, boolean write) {
            for (var part : List.of(ModDataComponents.BACKPACK_CONTAINER, ModDataComponents.TOOLS_CONTAINER)) {
                BackpackContainerContents in = pack.get(part);
                if (in == null || in.getItems().stream().noneMatch(s -> s.is(item))) continue;
                List<ItemStack> now = new ArrayList<>(in.getItems().stream().map(ItemStack::copy).toList());
                now.stream().filter(s -> s.is(item)).forEach(how);
                if (write) pack.set(part, BackpackContainerContents.fromItems(now.size(), now));
            }
        }
    }
}
