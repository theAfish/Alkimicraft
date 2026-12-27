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
import net.thenotfish.alkimicraft.blocks.HarvestFrame;
import net.thenotfish.alkimicraft.blocks.entities.HarvestFrameEntity;

public final class HarvestFrameRenderer implements BlockEntityRenderer<HarvestFrameEntity> {
    private static final RenderLayer LAYER = RenderLayer.getEntitySolid(
            AlkimiCraft.id("textures/entity/harvest_frame.png"));
    private final ModelPart lines, blade;

    public HarvestFrameRenderer(BlockEntityRendererFactory.Context context) {
        var model = new ModelData();
        model.getRoot().addChild("lines", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-4.5f, 12.5f, 0, 1, 1, 16)
                .uv(0, 0).cuboid(3.5f, 12.5f, 0, 1, 1, 16), ModelTransform.NONE);
        model.getRoot().addChild("blade", ModelPartBuilder.create()
                .uv(0, 18).cuboid(-6, 12, -1, 12, 2, 3)
                .uv(0, 25).cuboid(-6, 12, -3, 12, 1, 2), ModelTransform.NONE);
        var parts = TexturedModelData.of(model, 64, 32).createModel();
        lines = parts.getChild("lines");
        blade = parts.getChild("blade");
    }

    @Override public boolean rendersOutsideBoundingBox(HarvestFrameEntity frame) { return true; }

    @Override public void render(HarvestFrameEntity frame, float delta, MatrixStack matrices,
                                  VertexConsumerProvider vertices, int light, int overlay) {
        var world = frame.getWorld();
        var dir = frame.getCachedState().get(Properties.HORIZONTAL_FACING);
        // Only one end draws the ropes. Either end can pull the sliding cutter.
        boolean ropes = dir.getDirection() == Direction.AxisDirection.POSITIVE;
        float offset = frame.bladeOffset(delta);
        if (world == null || (!ropes && offset <= 0)) return;
        int span = HarvestFrame.span(world, frame.getPos(), dir);
        if (span == 0) return;
        var buffer = vertices.getBuffer(LAYER);
        matrices.push();
        matrices.translate(.5, 0, .5);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-dir.asRotation()));
        if (ropes) {
            matrices.push();
            for (int i = 0; i < span; i++) {
                lines.render(matrices, buffer, light, overlay);
                matrices.translate(0, 0, 1);
            }
            matrices.pop();
        }
        if (offset > 0 && offset <= span) {
            // Keep the lip (3 px) outside the drums (2.5 px) at both ends of the stroke.
            matrices.translate(0, 0, Math.clamp(offset, .375f, span - .375f));
            blade.render(matrices, buffer, light, overlay);
        }
        matrices.pop();
    }
}
