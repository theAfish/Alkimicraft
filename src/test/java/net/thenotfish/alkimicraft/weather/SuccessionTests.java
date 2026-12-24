package net.thenotfish.alkimicraft.weather;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.state.property.Properties;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;
import net.thenotfish.alkimicraft.blocks.AshBlock;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;

public final class SuccessionTests implements FabricGameTest {
    private static BlockHitResult hit(BlockPos p) {
        return new BlockHitResult(Vec3d.ofBottomCenter(p), Direction.UP, p.down(), false);
    }

    private static void sow(PlayerEntity player, Item seed, BlockPos pos) {
        player.setStackInHand(Hand.MAIN_HAND, seed.getDefaultStack());
        player.getMainHandStack().useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND, hit(pos)));
    }

    private static void step(TestContext c, BlockPos pos, int n) {
        var world = c.getWorld();
        for (int i = 0; i < n; i++) world.getBlockState(pos).scheduledTick(world, pos, world.random);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void climateGrid(TestContext c) {
        for (int x = -65; x <= 65; x++) {
            float sum = 0, squares = 0;
            int first = DryClimate.firstNode(x);
            for (int k = first; k < first + 4; k++) {
                float w = DryClimate.weight(x, k);
                sum += w;
                squares += w * w;
            }
            c.assertTrue(Math.abs(sum - 1) < .00001f, "Air changed over a uniform landscape at " + x);
            c.assertTrue(Math.abs(squares - .375f) < .00001f, "A plant gained weight at a grid boundary");
        }
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void continuity(TestContext c) {
        var bare = SurfaceClimate.ASH;
        var light = bare;
        var sparse = bare;
        var dense = bare;
        var windy = bare;
        var hot = bare;
        float totalRain = 0, exposedRain = 0;
        for (int i = 0; i < 120; i++) {
            bare = bare.evolve(0, 0, 0, 0, .35f, 32, .8f, 0);
            light = light.evolve(.1f, .01f, 0, 0, .35f, 32, .8f, 0);
            sparse = sparse.evolve(.1f, .011f, 0, 0, .35f, 32, .8f, 0);
            dense = dense.evolve(.45f, .24f, 0, 0, .35f, 32, .8f, 0);
            windy = windy.evolve(.45f, .24f, 0, 0, .94f, 32, .8f, 0);
            hot = hot.evolve(.45f, .24f, 0, 1, .35f, 32, .8f, 0);
            totalRain += dense.rain();
            exposedRain += windy.rain();
        }
        c.assertTrue(bare.equals(SurfaceClimate.ASH), "Untouched ash made moisture");
        c.assertTrue(light.humidity(18000, 64) > bare.humidity(18000, 64), "First plants had no effect");
        c.assertTrue(sparse.heat() < light.heat() && sparse.vapor() > light.vapor(), "Climate staircase");
        c.assertTrue(dense.heat() < sparse.heat() && dense.heat() < hot.heat(), "Missing shade or lava heat");
        c.assertTrue(totalRain > exposedRain && exposedRain > 0, "No sheltered precipitation advantage");
        c.assertTrue(dense.humidity(18000, 64) >= dense.humidity(6000, 64), "Hotter air gained humidity");
        for (int i = 0; i < 360; i++) dense = dense.evolve(0, 0, 0, 0, .45f, 40, 0, 0);
        c.assertTrue(dense.equals(SurfaceClimate.ASH), "Removed cover left permanent humidity");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void ashToSand(TestContext c) {
        var w = c.getWorld();
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var p = c.getAbsolutePos(new BlockPos(3, 3, 3));
        var bud = p.west(2);
        for (var spot : new BlockPos[]{p, bud, p.west(), p.east()}) {
            w.setBlockState(spot.down(2), Blocks.STONE.getDefaultState());
            w.setBlockState(spot.down(), BlockInit.ASH_BLOCK.getDefaultState());
        }
        sow(player, ItemInit.EMBERBUD, bud);
        c.assertTrue(w.getBlockTickScheduler().isQueued(bud, BlockInit.EMBERBUD), "No growth tick");
        step(c, bud, 3);
        c.assertTrue(w.getBlockState(bud).getLuminance() == 9, "Bud did not glow");
        sow(player, ItemInit.CINDERMOSS, p);
        for (int n = 1; n <= 3; n++) {
            step(c, p, 1);
            c.assertTrue(w.getBlockState(p.down()).get(AshBlock.CLEANED) == n, "Wrong exposed sand");
        }
        // Replanting a partial block must keep its progress.
        w.removeBlock(p, false);
        sow(player, ItemInit.CINDERMOSS, p);
        step(c, p, 1);
        c.assertTrue(w.getBlockState(p.down()).isOf(Blocks.SAND), "No sand after cleaning");
        c.assertTrue(w.getBlockState(p.west()).isOf(BlockInit.CINDERMOSS) && w.isAir(p.east()),
                "Moss did not prefer the warmer neighbor");
        var stack = Block.getDroppedStacks(w.getBlockState(p), w, p, null);
        c.assertTrue(stack.stream().filter(s -> s.isOf(ItemInit.CINDERMOSS)).mapToInt(ItemStack::getCount).sum() == 2,
                "Cannot reseed a second patch");
        w.removeBlock(p, false);
        sow(player, ItemInit.CINDERMOSS, p);
        c.assertTrue(w.isAir(p), "Replanted moss on depleted sand");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void gravelAndFrostbell(TestContext c) {
        var w = c.getWorld();
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var p = c.getAbsolutePos(new BlockPos(3, 3, 3));
        w.setBlockState(p.down(2), Blocks.STONE.getDefaultState());
        w.setBlockState(p.down(), Blocks.GRAVEL.getDefaultState());
        w.setBlockState(p.up(2), Blocks.SEA_LANTERN.getDefaultState());
        sow(player, ItemInit.OCHRE_ROSETTE, p);
        step(c, p, 3);
        c.assertTrue(w.getBlockState(p.down()).isOf(Blocks.GRAVEL), "Dry rosette grew");
        for (var wall : Direction.Type.HORIZONTAL) {
            var side = p.north().down().offset(wall);
            if (!side.equals(p.down())) w.setBlockState(side, Blocks.STONE.getDefaultState());
        }
        w.setBlockState(p.north().down(2), Blocks.STONE.getDefaultState());
        w.setBlockState(p.north().down(), Blocks.WATER.getDefaultState());
        w.setBlockState(p.east().down(), BlockInit.TOXIC_SEWAGE.getDefaultState());
        step(c, p, 3);
        c.assertTrue(w.getBlockState(p).get(Properties.AGE_3) == 0, "Polluted rosette grew");
        w.setBlockState(p.east().down(), Blocks.STONE.getDefaultState());
        w.setBlockState(p.north().up(), Blocks.SEA_LANTERN.getDefaultState());
        c.runAtTick(5, () -> {
            step(c, p, 3);
            c.assertTrue(w.getBlockState(p.down()).isOf(Blocks.SAND), "Rosette failed to weather gravel");
            w.removeBlock(p, false);
            w.setBlockState(p.north().down(), Blocks.STONE.getDefaultState());
            sow(player, ItemInit.FROSTBELL, p);
            c.assertTrue(w.isAir(p) && !player.getMainHandStack().isEmpty(), "Frostbell started on dry sand");
            w.setBlockState(p.north().down(), BlockInit.TOXIC_SEWAGE.getDefaultState());
            sow(player, ItemInit.FROSTBELL, p);
            c.assertTrue(w.isAir(p), "Frostbell drank sewage");
            w.setBlockState(p.north().down(), Blocks.WATER.getDefaultState());
            sow(player, ItemInit.FROSTBELL, p);
            c.assertTrue(w.getBlockState(p).isOf(BlockInit.FROSTBELL), "Fresh water did not support frostbell");
            step(c, p, 3);
            c.assertTrue(w.getBlockState(p).get(Properties.AGE_3) == 0, "Indoor dew");
            c.complete();
        });
    }
}
