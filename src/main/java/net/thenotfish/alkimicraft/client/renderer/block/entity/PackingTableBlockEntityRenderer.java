package net.thenotfish.alkimicraft.client.renderer.block.entity;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.random.Random;
import net.thenotfish.alkimicraft.blocks.entities.PackingTableBlockEntity;

//@Environment(EnvType.CLIENT)
public class PackingTableBlockEntityRenderer implements BlockEntityRenderer<PackingTableBlockEntity> {
    private static final float[][] pos = new float[16][4];
    private static final Random random = Random.create();

    public PackingTableBlockEntityRenderer(BlockEntityRendererFactory.Context ctx) {

    }

    @Override
    public void render(PackingTableBlockEntity entity, float tickDelta, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, int overlay) {
        ItemStack stack = entity.getItemsWaitingPacked().get(0);
        int itemNum = stack.getCount();

        // 移动物品
        for (int i = 0; i < Math.min(itemNum, 16); i++) {
            matrices.push();
            if (!entity.getPackFinished()) {
                matrices.translate(pos[i][0], 0.9, pos[i][2]);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(pos[i][1]));
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0F));
                matrices.scale(pos[i][3], pos[i][3], pos[i][3]);
            } else {
                matrices.translate(0.5, 0.8, 0.5);
            }

            int lightAbove = WorldRenderer.getLightmapCoordinates(entity.getWorld(), entity.getPos().up());
            MinecraftClient.getInstance().getItemRenderer().renderItem(stack, ModelTransformationMode.GROUND, lightAbove, overlay, matrices, vertexConsumers, entity.getWorld(), (int) entity.getPos().asLong());
            matrices.pop();
        }

    }

    static {
        for (int i=0; i < pos.length; i++){
            pos[i][0] = random.nextFloat()*0.5f + 0.25f;
            pos[i][1] = random.nextFloat()*360f;
            pos[i][2] = random.nextFloat()*0.5f + 0.25f;
            pos[i][3] = random.nextFloat()*0.4f + 0.5f;
        }
    }

}
