package net.thenotfish.alkimicraft.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.SaplingBlock;
import net.minecraft.block.SaplingGenerator;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;

public final class StarLaurelSapling extends SaplingBlock {
    public StarLaurelSapling(SaplingGenerator generator, Settings settings) { super(generator, settings); }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(PlantVitality.STRESS);
    }

    @Override public void generate(ServerWorld world, BlockPos pos, BlockState state, Random random) {
        if (PlantVitality.canGrow(world, pos, state)) super.generate(world, pos, state, random);
    }
}
