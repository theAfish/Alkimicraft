package net.thenotfish.alkimicraft.glass;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;

/** The brickwork steps down from the flue. Removing the cap restores the full courses. */
final class KilnBricks extends Block {
    private enum Profile implements StringIdentifiable {
        FULL(null), NORTH(Direction.NORTH), SOUTH(Direction.SOUTH), WEST(Direction.WEST), EAST(Direction.EAST);
        final Direction front;
        final VoxelShape shape;
        Profile(Direction front) {
            this.front = front;
            shape = front == null ? VoxelShapes.fullCube() : shoulder(front);
        }
        @Override public String asString() { return front == null ? "full" : front.asString(); }
    }

    private static final EnumProperty<Profile> SHAPE = EnumProperty.of("shape", Profile.class);
    private static final MapCodec<KilnBricks> CODEC = createCodec(KilnBricks::new);
    KilnBricks(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(SHAPE, Profile.FULL));
    }
    @Override protected MapCodec<KilnBricks> getCodec() { return CODEC; }
    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) { builder.add(SHAPE); }
    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return state.get(SHAPE).shape;
    }

    private static VoxelShape shoulder(Direction dir) {
        VoxelShape result = VoxelShapes.empty();
        for (int i = 0; i < 4; ++i) {
            int x = dir == Direction.NORTH || dir == Direction.SOUTH ? i : 0;
            int z = dir == Direction.WEST || dir == Direction.EAST ? i : 0;
            result = VoxelShapes.union(result, createCuboidShape(
                    dir == Direction.WEST ? 4*i : x, 2*i, dir == Direction.NORTH ? 4*i : z,
                    dir == Direction.EAST ? 16-4*i : 16-x, 2*i+2, dir == Direction.SOUTH ? 16-4*i : 16-z));
        }
        return result;
    }

    private BlockState shaped(BlockView world, BlockPos pos) {
        for (var d : Direction.Type.HORIZONTAL)
            if (world.getBlockState(pos.offset(d)).isOf(Glassworks.KILN_CROWN))
                return getDefaultState().with(SHAPE, Profile.valueOf(d.getOpposite().name()));
        return getDefaultState();
    }

    @Override public BlockState getPlacementState(ItemPlacementContext ctx) {
        return shaped(ctx.getWorld(), ctx.getBlockPos());
    }
    @Override protected BlockState getStateForNeighborUpdate(BlockState state, Direction dir, BlockState other,
            WorldAccess world, BlockPos pos, BlockPos neighbor) {
        return dir.getAxis().isHorizontal() ? shaped(world, pos) : state;
    }
    @Override protected BlockState rotate(BlockState state, BlockRotation rotation) {
        var dir = state.get(SHAPE).front;
        return dir == null ? state : state.with(SHAPE, Profile.valueOf(rotation.rotate(dir).name()));
    }
    @Override protected BlockState mirror(BlockState state, BlockMirror mirror) {
        var dir = state.get(SHAPE).front;
        return dir == null ? state : rotate(state, mirror.getRotation(dir));
    }
}
