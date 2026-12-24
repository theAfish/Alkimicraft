package net.thenotfish.alkimicraft.blocks;

import net.minecraft.block.*;
import net.minecraft.item.ItemConvertible;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;

public class CopperElsholtzia extends CropBlock {

    public CopperElsholtzia(Settings builder) {
        super(builder);
    }

    @Override
    public int getMaxAge() {
        return 7;
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return PlantOutlines.COPPER[state.get(getAgeProperty())];
    }

    @Override
    protected boolean canPlantOnTop(BlockState floor, BlockView world, BlockPos pos) {
        return floor.isOf(Blocks.GRAVEL) || floor.isOf(BlockInit.BARREN_LOAM) || floor.isOf(BlockInit.SPARSE_GRASS_BLOCK) || floor.isIn(BlockTags.DIRT);
    }

    @Override
    public void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (world.getBaseLightLevel(pos, 0) >= 3) {
            int i = this.getAge(state);
            if (i < this.getMaxAge()){
                world.setBlockState(pos, this.withAge(i + 1), Block.NOTIFY_LISTENERS);
            }
        }

    }

    public ItemConvertible getSeedsItem() {
        return ItemInit.COPPER_ELSHOLTZIA_SEEDS;
    }
}
