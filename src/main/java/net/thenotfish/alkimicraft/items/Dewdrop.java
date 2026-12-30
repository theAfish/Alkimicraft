package net.thenotfish.alkimicraft.items;

import java.util.List;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Direction;
import net.minecraft.world.event.GameEvent;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.water.SoilMoisture;
import net.thenotfish.alkimicraft.weather.DryClimate;

/** Portable irrigation after the first rain and reed bed. */
public final class Dewdrop extends Item {
    public Dewdrop() { super(new Settings()); }

    @Override public ActionResult useOnBlock(ItemUsageContext context) {
        var player = context.getPlayer();
        if (player == null || context.getWorld().getRegistryKey() != AlkimiCraft.WORLD_KEY) return ActionResult.PASS;
        var pos = context.getBlockPos().up();
        var stack = context.getStack();
        if (context.getWorld() instanceof ServerWorld world) {
            if (stack.getCount() < 4 || context.getSide() != Direction.UP || !DryClimate.basin(world, pos)) {
                return ActionResult.FAIL;
            }
            if (!world.canPlayerModifyAt(player, pos) || !player.canPlaceOn(pos, Direction.UP, stack)
                    || !world.getWorldBorder().contains(pos)) return ActionResult.FAIL;
            var pour = SoilMoisture.pour(world, pos.down(), false);
            if (pour == SoilMoisture.Pour.BLOCKED || pour == SoilMoisture.Pour.PASS
                    && !world.setBlockState(pos, Blocks.WATER.getDefaultState())) return ActionResult.FAIL;
            stack.decrementUnlessCreative(4, player);
            world.emitGameEvent(player, GameEvent.FLUID_PLACE, pos);
        }
        return ActionResult.success(context.getWorld().isClient());
    }

    @Override public void appendTooltip(ItemStack stack, TooltipContext ctx, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("ashplant.dew.tooltip"));
    }
}
