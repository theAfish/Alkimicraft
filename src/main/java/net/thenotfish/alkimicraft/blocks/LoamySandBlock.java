package net.thenotfish.alkimicraft.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;
import net.thenotfish.alkimicraft.init.BlockInit;

/** Passive soil. Only the core creates branches; these flags record their actual paths. */
public final class LoamySandBlock extends PoplarSoilBlock {
    public static final BooleanProperty ROOTED = BooleanProperty.of("rooted");
    public static final BooleanProperty EXPOSED = BooleanProperty.of("exposed");
    private static final Direction[] FACES = Direction.values();
    private static final VoxelShape[] ROOT_SHAPES = Burial.branchShapes(2);

    public LoamySandBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(ROOTED, false).with(EXPOSED, false)
                .with(Properties.UP, false).with(Properties.DOWN, false)
                .with(Properties.NORTH, false).with(Properties.SOUTH, false)
                .with(Properties.EAST, false).with(Properties.WEST, false));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(ROOTED, EXPOSED, Properties.UP, Properties.DOWN, Properties.NORTH, Properties.EAST, Properties.SOUTH, Properties.WEST);
    }

    public static boolean exposed(BlockState state) {
        return state.isOf(BlockInit.LOAMY_SAND) && state.get(EXPOSED);
    }

    /** Peeling the soil preserves the live graph, but removes the planting bed. */
    public static boolean isSoil(BlockState state) {
        return state.isOf(BlockInit.LOAMY_SAND) && !state.get(EXPOSED);
    }

    private static int connections(BlockState state) {
        int mask = 0;
        for (var face : FACES) if (state.get(branch(face))) mask |= 1 << face.ordinal();
        return mask;
    }

    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView view, BlockPos pos, ShapeContext ctx) {
        return state.get(EXPOSED) ? ROOT_SHAPES[connections(state)] : VoxelShapes.fullCube();
    }

    @Override public ItemStack getPickStack(WorldView world, BlockPos pos, BlockState state) {
        return state.get(EXPOSED) ? Items.STICK.getDefaultStack() : super.getPickStack(world, pos, state);
    }

    public static BooleanProperty branch(Direction direction) {
        return switch (direction) {
            case NORTH -> Properties.NORTH;
            case SOUTH -> Properties.SOUTH;
            case WEST -> Properties.WEST;
            case EAST -> Properties.EAST;
            case UP -> Properties.UP;
            case DOWN -> Properties.DOWN;
        };
    }

    @Override
    public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighbor,
            WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        if (state.get(branch(direction))
                && !neighbor.isOf(BlockInit.POPLAR_ROOT) && !(neighbor.isOf(this) && neighbor.get(ROOTED))) {
            return state.with(branch(direction), false);
        }
        return state;
    }
}
