package net.thenotfish.alkimicraft.glass;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;

final class KilnCrown extends Block {
    private static final MapCodec<KilnCrown> CODEC = createCodec(KilnCrown::new);
    private static final VoxelShape SHAPE = VoxelShapes.union(
            createCuboidShape(0,0,0,16,3,16), createCuboidShape(1,3,1,15,5,15),
            createCuboidShape(2,5,2,14,7,14), createCuboidShape(4,7,4,12,13,12),
            createCuboidShape(3,13,3,13,16,13));

    KilnCrown(Settings settings) { super(settings); }
    @Override protected MapCodec<KilnCrown> getCodec() { return CODEC; }
    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return SHAPE;
    }
}
