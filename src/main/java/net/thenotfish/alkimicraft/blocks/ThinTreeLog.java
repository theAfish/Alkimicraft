package net.thenotfish.alkimicraft.blocks;

import java.util.function.Predicate;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ConnectingBlock;
import net.minecraft.entity.ai.pathing.NavigationType;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;
import net.thenotfish.alkimicraft.init.BlockInit;

public abstract class ThinTreeLog extends ConnectingBlock {
    protected final Block soilBlock;

    public ThinTreeLog(Settings settings, Block soilBlock) {
        super(0.3125F, settings);
        this.soilBlock = soilBlock;
        setDefaultState(getDefaultState().with(NORTH, false).with(EAST, false).with(SOUTH, false)
                .with(WEST, false).with(UP, false).with(DOWN, false));
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        return this.withConnectionProperties(ctx.getWorld(), ctx.getBlockPos());
    }

    public BlockState withConnectionProperties(BlockView world, BlockPos pos) {
        return connections(this, world, pos);
    }

    // Placed stems connect horizontally to wood only. A later neighbor
    // update can also connect to the growing tip on that face.
    static BlockState connections(Block stem, BlockView world, BlockPos pos) {
        var below = world.getBlockState(pos.down());
        var above = world.getBlockState(pos.up());
        return stem.getDefaultState()
                .with(DOWN, connects(stem, Direction.DOWN, below))
                .with(UP, connects(stem, Direction.UP, above))
                .with(NORTH, world.getBlockState(pos.north()).isOf(stem))
                .with(EAST, world.getBlockState(pos.east()).isOf(stem))
                .with(SOUTH, world.getBlockState(pos.south()).isOf(stem))
                .with(WEST, world.getBlockState(pos.west()).isOf(stem));
    }

    static boolean connects(Block stem, Direction side, BlockState neighbor) {
        return neighbor.isOf(stem) || neighbor.isOf(BlockInit.PENCIL_PLANT_TOP)
                || side == Direction.DOWN && neighbor.isOf(BlockInit.LOAMY_SAND);
    }

    @Override
    public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighbor,
                                                WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        if (!state.canPlaceAt(world, pos)) {
            world.scheduleBlockTick(pos, this, 1);
            return super.getStateForNeighborUpdate(state, direction, neighbor, world, pos, neighborPos);
        }
        return state.with(FACING_PROPERTIES.get(direction), connects(this, direction, neighbor));
    }

    @Override
    public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (!state.canPlaceAt(world, pos)) {
            world.breakBlock(pos, true);
        }
    }

    @Override
    public boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        return hasSupport(this, world, pos, this::canGrowOn);
    }

    // A horizontal branch carries a stem only when supported from below.
    static boolean hasSupport(Block stem, WorldView world, BlockPos pos, Predicate<BlockState> soil) {
        var below = world.getBlockState(pos.down());
        for (var direction : Direction.Type.HORIZONTAL) {
            var neighbor = pos.offset(direction);
            if (!world.getBlockState(neighbor).isOf(stem)) continue;
            var base = world.getBlockState(neighbor.down());
            if (base.isOf(stem) || soil.test(base)) return true;
        }
        return below.isOf(stem) || soil.test(below);
    }

    public Boolean canGrowOn(BlockState state) {
        return state.isOf(soilBlock);
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN);
    }

    public boolean canPathfindThrough(BlockState state, BlockView world, BlockPos pos, NavigationType type) {
        return false;
    }
}
