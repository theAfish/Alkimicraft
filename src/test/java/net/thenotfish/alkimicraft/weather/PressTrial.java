package net.thenotfish.alkimicraft.weather;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.thenotfish.alkimicraft.blocks.entities.PressEntity;
import net.thenotfish.alkimicraft.init.*;

public final class PressTrial {
    public static void click(PlayerEntity player, BlockPos p, Hand hand, boolean bottom) {
        var w = player.getWorld();
        var hit = new BlockHitResult(p.toCenterPos().add(0, bottom ? -.3 : .2, -.5), Direction.NORTH, p, false);
        w.getBlockState(p).onUseWithItem(player.getStackInHand(hand), w, player, hand, hit);
    }

    public static void cycle(PlayerEntity player, BlockPos p) {
        var w = player.getWorld();
        w.setBlockState(p, BlockInit.PRESS.getDefaultState());
        var inv = player.getInventory();
        int slot = inv.getSlotWithStack(ItemInit.WET_PLUME_FIBER.getDefaultStack());
        if (slot < 0) throw new AssertionError("No wet fiber");
        var wet = inv.removeStack(slot, 1);
        if (!player.getMainHandStack().isEmpty()) throw new AssertionError("Test hand occupied");
        click(player, p, Hand.OFF_HAND, true);
        player.setStackInHand(Hand.MAIN_HAND, wet);
        click(player, p, Hand.MAIN_HAND, false);
        var press = (PressEntity) w.getBlockEntity(p);
        press.finish();
        press.finish();
        click(player, p, Hand.OFF_HAND, true);
        if (player.getMainHandStack().isEmpty()) click(player, p, Hand.MAIN_HAND, false);
        var out = player.getMainHandStack();
        player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
        inv.offerOrDrop(out);
    }
}
