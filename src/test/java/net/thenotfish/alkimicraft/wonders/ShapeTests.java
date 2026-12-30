package net.thenotfish.alkimicraft.wonders;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.thenotfish.alkimicraft.blocks.AshBlock;
import net.thenotfish.alkimicraft.blocks.Burial;
import net.thenotfish.alkimicraft.init.BlockInit;
import org.slf4j.LoggerFactory;

import static net.thenotfish.alkimicraft.wonders.AshWonders.*;

/** Isolated, supported ash columns in the disposable flat GameTest world. */
public final class ShapeTests implements FabricGameTest {
    private static final int FLAGS = Block.NOTIFY_LISTENERS | Block.FORCE_STATE;

    private static BlockPos bed(ServerWorld w, int x, int depth, boolean organ) {
        var site = new BlockPos(x, 96, 288);
        for (int i = -2; i <= 1; i++)
            for (int j = -2; j <= 1; j++) w.getChunk((x >> 4) + i, 18 + j);
        // The Fabric test world persists between Gradle invocations. Clear only
        // the old pipes above this fixture before counting incremental writes.
        if (organ) {
            for (var p : BlockPos.iterate(site.add(-18, 0, -18), site.add(18, 8, 18)))
                if (w.getBlockState(p).isOf(PIPE)) w.setBlockState(p, Blocks.AIR.getDefaultState(), FLAGS);
        }
        for (var p : BlockPos.iterate(site.add(-18, -depth - 1, -18), site.add(18, -1, 18))) {
            var block = p.getY() < site.getY() - depth ? Blocks.STONE : BlockInit.ASH_BLOCK;
            w.setBlockState(p, block.getDefaultState(), FLAGS);
        }
        w.setBlockState(site, (organ ? ORGAN : TREE).getDefaultState(), FLAGS);
        return site;
    }

    private record Shape(int tissue, int bound, int pipes, int tips, int widths, int span, int depth, int pattern) {
        int total() { return tissue + bound + pipes; }
    }

    private static Shape measure(ServerWorld w, BlockPos site, boolean organ) {
        int tissue = 0, bound = 0, pipes = 0, tips = 0, widths = 0, depth = 0, pattern = 0;
        int xMin = 0, xMax = 0, zMin = 0, zMax = 0;
        for (var p : BlockPos.iterate(site.add(-18, organ ? -5 : -22, -18), site.add(18, organ ? 8 : -1, 18))) {
            var state = w.getBlockState(p);
            if (state.isOf(BOUND)) {
                bound++;
            } else if (state.isOf(organ ? CHANNEL : ROOT)) {
                tissue++;
                depth = Math.max(depth, site.getY() - p.getY());
                xMin = Math.min(xMin, p.getX() - site.getX());
                xMax = Math.max(xMax, p.getX() - site.getX());
                zMin = Math.min(zMin, p.getZ() - site.getZ());
                zMax = Math.max(zMax, p.getZ() - site.getZ());
                pattern = 31 * pattern + p.getX() - site.getX() + 37 * (p.getZ() - site.getZ()) + 1369 * p.getY();
            } else if (state.isOf(PIPE)) {
                pipes++;
                if (state.get(TIP)) tips++;
                widths |= 1 << state.get(THICKNESS);
            }
        }
        return new Shape(tissue, bound, pipes, tips, widths, 1 + Math.max(xMax - xMin, zMax - zMin), depth, pattern);
    }

    private static Shape mature(TestContext c, BlockPos site, boolean organ) {
        var w = c.getWorld();
        int max = 0, previous = 0;
        for (int i = 0; i < WonderGrowth.STEPS; i++) {
            WonderGrowth.grow(w, site, organ, i);
            int total = measure(w, site, organ).total();
            max = Math.max(max, total - previous);
            previous = total;
        }
        var shape = measure(w, site, organ);
        LoggerFactory.getLogger("ShapeTests").info("GROWN {} {} {} maxDelta={}", organ ? "organ" : "tree", site, shape, max);
        c.assertTrue(max <= 64 && shape.total() > max, "Expected small incremental growth");
        c.assertTrue(shape.span >= 16 && shape.bound >= 10, "Insufficient spread or building material");
        WonderGrowth.grow(w, site, organ, WonderGrowth.STEPS);
        c.assertTrue(shape.equals(measure(w, site, organ)), "Growth continued past the final step");
        return shape;
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void organFormsAndRuins(TestContext c) {
        var w = c.getWorld();
        var site = bed(w, 288, 4, true);
        var a = mature(c, site, true);
        var b = mature(c, bed(w, 352, 4, true), true);
        c.assertTrue(a.pattern != b.pattern, "Identical networks");
        c.assertTrue(a.depth == 4 && a.tips >= 8 && Integer.bitCount(a.widths) >= 2, "Missing deep channels or varied flutes");
        for (int i = WonderGrowth.STEPS - 1; i >= 0; i--) WonderGrowth.wilt(w, site, i);
        var ruins = measure(w, site, true);
        LoggerFactory.getLogger("ShapeTests").info("RUINS {}", ruins);
        c.assertTrue(ruins.pipes > 0 && ruins.pipes < a.pipes && ruins.tissue == a.tissue
                && ruins.bound == a.bound, "Wilt damaged permanent material or left all pipes standing");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void deepTree(TestContext c) {
        var w = c.getWorld();
        var site = bed(w, 416, 16, false);
        var tree = mature(c, site, false);
        c.assertTrue(tree.depth >= 12 && tree.tissue >= 100, "Missing inverted canopy");
        w.removeBlock(site.down(), false);
        var cut = measure(w, site, false);
        c.assertTrue(tree.bound == cut.bound && tree.tissue == cut.tissue + 1, "Cut destabilized roots");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void rootsKeepEachLayerOfAMixedBed(TestContext c) {
        var w = c.getWorld();
        for (boolean organ : new boolean[]{true, false}) {
            var site = bed(w, organ ? 544 : 608, 4, organ);
            // Sow on ash, with three sand layers underneath.
            for (var p : BlockPos.iterate(site.add(-18, -4, -18), site.add(18, -2, 18)))
                w.setBlockState(p, Blocks.SAND.getDefaultState(), FLAGS);
            var plant = organ ? ORGAN : TREE;
            for (int i = 0; i < 24; i++) plant.advance(w, site, w.getBlockState(site), 0, 1);
            int sand = 0;
            for (var p : BlockPos.iterate(site.add(-18, -4, -18), site.add(18, -1, 18))) {
                var state = w.getBlockState(p);
                boolean surface = p.getY() == site.getY() - 1;
                c.assertTrue(surface || !state.isOf(BOUND), "Bound ash made from sand");
                if (!state.isOf(organ ? CHANNEL : ROOT)) continue;
                c.assertTrue(Burial.of(state) == (surface ? Burial.ASH : Burial.SAND) && state.isFullCube(w, p),
                        "Lost substrate during growth at " + p + ": " + state);
                if (!surface) sand++;
            }
            c.assertTrue(Burial.of(w.getBlockState(site.down())) == Burial.ASH && sand > 0,
                    "Missing ash collar or no penetration into sand for " + plant);
        }
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void weatheringRespectsObstacles(TestContext c) {
        var w = c.getWorld();
        var site = bed(w, 480, 1, false);
        var chest = site.north().down();
        var wall = site.south().down();
        var worked = site.west().down();
        var plate = site.east().down();
        var ore = site.down(6);
        w.setBlockState(chest, Blocks.CHEST.getDefaultState(), FLAGS);
        var entity = w.getBlockEntity(chest);
        w.setBlockState(wall, Blocks.STONE_BRICKS.getDefaultState(), FLAGS);
        w.setBlockState(worked, BlockInit.ASH_BLOCK.getDefaultState().with(AshBlock.CLEANED, 2), FLAGS);
        w.setBlockState(plate, BOUND.getDefaultState(), FLAGS);
        for (var p : BlockPos.iterate(site.add(-1, -6, -1), site.add(1, -3, 1)))
            w.setBlockState(p, Blocks.STONE.getDefaultState(), FLAGS);
        w.setBlockState(ore, Blocks.DIAMOND_ORE.getDefaultState(), FLAGS);
        for (int i = 0; i < WonderGrowth.STEPS; i++) {
            WonderGrowth.grow(w, site, false, i);
            if (i < 48) c.assertTrue(w.getBlockState(site.down(2)).isOf(Blocks.STONE), "Premature weathering");
        }
        int gravel = 0;
        for (var p : BlockPos.iterate(site.add(-1, -6, -1), site.add(1, -2, 1))) {
            var state = w.getBlockState(p);
            if (state.isOf(Blocks.GRAVEL)) gravel++;
            c.assertTrue(!state.isOf(BOUND), "Stone converted to bound ash");
        }
        var tip = site.down(5);
        var rock = w.getBlockState(tip);
        c.assertTrue(gravel > 0 && rock.isOf(ROOT) && Burial.of(rock) == Burial.STONE && rock.isFullCube(w, tip),
                "Taproot did not retain the rock it penetrated");
        c.assertTrue(w.getBlockState(ore).isOf(Blocks.DIAMOND_ORE) && w.getBlockState(wall).isOf(Blocks.STONE_BRICKS)
                && w.getBlockState(plate).isOf(BOUND) && entity != null && entity == w.getBlockEntity(chest)
                && w.getBlockState(worked).get(AshBlock.CLEANED) == 2, "Damaged a protected block");
        LoggerFactory.getLogger("ShapeTests").info("WEATHERED 1 ash layer, 4 stone penetrated, {} gravel, ore intact", gravel);
        c.complete();
    }
}
