package net.thenotfish.alkimicraft.wonders;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.MapColor;
import net.minecraft.block.PillarBlock;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.ChunkRegion;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.Chunk;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.blocks.AshBlock;
import net.thenotfish.alkimicraft.init.BlockInit;
import java.util.List;

/** Bound ash, harvested hanging veins and the two seed types can be carried. */
public final class AshWonders {
    public static final IntProperty THICKNESS = IntProperty.of("thickness", 1, 3);
    public static final BooleanProperty TIP = BooleanProperty.of("tip");
    public static final Block BOUND = register("bound_ash", new Block(earth().strength(.55f)));
    public static final Block CHANNEL = register("organ_channel", new PillarBlock(earth().strength(.7f)));
    public static final Block ROOT = register("inverted_root", new InvertedRootBlock(AbstractBlock.Settings.create()
            .nonOpaque().dynamicBounds().mapColor(MapColor.SPRUCE_BROWN).strength(1.3f).sounds(BlockSoundGroup.WOOD)));
    public static final Block PIPE = register("organ_pipe", new OrganPipe());
    public static final PioneerCrown ORGAN = register("wind_organ", new PioneerCrown(true));
    public static final PioneerCrown TREE = register("inverted_tree", new PioneerCrown(false));
    public static final Item ORGAN_SEED = seed("wind_organ_seed", ORGAN);
    public static final Item TREE_SEED = seed("inverted_tree_seed", TREE);

    private AshWonders() {}

    private static AbstractBlock.Settings earth() {
        return AbstractBlock.Settings.create().mapColor(MapColor.GRAY).sounds(BlockSoundGroup.ROOTED_DIRT);
    }

    private static <T extends Block> T register(String id, T block) {
        return Registry.register(Registries.BLOCK, AlkimiCraft.id(id), block);
    }

    private static Item seed(String id, Block block) {
        return Registry.register(Registries.ITEM, AlkimiCraft.id(id), new BlockItem(block, new Item.Settings()) {
            @Override public String getTranslationKey() { return getOrCreateTranslationKey(); }
            @Override public void appendTooltip(ItemStack stack, TooltipContext ctx, List<Text> lines, TooltipType type) {
                lines.add(Text.translatable("wonder." + id));
            }
        });
    }

    static boolean loose(BlockState state) {
        return state.isOf(BlockInit.ASH_BLOCK) && state.get(AshBlock.CLEANED) == 0;
    }

    public static void init() {
        Registry.register(Registries.ITEM, AlkimiCraft.id("bound_ash"), new BlockItem(BOUND, new Item.Settings()));
        Registry.register(Registries.ITEM, AlkimiCraft.id("inverted_root"), new BlockItem(ROOT, new Item.Settings()));
        PipeVoice.init();
        WonderCommand.init();
        // A second discovery path for players in previously generated areas.
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, be) -> {
            if (world.getRegistryKey() == AlkimiCraft.WORLD_KEY && !player.isCreative()
                    && loose(state) && world.getGameRules().getBoolean(net.minecraft.world.GameRules.DO_TILE_DROPS)
                    && world.random.nextInt(12) == 0) {
                var seed = world.random.nextBoolean() ? ORGAN_SEED : TREE_SEED;
                Block.dropStack(world, pos, seed.getDefaultStack());
                player.sendMessage(Text.translatable("wonder.find", seed.getName()), true);
            }
        });
    }

    // One local sample per new chunk. Only the seed is written during surface generation.
    public static void scatter(ChunkRegion region, Chunk chunk) {
        var cp = chunk.getPos();
        var rng = Random.create(region.getSeed() ^ MathHelper.hashCode(cp.x, 319, cp.z));
        if (rng.nextInt(20) != 0) return;
        int x = 3 + rng.nextInt(10), z = 3 + rng.nextInt(10);
        int y = chunk.sampleHeightmap(Heightmap.Type.WORLD_SURFACE_WG, x, z);
        var p = new BlockPos(cp.getStartX() + x, y + 1, cp.getStartZ() + z);
        if (!loose(chunk.getBlockState(p.down())) || !chunk.getBlockState(p).isAir()) return;
        var plant = rng.nextBoolean() ? ORGAN : TREE;
        chunk.setBlockState(p, plant.getDefaultState(), false);
        region.scheduleBlockTick(p, plant, 80 + rng.nextInt(140));
    }
}
