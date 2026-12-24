package dev.worldkeepers.storage;

import com.google.gson.JsonArray;
import dev.worldkeepers.core.Design;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Chests, the backpack and the terminals of Tom's Simple Storage. What each of them is made of and holds stands in the plan (design/storage.py). */
public final class Storage {
    private Storage() {}

    public static void init() {
        if (loaded("reinfchest")) Chests.init();
        if (loaded("toms_storage")) Reach.init();
        if (loaded("travelersbackpack")) Backpack.init();
        ItemGroupEvents.MODIFY_ENTRIES_ALL.register((tab, entries) -> {
            entries.getDisplayStacks().removeIf(Storage::old);
            entries.getSearchTabStacks().removeIf(Storage::old);
        });
    }

    public static boolean loaded(String mod) {
        return FabricLoader.getInstance().isModLoaded(mod);
    }

    static JsonArray list(String name) {
        return Design.section("storage").getAsJsonArray(name);
    }

    /** Chests and backpack upgrades of the mods themselves: nobody can make them, so nobody sees them. */
    private static boolean old(ItemStack s) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(s.getItem());
        return id.getNamespace().equals("reinfchest") || id.getNamespace().equals("travelersbackpack") && (id.getPath().endsWith("_tier_upgrade") || Backpack.step(s) > 0);
    }
}
