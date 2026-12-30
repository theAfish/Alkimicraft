package net.thenotfish.alkimicraft.init;

import java.util.List;
import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.fabricmc.fabric.api.registry.FuelRegistry;
import net.minecraft.block.Block;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BlockStateComponent;
import net.minecraft.component.type.FoodComponents;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.*;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.items.*;

public class ItemInit {

//    public static final TestItem TEST_ITEM = Registry.register(Registries.ITEM, Identifier.of(AlkimiCraft.MOD_ID, "test_item"), new TestItem(new Item.Settings()));
//    public static final ItemSeedTest TEST_SEEDS = Registry.register(Registries.ITEM, Identifier.of(AlkimiCraft.MOD_ID, "test_seeds"), new ItemSeedTest(BlockInit.TEST_PLANT,new Item.Settings()));

    // Buckets
    public static Item TOXIC_SEWAGE_BUCKET = register("toxic_sewage_bucket",
            new BucketItem(FluidInit.TOXIC_SEWAGE_STILL, new Item.Settings().recipeRemainder(Items.BUCKET).maxCount(1)));
//    public static Item SALTY_WATER_BUCKET = Registry.register(Registries.ITEM, Identifier.of(AlkimiCraft.MOD_ID, "salty_water_bucket"), new BucketItem(FluidInit.SALTY_WATER_STILL, new Item.Settings().recipeRemainder(WOODEN_BUCKET).maxCount(1)));
//    public static Item FRESH_WATER_BUCKET = Registry.register(Registries.ITEM, Identifier.of(AlkimiCraft.MOD_ID, "fresh_water_bucket"), new BucketItem(FluidInit.FRESH_WATER_STILL, new Item.Settings().recipeRemainder(WOODEN_BUCKET).maxCount(1)));

    public static final Item WOODEN_BUCKET = register("wooden_bucket",
            new WoodenBucket(Fluids.EMPTY, new Item.Settings().maxCount(1)));
    public static final Item WATER_WOODEN_BUCKET = register("water_wooden_bucket",
            new WoodenBucket(Fluids.WATER, new Item.Settings().recipeRemainder(WOODEN_BUCKET).maxCount(1)));
    public static final Item SEWAGE_WOODEN_BUCKET = register("sewage_wooden_bucket",
            new WoodenBucket(FluidInit.TOXIC_SEWAGE_STILL, new Item.Settings().recipeRemainder(WOODEN_BUCKET).maxCount(1)));

    public static final Item LOAMY_SAND = blockItem("loamy_sand", BlockInit.LOAMY_SAND);
    public static final Item SANDY_LOAM = blockItem("sandy_loam", BlockInit.SANDY_LOAM);
    public static final Item BARREN_LOAM = blockItem("barren_loam", BlockInit.BARREN_LOAM);
    public static final Item SEDIMENTARY_ROCK = blockItem("sedimentary_rock", BlockInit.SEDIMENTARY_ROCK);
    public static final Item CALCAREOUS_SANDSTONE = blockItem("calcareous_sandstone", BlockInit.CALCAREOUS_SANDSTONE);
    public static final Item SILTSTONE = blockItem("siltstone", BlockInit.SILTSTONE);
    public static final Item ASH_BLOCK = blockItem("ash_block", BlockInit.ASH_BLOCK);
    public static final Item CHARRED_LOG = blockItem("charred_log", BlockInit.CHARRED_LOG);

    public static final Item SPARSE_GRASS_BLOCK = blockItem("sparse_grass_block", BlockInit.SPARSE_GRASS_BLOCK);

    public static final Item ITEM_POROUS_STONE = blockItem("porous_stone_item", BlockInit.POROUS_STONE);
    public static final Item ITEM_IRON_COBBLESTONE = blockItem("iron_cobblestone_item", BlockInit.IRON_COBBLESTONE);

    public static final Item HERB = register("herb", new Item(new Item.Settings().food(FoodComponents.DRIED_KELP)));

    public static final Item REED = register("reed_sticks", new Item(new Item.Settings()));
    public static final Item DESERT_POPLAR_SAPLING = register("desert_poplar_sapling",
            new BlockItem(BlockInit.DESERT_POPLAR_SAPLING, new Item.Settings().component(
                    DataComponentTypes.BLOCK_STATE, BlockStateComponent.DEFAULT.with(Properties.AGE_7, 1))));
    public static final Item DESERT_POPLAR_LOG = blockItem("desert_poplar_log", BlockInit.DESERT_POPLAR_LOG);
    public static final Item STRIPPED_DESERT_POPLAR_LOG =
            blockItem("stripped_desert_poplar_log", BlockInit.STRIPPED_DESERT_POPLAR_LOG);
    public static final Item DESERT_POPLAR_LEAVES = blockItem("desert_poplar_leaves", BlockInit.DESERT_POPLAR_LEAVES);
    public static final Item DESERT_POPLAR_PLANKS = blockItem("desert_poplar_planks", BlockInit.DESERT_POPLAR_PLANKS);
    public static final Item DESERT_POPLAR_STAIRS = blockItem("desert_poplar_stairs", BlockInit.DESERT_POPLAR_STAIRS);
    public static final Item DESERT_POPLAR_SLAB = blockItem("desert_poplar_slab", BlockInit.DESERT_POPLAR_SLAB);
    public static final Item DESERT_POPLAR_FENCE = blockItem("desert_poplar_fence", BlockInit.DESERT_POPLAR_FENCE);
    public static final Item DESERT_POPLAR_FENCE_GATE = blockItem("desert_poplar_fence_gate", BlockInit.DESERT_POPLAR_FENCE_GATE);
    public static final Item DESERT_POPLAR_BUTTON = blockItem("desert_poplar_button", BlockInit.DESERT_POPLAR_BUTTON);
    public static final Item DESERT_POPLAR_PRESSURE_PLATE =
            blockItem("desert_poplar_pressure_plate", BlockInit.DESERT_POPLAR_PRESSURE_PLATE);
    public static final Item DESERT_POPLAR_TRAPDOOR = blockItem("desert_poplar_trapdoor", BlockInit.DESERT_POPLAR_TRAPDOOR);
    public static final Item DESERT_POPLAR_DOOR = blockItem("desert_poplar_door", BlockInit.DESERT_POPLAR_DOOR);

    public static final Item STAR_LAUREL_LOG = blockItem("star_laurel/star_laurel_log", BlockInit.STAR_LAUREL_LOG);
    public static final Item STRIPPED_STAR_LAUREL_LOG =
            blockItem("star_laurel/stripped_star_laurel_log", BlockInit.STRIPPED_STAR_LAUREL_LOG);
    public static final Item STAR_LAUREL_LEAVES = blockItem("star_laurel/star_laurel_leaves", BlockInit.STAR_LAUREL_LEAVES);
    public static final Item FLOWERING_STAR_LAUREL_LEAVES =
            blockItem("star_laurel/flowering_star_laurel_leaves", BlockInit.FLOWERING_STAR_LAUREL_LEAVES);
    public static final Item STAR_LAUREL_PLANKS = blockItem("star_laurel/star_laurel_planks", BlockInit.STAR_LAUREL_PLANKS);
    public static final Item STAR_LAUREL_STAIRS = blockItem("star_laurel/star_laurel_stairs", BlockInit.STAR_LAUREL_STAIRS);
    public static final Item STAR_LAUREL_SLAB = blockItem("star_laurel/star_laurel_slab", BlockInit.STAR_LAUREL_SLAB);
    public static final Item STAR_LAUREL_FENCE = blockItem("star_laurel/star_laurel_fence", BlockInit.STAR_LAUREL_FENCE);
    public static final Item STAR_LAUREL_FENCE_GATE =
            blockItem("star_laurel/star_laurel_fence_gate", BlockInit.STAR_LAUREL_FENCE_GATE);
    public static final Item STAR_LAUREL_BUTTON = blockItem("star_laurel/star_laurel_button", BlockInit.STAR_LAUREL_BUTTON);
    public static final Item STAR_LAUREL_PRESSURE_PLATE =
            blockItem("star_laurel/star_laurel_pressure_plate", BlockInit.STAR_LAUREL_PRESSURE_PLATE);
    public static final Item STAR_LAUREL_TRAPDOOR = blockItem("star_laurel/star_laurel_trapdoor", BlockInit.STAR_LAUREL_TRAPDOOR);
    public static final Item STAR_LAUREL_DOOR = blockItem("star_laurel/star_laurel_door", BlockInit.STAR_LAUREL_DOOR);
    public static final Item STAR_LAUREL_SAPLING = blockItem("star_laurel/star_laurel_sapling", BlockInit.STAR_LAUREL_SAPLING);

//    public static final Item JUJUBE_TOP = Registry.register(Registries.ITEM, Identifier.of(AlkimiCraft.MOD_ID, "jujube_top"), new BlockItem(BlockInit.JUJUBE_TOP, new Item.Settings()));

    public static final Item JUJUBE_LEAVES = blockItem("jujube_leaves", BlockInit.JUJUBE_LEAVES);
    public static final Item JUJUBE_LOG = register("jujube_log", new Item(new Item.Settings()));
    public static final Item JUJUBE_PLANKS = blockItem("jujube_planks", BlockInit.JUJUBE_PLANKS);
    public static final Item JUJUBE_STAIRS = blockItem("jujube_stairs", BlockInit.JUJUBE_STAIRS);
    public static final Item JUJUBE_SLAB = blockItem("jujube_slab", BlockInit.JUJUBE_SLAB);

    public static final Item PENCIL_PLANT = blockItem("pencil_plant", BlockInit.PENCIL_PLANT);
//    public static final Item PENCIL_PLANT_TOP = Registry.register(Registries.ITEM, Identifier.of(AlkimiCraft.MOD_ID, "pencil_plant_top"), new BlockItem(BlockInit.PENCIL_PLANT_TOP, new Item.Settings()));
    public static final Item PENCIL_PLANT_LOG = register("pencil_plant_log", new Item(new Item.Settings()));
    public static final Item PENCIL_PLANT_PLANKS = blockItem("pencil_plant_planks", BlockInit.PENCIL_PLANT_PLANKS);
    public static final Item DETOXIFIED_PENCIL_PLANT_PLANKS =
            blockItem("detoxified_pencil_plant_planks", BlockInit.DETOXIFIED_PENCIL_PLANT_PLANKS);
    public static final Item DETOXIFIED_PENCIL_PLANT_STAIRS =
            blockItem("detoxified_pencil_plant_stairs", BlockInit.DETOXIFIED_PENCIL_PLANT_STAIRS);
    public static final Item DETOXIFIED_PENCIL_PLANT_SLAB =
            blockItem("detoxified_pencil_plant_slab", BlockInit.DETOXIFIED_PENCIL_PLANT_SLAB);

    public static final Item SNOW_LANTERN_PLANT = blockItem("snow_lantern_plant", BlockInit.SNOW_LANTERN_PLANT);

    public static final Item FIRE_PLOUGH = register("fire_plough", new FirePlough(new Item.Settings()));
    public static final Item TIPI_FIRE = blockItem("tipi_fire", BlockInit.TIPI_FIRE);
    public static final Item PACKING_TABLE = blockItem("packing_table", BlockInit.PACKING_TABLE);
    public static final Item PACKED_STICKS = blockItem("packed_sticks", BlockInit.PACKED_STICKS);

    public static final Item ASH_CAP = register("ash_cap",
            new Item(new Item.Settings().food(FoodComponents.DRIED_KELP)));
    public static final Item CINDER_LEAF = register("cinder_leaf",
            new Item(new Item.Settings().food(FoodComponents.DRIED_KELP)));
    public static final Item PEBBLE = register("pebble",
            new AliasedBlockItem(BlockInit.STONE_PILE, new Item.Settings()));
    public static final Item ASH = register("ash",
            new AliasedBlockItem(BlockInit.LOOSE_ASH, new Item.Settings()) {
                @Override public net.minecraft.util.ActionResult useOnBlock(ItemUsageContext ctx) {
                    return ctx.shouldCancelInteraction() ? super.useOnBlock(ctx) : net.minecraft.util.ActionResult.PASS;
                }
            });
    public static final Item PLANT_ASH = register("plant_ash", new Item(new Item.Settings()));
    public static final Item FINE_EARTH = register("fine_earth", new Item(new Item.Settings()));

    public static final Item WOODEN_BARREL = blockItem("wooden_barrel", BlockInit.WOODEN_BARREL);
    public static final Item WATER_CISTERN = hintedBlock("water_cistern", BlockInit.WATER_CISTERN);
    public static final Item IRRIGATION_CHANNEL = hintedBlock("irrigation_channel", BlockInit.IRRIGATION_CHANNEL);
    public static final Item STONE_CHANNEL = hintedBlock("stone_channel", BlockInit.STONE_CHANNEL);
    public static final Item TERRACOTTA_CHANNEL = hintedBlock("terracotta_channel", BlockInit.TERRACOTTA_CHANNEL);

    public static final Item THE_DRY_TELEPORTER = register("the_dry_teleporter",
            new TheDryTeleporter(new Item.Settings()));
    public static final Item SMALL_GOLD_BUD = blockItem("small_gold_bud", BlockInit.SMALL_GOLD_BUD);
    public static final Item MEDIUM_GOLD_BUD = blockItem("medium_gold_bud", BlockInit.MEDIUM_GOLD_BUD);
    public static final Item LARGE_GOLD_BUD = blockItem("large_gold_bud", BlockInit.LARGE_GOLD_BUD);
    public static final Item GOLD_CLUSTER = blockItem("gold_cluster", BlockInit.GOLD_CLUSTER);
    public static final Item GOLD_ORE_DEPOSIT = blockItem("gold_ore_deposit", BlockInit.GOLD_ORE_DEPOSIT);

    public static final Item COPPER_SHELL = register("copper_shell", new Item(new Item.Settings()));
    public static final Item COPPER_NUGGET = register("copper_nugget", new Item(new Item.Settings()));
    public static final Item COPPOISE_IN_BAG = register("coppoise_in_bag",
            new CreatureInBag(EntityInit.COPPOISE, new Item.Settings().maxCount(1)));

    public static final Item MICROSCOPE = blockItem("microscope", BlockInit.MICROSCOPE);

    // Spawn eggs
    public static final Item COPPOISE_SPAWN_EGG = register("coppoise_spawn_egg",
            new SpawnEggItem(EntityInit.COPPOISE, 15172180, 5882659, new Item.Settings()));

    public static final Item PLANT_GUIDE = register("plant_guide", new PlantGuide());

    // Seeds
    public static final Item IRON_ROOT_GRASS_SEED = seed("iron_root_grass_seeds", BlockInit.IRON_ROOT_GRASS,
            "iron_root_grass_seed.tooltips");
    public static final Item ARTEMISIA_ARENARIA_SEEDS = seed("artemisia_arenaria_seeds", BlockInit.ARTEMISIA_ARENARIA,
            "artemisia_arenaria_seeds.tooltips");
    public static final Item PENCIL_PLANT_SEEDS = seed("pencil_plant_seeds", BlockInit.PENCIL_PLANT_TOP,
            "pencil_plant_seeds.tooltips");
    public static final Item SEA_BUCKTHORN_FRUITS = seed("sea_buckthorn_fruits", BlockInit.SEA_BUCKTHORN,
            "sea_buckthorn_fruits.tooltips", new Item.Settings().food(FoodComponents.SWEET_BERRIES));
    public static final Item DESERT_POPLAR_SEEDS = seed("desert_poplar_seeds", BlockInit.DESERT_POPLAR_SAPLING,
            "desert_poplar_seeds.tooltips");
    public static final Item REED_SEEDS = seed("reed_seeds", BlockInit.BLOCK_REED,
            "reed_seeds.tooltips");
    public static final Item FERTILE_BEANS_SEEDS = seed("fertile_beans_seeds", BlockInit.FERTILE_BEANS,
            "fertile_beans_seeds.tooltips");
    public static final Item GRASS_SEEDS = register("grass_seeds", new GrassSeeds(new Item.Settings()));
    public static final Item JUJUBE = seed("jujube", BlockInit.JUJUBE_TOP,
            "jujube.tooltips", new Item.Settings().food(FoodComponents.APPLE));
    public static final Item COPPER_ELSHOLTZIA_SEEDS = seed("copper_elsholtzia_seeds", BlockInit.COPPER_ELSHOLTZIA,
            "copper_elsholtzia_seeds.tooltips");
    public static final Item STAR_LAUREL_SEEDS = seed("star_laurel/star_laurel_seeds", BlockInit.STAR_LAUREL_SEEDLING,
            "star_laurel_seeds.tooltips");

    public static final Item PLUME_PRESS = register("plume_press",
            new BlockItem(BlockInit.PRESS, new Item.Settings().maxCount(1)));
    public static final Item WET_PLUME_FIBER = register("wet_plume_fiber", new Item(new Item.Settings()));
    public static final Item PLUME_FIBER = register("plume_fiber", new Item(new Item.Settings()));
    public static final Item BRUSH_BARRIER = blockItem("brush_barrier", BlockInit.BRUSH_BARRIER);
    public static final Item BRANCH_POST = hintedBlock("branch_post", BlockInit.BRANCH_POST);
    public static final Item BRANCH_BEAM = hintedBlock("branch_beam", BlockInit.BRANCH_BEAM);
    public static final Item WATTLE_WALL = hintedBlock("wattle_wall", BlockInit.WATTLE_WALL);
    public static final Item BRANCH_LATTICE = hintedBlock("branch_lattice", BlockInit.BRANCH_LATTICE);
    public static final Item BRANCH_DECK = hintedBlock("branch_deck", BlockInit.BRANCH_DECK);
    public static final Item BRANCH_ROOF = hintedBlock("branch_roof", BlockInit.BRANCH_ROOF);
    public static final Item BRANCH_LADDER = hintedBlock("branch_ladder", BlockInit.BRANCH_LADDER);
    public static final Item WIND_VANE = hintedBlock("wind_vane", BlockInit.WIND_VANE);
    public static final Item STICK_RACK = hintedBlock("stick_rack", BlockInit.STICK_RACK);
    public static final Item DRYING_RACK = hintedBlock("drying_rack", BlockInit.DRYING_RACK);
    public static final Item STONE_MORTAR = blockItem("stone_mortar", BlockInit.STONE_MORTAR);
    public static final Item GRINDING_TABLE = blockItem("grinding_table", BlockInit.GRINDING_TABLE);
    public static final Item DUST_NET = blockItem("dust_net", BlockInit.DUST_NET);
    public static final Item SIEVE = blockItem("sieve", BlockInit.SIEVE);
    public static final Item WINNOWER = blockItem("winnower", BlockInit.WINNOWER);
    public static final Item HARVEST_FRAME = register("harvest_frame", new HarvestFrameItem());
    public static final Item MOSS = register("moss", new Item(new Item.Settings()) {
        @Override public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> lines, TooltipType type) {
            lines.add(Text.translatable("moss.hint").formatted(Formatting.GRAY));
        }
    });
    public static final Item EMBERBUD = pioneerSeed("emberbud", BlockInit.EMBERBUD);
    public static final Item CINDERMOSS = pioneerSeed("cindermoss", BlockInit.CINDERMOSS);
    public static final Item PLUMEGRASS = pioneerSeed("plumegrass", BlockInit.PLUMEGRASS);
    public static final Item OCHRE_ROSETTE = pioneerSeed("ochre_rosette", BlockInit.OCHRE_ROSETTE);
    public static final Item FROSTBELL = pioneerSeed("frostbell", BlockInit.FROSTBELL);
    public static final Item GREYWATER_BOTTLE = register("greywater_bottle", new DewBowl());
    public static final Item DEW_BOWL = register("dew_bowl", new DewBowl());
    public static final Item SOOT_DEW = register("soot_dew", new Item(new Item.Settings()) {
        @Override public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
            tooltip.add(Text.translatable("soot.tooltip"));
        }
    });
    public static final Item DEWDROP = register("dewdrop", new Dewdrop());
    public static final Item ROCK_LICHEN_SPORES = register("rock_lichen",
            new AliasedBlockItem(BlockInit.ROCK_LICHEN, new Item.Settings()));
    public static final Item SAND_CRUST_SPORES = register("sand_crust",
            new AliasedBlockItem(BlockInit.SAND_CRUST, new Item.Settings()));
    public static final Item GLASSWORT_SEEDS = register("glasswort",
            new AliasedBlockItem(BlockInit.GLASSWORT, new Item.Settings()));
    public static final Item RESURRECTION_GRASS_SEEDS = register("resurrection_grass",
            new AliasedBlockItem(BlockInit.RESURRECTION_GRASS, new Item.Settings()));
    public static final Item SALINE_SAND = blockItem("saline_sand", BlockInit.SALINE_SAND);

    public static final List<Item> SEEDS = List.of(
            // Ash, first rain and the two paths to sand.
            EMBERBUD, CINDERMOSS, PLUMEGRASS, ARTEMISIA_ARENARIA_SEEDS, REED_SEEDS,
            ROCK_LICHEN_SPORES, OCHRE_ROSETTE, SAND_CRUST_SPORES, SEA_BUCKTHORN_FRUITS, DESERT_POPLAR_SEEDS,
            // Established oases. Stock is keyed by item ID, never the page position.
            FROSTBELL, GLASSWORT_SEEDS, FERTILE_BEANS_SEEDS, GRASS_SEEDS, RESURRECTION_GRASS_SEEDS,
            PENCIL_PLANT_SEEDS, JUJUBE, COPPER_ELSHOLTZIA_SEEDS, STAR_LAUREL_SEEDS, IRON_ROOT_GRASS_SEED);

    private static Item register(String path, Item item) {
        return Registry.register(Registries.ITEM, AlkimiCraft.id(path), item);
    }

    // Some legacy item paths differ from their block paths. Keep both explicit.
    private static Item blockItem(String path, Block block) {
        return register(path, new BlockItem(block, new Item.Settings()));
    }

    private static Item hintedBlock(String path, Block block) {
        return register(path, new BlockItem(block, new Item.Settings()) {
            @Override public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> lines, TooltipType type) {
                lines.add(Text.translatable(getTranslationKey() + ".hint").formatted(Formatting.GRAY));
            }
        });
    }

    private static Item pioneerSeed(String path, Block plant) {
        return seed(path, plant, "guide.alkimicraft." + path + ".soil");
    }

    private static Item seed(String path, Block plant, String tooltip) {
        return seed(path, plant, tooltip, new Item.Settings());
    }

    private static Item seed(String path, Block plant, String tooltip, Item.Settings settings) {
        return register(path, new AliasedBlockItem(plant, settings) {
            @Override public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> lines, TooltipType type) {
                lines.add(Text.translatable(tooltip).formatted(Formatting.GREEN));
            }
        });
    }

    public static void init() {
        HarvestFrameItem.init();
        CompostingChanceRegistry.INSTANCE.add(MOSS, .65f);
        fuel(300, DESERT_POPLAR_LOG, STRIPPED_DESERT_POPLAR_LOG, DESERT_POPLAR_PLANKS,
                DESERT_POPLAR_SLAB, DESERT_POPLAR_STAIRS);
        fuel(200, JUJUBE_LOG, JUJUBE_PLANKS, JUJUBE_STAIRS, JUJUBE_SLAB);
        fuel(900, PENCIL_PLANT_LOG, PENCIL_PLANT_PLANKS);
        fuel(300, DETOXIFIED_PENCIL_PLANT_PLANKS, DETOXIFIED_PENCIL_PLANT_STAIRS,
                DETOXIFIED_PENCIL_PLANT_SLAB, PACKED_STICKS);
        fuel(400, PACKING_TABLE);
        fuel(150, FIRE_PLOUGH);
    }

    private static void fuel(int ticks, Item... items) {
        for (var item : items) FuelRegistry.INSTANCE.add(item, ticks);
    }
}
