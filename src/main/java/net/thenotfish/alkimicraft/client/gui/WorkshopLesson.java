package net.thenotfish.alkimicraft.client.gui;

import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.thenotfish.alkimicraft.glass.Glassworks;
import net.thenotfish.alkimicraft.init.ItemInit;

import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;

import static net.thenotfish.alkimicraft.client.gui.WorkshopStep.*;
import static net.thenotfish.alkimicraft.glass.Glassworks.*;

/** Reading order and the tools that lead here from the world or an inventory. */
enum WorkshopLesson {
    WIND(ItemInit.SIEVE, SIEVE, STAND, NET, SHAKE, CATCH, CLAY),
    KILN(GLASS_KILN, PLAN, BED, WALL, MOUTH, CHAMBER, ROOF, FIRE),
    FORGE(STONE_HAMMER, CERAMIC, ANVIL, HAMMER, HEAT, STRIKE),
    BLOW(ROUND_FLASK, BATCH, MELT, GATHER, BUBBLE, COOL),
    DISTILL(RETORT, BEND, BATH, ALIGN, FILL, WATER),
    POTASH(EVAPORATING_DISH, DISH, BOIL, CRYSTALS, FLUX);

    record Page(WorkshopLesson lesson, int index) {
        WorkshopStep step() { return lesson.steps[index]; }
    }

    private static final Map<Item, Page> TOPICS = new IdentityHashMap<>();
    static {
        WIND.link(SIEVE, ItemInit.SIEVE);
        WIND.link(STAND, ItemInit.WINNOWER);
        WIND.link(NET, ItemInit.DUST_NET);
        WIND.link(SHAKE, ItemInit.ASH, ItemInit.PEBBLE);
        WIND.link(CATCH, ItemInit.FINE_EARTH);
        WIND.link(CLAY, ItemInit.WOODEN_BARREL);
        KILN.link(PLAN, GLASS_KILN);
        KILN.link(WALL, KILN_BRICKS);
        KILN.link(ROOF, KILN_CROWN);
        KILN.link(FIRE, ItemInit.FIRE_PLOUGH, ItemInit.PACKED_STICKS);
        FORGE.link(CERAMIC, CLAY_BLOWPIPE, UNFIRED_BLOWPIPE);
        FORGE.link(ANVIL, STONE_ANVIL);
        FORGE.link(HAMMER, STONE_HAMMER);
        FORGE.link(HEAT, HOT_IRON);
        FORGE.link(STRIKE, IRON_BLOWPIPE);
        BLOW.link(BATCH, GLASS_BATCH, ItemInit.PLANT_ASH);
        BLOW.link(COOL, ROUND_FLASK, ANNEALING_CHAMBER);
        DISTILL.link(BEND, RETORT);
        DISTILL.link(BATH, SAND_BATH);
        DISTILL.link(FILL, ItemInit.PLUME_PRESS, ItemInit.DEW_BOWL, ItemInit.GREYWATER_BOTTLE);
        DISTILL.link(WATER, DISTILLED_FLASK);
        POTASH.link(DISH, EVAPORATING_DISH);
        POTASH.link(CRYSTALS, Glassworks.POTASH);
        POTASH.link(FLUX, SODA_ASH, GLASSWORT_SPRIG);
    }

    final Item icon;
    final WorkshopStep[] steps;

    WorkshopLesson(ItemConvertible icon, WorkshopStep... steps) {
        this.icon = icon.asItem();
        this.steps = steps;
    }

    private void link(WorkshopStep step, ItemConvertible... subjects) {
        int index = java.util.Arrays.asList(steps).indexOf(step);
        if (index < 0) throw new IllegalArgumentException("Missing workshop step " + step);
        var page = new Page(this, index);
        for (var subject : subjects) TOPICS.put(subject.asItem(), page);
    }

    static Page forItem(Item item) { return TOPICS.get(item); }

    static MutableText label(String key, Object... args) {
        return Text.translatable("workshop.alkimicraft." + key, args);
    }

    Text title() { return label(name().toLowerCase(Locale.ROOT)); }
}
