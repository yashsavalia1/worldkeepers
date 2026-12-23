package dev.worldkeepers.test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.block.BlockSystem;
import dev.worldkeepers.block.WkItem;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Keeper;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.BlockHitResult;

import java.io.InputStreamReader;
import java.util.*;
import java.util.stream.Collectors;

public final class BlockTests implements FabricGameTest {
    private static void none(GameTestHelper t, List<String> bad) {
        bad.forEach(b -> Worldkeepers.LOG.error("failed: {}", b));
        t.assertTrue(bad.isEmpty(), bad.size() + " problems, first: " + (bad.isEmpty() ? "" : bad.getFirst()));
        t.succeed();
    }

    private static JsonObject json(String path) {
        try (var in = BlockTests.class.getResourceAsStream(path)) {
            return in == null ? null : JsonParser.parseReader(new InputStreamReader(in)).getAsJsonObject();
        } catch (java.io.IOException e) {
            return null;
        }
    }

    private static String asset(String folder, ResourceLocation id) {
        return "/assets/" + id.getNamespace() + "/" + folder + "/" + id.getPath() + ".json";
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void everythingHasLooksAndANameAndDrops(GameTestHelper t) {
        List<String> bad = new ArrayList<>();
        Map<String, JsonObject> lang = new HashMap<>();
        for (Block block : BlockSystem.DEFS.keySet()) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            JsonObject def = BlockSystem.DEFS.get(block), states = json(asset("blockstates", id));
            if (states == null) bad.add(id + " has no blockstate");
            else for (String model : states.toString().split("\"model\":\"")) {
                ResourceLocation m = ResourceLocation.tryParse(model.split("\"")[0]);
                if (m != null && !model.startsWith("{") && !m.getNamespace().equals("minecraft") && json(asset("models", m)) == null) bad.add(id + " has no model " + m);
            }
            if (!BlockSystem.SOUNDS.containsKey(Content.str(def, "sound", "stone"))) bad.add(id + " has the unknown sound " + def.get("sound"));
            var state = block.defaultBlockState();
            ItemStack tool = new ItemStack(switch (Content.str(def, "tool", "")) {
                case "axe" -> Items.NETHERITE_AXE;
                case "shovel" -> Items.NETHERITE_SHOVEL;
                case "hoe" -> Items.NETHERITE_HOE;
                default -> Items.NETHERITE_PICKAXE;
            });
            if (state.requiresCorrectToolForDrops() && !tool.isCorrectToolForDrops(state)) bad.add(id + " misses its mineable tag");
            if (!Content.str(def, "drops", "").isEmpty() && Block.getDrops(state, t.getLevel(), t.absolutePos(BlockPos.ZERO), null, null, tool).isEmpty()) bad.add(id + " drops nothing");
        }
        for (var item : BuiltInRegistries.ITEM) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            if (!Content.namespaces().contains(id.getNamespace())) continue;
            if (json(asset("models/item", id)) == null) bad.add(id + " has no item model");
            JsonObject names = lang.computeIfAbsent(id.getNamespace(), ns -> Objects.requireNonNullElse(json("/assets/" + ns + "/lang/en_us.json"), new JsonObject()));
            if (!names.has(item.getDescriptionId())) bad.add(id + " has no name");
        }
        none(t, bad);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void recipesAndLootResolve(GameTestHelper t) {
        List<String> bad = new ArrayList<>();
        var level = t.getLevel();
        Map<String, ResourceLocation> seen = new HashMap<>();
        for (String at : List.of("hand", "cook", "forge")) for (var r : BlockSystem.recipes(at)) {
            if (r.result().isEmpty() || r.ingredients().stream().anyMatch(ItemStack::isEmpty)) {
                bad.add(r.id() + " names an item that does not exist: " + r);
                continue;
            }
            if (at.equals("forge")) continue;
            var twin = seen.put(at + new TreeSet<>(r.in()), r.id());
            if (twin != null) bad.add(r.id() + " has the ingredients of " + twin);
            var holder = level.getRecipeManager().byKey(r.id()).orElse(null);
            if (holder == null) {
                bad.add(r.id() + " is not in the game");
                continue;
            }
            List<ItemStack> grid = new ArrayList<>();
            r.ingredients().forEach(s -> grid.addAll(Collections.nCopies(s.getCount(), s.copyWithCount(1))));
            ItemStack made;
            if (holder.value() instanceof AbstractCookingRecipe) {
                made = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(grid.getFirst()), level).map(h -> h.value().getResultItem(level.registryAccess())).orElse(ItemStack.EMPTY);
            } else {
                while (grid.size() < 9) grid.add(ItemStack.EMPTY);
                var input = CraftingInput.of(3, 3, grid);
                made = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).map(h -> h.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
            }
            if (!made.is(r.result().getItem()) || made.getCount() != r.n()) bad.add(r.id() + " makes " + made + " instead of " + r.result());
            if (level.getServer().getAdvancements().get(r.id().withPrefix("recipes/")) == null) bad.add(r.id() + " never shows up in the recipe book");
        }
        for (String ns : Content.namespaces()) for (String loot : Content.obj(Content.file(ns), "loot").keySet()) {
            for (var row : Content.list(Content.obj(Content.file(ns), "loot"), loot)) if (BlockSystem.stack(row.getAsJsonArray().get(0).getAsString()).isEmpty()) bad.add(loot + " holds an item that does not exist: " + row);
            if (BlockSystem.loot(level, loot, 0).isEmpty()) bad.add(loot + " is empty");
        }
        none(t, bad);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    @SuppressWarnings("removal")
    public void everyPlayerFindsTheirOwnLootOnce(GameTestHelper t) {
        String loot = Content.namespaces().stream().flatMap(ns -> Content.obj(Content.file(ns), "loot").keySet().stream()).findFirst().orElse(null);
        if (loot == null) {
            t.succeed();
            return;
        }
        var level = t.getLevel();
        BlockPos pos = t.absolutePos(new BlockPos(1, 1, 1));
        BlockSystem.chest(level, pos, Direction.NORTH, loot);
        for (int n = 0; n < 2; n++) {
            var p = t.makeMockServerPlayerInLevel();
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.moveTo(pos.getCenter().add(0, 1, 0));
            var hit = new BlockHitResult(pos.getCenter(), Direction.UP, pos, false);
            p.gameMode.useItemOn(p, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
            t.assertTrue(p.containerMenu.slots.stream().limit(27).anyMatch(s -> s.hasItem()), "the first look finds something");
            for (int i = 0; i < 27; i++) p.containerMenu.quickMoveStack(p, i);
            p.closeContainer();
            t.assertFalse(p.getInventory().isEmpty(), "the loot is in the inventory");
            t.assertTrue(Keeper.of(p).tag().contains("chests"), "remembered");
            p.gameMode.useItemOn(p, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
            t.assertTrue(p.containerMenu.slots.stream().limit(27).noneMatch(s -> s.hasItem()), "the second look finds nothing");
            p.closeContainer();
            level.getServer().getPlayerList().remove(p);
        }
        boolean breaks = PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level, FakePlayer.get(level), pos, level.getBlockState(pos), level.getBlockEntity(pos));
        t.assertFalse(breaks, "nobody can take it from the others");
        t.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void foodAndBlockItemsAreComplete(GameTestHelper t) {
        List<String> bad = new ArrayList<>();
        for (JsonObject i : Content.all("items").values()) {
            var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(Content.str(i, "id", "")));
            if (!(item instanceof WkItem)) bad.add(i.get("id") + " is not registered");
            else if (Content.str(i, "kind", "").equals("food") != item.components().has(net.minecraft.core.component.DataComponents.FOOD)) bad.add(i.get("id") + " food mismatch");
        }
        bad.addAll(BlockSystem.DEFS.keySet().stream().filter(b -> b.asItem() == Items.AIR).map(b -> b + " has no item").collect(Collectors.toList()));
        none(t, bad);
    }

    private static Block with(java.util.function.Predicate<JsonObject> test) {
        return BlockSystem.DEFS.entrySet().stream().filter(e -> test.test(e.getValue()) && e.getKey().defaultBlockState().isCollisionShapeFullBlock(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO))
                .map(Map.Entry::getKey).findFirst().orElse(null);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void bouncyBlocksBounceAndHurtNobody(GameTestHelper t) {
        Block pad = BlockSystem.BOUNCE.keySet().stream().filter(b -> b.defaultBlockState().isCollisionShapeFullBlock(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO)).findFirst().orElse(null);
        if (pad == null) {
            t.succeed();
            return;
        }
        for (int x = 1; x < 6; x++) for (int z = 1; z < 6; z++) t.setBlock(x, 1, z, pad);
        var pig = t.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.PIG, new BlockPos(3, 7, 3));
        boolean[] landed = {false};
        t.onEachTick(() -> {
            if (pig.getY() < t.absolutePos(new BlockPos(3, 3, 3)).getY()) landed[0] = true;
            if (landed[0] && pig.getDeltaMovement().y > .2) {
                t.assertTrue(pig.getHealth() == pig.getMaxHealth(), "a soft landing");
                t.succeed();
            }
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    @SuppressWarnings("removal")
    public void stepsUsesAndClimbing(GameTestHelper t) {
        var level = t.getLevel();
        var p = t.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        Block slow = with(d -> Content.strings(d, "step").stream().anyMatch(x -> x.startsWith("effect:"))), climb = BlockSystem.CLIMB.stream().filter(b -> b.defaultBlockState().isCollisionShapeFullBlock(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO)).findFirst().orElse(null);
        Block used = BlockSystem.DEFS.entrySet().stream().filter(e -> !Content.str(e.getValue(), "use", "").isEmpty() && !dev.worldkeepers.core.Hooks.USES.containsKey(Content.str(e.getValue(), "use", ""))).map(Map.Entry::getKey).findFirst().orElse(null);
        BlockPos at = new BlockPos(2, 1, 2), abs = t.absolutePos(at);
        if (climb != null) {
            t.setBlock(at.east(), climb);
            p.moveTo(abs.getX() + .7, abs.getY(), abs.getZ() + .5);
            p.setOnGround(false);
            t.assertTrue(p.onClimbable(), "a climbable wall holds");
            p.moveTo(abs.getX() - .5, abs.getY(), abs.getZ() + .5);
            t.assertFalse(p.onClimbable(), "but not from a block away");
        }
        if (used != null) {
            List<String> heard = new ArrayList<>();
            dev.worldkeepers.core.Hooks.onSignal((who, id, n) -> {
                if (who == p) heard.add(id);
            });
            t.setBlock(at.west(), used);
            BlockPos pos = abs.west();
            p.gameMode.useItemOn(p, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(pos.getCenter(), Direction.UP, pos, false));
            t.assertTrue(heard.contains(Content.str(BlockSystem.DEFS.get(used), "use", "")) && heard.contains("use:" + Content.str(BlockSystem.DEFS.get(used), "id", "")), "quests hear both signals, not " + heard);
        }
        if (slow != null) t.setBlock(at.below(), slow);
        t.onEachTick(() -> {
            p.moveTo(abs.getX() + .5, abs.getY(), abs.getZ() + .5);
            p.setOnGround(true);
        });
        t.runAfterDelay(25, () -> {
            boolean felt = !p.getActiveEffects().isEmpty();
            level.getServer().getPlayerList().remove(p);
            t.assertTrue(slow == null || felt, "standing on it has an effect");
            t.succeed();
        });
    }
}
