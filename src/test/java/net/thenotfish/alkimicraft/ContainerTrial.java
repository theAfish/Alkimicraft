package net.thenotfish.alkimicraft;

import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.potion.Potions;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.state.property.Properties;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.GameMode;
import net.thenotfish.alkimicraft.blocks.AbstractWoodenBarrel;
import net.thenotfish.alkimicraft.blocks.entities.TipiFireEntity;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.init.RecipeInit;
import net.thenotfish.alkimicraft.recipes.PressRecipe;

final class ContainerTrial {
    private static ItemActionResult use(PlayerEntity player, BlockPos pos, ItemStack held) {
        var world = player.getWorld();
        player.setStackInHand(Hand.MAIN_HAND, held);
        var hit = new BlockHitResult(pos.toCenterPos(), Direction.UP, pos, false);
        return world.getBlockState(pos).onUseWithItem(held, world, player, Hand.MAIN_HAND, hit);
    }

    static void verify(TestContext context) {
        var world = context.getWorld();
        var pos = context.getAbsolutePos(new BlockPos(2, 3, 2));
        var player = context.createMockPlayer(GameMode.SURVIVAL);
        checkCauldron(context, player, pos);
        var empty = BlockInit.WOODEN_BARREL.getDefaultState();
        var water = BlockInit.WOODEN_BARREL_WATER;
        var sewage = BlockInit.WOODEN_BARREL_SEWAGE;
        for (var barrel : List.of(water, sewage)) {
            for (var bucket : List.of(Items.BUCKET, ItemInit.WOODEN_BUCKET)) {
                var partial = barrel.getDefaultState().with(Properties.LEVEL_3, 2);
                world.setBlockState(pos, partial);
                use(player, pos, bucket.getDefaultStack());
                context.assertTrue(world.getBlockState(pos) == partial && player.getMainHandStack().isOf(bucket),
                        "Partial barrel filled a bucket");
                world.setBlockState(pos, partial.with(Properties.LEVEL_3, 3));
                use(player, pos, bucket.getDefaultStack());
                var filled = bucket == Items.BUCKET
                        ? (barrel == water ? Items.WATER_BUCKET : ItemInit.TOXIC_SEWAGE_BUCKET)
                        : (barrel == water ? ItemInit.WATER_WOODEN_BUCKET : ItemInit.SEWAGE_WOODEN_BUCKET);
                context.assertTrue(player.getMainHandStack().isOf(filled) && world.getBlockState(pos) == empty,
                        "Incorrect full bucket exchange");
            }
        }
        use(player, pos, Items.WATER_BUCKET.getDefaultStack());
        context.assertTrue(player.getMainHandStack().isOf(Items.BUCKET)
                && world.getBlockState(pos) == water.getDefaultState().with(Properties.LEVEL_3, 3),
                "Water bucket did not fill barrel");
        world.setBlockState(pos, empty);
        use(player, pos, ItemInit.WATER_WOODEN_BUCKET.getDefaultStack());
        context.assertTrue(player.getMainHandStack().isOf(ItemInit.WOODEN_BUCKET)
                && AbstractWoodenBarrel.getLevel(world.getBlockState(pos)) == 3, "Wooden bucket did not fill barrel");
        for (int level = 2; level >= 0; level--) {
            use(player, pos, Items.GLASS_BOTTLE.getDefaultStack());
            context.assertTrue(player.getMainHandStack().getOrDefault(DataComponentTypes.POTION_CONTENTS,
                    PotionContentsComponent.DEFAULT).matches(Potions.WATER)
                    && AbstractWoodenBarrel.getLevel(world.getBlockState(pos)) == level, "Wrong bottle withdrawal");
        }
        use(player, pos, PotionContentsComponent.createStack(Items.POTION, Potions.AWKWARD));
        context.assertTrue(world.getBlockState(pos) == empty && player.getMainHandStack().isOf(Items.POTION),
                "Non-water potion filled barrel");
        for (int level = 1; level <= 3; level++) {
            use(player, pos, PotionContentsComponent.createStack(Items.POTION, Potions.WATER));
            context.assertTrue(player.getMainHandStack().isOf(Items.GLASS_BOTTLE)
                    && AbstractWoodenBarrel.getLevel(world.getBlockState(pos)) == level, "Wrong bottle deposit");
        }
        use(player, pos, PotionContentsComponent.createStack(Items.POTION, Potions.WATER));
        context.assertTrue(player.getMainHandStack().isOf(Items.POTION)
                && AbstractWoodenBarrel.getLevel(world.getBlockState(pos)) == 3, "Overfilled barrel");
        context.complete();
    }

    private static void checkCauldron(TestContext context, PlayerEntity player, BlockPos pos) {
        var world = context.getWorld();
        var empty = Blocks.CAULDRON.getDefaultState();
        var partial = Blocks.WATER_CAULDRON.getDefaultState().with(Properties.LEVEL_3, 2);
        world.setBlockState(pos, partial);
        use(player, pos, ItemInit.WOODEN_BUCKET.getDefaultStack());
        context.assertTrue(world.getBlockState(pos) == partial && player.getMainHandStack().isOf(ItemInit.WOODEN_BUCKET),
                "Partial cauldron filled a wooden bucket");
        world.setBlockState(pos, empty);
        use(player, pos, ItemInit.WATER_WOODEN_BUCKET.getDefaultStack());
        context.assertTrue(world.getBlockState(pos) == partial.with(Properties.LEVEL_3, 3)
                && player.getMainHandStack().isOf(ItemInit.WOODEN_BUCKET), "Wooden bucket did not fill cauldron");
        use(player, pos, ItemInit.WOODEN_BUCKET.getDefaultStack());
        context.assertTrue(world.getBlockState(pos) == empty && player.getMainHandStack().isOf(ItemInit.WATER_WOODEN_BUCKET),
                "Cauldron did not refill wooden bucket");
    }

    static void fire(TestContext context) {
        var world = context.getWorld();
        var pos = context.getAbsolutePos(new BlockPos(2, 3, 2));
        world.setBlockState(pos.down(), Blocks.STONE.getDefaultState());
        world.setBlockState(pos, BlockInit.TIPI_FIRE.getDefaultState());
        var fire = (TipiFireEntity) world.getBlockEntity(pos);
        var player = context.createMockPlayer(GameMode.SURVIVAL);
        for (var item : List.of(Items.POTATO, Items.STICK)) {
            var stack = new ItemStack(item, 5);
            for (int i = 0; i < 4; i++) {
                var result = use(player, pos, stack);
                int slot = item == Items.POTATO ? i : i + 4;
                context.assertTrue(result == ItemActionResult.SUCCESS && stack.getCount() == 4 - i
                        && fire.getItemsBeingCooked().get(slot).isOf(item), "Wrong food or fuel slot");
            }
            context.assertTrue(use(player, pos, stack) == ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                    && stack.getCount() == 1, "Full fire consumed another item");
        }
        context.complete();
    }

    static void pressing(TestContext context) {
        var world = context.getWorld();
        var input = new SingleStackRecipeInput(ItemInit.WET_PLUME_FIBER.getDefaultStack());
        var entry = world.getRecipeManager().getFirstMatch(RecipeInit.PRESS, input, world).orElseThrow();
        var codec = PressRecipe.SERIALIZER.packetCodec();
        var buffer = new RegistryByteBuf(Unpooled.buffer(), world.getRegistryManager());
        try {
            codec.encode(buffer, entry.value());
            var recipe = codec.decode(buffer);
            var output = recipe.craft(input, world.getRegistryManager());
            context.assertTrue(!buffer.isReadable() && recipe.matches(input, world) && recipe.units() == 1
                    && recipe.liquid().equals(AlkimiCraft.id("greywater")) && output.isOf(ItemInit.PLUME_FIBER),
                    "Wrong press packet contents");
            output.decrement(1);
            context.assertTrue(recipe.residue().getCount() == 1, "Craft consumed the recipe template");
        } finally {
            buffer.release();
        }
        context.complete();
    }
}
