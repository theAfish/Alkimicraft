package net.thenotfish.alkimicraft.client;

import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.PlantBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.BlockView;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.init.BlockInit;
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
                var fluid = SurfaceWater.fluid(state.level());
                // FluidRenderer emits section-local vertices. Draw them at the occupied block without
                // replacing the crop, using exactly the same corners, sprites and light as open water.
                matrices.translate(-.5 - (above.getX() & 15), -(above.getY() & 15), -.5 - (above.getZ() & 15));
                var out = new FilmVertices(matrices.peek(), buffers.getBuffer(RenderLayer.getTranslucent()));
                client.getBlockRenderManager().renderFluid(above, world, out, fluid.getBlockState(), fluid);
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

    private record FilmVertices(MatrixStack.Entry matrix, VertexConsumer out) implements VertexConsumer {
        @Override public VertexConsumer vertex(float x, float y, float z) { return out.vertex(matrix, x, y, z); }
        @Override public VertexConsumer color(int r, int g, int b, int a) { return out.color(r, g, b, a); }
        @Override public VertexConsumer texture(float u, float v) { return out.texture(u, v); }
        @Override public VertexConsumer overlay(int u, int v) { return out.overlay(u, v); }
        @Override public VertexConsumer light(int u, int v) { return out.light(u, v); }
        @Override public VertexConsumer normal(float x, float y, float z) { return out.normal(x, y, z); }
    }
}
