package net.thenotfish.alkimicraft.blocks;

import java.util.List;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.world.World;
import net.minecraft.block.*;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockView;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;

public class BlockArtemisiaArenaria extends ClimateCrop {
    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return BrushBarrier.outline(state, PlantOutlines.ARTEMISIA[getAge(state)]);
    }

    public BlockArtemisiaArenaria(AbstractBlock.Settings builder) {
        super(builder);
        setDefaultState(getDefaultState().with(BrushBarrier.GRID, false));
    }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(BrushBarrier.GRID);
    }

    @Override public BlockState getPlacementState(ItemPlacementContext ctx) {
        return BrushBarrier.plant(getDefaultState(), ctx.getWorld().getBlockState(ctx.getBlockPos()));
    }

    @Override protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (BrushBarrier.dismantle(state, world, pos, player, hit)) return ActionResult.success(world.isClient());
        return super.onUse(state, world, pos, player, hit);
    }

    @Override
    public int getMaxAge() {
        return 7;
    }

    @Override
    protected boolean canPlantOnTop(BlockState floor, BlockView world, BlockPos pos) {
        return floor.isOf(Blocks.SAND) || floor.isOf(BlockInit.LOAMY_SAND);
    }

    @Override
    protected void growNaturally(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (isMature(state)) return;
        if (getAge(state) < getMaxAge() - 1) {
            tryAdvance(state, world, pos, random, 3);
            return;
        }

        // The last stage always rolls, including on already restored soil.
        boolean restore = random.nextInt(4) == 0;
        var bed = pos.down();
        var soil = world.getBlockState(bed);
        if (soil.isOf(Blocks.SAND) && restore) {
            advance(state, world, pos);
            world.setBlockState(bed, BlockInit.LOAMY_SAND.getDefaultState());
        } else if (soil.isOf(BlockInit.LOAMY_SAND)) {
            advance(state, world, pos);
        }
    }

    @Override
    public ItemConvertible getSeedsItem() {
        return ItemInit.ARTEMISIA_ARENARIA_SEEDS;
    }

    @Override
    public void appendTooltip(ItemStack stack, net.minecraft.item.Item.TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add((Text.translatable("artemisia_arenaria_seeds.tooltips").formatted(Formatting.GREEN)));
    }

}
