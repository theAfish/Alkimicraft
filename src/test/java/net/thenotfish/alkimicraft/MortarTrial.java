package net.thenotfish.alkimicraft;

import java.util.Collections;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.GameMode;
import net.thenotfish.alkimicraft.blocks.GrindingTable;
import net.thenotfish.alkimicraft.blocks.entities.GrindingTableEntity;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;

final class MortarTrial {
    static void table(TestContext c) {
        var w = c.getWorld();
        var input = CraftingRecipeInput.create(2, 2, List.of(ItemInit.STONE_MORTAR.getDefaultStack(),
                Items.STICK.getDefaultStack(), Items.OAK_PLANKS.getDefaultStack(), ItemInit.DESERT_POPLAR_PLANKS.getDefaultStack()));
        var recipes = w.getRecipeManager().getAllMatches(RecipeType.CRAFTING, input, w);
        c.assertTrue(recipes.size() == 1 && recipes.getFirst().value().craft(input, w.getRegistryManager())
                .isOf(ItemInit.GRINDING_TABLE), "Grinding table upgrade failed");
        var pos = c.getAbsolutePos(new BlockPos(3, 3, 3));
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var stone = new ItemStack(ItemInit.PEBBLE, 64);
        w.setBlockState(pos, BlockInit.GRINDING_TABLE.getDefaultState());
        var table = (GrindingTableEntity) w.getBlockEntity(pos);
        c.assertTrue(table.canInsert(0, stone, Direction.UP) && !table.canInsert(1, stone, Direction.UP)
                && !table.canInsert(0, Items.STICK.getDefaultStack(), Direction.UP)
                && !table.canExtract(0, stone, Direction.DOWN), "Wrong hopper access");
        player.setStackInHand(Hand.MAIN_HAND, stone);
        use(player, pos, Hand.MAIN_HAND);
        c.assertTrue(stone.isEmpty() && table.getStack(0).getCount() == 48 && table.getStack(1).getCount() == 4,
                "Bad first quarter turn");
        use(player, pos, Hand.MAIN_HAND);
        c.assertTrue(table.feed().getCount() == 48, "Holding use sped up a running mill");
        var display = new GrindingTableEntity(pos, w.getBlockState(pos));
        display.read(table.toInitialChunkDataNbt(w.getRegistryManager()), w.getRegistryManager());
        c.assertTrue(display.feed().getCount() == 48 && display.tray().getCount() == 4, "Missing initial mill contents");
        var saved = table.createNbt(w.getRegistryManager());
        table.clear();
        display.read(table.toUpdatePacket().getNbt(), w.getRegistryManager());
        c.assertTrue(display.isEmpty(), "Stale display after emptying mill");
        table.read(saved, w.getRegistryManager());
        for (int i = 0; i < 5; i++) w.getBlockState(pos).scheduledTick(w, pos, w.random);
        var tray = table.getStack(1);
        c.assertTrue(table.getStack(0).isEmpty() && tray.isOf(Items.GRAVEL) && tray.getCount() == 16
                && table.canExtract(1, tray, Direction.DOWN) && w.getBlockState(pos).get(GrindingTable.PHASE) == 0,
                "Grinding lost material or did not stop");
        display.read(table.toUpdatePacket().getNbt(), w.getRegistryManager());
        c.assertTrue(display.feed().isEmpty() && display.tray().isOf(Items.GRAVEL) && display.tray().getCount() == 16,
                "Client display did not follow material through the mill");
        var gravel = new ItemStack(Items.GRAVEL, 6);
        c.assertTrue(table.canInsert(0, gravel, Direction.UP), "Gravel cannot reach the millstones");
        table.use(w, player, gravel, true);
        c.assertTrue(gravel.getCount() == 6 && table.feed().isEmpty(), "Blocked tray took new feed");
        table.setStack(0, new ItemStack(Items.GRAVEL, 19));
        c.assertTrue(!table.turn(w) && table.getStack(0).getCount() == 19, "Mixed outputs");
        var trayHit = new BlockHitResult(pos.toCenterPos().add(0, 0, -.425), Direction.UP, pos, false);
        w.getBlockState(pos).onUseWithItem(ItemStack.EMPTY, w, player, Hand.MAIN_HAND, trayHit);
        c.assertTrue(player.getInventory().count(Items.GRAVEL) == 16 && table.getStack(1).isEmpty(), "Empty tray");
        player.getInventory().selectedSlot = 2;
        use(player, pos, Hand.MAIN_HAND);
        for (int i = 0; i < 3; i++) w.getBlockState(pos).scheduledTick(w, pos, w.random);
        c.assertTrue(table.feed().getCount() == 3 && table.tray().isOf(Items.SAND) && table.tray().getCount() == 16,
                "One full turn must grind 16 gravel into 16 sand");
        w.getBlockState(pos).onUseWithItem(ItemStack.EMPTY, w, player, Hand.MAIN_HAND, trayHit);
        c.assertTrue(player.getInventory().count(Items.SAND) == 16 && table.tray().isEmpty(), "Cannot take the sand");
        table.setStack(1, new ItemStack(Items.SAND, 63));
        table.turn(w);
        table.turn(w);
        c.assertTrue(table.getStack(0).getCount() == 2 && table.getStack(1).getCount() == 64,
                "Full tray consumed excess input");
        w.removeBlock(pos, false);
        c.assertTrue(table.isEmpty(), "Dismantled table kept its contents");
        c.complete();
    }

    private static ItemActionResult use(PlayerEntity player, BlockPos pos, Hand hand) {
        var world = player.getWorld();
        var hit = new BlockHitResult(pos.toCenterPos(), Direction.UP, pos, false);
        return world.getBlockState(pos).onUseWithItem(player.getStackInHand(hand), world, player, hand, hit);
    }

    static void verify(TestContext c) {
        var world = c.getWorld();
        var input = CraftingRecipeInput.create(2, 2, Collections.nCopies(4, ItemInit.PEBBLE.getDefaultStack()));
        var matches = world.getRecipeManager().getAllMatches(RecipeType.CRAFTING, input, world);
        c.assertTrue(matches.size() == 1 && matches.getFirst().value().craft(input, world.getRegistryManager())
                .isOf(ItemInit.STONE_MORTAR), "Missing or ambiguous 2x2 mortar recipe");
        var pos = c.getAbsolutePos(new BlockPos(3, 3, 3));
        world.setBlockState(pos.down(), Blocks.STONE.getDefaultState());
        world.setBlockState(pos, BlockInit.STONE_MORTAR.getDefaultState());
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var inv = player.getInventory();
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(ItemInit.PEBBLE, 19));
        c.assertTrue(use(player, pos, Hand.MAIN_HAND).isAccepted() && inv.count(Items.GRAVEL) == 4
                && inv.count(ItemInit.PEBBLE) == 3, "Wrong mortar capacity or pebble cost");
        c.assertTrue(use(player, pos, Hand.MAIN_HAND).isAccepted() && inv.count(Items.GRAVEL) == 4
                && inv.count(ItemInit.PEBBLE) == 3, "A partial batch spent or placed pebbles");
        inv.clear();
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(ItemInit.PEBBLE, 4));
        use(player, pos, Hand.MAIN_HAND);
        use(player, pos, Hand.MAIN_HAND);
        c.assertTrue(player.getMainHandStack().isEmpty() && inv.count(Items.GRAVEL) == 1
                && inv.count(Items.SAND) == 0, "Holding use remilled the last gravel");
        inv.clear();
        player.setStackInHand(Hand.OFF_HAND, new ItemStack(Items.GRAVEL, 3));
        c.assertTrue(use(player, pos, Hand.MAIN_HAND) == ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION,
                "Empty main hand blocked grinding from the other hand");
        c.assertTrue(!use(player, pos, Hand.OFF_HAND).isAccepted() && inv.count(Items.SAND) == 0
                && player.getOffHandStack().getCount() == 3, "Mortar milled offhand gravel");
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.GRAVEL, 4));
        c.assertTrue(!use(player, pos, Hand.MAIN_HAND).isAccepted() && inv.count(Items.SAND) == 0
                && inv.count(Items.GRAVEL) == 7, "Mortar milled main-hand gravel");
        inv.clear();
        player.setStackInHand(Hand.OFF_HAND, new ItemStack(ItemInit.PEBBLE, 4));
        use(player, pos, Hand.OFF_HAND);
        use(player, pos, Hand.MAIN_HAND);
        c.assertTrue(player.getMainHandStack().isEmpty() && inv.count(Items.GRAVEL) == 1
                && inv.count(Items.SAND) == 0, "Offhand output was remilled by the main hand");
        for (int i = 0; i < inv.main.size(); i++) inv.setStack(i, new ItemStack(Items.STICK, 64));
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(ItemInit.PEBBLE, 8));
        use(player, pos, Hand.MAIN_HAND);
        c.assertTrue(inv.count(ItemInit.PEBBLE) == 8 && inv.count(Items.GRAVEL) == 0, "Full inventory consumed input");
        inv.setStack(1, new ItemStack(Items.GRAVEL, 63));
        use(player, pos, Hand.MAIN_HAND);
        c.assertTrue(inv.count(ItemInit.PEBBLE) == 4 && inv.count(Items.GRAVEL) == 64, "Mortar exceeded free space");
        var drops = Block.getDroppedStacks(world.getBlockState(pos), world, pos, null, player, ItemStack.EMPTY);
        c.assertTrue(drops.size() == 1 && drops.getFirst().isOf(ItemInit.STONE_MORTAR)
                && drops.getFirst().getCount() == 1, "Mortar lost on pickup");
        c.complete();
    }
}
