package net.thenotfish.alkimicraft.blocks;

import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.Items;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.weather.AshWind;
import net.thenotfish.alkimicraft.weather.SurfaceClimate;

import static net.minecraft.state.property.Properties.HORIZONTAL_AXIS;

public final class DustNetTrial implements FabricGameTest {
    private static void craft(TestContext c, CraftingRecipeInput input, Item expected) {
        var world = c.getWorld();
        var recipes = world.getRecipeManager().getAllMatches(RecipeType.CRAFTING, input, world);
        c.assertTrue(recipes.size() == 1, "Conflicting recipe for " + expected);
        var stack = recipes.getFirst().value().craft(input, world.getRegistryManager());
        c.assertTrue(stack.isOf(expected) && stack.getCount() == 1, "Wrong output " + stack);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void dustNetCraftAndEmpty(TestContext c) {
        craft(c, CraftingRecipeInput.create(2, 1, List.of(ItemInit.PLUME_FIBER.getDefaultStack(),
                ItemInit.PLUME_FIBER.getDefaultStack())), Items.STRING);
        craft(c, CraftingRecipeInput.create(2, 2, List.of(Items.STRING.getDefaultStack(), Items.STRING.getDefaultStack(),
                Items.STICK.getDefaultStack(), Items.STICK.getDefaultStack())), ItemInit.DUST_NET);

        var w = c.getWorld();
        var pos = c.getAbsolutePos(new BlockPos(3, 4, 3));
        var hit = new BlockHitResult(Vec3d.ofCenter(pos), Direction.WEST, pos, false);
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        w.setBlockState(pos.down(), Blocks.STONE.getDefaultState());
        var net = BlockInit.DUST_NET.getDefaultState();
        for (int count = 0; count <= DustNet.CAPACITY; count++) {
            var state = net.with(DustNet.DUST, count);
            var drops = Block.getDroppedStacks(state, w, pos, null);
            c.assertTrue(drops.stream().filter(s -> s.isOf(ItemInit.DUST_NET)).mapToInt(ItemStack::getCount).sum() == 1
                    && drops.stream().filter(s -> s.isOf(ItemInit.PLANT_ASH)).mapToInt(ItemStack::getCount).sum() == count,
                    "Lost or duplicated contents " + count + " " + drops);
        }
        var full = net.with(DustNet.DUST, DustNet.CAPACITY);
        w.setBlockState(pos, full);
        player.setStackInHand(Hand.MAIN_HAND, Items.STICK.getDefaultStack());
        full.onUse(w, player, hit);
        c.assertTrue(w.getBlockState(pos) == full, "Held item emptied the net");
        player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
        c.assertTrue(full.onUse(w, player, hit).isAccepted() && w.getBlockState(pos) == net, "Could not empty");
        c.assertTrue(player.getInventory().count(ItemInit.PLANT_ASH) == DustNet.CAPACITY, "Missing collected dust");
        player.getInventory().selectedSlot = 1;
        full.onUse(w, player, hit);
        c.assertTrue(player.getInventory().count(ItemInit.PLANT_ASH) == DustNet.CAPACITY, "Stale hand duplicated dust");
        w.removeBlock(pos.down(), false);
        c.assertTrue(w.isAir(pos), "Floating net");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void dustNetWind(TestContext c) {
        var calm = new AshWind.Weather(0, .4f, 0);
        var storm = new AshWind.Weather(0, .4f, 1);
        var dusty = SurfaceClimate.ASH;
        var rain = new SurfaceClimate(0, 0, 0, 0, .5f, 0, 0, 0);
        var clean = new SurfaceClimate(0, 0, 0, 0, 0, 0, 0, 1);
        float rate = DustNet.chance(Direction.Axis.X, 64, calm, dusty);
        c.assertTrue(rate > 0 && DustNet.chance(Direction.Axis.X, 64, storm, dusty) > rate
                && DustNet.chance(Direction.Axis.Z, 64, storm, dusty) == 0
                && DustNet.chance(Direction.Axis.X, 64, storm, rain) == 0
                && DustNet.chance(Direction.Axis.X, 64, storm, clean) == 0, "Bad dust flux");

        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(5, 14, 3));
        var net = BlockInit.DUST_NET.getDefaultState();
        c.assertTrue(net.rotate(BlockRotation.CLOCKWISE_90).get(HORIZONTAL_AXIS) == Direction.Axis.Z,
                "Rotation did not change the windward axis");
        w.setBlockState(p.down(), Blocks.STONE.getDefaultState());
        w.setBlockState(p, net);
        w.setBlockState(p.west(), Blocks.STONE.getDefaultState());
        DustNet.collectColumn(w, p, storm, dusty, () -> 0);
        c.assertTrue(w.getBlockState(p) == net, "Captured dust through a wall");
        w.removeBlock(p.west(), false);
        w.setBlockState(p.up(), Blocks.GLASS.getDefaultState());
        DustNet.collectColumn(w, p, storm, dusty, () -> 0);
        c.assertTrue(w.getBlockState(p) == net, "Captured dust under a roof");
        w.removeBlock(p.up(), false);
        DustNet.collectColumn(w, p, storm, dusty, () -> .9);
        c.assertTrue(w.getBlockState(p) == net, "High roll still gathered dust");
        for (int i = 1; i <= DustNet.CAPACITY + 1; i++) {
            DustNet.collectColumn(w, p, storm, dusty, () -> 0);
            c.assertTrue(w.getBlockState(p).get(DustNet.DUST) == Math.min(i, DustNet.CAPACITY),
                    "Unexpected fill stage after observation " + i);
        }
        w.removeBlock(p, false);
        w.removeBlock(p.down(), false);
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void dustNetStack(TestContext c) {
        var w = c.getWorld();
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var base = c.getAbsolutePos(new BlockPos(3, 15, 3));
        var middle = base.up();
        var top = middle.up();
        var net = BlockInit.DUST_NET.getDefaultState().with(HORIZONTAL_AXIS, Direction.Axis.X);
        var full = net.with(DustNet.DUST, DustNet.CAPACITY);
        w.setBlockState(base.down(), Blocks.STONE.getDefaultState());
        w.setBlockState(base, net.with(DustNet.DUST, 2));
        // Both hands can place a panel on a filled net, even when looking across it.
        player.setYaw(0);
        for (var hand : List.of(Hand.MAIN_HAND, Hand.OFF_HAND)) {
            var support = hand == Hand.MAIN_HAND ? base : middle;
            if (support.equals(middle)) w.setBlockState(middle, full);
            var hit = new BlockHitResult(Vec3d.ofBottomCenter(support.up()), Direction.UP, support, false);
            player.setStackInHand(hand, ItemInit.DUST_NET.getDefaultStack());
            var before = w.getBlockState(support);
            c.assertTrue(!before.onUse(w, player, hit).isAccepted(), "Net placement harvested its support");
            var held = player.getStackInHand(hand);
            c.assertTrue(held.useOnBlock(new ItemUsageContext(player, hand, hit)).isAccepted() && held.isEmpty()
                    && w.getBlockState(support.up()) == net && w.getBlockState(support) == before
                    && player.getInventory().count(ItemInit.PLANT_ASH) == 0, "Wrong axis or dust transfer on placement");
        }

        w.setBlockState(middle, net);
        w.setBlockState(top, full);
        var storm = new AshWind.Weather(0, .4f, 1);
        var dusty = SurfaceClimate.ASH;
        w.setBlockState(top.up(), Blocks.GLASS.getDefaultState());
        DustNet.collectColumn(w, top, storm, dusty, () -> 0);
        c.assertTrue(w.getBlockState(middle) == net, "Collected under a roof");
        w.removeBlock(top.up(), false);
        w.setBlockState(base.west(), Blocks.STONE.getDefaultState());
        DustNet.collectColumn(w, top, storm, dusty, () -> 0);
        c.assertTrue(w.getBlockState(top) == full && w.getBlockState(middle).get(DustNet.DUST) == 1
                && w.getBlockState(base).get(DustNet.DUST) == 2, "Wall affected the wrong height");
        w.removeBlock(base.west(), false);
        int[] rolls = {0};
        DustNet.collectColumn(w, top, storm, dusty, () -> rolls[0]++ == 0 ? .9 : 0);
        c.assertTrue(rolls[0] == 2 && w.getBlockState(base).get(DustNet.DUST) == 3
                && w.getBlockState(middle).get(DustNet.DUST) == 1, "Expected one roll per unfilled panel");
        var hit = new BlockHitResult(Vec3d.ofCenter(middle), Direction.WEST, middle, false);
        w.getBlockState(middle).onUse(w, player, hit);
        c.assertTrue(player.getInventory().count(ItemInit.PLANT_ASH) == 1 && w.getBlockState(middle) == net
                && w.getBlockState(top) == full && w.getBlockState(base).get(DustNet.DUST) == 3,
                "Harvest did not stay on the selected panel");

        w.breakBlock(middle, true, player);
        c.assertTrue(w.isAir(middle) && w.isAir(top) && w.getBlockState(base).get(DustNet.DUST) == 3,
                "Unsupported panels stayed up or dragged the base down");
        w.removeBlock(base.down(), false);
        var loot = w.getEntitiesByClass(ItemEntity.class, new Box(base).union(new Box(top)), item -> true);
        c.assertTrue(w.isAir(base) && loot.stream().map(ItemEntity::getStack).filter(s -> s.isOf(ItemInit.DUST_NET))
                .mapToInt(ItemStack::getCount).sum() == 3 && loot.stream().map(ItemEntity::getStack)
                .filter(s -> s.isOf(ItemInit.PLANT_ASH)).mapToInt(ItemStack::getCount).sum() == 7,
                "Stack dismantling did not conserve the three nets and seven remaining handfuls of ash");
        c.complete();
    }
}
