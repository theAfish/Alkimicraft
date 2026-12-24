package net.thenotfish.alkimicraft.client.gui;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.init.ItemInit;

/** The guide is indexed by item ID, never by a second copy of the book's stock order.
 * Plates show visually distinct stages. Tree and seed entries illustrate plant parts. */
enum FieldEntry {
    EMBER(ItemInit.EMBERBUD, "ash", ItemInit.CINDERMOSS, stages("emberbud", 0)),
    MOSS(ItemInit.CINDERMOSS, "ash", ItemInit.EMBERBUD, stages("cindermoss", 0)),
    PLUME(ItemInit.PLUMEGRASS, "dune", ItemInit.REED_SEEDS, stages("plumegrass", 0)),
    ARTEMISIA(ItemInit.ARTEMISIA_ARENARIA_SEEDS, "dune", ItemInit.DESERT_POPLAR_SEEDS,
            stages("artemisia_arenaria", 1)),
    REED(ItemInit.REED_SEEDS, "rain", ItemInit.FROSTBELL,
            sample("reed"), new Sample(block("reed"), null, null, 2), new Sample(block("reed"), null, null, 3)),
    LICHEN(ItemInit.ROCK_LICHEN_SPORES, "rock", ItemInit.OCHRE_ROSETTE, stages("rock_lichen", 0)),
    ROSETTE(ItemInit.OCHRE_ROSETTE, "rock", ItemInit.ROCK_LICHEN_SPORES, stages("ochre_rosette", 0)),
    CRUST(ItemInit.SAND_CRUST_SPORES, "pool", ItemInit.RESURRECTION_GRASS_SEEDS, stages("sand_crust", 0)),
    BUCKTHORN(ItemInit.SEA_BUCKTHORN_FRUITS, "dune", ItemInit.RESURRECTION_GRASS_SEEDS,
            stages("sea_buckthorn", 1)),
    POPLAR(ItemInit.DESERT_POPLAR_SEEDS, "pool", ItemInit.ARTEMISIA_ARENARIA_SEEDS,
            sample("desert_poplar_sapling_1"), sample("desert_poplar_sapling_2"), sample("desert_poplar_sapling")),
    BELL(ItemInit.FROSTBELL, "night", ItemInit.REED_SEEDS, stages("frostbell", 0)),
    GLASSWORT(ItemInit.GLASSWORT_SEEDS, "salt", ItemInit.REED_SEEDS, stages("glasswort", 0)),
    BEANS(ItemInit.FERTILE_BEANS_SEEDS, "grove", ItemInit.GRASS_SEEDS, stages("fertile_beans", 1)),
    GRASS(ItemInit.GRASS_SEEDS, "grove", ItemInit.FERTILE_BEANS_SEEDS,
            item(ItemInit.GRASS_SEEDS), item(ItemInit.SPARSE_GRASS_BLOCK), item(Items.GRASS_BLOCK)),
    RESURRECTION(ItemInit.RESURRECTION_GRASS_SEEDS, "pool", ItemInit.SEA_BUCKTHORN_FRUITS,
            stages("resurrection_grass", 0)),
    PENCIL(ItemInit.PENCIL_PLANT_SEEDS, "dune", ItemInit.DESERT_POPLAR_SEEDS,
            sample("pencil_plant"), sample("pencil_plant_mature"), sample("pencil_plant_top")),
    JUJUBE(ItemInit.JUJUBE, "grove", ItemInit.FERTILE_BEANS_SEEDS,
            item(ItemInit.JUJUBE), item(ItemInit.JUJUBE_LOG), sample("jujube_sapling")),
    COPPER(ItemInit.COPPER_ELSHOLTZIA_SEEDS, "rock", ItemInit.IRON_ROOT_GRASS_SEED,
            copper(1), copper(2), copper(3)),
    LAUREL(ItemInit.STAR_LAUREL_SEEDS, "stars", ItemInit.GRASS_SEEDS,
            sample("star_laurel/star_laurel_seedling_1"), sample("star_laurel/star_laurel_seedling_2"),
            sample("star_laurel/star_laurel_seedling_3"), sample("star_laurel/star_laurel_sapling")),
    IRON(ItemInit.IRON_ROOT_GRASS_SEED, "rock", ItemInit.COPPER_ELSHOLTZIA_SEEDS,
            sample("iron_root_grass_1"), sample("iron_root_grass_3"),
            sample("iron_root_grass_4"), sample("iron_root_grass_6"));

    private static final Map<Item, FieldEntry> ENTRIES = Arrays.stream(values())
            .collect(Collectors.toUnmodifiableMap(e -> e.seed, Function.identity()));

    record Sample(Identifier sprite, Identifier overlay, Item item, int layers) {}

    final Item seed;
    final Item related;
    final Identifier habitat;
    final Identifier runners;
    final Sample[] samples;
    final String key;

    FieldEntry(Item seed, String scene, Item related, Sample... samples) {
        this.seed = seed;
        this.related = related;
        this.samples = samples;
        this.key = Registries.ITEM.getId(seed).getPath();
        this.habitat = art(scene);
        this.runners = switch (key) {
            case "cindermoss", "rock_lichen", "sand_crust" -> block("colonies/" + key);
            default -> null;
        };
    }

    static FieldEntry of(Item seed) { return ENTRIES.get(seed); }
    static FieldEntry at(int index) { return of(ItemInit.SEEDS.get(index)); }

    static Text label(String key, Object... args) {
        return Text.translatable("guide.alkimicraft." + key, args);
    }

    Text title() { return label(key + ".name"); }
    Text caption(String section) { return label(key + "." + section); }
    Sample full() { return samples[samples.length - 1]; }
    boolean isMat() { return runners != null; }

    static Identifier art(String name) { return AlkimiCraft.id("textures/gui/fieldbook/" + name + ".png"); }
    static Identifier block(String name) { return AlkimiCraft.id("textures/block/" + name + ".png"); }
    static Sample sample(String sprite) { return new Sample(block(sprite), null, null, 1); }
    static Sample item(Item item) { return new Sample(null, null, item, 1); }
    private static Sample copper(int stage) {
        return new Sample(block("copper_elsholtzia_leaves_" + stage), block("copper_elsholtzia_flower_" + stage), null, 1);
    }

    private static Sample[] stages(String name, int start) {
        var result = new Sample[4];
        for (int i = 0; i < result.length; i++) result[i] = sample(name + "_" + (start + i));
        return result;
    }
}
