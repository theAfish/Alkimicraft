package net.thenotfish.alkimicraft.blocks;

import java.util.Arrays;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.*;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.state.property.Properties;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.weather.AshStorm;
import net.thenotfish.alkimicraft.weather.AshWind;

public final class BranchTrial implements FabricGameTest {
    private static void recipe(TestContext c, Block output, int amount, int width, Item... items) {
        var w = c.getWorld();
        var input = CraftingRecipeInput.create(width, items.length / width,
                Arrays.stream(items).map(Item::getDefaultStack).toList());
        var matches = w.getRecipeManager().getAllMatches(RecipeType.CRAFTING, input, w);
        c.assertTrue(matches.size() == 1, "Recipe collision for " + output + ": " + matches);
        var stack = matches.getFirst().value().craft(input, w.getRegistryManager());
        c.assertTrue(stack.isOf(output.asItem()) && stack.getCount() == amount, "Got " + stack + " for " + output);
        var drops = Block.getDroppedStacks(output.getDefaultState(), w, c.getAbsolutePos(new BlockPos(2, 4, 2)), null);
        c.assertTrue(drops.size() == 1 && drops.getFirst().isOf(output.asItem()) && drops.getFirst().getCount() == 1,
                "Bad drop for " + output);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void campRecipes(TestContext c) {
        Item s = Items.STICK, p = ItemInit.BRANCH_POST, b = ItemInit.BRANCH_BEAM;
        recipe(c, BlockInit.BRANCH_POST, 1, 1, s,s);
        recipe(c, BlockInit.BRANCH_BEAM, 1, 2, s,s);
        recipe(c, BlockInit.WATTLE_WALL, 1, 1, b,b);
        recipe(c, BlockInit.BRANCH_LATTICE, 1, 2, p,s);
        recipe(c, BlockInit.BRANCH_DECK, 1, 2, b,b);
        recipe(c, BlockInit.BRANCH_ROOF, 1, 2, s,Items.AIR,s,b);
        recipe(c, BlockInit.BRANCH_LADDER, 2, 2, p,p,s,s);
        recipe(c, BlockInit.WIND_VANE, 1, 1, b,p);
        recipe(c, BlockInit.STICK_RACK, 1, 2, p,p,b,b);
        recipe(c, BlockInit.DRYING_RACK, 1, 2, b,b,p,p);
        recipe(c, BlockInit.BRUSH_BARRIER, 1, 2, s,s,s,s);
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void frameAndShelter(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(3, 13, 3));
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        w.setBlockState(p, BlockInit.BRANCH_POST.getDefaultState());
        for (var dir : Direction.Type.HORIZONTAL) {
            var hit = new BlockHitResult(p.toCenterPos(), dir, p, false);
            player.setStackInHand(Hand.MAIN_HAND, ItemInit.BRANCH_BEAM.getDefaultStack());
            player.getMainHandStack().useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND, hit));
            var beam = w.getBlockState(p.offset(dir));
            c.assertTrue(beam.isOf(BlockInit.BRANCH_BEAM) && beam.get(Properties.HORIZONTAL_AXIS) == dir.getAxis()
                    && w.getBlockState(p).get(net.minecraft.block.ConnectingBlock.FACING_PROPERTIES.get(dir)),
                    "Post disconnected on " + dir);
            w.removeBlock(p.offset(dir), false);
            c.assertTrue(!w.getBlockState(p).get(net.minecraft.block.ConnectingBlock.FACING_PROPERTIES.get(dir)),
                    "Stale post arm after removing a beam");
        }
        var roof = BlockInit.BRANCH_ROOF.getDefaultState().with(Properties.HORIZONTAL_FACING, Direction.NORTH);
        c.assertTrue(roof.rotate(BlockRotation.CLOCKWISE_90).get(Properties.HORIZONTAL_FACING) == Direction.EAST
                && roof.getCollisionShape(w, p).getBoundingBoxes().stream().noneMatch(b -> b.contains(.5,.85,.85)),
                "Roof slope did not rotate or left no headroom");
        var ladder = BlockInit.BRANCH_LADDER.getDefaultState().with(Properties.HORIZONTAL_FACING, Direction.NORTH);
        c.assertTrue(ladder.isIn(BlockTags.CLIMBABLE) && ladder.canPlaceAt(w, p.north()), "Cannot climb a post");
        var vane = BlockInit.WIND_VANE.getDefaultState();
        w.setBlockState(p.up(), vane);
        c.assertTrue(vane.canPlaceAt(w, p.up()) && w.getBlockEntity(p.up()) != null, "Missing vane on post");
        w.removeBlock(p, false);
        c.assertTrue(w.isAir(p.up()), "Vane left in air");
        w.setBlockState(p.up(), BlockInit.BRANCH_DECK.getDefaultState());
        w.setBlockState(p, BlockInit.BRANCH_POST.getDefaultState());
        c.assertTrue(w.getBlockState(p.up()).get(Properties.DOWN), "Deck did not meet post");
        w.removeBlock(p, false);
        c.assertTrue(!w.getBlockState(p.up()).get(Properties.DOWN), "Floating deck foot");
        w.removeBlock(p.up(), false);

        var wind = new AshWind.Weather(0, .4f, 0);
        var feet = Vec3d.ofBottomCenter(p);
        var wall = BlockInit.WATTLE_WALL.getDefaultState().with(Properties.HORIZONTAL_AXIS, Direction.Axis.Z);
        var screen = BlockInit.BRANCH_LATTICE.getDefaultState().with(Properties.HORIZONTAL_AXIS, Direction.Axis.Z);
        var cross = wall.rotate(BlockRotation.CLOCKWISE_90);
        c.assertTrue(wall.isSideInvisible(wall, Direction.SOUTH) && wall.isSideInvisible(wall, Direction.UP)
                && !wall.isSideInvisible(cross, Direction.SOUTH) && !wall.isSideInvisible(screen, Direction.SOUTH)
                && !wall.isSideInvisible(wall, Direction.EAST), "Culling across an exposed wattle edge");
        var deck = BlockInit.BRANCH_DECK.getDefaultState();
        c.assertTrue(deck.isSideInvisible(deck.rotate(BlockRotation.CLOCKWISE_90), Direction.EAST)
                && !deck.isSideInvisible(deck, Direction.UP), "Decking shared edge or exposed walking surface");
        w.setBlockState(p.west(), wall);
        float wattle = AshStorm.exposure(w, feet, 1, wind);
        w.setBlockState(p.west(), screen);
        float lattice = AshStorm.exposure(w, feet, 1, wind);
        w.setBlockState(p.west(), wall.cycle(Properties.HORIZONTAL_AXIS));
        c.assertTrue(0 < wattle && wattle < lattice && lattice < AshStorm.exposure(w, feet, 1, wind),
                "Wrong windbreak order");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void rackBatches(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(4, 13, 4));
        var hit = new BlockHitResult(p.toCenterPos(), Direction.UP, p, false);
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var hand = Hand.MAIN_HAND;
        w.setBlockState(p.down(), BlockInit.BRANCH_DECK.getDefaultState());
        w.setBlockState(p, BlockInit.STICK_RACK.getDefaultState());
        player.setStackInHand(hand, new ItemStack(Items.STICK, 17));
        for (int i = 0; i < 17; i++) w.getBlockState(p).onUseWithItem(player.getMainHandStack(), w, player, hand, hit);
        var full = w.getBlockState(p);
        c.assertTrue(full.get(StickRack.STICKS) == 16 && player.getMainHandStack().getCount() == 1, "Overfilled rack");
        player.setStackInHand(hand, ItemStack.EMPTY);
        full.onUse(w, player, hit);
        full.onUse(w, player, hit);
        c.assertTrue(player.getInventory().count(Items.STICK) == 16 && w.getBlockState(p).get(StickRack.STICKS) == 0,
                "Inventory transfer");
        w.setBlockState(p, BlockInit.DRYING_RACK.getDefaultState());
        player.setStackInHand(hand, new ItemStack(ItemInit.WET_PLUME_FIBER, 4));
        for (int i = 0; i < 4; i++) w.getBlockState(p).onUseWithItem(player.getMainHandStack(), w, player, hand, hit);
        var wet = w.getBlockState(p);
        c.assertTrue(wet.get(DryingRack.TUFTS) == 4 && player.getMainHandStack().isEmpty(), "Loading tufts");
        long time = w.getTimeOfDay();
        try {
            w.setTimeOfDay(16000);
            wet.scheduledTick(w, p, w.random);
            c.assertTrue(w.getBlockState(p) == wet, "Dried at night");
            w.setTimeOfDay(5000);
            w.setBlockState(p.up(2), BlockInit.BRANCH_ROOF.getDefaultState());
            wet.scheduledTick(w, p, w.random);
            c.assertTrue(w.getBlockState(p) == wet, "Dried under a roof");
            w.removeBlock(p.up(2), false);
            for (int i = 0; i < 6; i++) w.getBlockState(p).scheduledTick(w, p, w.random);
            var dry = w.getBlockState(p);
            c.assertTrue(dry.get(DryingRack.PROGRESS) == 6, "Not dry");
            c.assertTrue(w.getBlockEntity(p) == null && w.getEntitiesByClass(ItemEntity.class, new Box(p).expand(1),
                    e -> e.getStack().isOf(ItemInit.WET_PLUME_FIBER) || e.getStack().isOf(ItemInit.PLUME_FIBER)).isEmpty(),
                    "Hanging sprites should not spawn entities");
            dry.onUse(w, player, hit);
            c.assertTrue(player.getInventory().count(ItemInit.PLUME_FIBER) == 4, "Wrong yield");
            w.setBlockState(p, wet);
            w.removeBlock(p.down(), false);
            var drops = w.getEntitiesByClass(ItemEntity.class, new Box(p).expand(1), e -> e.getStack().isOf(ItemInit.WET_PLUME_FIBER));
            c.assertTrue(w.isAir(p) && drops.stream().mapToInt(e -> e.getStack().getCount()).sum() == 4,
                    "Lost or duplicated wet batch on dismantling");
        } finally {
            w.setTimeOfDay(time);
        }
        c.complete();
    }
}
