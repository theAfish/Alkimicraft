package net.thenotfish.alkimicraft.items;

import java.util.List;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import net.thenotfish.alkimicraft.AlkimiCraft;

public class TheDryTeleporter extends Item {
    public TheDryTeleporter(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack itemStack = player.getStackInHand(hand);
        if (world.getRegistryKey() != World.OVERWORLD) return TypedActionResult.fail(itemStack);
        if (player instanceof net.minecraft.server.network.ServerPlayerEntity serverPlayer) {
            if (!AlkimiCraft.teleport(serverPlayer, serverPlayer.getServer().getWorld(AlkimiCraft.WORLD_KEY))) {
                return TypedActionResult.fail(itemStack);
            }
            ItemStack guide = net.thenotfish.alkimicraft.init.ItemInit.PLANT_GUIDE.getDefaultStack();
            if (itemStack.getCount() == 1) {
                player.setStackInHand(hand, guide);
                return TypedActionResult.success(guide, false);
            }
            itemStack.decrementUnlessCreative(1, player);
            player.getInventory().offerOrDrop(guide);
        }
        return TypedActionResult.success(itemStack, world.isClient());
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("the_dry_teleporter.tooltip1").formatted(Formatting.RED));
        tooltip.add(Text.translatable("the_dry_teleporter.tooltip2"));
        tooltip.add(Text.translatable("the_dry_teleporter.tooltip21"));
        tooltip.add(Text.translatable("the_dry_teleporter.tooltip22"));
        tooltip.add(Text.translatable("the_dry_teleporter.tooltip23"));
        tooltip.add(Text.translatable("the_dry_teleporter.tooltip24"));
        tooltip.add(Text.translatable("guide.alkimicraft.convert").formatted(Formatting.GREEN));
        tooltip.add(Text.translatable("the_dry_teleporter.tooltip3").formatted(Formatting.DARK_RED));
        tooltip.add(Text.translatable("the_dry_teleporter.tooltip31").formatted(Formatting.DARK_RED));
        tooltip.add(Text.translatable("the_dry_teleporter.tooltip32").formatted(Formatting.DARK_RED));
        tooltip.add(Text.translatable("the_dry_teleporter.tooltip33").formatted(Formatting.DARK_RED));
    }
}
