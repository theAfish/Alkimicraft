package net.thenotfish.alkimicraft.blocks;

import net.minecraft.block.*;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.thenotfish.alkimicraft.init.BlockInit;

public class StarLaurelSeedling extends ClimateCrop {
    public static final IntProperty AGE = Properties.AGE_7;

    public StarLaurelSeedling(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(AGE, 0));
    }

    @Override
    protected void growNaturally(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (!isMature(state)) {
            tryAdvance(state, world, pos, random, 11);
            return;
        }
        var next = random.nextInt(5) == 0 ? BlockInit.STAR_LAUREL_SAPLING : BlockInit.SNOW_LANTERN_PLANT;
        world.setBlockState(pos, next.getDefaultState());
    }

    @Override
    public boolean hasRandomTicks(BlockState blockState) {
        return true;
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return PlantOutlines.LAUREL[state.get(getAgeProperty())];
    }

    @Override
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

}
