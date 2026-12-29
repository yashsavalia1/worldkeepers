package dev.worldkeepers.farming;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.registry.TillableBlockRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Farming and fishing: our metals on top of TONI's Farming Expansion, our fish and waters in Tide 2. */
public final class Farming {
    public static final boolean TOOLS = FabricLoader.getInstance().isModLoaded("tonifarming"), TIDE = FabricLoader.getInstance().isModLoaded("tide");
    /** Ground of our worlds that turns into a field, by hoe and by tiller. */
    public static final Set<Block> SOILS = new HashSet<>();

    public static final ResourceLocation PUMPKIN = ResourceLocation.parse("bone_orchard:giant_pumpkin"), SEEDLING = ResourceLocation.parse("bone_orchard:giants_seed_crop");
    private static final ResourceLocation SEED = ResourceLocation.parse("bone_orchard:giants_seed");

    private Farming() {}

    public static void init() {
        soils();
        // Every other crop is a CropBlock, RightClickHarvest takes those.
        UseBlockCallback.EVENT.register((p, level, hand, hit) -> {
            BlockPos pos = hit.getBlockPos();
            if (hand != InteractionHand.MAIN_HAND || p.isSpectator() || p.isSecondaryUseActive() || !is(level.getBlockState(pos), PUMPKIN) || !level.mayInteract(p, pos)) return InteractionResult.PASS;
            if (level instanceof ServerLevel l) for (ItemStack d : pumpkin(l, pos, p.getItemInHand(hand), p)) Block.popResource(l, pos, d);
            return InteractionResult.SUCCESS;
        });
        ServerTickEvents.END_SERVER_TICK.register(Forage::tick);
        if (TOOLS) {
            Tools.init();
            ServerLifecycleEvents.SERVER_STARTING.register(s -> machines());
        }
        if (TIDE) Waters.init();
    }

    /** The mod's block entity has to know our machines. Late, because the mods start in any order. Both sides. */
    public static void machines() {
        if (TOOLS) Tools.support();
    }

    private static void soils() {
        Set<String> ground = new HashSet<>(), own = new HashSet<>();
        for (String ns : Content.namespaces()) {
            for (JsonObject z : Content.objects(Content.world(ns), "zones")) {
                ground.add(Content.str(z, "top", ""));
                ground.add(Content.str(z, "under", ""));
            }
            // What a crop grows on by itself stays what it is.
            for (JsonObject b : Content.objects(Content.file(ns), "blocks")) own.addAll(Content.strings(b, "ground"));
        }
        for (String ns : Content.namespaces()) for (JsonObject b : Content.objects(Content.file(ns), "blocks")) {
            String id = Content.str(b, "id", ""), look = Content.str(b, "look", "");
            // A block with words or a use of its own is no field.
            boolean earth = List.of("dirt", "grass").contains(look) && Content.str(b, "tool", "").equals("shovel") || look.equals("moss") && ground.contains(id);
            if (!earth || own.contains(id) || !Content.str(b, "use", "").isEmpty() || !Content.str(b, "text", "").isEmpty() || !Content.str(b, "shape", "cube").equals("cube")) continue;
            BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(id)).ifPresent(SOILS::add);
        }
        // Registered by another mod, which may start after ours.
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            for (Block b : BuiltInRegistries.BLOCK) {
                ResourceLocation id = BuiltInRegistries.BLOCK.getKey(b);
                if (id.getNamespace().equals("regions_unexplored") && id.getPath().matches("(peat|silt)_(dirt|grass_block|podzol|dirt_path)|ashen_dirt|(chalk|alpha)_grass_block")) SOILS.add(b);
            }
            SOILS.forEach(b -> TillableBlockRegistry.register(b, HoeItem::onlyIfAirAbove, field(b)));
        });
        SOILS.forEach(b -> TillableBlockRegistry.register(b, HoeItem::onlyIfAirAbove, field(b)));
    }

    /** What a hoe or a tiller makes of this ground: peat and silt have fields of their own. */
    public static BlockState field(Block soil) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(soil);
        return BuiltInRegistries.BLOCK.getOptional(id.withPath(id.getPath().split("_")[0] + "_farmland")).orElse(Blocks.FARMLAND).defaultBlockState();
    }

    /** The fish of the plan with this id, or null: where it bites and which rod it needs stand there. */
    static JsonObject planned(String id) {
        return Content.objects(Design.world(ResourceLocation.parse(id).getNamespace()), "raws").stream().filter(r -> Content.str(r, "id", "").equals(id)).findFirst().orElse(null);
    }

    public static boolean is(BlockState s, ResourceLocation id) {
        return BuiltInRegistries.BLOCK.getKey(s.getBlock()).equals(id);
    }

    /** Takes the Giant Pumpkin away and plants a seed out of it again. Returns the rest. */
    public static List<ItemStack> pumpkin(ServerLevel level, BlockPos pos, ItemStack tool, Entity by) {
        List<ItemStack> drops = new ArrayList<>(Block.getDrops(level.getBlockState(pos), level, pos, null, by, tool));
        level.destroyBlock(pos, false, by);
        BlockState seedling = BuiltInRegistries.BLOCK.get(SEEDLING).defaultBlockState();
        for (ItemStack d : drops) if (BuiltInRegistries.ITEM.getKey(d.getItem()).equals(SEED) && seedling.canSurvive(level, pos)) {
            d.shrink(1);
            level.setBlockAndUpdate(pos, seedling);
            break;
        }
        drops.removeIf(ItemStack::isEmpty);
        return drops;
    }

    /** Length of a caught fish in centimetres, 0 if it has none. */
    public static double length(ItemStack s) {
        return TIDE ? Waters.length(s) : 0;
    }

    static ResourceLocation id(String path) {
        return Worldkeepers.id(path);
    }
}
