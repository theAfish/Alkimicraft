package net.thenotfish.alkimicraft.client.renderer.block.entity;

import net.minecraft.client.model.*;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.blocks.Winnower;
import net.thenotfish.alkimicraft.blocks.entities.WinnowerEntity;
import net.thenotfish.alkimicraft.client.DustWeather;
import net.thenotfish.alkimicraft.client.SortingGrain;
import net.thenotfish.alkimicraft.weather.AshWind;

/** Two split tails of fiber hang from the bindings. Only a through-draft lifts both of them. */
public final class WinnowerRenderer implements BlockEntityRenderer<WinnowerEntity> {
    private static final RenderLayer FIBER = RenderLayer.getEntitySolid(AlkimiCraft.id("textures/entity/winnower_fiber.png"));
    private final ModelPart[] parts = new ModelPart[3];

    public WinnowerRenderer(BlockEntityRendererFactory.Context context) {
        for (int i = 0; i < parts.length; i++) {
            var model = new ModelData();
            float w = 1.8f - i * .38f;
            model.getRoot().addChild("fiber", ModelPartBuilder.create().uv(0, i * 5)
                    .cuboid(-w / 2, -2, -.25f, w, 2, .5f), ModelTransform.NONE);
            parts[i] = TexturedModelData.of(model, 16, 16).createModel().getChild("fiber");
        }
    }

    @Override public void render(WinnowerEntity frame, float delta, MatrixStack matrices,
            VertexConsumerProvider vertices, int light, int overlay) {
        var world = frame.getWorld();
        if (world == null) return;
        var pos = frame.getPos();
        var wind = AshWind.forecast(world.getTime());
        if (frame.sample(wind, DustWeather.rainAt(pos.getX(), pos.getZ()) > .01f)) {
            var end = Winnower.driftEnd(world, pos, wind, frame.flow());
            SortingGrain.drift(pos, end.getX() - pos.getX(), end.getZ() - pos.getZ());
        }
        var axis = frame.getCachedState().get(Properties.HORIZONTAL_AXIS);
        boolean eastWest = axis == Direction.Axis.X;
        var outlet = Winnower.outlet(axis, wind);
        // At the mouth the air still runs between the boards. The outer tip flutters
        // a little into the crosswind without pointing at the next diagonal block.
        double along = Math.atan2(outlet.getOffsetX(), outlet.getOffsetZ());
        double cross = Math.IEEEremainder(Math.PI / 2 - wind.angle() - along, 2 * Math.PI);
        double speed = frame.flow() * .01;
        double t = world.getTime() % 10000 + delta + (pos.asLong() & 31);
        var buffer = vertices.getBuffer(FIBER);
        for (int side = -1; side <= 1; side += 2) {
            matrices.push();
            matrices.translate(.5 + (eastWest ? side * .45 : 0), .806, .5 + (eastWest ? 0 : side * .45));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotation((float) along));
            for (int i = 0; i < parts.length; i++) {
                double swing = Math.sin(t * (.21 + speed * .54) + side - i * 1.25);
                if (i > 0) matrices.multiply(RotationAxis.POSITIVE_Y.rotation((float) (speed * (.25 * cross + .12 * swing))));
                double bend = Math.min(1.32, speed * (3.15 - .18 * i)) + speed * swing * (.12 + .08 * i);
                matrices.push();
                matrices.multiply(RotationAxis.POSITIVE_X.rotation((float) -bend));
                parts[i].render(matrices, buffer, light, overlay);
                matrices.pop();
                matrices.translate(0, -.125 * Math.cos(bend), .125 * Math.sin(bend));
            }
            matrices.pop();
        }
    }

    @Override public int getRenderDistance() { return 24; }
}
