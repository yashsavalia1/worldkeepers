package dev.worldkeepers.block;

import com.mojang.serialization.Codec;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Supplier;

/** A vanilla chest or barrel that remembers a loot list. What each player finds in it is saved with that player. */
public final class LootChest {
    private static final AttachmentType<String> LOOT = AttachmentRegistry.<String>builder().persistent(Codec.STRING).buildAndRegister(Worldkeepers.id("loot"));

    /** An empty one is filled again after three days, so that no find is a matter of one throw. */
    private static final int REFILL = 72000;

    private LootChest() {}

    static void init() {
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, be) -> {
            if (player.isCreative()) return true;
            if (be == null || !be.hasAttached(LOOT)) {
                if (player instanceof ServerPlayer p) dev.worldkeepers.world.Boxes.look(p, pos);
                return true;
            }
            player.displayClientMessage(Component.literal("It stays. Others will look inside too."), true);
            return false;
        });
    }

    static void place(ServerLevel level, BlockPos pos, Direction facing, String loot) {
        if (!(level.getBlockEntity(pos) instanceof Container)) {
            level.setBlockAndUpdate(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing.getAxis().isHorizontal() ? facing : Direction.NORTH));
        }
        BlockEntity be = level.getBlockEntity(pos);
        be.setAttached(LOOT, loot);
        be.setChanged();
    }

    static boolean open(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        BlockEntity be = level.getBlockEntity(pos);
        String loot = be == null ? null : be.getAttached(LOOT);
        if (loot == null) return dev.worldkeepers.dungeon.Finds.use(player, pos);
        show(player, pos, true, () -> {
            List<ItemStack> found = BlockSystem.loot(level, loot, player.getLuck());
            Hooks.signal(player, "chest:" + loot);
            return found;
        });
        return true;
    }

    /** The name of a chest in what a player remembers. */
    public static String key(ServerLevel level, BlockPos pos) {
        return level.dimension().location() + "@" + pos.toShortString().replace(" ", "");
    }

    /** Opens what this player left in it. first: what they find the first time, and with again also three days after they emptied it. */
    public static void show(ServerPlayer player, BlockPos pos, boolean again, Supplier<List<ItemStack>> first) {
        ServerLevel level = player.serverLevel();
        Vec3 center = pos.getCenter();
        String key = key(level, pos);
        SimpleContainer box = new SimpleContainer(27) {
            @Override
            public boolean stillValid(Player p) {
                return p.level() == level && p.distanceToSqr(center) < 64;
            }

            @Override
            public void stopOpen(Player p) {
                lid(level, pos, false);
            }
        };
        CompoundTag mine = Keeper.of(player).sub("chests");
        if (mine.contains(key) && !(again && mine.getCompound(key).getList("Items", 10).isEmpty() && level.getServer().overworld().getGameTime() - mine.getCompound(key).getLong("since") > REFILL)) {
            ContainerHelper.loadAllItems(mine.getCompound(key), box.getItems(), player.registryAccess());
        } else {
            for (ItemStack stack : first.get()) {
                if (stack.isEmpty()) continue;
                int slot = level.random.nextInt(27);
                while (!box.getItem(slot).isEmpty()) slot = (slot + 1) % 27;
                box.setItem(slot, stack);
            }
            save(player, key, box);
            Fx.ring(level, ParticleTypes.WAX_ON, center.add(0, .5, 0), .7, 14);
            Fx.sound(level, center, SoundEvents.PLAYER_LEVELUP, .35f, 1.7f);
        }
        box.addListener(c -> save(player, key, box));
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> ChestMenu.threeRows(id, inventory, box), level.getBlockState(pos).getBlock().getName()));
        lid(level, pos, true);
    }

    private static void save(ServerPlayer player, String key, SimpleContainer box) {
        CompoundTag tag = ContainerHelper.saveAllItems(new CompoundTag(), box.getItems(), player.registryAccess());
        tag.putLong("since", player.server.overworld().getGameTime());
        Keeper.of(player).sub("chests").put(key, tag);
    }

    private static void lid(ServerLevel level, BlockPos pos, boolean open) {
        BlockState state = level.getBlockState(pos);
        boolean chest = state.getBlock() instanceof ChestBlock;
        if (chest) level.blockEvent(pos, state.getBlock(), 1, open ? 1 : 0);
        else if (state.hasProperty(BlockStateProperties.OPEN)) level.setBlock(pos, state.setValue(BlockStateProperties.OPEN, open), 3);
        Fx.sound(level, pos.getCenter(), chest ? open ? SoundEvents.CHEST_OPEN : SoundEvents.CHEST_CLOSE : open ? SoundEvents.BARREL_OPEN : SoundEvents.BARREL_CLOSE, .5f, 1);
    }
}
