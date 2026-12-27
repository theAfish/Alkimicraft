package net.thenotfish.alkimicraft.weather;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.state.property.Properties;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.thenotfish.alkimicraft.blocks.BrushBarrier;
import net.thenotfish.alkimicraft.blocks.PlantVitality;
import net.thenotfish.alkimicraft.init.BlockInit;

/** Check random-tick decisions and their random stream outside The Dry. */
final class CropGrowthTrial {
    static void verify(TestContext context) {
        var world = context.getWorld();
        var pos = context.getAbsolutePos(new BlockPos(3, 3, 3));
        world.setBlockState(pos.down(2), Blocks.STONE.getDefaultState());
        world.setBlockState(pos.up(2), Blocks.SEA_LANTERN.getDefaultState());
        // Crying obsidian two blocks above a shaded bed gives light level eight.
        var dim = pos.add(2, 0, 2);
        world.setBlockState(dim.down(2), Blocks.STONE.getDefaultState());
        world.setBlockState(dim.down(), Blocks.GRAVEL.getDefaultState());
        for (var direction : Direction.Type.HORIZONTAL) {
            var wall = dim.offset(direction);
            world.setBlockState(wall, Blocks.STONE.getDefaultState());
            world.setBlockState(wall.up(), Blocks.STONE.getDefaultState());
        }
        world.setBlockState(dim.up(2), Blocks.CRYING_OBSIDIAN.getDefaultState());
        context.runAtTick(5, () -> {
            context.assertTrue(world.getBaseLightLevel(pos, 0) >= 9, "Crop test lacks light");
            var framed = BlockInit.ARTEMISIA_ARENARIA.getDefaultState()
                    .with(BrushBarrier.GRID, true).with(PlantVitality.STRESS, 2);
            var beans = BlockInit.FERTILE_BEANS.getDefaultState();
            var iron = BlockInit.IRON_ROOT_GRASS.getDefaultState();
            var laurel = BlockInit.STAR_LAUREL_SEEDLING.getDefaultState();
            var copper = BlockInit.COPPER_ELSHOLTZIA.getDefaultState();
            var random = Random.create(1066);
            var reference = Random.create(1066);
            context.assertTrue(world.getBaseLightLevel(dim, 0) == 8, "Wrong light in shaded bed");
            trial(context, dim, random, copper, 2, Blocks.GRAVEL, 3, Blocks.GRAVEL);
            trial(context, dim, random, framed, 2, Blocks.SAND, 2, Blocks.SAND);
            context.assertTrue(random.nextLong() == reference.nextLong(), "Low light consumed a growth roll");
            for (int i = 0; i < 24; i++) {
                trial(context, pos, random, framed, 2, Blocks.SAND, reference.nextInt(3) == 0 ? 3 : 2, Blocks.SAND);
                boolean restore = reference.nextInt(4) == 0;
                trial(context, pos, random, framed, 6, Blocks.SAND, restore ? 7 : 6,
                        restore ? BlockInit.LOAMY_SAND : Blocks.SAND);
                reference.nextInt(4); // The final roll is made even on existing loamy sand.
                trial(context, pos, random, framed, 6, BlockInit.LOAMY_SAND, 7, BlockInit.LOAMY_SAND);
                trial(context, pos, random, beans, 6, BlockInit.SANDY_LOAM, 7,
                        reference.nextInt(4) == 0 ? BlockInit.BARREN_LOAM : BlockInit.SANDY_LOAM);
                trial(context, pos, random, beans, 6, BlockInit.BARREN_LOAM, 7, BlockInit.BARREN_LOAM);
                boolean deposit = reference.nextInt(5) == 0;
                trial(context, pos, random, iron, 6, Blocks.COBBLESTONE, deposit ? 7 : 6,
                        deposit ? BlockInit.IRON_COBBLESTONE : Blocks.COBBLESTONE);
                reference.nextInt(5);
                trial(context, pos, random, iron, 6, BlockInit.POROUS_STONE, 7, BlockInit.IRON_COBBLESTONE);
                trial(context, pos, random, copper, 6, Blocks.GRAVEL, 7, Blocks.GRAVEL);
                trial(context, pos, random, laurel, 1, Blocks.DIRT, reference.nextInt(11) == 0 ? 2 : 1, Blocks.DIRT);
                var mature = laurel.with(Properties.AGE_7, 7);
                world.setBlockState(pos, mature);
                mature.randomTick(world, pos, random);
                var next = reference.nextInt(5) == 0 ? BlockInit.STAR_LAUREL_SAPLING : BlockInit.SNOW_LANTERN_PLANT;
                context.assertTrue(world.getBlockState(pos).isOf(next), "Laurel succession changed");
                context.assertTrue(random.nextLong() == reference.nextLong(), "Changed crop random draw order");
            }
            world.setBlockState(pos.down(), Blocks.SAND.getDefaultState());
            world.setBlockState(pos, framed.with(Properties.AGE_7, 6));
            ((CropBlock) framed.getBlock()).applyGrowth(world, pos, world.getBlockState(pos));
            context.assertTrue(world.getBlockState(pos) == framed.with(Properties.AGE_7, 7),
                    "Bone meal changed grid or stress");
            context.complete();
        });
    }

    private static void trial(TestContext context, BlockPos pos, Random random, BlockState crop, int age, Block soil,
                              int nextAge, Block nextSoil) {
        var world = context.getWorld();
        world.setBlockState(pos.down(), soil.getDefaultState());
        var state = crop.with(Properties.AGE_7, age);
        world.setBlockState(pos, state);
        state.randomTick(world, pos, random);
        context.assertTrue(world.getBlockState(pos) == crop.with(Properties.AGE_7, nextAge)
                && world.getBlockState(pos.down()).isOf(nextSoil), "Growth or soil changed for " + crop.getBlock());
    }
}
