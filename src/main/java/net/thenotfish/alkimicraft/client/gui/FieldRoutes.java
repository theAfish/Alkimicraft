package net.thenotfish.alkimicraft.client.gui;

import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.thenotfish.alkimicraft.init.ItemInit;

import static net.thenotfish.alkimicraft.client.gui.FieldEntry.*;
import static net.thenotfish.alkimicraft.client.gui.FieldIllustrations.RUST;

/** Illustrated methods on the right of the index. Follow the plants involved from each method. */
enum FieldRoutes {
    SHELTER("open0", "sandTip", new FieldEntry[]{EMBER, MOSS},
            EMBER.full(), MOSS.full(), item(Items.SAND)),
    WEATHER("open1", "rockTip", new FieldEntry[]{LICHEN, ROSETTE},
            item(Items.STONE), item(Items.GRAVEL), item(Items.SAND)),
    BASIN("open2", "poolTip", new FieldEntry[]{PLUME, ARTEMISIA},
            item(ItemInit.WET_PLUME_FIBER), item(net.minecraft.item.Items.BOWL), item(ItemInit.WOODEN_BARREL)),
    FILTER("open3", "reedTip", new FieldEntry[]{REED, BELL},
            REED.full(), picture("clear_pool"), BELL.full()),
    BIND("soil0", "method0", new FieldEntry[]{ARTEMISIA, POPLAR},
            item(Items.SAND), ARTEMISIA.full(), item(ItemInit.LOAMY_SAND)),
    BLEND("soil1", "method1", new FieldEntry[]{LICHEN},
            item(ItemInit.LOAMY_SAND), item(Items.GRAVEL), item(ItemInit.PLANT_ASH), item(ItemInit.SANDY_LOAM)),
    ENRICH("soil2", "method2", new FieldEntry[]{BEANS},
            item(ItemInit.SANDY_LOAM), BEANS.full(), item(ItemInit.BARREN_LOAM)),
    BARREL("soil3", "method3", new FieldEntry[]{GRASS},
            item(ItemInit.BARREN_LOAM), item(Items.BONE_MEAL), item(ItemInit.WOODEN_BARREL), item(Items.DIRT));

    static final FieldRoutes[] RAIN = {SHELTER, WEATHER, BASIN, FILTER};
    static final FieldRoutes[] SOIL = {BIND, BLEND, ENRICH, BARREL};
    final FieldEntry[] links;
    private final Sample[] figures;
    private final String caption, note;

    FieldRoutes(String caption, String note, FieldEntry[] links, Sample... figures) {
        this.caption = caption;
        this.note = note;
        this.links = links;
        this.figures = figures;
    }

    private static Sample picture(String name) { return new Sample(art(name), null, null, 1); }
    Text title() { return label(caption); }
    Text details() { return label(note); }

    void plate(FieldIllustrations art, int x, int y, int w) {
        switch (this) {
            case FILTER -> art.purify(x, y + 2, w);
            default -> sequence(art, x, y + 26, w, true);
        }
        art.captions(label(caption + ".legend"), x, y + 56, w);
    }

    void sequence(FieldIllustrations art, int x, int cy, int w, boolean expanded) {
        int size = Math.min(expanded ? 32 : 20, w / figures.length - (expanded ? 7 : 3));
        for (int i = 0; i < figures.length; i++) {
            int center = x + (2 * i + 1) * w / (2 * figures.length);
            if (this == WEATHER && i < 2) {
                int s = expanded ? 26 : 16;
                int bottom = cy + (expanded ? 19 : 10);
                art.sample(figures[i], center, bottom, s);
                if (i == 0) art.sprite(LICHEN.full().sprite(), center - s / 2, bottom - s - 2, s, s / 3);
                else art.sample(ROSETTE.full(), center, bottom - s + 5, expanded ? 24 : 14);
            } else {
                art.sample(figures[i], center, cy + size / 2, size);
            }
            if (i < figures.length - 1) {
                int split = x + (i + 1) * w / figures.length;
                boolean add = (this == SHELTER || this == BARREL) && i == 0 || this == BLEND && i <= 1;
                if (expanded && !add) art.arrow(split, cy, RUST, 1);
                else art.text(Text.literal(add ? "+" : "›"), split, cy - 4, 7, RUST, true);
            }
            if (expanded && this == BLEND && i >= 2)
                art.text(Text.literal("×2"), center + 5, cy + size / 2 + 1, 17, RUST, true);
        }
    }
}
