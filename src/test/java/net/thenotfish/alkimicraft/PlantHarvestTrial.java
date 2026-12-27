package net.thenotfish.alkimicraft;

import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.Items;
import net.minecraft.state.property.Properties;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;
import net.thenotfish.alkimicraft.blocks.BrushBarrier;
import net.thenotfish.alkimicraft.blocks.PlantVitality;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;

public final class PlantHarvestTrial implements FabricGameTest {
    private static int count(List<ItemStack> loot, Item item) {
        return loot.stream().filter(stack -> stack.isOf(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static ItemStack only(TestContext c, BlockPos pos, BlockState state, Item expected) {
        var items = Block.getDroppedStacks(state, c.getWorld(), pos, null);
        c.assertTrue(items.size() == 1 && count(items, expected) == 1, state + " dropped " + items);
        return items.getFirst();
    }

    private static boolean plant(PlayerEntity player, ItemStack stack, BlockPos pos) {
        player.setStackInHand(Hand.MAIN_HAND, stack);
        var hit = new BlockHitResult(Vec3d.ofBottomCenter(pos), Direction.UP, pos.down(), false);
        return stack.useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND, hit)).isAccepted();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void transplantSaplings(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(2, 3, 2));
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var poplar = BlockInit.DESERT_POPLAR_SAPLING;
        w.setBlockState(p.down(), BlockInit.LOAMY_SAND.getDefaultState());
        c.assertTrue(plant(player, ItemInit.DESERT_POPLAR_SEEDS.getDefaultStack(), p)
                && w.getBlockState(p) == poplar.getDefaultState(), "Planting poplar skipped its seed stage");
        only(c, p, w.getBlockState(p), ItemInit.DESERT_POPLAR_SEEDS);
        c.assertTrue(poplar.getPickStack(w, p, w.getBlockState(p)).isOf(ItemInit.DESERT_POPLAR_SEEDS),
                "Picked a sapling before sprouting");
        for (int age = 1; age <= 7; age++) {
            var state = poplar.getDefaultState().with(Properties.AGE_7, age)
                    .with(Properties.STAGE, age == 7 ? 1 : 0).with(PlantVitality.STRESS, 3);
            w.setBlockState(p, state);
            var sapling = only(c, p, state, ItemInit.DESERT_POPLAR_SAPLING);
            c.assertTrue(poplar.getPickStack(w, p, state).isOf(ItemInit.DESERT_POPLAR_SAPLING), "Picked seed from sprout");
            w.removeBlock(p, false);
            w.setBlockState(p.down(), Blocks.SAND.getDefaultState());
            c.assertTrue(!plant(player, sapling, p) && sapling.getCount() == 1, "Moved sapling onto raw sand");
            w.setBlockState(p.down(), BlockInit.LOAMY_SAND.getDefaultState());
            c.assertTrue(plant(player, sapling, p) && sapling.isEmpty() && w.getBlockState(p) == state,
                    "Transplant lost growth or stress at age " + age);
        }
        w.removeBlock(p, false);
        c.assertTrue(plant(player, ItemInit.DESERT_POPLAR_SAPLING.getDefaultStack(), p)
                && w.getBlockState(p).get(Properties.AGE_7) == 1, "Default sapling turned into a seed");
        w.removeBlock(p, false);
        w.setBlockState(p.down(), Blocks.DIRT.getDefaultState());
        var laurel = BlockInit.STAR_LAUREL_SAPLING.getDefaultState()
                .with(Properties.STAGE, 1).with(PlantVitality.STRESS, 4);
        c.assertTrue(plant(player, only(c, p, laurel, ItemInit.STAR_LAUREL_SAPLING), p)
                && w.getBlockState(p) == laurel, "Laurel transplant reset growth or stress");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void mossAndSpores(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(2, 3, 2));
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var moss = BlockInit.CINDERMOSS.getDefaultState().with(BrushBarrier.GRID, true);
        for (var tool : List.of(ItemStack.EMPTY, Items.SHEARS.getDefaultStack())) {
            for (int age = 0; age <= 3; age++) {
                var loot = Block.getDroppedStacks(moss.with(Properties.AGE_3, age), w, p, null, player, tool);
                int spores = count(loot, ItemInit.CINDERMOSS);
                int material = age < 3 ? 0 : tool.isEmpty() ? 1 : 2;
                c.assertTrue(count(loot, ItemInit.BRUSH_BARRIER) == 1 && count(loot, ItemInit.MOSS) == material
                        && (age < 3 ? spores == 0 : spores == 1 || spores == 2), "Moss harvest " + age + " " + loot);
            }
        }
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void returnPlantingStock(TestContext c) {
        var p = c.getAbsolutePos(new BlockPos(2, 3, 2));
        only(c, p, BlockInit.JUJUBE_TOP.getDefaultState(), ItemInit.JUJUBE);
        only(c, p, BlockInit.STAR_LAUREL_SEEDLING.getDefaultState(), ItemInit.STAR_LAUREL_SEEDS);
        for (int age = 0; age < 5; age++)
            only(c, p, BlockInit.PENCIL_PLANT_TOP.getDefaultState().with(Properties.AGE_5, age), ItemInit.PENCIL_PLANT_SEEDS);
        for (int age = 0; age <= 5; age++) {
            var bush = BlockInit.SEA_BUCKTHORN.getDefaultState().with(Properties.AGE_5, age);
            var loot = Block.getDroppedStacks(bush, c.getWorld(), p, null);
            int fruit = count(loot, ItemInit.SEA_BUCKTHORN_FRUITS);
            int sticks = count(loot, Items.STICK);
            c.assertTrue((age < 2 ? sticks == 0 : sticks > 0)
                    && (age == 5 ? fruit >= 2 : fruit == (age < 2 ? 1 : 0)), "Buckthorn age " + age + " " + loot);
        }
        for (int age = 0; age <= 7; age++) {
            var copper = BlockInit.COPPER_ELSHOLTZIA.getDefaultState().with(Properties.AGE_7, age);
            var loot = Block.getDroppedStacks(copper, c.getWorld(), p, null);
            c.assertTrue(count(loot, ItemInit.COPPER_ELSHOLTZIA_SEEDS) >= 1
                    && count(loot, ItemInit.IRON_ROOT_GRASS_SEED) == 0
                    && count(loot, ItemInit.HERB) == (age == 7 ? 1 : 0), "Copper age " + age + " " + loot);
        }
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void reedRootsAndStalks(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(2, 3, 2));
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var stalk = BlockInit.BLOCK_REED.getDefaultState();
        w.setBlockState(p.down(2), Blocks.STONE.getDefaultState());
        for (var water : List.of(Blocks.WATER, BlockInit.TOXIC_SEWAGE)) {
            w.setBlockState(p.down(), Blocks.SAND.getDefaultState());
            w.setBlockState(p, water.getDefaultState());
            c.assertTrue(plant(player, ItemInit.REED_SEEDS.getDefaultStack(), p)
                    && w.getBlockState(p).isOf(BlockInit.BLOCK_REED), "Reed root refused " + water);
            only(c, p, w.getBlockState(p), ItemInit.REED_SEEDS);
            c.assertTrue(!plant(player, ItemInit.REED_SEEDS.getDefaultStack(), p.up())
                    && !player.getMainHandStack().isEmpty(), "Stacking seed on a reed created a stalk");
            w.setBlockState(p.up(), stalk);
            w.setBlockState(p.up(2), stalk);
            var harvest = Block.getDroppedStacks(stalk, w, p.up(2), null);
            int stems = count(harvest, ItemInit.REED);
            c.assertTrue(stems >= 1 && stems <= 3 && count(harvest, ItemInit.REED_SEEDS) <= 1, "Reed tip " + harvest);
            w.removeBlock(p.down(), false);
            c.assertTrue(w.getBlockState(p).isOf(water) && w.isAir(p.up()) && w.isAir(p.up(2)),
                    "Uprooting lost water or left a floating stalk in " + water);
        }
        c.complete();
    }
}
