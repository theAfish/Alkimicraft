package net.thenotfish.alkimicraft.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.thenotfish.alkimicraft.init.BlockInit;

public abstract class PoplarSoilBlock extends Block {
    protected PoplarSoilBlock(Settings settings) {
        super(settings);
    }

    @Override
    public ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!stack.isIn(ItemTags.HOES)) return Burial.strip(stack, state, world, pos, player, hand, hit);
        var cleanSoil = BlockInit.LOAMY_SAND.getDefaultState();
        if (state == cleanSoil || LoamySandBlock.exposed(state) || world.getBlockState(pos) != state || !player.canModifyBlocks()
                || !world.canPlayerModifyAt(player, pos)) {
            return super.onUseWithItem(stack, state, world, pos, player, hand, hit);
        }
        if (!world.isClient && world.setBlockState(pos, cleanSoil, NOTIFY_ALL)) {
            world.playSound(null, pos, SoundEvents.ITEM_HOE_TILL, SoundCategory.BLOCKS, 1.0F, 1.0F);
            world.emitGameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Emitter.of(player, cleanSoil));
            stack.damage(1, player, LivingEntity.getSlotForHand(hand));
        }
        return ItemActionResult.success(world.isClient);
    }
}
