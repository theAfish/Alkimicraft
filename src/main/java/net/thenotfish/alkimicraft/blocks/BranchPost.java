package net.thenotfish.alkimicraft.blocks;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;

/** Short projecting tenons close the gap between the shaft and each adjoining span. */
public final class BranchPost extends Block {
    private static final MapCodec<BranchPost> CODEC = createCodec(BranchPost::new);
    private static final VoxelShape SHAFT = createCuboidShape(6, 0, 6, 10, 16, 10);
    private static final VoxelShape[] ARMS = {
            createCuboidShape(6, 12, 10, 10, 16, 16), createCuboidShape(0, 12, 6, 6, 16, 10),
            createCuboidShape(6, 12, 0, 10, 16, 6), createCuboidShape(10, 12, 6, 16, 16, 10)
    };
    public BranchPost() { this(BranchSpan.wood()); }
    private BranchPost(Settings settings) {
        super(settings);
        var state = getDefaultState();
        for (var side : Direction.Type.HORIZONTAL) state = state.with(arm(side), false);
        setDefaultState(state);
    }
    @Override protected MapCodec<BranchPost> getCodec() { return CODEC; }
    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(Properties.NORTH, Properties.SOUTH, Properties.EAST, Properties.WEST);
    }
    private static BooleanProperty arm(Direction side) {
        return ConnectingBlock.FACING_PROPERTIES.get(side);
    }
    private static BlockState connect(BlockState state, Direction side, BlockState neighbor) {
        return state.with(arm(side), neighbor.getBlock() instanceof BranchSpan
                && neighbor.get(Properties.HORIZONTAL_AXIS) == side.getAxis());
    }
    @Override public BlockState getPlacementState(ItemPlacementContext ctx) {
        var state = getDefaultState();
        for (var side : Direction.Type.HORIZONTAL)
            state = connect(state, side, ctx.getWorld().getBlockState(ctx.getBlockPos().offset(side)));
        return state;
    }
    @Override protected BlockState getStateForNeighborUpdate(BlockState state, Direction side, BlockState neighbor,
            WorldAccess world, BlockPos pos, BlockPos other) {
        return side.getAxis().isHorizontal() ? connect(state, side, neighbor) : state;
    }
    @Override protected BlockState rotate(BlockState state, BlockRotation rotation) {
        var result = state;
        for (var side : Direction.Type.HORIZONTAL)
            result = result.with(arm(rotation.rotate(side)), state.get(arm(side)));
        return result;
    }
    @Override protected BlockState mirror(BlockState state, BlockMirror mirror) {
        var result = state;
        for (var side : Direction.Type.HORIZONTAL)
            result = result.with(arm(mirror.apply(side)), state.get(arm(side)));
        return result;
    }
    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        var shape = SHAFT;
        for (var side : Direction.Type.HORIZONTAL)
            if (state.get(arm(side))) shape = VoxelShapes.union(shape, ARMS[side.getHorizontal()]);
        return shape;
    }
}
