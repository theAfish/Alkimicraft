package net.thenotfish.alkimicraft.blocks;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.thenotfish.alkimicraft.init.BlockInit;

public class SparseGrassBlock extends GeneralSpreadableBlock{

    public SparseGrassBlock(Settings settings) {
        super(settings, BlockInit.BARREN_LOAM.getDefaultState());
    }

    @Override protected void appendProperties(net.minecraft.state.StateManager.Builder<net.minecraft.block.Block, BlockState> builder) {
        builder.add(PlantVitality.STRESS);
    }

    @Override
    public void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (!canSurvive(state, world, pos)) {
            world.setBlockState(pos, blockCanSpread);
        } else {
            if (PlantVitality.canGrow(world, pos, state) && world.getLightLevel(pos.up()) >= 9) {
                BlockState blockState = this.getDefaultState();

                for(int i = 0; i < 4; ++i) {
                    BlockPos blockPos = pos.add(random.nextInt(3) - 1, random.nextInt(5) - 3, random.nextInt(3) - 1);
                    if (world.getBlockState(blockPos).isOf(blockCanSpread.getBlock()) && canSpread(blockState, world, blockPos)) {
                        world.setBlockState(blockPos, blockState);
                    } else if (world.getBlockState(blockPos).isOf(Blocks.DIRT) && canSpread(blockState, world, blockPos)) {
                        world.setBlockState(blockPos, Blocks.GRASS_BLOCK.getDefaultState().with(Properties.SNOWY, world.getBlockState(blockPos.up()).isOf(Blocks.SNOW)));
                    }
                }
            }

        }
    }
}
