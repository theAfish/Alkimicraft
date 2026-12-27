package net.thenotfish.alkimicraft.blocks;

import java.util.List;
import net.minecraft.block.*;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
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
import static net.thenotfish.alkimicraft.blocks.BlockProperties.fluidLogged;

public class BlockIronRootGrass extends ClimateCrop {
    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return PlantOutlines.IRON_ROOT[getAge(state)];
    }

    public BlockIronRootGrass(Settings builder) {
        super(builder);
    }

    @Override
    public int getMaxAge() {
        return 7;
    }

    @Override
    protected boolean canPlantOnTop(BlockState floor, BlockView world, BlockPos pos) {
        return floor.isOf(Blocks.COBBLESTONE) || floor.isOf(BlockInit.POROUS_STONE) || floor.isOf(BlockInit.IRON_COBBLESTONE);
    }

    @Override
    protected void growNaturally(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (isMature(state)) return;
        var bed = pos.down();
        if (getAge(state) < getMaxAge() - 1) {
            if (tryAdvance(state, world, pos, random, 5) && world.getBlockState(bed).isOf(Blocks.COBBLESTONE)
                    && world.random.nextInt(6) == 1) {
                world.setBlockState(bed, BlockInit.POROUS_STONE.getDefaultState());
            }
            return;
        }

        boolean deposit = random.nextInt(5) == 0;
        var rock = world.getBlockState(bed);
        if (rock.isOf(BlockInit.IRON_COBBLESTONE)) {
            advance(state, world, pos);
            return;
        }
        if (rock.isOf(BlockInit.POROUS_STONE)) {
            // Flowing water carries nuggets through the stone. The tip stays at age six.
            if (rock.get(fluidLogged).height % 8 != 0) {
                world.spawnEntity(new ItemEntity(world, pos.getX() + .5, pos.getY() - 1.5, pos.getZ() + .5,
                        new ItemStack(Items.IRON_NUGGET, 2)));
                return;
            }
        } else if (!rock.isOf(Blocks.COBBLESTONE) || !deposit) {
            return;
        }
        advance(state, world, pos);
        world.setBlockState(bed, BlockInit.IRON_COBBLESTONE.getStateWithProperties(world.getBlockState(bed)));
    }

    @Override
    public ItemConvertible getSeedsItem() {
        return ItemInit.IRON_ROOT_GRASS_SEED;
    }

    @Override
    public void appendTooltip(ItemStack stack, net.minecraft.item.Item.TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add((Text.translatable("block.alkimicraft.iron_root_grass").formatted(Formatting.GREEN)));
    }

}
