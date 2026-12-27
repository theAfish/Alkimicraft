package net.thenotfish.alkimicraft.wonders;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.Items;
import net.minecraft.state.property.Properties;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;
import net.thenotfish.alkimicraft.blocks.AshBlock;
import net.thenotfish.alkimicraft.blocks.SettlingAsh;
import net.thenotfish.alkimicraft.init.BlockInit;

import static net.thenotfish.alkimicraft.wonders.AshWonders.*;

public final class MaterialTests implements FabricGameTest {
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void exposedNetworkSupportsAshOnLoad(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(2, 3, 2));
        var ash = BlockInit.ASH_BLOCK.getDefaultState().with(AshBlock.CLEANED, 2);
        w.setBlockState(p, ROOT.getDefaultState());
        w.setBlockState(p.up(), ash);
        // Re-run the same support scan as a newly loaded ash column.
        SettlingAsh.survey(w, w.getChunk(p), (p.getZ() & 15) / 4 * 64);
        c.runAtTick(32, () -> {
            c.assertTrue(w.getBlockState(p.up()).equals(ash), "Ash collapsed through a root");
            c.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void looseAshFallsWithItsCleaningProgress(TestContext c) {
        var w = c.getWorld();
        var start = c.getAbsolutePos(new BlockPos(1, 4, 2));
        for (int i = 0; i <= 3; i++) {
            var p = start.east(i);
            w.setBlockState(p.down(3), Blocks.STONE.getDefaultState());
            w.setBlockState(p.down(), Blocks.STONE.getDefaultState());
            w.setBlockState(p, BlockInit.ASH_BLOCK.getDefaultState().with(AshBlock.CLEANED, i));
        }
        // Wait out the placement check. Only the subsequent support update should start the fall.
        c.runAtTick(6, () -> {
            for (int i = 0; i <= 3; i++) {
                var p = start.east(i);
                c.assertTrue(w.getBlockState(p).isOf(BlockInit.ASH_BLOCK), "Supported ash moved");
                w.breakBlock(p.down(), false);
            }
        });
        c.runAtTick(32, () -> {
            for (int i = 0; i <= 3; i++) {
                var p = start.east(i);
                var expected = BlockInit.ASH_BLOCK.getDefaultState().with(AshBlock.CLEANED, i);
                c.assertTrue(w.isAir(p) && w.isAir(p.down()) && w.getBlockState(p.down(2)).equals(expected),
                        "Falling ash lost its state or did not land, cleaned=" + i);
            }
            c.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void boundAshMinesAndBuildsWithoutSupport(TestContext c) {
        var w = c.getWorld();
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var p = c.getAbsolutePos(new BlockPos(2, 3, 2));
        var target = p.east(2);
        var state = BOUND.getDefaultState();
        w.setBlockState(p, state);
        c.assertTrue(player.canHarvest(state) && state.getHardness(w, p) >= 0, "Cannot harvest bound ash by hand");
        w.breakBlock(p, true, player);
        var drops = w.getEntitiesByClass(ItemEntity.class, new Box(p), entity -> true);
        c.assertTrue(w.isAir(p) && drops.size() == 1, "Expected one drop on breaking bound ash");
        var stack = drops.getFirst().getStack();
        c.assertTrue(stack.isOf(BOUND.asItem()) && stack.getCount() == 1, "Wrong bound ash drop");
        drops.getFirst().discard();
        player.setStackInHand(Hand.MAIN_HAND, stack);
        w.setBlockState(target.down(), ROOT.getDefaultState());
        var hit = new BlockHitResult(Vec3d.ofBottomCenter(target), Direction.UP, target.down(), false);
        stack.useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND, hit));
        c.assertTrue(stack.isEmpty() && w.getBlockState(target).isOf(BOUND), "Rebuilding did not consume the block");
        w.breakBlock(target.down(), false);
        c.runAtTick(26, () -> {
            var built = w.getBlockState(target);
            c.assertTrue(built.isOf(BOUND) && built.isFullCube(w, target) && w.isAir(target.down()),
                    "The unsupported building block did not survive removal of the root");
            c.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void hangingVeinsCanBeHarvestedAndReoriented(TestContext c) {
        var w = c.getWorld();
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var p = c.getAbsolutePos(new BlockPos(2, 2, 2));
        w.setBlockState(p.west(), Blocks.STONE.getDefaultState());
        var hit = new BlockHitResult(Vec3d.ofCenter(p).add(-.5, 0, 0), Direction.EAST, p.west(), false);
        var axe = new ItemStack(Items.STONE_AXE);
        for (var state : ROOT.getStateManager().getStates()) {
            w.setBlockState(p, state);
            c.assertTrue(!state.getCollisionShape(w, p).isEmpty(), "No collision for " + state);
            c.assertTrue(state.isSideSolidFullSquare(w, p, Direction.UP), "Root cannot carry settling ash " + state);
            c.assertTrue(player.canHarvest(state) && state.getHardness(w, p) >= 0, "Cannot harvest " + state);
            var loot = Block.getDroppedStacks(state, w, p, null, player, axe);
            c.assertTrue(loot.size() == 1 && loot.getFirst().isOf(ROOT.asItem()) && loot.getFirst().getCount() == 1,
                    "Expected exactly one hanging vein with an axe for " + state);

            w.breakBlock(p, true, player);
            var drops = w.getEntitiesByClass(ItemEntity.class, new Box(p), entity -> true);
            c.assertTrue(w.isAir(p) && drops.size() == 1, "Expected one hand-mined drop for " + state);
            var stack = drops.getFirst().getStack();
            c.assertTrue(stack.isOf(ROOT.asItem()) && stack.getCount() == 1, "Wrong hanging vein drop for " + state);
            drops.getFirst().discard();
            player.setStackInHand(Hand.MAIN_HAND, stack);
            stack.useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND, hit));
            var placed = w.getBlockState(p);
            c.assertTrue(stack.isEmpty() && placed.isOf(ROOT) && placed.get(Properties.AXIS) == Direction.Axis.X
                    && !placed.get(InvertedRootBlock.IN_ASH), "Replanted vein retained soil or orientation for " + state);
        }
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void windOrganPartsAreSolidWithoutYieldingFreeItems(TestContext c) {
        var w = c.getWorld();
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var p = c.getAbsolutePos(new BlockPos(2, 2, 2));
        w.setBlockState(p.down(), Blocks.STONE.getDefaultState());
        for (var block : new Block[]{CHANNEL, PIPE}) {
            for (var state : block.getStateManager().getStates()) {
                w.setBlockState(p, state);
                c.assertTrue(!state.getCollisionShape(w, p).isEmpty(), "No collision for " + state);
                c.assertTrue(player.canHarvest(state) && state.getHardness(w, p) >= 0, "Cannot clear " + state);
                c.assertTrue(Block.getDroppedStacks(state, w, p, null, player, ItemStack.EMPTY).isEmpty(),
                        "Generated growth yielded extra items " + state);
            }
        }
        c.complete();
    }
}
