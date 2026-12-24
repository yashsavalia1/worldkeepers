package dev.worldkeepers.storage;

import atonkish.reinfchest.api.ReinforcedChestsRegistry;
import atonkish.reinfcore.api.ReinforcedCoreRegistry;
import atonkish.reinfcore.util.ReinforcingMaterial;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import java.util.LinkedHashMap;
import java.util.Map;

/** Our three bigger chests, made by Reinforced Chests. Its own five have no recipe. Only touched when that mod is there. */
public final class Chests {
    /** World to metal. A chest is called after its metal: steel gives firstmark:steel_chest. */
    public static final Map<String, ReinforcingMaterial> METALS = new LinkedHashMap<>();

    private Chests() {}

    static void init() {
        for (JsonElement e : Storage.list("chests")) {
            JsonArray c = e.getAsJsonArray();
            String ns = c.get(0).getAsString();
            Item metal = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(ns, c.get(2).getAsString()));
            ReinforcingMaterial m = ReinforcedCoreRegistry.registerReinforcingMaterial(c.get(1).getAsString().replace("_chest", ""), c.get(3).getAsInt(), metal);
            ReinforcedCoreRegistry.registerMaterialSingleBlockScreenModel(m);
            ReinforcedCoreRegistry.registerMaterialDoubleBlockScreenModel(m);
            ReinforcedCoreRegistry.registerMaterialSingleBlockScreenHandler(m);
            ReinforcedCoreRegistry.registerMaterialDoubleBlockScreenHandler(m);
            ReinforcedChestsRegistry.registerMaterialOpenStat(ns, m);
            ReinforcedChestsRegistry.registerMaterialBlock(ns, m, BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5f, 6).sound(SoundType.WOOD));
            ReinforcedChestsRegistry.registerMaterialBlockEntityType(ns, m);
            ReinforcedChestsRegistry.registerMaterialItem(ns, m, new Item.Properties());
            METALS.put(ns, m);
        }
    }
}
