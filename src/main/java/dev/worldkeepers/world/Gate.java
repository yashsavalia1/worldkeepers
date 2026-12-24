package dev.worldkeepers.world;

import com.mojang.serialization.MapCodec;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.portal.Portals;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** The light in a portal and in the door of the Night Shift. Walk in and you are somewhere else. */
public final class Gate extends BaseEntityBlock implements LiquidBlockContainer {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    private static final MapCodec<Gate> CODEC = simpleCodec(Gate::new);
    private static final VoxelShape X = box(0, 0, 6, 16, 16, 10), Z = box(6, 0, 0, 10, 16, 16);

    Gate(BlockBehaviour.Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X));
    }

    /** Remembers which world lies behind it, and the frame it burns in: its name, its bottom left block and where its right side is. No frame: the door of the Night Shift. */
    public static final class Entry extends BlockEntity {
        public String to = "", frame = "";
        public BlockPos at = BlockPos.ZERO;
        public Direction right = Direction.EAST;

        public Entry(BlockPos pos, BlockState state) {
            super(WorldSystem.GATE_ENTRY, pos, state);
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
            tag.putString("to", to);
            if (frame.isEmpty()) return;
            tag.putString("frame", frame);
            tag.putLong("at", at.asLong());
            tag.putInt("right", right.get2DDataValue());
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
            to = tag.getString("to");
            frame = tag.getString("frame");
            at = BlockPos.of(tag.getLong("at"));
            right = Direction.from2DDataValue(tag.getInt("right"));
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

    /** Only the Night Shift has a door that was built for the player. */
    private static boolean door(Level level, String to) {
        return to.equals("night_shift") || Worldkeepers.ns(level).equals("night_shift");
    }

    /** The marks of all buildings of a world that begin like this: where, and how the building is turned. */
    public static Map<BlockPos, Map.Entry<String, Rotation>> marks(ServerLevel level, String start) {
        Map<BlockPos, Map.Entry<String, Rotation>> out = new HashMap<>();
        Plan plan = Plan.of(level);
        if (plan != null && !plan.flat) for (Plan.Place p : plan.places) for (Build.Mark m : p.build().marks) {
            if (m.key().startsWith(start)) out.put(Plan.at(p.site(), m), Map.entry(m.key(), p.site().rotation()));
        }
        return out;
    }

    /** Where players arrive in a world, or null. */
    public static BlockPos spawn(ServerLevel level) {
        Plan plan = Plan.of(level);
        return plan == null || plan.flat ? null : plan.spawn();
    }

    /** One block of light in a portal. */
    public static void light(ServerLevel level, BlockPos p, Direction.Axis axis, String to, String frame, BlockPos at, Direction right) {
        level.setBlock(p, WorldSystem.GATE.defaultBlockState().setValue(AXIS, axis), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        if (!(level.getBlockEntity(p) instanceof Entry e)) return;
        e.to = to;
        e.frame = frame;
        e.at = at;
        e.right = right;
        e.setChanged();
        level.sendBlockUpdated(p, e.getBlockState(), e.getBlockState(), Block.UPDATE_CLIENTS);
    }

    /** Fills the arch around a mark. The narrower of the two directions is the arch; without one it stands free, three wide. */
    static void open(ServerLevel level, BlockPos at, String to, Rotation rotation) {
        if (!door(level, to)) return;
        Set<BlockPos> x = fill(level, at, Direction.Axis.X), z = fill(level, at, Direction.Axis.Z);
        Direction.Axis axis = x != null && (z == null || x.size() <= z.size()) ? Direction.Axis.X : z != null ? Direction.Axis.Z : rotation.ordinal() % 2 == 0 ? Direction.Axis.X : Direction.Axis.Z;
        Set<BlockPos> cells = axis == Direction.Axis.X ? x : z;
        if (cells == null) {
            cells = new HashSet<>();
            for (int i = -1; i <= 1; i++) for (int y = 0; y < 4; y++) {
                BlockPos p = at.relative(axis, i).above(y);
                if (free(level, p)) cells.add(p);
            }
        }
        for (BlockPos p : cells) light(level, p, axis, to, "", BlockPos.ZERO, Direction.EAST);
    }

    private static boolean free(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return s.isAir() || s.is(WorldSystem.GATE) || s.is(Build.state("worldkeepers:gateway").getBlock()) || s.canBeReplaced() && s.getFluidState().isEmpty();
    }

    private static Set<BlockPos> fill(ServerLevel level, BlockPos at, Direction.Axis axis) {
        Set<BlockPos> seen = new HashSet<>(Set.of(at));
        ArrayDeque<BlockPos> todo = new ArrayDeque<>(seen);
        while (!todo.isEmpty()) {
            BlockPos p = todo.poll();
            for (BlockPos q : new BlockPos[]{p.above(), p.below(), p.relative(axis, 1), p.relative(axis, -1)}) {
                if (!free(level, q) || !seen.add(q)) continue;
                if (Math.abs(q.get(axis) - at.get(axis)) > 6 || Math.abs(q.getY() - at.getY()) > 12) return null;
                todo.add(q);
            }
        }
        return seen;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(AXIS);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entry(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(AXIS) == Direction.Axis.X ? X : Z;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!((entity.getControllingPassenger() instanceof ServerPlayer q ? q : entity) instanceof ServerPlayer p) || !(level.getBlockEntity(pos) instanceof Entry e) || !getShape(state, level, pos, CollisionContext.empty()).bounds().move(pos).intersects(entity.getBoundingBox())) return;
        if (!e.frame.isEmpty()) Portals.enter(p, e);
        else if (door(level, e.to)) Travel.enter(p, e.to);
        // From a save in which the story still opened the gates.
        else level.removeBlock(pos, false);
    }

    /** The light goes out from block to block when the frame beside it breaks. */
    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState other, LevelAccessor level, BlockPos pos, BlockPos from) {
        boolean open = side.getAxis() != Direction.Axis.Y && side.getAxis() != state.getValue(AXIS) || other.is(this) || !other.canBeReplaced();
        return !open && level.getBlockEntity(pos) instanceof Entry e && !e.frame.isEmpty() ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (!now.is(this) && level instanceof ServerLevel l && l.getBlockEntity(pos) instanceof Entry e && !e.frame.isEmpty()) Portals.out(l, e);
        super.onRemove(state, level, pos, now, moved);
    }

    @Override
    public boolean canPlaceLiquid(Player player, BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
        return false;
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) {
        return false;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (r.nextInt(5) == 0) level.addParticle(ParticleTypes.END_ROD, pos.getX() + r.nextDouble(), pos.getY() + r.nextDouble(), pos.getZ() + r.nextDouble(), 0, .01, 0);
        if (r.nextInt(300) == 0) level.playLocalSound(pos, net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, net.minecraft.sounds.SoundSource.BLOCKS, .6f, .5f + r.nextFloat() * .4f, false);
    }
}
