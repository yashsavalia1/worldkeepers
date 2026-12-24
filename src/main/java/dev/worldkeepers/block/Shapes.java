package dev.worldkeepers.block;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.serialization.MapCodec;
import dev.worldkeepers.core.Content;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** The block shapes vanilla has no class for. */
public final class Shapes {
    private Shapes() {}

    /** Grows on any ground, and from any ceiling. */
    static final class Plant extends BushBlock {
        private static final VoxelShape SHAPE = box(3, 0, 3, 13, 13, 13);

        Plant(Properties p) {
            super(p);
        }

        @Override
        protected MapCodec<Plant> codec() {
            return simpleCodec(Plant::new);
        }

        @Override
        protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return holds(level, pos.below(), Direction.UP) || holds(level, pos.above(), Direction.DOWN);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            Vec3 off = state.getOffset(level, pos);
            return SHAPE.move(off.x, off.y, off.z);
        }
    }

    static final class TallPlant extends DoublePlantBlock {
        TallPlant(Properties p) {
            super(p);
        }

        @Override
        public MapCodec<TallPlant> codec() {
            return simpleCodec(TallPlant::new);
        }

        @Override
        protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
            return !state.getCollisionShape(level, pos).getFaceShape(Direction.UP).isEmpty();
        }
    }

    private static boolean holds(LevelReader level, BlockPos pos, Direction face) {
        return !level.getBlockState(pos).getCollisionShape(level, pos).getFaceShape(face).isEmpty();
    }

    /** A plant for the field. It takes any light, because some worlds have no day. */
    static final class Crop extends CropBlock {
        private final JsonObject def;
        private final List<String> ground;
        private final boolean only;
        private final String grows;

        Crop(Properties p, JsonObject def) {
            super(p);
            this.def = def;
            ground = Content.strings(def, "ground");
            only = Content.flag(def, "only", false);
            grows = Content.str(def, "grows", "");
        }

        @Override
        public MapCodec<Crop> codec() {
            return simpleCodec(p -> new Crop(p, def));
        }

        @Override
        protected ItemLike getBaseSeedId() {
            return BuiltInRegistries.ITEM.get(ResourceLocation.parse(Content.str(def, "seed", "")));
        }

        private boolean own(BlockState below) {
            return ground.contains(BuiltInRegistries.BLOCK.getKey(below.getBlock()).toString());
        }

        @Override
        protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
            return own(state) || !only && (state.getBlock() instanceof FarmBlock || state.getBlock() instanceof Soil);
        }

        @Override
        protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return mayPlaceOn(level.getBlockState(pos.below()), level, pos.below());
        }

        @Override
        protected boolean isRandomlyTicking(BlockState state) {
            return !grows.isEmpty() || super.isRandomlyTicking(state);
        }

        @Override
        protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            BlockState below = level.getBlockState(pos.below());
            float speed = below.getBlock() instanceof FarmBlock ? getGrowthSpeed(this, level, pos) : 8;
            if (!isMaxAge(state) && random.nextInt((int) (25 / speed) + 1) == 0) level.setBlock(pos, getStateForAge(getAge(state) + 1), 2);
            swell(level, pos);
        }

        @Override
        public void growCrops(Level level, BlockPos pos, BlockState state) {
            super.growCrops(level, pos, state);
            swell(level, pos);
        }

        /** A ripe one that turns into something three blocks wide needs that much room. */
        private void swell(Level level, BlockPos pos) {
            BlockState now = level.getBlockState(pos);
            if (grows.isEmpty() || !now.is(this) || !isMaxAge(now)) return;
            for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 1, 1)))
                if (!p.equals(pos) && !level.getBlockState(p).canBeReplaced()) return;
            level.setBlockAndUpdate(pos, BuiltInRegistries.BLOCK.get(ResourceLocation.parse(grows)).defaultBlockState());
        }
    }

    /** Carries every crop without a hoe or water, and they grow about twice as fast. */
    public static final class Soil extends Block {
        Soil(Properties p) {
            super(p);
        }

        @Override
        protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            BlockState plant = level.getBlockState(pos.above());
            if (plant.getBlock() instanceof CropBlock c && !c.isMaxAge(plant) && random.nextInt(5) < 2) level.setBlock(pos.above(), c.getStateForAge(c.getAge(plant) + 1), 2);
        }
    }

    /** Never decays: buildings and trees of other worlds have no vanilla logs near. */
    static final class Leaves extends LeavesBlock {
        Leaves(Properties p) {
            super(p);
        }

        @Override
        public MapCodec<Leaves> codec() {
            return simpleCodec(Leaves::new);
        }

        @Override
        protected boolean isRandomlyTicking(BlockState state) {
            return false;
        }

        @Override
        protected boolean decaying(BlockState state) {
            return false;
        }
    }

    /** Furniture and machines. Outline and collision come from the boxes of the model, front to the north. */
    static final class Prop extends Block {
        static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
        private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);

        Prop(Properties p, List<JsonObject> model) {
            super(p);
            registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
            for (Direction d : Direction.Plane.HORIZONTAL) {
                VoxelShape all = net.minecraft.world.phys.shapes.Shapes.empty();
                for (JsonObject b : model) all = net.minecraft.world.phys.shapes.Shapes.or(all, part(b, d));
                shapes.put(d, all.isEmpty() ? net.minecraft.world.phys.shapes.Shapes.block() : all.optimize());
            }
        }

        private static VoxelShape part(JsonObject b, Direction d) {
            JsonArray o = b.getAsJsonArray("o"), s = b.getAsJsonArray("s");
            double x0 = o.get(0).getAsDouble(), y0 = o.get(1).getAsDouble(), z0 = o.get(2).getAsDouble();
            double x1 = x0 + s.get(0).getAsDouble(), y1 = y0 + s.get(1).getAsDouble(), z1 = z0 + s.get(2).getAsDouble();
            return switch (d) {
                case EAST -> box(16 - z1, y0, x0, 16 - z0, y1, x1);
                case SOUTH -> box(16 - x1, y0, 16 - z1, 16 - x0, y1, 16 - z0);
                case WEST -> box(z0, y0, 16 - x1, z1, y1, 16 - x0);
                default -> box(x0, y0, z0, x1, y1, z1);
            };
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            // super's constructor asks for the shape of the default state before the map exists
            return shapes == null ? net.minecraft.world.phys.shapes.Shapes.block() : shapes.getOrDefault(state.getValue(FACING), net.minecraft.world.phys.shapes.Shapes.block());
        }

        @Override
        protected BlockState rotate(BlockState state, Rotation rotation) {
            return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
        }

        @Override
        protected BlockState mirror(BlockState state, Mirror mirror) {
            return state.rotate(mirror.getRotation(state.getValue(FACING)));
        }
    }
}
