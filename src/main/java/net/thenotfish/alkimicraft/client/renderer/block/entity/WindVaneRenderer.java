package net.thenotfish.alkimicraft.client.renderer.block.entity;

import net.minecraft.client.model.*;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.blocks.entities.WindVaneEntity;
import net.thenotfish.alkimicraft.weather.AshWind;

public final class WindVaneRenderer implements BlockEntityRenderer<WindVaneEntity> {
    private static final RenderLayer WOOD = RenderLayer.getEntitySolid(AlkimiCraft.id("textures/entity/wind_vane.png"));
    private final ModelPart arrow;

    public WindVaneRenderer(BlockEntityRendererFactory.Context context) {
        var model = new ModelData();
        // The ochre point faces +X. The forked tail is made of three short split twigs.
        model.getRoot().addChild("arrow", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-3, -.5f, -.5f, 7, 1, 1)
                .uv(0, 3).cuboid(-1, -1, -1, 2, 2, 2)
                .uv(0, 8).cuboid(-7, -2.5f, -1, 2, 5, 2)
                .uv(0, 8).cuboid(-5, -2, -1, 1, 4, 2)
                .uv(0, 8).cuboid(-4, -1.5f, -1, 1, 3, 2)
                .uv(10, 8).cuboid(4, -2.5f, -1, 1, 5, 2)
                .uv(10, 8).cuboid(5, -1.5f, -1, 2, 3, 2)
                .uv(10, 8).cuboid(7, -.5f, -1, 1, 1, 2), ModelTransform.NONE);
        arrow = TexturedModelData.of(model, 32, 16).createModel().getChild("arrow");
    }

    @Override public void render(WindVaneEntity vane, float delta, MatrixStack matrices,
                                  VertexConsumerProvider vertices, int light, int overlay) {
        var world = vane.getWorld();
        if (world == null) return;
        long now = world.getTime();
        var wind = AshWind.forecast(now);
        float speed = vane.strength(wind);
        double t = (now % 100000) + delta;
        double angle = speed == 0 ? 0 : wind.angle() + speed * (.12 * Math.sin(t * .24) + .05 * Math.sin(t * .61));
        matrices.push();
        matrices.translate(.5, 13 / 16d, .5);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotation((float) -angle));
        arrow.render(matrices, vertices.getBuffer(WOOD), light, overlay);
        matrices.pop();
    }
}
