package dev.worldkeepers.enchanting;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Table, Anvil and bookshelves of the towns: they look like the game's own, but nobody can break them. */
public final class Town {
    static final BooleanProperty FILLED = BooleanProperty.create("filled");
    public static final Block TABLE = block("town_table", new EnchantingTableBlock(of(Blocks.ENCHANTING_TABLE)) {
        @Override
        public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
            return new ItemStack(Items.ENCHANTING_TABLE);
        }
    });
    public static final Block ANVIL = block("town_anvil", new AnvilBlock(of(Blocks.ANVIL)) {
        /** It neither falls nor wears out. */
        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {}

        @Override
        public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
            return new ItemStack(Items.ANVIL);
        }
    });
    public static final Block SHELF = block("town_shelf", new Shelf(of(Blocks.BOOKSHELF).noOcclusion()));

    private Town() {}

    private static BlockBehaviour.Properties of(Block like) {
        return BlockBehaviour.Properties.ofFullCopy(like).strength(-1, 3600000).noLootTable();
    }

    private static Block block(String name, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK, Worldkeepers.id(name), block);
    }

    static void init() {
        BlockEntityType.ENCHANTING_TABLE.addSupportedBlock(TABLE);
        WorldSystem.onMark("enchanting", (level, arg, pos, site) -> level.setBlockAndUpdate(pos, TABLE.defaultBlockState()));
        WorldSystem.onMark("anvil", (level, arg, pos, site) -> level.setBlockAndUpdate(pos, ANVIL.defaultBlockState().setValue(AnvilBlock.FACING, site.rotation().rotate(Direction.SOUTH).getClockWise())));
        WorldSystem.onMark("bookshelf", (level, arg, pos, site) -> {
            Shelves s = Shelves.of(level.getServer());
            level.setBlockAndUpdate(pos, SHELF.defaultBlockState().setValue(FILLED, s.placed++ < s.count));
            s.setDirty();
        });
    }

    /** How many bookshelves the tables of all towns have, for the whole server. */
    static final class Shelves extends SavedData {
        int count = Enchants.TOWN, placed;

        static Shelves of(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(Shelves::new, Shelves::read, DataFixTypes.LEVEL), Worldkeepers.ID + "_enchanting");
        }

        private static Shelves read(CompoundTag tag, HolderLookup.Provider access) {
            Shelves s = new Shelves();
            s.count = tag.getInt("shelves");
            s.placed = tag.getInt("placed");
            return s;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider access) {
            tag.putInt("shelves", count);
            tag.putInt("placed", placed);
            return tag;
        }
    }

    /** One of the 15 spots. Empty it is see-through, and one walks through it. */
    private static final class Shelf extends Block {
        Shelf(Properties of) {
            super(of);
            registerDefaultState(defaultBlockState().setValue(FILLED, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FILLED);
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(FILLED) ? Shapes.block() : Shapes.empty();
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (state.getValue(FILLED) || !stack.is(Items.BOOKSHELF)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (player instanceof ServerPlayer p) {
                stack.consume(1, p);
                level.setBlockAndUpdate(pos, state.setValue(FILLED, true));
                level.playSound(null, pos, SoundEvents.CHISELED_BOOKSHELF_INSERT, SoundSource.BLOCKS, 1, 1);
                ((ServerLevel) level).sendParticles(ParticleTypes.ENCHANT, pos.getX() + .5, pos.getY() + 1.2, pos.getZ() + .5, 30, .4, .4, .4, .3);
                Shelves s = Shelves.of(p.server);
                s.count = Math.min(Enchants.shelves(1, 1), s.count + 1);
                s.setDirty();
                p.displayClientMessage(Component.literal(s.count + " of " + Enchants.shelves(1, 1) + " bookshelves. They count for the tables of all towns."), true);
                Hooks.signal(p, "bookshelf");
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (state.getValue(FILLED)) return InteractionResult.PASS;
            if (player instanceof ServerPlayer p) p.displayClientMessage(Component.literal("A free spot. Click it with a Bookshelf, and the Enchanting Table can do more."), true);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
            return new ItemStack(Items.BOOKSHELF);
        }
    }

    /** Bookshelves that count for the table at this place. */
    static int shelves(Level level, BlockPos table) {
        if (level.getBlockState(table).is(TABLE)) return Shelves.of(level.getServer()).count;
        int n = 0;
        for (BlockPos at : EnchantingTableBlock.BOOKSHELF_OFFSETS) if (EnchantingTableBlock.isValidBookShelf(level, table, at)) n++;
        return Math.min(n, Enchants.shelves(1, 1));
    }
}
