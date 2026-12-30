package net.thenotfish.alkimicraft.utils;

import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.thenotfish.alkimicraft.client.GrindingGuide;
import net.thenotfish.alkimicraft.client.renderer.block.entity.GrindingTableRenderer;
import net.thenotfish.alkimicraft.client.renderer.block.entity.HarvestFrameRenderer;
import net.thenotfish.alkimicraft.client.renderer.block.entity.WindVaneRenderer;
import net.thenotfish.alkimicraft.client.renderer.block.entity.WinnowerRenderer;
import net.thenotfish.alkimicraft.client.renderer.block.entity.PackingTableBlockEntityRenderer;
import net.thenotfish.alkimicraft.client.renderer.block.entity.TipiFireEntityRenderer;
import net.thenotfish.alkimicraft.init.BlockEntityInit;

public class BlockEntityRenders {
    public static void defineRenders() {
        GrindingGuide.init();
        BlockEntityRendererRegistry.register(BlockEntityInit.WIND_VANE, WindVaneRenderer::new);
        BlockEntityRendererRegistry.register(BlockEntityInit.WINNOWER, WinnowerRenderer::new);
        BlockEntityRendererRegistry.register(BlockEntityInit.GRINDING_TABLE, GrindingTableRenderer::new);
        BlockEntityRendererRegistry.register(BlockEntityInit.HARVEST_FRAME, HarvestFrameRenderer::new);
        BlockEntityRendererRegistry.register(BlockEntityInit.TIPI_FIRE_ENTITY, TipiFireEntityRenderer::new);
        BlockEntityRendererRegistry.register(BlockEntityInit.PACKING_TABLE_BLOCK_ENTITY, PackingTableBlockEntityRenderer::new);
    }

}
