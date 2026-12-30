package net.thenotfish.alkimicraft.glass;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.object.builder.v1.client.model.FabricModelPredicateProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.world.LoadedChunks;

import static net.thenotfish.alkimicraft.glass.Glassworks.*;

@Environment(EnvType.CLIENT)
public final class GlassClient {
    private GlassClient() {}

    public static void init() {
        FlaskModel.init();
        WorldRenderEvents.AFTER_ENTITIES.register(GlassClient::plan);
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getTranslucent(),
                ROUND_FLASK, DEW_FLASK, GLOW_FLASK, DISTILLED_FLASK, RETORT, SMALL_BOTTLES);
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            if (SmallBottles.accepts(stack)) hint(lines, "small_bottles");
        });
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getCutout(),
                KILN_CROWN, GLASS_KILN, ANNEALING_CHAMBER, STONE_ANVIL, EVAPORATING_DISH);
        for (var item : new net.minecraft.item.Item[]{CLAY_BLOWPIPE, IRON_BLOWPIPE}) {
            FabricModelPredicateProviderRegistry.register(item, AlkimiCraft.id("blowing"), (stack, world, holder, seed) -> {
                int stage = Blowpipe.stage(stack);
                return stage > 0 && !isHot(world, stack) ? 1f : stage * .25f;
            });
        }
        FabricModelPredicateProviderRegistry.register(HOT_IRON, AlkimiCraft.id("cooled"),
                (stack, world, holder, seed) -> isHot(world, stack) ? 0f : 1f);
    }

    // Show only the next unfinished course so a mason can still see the opening behind it.
    private static void plan(WorldRenderContext ctx) {
        var client = MinecraftClient.getInstance();
        var player = client.player;
        if (player == null || client.options.hudHidden || client.currentScreen != null || !player.canModifyBlocks()
                || ctx.matrixStack() == null || ctx.consumers() == null
                || !(client.crosshairTarget instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        var world = ctx.world();
        var held = player.getMainHandStack();
        BlockPos mouth = hit.getBlockPos();
        Direction front;
        if (held.isOf(GLASS_KILN.asItem())) {
            var placement = new ItemPlacementContext(player, Hand.MAIN_HAND, held, hit);
            if (!placement.canPlace()) return;
            mouth = placement.getBlockPos();
            front = placement.getHorizontalPlayerFacing().getOpposite();
        } else {
            if (!(player.isSneaking() && held.isEmpty() && player.getOffHandStack().isEmpty())
                    && !held.isOf(KILN_BRICKS.asItem()) && !held.isOf(KILN_CROWN.asItem())
                    && !held.isOf(ANNEALING_CHAMBER.asItem())) return;
            var state = world.getBlockState(mouth);
            if (!state.isOf(GLASS_KILN)) return;
            front = state.get(Properties.HORIZONTAL_FACING);
        }
        var centre = mouth.offset(front.getOpposite());
        if (!LoadedChunks.covers(world,centre,1)) return;
        boolean missing = false;
        for (var p : BlockPos.iterate(centre.add(-1,-1,-1),centre.add(1,-1,1))) {
            if (KilnStructure.base(world.getBlockState(p))) continue;
            mark(ctx,p,false);
            missing = true;
        }
        if (missing) return;
        if (!world.isAir(centre)) mark(ctx,centre,false);
        if (!world.isAir(mouth.offset(front))) mark(ctx,mouth.offset(front),false);
        for (var p : BlockPos.iterate(centre.add(-1,0,-1),centre.add(1,0,1))) {
            if (p.equals(centre) || p.equals(mouth)) continue;
            var state = world.getBlockState(p);
            boolean jamb = p.getManhattanDistance(mouth) == 1;
            if (state.isOf(KILN_BRICKS) || jamb && state.isOf(ANNEALING_CHAMBER)
                    && state.get(Properties.HORIZONTAL_FACING) == front) continue;
            mark(ctx,p,jamb);
            missing = true;
        }
        if (missing) return;
        if (!world.getBlockState(centre.up()).isOf(KILN_CROWN)) mark(ctx,centre.up(),true);
        if (!world.isAir(centre.up(2))) mark(ctx,centre.up(2),false);
        for (var dir : Direction.Type.HORIZONTAL) {
            var p = centre.up().offset(dir);
            if (!world.getBlockState(p).isOf(KILN_BRICKS)) mark(ctx,p,false);
        }
    }

    private static void mark(WorldRenderContext ctx, BlockPos p, boolean fitting) {
        var box = new Box(p).offset(ctx.camera().getPos().negate());
        boolean occupied = !ctx.world().isAir(p);
        WorldRenderer.drawBox(ctx.matrixStack(),ctx.consumers().getBuffer(RenderLayer.getLines()),
                box.expand(occupied ? .008 : -.025), occupied || fitting ? 1f : .44f,
                occupied ? .28f : fitting ? .76f : .93f, occupied || fitting ? .34f : .87f, .81f);
    }
}
