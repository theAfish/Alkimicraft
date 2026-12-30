package net.thenotfish.alkimicraft.blocks;

import com.mojang.serialization.MapCodec;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;
import net.thenotfish.alkimicraft.world.LoadedChunks;

/** An open flume carries a paid dose. It has no drainable FluidState. */
public final class IrrigationChannel extends Block {
    public enum End implements StringIdentifiable {
        NONE, FLAT, DROP;
        @Override public String asString() { return name().toLowerCase(java.util.Locale.ROOT); }
    }
    public static final BooleanProperty WET = BooleanProperty.of("wet");
    static final Map<Direction, EnumProperty<End>> ENDS = Map.of(
            Direction.NORTH, EnumProperty.of("north", End.class),
            Direction.EAST, EnumProperty.of("east", End.class),
            Direction.SOUTH, EnumProperty.of("south", End.class),
            Direction.WEST, EnumProperty.of("west", End.class));
    private static final int DRY_AFTER = 120 * 20;
    private static final VoxelShape[] SHAPES = new VoxelShape[16];
    static {
        for (int mask = 0; mask < SHAPES.length; mask++) {
            int x = (mask & 1) == 0 ? 2 : 0, z = (mask & 2) == 0 ? 2 : 0;
            int east = (mask & 4) == 0 ? 14 : 16, south = (mask & 8) == 0 ? 14 : 16;
            var body = createCuboidShape(x, 0, z, east, 7, south);
            var alongX = createCuboidShape(x == 0 ? 0 : 4, 2, 4, east == 16 ? 16 : 12, 7, 12);
            var alongZ = createCuboidShape(4, 2, z == 0 ? 0 : 4, 12, 7, south == 16 ? 16 : 12);
            SHAPES[mask] = VoxelShapes.combineAndSimplify(body, VoxelShapes.union(alongX, alongZ),
                    net.minecraft.util.function.BooleanBiFunction.ONLY_FIRST);
        }
    }

    final int cost;

    public IrrigationChannel(Settings settings, int cost) {
        super(settings);
        this.cost = cost;
        var initial = getDefaultState().with(WET, false);
        for (var side : ENDS.values()) initial = initial.with(side, End.NONE);
        setDefaultState(initial);
    }

    @Override protected MapCodec<IrrigationChannel> getCodec() {
        return createCodec(settings -> new IrrigationChannel(settings, cost));
    }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(WET);
        for (var dir : Direction.Type.HORIZONTAL) builder.add(ENDS.get(dir));
    }

    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return SHAPES[(connected(state, Direction.WEST) ? 1 : 0) | (connected(state, Direction.NORTH) ? 2 : 0)
                | (connected(state, Direction.EAST) ? 4 : 0) | (connected(state, Direction.SOUTH) ? 8 : 0)];
    }

    private static boolean connected(BlockState state, Direction side) {
        return state.get(ENDS.get(side)) != End.NONE;
    }

    public static boolean isWet(BlockState state) {
        return state.getBlock() instanceof IrrigationChannel && state.get(WET);
    }

    private static BlockState connections(WorldAccess world, BlockPos pos, BlockState state) {
        for (var dir : Direction.Type.HORIZONTAL) {
            var other = pos.offset(dir);
            if (!LoadedChunks.contains(world, other)) continue;
            var neighbor = world.getBlockState(other);
            End shape = End.NONE;
            if (neighbor.getBlock() instanceof IrrigationChannel || neighbor.getBlock() instanceof WaterCistern)
                shape = End.FLAT;
            else if (neighbor.isAir() && world.getBlockState(other.down()).getBlock() instanceof IrrigationChannel)
                shape = End.DROP;
            else if (world.isAir(pos.up()) && world.getBlockState(other.up()).getBlock() instanceof IrrigationChannel)
                shape = End.FLAT; // lip receiving the falling water, never an uphill outlet
            state = state.with(ENDS.get(dir), shape);
        }
        return state;
    }

    @Override public BlockState getPlacementState(ItemPlacementContext ctx) {
        if (!ctx.getWorld().getFluidState(ctx.getBlockPos()).isEmpty()) return null;
        return connections(ctx.getWorld(), ctx.getBlockPos(), getDefaultState());
    }

    @Override protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        return world.getBlockState(pos.down()).isSideSolidFullSquare(world, pos.down(), Direction.UP);
    }

    @Override protected BlockState getStateForNeighborUpdate(BlockState state, Direction side, BlockState neighbor,
            WorldAccess world, BlockPos pos, BlockPos other) {
        if (side == Direction.DOWN && !state.canPlaceAt(world, pos)) return Blocks.AIR.getDefaultState();
        return connections(world, pos, state);
    }

    // The normal neighbor update only reaches the six faces, not the far end of a drop.
    private static void refresh(World world, BlockPos pos) {
        if (!LoadedChunks.contains(world, pos)) return;
        var state = world.getBlockState(pos);
        if (state.getBlock() instanceof IrrigationChannel) {
            var updated = connections(world, pos, state);
            if (updated != state) world.setBlockState(pos, updated, NOTIFY_LISTENERS);
        }
    }

    private static void updateSteps(World world, BlockPos pos) {
        for (var side : Direction.Type.HORIZONTAL) {
            var other = pos.offset(side);
            refresh(world, other.down());
            refresh(world, other.up());
        }
    }

    @Override protected void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState old, boolean notify) {
        if (!world.isClient && !old.isOf(this)) {
            refresh(world, pos);
            updateSteps(world, pos);
            if (isWet(state)) world.scheduleBlockTick(pos, this, DRY_AFTER);
        }
    }

    @Override protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState next, boolean moved) {
        super.onStateReplaced(state, world, pos, next, moved);
        if (!world.isClient && !next.isOf(this)) updateSteps(world, pos);
    }

    @Override protected BlockState rotate(BlockState state, BlockRotation rotation) {
        var result = state;
        for (var dir : Direction.Type.HORIZONTAL)
            result = result.with(ENDS.get(rotation.rotate(dir)), state.get(ENDS.get(dir)));
        return result;
    }

    @Override protected BlockState mirror(BlockState state, BlockMirror mirror) {
        var result = state;
        for (var dir : Direction.Type.HORIZONTAL)
            result = result.with(ENDS.get(mirror.apply(dir)), state.get(ENDS.get(dir)));
        return result;
    }

    boolean fill(ServerWorld world, BlockPos pos, BlockState state) {
        if (!world.setBlockState(pos, state.with(WET, true), NOTIFY_LISTENERS)) return false;
        world.scheduleBlockTick(pos, this, DRY_AFTER);
        PlantWater.irrigateFarmland(world, pos);
        return true;
    }

    @Override public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (state.get(WET)) world.setBlockState(pos, state.with(WET, false), NOTIFY_LISTENERS);
    }
}
