package net.thenotfish.alkimicraft.blocks;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.thenotfish.alkimicraft.init.ItemInit;

/** Both hand tools use the same material ratios. A partial measure stays in the input. */
public record Grinding(int cost, Item product) {
    private static final Grinding CRUSH = new Grinding(4, Items.GRAVEL);
    private static final Grinding MILL = new Grinding(1, Items.SAND);

    public static Grinding match(ItemStack stack) {
        if (stack.isOf(ItemInit.PEBBLE)) return CRUSH;
        if (stack.isOf(Items.GRAVEL)) return MILL;
        return null;
    }

    public int batches(ItemStack stack) { return Math.min(4, stack.getCount() / cost); }
}
