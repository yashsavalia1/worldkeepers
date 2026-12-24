package dev.worldkeepers.client.storage;

import com.tom.storagemod.Content;
import com.tom.storagemod.block.AbstractStorageTerminalBlock;
import com.tom.storagemod.components.WorldPos;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.client.Scenes;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.properties.ChestType;

/** Pictures for the test: the chests, and the storage in the Workshop opened from the Overworld. */
final class StorageScenes {
    private StorageScenes() {}

    static void init() {
        Scenes.add("storage_chests", mc -> {
            String[] ids = {"firstmark:steel_chest", "museum:brass_chest", "workshop:tack_chest"};
            for (int i = 0; i < 3; i++) Scenes.command(mc, "item replace entity @s hotbar." + i + " with " + ids[i]);
            mc.getSingleplayerServer().execute(() -> {
                var p = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
                for (int i = 0; i < 3; i++) {
                    BlockPos at = p.blockPosition().offset((1 - i) * 3, 0, 4);
                    var chest = block(ids[i]).defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH);
                    p.serverLevel().setBlock(at.above(2).south(), chest, 3);
                    p.serverLevel().setBlock(at, chest.setValue(ChestBlock.TYPE, ChestType.RIGHT), 18);
                    p.serverLevel().setBlock(at.west(), chest.setValue(ChestBlock.TYPE, ChestType.LEFT), 18);
                }
            });
            Scenes.command(mc, "tp @s ~ ~1 ~1 0 25");
        }, 300);
        Scenes.add("storage_far", mc -> mc.getSingleplayerServer().execute(() -> {
            var p = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
            ServerLevel far = Worldkeepers.level(p.server, "workshop");
            BlockPos hub = new BlockPos(3007, 250, 3007);
            far.setBlock(hub, block("toms_storage:inventory_connector").defaultBlockState(), 3);
            far.setBlock(hub.above(), block("workshop:tack_chest").defaultBlockState(), 3);
            far.setBlock(hub.north(), block("toms_storage:storage_terminal").defaultBlockState().setValue(AbstractStorageTerminalBlock.FACING, Direction.SOUTH), 3);
            Container chest = (Container) far.getBlockEntity(hub.above());
            int i = 0;
            for (var item : new net.minecraft.world.item.Item[]{Items.DIAMOND, Items.APPLE, Items.OAK_LOG, Items.IRON_INGOT, Items.BREAD}) chest.setItem(i++ * 20, new ItemStack(item, 7 * i));
            ItemStack wireless = new ItemStack(Content.advWirelessTerminal.get());
            wireless.set(Content.boundPosComponent.get(), new WorldPos(far.dimension(), hub.north()));
            p.setItemInHand(InteractionHand.MAIN_HAND, wireless);
            wireless.use(p.level(), p, InteractionHand.MAIN_HAND);
        }), 100);
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
    }
}
