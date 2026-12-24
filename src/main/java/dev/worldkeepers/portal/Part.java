package dev.worldkeepers.portal;

import com.mojang.serialization.MapCodec;
import dev.worldkeepers.Worldkeepers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;

/** A piece of the portal that belongs to a world. It looks like the block of the plan, but nothing takes it away. */
public final class Part extends BaseEntityBlock {
    private static final MapCodec<Part> CODEC = simpleCodec(Part::new);
    public static final Block BLOCK = Registry.register(BuiltInRegistries.BLOCK, Worldkeepers.id("portal_part"),
            new Part(BlockBehaviour.Properties.of().strength(-1, 3600000).noOcclusion().noLootTable().sound(SoundType.STONE).pushReaction(PushReaction.BLOCK)));
    public static final BlockEntityType<Entry> ENTRY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Worldkeepers.id("portal_part"), BlockEntityType.Builder.of(Entry::new, BLOCK).build(null));

    private Part(BlockBehaviour.Properties p) {
        super(p);
    }

    /** Registers both while the game still takes new blocks. */
    static void init() {}

    /** Remembers which block it looks like. */
    public static final class Entry extends BlockEntity {
        public String id = "";

        public Entry(BlockPos pos, BlockState state) {
            super(ENTRY, pos, state);
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
            tag.putString("part", id);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
            id = tag.getString("part");
        }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider lookup) {
            return saveCustomOnly(lookup);
        }

        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }
    }

    static void put(ServerLevel level, BlockPos p, String id) {
        level.setBlock(p, BLOCK.defaultBlockState(), UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE);
        if (!(level.getBlockEntity(p) instanceof Entry e)) return;
        e.id = id;
        e.setChanged();
        level.sendBlockUpdated(p, e.getBlockState(), e.getBlockState(), UPDATE_CLIENTS);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entry(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }
}
