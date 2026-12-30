package net.thenotfish.alkimicraft.blocks;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.thenotfish.alkimicraft.init.ItemInit;

/** A pestle breaks pebbles. Only the millstones can grind gravel into sand. */
public record Grinding(int cost, Item product) {
    private static final Grinding CRUSH = new Grinding(4, Items.GRAVEL);
    private static final Grinding MILL = new Grinding(1, Items.SAND);

    public static Grinding forMortar(ItemStack stack) {
        return stack.isOf(ItemInit.PEBBLE) ? CRUSH : null;
    }

    public static Grinding forTable(ItemStack stack) {
        return stack.isOf(Items.GRAVEL) ? MILL : forMortar(stack);
    }

    public int batches(ItemStack stack) { return Math.min(4, stack.getCount() / cost); }
}
