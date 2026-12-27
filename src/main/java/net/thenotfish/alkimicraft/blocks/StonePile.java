package net.thenotfish.alkimicraft.blocks;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.*;

/** Each course consumes one pebble item and returns it when dismantled. */
public final class StonePile extends Block {
    public static final IntProperty COURSES = IntProperty.of("courses", 1, 3);
    private static final MapCodec<StonePile> CODEC = createCodec(StonePile::new);
    private static final VoxelShape[] SHAPES = {
            createCuboidShape(1, 0, 1, 15, 5, 15), createCuboidShape(1, 0, 1, 15, 10, 15),
            createCuboidShape(1, 0, 1, 15, 15, 15)};
    public StonePile(Settings settings) { super(settings); }
    @Override protected MapCodec<StonePile> getCodec() { return CODEC; }
    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(COURSES);
    }
    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return SHAPES[state.get(COURSES) - 1];
    }
    @Override protected boolean canReplace(BlockState state, ItemPlacementContext context) {
        return context.getStack().isOf(asItem()) && state.get(COURSES) < 3 && context.getSide() == Direction.UP;
    }
    @Override public BlockState getPlacementState(ItemPlacementContext context) {
        var old = context.getWorld().getBlockState(context.getBlockPos());
        if (old.isOf(this)) return old.get(COURSES) < 3 ? old.cycle(COURSES) : null;
        return old.getFluidState().isEmpty() ? getDefaultState() : null;
    }
    @Override protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        var base = pos.down();
        return world.getBlockState(base).isSideSolidFullSquare(world, base, Direction.UP);
    }
    @Override protected BlockState getStateForNeighborUpdate(BlockState state, Direction side, BlockState neighbor,
                                                            WorldAccess world, BlockPos pos, BlockPos other) {
        return side == Direction.DOWN && !state.canPlaceAt(world, pos) ? Blocks.AIR.getDefaultState() : state;
    }
    public static float shelter(BlockState state, int distance) {
        return (.25f + .19f * state.get(COURSES)) * Math.max(0, 1f - .18f * (distance - 1));
    }
}
