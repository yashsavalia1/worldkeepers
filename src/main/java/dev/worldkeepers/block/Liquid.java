package dev.worldkeepers.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;

/** A plain liquid for the machines: still, flowing, a block and the bucket. The bucket has the id of the plan. */
public final class Liquid extends FlowingFluid {
    private final boolean still;
    private Liquid other;
    private Item bucket;
    private LiquidBlock block;

    private Liquid(boolean still) {
        this.still = still;
        if (!still) registerDefaultState(getStateDefinition().any().setValue(LEVEL, 7));
    }

    static Liquid register(ResourceLocation id, Item.Properties bucket) {
        Liquid still = new Liquid(true), flowing = new Liquid(false);
        still.other = flowing;
        flowing.other = still;
        Registry.register(BuiltInRegistries.FLUID, id, still);
        Registry.register(BuiltInRegistries.FLUID, id.withPrefix("flowing_"), flowing);
        still.block = flowing.block = Registry.register(BuiltInRegistries.BLOCK, id, new LiquidBlock(still, BlockBehaviour.Properties.ofFullCopy(Blocks.WATER)));
        still.bucket = flowing.bucket = Registry.register(BuiltInRegistries.ITEM, id, new BucketItem(still, bucket.craftRemainder(Items.BUCKET).stacksTo(1)));
        return still;
    }

    @Override
    public Fluid getFlowing() {
        return still ? other : this;
    }

    @Override
    public Fluid getSource() {
        return still ? this : other;
    }

    @Override
    public Item getBucket() {
        return bucket;
    }

    @Override
    public boolean isSame(Fluid fluid) {
        return fluid == this || fluid == other;
    }

    @Override
    public boolean isSource(FluidState state) {
        return still;
    }

    @Override
    public int getAmount(FluidState state) {
        return still ? 8 : state.getValue(LEVEL);
    }

    @Override
    protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
        super.createFluidStateDefinition(builder);
        builder.add(LEVEL);
    }

    @Override
    protected boolean canConvertToSource(Level level) {
        return false;
    }

    @Override
    protected void beforeDestroyingBlock(LevelAccessor level, BlockPos pos, BlockState state) {
        Block.dropResources(state, level, pos, state.hasBlockEntity() ? level.getBlockEntity(pos) : null);
    }

    @Override
    protected int getSlopeFindDistance(LevelReader level) {
        return 2;
    }

    @Override
    protected int getDropOff(LevelReader level) {
        return 2;
    }

    @Override
    public int getTickDelay(LevelReader level) {
        return 15;
    }

    @Override
    protected float getExplosionResistance() {
        return 100;
    }

    @Override
    protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, Fluid fluid, Direction side) {
        return side == Direction.DOWN && !isSame(fluid);
    }

    @Override
    protected BlockState createLegacyBlock(FluidState state) {
        return block.defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
    }
}
