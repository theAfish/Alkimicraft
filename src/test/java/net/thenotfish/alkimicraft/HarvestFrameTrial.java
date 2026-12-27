package net.thenotfish.alkimicraft;

import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.Items;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.state.property.Properties;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;
import net.thenotfish.alkimicraft.blocks.*;
import net.thenotfish.alkimicraft.blocks.entities.HarvestFrameEntity;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.items.HarvestFrameItem;

final class HarvestFrameTrial {
    private static boolean place(PlayerEntity player, BlockPos target) {
        var hit = new BlockHitResult(Vec3d.ofBottomCenter(target), Direction.UP, target.down(), false);
        return player.getMainHandStack().useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND, hit)).isAccepted();
    }

    private static void placement(TestContext c, PlayerEntity player, BlockPos p, BlockPos q) {
        var w = c.getWorld();
        player.setPosition(p.east(3).north(2).toCenterPos());
        player.setYaw(0);
        var held = new ItemStack(ItemInit.HARVEST_FRAME, 2);
        player.setStackInHand(Hand.MAIN_HAND, held);
        c.assertTrue(place(player, p) && p.equals(HarvestFrameItem.first(player)) && held.getCount() == 1,
                "First frame not selected");
        var other = c.createMockPlayer(GameMode.SURVIVAL);
        c.assertTrue(HarvestFrameItem.first(other) == null, "Frame selection leaked to a different builder");
        w.setBlockState(q.north().down(), Blocks.STONE.getDefaultState());
        c.assertTrue(!place(player, q.north()) && !place(player, p.east()), "Accepted a diagonal or adjacent frame");
        w.setBlockState(q, Blocks.STONE.getDefaultState());
        c.assertTrue(!place(player, q.up()), "Allowed a sloping rope");
        w.removeBlock(q, false);
        w.removeBlock(q.down(), false);
        c.assertTrue(!place(player, q), "Allowed a floating end");
        w.setBlockState(q.down(), Blocks.SAND.getDefaultState());
        w.setBlockState(p.east(2), Blocks.GLASS.getDefaultState());
        c.assertTrue(!place(player, q) && w.isAir(q) && held.getCount() == 1 && p.equals(HarvestFrameItem.first(player)),
                "Obstruction consumed a frame or lost the first end");
        w.removeBlock(p.east(2), false);
        player.setSneaking(true);
        c.assertTrue(place(player, q) && HarvestFrameItem.first(player) == null && held.getCount() == 1 && w.isAir(q),
                "Cancelling placed the second frame");
        player.setSneaking(false);
        c.assertTrue(place(player, p.up()) && p.equals(HarvestFrameItem.first(player)), "Cannot reselect first frame");
        c.assertTrue(place(player, q) && held.isEmpty() && HarvestFrameItem.first(player) == null
                && w.getBlockState(p).get(Properties.HORIZONTAL_FACING) == Direction.EAST
                && w.getBlockState(q).get(Properties.HORIZONTAL_FACING) == Direction.WEST
                && HarvestFrame.span(w, p, Direction.EAST) == 6, "Failed to auto-align the two frames");
        player.setStackInHand(Hand.MAIN_HAND, ItemInit.HARVEST_FRAME.getDefaultStack());
        c.assertTrue(!place(player, p.up()) && HarvestFrameItem.first(player) == null, "Hijacked an active pair");
        player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
    }

    private static void pull(PlayerEntity player, BlockPos pos) {
        var w = player.getWorld();
        player.getInventory().selectedSlot = 8;
        player.setPosition(pos.toCenterPos());
        w.getBlockState(pos).onUse(w, player, new BlockHitResult(pos.toCenterPos(), Direction.UP, pos, false));
    }

    static void verify(TestContext c) {
        var w = c.getWorld();
        var input = CraftingRecipeInput.create(2, 2, List.of(Items.FLINT.getDefaultStack(), Items.STRING.getDefaultStack(),
                Items.STICK.getDefaultStack(), Items.STICK.getDefaultStack()));
        var recipes = w.getRecipeManager().getAllMatches(RecipeType.CRAFTING, input, w);
        c.assertTrue(recipes.size() == 1, "Overlapping harvest frame recipe");
        var result = recipes.getFirst().value().craft(input, w.getRegistryManager());
        c.assertTrue(result.isOf(ItemInit.HARVEST_FRAME) && result.getCount() == 2, "A row needs two frames");
        var p = c.getAbsolutePos(new BlockPos(1, 6, 3));
        var q = p.east(6);
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var frame = BlockInit.HARVEST_FRAME.getDefaultState();
        for (int i = 0; i <= 6; i++) {
            var spot = p.east(i);
            w.setBlockState(spot.down(2), Blocks.STONE.getDefaultState());
            w.setBlockState(spot.down(), Blocks.SAND.getDefaultState());
            w.removeBlock(spot, false);
        }
        placement(c, player, p, q);
        w.setBlockState(q, frame.with(Properties.HORIZONTAL_FACING, Direction.EAST));
        c.assertTrue(HarvestFrame.span(w, p, Direction.EAST) == 0, "Frames paired back to front");
        w.setBlockState(q, frame.with(Properties.HORIZONTAL_FACING, Direction.WEST));
        var drive = (HarvestFrameEntity) w.getBlockEntity(p);
        var ripe = BlockInit.PLUMEGRASS.getDefaultState().with(Properties.AGE_3, 3);
        var wet = ripe.with(PlumeDew.BEADS, 6).with(BrushBarrier.GRID, true);
        var young = ripe.with(Properties.AGE_3, 1);
        w.setBlockState(p.east(), wet);
        w.setBlockState(p.east(2), young);
        w.setBlockState(p.east(3), Blocks.GLASS.getDefaultState());
        w.setBlockState(p.east(4), ripe);
        pull(player, p);
        c.assertTrue(!drive.busy(), "Cut through glass");
        w.removeBlock(p.east(3), false);
        pull(player, p);
        c.assertTrue(drive.busy(), "Not engaged");
        pull(player, q);
        c.assertTrue(!((HarvestFrameEntity) w.getBlockEntity(q)).busy(), "Simultaneous pulls");
        w.removeBlock(q, false);
        drive.advance(w);
        c.assertTrue(!drive.busy() && w.getBlockState(p.east()) == wet, "Broken span kept cutting");
        w.setBlockState(q, frame.with(Properties.HORIZONTAL_FACING, Direction.WEST));
        var tip = p.east(5);
        var reed = BlockInit.BLOCK_REED.getDefaultState();
        w.setBlockState(tip.down(4), Blocks.STONE.getDefaultState());
        w.setBlockState(tip.down(3), Blocks.SAND.getDefaultState());
        w.setBlockState(tip.down(2), reed.with(BlockReed.FLUIDLOGGED, LoggableFluidsEnum.TOXIC_SEWAGE));
        w.setBlockState(tip.down(), reed);
        w.setBlockState(tip, reed);
        var inv = player.getInventory();
        pull(player, p);
        for (int i = 0; i < 5; i++) drive.advance(w);
        c.assertTrue(!drive.busy() && w.getBlockState(p.east()) == wet.with(PlumeDew.BEADS, 0).with(Properties.AGE_3, 2)
                && w.getBlockState(p.east(2)) == young && w.getBlockState(tip) == reed
                && inv.count(ItemInit.WET_PLUME_FIBER) == 1 && inv.count(ItemInit.PLUME_FIBER) == 1
                && inv.count(ItemInit.REED) == 0, "Wrong cut or yield");
        w.setBlockState(tip.down(2), reed.with(BlockReed.WATERLOGGED, true));
        pull(player, p);
        for (int i = 0; i < 5; i++) drive.advance(w);
        c.assertTrue(w.isAir(tip) && w.getBlockState(tip.down()) == reed
                && w.getBlockState(tip.down(2)).get(BlockReed.WATERLOGGED) && inv.count(ItemInit.REED) >= 1
                && inv.count(ItemInit.WET_PLUME_FIBER) == 1 && inv.count(ItemInit.PLUME_FIBER) == 1,
                "Removed a root or duplicated stored water");
        pull(player, p);
        for (int i = 0; i < 5; i++) drive.advance(w);
        c.assertTrue(!drive.busy() && inv.count(ItemInit.WET_PLUME_FIBER) == 1 && inv.count(ItemInit.PLUME_FIBER) == 1
                && w.getBlockState(p.east(2)) == young, "Empty stroke changed the row or repeated a harvest");
        for (var state : List.of(wet, ripe, young)) {
            var drops = Block.getDroppedStacks(state, w, p.east(), null);
            long dryCount = drops.stream().filter(s -> s.isOf(ItemInit.PLUME_FIBER)).count();
            long wetCount = drops.stream().filter(s -> s.isOf(ItemInit.WET_PLUME_FIBER)).count();
            c.assertTrue(wetCount == (state == wet ? 1 : 0) && dryCount == (state == ripe ? 1 : 0),
                    "Uprooted head did not match stored moisture");
        }
        c.complete();
    }
}
