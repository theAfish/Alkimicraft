package net.thenotfish.alkimicraft.utils;

import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.fluid.Fluid;
import net.minecraft.util.Identifier;
import net.thenotfish.alkimicraft.init.FluidInit;

public class FluidRenders {
    public static void defineRenders() {
        setupFluidRendering(FluidInit.TOXIC_SEWAGE_STILL, FluidInit.TOXIC_SEWAGE_FLOW, Identifier.of("alkimicraft", "toxic_sewage"), 0x8A8A6D);
        BlockRenderLayerMap.INSTANCE.putFluids(RenderLayer.getTranslucent(), FluidInit.TOXIC_SEWAGE_STILL, FluidInit.TOXIC_SEWAGE_FLOW);

    }

    public static void setupFluidRendering(Fluid still, Fluid flowing, Identifier textureFluidId, int color) {
        FluidRenderHandlerRegistry.INSTANCE.register(still, flowing,
                new net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler(
                        textureFluidId.withPath(path -> "block/" + path + "_still"),
                        textureFluidId.withPath(path -> "block/" + path + "_flow"), color));
    }
}
