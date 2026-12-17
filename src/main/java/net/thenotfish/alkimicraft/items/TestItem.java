package net.thenotfish.alkimicraft.items;

import java.util.List;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class TestItem extends Item {

    public TestItem(Settings settings) {
        super(settings);
    }

    public void appendTooltip(ItemStack stack, net.minecraft.item.Item.TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add((Text.translatable("item.alkimicraft.test_item.line1").formatted(Formatting.GREEN)));
    }
}
