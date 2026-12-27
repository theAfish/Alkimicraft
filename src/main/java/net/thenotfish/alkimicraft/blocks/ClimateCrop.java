package net.thenotfish.alkimicraft.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

/** Keep grid, age and damage on the same plant, including bone meal growth. */
abstract class ClimateCrop extends CropBlock {
    private final int minimumLight;

    ClimateCrop(Settings settings) { this(settings, 9); }

    ClimateCrop(Settings settings, int minimumLight) {
        super(settings);
        this.minimumLight = minimumLight;
    }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(PlantVitality.STRESS);
    }

    @Override public final void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (world.getBaseLightLevel(pos, 0) < minimumLight || !PlantVitality.canGrow(world, pos, state)) return;
        growNaturally(state, world, pos, random);
    }

    protected abstract void growNaturally(BlockState state, ServerWorld world, BlockPos pos, Random random);

    /** Return whether the growth roll succeeded. Some species also change the soil on that roll. */
    final boolean tryAdvance(BlockState state, ServerWorld world, BlockPos pos, Random random, int bound) {
        if (isMature(state) || random.nextInt(bound) != 0) return false;
        advance(state, world, pos);
        return true;
    }

    final void advance(BlockState state, ServerWorld world, BlockPos pos) {
        world.setBlockState(pos, state.with(getAgeProperty(), getAge(state) + 1), Block.NOTIFY_LISTENERS);
    }

    @Override public final void applyGrowth(World world, BlockPos pos, BlockState state) {
        if (world instanceof ServerWorld server && !PlantVitality.canGrow(server, pos, state)) return;
        int age = Math.min(getMaxAge(), getAge(state) + getGrowthAmount(world));
        world.setBlockState(pos, state.with(getAgeProperty(), age), Block.NOTIFY_LISTENERS);
    }
}
