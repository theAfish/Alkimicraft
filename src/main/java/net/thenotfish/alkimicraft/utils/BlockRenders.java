package net.thenotfish.alkimicraft.utils;

import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.minecraft.block.Block;
import net.minecraft.client.color.world.BiomeColors;
import net.minecraft.client.render.RenderLayer;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.blocks.PlantVitality;

public class BlockRenders {

    public static void defineRenders() {
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getCutout(), BlockInit.DUST_NET, BlockInit.HARVEST_FRAME,
                BlockInit.PRESS, BlockInit.DRYING_RACK, BlockInit.SIEVE, BlockInit.WINNOWER);
        ColorProviderRegistry.BLOCK.register((state, view, pos, index) -> PlantVitality.tint(state),
                PlantVitality.blocks());
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getCutout(), BlockInit.EMBERBUD, BlockInit.CINDERMOSS,
                BlockInit.ASH_FUNGUS, BlockInit.CINDER_SPROUT, BlockInit.PLUMEGRASS, BlockInit.OCHRE_ROSETTE, BlockInit.FROSTBELL);
        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.ROCK_LICHEN, RenderLayer.getCutout());
        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.SAND_CRUST, RenderLayer.getCutout());
        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.LOAMY_SAND, RenderLayer.getCutoutMipped());
        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.GLASSWORT, RenderLayer.getCutout());
        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.RESURRECTION_GRASS, RenderLayer.getCutout());

        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.IRON_COBBLESTONE, RenderLayer.getCutoutMipped());
        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.POROUS_STONE, RenderLayer.getCutoutMipped());

        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.BLOCK_REED, RenderLayer.getCutoutMipped());
        ColorProviderRegistry.BLOCK.register((state, view, pos, tintIndex) -> 0xFFFFFF, BlockInit.BLOCK_REED);

        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.SNOW_LANTERN_PLANT, RenderLayer.getCutoutMipped());

        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.DESERT_POPLAR_SAPLING, RenderLayer.getCutoutMipped());

        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.ARTEMISIA_ARENARIA, RenderLayer.getCutoutMipped());

        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.IRON_ROOT_GRASS, RenderLayer.getCutoutMipped());

        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.SEA_BUCKTHORN, RenderLayer.getCutoutMipped());

        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.DESERT_POPLAR_LEAVES, RenderLayer.getCutoutMipped());
        ColorProviderRegistry.BLOCK.register((state, view, pos, tintIndex) -> 0xFFFFFF, BlockInit.DESERT_POPLAR_LEAVES);

        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.STAR_LAUREL_LEAVES, RenderLayer.getCutoutMipped());
//        ColorProviderRegistry.BLOCK.register((state, view, pos, tintIndex) -> 0x3a5d1d, BlockInit.STAR_LAUREL_LEAVES);

        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.JUJUBE_LEAVES, RenderLayer.getCutoutMipped());
//        ColorProviderRegistry.BLOCK.register((state, view, pos, tintIndex) -> 0x64D007, BlockInit.JUJUBE_LEAVES);

        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.JUJUBE_TOP, RenderLayer.getCutoutMipped());

        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.PENCIL_PLANT_TOP, RenderLayer.getCutoutMipped());

        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.FERTILE_BEANS, RenderLayer.getCutoutMipped());

        Block[] waterContainers = {BlockInit.WOODEN_BARREL_WATER, BlockInit.WATER_CISTERN,
                BlockInit.IRRIGATION_CHANNEL, BlockInit.STONE_CHANNEL, BlockInit.TERRACOTTA_CHANNEL};
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getTranslucent(), waterContainers);
        // Only water faces are tinted. The field book can render without a world or biome.
        ColorProviderRegistry.BLOCK.register((state, view, pos, tintIndex) ->
                view == null || pos == null ? 0x3f76e4 : BiomeColors.getWaterColor(view, pos), waterContainers);

        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.MICROSCOPE, RenderLayer.getCutoutMipped());

        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.WOODEN_BARREL_SEWAGE, RenderLayer.getTranslucent());
        ColorProviderRegistry.BLOCK.register((state, view, pos, tintIndex) -> 0xFFFFFF, BlockInit.WOODEN_BARREL_SEWAGE);

        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.SMALL_GOLD_BUD, RenderLayer.getCutoutMipped());
        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.MEDIUM_GOLD_BUD, RenderLayer.getCutoutMipped());
        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.LARGE_GOLD_BUD, RenderLayer.getCutoutMipped());
        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.GOLD_CLUSTER, RenderLayer.getCutoutMipped());

        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.COPPER_ELSHOLTZIA, RenderLayer.getCutoutMipped());

        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.DESERT_POPLAR_DOOR, RenderLayer.getCutoutMipped());
        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.FLOWERING_STAR_LAUREL_LEAVES, RenderLayer.getCutoutMipped());
        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.STAR_LAUREL_TRAPDOOR, RenderLayer.getCutoutMipped());
        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.STAR_LAUREL_DOOR, RenderLayer.getCutoutMipped());
        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.STAR_LAUREL_SAPLING, RenderLayer.getCutoutMipped());
        BlockRenderLayerMap.INSTANCE.putBlock(BlockInit.STAR_LAUREL_SEEDLING, RenderLayer.getCutoutMipped());

    }
}
