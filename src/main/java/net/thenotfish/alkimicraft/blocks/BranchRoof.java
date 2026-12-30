package net.thenotfish.alkimicraft.blocks;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;

/** FACING points uphill. Leave the underside hollow for a usable attic. */
public final class BranchRoof extends HorizontalFacingBlock {
    private static final MapCodec<BranchRoof> CODEC = createCodec(BranchRoof::new);
    private static final VoxelShape[] SHAPES = new VoxelShape[4];
    static {
        for (var dir : Direction.Type.HORIZONTAL) {
            var shape = VoxelShapes.empty();
            for (int i = 0; i < 8; ++i) {
                int y = 2 * i, low = Math.max(0, y - 2);
                int d = dir.getDirection() == Direction.AxisDirection.POSITIVE ? y : 14 - y;
                shape = VoxelShapes.union(shape, dir.getAxis() == Direction.Axis.Z
                        ? createCuboidShape(0, low, d, 16, y + 2, d + 2)
                        : createCuboidShape(d, low, 0, d + 2, y + 2, 16));
            }
            SHAPES[dir.getHorizontal()] = shape;
        }
    }
    public BranchRoof() { this(BranchSpan.wood()); }
    private BranchRoof(Settings settings) { super(settings); }
    @Override protected MapCodec<BranchRoof> getCodec() { return CODEC; }
    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) { builder.add(FACING); }
    @Override public BlockState getPlacementState(ItemPlacementContext ctx) {
        return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing());
    }
    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return SHAPES[state.get(FACING).getHorizontal()];
    }
}
