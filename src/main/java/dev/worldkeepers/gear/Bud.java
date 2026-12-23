package dev.worldkeepers.gear;

import com.mojang.serialization.MapCodec;
import dev.worldkeepers.core.Fx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Where the Bone pick took ore, a knuckle of bone grows and brings one more piece. It remembers which, so nothing can be planted twice. */
public final class Bud extends BaseEntityBlock {
    static final IntegerProperty AGE = IntegerProperty.create("age", 0, 2);
    private static final MapCodec<Bud> CODEC = simpleCodec(Bud::new);
    /** Ticks for each of the two steps. */
    static final int STEP = 400;

    Bud(BlockBehaviour.Properties p) {
        super(p);
        registerDefaultState(defaultBlockState().setValue(AGE, 0));
    }

    static void plant(ServerLevel level, BlockPos pos, ItemStack seed) {
        if (!level.isLoaded(pos) || !level.getBlockState(pos).isAir()) return;
        boolean wall = false;
        for (var d : net.minecraft.core.Direction.values()) wall |= level.getBlockState(pos.relative(d)).isFaceSturdy(level, pos.relative(d), d.getOpposite());
        if (!wall) return;
        level.setBlock(pos, GearSystem.BUD.defaultBlockState(), 3);
        if (level.getBlockEntity(pos) instanceof Entry e) {
            e.seed = seed;
            e.setChanged();
        }
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 5, .3, .3, .3, 0);
        Fx.sound(level, Vec3.atCenterOf(pos), SoundEvents.BONE_BLOCK_PLACE, .7f, 1.4f);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(AGE);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entry(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, GearSystem.BUD_ENTRY, (l, pos, s, e) -> e.tick((ServerLevel) l, pos, s));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(AGE) < 2) return InteractionResult.PASS;
        if (!level.isClientSide) level.destroyBlock(pos, false, player);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (!state.is(now.getBlock()) && state.getValue(AGE) == 2 && level.getBlockEntity(pos) instanceof Entry e && !e.seed.isEmpty()) popResource(level, pos, e.seed.copy());
        super.onRemove(state, level, pos, now, moved);
    }

    public static final class Entry extends BlockEntity {
        ItemStack seed = ItemStack.EMPTY;
        int left = STEP;

        public Entry(BlockPos pos, BlockState state) {
            super(GearSystem.BUD_ENTRY, pos, state);
        }

        void tick(ServerLevel level, BlockPos pos, BlockState s) {
            int age = s.getValue(AGE);
            if (age == 2) {
                if (level.getGameTime() % 40 == 0) level.sendParticles(ParticleTypes.WAX_ON, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 1, .3, .3, .3, 0);
                return;
            }
            if (--left > 0) return;
            left = STEP;
            setChanged();
            level.setBlock(pos, s.setValue(AGE, age + 1), 3);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 6, .3, .3, .3, 0);
            Fx.sound(level, Vec3.atCenterOf(pos), SoundEvents.BONE_BLOCK_PLACE, .5f, .9f + age * .4f);
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider access) {
            super.saveAdditional(tag, access);
            if (!seed.isEmpty()) tag.put("seed", seed.save(access));
            tag.putInt("left", left);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider access) {
            super.loadAdditional(tag, access);
            seed = ItemStack.parseOptional(access, tag.getCompound("seed"));
            left = tag.getInt("left");
        }
    }
}
