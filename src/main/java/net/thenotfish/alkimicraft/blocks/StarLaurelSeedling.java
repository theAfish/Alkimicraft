package net.thenotfish.alkimicraft.blocks;

import net.minecraft.block.*;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.thenotfish.alkimicraft.init.BlockInit;

public class StarLaurelSeedling extends CropBlock {
    public static final IntProperty AGE;

    public StarLaurelSeedling(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState().with(AGE,0));
    }

    public void randomTick(BlockState blockState, ServerWorld serverWorld, BlockPos blockPos, Random random) {
        if (serverWorld.getBaseLightLevel(blockPos, 0) >= 9) {
            int i = this.getAge(blockState);
            if (i < this.getMaxAge()) {
                if (random.nextInt(11) == 0) {
                    serverWorld.setBlockState(blockPos, this.withAge(i + 1), 2);
                }
            } else {
                if (random.nextInt(5) == 0){
                    serverWorld.setBlockState(blockPos, BlockInit.STAR_LAUREL_SAPLING.getDefaultState());
                }else {
                    serverWorld.setBlockState(blockPos, BlockInit.SNOW_LANTERN_PLANT.getDefaultState());
                }
            }
        }
    }

    @Override
    public boolean hasRandomTicks(BlockState blockState) {
        return true;
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return PlantOutlines.LAUREL[state.get(getAgeProperty())];
    }

    public IntProperty getAgeProperty() {
        return AGE;
    }

    @Override
    protected boolean canPlantOnTop(BlockState floor, BlockView world, BlockPos pos) {
        return floor.isIn(BlockTags.DIRT);
    }

    @Override
    public boolean isFertilizable(net.minecraft.world.WorldView world, BlockPos pos, BlockState state) {
        return !this.isMature(state);
    }

    @Override
    public void grow(ServerWorld serverWorld, Random random, BlockPos blockPos, BlockState blockState) {
        this.applyGrowth(serverWorld, blockPos, blockState);
    }

    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    static {
        AGE = Properties.AGE_7;
    }
}
