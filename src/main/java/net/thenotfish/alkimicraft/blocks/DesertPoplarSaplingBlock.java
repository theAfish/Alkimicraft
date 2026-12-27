package net.thenotfish.alkimicraft.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.SaplingBlock;
import net.minecraft.block.SaplingGenerator;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldView;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.weather.DryClimate;

public class DesertPoplarSaplingBlock extends SaplingBlock {
    public static final IntProperty STAGE;
    public static final IntProperty AGE;
    public static final Boolean is_fertilized = false;

    public DesertPoplarSaplingBlock(SaplingGenerator generator, Settings settings) {
        super(generator, settings);
        this.setDefaultState(this.stateManager.getDefaultState().with(AGE,0));
    }

    // Loamy sand holds moisture. Restored ground and persistent cover approximate
    // root-zone retention, independently of the instantaneous relative humidity.
    public static boolean suitable(BlockState soil, DryClimate.Report air) {
        return soil.isOf(BlockInit.LOAMY_SAND) && air.ground() >= .18f && air.cover() >= .18f
                && air.humidity() >= .04f && air.temperature() <= 43;
    }

    @Override public void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (!PlantVitality.canGrow(world, pos, state)) return;
        if (world.getRegistryKey() == AlkimiCraft.WORLD_KEY
                && !suitable(world.getBlockState(pos.down()), DryClimate.get(world).report(world, pos))) return;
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

    @Override public ItemStack getPickStack(WorldView world, BlockPos pos, BlockState state) {
        return (state.get(AGE) == 0 ? ItemInit.DESERT_POPLAR_SEEDS : ItemInit.DESERT_POPLAR_SAPLING).getDefaultStack();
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
        builder.add(STAGE, AGE, PlantVitality.STRESS);
    }

    static {
        STAGE = Properties.STAGE;
        AGE = Properties.AGE_7;
    }
}
