package net.thenotfish.alkimicraft.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.thenotfish.alkimicraft.init.BlockInit;

/** Rock lichen stops at the first unknown column. Roots ignore unknown columns. */
public final class PlantWaterTrial {
    public static void verify(TestContext context) {
        var world = context.getWorld();
        var start = new ChunkPos(context.getAbsolutePos(BlockPos.ORIGIN));
        int cx = start.x;
        while (cx < start.x + 128 && world.isChunkLoaded(cx + 1, start.z)) cx++;
        context.assertTrue(world.isChunkLoaded(cx, start.z) && !world.isChunkLoaded(cx + 1, start.z),
                "No loaded edge near test structure");
        var pos = new BlockPos(cx * 16 + 15, world.getTopY() - 32, start.getStartZ() + 8);
        var first = pos.add(-2, -2, -2);
        var later = first.south();
        var originalFirst = world.getBlockState(first);
        var originalLater = world.getBlockState(later);
        try {
            world.setBlockState(first, Blocks.WATER.getDefaultState(), Block.NOTIFY_LISTENERS);
            context.assertTrue(PlantWater.nearRoots(world, pos) == PlantWater.FRESH
                    && PlantWater.nearRock(world, pos) == PlantWater.EDGE, "Water at unknown edge");
            world.setBlockState(later, BlockInit.TOXIC_SEWAGE.getDefaultState(), Block.NOTIFY_LISTENERS);
            context.assertTrue(PlantWater.nearRoots(world, pos) == PlantWater.POLLUTED
                    && PlantWater.nearRock(world, pos) == PlantWater.EDGE, "Pollution beyond first missing column");
            world.setBlockState(first, BlockInit.TOXIC_SEWAGE.getDefaultState(), Block.NOTIFY_LISTENERS);
            context.assertTrue(PlantWater.nearRock(world, pos) == PlantWater.POLLUTED,
                    "Pollution before first missing column");
            context.assertTrue(!world.isChunkLoaded(cx + 1, start.z), "Water scan loaded a chunk");
        } finally {
            world.setBlockState(first, originalFirst, Block.NOTIFY_LISTENERS);
            world.setBlockState(later, originalLater, Block.NOTIFY_LISTENERS);
        }
        context.complete();
    }
}
