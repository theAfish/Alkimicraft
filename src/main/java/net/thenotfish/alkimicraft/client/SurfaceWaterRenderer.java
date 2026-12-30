package net.thenotfish.alkimicraft.client;

import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.PlantBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.fluid.Fluids;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.world.BlockView;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.fluid.StandingFluid;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.FluidInit;
import net.thenotfish.alkimicraft.water.SoilMoisture;
import net.thenotfish.alkimicraft.water.SurfaceWater;
import net.thenotfish.alkimicraft.world.LoadedChunks;

/** Draw the finite layer over the soil, including under standing crops. */
public final class SurfaceWaterRenderer {
    private record Patch(SurfaceWater state, long received, int previous) {}

    private static final Map<BlockPos, Patch> patches = new HashMap<>();

    public static void init() {
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> patches.clear());
        ClientChunkEvents.CHUNK_UNLOAD.register((world, chunk) -> {
            if (!patches.isEmpty()) patches.keySet().removeIf(pos -> ChunkPos.toLong(pos) == chunk.getPos().toLong());
        });
        ClientPlayNetworking.registerGlobalReceiver(SurfaceWater.ID, (state, ctx) -> {
            var world = ctx.client().world;
            if (world == null || world.getRegistryKey() != AlkimiCraft.WORLD_KEY) return;
            if (state.level() == 0 && state.moisture() == 0) patches.remove(state.soil());
            else {
                var old = patches.get(state.soil());
                int previous = old == null ? 0 : Math.abs(old.state.moisture());
                patches.put(state.soil(), new Patch(state, world.getTime(), previous));
            }
        });
        WorldRenderEvents.AFTER_ENTITIES.register(SurfaceWaterRenderer::render);
    }

    private static void render(WorldRenderContext ctx) {
        var world = ctx.world();
        if (patches.isEmpty() || world.getRegistryKey() != AlkimiCraft.WORLD_KEY) return;
        var matrices = ctx.matrixStack();
        var buffers = ctx.consumers();
        if (matrices == null || buffers == null) return;
        var client = MinecraftClient.getInstance();
        var camera = ctx.camera().getPos();
        float delta = client.getRenderTickCounter().getTickDelta(false);
        for (var patch : patches.values()) {
            var state = patch.state;
            var pos = state.soil();
            if (!pos.isWithinDistance(camera, 64) || !LoadedChunks.contains(world, pos)) continue;
            var above = pos.up();
            var cover = world.getBlockState(above);
            var ground = world.getBlockState(pos);
            int capacity = SoilMoisture.capacity(ground);
            if (capacity == 0) continue;
            matrices.push();
            float height = ground.isOf(Blocks.FARMLAND) ? 15 / 16f : 1;
            matrices.translate(pos.getX() + .5 - camera.x, pos.getY() + height - camera.y, pos.getZ() + .5 - camera.z);
            if (state.moisture() != 0) {
                float elapsed = world.getTime() - patch.received + delta;
                float amount = MathHelper.lerp(MathHelper.clamp(elapsed / 5f, 0, 1), patch.previous,
                        (float) Math.abs(state.moisture()));
                float wet = Math.min(1, amount / capacity);
                int tint = (Math.round(135 * wet) << 24) | (state.moisture() < 0 ? 0x1b1a04 : 0);
                shadeSoil(world, pos, ground, matrices, buffers.getBuffer(RenderLayer.getDebugQuads()), height, tint);
            }
            // Only a crop or a loose ash pile needs a shared film. Bare soil uses the fluid renderer.
            if (state.level() != 0 && cover.getFluidState().isEmpty()
                    && (cover.getBlock() instanceof PlantBlock || cover.isOf(BlockInit.LOOSE_ASH))) {
                var out = buffers.getBuffer(RenderLayer.getEntityTranslucentCull(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE));
                if (cover.isOf(BlockInit.LOOSE_ASH)) matrices.translate(0, .125, 0);
                int light = WorldRenderer.getLightmapCoordinates(world, above);
                var fluid = state.level() < 0 ? FluidInit.TOXIC_SEWAGE_STILL : Fluids.WATER;
                var handler = FluidRenderHandlerRegistry.INSTANCE.get(fluid);
                var sprites = handler.getFluidSprites(world, above, fluid.getDefaultState());
                int color = 0xff000000 | handler.getFluidColor(world, above, fluid.getDefaultState());
                float h = StandingFluid.height(state.level());
                float r = .499f;
                top(matrices.peek(), out, sprites[0], color, light, r, h);
                for (int side = 0; side < 4; side++) {
                    var m = matrices.peek();
                    vertex(m, out, sprites[1], color, light, -r, h, -r, .25f, .25f);
                    vertex(m, out, sprites[1], color, light, r, h, -r, .25f + r, .25f);
                    vertex(m, out, sprites[1], color, light, r, 0, -r, .25f + r, .25f + h / 2);
                    vertex(m, out, sprites[1], color, light, -r, 0, -r, .25f, .25f + h / 2);
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90));
                }
            }
            matrices.pop();
        }
    }

    // Darken the existing material evenly. Moisture affects opacity only, never the size of a face.
    private static void shadeSoil(BlockView world, BlockPos pos, BlockState ground, MatrixStack matrices,
                                  VertexConsumer out, float height, int tint) {
        matrices.push();
        matrices.translate(0, -height / 2, 0);
        matrices.scale(1, height, 1);
        for (var face : Direction.values()) {
            var neighbor = pos.offset(face);
            if (!Block.shouldDrawSide(ground, world, pos, face, neighbor)) continue;
            matrices.push();
            matrices.multiply(face.getRotationQuaternion());
            var m = matrices.peek();
            out.vertex(m, -.5f, .502f, -.5f).color(tint);
            out.vertex(m, -.5f, .502f,  .5f).color(tint);
            out.vertex(m,  .5f, .502f,  .5f).color(tint);
            out.vertex(m,  .5f, .502f, -.5f).color(tint);
            matrices.pop();
        }
        matrices.pop();
    }

    private static void top(MatrixStack.Entry m, VertexConsumer out, Sprite sprite, int color, int light,
                            float r, float y) {
        vertex(m, out, sprite, color, light, -r, y, -r, .5f-r, .5f-r);
        vertex(m, out, sprite, color, light, -r, y, r, .5f-r, .5f+r);
        vertex(m, out, sprite, color, light, r, y, r, .5f+r, .5f+r);
        vertex(m, out, sprite, color, light, r, y, -r, .5f+r, .5f-r);
    }

    private static void vertex(MatrixStack.Entry m, VertexConsumer out, Sprite sprite, int color, int light,
                               float x, float y, float z, float u, float v) {
        out.vertex(m, x, y, z).color(color)
                .texture(sprite.getFrameU(.001f + .998f * u), sprite.getFrameV(.001f + .998f * v))
                .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(m, 0, 1, 0);
    }
}
