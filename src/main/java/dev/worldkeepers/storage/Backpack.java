package dev.worldkeepers.storage;

import com.google.common.base.Suppliers;
import com.google.gson.JsonArray;
import com.tiviacz.travelersbackpack.handlers.RightClickHandler;
import dev.emi.trinkets.api.TrinketsApi;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** The backpack grows at the forge, one step after the other. It stays the same one with everything in it. Safe to ask without the mod. */
public final class Backpack {
    private Backpack() {}

    static void init() {
        // The mod hands these out again when somebody makes a backpack small with a Blank Upgrade.
        for (int i = 0; i < Storage.list("steps").size(); i++) {
            ResourceLocation id = ResourceLocation.parse(item(i));
            RightClickHandler.UPGRADES.set(i, () -> BuiltInRegistries.ITEM.get(id));
        }
    }

    /** The mod's number of a size: 0 the first one, -1 when this is no backpack. */
    static int step(ItemStack s) {
        if (s.isEmpty() || !BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace().equals("travelersbackpack")) return -1;
        Integer at = s.get(part("tier"));
        return at == null ? -1 : at;
    }

    /** The one item that the next step costs. Empty if there is none. */
    public static String upgrade(ItemStack backpack) {
        int at = step(backpack);
        return at < 0 || at >= Storage.list("steps").size() ? "" : item(at);
    }

    /** The same backpack one step bigger, empty if it is none or already the biggest. */
    public static ItemStack next(ItemStack backpack) {
        if (upgrade(backpack).isEmpty()) return ItemStack.EMPTY;
        ItemStack out = backpack.copy();
        int at = step(backpack), extras = of(at).get(4).getAsInt();
        out.set(part("tier"), at + 1);
        out.set(part("storage_slots"), of(at).get(3).getAsInt());
        out.set(part("upgrade_slots"), extras);
        out.set(part("tool_slots"), extras);
        return out;
    }

    /** Every item that makes a backpack bigger. */
    public static final Supplier<Set<String>> UPS = Suppliers.memoize(() -> IntStream.range(0, Storage.list("steps").size()).mapToObj(Backpack::item).collect(Collectors.toSet()));

    public static List<ItemStack> contents(ItemStack stack) {
        var contents = stack.get(com.tiviacz.travelersbackpack.init.ModDataComponents.BACKPACK_CONTAINER);
        return contents == null ? List.of() : contents.getItems();
    }

    /** The one on the player's back. */
    public static ItemStack worn(Player p) {
        return TrinketsApi.getTrinketComponent(p).map(c -> c.getEquipped(s -> step(s) >= 0)).filter(l -> !l.isEmpty()).map(l -> l.getFirst().getB()).orElse(ItemStack.EMPTY);
    }

    private static JsonArray of(int step) {
        return Storage.list("steps").get(step).getAsJsonArray();
    }

    private static String item(int step) {
        return of(step).get(0).getAsString() + ":" + of(step).get(1).getAsString();
    }

    @SuppressWarnings("unchecked")
    private static DataComponentType<Integer> part(String name) {
        return (DataComponentType<Integer>) BuiltInRegistries.DATA_COMPONENT_TYPE.get(ResourceLocation.fromNamespaceAndPath("travelersbackpack", name));
    }
}
