package net.thenotfish.alkimicraft.glass;

import java.util.Arrays;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.GameMode;
import net.thenotfish.alkimicraft.init.ItemInit;

import static net.thenotfish.alkimicraft.glass.Glassworks.*;
import static net.thenotfish.alkimicraft.glass.StoneAnvil.STAGE;

public final class StoneAnvilTrial implements FabricGameTest {
    private static void recipe(TestContext c, Item result, Item... ingredients) {
        var w = c.getWorld();
        var grid = CraftingRecipeInput.create(2, 2, Arrays.stream(ingredients).map(Item::getDefaultStack).toList());
        var matches = w.getRecipeManager().getAllMatches(RecipeType.CRAFTING, grid, w);
        c.assertTrue(matches.size() == 1 && matches.getFirst().value().craft(grid, w.getRegistryManager()).isOf(result),
                "Missing or ambiguous recipe for " + result);
    }

    private static void use(ServerWorld w, BlockPos p, PlayerEntity player) {
        var hit = new BlockHitResult(p.toCenterPos(), Direction.UP, p, false);
        var stack = player.getMainHandStack();
        var state = w.getBlockState(p);
        if (stack.isEmpty()) state.onUse(w, player, hit);
        else state.onUseWithItem(stack, w, player, Hand.MAIN_HAND, hit);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void forgePipe(TestContext c) {
        recipe(c, STONE_HAMMER, ItemInit.PEBBLE, ItemInit.PEBBLE, Items.STICK, Items.STRING);
        recipe(c, STONE_ANVIL.asItem(), Items.COBBLESTONE, Items.COBBLESTONE, Items.OAK_PLANKS, Items.SPRUCE_PLANKS);
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(3, 4, 3));
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var inventory = player.getInventory();
        var empty = STONE_ANVIL.getDefaultState().rotate(BlockRotation.CLOCKWISE_90);
        w.setBlockState(p, empty);
        player.setStackInHand(Hand.MAIN_HAND, Items.IRON_INGOT.getDefaultStack());
        use(w, p, player);
        c.assertTrue(w.getBlockState(p) == empty && inventory.count(Items.IRON_INGOT) == 1, "Cold iron was accepted");
        player.setStackInHand(Hand.MAIN_HAND, HOT_IRON.getDefaultStack());
        use(w, p, player);
        c.assertTrue(w.getBlockState(p) == empty && inventory.count(HOT_IRON) == 1, "An unheated billet was accepted");
        player.setStackInHand(Hand.MAIN_HAND, Glassworks.hotIron(w));
        use(w, p, player);
        use(w, p, player);
        c.assertTrue(w.getBlockState(p) == empty.with(STAGE, 1) && inventory.isEmpty(), "Load or accidental refund");
        var hammer = STONE_HAMMER.getDefaultStack();
        player.setStackInHand(Hand.MAIN_HAND, hammer);
        for (int i = 1; i <= 3; i++) {
            use(w, p, player);
            c.assertTrue(w.getBlockState(p) == empty.with(STAGE, i + 1) && hammer.getDamage() == i, "Strike " + i);
        }
        use(w, p, player);
        c.assertTrue(hammer.getDamage() == 3 && inventory.count(IRON_BLOWPIPE) == 0, "Extra stroke or early payment");
        inventory.selectedSlot = 2;
        var stale = w.getBlockState(p);
        use(w, p, player);
        inventory.selectedSlot = 3;
        stale.onUse(w, player, new BlockHitResult(p.toCenterPos(), Direction.UP, p, false));
        c.assertTrue(w.getBlockState(p) == empty && inventory.count(IRON_BLOWPIPE) == 1, "Duplicate pipe or orientation lost");
        player.setStackInHand(Hand.MAIN_HAND, Glassworks.hotIron(w));
        use(w, p, player);
        inventory.selectedSlot = 0;
        use(w, p, player);
        inventory.selectedSlot = 3;
        player.setSneaking(true);
        use(w, p, player);
        c.assertTrue(w.getBlockState(p) == empty && inventory.count(Items.IRON_INGOT) == 1
                && inventory.count(IRON_BLOWPIPE) == 1, "Interrupted work did not recover one ingot");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void recoverWorkpiece(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(3, 6, 3));
        var empty = STONE_ANVIL.getDefaultState();
        var drops = Block.getDroppedStacks(empty, w, p, null);
        c.assertTrue(drops.size() == 1 && drops.getFirst().isOf(STONE_ANVIL.asItem()), "Stone anvil drop");
        for (int stage = 0; stage <= StoneAnvil.FINISHED; stage++) {
            w.setBlockState(p, empty.with(STAGE, stage));
            w.removeBlock(p, false);
        }
        var entities = w.getEntitiesByClass(ItemEntity.class, new Box(p).expand(1), e -> true);
        c.assertTrue(entities.size() == 4
                && entities.stream().filter(e -> e.getStack().isOf(IRON_BLOWPIPE)).count() == 1
                && entities.stream().filter(e -> e.getStack().isOf(Items.IRON_INGOT)).count() == 3,
                "Lost work or duplicated iron on dismantling");
        c.complete();
    }
}
