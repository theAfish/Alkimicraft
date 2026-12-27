package net.thenotfish.alkimicraft.wonders;

import net.minecraft.block.*;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.state.StateManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import static net.thenotfish.alkimicraft.wonders.AshWonders.*;

final class OrganPipe extends Block {
    OrganPipe() {
        super(Settings.create().nonOpaque().strength(.45f).sounds(BlockSoundGroup.BAMBOO));
    }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(THICKNESS, TIP);
    }

    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView w, BlockPos p, ShapeContext ctx) {
        int edge = switch (state.get(THICKNESS)) { case 1 -> 5; case 2 -> 3; default -> 2; };
        if (state.get(TIP)) edge -= 2;
        return createCuboidShape(edge, 0, edge, 16 - edge, 16, 16 - edge);
    }

    @Override protected BlockState getStateForNeighborUpdate(BlockState state, Direction side, BlockState neighbor,
            WorldAccess world, BlockPos pos, BlockPos other) {
        if (side == Direction.DOWN && !neighbor.isOf(this) && !neighbor.isSideSolidFullSquare(world, other, Direction.UP))
            return Blocks.AIR.getDefaultState();
        if (side == Direction.UP && neighbor.isAir()) return state.with(TIP, true);
        return state;
    }

    @Override public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (state.get(TIP)) PipeVoice.breathe(state, world, pos, random);
    }
}
