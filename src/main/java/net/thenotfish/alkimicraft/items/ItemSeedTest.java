package net.thenotfish.alkimicraft.items;

import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.item.AliasedBlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class ItemSeedTest extends AliasedBlockItem {

    public ItemSeedTest(Block block,Item.Settings settings) {
        super(block, settings);
    }

    public void appendTooltip(ItemStack stack, net.minecraft.item.Item.TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add((Text.translatable("item.alkimicraft.test_seeds.line1").formatted(Formatting.GREEN)));
    }
}
