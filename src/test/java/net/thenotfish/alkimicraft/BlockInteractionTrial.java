package net.thenotfish.alkimicraft;

import java.util.List;
import net.minecraft.block.AmethystClusterBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Items;
import net.minecraft.state.property.Properties;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.thenotfish.alkimicraft.blocks.PencilPlant;
import net.thenotfish.alkimicraft.init.BlockInit;

final class BlockInteractionTrial {
    static void stems(TestContext context) {
        var w = context.getWorld();
        var pos = context.getAbsolutePos(new BlockPos(3, 3, 3));
        var pencil = (PencilPlant) BlockInit.PENCIL_PLANT;
        for (var stem : List.of(pencil, BlockInit.JUJUBE_LOG)) {
            var state = stem.getDefaultState();
            var soil = stem == pencil ? BlockInit.LOAMY_SAND : BlockInit.SANDY_LOAM;
            w.setBlockState(pos.down(), soil.getDefaultState());
            context.assertTrue(state.canPlaceAt(w, pos), "Stem rejected its own soil");
            w.setBlockState(pos.down(), Blocks.DIRT.getDefaultState());
            context.assertTrue(state.canPlaceAt(w, pos) == (stem == BlockInit.JUJUBE_LOG), "Wrong dirt tolerance");
            w.setBlockState(pos.down(), Blocks.STONE.getDefaultState());
            for (var dir : Direction.Type.HORIZONTAL) {
                var side = pos.offset(dir);
                w.setBlockState(side.down(), Blocks.STONE.getDefaultState());
                w.setBlockState(side, state, Block.NOTIFY_LISTENERS);
                context.assertTrue(!state.canPlaceAt(w, pos), "Unsupported branch propped up another branch");
                w.setBlockState(side.down(), soil.getDefaultState());
                context.assertTrue(state.canPlaceAt(w, pos), "Rooted branch lost horizontal support");
                w.setBlockState(side, Blocks.AIR.getDefaultState());
            }
        }
        w.setBlockState(pos.down(), BlockInit.LOAMY_SAND.getDefaultState());
        w.setBlockState(pos.north(), pencil.getDefaultState(), Block.NOTIFY_LISTENERS);
        w.setBlockState(pos.up(), BlockInit.PENCIL_PLANT_TOP.getDefaultState(), Block.NOTIFY_LISTENERS);
        var connected = pencil.withConnectionProperties(w, pos);
        context.assertTrue(connected.get(Properties.DOWN) && connected.get(Properties.UP)
                && connected.get(Properties.NORTH) && !connected.get(Properties.SOUTH)
                && !connected.get(Properties.EAST) && !connected.get(Properties.WEST), "Stem connections changed");
        context.complete();
    }

    static void minerals(TestContext context) {
        var w = context.getWorld();
        var pos = context.getAbsolutePos(new BlockPos(3, 3, 3));
        var stone = BlockInit.POROUS_STONE.getDefaultState();
        w.setBlockState(pos, stone);
        for (var item : List.of(Items.SUGAR, Items.REDSTONE, Items.IRON_NUGGET, Items.GOLD_NUGGET, Items.STICK)) {
            var entity = new ItemEntity(w, pos.getX(), pos.getY(), pos.getZ(), item.getDefaultStack());
            context.assertTrue(stone.getCollisionShape(w, pos, ShapeContext.of(entity)).isEmpty() == (item != Items.STICK),
                    "Porous stone filtered the wrong item");
        }
        var ore = BlockInit.GOLD_ORE_DEPOSIT.getDefaultState();
        var random = Random.create(1066);
        w.setBlockState(pos, ore);
        for (var direction : Direction.values()) w.setBlockState(pos.offset(direction), Blocks.STONE.getDefaultState());
        w.setBlockState(pos.east(), Blocks.WATER.getDefaultState());
        for (int i = 0; i < 512; i++) ore.randomTick(w, pos, random);
        context.assertTrue(w.getBlockState(pos.east()).isOf(Blocks.WATER), "Gold bud formed away from lava");
        w.setBlockState(pos.add(-1, 1, -1), Blocks.LAVA.getDefaultState());
        for (int i = 0; i < 512; i++) ore.randomTick(w, pos, random);
        var cluster = w.getBlockState(pos.east());
        context.assertTrue(cluster.isOf(BlockInit.GOLD_CLUSTER) && cluster.get(AmethystClusterBlock.WATERLOGGED)
                && cluster.get(AmethystClusterBlock.FACING) == Direction.EAST, "Gold growth lost water or orientation");
        context.complete();
    }
}
