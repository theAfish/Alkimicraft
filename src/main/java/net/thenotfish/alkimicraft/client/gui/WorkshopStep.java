package net.thenotfish.alkimicraft.client.gui;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.potion.Potions;
import net.minecraft.text.Text;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.items.DewBowl;

import java.util.Locale;

import static net.thenotfish.alkimicraft.client.gui.WorkshopLesson.label;
import static net.thenotfish.alkimicraft.glass.Glassworks.*;

/** Each plate shows either a synced crafting recipe or a sequence of tool and material samples. */
enum WorkshopStep {
    SIEVE("sieve"),
    STAND("winnower"),
    NET("dust_net"),
    SHAKE(new ItemStack(ItemInit.ASH, 16), sample(ItemInit.SIEVE), sample(ItemInit.PEBBLE)),
    CATCH(sample(ItemInit.PLUME_FIBER), sample(ItemInit.DUST_NET), sample(ItemInit.FINE_EARTH)),
    CLAY(new ItemStack(ItemInit.FINE_EARTH, 4), sample(ItemInit.WOODEN_BARREL), sample(Items.CLAY_BALL)),

    PLAN(sample(GLASS_KILN), sample(ANNEALING_CHAMBER), sample(KILN_CROWN)),
    BED(new ItemStack(Items.COBBLESTONE, 9), new ItemStack(KILN_BRICKS, 16)),
    WALL("kiln_bricks"),
    MOUTH("glass_kiln"),
    CHAMBER("annealing_chamber"),
    ROOF("kiln_crown"),
    FIRE(sample(Items.CHARCOAL), sample(ItemInit.FIRE_PLOUGH), sample(GLASS_KILN)),

    CERAMIC("unfired_blowpipe"),
    ANVIL("stone_anvil"),
    HAMMER("stone_hammer"),
    HEAT(sample(Items.IRON_INGOT), sample(GLASS_KILN), hot(HOT_IRON, 0)),
    STRIKE(hot(HOT_IRON, 0), sample(STONE_HAMMER), sample(IRON_BLOWPIPE)),

    BATCH("wood_ash_glass"),
    MELT(sample(GLASS_BATCH), sample(GLASS_KILN), hot(IRON_BLOWPIPE, 1)),
    GATHER(sample(IRON_BLOWPIPE), hot(IRON_BLOWPIPE, 1)),
    BUBBLE(hot(IRON_BLOWPIPE, 1), hot(IRON_BLOWPIPE, 2), hot(IRON_BLOWPIPE, 3)),
    COOL(hot(IRON_BLOWPIPE, 3), sample(ANNEALING_CHAMBER), sample(ROUND_FLASK)),

    BEND(sample(ROUND_FLASK), sample(GLASS_KILN), sample(RETORT)),
    BATH("sand_bath"),
    ALIGN(sample(RETORT), sample(ROUND_FLASK)),
    FILL(new ItemStack(ItemInit.WET_PLUME_FIBER, 16), sample(ItemInit.PLUME_PRESS),
            DewBowl.withAmount(sample(Items.BOWL), DewBowl.CAPACITY)),
    WATER(sample(DISTILLED_FLASK), sample(Items.GLASS_BOTTLE), water()),

    DISH("evaporating_dish"),
    BOIL(sample(ItemInit.PLANT_ASH), water(), sample(EVAPORATING_DISH)),
    CRYSTALS(sample(EVAPORATING_DISH), sample(POTASH)),
    FLUX("glass_batch");

    final String recipe;
    final ItemStack[] samples;
    private final String key = name().toLowerCase(Locale.ROOT);

    WorkshopStep(String recipe) {
        this.recipe = recipe;
        this.samples = new ItemStack[0];
    }

    WorkshopStep(ItemStack... samples) {
        this.recipe = null;
        this.samples = samples;
    }

    Text title() { return label(key + ".title"); }
    Text body() { return label(key + ".body"); }

    private static ItemStack sample(ItemConvertible item) { return new ItemStack(item); }
    private static ItemStack water() { return PotionContentsComponent.createStack(Items.POTION, Potions.WATER); }

    // Isolated display stacks drive the very same model predicates as a fresh workpiece.
    private static ItemStack hot(ItemConvertible item, int gather) {
        var stack = sample(item);
        NbtComponent.set(DataComponentTypes.CUSTOM_DATA, stack, nbt -> {
            nbt.putLong("HotUntil", Long.MAX_VALUE);
            if (gather > 0) nbt.putInt("Gather", gather);
        });
        return stack;
    }
}
