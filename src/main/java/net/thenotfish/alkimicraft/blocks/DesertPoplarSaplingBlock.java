package net.thenotfish.alkimicraft.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.SaplingBlock;
import net.minecraft.block.SaplingGenerator;
import net.minecraft.block.ShapeContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.thenotfish.alkimicraft.init.BlockInit;

public class DesertPoplarSaplingBlock extends SaplingBlock {
    public static final IntProperty STAGE;
    public static final IntProperty AGE;
    public static final Boolean is_fertilized = false;

    public DesertPoplarSaplingBlock(SaplingGenerator generator, Settings settings) {
        super(generator, settings);
        this.setDefaultState(this.stateManager.getDefaultState().with(AGE,0));
    }

    public void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (world.getLightLevel(pos.up()) >= 9 && random.nextInt(2) == 0) {
            int age = state.get(AGE);
            if (age < 7){
                world.setBlockState(pos, state.with(AGE, age+1), Block.NOTIFY_ALL);
            }else {
                this.generate(world, pos, state, random);
            }
        }
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return PlantOutlines.POPLAR[state.get(getAgeProperty())];
    }

    public IntProperty getAgeProperty() {
        return AGE;
    }

    @Override
    protected boolean canPlantOnTop(BlockState floor, BlockView world, BlockPos pos) {
        return floor.isOf(BlockInit.LOAMY_SAND);
    }

    @Override
    public boolean isFertilizable(net.minecraft.world.WorldView world, BlockPos pos, BlockState state) {
        return false;
    }

    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(STAGE, AGE);
    }

    static {
        STAGE = Properties.STAGE;
        AGE = Properties.AGE_7;
    }
}
