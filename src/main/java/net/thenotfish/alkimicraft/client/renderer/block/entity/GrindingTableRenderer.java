package net.thenotfish.alkimicraft.client.renderer.block.entity;

import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.RotationAxis;
import net.thenotfish.alkimicraft.blocks.GrindingTable;
import net.thenotfish.alkimicraft.blocks.entities.GrindingTableEntity;
import net.thenotfish.alkimicraft.init.ItemInit;

public final class GrindingTableRenderer implements BlockEntityRenderer<GrindingTableEntity> {
    private final ItemRenderer items;

    public GrindingTableRenderer(BlockEntityRendererFactory.Context context) {
        items = context.getItemRenderer();
    }

    @Override public void render(GrindingTableEntity table, float delta, MatrixStack matrices,
                                 VertexConsumerProvider vertices, int light, int overlay) {
        var feed = table.feed();
        var tray = table.tray();
        if (feed.isEmpty() && tray.isEmpty()) return;
        matrices.push();
        matrices.scale(1 / 16f, 1 / 16f, 1 / 16f);
        if (!feed.isEmpty()) {
            // The feed opening turns with the upper stone. Keep the centre pin clear.
            matrices.push();
            matrices.translate(8, 13, 8);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-90f * table.getCachedState().get(GrindingTable.PHASE)));
            if (feed.isOf(ItemInit.PEBBLE)) {
                for (int i = 0; i < Math.min(feed.getCount(), 3); i++) {
                    matrices.push();
                    matrices.translate(feed.getCount() == 1 ? 0 : (i - 1) * 1.2, .16 + i * .22, -2.6);
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(32f * i - 30f));
                    matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90));
                    matrices.scale(2.8f, 2.8f, 2.8f);
                    draw(table, feed, matrices, vertices, light, overlay);
                    matrices.pop();
                }
            } else {
                matrices.translate(0, .88, -2.6);
                matrices.scale(2.6f, 1.7f, 2.3f);
                draw(table, feed, matrices, vertices, light, overlay);
            }
            matrices.pop();
        }
        if (!tray.isEmpty()) {
            // Fill the space behind the tray lip without sharing any of its faces.
            float fill = (float) tray.getCount() / tray.getMaxCount();
            float height = 1.25f + .65f * fill;
            matrices.translate(8, 6.05 + height / 2, 1.25);
            matrices.scale(3.2f + fill * 2.5f, height, 1.3f);
            draw(table, tray, matrices, vertices, light, overlay);
        }
        matrices.pop();
    }

    private void draw(GrindingTableEntity table, ItemStack stack, MatrixStack matrices,
                      VertexConsumerProvider vertices, int light, int overlay) {
        items.renderItem(stack, ModelTransformationMode.NONE, light, overlay, matrices, vertices,
                table.getWorld(), (int) table.getPos().asLong());
    }
}
