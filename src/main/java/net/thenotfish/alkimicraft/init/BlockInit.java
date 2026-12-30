package net.thenotfish.alkimicraft.init;

import java.util.HashMap;
import java.util.Map;
import java.util.function.ToIntFunction;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.fabricmc.fabric.api.registry.StrippableBlockRegistry;
import net.minecraft.block.*;
import net.minecraft.block.cauldron.CauldronBehavior;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.blocks.*;

public class BlockInit {
    // The barrel blocks keep these maps by reference during registration.
    public static final Map<Item, CauldronBehavior> EMPTY_BARREL_BEHAVIOR = new HashMap<>();
    public static final Map<Item, CauldronBehavior> WATER_BARREL_BEHAVIOR = new HashMap<>();
    public static final Map<Item, CauldronBehavior> SEWAGE_BARREL_BEHAVIOR = new HashMap<>();
    public static final CauldronBehavior BARREL_FILL_WITH_WATER = (state, world, pos, player, hand, stack) ->
            CauldronBehavior.fillCauldron(world, pos, player, hand, stack,
                    BlockInit.WOODEN_BARREL_WATER.getDefaultState().with(LeveledBarrel.LEVEL, 3),
                    SoundEvents.ITEM_BUCKET_EMPTY);

//    public static final TestPlant TEST_PLANT = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "test_plant"), new TestPlant(AbstractBlock.Settings.create().mapColor(MapColor.DARK_GREEN).noCollision().ticksRandomly().strength(0.0F, 0.0F).sounds(BlockSoundGroup.CROP).nonOpaque()));
    public static Block TOXIC_SEWAGE = register("toxic_sewage",
            new BlockSewage(FluidInit.TOXIC_SEWAGE_STILL, AbstractBlock.Settings.copy(Blocks.WATER).dropsNothing()){});
    public static final StandingWaterBlock STANDING_WATER = register("standing_water",
            new StandingWaterBlock(AbstractBlock.Settings.create().mapColor(MapColor.WATER_BLUE)
                    .liquid().noCollision().strength(100).dropsNothing().pistonBehavior(PistonBehavior.BLOCK)));
//    public static Block SALTY_WATER = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "salty_water"), new FluidBlock(FluidInit.SALTY_WATER_STILL, AbstractBlock.Settings.copy(Blocks.WATER).dropsNothing()){});
//    public static Block FRESH_WATER = Registry.register(Registries.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "fresh_water"), new FluidBlock(FluidInit.FRESH_WATER_STILL, AbstractBlock.Settings.copy(Blocks.WATER).dropsNothing()){});

    public static final BlockReed BLOCK_REED = register("reed_block", new BlockReed(saplingSettings().nonOpaque()));
    public static Block LOAMY_SAND = register("loamy_sand", new LoamySandBlock(loamSettings()));
    public static final PoplarRootBlock POPLAR_ROOT = register("poplar_root",
            new PoplarRootBlock(AbstractBlock.Settings.copy(LOAMY_SAND).ticksRandomly()));
    public static Block SANDY_LOAM = register("sandy_loam", new Block(loamSettings()));
    public static Block BARREN_LOAM = register("barren_loam", new Block(loamSettings()));
    public static Block SEDIMENTARY_ROCK = register("sedimentary_rock",
            new Block(stoneSettings(MapColor.STONE_GRAY, 1.5F, 6.0F)));
    public static final Block CALCAREOUS_SANDSTONE = register("calcareous_sandstone",
            new Block(stoneSettings(MapColor.OAK_TAN, 1.8F, 6.0F)));
    public static final Block SILTSTONE = register("siltstone",
            new Block(stoneSettings(MapColor.TERRACOTTA_WHITE, 0.9F, 4.0F)));
    public static final Block ASH_FUNGUS = register("ash_fungus",
            new AshRelic(AbstractBlock.Settings.create().noCollision().nonOpaque().breakInstantly().sounds(BlockSoundGroup.FUNGUS)));
    public static final Block CINDER_SPROUT = register("cinder_sprout",
            new AshRelic(AbstractBlock.Settings.create().noCollision().nonOpaque().breakInstantly().sounds(BlockSoundGroup.GRASS)));
    public static final Block LOOSE_ASH = register("loose_ash",
            new LooseAsh(AbstractBlock.Settings.create().nonOpaque().noCollision().strength(.08f).sounds(BlockSoundGroup.SAND)));
    public static final Block STONE_PILE = register("stone_pile",
            new StonePile(AbstractBlock.Settings.create().nonOpaque().strength(.4f).sounds(BlockSoundGroup.STONE)));
    public static Block ASH_BLOCK = register("ash_block",
            new AshBlock(AbstractBlock.Settings.create().mapColor(MapColor.BLACK).strength(0.5F).sounds(BlockSoundGroup.SAND)));
    public static Block CHARRED_LOG = register("charred_log", createLogBlock(MapColor.BLACK, MapColor.SPRUCE_BROWN));

    public static Block SPARSE_GRASS_BLOCK = register("sparse_grass_block",
            new SparseGrassBlock(AbstractBlock.Settings.create().mapColor(MapColor.PALE_GREEN)
                    .ticksRandomly().strength(0.9F).sounds(BlockSoundGroup.GRAVEL)));

    public static Block POROUS_STONE = register("porous_stone",
            new BlockPorousStone(stoneSettings(MapColor.STONE_GRAY, 1.2F, 6.0F)));
    public static Block IRON_COBBLESTONE = register("iron_cobblestone",
            new BlockIronCobblestone(stoneSettings(MapColor.STONE_GRAY, 1.5F, 6.0F)));

    public static Block ARTEMISIA_ARENARIA = register("artemisia_arenaria", new BlockArtemisiaArenaria(cropSettings()));
    public static Block IRON_ROOT_GRASS = register("iron_root_grass", new BlockIronRootGrass(cropSettings()));
    public static Block FERTILE_BEANS = register("fertile_beans", new FertileBeans(cropSettings()));
    public static Block SNOW_LANTERN_PLANT = register("snow_lantern_plant",
            new SnowLanternPlant(cropSettings().luminance(createLightLevelFromLitBlockState(6))));

    public static Block DESERT_POPLAR_LEAVES = register("desert_poplar_leaves",
            createLeavesBlock(BlockSoundGroup.GRASS));
    public static Block DESERT_POPLAR_LOG = register("desert_poplar_log",
            createLogBlock(MapColor.OAK_TAN, MapColor.SPRUCE_BROWN));
    public static Block STRIPPED_DESERT_POPLAR_LOG = register("stripped_desert_poplar_log",
            createLogBlock(MapColor.OAK_TAN, MapColor.YELLOW));
    public static Block DESERT_POPLAR_SAPLING = register("desert_poplar_sapling",
            new DesertPoplarSaplingBlock(StructureInit.DESERT_POPLAR, saplingSettings()));
    public static Block DESERT_POPLAR_PLANKS = register("desert_poplar_planks", new Block(woodSettings()));
    public static Block DESERT_POPLAR_STAIRS = register("desert_poplar_stairs",
            new StairsBlock(DESERT_POPLAR_PLANKS.getDefaultState(), AbstractBlock.Settings.copy(Blocks.OAK_STAIRS)){});
    public static Block DESERT_POPLAR_SLAB = register("desert_poplar_slab",
            new SlabBlock(AbstractBlock.Settings.copy(Blocks.OAK_SLAB)));
    public static Block DESERT_POPLAR_FENCE = register("desert_poplar_fence",
            new FenceBlock(AbstractBlock.Settings.copy(Blocks.OAK_FENCE)));
    public static Block DESERT_POPLAR_FENCE_GATE = register("desert_poplar_fence_gate",
            new FenceGateBlock(WoodType.OAK, AbstractBlock.Settings.copy(Blocks.OAK_FENCE_GATE)));
    public static Block DESERT_POPLAR_BUTTON = register("desert_poplar_button",
            new ButtonBlock(BlockSetType.OAK, 30, AbstractBlock.Settings.copy(Blocks.OAK_BUTTON)){});
    public static Block DESERT_POPLAR_PRESSURE_PLATE = register("desert_poplar_pressure_plate",
            new PressurePlateBlock(BlockSetType.OAK, AbstractBlock.Settings.copy(Blocks.OAK_PRESSURE_PLATE)){});
    public static Block DESERT_POPLAR_TRAPDOOR = register("desert_poplar_trapdoor",
            new TrapdoorBlock(BlockSetType.OAK, AbstractBlock.Settings.copy(Blocks.OAK_TRAPDOOR)){});
    public static Block DESERT_POPLAR_DOOR = register("desert_poplar_door",
            new DoorBlock(BlockSetType.OAK, AbstractBlock.Settings.copy(Blocks.OAK_DOOR)){});

    public static Block JUJUBE_LEAVES = register("jujube_leaves", createLeavesBlock(BlockSoundGroup.GRASS));
    public static JujubeLog JUJUBE_LOG = register("jujube_log",
            new JujubeLog(woodSettings(0.5F).nonOpaque()));
    public static JujubeTreeTop JUJUBE_TOP = register("jujube_top",
            new JujubeTreeTop(shootSettings().noCollision()));
    public static Block JUJUBE_PLANKS = register("jujube_planks", new Block(woodSettings()));
    public static Block JUJUBE_STAIRS = register("jujube_stairs",
            new StairsBlock(JUJUBE_PLANKS.getDefaultState(), AbstractBlock.Settings.copy(Blocks.OAK_STAIRS)){});
    public static Block JUJUBE_SLAB = register("jujube_slab",
            new SlabBlock(AbstractBlock.Settings.copy(Blocks.OAK_SLAB)));

    public static Block SEA_BUCKTHORN = register("sea_buckthorn", new SeaBuckthorn(cropSettings()));
    public static Block PENCIL_PLANT = register("pencil_plant",
            new PencilPlant(woodSettings(0.4F).nonOpaque()));
    public static Block PENCIL_PLANT_TOP = register("pencil_plant_top",
            new PencilPlantTop((PencilPlant) PENCIL_PLANT, shootSettings()));
    public static Block PENCIL_PLANT_PLANKS = register("pencil_plant_planks", new PencilPlantPlanks(woodSettings()));
    public static Block DETOXIFIED_PENCIL_PLANT_PLANKS = register("detoxified_pencil_plant_planks",
            new Block(woodSettings()));
    public static Block DETOXIFIED_PENCIL_PLANT_STAIRS = register("detoxified_pencil_plant_stairs",
            new StairsBlock(DETOXIFIED_PENCIL_PLANT_PLANKS.getDefaultState(), AbstractBlock.Settings.copy(Blocks.OAK_STAIRS)){});
    public static Block DETOXIFIED_PENCIL_PLANT_SLAB = register("detoxified_pencil_plant_slab",
            new SlabBlock(AbstractBlock.Settings.copy(Blocks.OAK_SLAB)));

    public static Block STAR_LAUREL_LOG = register("star_laurel/star_laurel_log",
            createLogBlock(MapColor.OAK_TAN, MapColor.GRAY));
    public static Block STAR_LAUREL_LEAVES = register("star_laurel/star_laurel_leaves",
            createLeavesBlock(BlockSoundGroup.GRASS));
    public static Block FLOWERING_STAR_LAUREL_LEAVES = register("star_laurel/flowering_star_laurel_leaves",
            new FloweringStarLaurelLeaves(leafSettings(BlockSoundGroup.GRASS).luminance(createLightLevelFromLitBlockState(5))));
    public static Block STAR_LAUREL_PLANKS = register("star_laurel/star_laurel_planks", new Block(woodSettings()));
    public static Block STRIPPED_STAR_LAUREL_LOG = register("star_laurel/stripped_star_laurel_log",
            createLogBlock(MapColor.OAK_TAN, MapColor.YELLOW));
    public static Block STAR_LAUREL_SAPLING = register("star_laurel/star_laurel_sapling",
            new StarLaurelSapling(StructureInit.STAR_LAUREL, saplingSettings()));
    public static Block STAR_LAUREL_SEEDLING = register("star_laurel/star_laurel_seedling",
            new StarLaurelSeedling(saplingSettings()));
    public static Block STAR_LAUREL_STAIRS = register("star_laurel/star_laurel_stairs",
            new StairsBlock(STAR_LAUREL_PLANKS.getDefaultState(), AbstractBlock.Settings.copy(Blocks.OAK_STAIRS)){});
    public static Block STAR_LAUREL_SLAB = register("star_laurel/star_laurel_slab",
            new SlabBlock(AbstractBlock.Settings.copy(Blocks.OAK_SLAB)));
    public static Block STAR_LAUREL_FENCE = register("star_laurel/star_laurel_fence",
            new FenceBlock(AbstractBlock.Settings.copy(Blocks.OAK_FENCE)));
    public static Block STAR_LAUREL_FENCE_GATE = register("star_laurel/star_laurel_fence_gate",
            new FenceGateBlock(WoodType.OAK, AbstractBlock.Settings.copy(Blocks.OAK_FENCE_GATE)));
    public static Block STAR_LAUREL_BUTTON = register("star_laurel/star_laurel_button",
            new ButtonBlock(BlockSetType.OAK, 30, AbstractBlock.Settings.copy(Blocks.OAK_BUTTON)){});
    public static Block STAR_LAUREL_PRESSURE_PLATE = register("star_laurel/star_laurel_pressure_plate",
            new PressurePlateBlock(BlockSetType.OAK, AbstractBlock.Settings.copy(Blocks.OAK_PRESSURE_PLATE)){});
    public static Block STAR_LAUREL_TRAPDOOR = register("star_laurel/star_laurel_trapdoor",
            new TrapdoorBlock(BlockSetType.OAK, AbstractBlock.Settings.copy(Blocks.OAK_TRAPDOOR)){});
    public static Block STAR_LAUREL_DOOR = register("star_laurel/star_laurel_door",
            new DoorBlock(BlockSetType.OAK, AbstractBlock.Settings.copy(Blocks.OAK_DOOR)){});

    public static final Block KINDLING = register("kindling", new Kindling());
    public static Block TIPI_FIRE = register("tipi_fire",
            new TipiFire(true, 1, woodSettings().luminance(createLightLevelFromLitBlockState(10)).nonOpaque()));
    public static Block PACKING_TABLE = register("packing_table", new PackingTableBlock(woodSettings()));
    public static final Block PACKED_STICKS = register("packed_sticks",
            createLogBlock(MapColor.OAK_TAN, MapColor.OAK_TAN));

    public static final Block WOODEN_BARREL = register("wooden_barrel", new WoodenBarrel(woodSettings()));
    public static final Block WOODEN_BARREL_WATER = register("wooden_barrel_water",
            new LeveledBarrel(woodSettings(), LeveledBarrel.RAIN_PREDICATE, WATER_BARREL_BEHAVIOR));
    public static final Block WOODEN_BARREL_SEWAGE = register("wooden_barrel_sewage",
            new LeveledBarrel(woodSettings(), LeveledBarrel.RAIN_PREDICATE, SEWAGE_BARREL_BEHAVIOR));
    public static final WaterCistern WATER_CISTERN = register("water_cistern",
            new WaterCistern(woodSettings().nonOpaque().pistonBehavior(PistonBehavior.BLOCK)));
    public static final IrrigationChannel IRRIGATION_CHANNEL = register("irrigation_channel",
            new IrrigationChannel(woodSettings(.65f).nonOpaque().pistonBehavior(PistonBehavior.BLOCK), 6));
    public static final IrrigationChannel STONE_CHANNEL = register("stone_channel",
            new IrrigationChannel(AbstractBlock.Settings.copy(Blocks.COBBLESTONE).nonOpaque().pistonBehavior(PistonBehavior.BLOCK), 4));
    public static final IrrigationChannel TERRACOTTA_CHANNEL = register("terracotta_channel",
            new IrrigationChannel(AbstractBlock.Settings.copy(Blocks.TERRACOTTA).nonOpaque().pistonBehavior(PistonBehavior.BLOCK), 3));

    public static Block SMALL_GOLD_BUD = register("small_gold_bud", new AmethystClusterBlock(3, 3, goldSettings()));
    public static Block MEDIUM_GOLD_BUD = register("medium_gold_bud", new AmethystClusterBlock(4, 3, goldSettings()));
    public static Block LARGE_GOLD_BUD = register("large_gold_bud", new AmethystClusterBlock(5, 3, goldSettings()));
    public static Block GOLD_CLUSTER = register("gold_cluster", new AmethystClusterBlock(7, 4, goldSettings()));
    public static Block GOLD_ORE_DEPOSIT = register("gold_ore_deposit",
            new BuddingOreBlock(goldSettings().ticksRandomly().pistonBehavior(PistonBehavior.DESTROY),
                    SMALL_GOLD_BUD, MEDIUM_GOLD_BUD, LARGE_GOLD_BUD, GOLD_CLUSTER));

    public static Block COPPER_ELSHOLTZIA = register("copper_elsholtzia",
            new CopperElsholtzia(AbstractBlock.Settings.create().mapColor(MapColor.DARK_GREEN)
                    .strength(0.2f).ticksRandomly().sounds(BlockSoundGroup.GRASS).nonOpaque().noCollision()));

    public static Block MICROSCOPE = register("microscope",
            new Microscope(AbstractBlock.Settings.create().mapColor(MapColor.PURPLE)
                    .strength(0.2f).sounds(BlockSoundGroup.ANCIENT_DEBRIS).nonOpaque()));

    public static final Block SALINE_SAND = register("saline_sand",
            new Block(AbstractBlock.Settings.create().strength(0.6f).sounds(BlockSoundGroup.SAND)));
    public static final Block PRESS = register("plume_press", new PressBlock());
    public static final Block STONE_MORTAR = register("stone_mortar", new StoneMortar());
    public static final Block GRINDING_TABLE = register("grinding_table", new GrindingTable());
    public static final Block DUST_NET = register("dust_net", new DustNet());
    public static final Sieve SIEVE = register("sieve", new Sieve());
    public static final Block WINNOWER = register("winnower", new Winnower());
    public static final Block HARVEST_FRAME = register("harvest_frame", new HarvestFrame());
    public static final Block BRUSH_BARRIER = register("brush_barrier", new BrushBarrier());
    public static final Block BRANCH_POST = register("branch_post", new BranchPost());
    public static final Block BRANCH_BEAM = register("branch_beam", new BranchSpan(BranchSpan.Kind.BEAM));
    public static final Block WATTLE_WALL = register("wattle_wall", new BranchSpan(BranchSpan.Kind.WALL));
    public static final Block BRANCH_LATTICE = register("branch_lattice", new BranchSpan(BranchSpan.Kind.LATTICE));
    public static final Block BRANCH_DECK = register("branch_deck", new BranchDeck());
    public static final Block BRANCH_ROOF = register("branch_roof", new BranchRoof());
    public static final Block BRANCH_LADDER = register("branch_ladder", new BranchLadder());
    public static final Block WIND_VANE = register("wind_vane", new WindVane());
    public static final Block STICK_RACK = register("stick_rack", new StickRack());
    public static final Block DRYING_RACK = register("drying_rack", new DryingRack());
    public static final Block EMBERBUD = register("emberbud", new WindPioneer(AshPioneer.Kind.EMBERBUD));
    public static final Block CINDERMOSS = register("cindermoss", new WindPioneer(AshPioneer.Kind.CINDERMOSS));
    public static final Block PLUMEGRASS = register("plumegrass", new PlumeDew());
    public static final Block OCHRE_ROSETTE = register("ochre_rosette", new AshPioneer(AshPioneer.Kind.OCHRE_ROSETTE));
    public static final Block FROSTBELL = register("frostbell", new AshPioneer(AshPioneer.Kind.FROSTBELL));
    public static final Block ROCK_LICHEN = register("rock_lichen", new RockLichenBlock());
    public static final Block SAND_CRUST = register("sand_crust", new PioneerPlant(PioneerPlant.Kind.CRUST));
    public static final Block GLASSWORT = register("glasswort", new PioneerPlant(PioneerPlant.Kind.GLASSWORT));
    public static final Block RESURRECTION_GRASS = register("resurrection_grass",
            new PioneerPlant(PioneerPlant.Kind.RESURRECTION));

    private static <T extends Block> T register(String path, T block) {
        return Registry.register(Registries.BLOCK, AlkimiCraft.id(path), block);
    }

    // Settings are mutable. Every block must get a fresh builder.
    private static AbstractBlock.Settings stoneSettings(MapColor color, float hardness, float resistance) {
        return AbstractBlock.Settings.create().mapColor(color).strength(hardness, resistance)
                .sounds(BlockSoundGroup.STONE).requiresTool();
    }

    private static AbstractBlock.Settings loamSettings() {
        return AbstractBlock.Settings.create().mapColor(MapColor.DIRT_BROWN)
                .strength(0.5F).sounds(BlockSoundGroup.GRAVEL);
    }

    private static AbstractBlock.Settings cropSettings() {
        return AbstractBlock.Settings.create().mapColor(MapColor.DARK_GREEN).noCollision().ticksRandomly()
                .sounds(BlockSoundGroup.CROP).nonOpaque();
    }

    private static AbstractBlock.Settings saplingSettings() {
        return AbstractBlock.Settings.create().mapColor(MapColor.DARK_GREEN).noCollision().ticksRandomly()
                .breakInstantly().sounds(BlockSoundGroup.GRASS);
    }

    private static AbstractBlock.Settings woodSettings() {
        return woodSettings(1f);
    }

    private static AbstractBlock.Settings woodSettings(float strength) {
        return AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).burnable()
                .strength(strength).sounds(BlockSoundGroup.WOOD);
    }

    private static AbstractBlock.Settings shootSettings() {
        return AbstractBlock.Settings.create().mapColor(MapColor.DARK_GREEN).ticksRandomly()
                .strength(0.4F).sounds(BlockSoundGroup.WOOD).nonOpaque();
    }

    private static AbstractBlock.Settings goldSettings() {
        return AbstractBlock.Settings.create().mapColor(MapColor.IRON_GRAY).strength(1.5f);
    }

    public static void init() {
        initializeCauldron();
        addFlammables();
        addStrippedLogs();
    }

    private static void addFlammables() {
        flammable(10, 20, BRANCH_POST, BRANCH_BEAM, WATTLE_WALL, BRANCH_LATTICE, BRANCH_DECK,
                BRANCH_ROOF, BRANCH_LADDER, WIND_VANE, STICK_RACK, DRYING_RACK);
        flammable(5, 5, DESERT_POPLAR_LOG, DESERT_POPLAR_LEAVES, STRIPPED_DESERT_POPLAR_LOG,
                DESERT_POPLAR_PLANKS, DESERT_POPLAR_STAIRS, DESERT_POPLAR_SLAB,
                JUJUBE_LEAVES, JUJUBE_LOG, JUJUBE_PLANKS, JUJUBE_SLAB, JUJUBE_STAIRS);
        flammable(10, 10, PENCIL_PLANT_PLANKS);
        flammable(10, 5, PENCIL_PLANT);
        flammable(5, 5, DETOXIFIED_PENCIL_PLANT_PLANKS, DETOXIFIED_PENCIL_PLANT_STAIRS,
                DETOXIFIED_PENCIL_PLANT_SLAB, STAR_LAUREL_LOG, STAR_LAUREL_LEAVES,
                STRIPPED_STAR_LAUREL_LOG, STAR_LAUREL_PLANKS, STAR_LAUREL_STAIRS, STAR_LAUREL_SLAB, PACKED_STICKS);
    }

    private static void flammable(int burn, int spread, Block... blocks) {
        var registry = FlammableBlockRegistry.getDefaultInstance();
        for (var block : blocks) registry.add(block, burn, spread);
    }

    private static void addStrippedLogs() {
        StrippableBlockRegistry.register(DESERT_POPLAR_LOG, STRIPPED_DESERT_POPLAR_LOG);
        StrippableBlockRegistry.register(STAR_LAUREL_LOG, STRIPPED_STAR_LAUREL_LOG);
    }

    private static ToIntFunction<BlockState> createLightLevelFromLitBlockState(int litLevel) {
        return state -> state.get(Properties.LIT) ? litLevel : 0;
    }

    private static LeavesBlock createLeavesBlock(BlockSoundGroup soundGroup) {
        return new LeavesBlock(leafSettings(soundGroup));
    }

    private static AbstractBlock.Settings leafSettings(BlockSoundGroup soundGroup) {
        return AbstractBlock.Settings.create().mapColor(MapColor.DARK_GREEN).burnable().strength(0.2F)
                .ticksRandomly().sounds(soundGroup).nonOpaque().allowsSpawning(BlockInit::canSpawnOnLeaves)
                .suffocates(BlockInit::never).blockVision(BlockInit::never);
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

    public static void initializeCauldron() {
        BarrelInteractions.register();
    }
}
