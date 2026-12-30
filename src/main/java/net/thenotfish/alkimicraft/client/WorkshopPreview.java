package net.thenotfish.alkimicraft.client;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.*;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.blocks.HarvestFrame;
import net.thenotfish.alkimicraft.blocks.SortingBlock;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.items.HarvestFrameItem;
import net.thenotfish.alkimicraft.weather.AshWind;
import net.thenotfish.alkimicraft.world.LoadedChunks;

import static net.minecraft.state.property.Properties.HORIZONTAL_FACING;

/** Placement ghosts use baked models and the same target as the actual click. */
public final class WorkshopPreview {
    private static final int VALID = 0xff82ffe1, INVALID = 0xffff755d;

    public static void init() {
        SortingBlock.setGrainEffect(SortingGrain::scatter);
        WorldRenderEvents.AFTER_ENTITIES.register(WorkshopPreview::render);
    }

    private static boolean tool(ItemStack stack) {
        return stack.isOf(ItemInit.HARVEST_FRAME) || stack.isOf(ItemInit.DUST_NET)
                || stack.isOf(ItemInit.SIEVE) || stack.isOf(ItemInit.WINNOWER)
                || stack.isOf(ItemInit.STONE_MORTAR) || stack.isOf(ItemInit.GRINDING_TABLE)
                || stack.isOf(ItemInit.BRANCH_BEAM) || stack.isOf(ItemInit.BRANCH_ROOF)
                || stack.isOf(ItemInit.BRANCH_DECK) || stack.isOf(ItemInit.WATTLE_WALL)
                || stack.isOf(ItemInit.BRANCH_LATTICE) || stack.isOf(ItemInit.WIND_VANE)
                || stack.isOf(ItemInit.STICK_RACK) || stack.isOf(ItemInit.DRYING_RACK);
    }

    private static void render(WorldRenderContext context) {
        var client = MinecraftClient.getInstance();
        var player = client.player;
        var matrices = context.matrixStack();
        var buffers = context.consumers();
        if (player == null || player.isSpectator() || !player.canModifyBlocks() || client.options.hudHidden
                || matrices == null || buffers == null || client.currentScreen != null) return;
        var hand = tool(player.getMainHandStack()) ? Hand.MAIN_HAND : Hand.OFF_HAND;
        var stack = player.getStackInHand(hand);
        if (!tool(stack)) return;
        var world = context.world();
        var item = (BlockItem) stack.getItem();
        var first = item instanceof HarvestFrameItem ? HarvestFrameItem.first(player) : null;
        if (first != null && player.isSneaking()) return;
        BlockPos target = null;
        BlockState state = null;
        if (client.crosshairTarget instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                && !(item instanceof HarvestFrameItem && world.getBlockState(hit.getBlockPos()).isOf(BlockInit.HARVEST_FRAME))) {
            var ctx = new ItemPlacementContext(player, hand, stack, hit);
            target = ctx.getBlockPos();
            if (ctx.canPlace() && !world.isOutOfHeightLimit(target) && world.canPlayerModifyAt(player, target)) {
                if (item instanceof HarvestFrameItem frame) state = frame.getPlacementState(ctx);
                else {
                    state = item.getBlock().getPlacementState(ctx);
                    if (state != null && (!state.canPlaceAt(world, target)
                            || !world.canPlace(state, target, ShapeContext.of(player)))) state = null;
                }
            }
        }
        if (target == null && first == null) return;

        var camera = context.camera().getPos();
        matrices.push();
        var origin = first != null ? first : target;
        matrices.translate(origin.getX() - camera.x, origin.getY() - camera.y, origin.getZ() - camera.z);
        var offset = target != null ? target.subtract(origin) : BlockPos.ORIGIN;
        if (state != null) ghost(client, matrices, buffers, state, offset);
        if (stack.isOf(ItemInit.SIEVE) || stack.isOf(ItemInit.WINNOWER) || stack.isOf(ItemInit.DUST_NET)) {
            matrices.pop();
            return;
        }
        var lines = buffers.getBuffer(RenderLayer.getLines());
        var m = matrices.peek();
        if (first != null && state == null) landingSpots(m, lines, player, hand, (HarvestFrameItem) item, first);
        if (state != null) {
            if (first != null) ropes(m, lines, state.get(HORIZONTAL_FACING).getOpposite(), target.getManhattanDistance(first));
            marker(m, lines, offset, .46f, VALID);
            if (state.isOf(BlockInit.WIND_VANE) && world.getRegistryKey() == AlkimiCraft.WORLD_KEY) {
                windArrow(m, lines, AshWind.forecast(world.getTime()));
            }
        } else if (target != null) {
            float x = offset.getX(), z = offset.getZ(), y = offset.getY() + .055f;
            line(m, lines, x + .28f, z + .28f, x + .72f, z + .72f, y, INVALID);
            line(m, lines, x + .28f, z + .72f, x + .72f, z + .28f, y, INVALID);
        }
        matrices.pop();
    }

    private static void landingSpots(MatrixStack.Entry m, VertexConsumer out, ClientPlayerEntity player,
                                     Hand hand, HarvestFrameItem item, BlockPos first) {
        var world = player.getWorld();
        for (var dir : Direction.Type.HORIZONTAL) {
            for (int i = 1; i <= HarvestFrame.MAX_PLANTS + 1; i++) {
                var p = first.offset(dir, i);
                if (!LoadedChunks.contains(world, p)) break;
                var state = world.getBlockState(p);
                if (!HarvestFrame.canCross(state)) break;
                if (i == 1 || !state.isAir()) continue;
                var hit = new BlockHitResult(Vec3d.ofBottomCenter(p), Direction.UP, p.down(), false);
                var ctx = new ItemPlacementContext(player, hand, player.getStackInHand(hand), hit);
                if (p.equals(ctx.getBlockPos()) && item.getPlacementState(ctx) != null)
                    marker(m, out, p.subtract(first), .105f, 0xd982ffe1);
            }
        }
    }

    private static void windArrow(MatrixStack.Entry m, VertexConsumer lines, AshWind.Weather wind) {
        float x = (float) wind.x(), z = (float) wind.z();
        float tipX = .5f + x * .76f, tipZ = .5f + z * .76f;
        float baseX = tipX - x * .21f, baseZ = tipZ - z * .21f;
        float y = 1.17f;
        line(m, lines, .5f - x * .76f, .5f - z * .76f, tipX, tipZ, y, VALID);
        // Keep a readable arrowhead both from above and at eye height on the second panel.
        for (int i = -1; i <= 1; i += 2) {
            line(m, lines, tipX, tipZ, baseX + i * z * .12f, baseZ - i * x * .12f, y, VALID);
            line(m, lines, tipX, y, tipZ, baseX, y + i * .12f, baseZ, VALID);
        }
    }

    private static void ghost(MinecraftClient client, MatrixStack matrices, VertexConsumerProvider buffers,
                              BlockState state, BlockPos offset) {
        var model = client.getBlockRenderManager().getModel(state);
        var vertices = buffers.getBuffer(RenderLayer.getEntityTranslucent(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE));
        matrices.push();
        matrices.translate(offset.getX(), offset.getY() + .012, offset.getZ());
        var random = Random.create(42);
        // Directional quads plus the general (non-culling) list.
        var faces = Direction.values();
        for (int i = 0; i <= faces.length; i++) {
            random.setSeed(42);
            for (var quad : model.getQuads(state, i == faces.length ? null : faces[i], random))
                vertices.quad(matrices.peek(), quad, .66f, 1, .95f, .6f,
                        LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV);
        }
        matrices.pop();
    }

    private static void ropes(MatrixStack.Entry m, VertexConsumer out, Direction dir, int length) {
        int x = dir.getOffsetX(), z = dir.getOffsetZ();
        for (float side = -.25f; side <= .25f; side += .5f) {
            float sx = .5f + z * side, sz = .5f + x * side;
            for (float t = .24f; t < length - .24f; t += .25f)
                line(m, out, sx + t * x, sz + t * z, sx + (t + .16f) * x, sz + (t + .16f) * z, .8125f, VALID);
        }
    }

    private static void marker(MatrixStack.Entry m, VertexConsumer out, BlockPos p, float r, int color) {
        float x = p.getX() + .5f, y = p.getY() + .035f, z = p.getZ() + .5f;
        for (int i = -1; i <= 1; i += 2) {
            line(m, out, x - r, z + i * r, x + r, z + i * r, y, color);
            line(m, out, x + i * r, z - r, x + i * r, z + r, y, color);
        }
    }

    private static void line(MatrixStack.Entry m, VertexConsumer out, float x, float z, float tx, float tz, float y, int color) {
        line(m, out, x, y, z, tx, y, tz, color);
    }

    private static void line(MatrixStack.Entry m, VertexConsumer out, float x, float y, float z,
                             float tx, float ty, float tz, int color) {
        float dx = tx - x, dy = ty - y, dz = tz - z;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        out.vertex(m, x, y, z).color(color).normal(m, dx / len, dy / len, dz / len);
        out.vertex(m, tx, ty, tz).color(color).normal(m, dx / len, dy / len, dz / len);
    }
}
