package net.thenotfish.alkimicraft.items;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.thenotfish.alkimicraft.init.ItemInit;

/** Greywater portions retain the legacy item id and amount component for old worlds. */
public final class DewBowl extends Item {
    public static final int CAPACITY = 16;

    public DewBowl() {
        super(new Settings().maxCount(1));
    }

    // Empty vessels are vanilla. The old bowl id now represents only the contents.
    public static boolean filled(ItemStack stack) {
        return stack.isOf(ItemInit.DEW_BOWL) || stack.isOf(ItemInit.GREYWATER_BOTTLE);
    }

    public static boolean accepts(ItemStack stack) {
        return filled(stack) || stack.isOf(Items.BOWL) || stack.isOf(Items.GLASS_BOTTLE);
    }

    public static boolean isBottle(ItemStack stack) {
        return stack.isOf(Items.GLASS_BOTTLE) || stack.isOf(ItemInit.GREYWATER_BOTTLE);
    }

    public static int amount(ItemStack stack) {
        if (!filled(stack)) return 0;
        return Math.clamp(stack.getOrDefault(DataComponentTypes.CUSTOM_MODEL_DATA,
                CustomModelDataComponent.DEFAULT).value(), 0, CAPACITY);
    }

    public static ItemStack withAmount(ItemStack stack, int drops) {
        if (drops < 0 || drops > CAPACITY) throw new IllegalArgumentException("Invalid dew amount");
        if (!accepts(stack)) throw new IllegalArgumentException("Unsupported vessel");
        boolean glass = isBottle(stack);
        Item target = drops == 0 ? (glass ? Items.GLASS_BOTTLE : Items.BOWL)
                : (glass ? ItemInit.GREYWATER_BOTTLE : ItemInit.DEW_BOWL);
        var result = stack.copyComponentsToNewStack(target, 1);
        if (drops == 0) result.remove(DataComponentTypes.CUSTOM_MODEL_DATA);
        else result.set(DataComponentTypes.CUSTOM_MODEL_DATA, new CustomModelDataComponent(drops));
        return result;
    }

    @Override public Text getName(ItemStack stack) {
        return Text.translatable(getTranslationKey(), amount(stack), CAPACITY);
    }

    @Override public boolean isItemBarVisible(ItemStack stack) { return amount(stack) > 0; }
    @Override public int getItemBarStep(ItemStack stack) { return Math.max(1, Math.round(13f * amount(stack) / CAPACITY)); }
    @Override public int getItemBarColor(ItemStack stack) { return 0x79BBD1; }
}
