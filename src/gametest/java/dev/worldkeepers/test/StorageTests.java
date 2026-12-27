package dev.worldkeepers.test;

import com.tom.storagemod.Content;
import com.tom.storagemod.block.AbstractStorageTerminalBlock;
import com.tom.storagemod.block.InventoryCableBlock;
import com.tom.storagemod.block.InventoryCableConnectorBlock;
import com.tom.storagemod.block.entity.StorageTerminalBlockEntity;
import com.tom.storagemod.components.WorldPos;
import com.tom.storagemod.inventory.StoredItemStack;
import com.tom.storagemod.menu.StorageTerminalMenu;
import com.tom.storagemod.util.TerminalSyncManager;
import dev.worldkeepers.core.Design;
import dev.worldkeepers.storage.Backpack;
import dev.worldkeepers.story.Quests;
import com.tom.storagemod.block.AbstractInventoryHopperBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.properties.ChestType;

import java.util.*;

/** The storage from another world with nobody near it, the bigger chests and the growing backpack. With the real mods. */
public final class StorageTests implements FabricGameTest {
    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(id)).orElseThrow(() -> new IllegalStateException("no block " + id));
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).orElseThrow(() -> new IllegalStateException("no item " + id));
    }

    private static void pair(ServerLevel l, BlockPos at, Block chest) {
        l.setBlock(at, chest.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH).setValue(ChestBlock.TYPE, ChestType.RIGHT), 18);
        l.setBlock(at.east(), chest.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH).setValue(ChestBlock.TYPE, ChestType.LEFT), 18);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 60000, batch = "storage")
    public void fromAnotherWorld(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        ServerLevel far = t.getLevel().getServer().getLevel(Level.NETHER); // the test server has none of our worlds
        BlockPos hub = new BlockPos(3007, 250, 3007), terminal = hub.north();
        BlockPos end = hub.west(60);
        // A connector with a double Tack Steel Chest, and four chunks away at the end of a cable a Steel Chest.
        pair(far, hub.above(), block("workshop:tack_chest"));
        far.setBlock(end.below(), block("firstmark:steel_chest").defaultBlockState(), 3);
        far.setBlock(hub, block("toms_storage:inventory_connector").defaultBlockState(), 3);
        for (int i = 1; i < 60; i++) far.setBlock(hub.west(i), block("toms_storage:inventory_cable").defaultBlockState().setValue(InventoryCableBlock.EAST, true).setValue(InventoryCableBlock.WEST, true), 3);
        far.setBlock(end, block("toms_storage:inventory_cable_connector").defaultBlockState().setValue(InventoryCableConnectorBlock.FACING, Direction.DOWN).setValue(InventoryCableBlock.EAST, true), 3);
        far.setBlock(terminal, block("toms_storage:storage_terminal").defaultBlockState().setValue(AbstractStorageTerminalBlock.FACING, Direction.SOUTH), 3);
        ((Container) far.getBlockEntity(hub.above().east())).setItem(107, new ItemStack(Items.DIAMOND, 5));
        ((Container) far.getBlockEntity(end.below())).setItem(53, new ItemStack(Items.EMERALD, 3));
        ItemStack wireless = new ItemStack(item("toms_storage:adv_wireless_terminal"));
        wireless.set(Content.boundPosComponent.get(), new WorldPos(far.dimension(), terminal));
        p.setItemInHand(InteractionHand.MAIN_HAND, wireless);
        String[] saw = new String[4];
        t.startSequence()
            .thenWaitUntil(() -> asleep(t, far, terminal, end))
            .thenExecute(() -> {
                open(t, p);
                saw[0] = "at once " + list(menu(t, p)).size() + " kinds";
            })
            .thenWaitUntil(() -> t.assertTrue(has(p, Items.DIAMOND, 5) && has(p, Items.EMERALD, 3), "the list is not complete: " + list(menu(t, p))))
            .thenIdle(3)
            .thenExecute(() -> {
                for (String key : List.of("storage:terminal", "storage:cable", "storage:remote")) t.assertTrue(Quests.recorded(p, key), "no credit for " + key);
                t.assertTrue(te(far, terminal).getSlotCount() == 270, "270 slots expected (216 + 54), a double chest counts once: " + te(far, terminal).getSlotCount());
                menu(t, p).onInteract(stored(Items.DIAMOND, 5), TerminalSyncManager.SlotAction.SHIFT_PULL, false);
                menu(t, p).onInteract(stored(Items.EMERALD, 3), TerminalSyncManager.SlotAction.SHIFT_PULL, false);
                t.assertTrue(p.getInventory().countItem(Items.DIAMOND) == 5 && p.getInventory().countItem(Items.EMERALD) == 3, "taking out did not work");
                p.getInventory().setItem(20, new ItemStack(Items.GOLD_INGOT, 7));
                StorageTerminalMenu m = menu(t, p);
                int slot = -1;
                for (int i = 0; i < m.slots.size(); i++) if (m.slots.get(i).getItem().is(Items.GOLD_INGOT)) slot = i;
                m.quickMoveStack(p, slot);
                t.assertTrue(p.getInventory().countItem(Items.GOLD_INGOT) == 0, "putting in did not work");
            })
            .thenIdle(600) // a world without players stops after 300
            .thenExecute(() -> {
                t.assertTrue(p.containerMenu instanceof StorageTerminalMenu && far.hasChunkAt(end), "the storage did not stay awake while the window was open");
                ((Container) far.getBlockEntity(end.below())).setItem(30, new ItemStack(Items.APPLE, 2)); // what was put in lies in the first slots
            })
            .thenWaitUntil(() -> t.assertTrue(has(p, Items.APPLE, 2) && has(p, Items.GOLD_INGOT, 7) && !has(p, Items.DIAMOND, 5), "the list stands still: " + list(menu(t, p))))
            .thenExecute(p::closeContainer)
            .thenWaitUntil(() -> asleep(t, far, terminal, end))
            .thenExecute(() -> open(t, p))
            .thenWaitUntil(() -> t.assertTrue(has(p, Items.APPLE, 2) && has(p, Items.GOLD_INGOT, 7), "something got lost on the way to the disk: " + list(menu(t, p))))
            .thenExecute(() -> {
                // Without the item in the bag the window closes: nobody else reaches into the storage from here.
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                t.assertTrue(!p.containerMenu.stillValid(p), "the window stays open without the wireless terminal");
                p.closeContainer();
                System.out.println("STORAGE from another world: " + saw[0] + ", 270 slots, out and in, stayed awake, let go, nothing lost");
                CombatTests.leave(p);
            })
            .thenSucceed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 800, batch = "storage_local")
    public void realTransfer(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        ServerLevel level = t.getLevel();
        BlockPos hub = t.absolutePos(new BlockPos(3, 1, 4)), terminal = hub.north();
        BlockPos source = hub.above(3), chest = hub.east();
        level.setBlockAndUpdate(chest, block("firstmark:steel_chest").defaultBlockState());
        level.setBlockAndUpdate(hub, block("toms_storage:inventory_connector").defaultBlockState());
        level.setBlockAndUpdate(terminal, block("toms_storage:storage_terminal").defaultBlockState().setValue(AbstractStorageTerminalBlock.FACING, Direction.SOUTH));
        level.setBlockAndUpdate(hub.above(), block("toms_storage:inventory_cable").defaultBlockState().setValue(InventoryCableBlock.UP, true).setValue(InventoryCableBlock.DOWN, true));
        level.setBlockAndUpdate(hub.above(2), block("toms_storage:basic_inventory_hopper").defaultBlockState()
                .setValue(AbstractInventoryHopperBlock.FACING, Direction.DOWN).setValue(AbstractInventoryHopperBlock.ENABLED, true));
        level.setBlockAndUpdate(source, Blocks.CHEST.defaultBlockState());
        Container input = (Container) level.getBlockEntity(source);
        t.startSequence().thenIdle(60).thenExecute(() -> {
            level.getBlockState(terminal).useWithoutItem(level, p, new BlockHitResult(terminal.getCenter(), Direction.NORTH, terminal, true));
            menu(t, p);
        }).thenIdle(10).thenExecute(() -> {
            for (String key : List.of("storage:terminal", "storage:cable", "storage:hopper", "storage:remote")) t.assertFalse(Quests.recorded(p, key), "early credit for " + key);
            input.setItem(0, new ItemStack(Items.APPLE, 3));
        }).thenWaitUntil(() -> {
            t.assertTrue(((Container) level.getBlockEntity(chest)).countItem(Items.APPLE) > 0, "nothing moved");
            t.assertTrue(Quests.recorded(p, "storage:hopper"), "hopper moved an item without credit");
        }).thenExecute(() -> {
            p.closeContainer();
            level.setBlockAndUpdate(hub.west(), Blocks.CHEST.defaultBlockState());
            level.getBlockState(terminal).useWithoutItem(level, p, new BlockHitResult(terminal.getCenter(), Direction.NORTH, terminal, true));
        }).thenWaitUntil(() -> t.assertTrue(Quests.recorded(p, "storage:terminal"), "two chests, no credit"))
            .thenExecute(() -> {
                t.assertFalse(Quests.recorded(p, "storage:cable") || Quests.recorded(p, "storage:remote"), "local storage counts as remote");
                p.closeContainer();
                CombatTests.leave(p);
            }).thenSucceed();
    }

    private static void asleep(GameTestHelper t, ServerLevel far, BlockPos... at) {
        for (BlockPos b : at) t.assertTrue(!far.hasChunkAt(b), "still loaded: " + b);
    }

    private static void open(GameTestHelper t, ServerPlayer p) {
        p.getMainHandItem().use(p.level(), p, InteractionHand.MAIN_HAND);
        t.assertTrue(p.containerMenu instanceof StorageTerminalMenu, "the window did not open: " + p.containerMenu);
    }

    private static StorageTerminalMenu menu(GameTestHelper t, ServerPlayer p) {
        if (p.containerMenu instanceof StorageTerminalMenu m) return m;
        throw new IllegalStateException("the window is closed");
    }

    private static StorageTerminalBlockEntity te(ServerLevel l, BlockPos at) {
        return (StorageTerminalBlockEntity) l.getBlockEntity(at);
    }

    private static StoredItemStack stored(Item i, long n) {
        return new StoredItemStack(new ItemStack(i), n);
    }

    private static Map<String, Long> list(StorageTerminalMenu m) {
        Map<String, Long> out = new TreeMap<>();
        ((StorageTerminalBlockEntity) m.storageSlotList.getFirst().inventory).getStacks().keySet().forEach(s -> out.merge(s.getStack().getItem().toString(), s.getQuantity(), Long::sum));
        return out;
    }

    private static boolean has(ServerPlayer p, Item i, long n) {
        return p.containerMenu instanceof StorageTerminalMenu m && m.storageSlotList.getFirst().inventory.getStacks().values().stream().anyMatch(s -> s.getStack().is(i) && s.getQuantity() == n);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "storage")
    public void chestsAndRecipes(GameTestHelper t) {
        List<String> bad = new ArrayList<>();
        int x = 0;
        for (var e : Design.section("storage").getAsJsonArray("chests")) {
            var c = e.getAsJsonArray();
            String id = c.get(0).getAsString() + ":" + c.get(1).getAsString();
            int size = c.get(3).getAsInt();
            BlockPos at = t.absolutePos(new BlockPos(1, 1, 1 + x++ * 2));
            pair(t.getLevel(), at, block(id));
            Container both = ChestBlock.getContainer((ChestBlock) block(id), t.getLevel().getBlockState(at), t.getLevel(), at, true);
            if (both == null || both.getContainerSize() != size * 2) bad.add(id + ": double chest holds " + (both == null ? "nothing" : both.getContainerSize()));
            if (((Container) t.getLevel().getBlockEntity(at)).getContainerSize() != size) bad.add(id + " holds " + ((Container) t.getLevel().getBlockEntity(at)).getContainerSize());
            if (Block.getDrops(t.getLevel().getBlockState(at), t.getLevel(), at, null).stream().noneMatch(s -> s.is(item(id)))) bad.add(id + " does not drop itself");
        }
        Set<String> made = new HashSet<>();
        for (var r : t.getLevel().getServer().getRecipeManager().getRecipes()) {
            String out = BuiltInRegistries.ITEM.getKey(r.value().getResultItem(t.getLevel().registryAccess()).getItem()).toString();
            if (r.id().getNamespace().equals("reinfchest") || r.id().getNamespace().equals("travelersbackpack") && (r.id().getPath().contains("tier_upgrade") || r.id().getPath().endsWith("_smithing"))) bad.add("old recipe " + r.id());
            if (!out.startsWith("toms_storage:")) continue;
            made.add(out);
            for (var in : r.value().getIngredients()) for (ItemStack s : in.getItems()) {
                String i = BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
                if (Design.section("storage").getAsJsonArray("not").asList().stream().anyMatch(n -> i.contains(n.getAsString()))) bad.add(r.id() + " still takes " + i);
            }
        }
        for (var w : Design.section("storage").getAsJsonArray("toms")) for (int i = 2; i < 4; i++) for (var part : w.getAsJsonArray().get(i).getAsJsonArray()) if (!made.contains("toms_storage:" + part.getAsString())) bad.add("no recipe for " + part.getAsString());
        System.out.println("STORAGE chests and recipes, bad " + bad);
        t.assertTrue(bad.isEmpty(), bad.toString());
        t.succeed();
    }

    @SuppressWarnings("unchecked")
    private static int slots(ItemStack s) {
        return s.getOrDefault((DataComponentType<Integer>) BuiltInRegistries.DATA_COMPONENT_TYPE.get(ResourceLocation.parse("travelersbackpack:storage_slots")), 0);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "storage")
    public void backpackGrows(GameTestHelper t) {
        ServerPlayer p = CombatTests.player(t);
        ItemStack bag = new ItemStack(item("travelersbackpack:standard"));
        bag.set(DataComponents.CUSTOM_NAME, Component.literal("mine"));
        var inside = (DataComponentType<Object>) BuiltInRegistries.DATA_COMPONENT_TYPE.get(ResourceLocation.parse("travelersbackpack:backpack_container"));
        var content = com.tiviacz.travelersbackpack.components.BackpackContainerContents.fromItems(27, net.minecraft.core.NonNullList.withSize(27, new ItemStack(Items.DIAMOND, 3)));
        bag.set(inside, content);
        List<String> way = new ArrayList<>();
        for (var e : Design.section("storage").getAsJsonArray("steps")) {
            String up = Backpack.upgrade(bag);
            t.assertTrue(up.equals(e.getAsJsonArray().get(0).getAsString() + ":" + e.getAsJsonArray().get(1).getAsString()), "wrong upgrade: " + up);
            item(up);
            bag = Backpack.next(bag);
            way.add(up + " " + slots(bag));
            t.assertTrue(slots(bag) == e.getAsJsonArray().get(3).getAsInt() && bag.getHoverName().getString().equals("mine"), "the backpack lost something: " + way);
            var open = new com.tiviacz.travelersbackpack.inventory.BackpackWrapper(bag, com.tiviacz.travelersbackpack.inventory.BackpackWrapper.DUMMY.getOpenContext(), p);
            int full = 0;
            for (int i = 0; i < open.getStorage().getSlots(); i++) full += open.getStorage().getStackInSlot(i).getCount();
            t.assertTrue(open.getStorage().getSlots() == slots(bag) && full == 81, "opened it has " + open.getStorage().getSlots() + " slots and " + full + " diamonds");
        }
        t.assertTrue(Backpack.upgrade(bag).isEmpty() && Backpack.next(bag).isEmpty() && Backpack.next(new ItemStack(Items.STICK)).isEmpty(), "it goes on after the last step");
        ItemStack small = new ItemStack(item("travelersbackpack:standard"));
        t.assertTrue(dev.emi.trinkets.api.TrinketItem.equipItem(p, small), "it does not go on the back");
        t.assertTrue(dev.worldkeepers.combat.Forge.combine(Backpack.worn(p), new ItemStack(item(Backpack.upgrade(Backpack.worn(p))))) instanceof dev.worldkeepers.combat.Forge.Done d && slots(d.out()) == 45, "the forge does not make it bigger");
        System.out.println("STORAGE backpack " + way + "");
        CombatTests.leave(p);
        t.succeed();
    }
}
