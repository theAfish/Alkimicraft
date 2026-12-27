package net.thenotfish.alkimicraft.init;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.cauldron.CauldronBehavior;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsage;
import net.minecraft.item.Items;
import net.minecraft.potion.Potions;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.thenotfish.alkimicraft.blocks.AbstractWoodenBarrel;
import net.thenotfish.alkimicraft.blocks.LeveledBarrel;

import static net.thenotfish.alkimicraft.init.BlockInit.EMPTY_BARREL_BEHAVIOR;
import static net.thenotfish.alkimicraft.init.BlockInit.SEWAGE_BARREL_BEHAVIOR;
import static net.thenotfish.alkimicraft.init.BlockInit.WATER_BARREL_BEHAVIOR;

/** Vanilla cauldron hooks and the corresponding wooden barrel exchanges. */
final class BarrelInteractions {
    private BarrelInteractions() {}

    static void register() {
        CauldronBehavior.WATER_CAULDRON_BEHAVIOR.map().put(ItemInit.WOODEN_BUCKET,
                (state, world, pos, player, hand, stack) -> CauldronBehavior.emptyCauldron(
                        state, world, pos, player, hand, stack, new ItemStack(ItemInit.WATER_WOODEN_BUCKET),
                        s -> s.get(Properties.LEVEL_3) == 3, SoundEvents.ITEM_BUCKET_FILL));
        CauldronBehavior.EMPTY_CAULDRON_BEHAVIOR.map().put(ItemInit.WATER_WOODEN_BUCKET,
                pourWoodenBucket(Blocks.WATER_CAULDRON));

        EMPTY_BARREL_BEHAVIOR.put(Items.WATER_BUCKET, BlockInit.BARREL_FILL_WITH_WATER);
        EMPTY_BARREL_BEHAVIOR.put(ItemInit.WATER_WOODEN_BUCKET, pourWoodenBucket(BlockInit.WOODEN_BARREL_WATER));
        EMPTY_BARREL_BEHAVIOR.put(Items.POTION, BarrelInteractions::pourBottle);
        SEWAGE_BARREL_BEHAVIOR.put(ItemInit.WOODEN_BUCKET, takeBucket(ItemInit.SEWAGE_WOODEN_BUCKET));
        SEWAGE_BARREL_BEHAVIOR.put(Items.BUCKET, takeBucket(ItemInit.TOXIC_SEWAGE_BUCKET));
        WATER_BARREL_BEHAVIOR.put(ItemInit.WOODEN_BUCKET, takeBucket(ItemInit.WATER_WOODEN_BUCKET));
        WATER_BARREL_BEHAVIOR.put(Items.BUCKET, takeBucket(Items.WATER_BUCKET));
        WATER_BARREL_BEHAVIOR.put(Items.GLASS_BOTTLE, BarrelInteractions::takeBottle);
        WATER_BARREL_BEHAVIOR.put(Items.POTION, BarrelInteractions::pourBottle);
    }

    private static CauldronBehavior pourWoodenBucket(Block filled) {
        return (state, world, pos, player, hand, stack) -> {
            if (!world.isClient) {
                var item = stack.getItem();
                player.setStackInHand(hand, ItemUsage.exchangeStack(stack, player, new ItemStack(ItemInit.WOODEN_BUCKET)));
                player.incrementStat(Stats.FILL_CAULDRON);
                player.incrementStat(Stats.USED.getOrCreateStat(item));
                world.setBlockState(pos, filled.getDefaultState().with(Properties.LEVEL_3, 3));
                world.playSound(null, pos, SoundEvents.ITEM_BUCKET_EMPTY, SoundCategory.BLOCKS, 1, 1);
                world.emitGameEvent(null, GameEvent.FLUID_PLACE, pos);
            }
            return ItemActionResult.success(world.isClient);
        };
    }

    private static CauldronBehavior takeBucket(Item filled) {
        return (state, world, pos, player, hand, stack) -> {
            if (state.get(LeveledBarrel.LEVEL) != 3) return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (!world.isClient) {
                withdraw(player, hand, stack, new ItemStack(filled));
                world.setBlockState(pos, BlockInit.WOODEN_BARREL.getDefaultState());
                world.playSound(null, pos, SoundEvents.ITEM_BUCKET_FILL, SoundCategory.BLOCKS, 1, 1);
                world.emitGameEvent(null, GameEvent.FLUID_PICKUP, pos);
            }
            return ItemActionResult.success(world.isClient);
        };
    }

    private static ItemActionResult takeBottle(BlockState state, World world, BlockPos pos,
                                               PlayerEntity player, Hand hand, ItemStack stack) {
        if (!world.isClient) {
            withdraw(player, hand, stack, PotionContentsComponent.createStack(Items.POTION, Potions.WATER));
            LeveledBarrel.decrementFluidLevel(state, world, pos);
            world.playSound(null, pos, SoundEvents.ITEM_BOTTLE_FILL, SoundCategory.BLOCKS, 1, 1);
            world.emitGameEvent(null, GameEvent.FLUID_PICKUP, pos);
        }
        return ItemActionResult.success(world.isClient);
    }

    private static void withdraw(PlayerEntity player, Hand hand, ItemStack stack, ItemStack filled) {
        var item = stack.getItem();
        player.setStackInHand(hand, ItemUsage.exchangeStack(stack, player, filled));
        player.incrementStat(Stats.USE_CAULDRON);
        player.incrementStat(Stats.USED.getOrCreateStat(item));
    }

    private static ItemActionResult pourBottle(BlockState state, World world, BlockPos pos,
                                               PlayerEntity player, Hand hand, ItemStack stack) {
        int level = AbstractWoodenBarrel.getLevel(state);
        if (level == 3 || !stack.getOrDefault(DataComponentTypes.POTION_CONTENTS, PotionContentsComponent.DEFAULT)
                .matches(Potions.WATER)) return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        if (!world.isClient) {
            var item = stack.getItem();
            player.setStackInHand(hand, ItemUsage.exchangeStack(stack, player, new ItemStack(Items.GLASS_BOTTLE)));
            player.incrementStat(Stats.USE_CAULDRON);
            // Preserve the existing statistic timing when topping up a partial barrel.
            player.incrementStat(Stats.USED.getOrCreateStat(level == 0 ? item : stack.getItem()));
            var next = level == 0 ? BlockInit.WOODEN_BARREL_WATER.getDefaultState() : state.cycle(LeveledBarrel.LEVEL);
            world.setBlockState(pos, next);
            world.playSound(null, pos, SoundEvents.ITEM_BOTTLE_EMPTY, SoundCategory.BLOCKS, 1, 1);
            world.emitGameEvent(null, GameEvent.FLUID_PLACE, pos);
        }
        return ItemActionResult.success(world.isClient);
    }
}
