package net.thenotfish.alkimicraft.blocks;

import net.minecraft.block.AmethystClusterBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.fluid.Fluids;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.WorldView;

public class BuddingOreBlock extends Block {
    public static final int GROW_CHANCE = 5;
    private static final Direction[] DIRECTIONS = Direction.values();
    private final Block smallBud, mediumBud, largeBud, cluster;

    public BuddingOreBlock(Settings settings, Block smallBud, Block mediumBud, Block largeBud, Block cluster) {
        super(settings);
        this.smallBud = smallBud;
        this.mediumBud = mediumBud;
        this.largeBud = largeBud;
        this.cluster = cluster;
    }

    @Override
    public void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (random.nextInt(GROW_CHANCE) != 0) return;
        var direction = DIRECTIONS[random.nextInt(DIRECTIONS.length)];
        var target = pos.offset(direction);
        var current = world.getBlockState(target);
        // Only the first bud needs lava. Later stages keep the original facing.
        Block next;
        if (canGrowIn(current) && isLavaNearby(world, pos)) {
            next = smallBud;
        } else if (current.isOf(smallBud) && current.get(AmethystClusterBlock.FACING) == direction) {
            next = mediumBud;
        } else if (current.isOf(mediumBud) && current.get(AmethystClusterBlock.FACING) == direction) {
            next = largeBud;
        } else if (current.isOf(largeBud) && current.get(AmethystClusterBlock.FACING) == direction) {
            next = cluster;
        } else {
            return;
        }
        world.setBlockState(target, next.getDefaultState()
                .with(AmethystClusterBlock.FACING, direction)
                .with(AmethystClusterBlock.WATERLOGGED, current.getFluidState().getFluid() == Fluids.WATER));
    }

    private static boolean isLavaNearby(WorldView world, BlockPos pos) {
        for (var nearby : BlockPos.iterate(pos.add(-1, 0, -1), pos.add(1, 1, 1))) {
            if (world.getFluidState(nearby).isIn(FluidTags.LAVA)) return true;
        }
        return false;
    }

    public static boolean canGrowIn(BlockState state) {
        return state.isAir() || state.isOf(Blocks.WATER) && state.getFluidState().getLevel() == 8;
    }
}
