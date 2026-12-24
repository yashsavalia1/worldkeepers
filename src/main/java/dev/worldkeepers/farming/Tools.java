package dev.worldkeepers.farming;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;
import net.tonicarter.farming.block.HarvesterBlock;
import net.tonicarter.farming.block.MachineBlock;
import net.tonicarter.farming.block.SprinklerBlock;
import net.tonicarter.farming.item.MachineItem;
import net.tonicarter.farming.item.SickleItem;
import net.tonicarter.farming.item.TillerItem;
import net.tonicarter.farming.item.WateringCanItem;

import java.util.ArrayList;
import java.util.List;

/** Our farming tools and machines: objects of the mod's classes with the numbers of the plan. Only loaded when the mod is there. No durability, so they never wear out. */
final class Tools {
    private static final int ENCHANT = 14;
    private static final List<MachineBlock> MACHINES = new ArrayList<>();

    private Tools() {}

    static void init() {
        for (JsonElement kind : Content.list(Design.section("farming"), "steps")) for (JsonElement e : kind.getAsJsonArray().get(2).getAsJsonArray()) {
            JsonArray step = e.getAsJsonArray();
            String name = step.get(1).getAsString();
            if (!name.contains(":")) add(ResourceLocation.fromNamespaceAndPath(step.get(0).getAsString(), name), step.get(2).getAsInt(), step.get(3).getAsJsonArray());
        }
        // RightClickHarvest answers a click on a ripe plant too, and would take only the one.
        ResourceLocation first = Farming.id("sickle_first");
        UseBlockCallback.EVENT.addPhaseOrdering(first, Event.DEFAULT_PHASE);
        UseBlockCallback.EVENT.register(first, (p, level, hand, hit) -> {
            ItemStack s = p.getItemInHand(hand);
            return s.getItem() instanceof SickleItem && !p.isSpectator() && level.mayInteract(p, hit.getBlockPos()) ? s.useOn(new UseOnContext(p, hand, hit)) : InteractionResult.PASS;
        });
    }

    private static void add(ResourceLocation id, int radius, JsonArray more) {
        Item.Properties one = new Item.Properties().stacksTo(1);
        switch (id.getPath().substring(id.getPath().indexOf('_') + 1)) {
            case "watering_can" -> item(id, new WateringCanItem(one, radius, more.get(0).getAsInt(), more.get(1).getAsInt() / 100f));
            case "tiller" -> item(id, new TillerItem(one, radius, ENCHANT));
            case "sickle" -> item(id, new SickleItem(one, radius, ENCHANT));
            case "sprinkler" -> machine(id, new SprinklerBlock(metal(2).noOcclusion(), radius) {
                @Override
                protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
                    return List.of(new ItemStack(this));
                }
            });
            case "harvester" -> machine(id, new HarvesterBlock(metal(3.5f), radius, more.get(0).getAsInt()) {
                @Override
                protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
                    return List.of(new ItemStack(this));
                }
            });
            default -> throw new IllegalStateException("Unknown farming tool " + id);
        }
    }

    private static BlockBehaviour.Properties metal(float hard) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(hard).sound(SoundType.METAL);
    }

    private static void item(ResourceLocation id, Item item) {
        Registry.register(BuiltInRegistries.ITEM, id, item);
    }

    private static void machine(ResourceLocation id, MachineBlock block) {
        Registry.register(BuiltInRegistries.BLOCK, id, block);
        item(id, new MachineItem(block, new Item.Properties()));
        MACHINES.add(block);
    }

    static void support() {
        for (Block b : MACHINES) net.tonicarter.farming.Farming.MACHINE.get().addSupportedBlock(b);
    }
}
