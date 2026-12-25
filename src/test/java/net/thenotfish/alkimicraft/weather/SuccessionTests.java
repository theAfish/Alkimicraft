package net.thenotfish.alkimicraft.weather;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.thenotfish.alkimicraft.blocks.PlumeDew;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.thenotfish.alkimicraft.blocks.entities.WoodenBarrelEntity;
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
import net.thenotfish.alkimicraft.blocks.MatConnections;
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
    public void plantSelection(TestContext c) {
        var p = c.getAbsolutePos(new BlockPos(3, 3, 3));
        checkSelection(c, p, BlockInit.EMBERBUD, 4, 6, 8, 11);
        checkSelection(c, p, BlockInit.PLUMEGRASS, 4, 7, 12, 15);
        checkSelection(c, p, BlockInit.OCHRE_ROSETTE, 3, 5, 8, 13);
        checkSelection(c, p, BlockInit.FROSTBELL, 3, 6, 10, 15);
        checkSelection(c, p, BlockInit.GLASSWORT, 5, 8, 11, 14);
        checkSelection(c, p, BlockInit.RESURRECTION_GRASS, 5, 6, 10, 14);
        checkSelection(c, p, BlockInit.ARTEMISIA_ARENARIA, 1, 4, 4, 10, 10, 14, 15, 15);
        checkSelection(c, p, BlockInit.FERTILE_BEANS, 1, 4, 4, 10, 10, 15, 15, 15);
        checkSelection(c, p, BlockInit.SEA_BUCKTHORN, 1, 4, 10, 15, 15, 15);
        checkSelection(c, p, BlockInit.IRON_ROOT_GRASS, 1, 4, 7, 9, 12, 13, 13, 13);
        checkSelection(c, p, BlockInit.COPPER_ELSHOLTZIA, 1, 5, 5, 5, 9, 9, 9, 15);
        checkSelection(c, p, BlockInit.DESERT_POPLAR_SAPLING, 1, 4, 4, 9, 9, 16, 16, 16);
        checkSelection(c, p, BlockInit.STAR_LAUREL_SEEDLING, 1, 4, 4, 9, 9, 9, 10, 10);
        checkSelection(c, p, BlockInit.SNOW_LANTERN_PLANT, 14);
        checkSelection(c, p, BlockInit.BLOCK_REED, 16);
        c.complete();
    }

    private static void checkSelection(TestContext c, BlockPos p, Block plant, int... heights) {
        var w = c.getWorld();
        for (int age = 0; age < heights.length; age++) {
            var state = plant.getDefaultState();
            state = switch (heights.length) {
                case 4 -> state.with(Properties.AGE_3, age);
                case 6 -> state.with(Properties.AGE_5, age);
                case 8 -> state.with(Properties.AGE_7, age);
                default -> state;
            };
            var shape = state.getOutlineShape(w, p);
            c.assertTrue(state.getCollisionShape(w, p).isEmpty(), "Plant blocked movement " + state);
            c.assertTrue(shape.getMax(Direction.Axis.Y) * 16 == heights[age], "Wrong height " + state);
            c.assertTrue(shape.getMin(Direction.Axis.X) > 0, "Overwide outline " + state);
            var top = Vec3d.ofBottomCenter(p).add(0, 1.25, 0);
            c.assertTrue(shape.raycast(top, top.add(0, -1.5, 0), p) != null, "Missed centre " + state);
            c.assertTrue(shape.raycast(top.add(.48, 0, .48), top.add(.48, -1.5, .48), p) == null,
                    "Invisible corner intercepted click " + state);
        }
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void matEdges(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(3, 3, 3));
        for (var face : Direction.values()) {
            var state = BlockInit.ROCK_LICHEN.getDefaultState().with(Properties.FACING, face);
            var u = MatConnections.uAxis(face);
            var v = MatConnections.vAxis(face);
            var right = p.offset(u);
            var bottom = p.offset(v);
            var diagonal = right.offset(v);
            for (var cell : new BlockPos[]{p, right, bottom, diagonal})
                w.setBlockState(cell.offset(face.getOpposite()), Blocks.STONE.getDefaultState());
            w.setBlockState(p, state);
            var solo = state.getOutlineShape(w, p);
            c.assertTrue(solo.getMax(u.getAxis()) < 1 && solo.getMax(v.getAxis()) < 1, "Single lichen too large");
            var normal = face.getAxis();
            c.assertTrue(solo.getMax(normal) - solo.getMin(normal) < 1 / 16d, "Lichen not flush");
            c.assertTrue(face.getDirection() == Direction.AxisDirection.POSITIVE
                    ? solo.getMin(normal) == 0 : solo.getMax(normal) == 1, "Lichen on wrong side " + face);
            c.assertTrue(state.getCollisionShape(w, p).isEmpty(), "Lichen blocked movement");
            w.setBlockState(diagonal, state);
            c.assertTrue(MatConnections.read(w, p, state) == 0, "Diagonal-only join " + face);
            w.setBlockState(right, state.with(Properties.AGE_3, 3));
            int links = MatConnections.read(w, p, state);
            c.assertTrue(links == 8 && MatConnections.tile(links, 1) == 5, "Join to mature neighbor " + face);
            c.assertTrue((MatConnections.read(w, right, w.getBlockState(right)) & 7) == 1, "Asymmetric seam");
            c.assertTrue(state.getOutlineShape(w, p).getMax(u.getAxis()) == 1, "Short outline " + face);
            w.setBlockState(bottom, state);
            c.assertTrue(MatConnections.tile(MatConnections.read(w, p, state), 3) == 6, "Young runners hid the rock");
            state = state.with(Properties.AGE_3, 3);
            for (var cell : new BlockPos[]{p, right, bottom, diagonal}) w.setBlockState(cell, state);
            c.assertTrue(MatConnections.tile(MatConnections.read(w, p, state), 3) == MatConnections.FILLED_CORNER,
                    "Missing inner corner " + face);
            w.removeBlock(diagonal, false);
            c.assertTrue(MatConnections.tile(MatConnections.read(w, p, state), 3) == 24, "Missing notch " + face);
            w.removeBlock(bottom, false);
            w.setBlockState(right, state.with(Properties.FACING, face.getOpposite()), Block.FORCE_STATE);
            c.assertTrue(MatConnections.read(w, p, state) == 0, "Connected through a wall");
            for (var cell : new BlockPos[]{p, right, bottom, diagonal}) {
                w.removeBlock(cell, false);
                w.removeBlock(cell.offset(face.getOpposite()), false);
            }
        }
        var moss = BlockInit.CINDERMOSS.getDefaultState();
        w.setBlockState(p.down(), BlockInit.ASH_BLOCK.getDefaultState());
        w.setBlockState(p.east().down(), Blocks.SAND.getDefaultState());
        w.setBlockState(p, moss);
        w.setBlockState(p.east(), BlockInit.SAND_CRUST.getDefaultState());
        c.assertTrue(MatConnections.read(w, p, moss) == 0, "Mixed species joined");
        w.setBlockState(p.east(), moss);
        c.assertTrue(MatConnections.read(w, p, moss) != 0, "Moss did not join");
        w.removeBlock(p.east(), false);
        c.assertTrue(MatConnections.read(w, p, moss) == 0, "Link survived harvest");
        w.removeBlock(p, false);
        w.setBlockState(p.down(), Blocks.SAND.getDefaultState());
        var crust = BlockInit.SAND_CRUST.getDefaultState().with(Properties.AGE_3, 3);
        w.setBlockState(p, crust);
        w.setBlockState(p.east(), crust.with(Properties.AGE_3, 1));
        var seam = Vec3d.ofBottomCenter(p).add(.49, 1, 0);
        var corner = seam.add(0, 0, .49);
        var mat = crust.getOutlineShape(w, p);
        c.assertTrue(crust.getCollisionShape(w, p).isEmpty(), "Crust blocked movement");
        c.assertTrue(MatConnections.tile(MatConnections.read(w, p, crust), 1) == 10, "Wrong width for young crust");
        c.assertTrue(mat.raycast(seam, seam.add(0, -1.5, 0), p) != null, "Missed runner");
        c.assertTrue(mat.raycast(corner, corner.add(0, -1.5, 0), p) == null, "Corner blocked sand");
        c.complete();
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

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void weatherScale(TestContext c) {
        RegionalPlots.verify(c);
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void dewNeedsShelterAndHumidity(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(3, 12, 3));
        var wet = new DryClimate.Report(32, .65f, 0, 1, 1);
        var stems = BlockInit.PLUMEGRASS.getDefaultState().with(net.minecraft.state.property.Properties.AGE_3, 3);
        for (int i = 0; i < 4; i++) {
            var site = p.add(i % 2, 0, i / 2);
            w.setBlockState(site.down(), Blocks.SAND.getDefaultState());
            w.setBlockState(site, stems);
            if (i == 0) PlumeDew.observe(w, p, wet);
        }
        w.setBlockState(p.up(2), Blocks.GLASS.getDefaultState());
        PlumeDew.observe(w, p, wet);
        w.removeBlock(p.up(2), false);
        PlumeDew.observe(w, p, new DryClimate.Report(45, .8f, 0, 1, 1));
        PlumeDew.observe(w, p, new DryClimate.Report(30, .2f, 0, 1, 1));
        c.assertTrue(w.getBlockState(p).get(PlumeDew.BEADS) == 0, "Isolated, covered, hot or dry grass collected dew");
        PlumeDew.observe(w, p, wet);
        c.assertTrue(w.getBlockState(p).get(PlumeDew.BEADS) == 2, "Cool humid air");
        for (int i = 0; i < 6; i++) PlumeDew.observe(w, p, wet);
        c.assertTrue(w.getBlockState(p).get(PlumeDew.BEADS) == 6, "Dew cap");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void dewAmounts(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(3, 2, 3));
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var barrel = (net.thenotfish.alkimicraft.blocks.AbstractWoodenBarrel) BlockInit.WOODEN_BARREL_SEWAGE;
        w.setBlockState(p, barrel.getDefaultState().with(Properties.LEVEL_3, 1));
        for (int count : new int[]{1, 3, 5, 2}) {
            var stack = new ItemStack(ItemInit.SOOT_DEW, count);
            player.setStackInHand(Hand.MAIN_HAND, stack);
            barrel.onUseWithItem(stack, w.getBlockState(p), w, p, player, Hand.MAIN_HAND, hit(p.up()));
            int consumed = count == 3 || count == 5 ? 2 : 0;
            c.assertTrue(stack.getCount() == count - consumed, "Consumed excess dew");
        }
        c.assertTrue(w.getBlockState(p).get(Properties.LEVEL_3) == 3, "Partial rain and dew should mix");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void barrelUnderGlass(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(3, 12, 3));
        // Place above the test structure barrier to allow real sky exposure.
        w.setBlockState(p, BlockInit.WOODEN_BARREL.getDefaultState());
        var barrel = (WoodenBarrelEntity) w.getBlockEntity(p);
        barrel.setStack(0, Items.STICK.getDefaultStack());
        for (int i = 0; i < 4; i++) DryClimate.collect(w, p, 1);
        barrel.clear();
        c.assertTrue(DryClimate.exposed(w, p), "Test fixture is roofed");
        DryClimate.collect(w, p, .5f);
        DryClimate.collect(w, p, .5f);
        var data = barrel.createNbt(w.getRegistryManager());
        c.assertTrue(data.getInt("wetSteps") == 2, "Missing wet steps");
        w.removeBlock(p, false);
        w.setBlockState(p, BlockInit.WOODEN_BARREL.getDefaultState());
        ((WoodenBarrelEntity) w.getBlockEntity(p)).readNbt(data, w.getRegistryManager());
        w.setBlockState(p.up(2), Blocks.GLASS.getDefaultState());
        for (int i = 0; i < 10; i++) DryClimate.collect(w, p, 1);
        w.removeBlock(p.up(2), false);
        DryClimate.collect(w, p, 0);
        c.assertTrue(w.getBlockState(p).isOf(BlockInit.WOODEN_BARREL), "Dry or roofed barrel filled");
        DryClimate.collect(w, p, 1);
        c.assertTrue(w.getBlockState(p).isOf(BlockInit.WOODEN_BARREL_SEWAGE), "Reload lost progress");
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        player.setStackInHand(Hand.MAIN_HAND, ItemInit.WOODEN_BUCKET.getDefaultStack());
        var use = BlockInit.SEWAGE_BARREL_BEHAVIOR.get(ItemInit.WOODEN_BUCKET);
        use.interact(w.getBlockState(p), w, p, player, Hand.MAIN_HAND, player.getMainHandStack());
        c.assertTrue(player.getMainHandStack().isOf(ItemInit.WOODEN_BUCKET), "Partial extraction");
        for (int level = 1; level <= 3; level++) {
            var state = w.getBlockState(p);
            c.assertTrue(state.isOf(BlockInit.WOODEN_BARREL_SEWAGE)
                    && state.get(Properties.LEVEL_3) == level, "Wrong stage " + level);
            for (int i = 0; i < 3; i++) DryClimate.collect(w, p, 1);
        }
        use.interact(w.getBlockState(p), w, p, player, Hand.MAIN_HAND, player.getMainHandStack());
        c.assertTrue(player.getMainHandStack().isOf(ItemInit.SEWAGE_WOODEN_BUCKET)
                && w.getBlockState(p).isOf(BlockInit.WOODEN_BARREL), "Contamination lost");
        w.setBlockState(p, BlockInit.WOODEN_BARREL_WATER.getDefaultState());
        for (int i = 0; i < 5; i++) DryClimate.collect(w, p, 1);
        c.assertTrue(w.getBlockState(p).equals(BlockInit.WOODEN_BARREL_WATER.getDefaultState()), "Clean water changed");
        w.removeBlock(p, false);
        c.complete();
    }
}
