package net.thenotfish.alkimicraft.utils;

import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.thenotfish.alkimicraft.client.renderer.block.entity.PackingTableBlockEntityRenderer;
import net.thenotfish.alkimicraft.client.renderer.block.entity.TipiFireEntityRenderer;
import net.thenotfish.alkimicraft.init.BlockEntityInit;

public class BlockEntityRenders {
    public static void defineRenders() {
        BlockEntityRendererRegistry.register(BlockEntityInit.TIPI_FIRE_ENTITY, TipiFireEntityRenderer::new);
        BlockEntityRendererRegistry.register(BlockEntityInit.PACKING_TABLE_BLOCK_ENTITY, PackingTableBlockEntityRenderer::new);
    }

}
