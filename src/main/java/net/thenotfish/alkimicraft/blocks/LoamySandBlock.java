package net.thenotfish.alkimicraft.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.WorldAccess;
import net.thenotfish.alkimicraft.init.BlockInit;

/** Passive soil. Only the core creates branches; these flags record their actual paths. */
public final class LoamySandBlock extends PoplarSoilBlock {
    public static final BooleanProperty ROOTED = BooleanProperty.of("rooted");

    public LoamySandBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(ROOTED, false).with(Properties.UP, false).with(Properties.DOWN, false)
                .with(Properties.NORTH, false).with(Properties.SOUTH, false)
                .with(Properties.EAST, false).with(Properties.WEST, false));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(ROOTED, Properties.UP, Properties.DOWN, Properties.NORTH, Properties.EAST, Properties.SOUTH, Properties.WEST);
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
