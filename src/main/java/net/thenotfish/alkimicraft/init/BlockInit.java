package net.thenotfish.alkimicraft.init;

import java.util.Map;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.fabricmc.fabric.api.registry.StrippableBlockRegistry;
import net.minecraft.block.*;
import net.minecraft.block.cauldron.CauldronBehavior;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsage;
import net.minecraft.item.Items;
import net.minecraft.potion.Potions;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.blocks.*;

public class BlockInit {
    //WoodenBarrel Behaviors
    public static final Map<Item, CauldronBehavior> EMPTY_BARREL_BEHAVIOR = new java.util.HashMap<>();
    public static final Map<Item, CauldronBehavior> WATER_BARREL_BEHAVIOR = new java.util.HashMap<>();
    public static final Map<Item, CauldronBehavior> SEWAGE_BARREL_BEHAVIOR = new java.util.HashMap<>();
    public static final CauldronBehavior BARREL_FILL_WITH_WATER = (state, world, pos, player, hand, stack) -> {
        return CauldronBehavior.fillCauldron(world, pos, player, hand, stack, BlockInit.WOODEN_BARREL_WATER.getDefaultState().with(LeveledCauldronBlock.LEVEL, 3), SoundEvents.ITEM_BUCKET_EMPTY);
    };

//    public static final TestPlant TEST_PLANT = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "test_plant"), new TestPlant(AbstractBlock.Settings.create().mapColor(MapColor.DARK_GREEN).noCollision().ticksRandomly().strength(0.0F, 0.0F).sounds(BlockSoundGroup.CROP).nonOpaque()));
    public static Block TOXIC_SEWAGE = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "toxic_sewage"), new BlockSewage(FluidInit.TOXIC_SEWAGE_STILL, AbstractBlock.Settings.copy(Blocks.WATER).dropsNothing()){});
//    public static Block SALTY_WATER = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "salty_water"), new FluidBlock(FluidInit.SALTY_WATER_STILL, AbstractBlock.Settings.copy(Blocks.WATER).dropsNothing()){});
//    public static Block FRESH_WATER = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "fresh_water"), new FluidBlock(FluidInit.FRESH_WATER_STILL, AbstractBlock.Settings.copy(Blocks.WATER).dropsNothing()){});

    public static final BlockReed BLOCK_REED = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "reed_block"), new BlockReed(AbstractBlock.Settings.create().mapColor(MapColor.DARK_GREEN).noCollision().ticksRandomly().breakInstantly().sounds(BlockSoundGroup.GRASS).nonOpaque()));
    public static Block LOAMY_SAND = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "loamy_sand"), new LoamySandBlock(AbstractBlock.Settings.create().mapColor(MapColor.DIRT_BROWN).strength(0.5F).sounds(BlockSoundGroup.GRAVEL)));
    public static final PoplarRootBlock POPLAR_ROOT = Registry.register(Registries.BLOCK, AlkimiCraft.id("poplar_root"),
            new PoplarRootBlock(AbstractBlock.Settings.copy(LOAMY_SAND).ticksRandomly()));
    public static Block SANDY_LOAM = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "sandy_loam"), new Block(AbstractBlock.Settings.create().mapColor(MapColor.DIRT_BROWN).strength(0.5F).sounds(BlockSoundGroup.GRAVEL)));
    public static Block BARREN_LOAM = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "barren_loam"), new Block(AbstractBlock.Settings.create().mapColor(MapColor.DIRT_BROWN).strength(0.5F).sounds(BlockSoundGroup.GRAVEL)));
    public static Block SEDIMENTARY_ROCK = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "sedimentary_rock"), new Block(AbstractBlock.Settings.create().mapColor(MapColor.STONE_GRAY).strength(1.5F, 6.0F).sounds(BlockSoundGroup.STONE).requiresTool()));
    public static final Block CALCAREOUS_SANDSTONE = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "calcareous_sandstone"), new Block(AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).strength(1.8F, 6.0F).sounds(BlockSoundGroup.STONE).requiresTool()));
    public static final Block SILTSTONE = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "siltstone"), new Block(AbstractBlock.Settings.create().mapColor(MapColor.TERRACOTTA_WHITE).strength(0.9F, 4.0F).sounds(BlockSoundGroup.STONE).requiresTool()));
    public static Block ASH_BLOCK = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "ash_block"), new AshBlock(AbstractBlock.Settings.create().mapColor(MapColor.BLACK).strength(0.5F).sounds(BlockSoundGroup.SAND)));
    public static Block CHARRED_LOG = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID,"charred_log"), createLogBlock(MapColor.BLACK, MapColor.SPRUCE_BROWN));

    public static Block SPARSE_GRASS_BLOCK = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "sparse_grass_block"), new SparseGrassBlock(AbstractBlock.Settings.create().mapColor(MapColor.PALE_GREEN).ticksRandomly().strength(0.9F).sounds(BlockSoundGroup.GRAVEL)));

    public static Block POROUS_STONE = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "porous_stone"), new BlockPorousStone(AbstractBlock.Settings.create().mapColor(MapColor.STONE_GRAY).requiresTool().strength(1.2F, 6.0F).sounds(BlockSoundGroup.STONE)));
    public static Block IRON_COBBLESTONE = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "iron_cobblestone"), new BlockIronCobblestone(AbstractBlock.Settings.create().mapColor(MapColor.STONE_GRAY).requiresTool().strength(1.5F, 6.0F).sounds(BlockSoundGroup.STONE)));

    public static Block ARTEMISIA_ARENARIA = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "artemisia_arenaria"), new BlockArtemisiaArenaria(AbstractBlock.Settings.create().mapColor(MapColor.DARK_GREEN).noCollision().ticksRandomly().sounds(BlockSoundGroup.CROP).nonOpaque()));
    public static Block IRON_ROOT_GRASS = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "iron_root_grass"), new BlockIronRootGrass(AbstractBlock.Settings.create().mapColor(MapColor.DARK_GREEN).noCollision().ticksRandomly().sounds(BlockSoundGroup.CROP).nonOpaque()));
    public static Block FERTILE_BEANS = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "fertile_beans"), new FertileBeans(AbstractBlock.Settings.create().mapColor(MapColor.DARK_GREEN).noCollision().ticksRandomly().sounds(BlockSoundGroup.CROP).nonOpaque()));
    public static Block SNOW_LANTERN_PLANT = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "snow_lantern_plant"), new SnowLanternPlant(AbstractBlock.Settings.create().mapColor(MapColor.DARK_GREEN).noCollision().ticksRandomly().luminance(createLightLevelFromLitBlockState(6)).sounds(BlockSoundGroup.CROP).nonOpaque()));

    public static Block DESERT_POPLAR_LEAVES = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID,"desert_poplar_leaves"), createLeavesBlock(BlockSoundGroup.GRASS));
    public static Block DESERT_POPLAR_LOG = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID,"desert_poplar_log"), createLogBlock(MapColor.OAK_TAN, MapColor.SPRUCE_BROWN));
    public static Block STRIPPED_DESERT_POPLAR_LOG = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID,"stripped_desert_poplar_log"), createLogBlock(MapColor.OAK_TAN, MapColor.YELLOW));
    public static Block DESERT_POPLAR_SAPLING = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "desert_poplar_sapling"), new DesertPoplarSaplingBlock(StructureInit.DESERT_POPLAR, AbstractBlock.Settings.create().mapColor(MapColor.DARK_GREEN).noCollision().ticksRandomly().breakInstantly().sounds(BlockSoundGroup.GRASS)));
    public static Block DESERT_POPLAR_PLANKS = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID,"desert_poplar_planks"), new Block(AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).burnable().strength(1f).sounds(BlockSoundGroup.WOOD)));
    public static Block DESERT_POPLAR_STAIRS = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "desert_poplar_stairs"), new StairsBlock(DESERT_POPLAR_PLANKS.getDefaultState(), AbstractBlock.Settings.copy(Blocks.OAK_STAIRS)){});
    public static Block DESERT_POPLAR_SLAB = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "desert_poplar_slab"), new SlabBlock(AbstractBlock.Settings.copy(Blocks.OAK_SLAB)));
    public static Block DESERT_POPLAR_FENCE = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "desert_poplar_fence"), new FenceBlock(AbstractBlock.Settings.copy(Blocks.OAK_FENCE)));
    public static Block DESERT_POPLAR_FENCE_GATE = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "desert_poplar_fence_gate"), new FenceGateBlock(WoodType.OAK, AbstractBlock.Settings.copy(Blocks.OAK_FENCE_GATE)));
    public static Block DESERT_POPLAR_BUTTON = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "desert_poplar_button"), new ButtonBlock(BlockSetType.OAK, 30, AbstractBlock.Settings.copy(Blocks.OAK_BUTTON)){});
    public static Block DESERT_POPLAR_PRESSURE_PLATE = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "desert_poplar_pressure_plate"), new PressurePlateBlock(BlockSetType.OAK, AbstractBlock.Settings.copy(Blocks.OAK_PRESSURE_PLATE)){});
    public static Block DESERT_POPLAR_TRAPDOOR = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "desert_poplar_trapdoor"), new TrapdoorBlock(BlockSetType.OAK, AbstractBlock.Settings.copy(Blocks.OAK_TRAPDOOR)){});
    public static Block DESERT_POPLAR_DOOR = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "desert_poplar_door"), new DoorBlock(BlockSetType.OAK, AbstractBlock.Settings.copy(Blocks.OAK_DOOR)){});

    public static Block JUJUBE_LEAVES = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID,"jujube_leaves"), createLeavesBlock(BlockSoundGroup.GRASS));
    public static JujubeLog JUJUBE_LOG = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID,"jujube_log"), new JujubeLog(AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).burnable().strength(0.5F).sounds(BlockSoundGroup.WOOD).nonOpaque()));
    public static JujubeTreeTop JUJUBE_TOP = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "jujube_top"), new JujubeTreeTop(AbstractBlock.Settings.create().mapColor(MapColor.DARK_GREEN).ticksRandomly().strength(0.4F).sounds(BlockSoundGroup.WOOD).nonOpaque().noCollision()));
    public static Block JUJUBE_PLANKS = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID,"jujube_planks"), new Block(AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).burnable().strength(1f).sounds(BlockSoundGroup.WOOD)));
    public static Block JUJUBE_STAIRS = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "jujube_stairs"), new StairsBlock(JUJUBE_PLANKS.getDefaultState(), AbstractBlock.Settings.copy(Blocks.OAK_STAIRS)){});
    public static Block JUJUBE_SLAB = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "jujube_slab"), new SlabBlock(AbstractBlock.Settings.copy(Blocks.OAK_SLAB)));

    public static Block SEA_BUCKTHORN = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "sea_buckthorn"), new SeaBuckthorn(AbstractBlock.Settings.create().mapColor(MapColor.DARK_GREEN).noCollision().ticksRandomly().sounds(BlockSoundGroup.CROP).nonOpaque()));
    public static Block PENCIL_PLANT = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID,"pencil_plant"), new PencilPlant(AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).burnable().strength(0.4F).sounds(BlockSoundGroup.WOOD).nonOpaque()));
    public static Block PENCIL_PLANT_TOP = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "pencil_plant_top"), new PencilPlantTop((PencilPlant) PENCIL_PLANT, AbstractBlock.Settings.create().mapColor(MapColor.DARK_GREEN).ticksRandomly().strength(0.4F).sounds(BlockSoundGroup.WOOD).nonOpaque()));
    public static Block PENCIL_PLANT_PLANKS = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID,"pencil_plant_planks"), new PencilPlantPlanks(AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).burnable().strength(1f).sounds(BlockSoundGroup.WOOD)));
    public static Block DETOXIFIED_PENCIL_PLANT_PLANKS = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID,"detoxified_pencil_plant_planks"), new Block(AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).burnable().strength(1f).sounds(BlockSoundGroup.WOOD)));
    public static Block DETOXIFIED_PENCIL_PLANT_STAIRS = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID,"detoxified_pencil_plant_stairs"), new StairsBlock(DETOXIFIED_PENCIL_PLANT_PLANKS.getDefaultState(), AbstractBlock.Settings.copy(Blocks.OAK_STAIRS)){});
    public static Block DETOXIFIED_PENCIL_PLANT_SLAB = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID,"detoxified_pencil_plant_slab"), new SlabBlock(AbstractBlock.Settings.copy(Blocks.OAK_SLAB)));

    public static Block STAR_LAUREL_LOG = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID,"star_laurel/star_laurel_log"), createLogBlock(MapColor.OAK_TAN, MapColor.GRAY));
    public static Block STAR_LAUREL_LEAVES = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID,"star_laurel/star_laurel_leaves"), createLeavesBlock(BlockSoundGroup.GRASS));
    public static Block FLOWERING_STAR_LAUREL_LEAVES = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID,"star_laurel/flowering_star_laurel_leaves"), new FloweringStarLaurelLeaves(AbstractBlock.Settings.create().mapColor(MapColor.DARK_GREEN).burnable().strength(0.2F).ticksRandomly().sounds(BlockSoundGroup.GRASS).nonOpaque().luminance(createLightLevelFromLitBlockState(5)).allowsSpawning(BlockInit::canSpawnOnLeaves).suffocates(BlockInit::never).blockVision(BlockInit::never)));
    public static Block STAR_LAUREL_PLANKS = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID,"star_laurel/star_laurel_planks"), new Block(AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).burnable().strength(1f).sounds(BlockSoundGroup.WOOD)));
    public static Block STRIPPED_STAR_LAUREL_LOG = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID,"star_laurel/stripped_star_laurel_log"), createLogBlock(MapColor.OAK_TAN, MapColor.YELLOW));
    public static Block STAR_LAUREL_SAPLING = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "star_laurel/star_laurel_sapling"), new SaplingBlock(StructureInit.STAR_LAUREL, AbstractBlock.Settings.create().mapColor(MapColor.DARK_GREEN).noCollision().ticksRandomly().breakInstantly().sounds(BlockSoundGroup.GRASS)));
    public static Block STAR_LAUREL_SEEDLING = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "star_laurel/star_laurel_seedling"), new StarLaurelSeedling(AbstractBlock.Settings.create().mapColor(MapColor.DARK_GREEN).noCollision().ticksRandomly().breakInstantly().sounds(BlockSoundGroup.GRASS)));
    public static Block STAR_LAUREL_STAIRS = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "star_laurel/star_laurel_stairs"), new StairsBlock(STAR_LAUREL_PLANKS.getDefaultState(), AbstractBlock.Settings.copy(Blocks.OAK_STAIRS)){});
    public static Block STAR_LAUREL_SLAB = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "star_laurel/star_laurel_slab"), new SlabBlock(AbstractBlock.Settings.copy(Blocks.OAK_SLAB)));
    public static Block STAR_LAUREL_FENCE = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "star_laurel/star_laurel_fence"), new FenceBlock(AbstractBlock.Settings.copy(Blocks.OAK_FENCE)));
    public static Block STAR_LAUREL_FENCE_GATE = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "star_laurel/star_laurel_fence_gate"), new FenceGateBlock(WoodType.OAK, AbstractBlock.Settings.copy(Blocks.OAK_FENCE_GATE)));
    public static Block STAR_LAUREL_BUTTON = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "star_laurel/star_laurel_button"), new ButtonBlock(BlockSetType.OAK, 30, AbstractBlock.Settings.copy(Blocks.OAK_BUTTON)){});
    public static Block STAR_LAUREL_PRESSURE_PLATE = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "star_laurel/star_laurel_pressure_plate"), new PressurePlateBlock(BlockSetType.OAK, AbstractBlock.Settings.copy(Blocks.OAK_PRESSURE_PLATE)){});
    public static Block STAR_LAUREL_TRAPDOOR = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "star_laurel/star_laurel_trapdoor"), new TrapdoorBlock(BlockSetType.OAK, AbstractBlock.Settings.copy(Blocks.OAK_TRAPDOOR)){});
    public static Block STAR_LAUREL_DOOR = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "star_laurel/star_laurel_door"), new DoorBlock(BlockSetType.OAK, AbstractBlock.Settings.copy(Blocks.OAK_DOOR)){});

    public static Block TIPI_FIRE = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "tipi_fire"), new TipiFire(true, 1, AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).burnable().strength(1.0f).sounds(BlockSoundGroup.WOOD).luminance(createLightLevelFromLitBlockState(10)).nonOpaque()));
    public static Block PACKING_TABLE = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "packing_table"), new PackingTableBlock(AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).burnable().strength(1.0f).sounds(BlockSoundGroup.WOOD)));
    public static final Block PACKED_STICKS = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "packed_sticks"), createLogBlock(MapColor.OAK_TAN, MapColor.OAK_TAN));

    public static final Block WOODEN_BARREL = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID,"wooden_barrel"), new WoodenBarrel(AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).burnable().strength(1.0f).sounds(BlockSoundGroup.WOOD)));
    public static final Block WOODEN_BARREL_WATER = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID,"wooden_barrel_water"), new LeveledBarrel(AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).burnable().strength(1.0f).sounds(BlockSoundGroup.WOOD), LeveledBarrel.RAIN_PREDICATE, WATER_BARREL_BEHAVIOR));
    public static final Block WOODEN_BARREL_SEWAGE = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID,"wooden_barrel_sewage"), new LeveledBarrel(AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).burnable().strength(1.0f).sounds(BlockSoundGroup.WOOD), LeveledBarrel.RAIN_PREDICATE, SEWAGE_BARREL_BEHAVIOR));

    public static Block SMALL_GOLD_BUD = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID,"small_gold_bud"), new AmethystClusterBlock(3, 3, AbstractBlock.Settings.create().mapColor(MapColor.IRON_GRAY).strength(1.5f)));
    public static Block MEDIUM_GOLD_BUD = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID,"medium_gold_bud"), new AmethystClusterBlock(4, 3, AbstractBlock.Settings.create().mapColor(MapColor.IRON_GRAY).strength(1.5f)));
    public static Block LARGE_GOLD_BUD = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID,"large_gold_bud"), new AmethystClusterBlock(5, 3, AbstractBlock.Settings.create().mapColor(MapColor.IRON_GRAY).strength(1.5f)));
    public static Block GOLD_CLUSTER = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID,"gold_cluster"), new AmethystClusterBlock(7, 4, AbstractBlock.Settings.create().mapColor(MapColor.IRON_GRAY).strength(1.5f)));
    public static Block GOLD_ORE_DEPOSIT = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID,"gold_ore_deposit"), new BuddingOreBlock(AbstractBlock.Settings.create().mapColor(MapColor.IRON_GRAY).strength(1.5f).ticksRandomly().pistonBehavior(net.minecraft.block.piston.PistonBehavior.DESTROY), SMALL_GOLD_BUD, MEDIUM_GOLD_BUD, LARGE_GOLD_BUD, GOLD_CLUSTER));

    public static Block COPPER_ELSHOLTZIA = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID,"copper_elsholtzia"), new CopperElsholtzia(AbstractBlock.Settings.create().mapColor(MapColor.DARK_GREEN).strength(0.2f).ticksRandomly().sounds(BlockSoundGroup.GRASS).nonOpaque().noCollision()));

    public static Block MICROSCOPE = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID,"microscope"), new Microscope(AbstractBlock.Settings.create().mapColor(MapColor.PURPLE).strength(0.2f).sounds(BlockSoundGroup.ANCIENT_DEBRIS).nonOpaque()));

    public static final Block SALINE_SAND = Registry.register(Registries.BLOCK, AlkimiCraft.id("saline_sand"), new Block(AbstractBlock.Settings.create().strength(0.6f).sounds(BlockSoundGroup.SAND)));
    public static final Block EMBERBUD = Registry.register(Registries.BLOCK, AlkimiCraft.id("emberbud"), new AshPioneer(AshPioneer.Kind.EMBERBUD));
    public static final Block CINDERMOSS = Registry.register(Registries.BLOCK, AlkimiCraft.id("cindermoss"), new AshPioneer(AshPioneer.Kind.CINDERMOSS));
    public static final Block PLUMEGRASS = Registry.register(Registries.BLOCK, AlkimiCraft.id("plumegrass"), new AshPioneer(AshPioneer.Kind.PLUMEGRASS));
    public static final Block OCHRE_ROSETTE = Registry.register(Registries.BLOCK, AlkimiCraft.id("ochre_rosette"), new AshPioneer(AshPioneer.Kind.OCHRE_ROSETTE));
    public static final Block FROSTBELL = Registry.register(Registries.BLOCK, AlkimiCraft.id("frostbell"), new AshPioneer(AshPioneer.Kind.FROSTBELL));
    public static final Block ROCK_LICHEN = Registry.register(Registries.BLOCK, AlkimiCraft.id("rock_lichen"), new RockLichenBlock());
    public static final Block SAND_CRUST = Registry.register(Registries.BLOCK, AlkimiCraft.id("sand_crust"), new PioneerPlant(PioneerPlant.Kind.CRUST));
    public static final Block GLASSWORT = Registry.register(Registries.BLOCK, AlkimiCraft.id("glasswort"), new PioneerPlant(PioneerPlant.Kind.GLASSWORT));
    public static final Block RESURRECTION_GRASS = Registry.register(Registries.BLOCK, AlkimiCraft.id("resurrection_grass"), new PioneerPlant(PioneerPlant.Kind.RESURRECTION));

    public static void init(){
        initializeCauldron();
        addFlammables();
        addStrippedLogs();
    }

    private static void addFlammables(){
        FlammableBlockRegistry fbr = FlammableBlockRegistry.getDefaultInstance();
        fbr.add(DESERT_POPLAR_LOG, 5, 5);
        fbr.add(DESERT_POPLAR_LEAVES, 5, 5);
        fbr.add(STRIPPED_DESERT_POPLAR_LOG, 5, 5);
        fbr.add(DESERT_POPLAR_PLANKS, 5, 5);
        fbr.add(DESERT_POPLAR_STAIRS, 5, 5);
        fbr.add(DESERT_POPLAR_SLAB, 5, 5);

        fbr.add(JUJUBE_LEAVES, 5, 5);
        fbr.add(JUJUBE_LOG, 5, 5);
        fbr.add(JUJUBE_PLANKS, 5, 5);
        fbr.add(JUJUBE_SLAB, 5, 5);
        fbr.add(JUJUBE_STAIRS, 5, 5);

        fbr.add(PENCIL_PLANT_PLANKS, 10, 10);
        fbr.add(PENCIL_PLANT, 10, 5);
        fbr.add(DETOXIFIED_PENCIL_PLANT_PLANKS, 5, 5);
        fbr.add(DETOXIFIED_PENCIL_PLANT_STAIRS, 5, 5);
        fbr.add(DETOXIFIED_PENCIL_PLANT_SLAB, 5, 5);

        fbr.add(STAR_LAUREL_LOG, 5, 5);
        fbr.add(STAR_LAUREL_LEAVES, 5, 5);
        fbr.add(STRIPPED_STAR_LAUREL_LOG, 5, 5);
        fbr.add(STAR_LAUREL_PLANKS, 5, 5);
        fbr.add(STAR_LAUREL_STAIRS, 5, 5);
        fbr.add(STAR_LAUREL_SLAB, 5, 5);

        fbr.add(PACKED_STICKS, 5, 5);

    }

    private static void addStrippedLogs(){
        StrippableBlockRegistry.register(DESERT_POPLAR_LOG, STRIPPED_DESERT_POPLAR_LOG);
        StrippableBlockRegistry.register(STAR_LAUREL_LOG, STRIPPED_STAR_LAUREL_LOG);
    }

    private static ToIntFunction<BlockState> createLightLevelFromLitBlockState(int litLevel) {
        return (state) -> (Boolean)state.get(Properties.LIT) ? litLevel : 0;
    }

    private static LeavesBlock createLeavesBlock(BlockSoundGroup soundGroup) {
        return new LeavesBlock(AbstractBlock.Settings.create().mapColor(MapColor.DARK_GREEN).burnable().strength(0.2F).ticksRandomly().sounds(soundGroup).nonOpaque().allowsSpawning(BlockInit::canSpawnOnLeaves).suffocates(BlockInit::never).blockVision(BlockInit::never));
    }

    private static PillarBlock createLogBlock(MapColor topMapColor, MapColor sideMapColor) {
        return new PillarBlock(AbstractBlock.Settings.create().burnable().mapColor((state) -> {
            return state.get(PillarBlock.AXIS) == Direction.Axis.Y ? topMapColor : sideMapColor;
        }).strength(2.0F).sounds(BlockSoundGroup.WOOD));
    }

    private static Boolean canSpawnOnLeaves(BlockState state, BlockView world, BlockPos pos, EntityType<?> type) {
        return type == EntityType.OCELOT || type == EntityType.PARROT;
    }

    private static Boolean never(BlockState state, BlockView world, BlockPos pos, EntityType<?> type) {
        return false;
    }
    private static boolean never(BlockState state, BlockView world, BlockPos pos) {
        return false;
    }

    public static void initializeCauldron(){
        // Use static references to the CauldronBehavior.maps
        CauldronBehavior.WATER_CAULDRON_BEHAVIOR.map().put(ItemInit.WOODEN_BUCKET, (state, world, pos, player, hand, stack) -> {
            return CauldronBehavior.emptyCauldron(state, world, pos, player, hand, stack, new ItemStack(ItemInit.WATER_WOODEN_BUCKET), (statex) -> {
                return statex.get(LeveledCauldronBlock.LEVEL) == 3;
            }, SoundEvents.ITEM_BUCKET_FILL);
        });
        CauldronBehavior.EMPTY_CAULDRON_BEHAVIOR.map().put(ItemInit.WATER_WOODEN_BUCKET, (state, world, pos, player, hand, stack) -> {
            return fillBarrelWithWoodenBucket(world, pos, player, hand, stack, Blocks.WATER_CAULDRON.getDefaultState().with(LeveledCauldronBlock.LEVEL, 3), SoundEvents.ITEM_BUCKET_EMPTY);
        });
        EMPTY_BARREL_BEHAVIOR.put(Items.WATER_BUCKET, BARREL_FILL_WITH_WATER);
        EMPTY_BARREL_BEHAVIOR.put(ItemInit.WATER_WOODEN_BUCKET, (state, world, pos, player, hand, stack) -> {
            return fillBarrelWithWoodenBucket(world, pos, player, hand, stack, BlockInit.WOODEN_BARREL_WATER.getDefaultState().with(LeveledCauldronBlock.LEVEL, 3), SoundEvents.ITEM_BUCKET_EMPTY);
        });
        EMPTY_BARREL_BEHAVIOR.put(Items.POTION, (state, world, pos, player, hand, stack) -> {
            if (!stack.getOrDefault(DataComponentTypes.POTION_CONTENTS, PotionContentsComponent.DEFAULT).matches(Potions.WATER)) {
                return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            } else {
                if (!world.isClient) {
                    Item item = stack.getItem();
                    player.setStackInHand(hand, ItemUsage.exchangeStack(stack, player, new ItemStack(Items.GLASS_BOTTLE)));
                    player.incrementStat(Stats.USE_CAULDRON);
                    player.incrementStat(Stats.USED.getOrCreateStat(item));
                    world.setBlockState(pos, BlockInit.WOODEN_BARREL_WATER.getDefaultState());
                    world.playSound((PlayerEntity)null, pos, SoundEvents.ITEM_BOTTLE_EMPTY, SoundCategory.BLOCKS, 1.0F, 1.0F);
                    world.emitGameEvent((Entity)null, GameEvent.FLUID_PLACE, pos);
                }
                return ItemActionResult.success(world.isClient);
            }
        });
        SEWAGE_BARREL_BEHAVIOR.put(ItemInit.WOODEN_BUCKET, (state, world, pos, player, hand, stack) ->
                emptyBarrel(state, world, pos, player, hand, stack, new ItemStack(ItemInit.SEWAGE_WOODEN_BUCKET),
                        s -> s.get(LeveledBarrel.LEVEL) == 3, SoundEvents.ITEM_BUCKET_FILL));
        SEWAGE_BARREL_BEHAVIOR.put(Items.BUCKET, (state, world, pos, player, hand, stack) ->
                emptyBarrel(state, world, pos, player, hand, stack, new ItemStack(ItemInit.TOXIC_SEWAGE_BUCKET),
                        s -> s.get(LeveledBarrel.LEVEL) == 3, SoundEvents.ITEM_BUCKET_FILL));
        WATER_BARREL_BEHAVIOR.put(ItemInit.WOODEN_BUCKET, (state, world, pos, player, hand, stack) -> {
            return emptyBarrel(state, world, pos, player, hand, stack, new ItemStack(ItemInit.WATER_WOODEN_BUCKET), (statex) -> {
                return statex.get(LeveledCauldronBlock.LEVEL) == 3;
            }, SoundEvents.ITEM_BUCKET_FILL);
        });
        WATER_BARREL_BEHAVIOR.put(Items.BUCKET, (state, world, pos, player, hand, stack) -> {
            return emptyBarrel(state, world, pos, player, hand, stack, new ItemStack(Items.WATER_BUCKET), (statex) -> {
                return statex.get(LeveledCauldronBlock.LEVEL) == 3;
            }, SoundEvents.ITEM_BUCKET_FILL);
        });
        WATER_BARREL_BEHAVIOR.put(Items.GLASS_BOTTLE, (state, world, pos, player, hand, stack) -> {
            if (!world.isClient) {
                Item item = stack.getItem();
                player.setStackInHand(hand, ItemUsage.exchangeStack(stack, player, PotionContentsComponent.createStack(Items.POTION, Potions.WATER)));
                player.incrementStat(Stats.USE_CAULDRON);
                player.incrementStat(Stats.USED.getOrCreateStat(item));
                LeveledBarrel.decrementFluidLevel(state, world, pos);
                world.playSound((PlayerEntity)null, pos, SoundEvents.ITEM_BOTTLE_FILL, SoundCategory.BLOCKS, 1.0F, 1.0F);
                world.emitGameEvent((Entity)null, GameEvent.FLUID_PICKUP, pos);
            }
            return ItemActionResult.success(world.isClient);
        });
        WATER_BARREL_BEHAVIOR.put(Items.POTION, (state, world, pos, player, hand, stack) -> {
            if (state.get(LeveledCauldronBlock.LEVEL) != 3 && stack.getOrDefault(DataComponentTypes.POTION_CONTENTS, PotionContentsComponent.DEFAULT).matches(Potions.WATER)) {
                if (!world.isClient) {
                    player.setStackInHand(hand, ItemUsage.exchangeStack(stack, player, new ItemStack(Items.GLASS_BOTTLE)));
                    player.incrementStat(Stats.USE_CAULDRON);
                    player.incrementStat(Stats.USED.getOrCreateStat(stack.getItem()));
                    world.setBlockState(pos, state.cycle(LeveledCauldronBlock.LEVEL));
                    world.playSound((PlayerEntity)null, pos, SoundEvents.ITEM_BOTTLE_EMPTY, SoundCategory.BLOCKS, 1.0F, 1.0F);
                    world.emitGameEvent((Entity)null, GameEvent.FLUID_PLACE, pos);
                }
                return ItemActionResult.success(world.isClient);
            } else {
                return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
        });
    }

    private static ItemActionResult emptyBarrel(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, ItemStack stack, ItemStack output, Predicate<BlockState> predicate, SoundEvent soundEvent) {
        if (!predicate.test(state)) {
            return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        } else {
            if (!world.isClient) {
                Item item = stack.getItem();
                player.setStackInHand(hand, ItemUsage.exchangeStack(stack, player, output));
                player.incrementStat(Stats.USE_CAULDRON);
                player.incrementStat(Stats.USED.getOrCreateStat(item));
                world.setBlockState(pos, BlockInit.WOODEN_BARREL.getDefaultState());
                world.playSound((PlayerEntity)null, pos, soundEvent, SoundCategory.BLOCKS, 1.0F, 1.0F);
                world.emitGameEvent((Entity)null, GameEvent.FLUID_PICKUP, pos);
            }

            return ItemActionResult.success(world.isClient);
        }
    }

    private static ItemActionResult fillBarrelWithWoodenBucket(World world, BlockPos pos, PlayerEntity player, Hand hand, ItemStack stack, BlockState state, SoundEvent soundEvent) {
        if (!world.isClient) {
            Item item = stack.getItem();
            player.setStackInHand(hand, ItemUsage.exchangeStack(stack, player, new ItemStack(ItemInit.WOODEN_BUCKET)));
            player.incrementStat(Stats.FILL_CAULDRON);
            player.incrementStat(Stats.USED.getOrCreateStat(item));
            world.setBlockState(pos, state);
            world.playSound((PlayerEntity)null, pos, soundEvent, SoundCategory.BLOCKS, 1.0F, 1.0F);
            world.emitGameEvent((Entity)null, GameEvent.FLUID_PLACE, pos);
        }

        return ItemActionResult.success(world.isClient);
    }
}
