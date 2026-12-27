package net.thenotfish.alkimicraft.blocks;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldView;

/** One recoverable handful. Never a second source of gravel or sticks. */
public final class LooseAsh extends SettlingAsh {
    private static final MapCodec<LooseAsh> CODEC = createCodec(LooseAsh::new);
    private static final VoxelShape PILE = createCuboidShape(0, 0, 0, 16, 2, 16);
    public LooseAsh(Settings settings) { super(settings); }
    @Override protected MapCodec<LooseAsh> getCodec() { return CODEC; }
    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return PILE;
    }
    @Override protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        return !world.getBlockState(pos.down()).isOf(this);
    }
}
