package net.thenotfish.alkimicraft.client;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.debug.DebugRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.weather.ClimateMap;

/** World-space diagnostics. Only a server snapshot can enable this renderer. */
final class ClimateOverlay {
    private record Cell(double x, double y, double z, float length, int color, String label) {}
    private static final List<Cell> cells = new ArrayList<>();
    private static int ttl;
    private static boolean arrows;
    private static float dx, dz;

    static void init() {
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> cells.clear());
        ClientPlayNetworking.registerGlobalReceiver(ClimateMap.ID, (map, context) -> receive(map));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!cells.isEmpty() && (client.world == null || client.world.getRegistryKey() != AlkimiCraft.WORLD_KEY
                    || (!client.isPaused() && --ttl <= 0))) cells.clear();
        });
        WorldRenderEvents.AFTER_ENTITIES.register(ClimateOverlay::render);
    }

    private static void receive(ClimateMap map) {
        cells.clear();
        ttl = 45;
        arrows = !map.humidity();
        dx = MathHelper.cos(map.angle());
        dz = MathHelper.sin(map.angle());
        for (int i = 0; i < ClimateMap.SIDE * ClimateMap.SIDE; i++) {
            if (!map.valid(i)) continue;
            float strength = map.value(i);
            int color = map.humidity()
                    ? gradient(0xffcf8243, 0xff42e6ff, strength)
                    : gradient(0xff61eed2, 0xffff6235, strength);
            double x = map.center().getX() + i % ClimateMap.SIDE - ClimateMap.RADIUS + .5;
            double z = map.center().getZ() + i / ClimateMap.SIDE - ClimateMap.RADIUS + .5;
            cells.add(new Cell(x, map.y(i) + .23, z, .09f + strength * .33f, color,
                    Math.round(strength * 100) + "%"));
        }
    }

    private static int gradient(int start, int end, float f) {
        int color = 0xff000000;
        for (int shift = 0; shift < 24; shift += 8)
            color |= Math.round(MathHelper.lerp(f, (start >> shift) & 255, (end >> shift) & 255)) << shift;
        return color;
    }

    private static void render(WorldRenderContext context) {
        if (cells.isEmpty() || context.world().getRegistryKey() != AlkimiCraft.WORLD_KEY
                || MinecraftClient.getInstance().options.hudHidden) return;
        var matrices = context.matrixStack();
        var consumers = context.consumers();
        if (matrices == null || consumers == null) return;
        var camera = context.camera().getPos();
        var lines = consumers.getBuffer(RenderLayer.getLines());
        var m = matrices.peek();
        for (var cell : cells) {
            float x = (float)(cell.x - camera.x), y = (float)(cell.y - camera.y), z = (float)(cell.z - camera.z);
            float r = cell.length;
            if (arrows) {
                float tx = x + dx * r, tz = z + dz * r;
                line(m, lines, x - dx * r, y, z - dz * r, tx, tz, cell.color);
                if (r > .10f) {
                    line(m, lines, tx, y, tz, tx - dx * .11f + dz * .08f, tz - dz * .11f - dx * .08f, cell.color);
                    line(m, lines, tx, y, tz, tx - dx * .11f - dz * .08f, tz - dz * .11f + dx * .08f, cell.color);
                }
            } else {
                line(m, lines, x - r, y, z, x + r, z, cell.color);
                line(m, lines, x, y, z - r, x, z + r, cell.color);
            }
        }
        // Batch the lines first. Only label nearby cells, with normal terrain depth testing.
        for (var cell : cells) {
            if (camera.squaredDistanceTo(cell.x, cell.y, cell.z) > 19) continue;
            DebugRenderer.drawString(matrices, consumers, cell.label, cell.x, cell.y + .12, cell.z,
                    cell.color, .017f, true, 0, false);
        }
    }

    private static void line(MatrixStack.Entry m, VertexConsumer out, float x, float y, float z,
                             float tx, float tz, int color) {
        float nx = tx - x, nz = tz - z;
        float length = MathHelper.sqrt(nx * nx + nz * nz);
        out.vertex(m, x, y, z).color(color).normal(m, nx / length, 0, nz / length);
        out.vertex(m, tx, y, tz).color(color).normal(m, nx / length, 0, nz / length);
    }
}
