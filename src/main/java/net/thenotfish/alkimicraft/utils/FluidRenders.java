package net.thenotfish.alkimicraft.utils;

import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.fluid.Fluids;
import net.minecraft.fluid.Fluid;
import net.minecraft.util.Identifier;
import net.thenotfish.alkimicraft.init.FluidInit;

public class FluidRenders {
    public static void defineRenders() {
        setupFluidRendering(FluidInit.TOXIC_SEWAGE_STILL, FluidInit.TOXIC_SEWAGE_FLOW, Identifier.of("alkimicraft", "toxic_sewage"), 0xFFFFFF);
        BlockRenderLayerMap.INSTANCE.putFluids(RenderLayer.getTranslucent(), FluidInit.TOXIC_SEWAGE_STILL, FluidInit.TOXIC_SEWAGE_FLOW);
        var handlers = FluidRenderHandlerRegistry.INSTANCE;
        handlers.register(FluidInit.STANDING_WATER, handlers.get(Fluids.WATER));
        handlers.register(FluidInit.STANDING_SEWAGE, handlers.get(FluidInit.TOXIC_SEWAGE_STILL));
        BlockRenderLayerMap.INSTANCE.putFluids(RenderLayer.getTranslucent(), FluidInit.STANDING_WATER, FluidInit.STANDING_SEWAGE);

    }

    public static void setupFluidRendering(Fluid still, Fluid flowing, Identifier textureFluidId, int color) {
        FluidRenderHandlerRegistry.INSTANCE.register(still, flowing,
                new net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler(
                        textureFluidId.withPath(path -> "block/" + path + "_still"),
                        textureFluidId.withPath(path -> "block/" + path + "_flow"), color));
    }
}
