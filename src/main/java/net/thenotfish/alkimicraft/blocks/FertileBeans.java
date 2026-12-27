package net.thenotfish.alkimicraft.blocks;

import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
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

public class FertileBeans extends ClimateCrop {
    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return PlantOutlines.BEANS[getAge(state)];
    }

    public FertileBeans(Settings builder) {
        super(builder);
    }

    @Override
    public int getMaxAge() {
        return 7;
    }

    @Override
    protected boolean canPlantOnTop(BlockState floor, BlockView world, BlockPos pos) {
        return floor.isOf(BlockInit.SANDY_LOAM) || floor.isOf(BlockInit.BARREN_LOAM);
    }

    @Override
    protected void growNaturally(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (isMature(state)) return;
        if (getAge(state) < getMaxAge() - 1) {
            tryAdvance(state, world, pos, random, 3);
            return;
        }

        var bed = pos.down();
        var soil = world.getBlockState(bed);
        if (soil.isOf(BlockInit.SANDY_LOAM)) {
            if (random.nextInt(4) == 0) world.setBlockState(bed, BlockInit.BARREN_LOAM.getDefaultState());
        } else if (!soil.isOf(BlockInit.BARREN_LOAM)) {
            return;
        }
        advance(state, world, pos);
    }

    @Override
    public ItemConvertible getSeedsItem() {
        return ItemInit.FERTILE_BEANS_SEEDS;
    }

    @Override
    public void appendTooltip(ItemStack stack, net.minecraft.item.Item.TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add((Text.translatable("block.alkimicraft.fertile_beans").formatted(Formatting.GREEN)));
    }

}
