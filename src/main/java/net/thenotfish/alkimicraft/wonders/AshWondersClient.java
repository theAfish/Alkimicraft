package net.thenotfish.alkimicraft.wonders;

import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.render.RenderLayer;

public final class AshWondersClient {
    private AshWondersClient() {}

    public static void init() {
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getCutout(), AshWonders.ORGAN, AshWonders.TREE, AshWonders.PIPE);
    }
}
