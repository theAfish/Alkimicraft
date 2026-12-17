package net.thenotfish.alkimicraft.blocks;

import net.minecraft.block.*;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.FluidInit;
import net.thenotfish.alkimicraft.utils.Defaults;
import org.jetbrains.annotations.Nullable;

public class BlockReed extends PlantBlock implements Waterloggable {
    @Override
    protected com.mojang.serialization.MapCodec<BlockReed> getCodec() {
        return createCodec(BlockReed::new);
    }

    public static final IntProperty AGE;
    public static final BooleanProperty WATERLOGGED;
    public static final EnumProperty<LoggableFluidsEnum> FLUIDLOGGED;
    protected static final VoxelShape SHAPE;

    public BlockReed(AbstractBlock.Settings settings) {
        super(settings);
        this.setDefaultState(((this.stateManager.getDefaultState()).with(AGE, 0)).with(WATERLOGGED, false));
    }

    @Nullable
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        FluidState fluidState = ctx.getWorld().getFluidState(ctx.getBlockPos());
        if (fluidState.getFluid() == FluidInit.TOXIC_SEWAGE_STILL){
            return getDefaultState().with(FLUIDLOGGED, LoggableFluidsEnum.TOXIC_SEWAGE);
        }
        return getDefaultState().with(WATERLOGGED, fluidState.getFluid() == Fluids.WATER);
    }

    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    public boolean canFillWithFluid(net.minecraft.entity.player.PlayerEntity player, BlockView world, BlockPos pos, BlockState state, Fluid fluid) {
        return Defaults.canFillWithFluid(this, world, pos, state, fluid);
    }

    @Override
    public boolean tryFillWithFluid(WorldAccess world, BlockPos pos, BlockState state, FluidState fluidState) {
        return Defaults.tryFillWithFluid(this, world, pos, state, fluidState);
    }

    @Override
    public net.minecraft.item.ItemStack tryDrainFluid(net.minecraft.entity.player.PlayerEntity player,
                                                     WorldAccess world, BlockPos pos, BlockState state) {
        return Defaults.tryDrainFluid(this, world, pos, state);
    }

    public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (!state.canPlaceAt(world, pos)) {
            world.breakBlock(pos, true);
        }
    }

    public void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (world.isAir(pos.up())) {
            int i;
            for(i = 1; world.getBlockState(pos.down(i)).isOf(this); ++i) {}

            if (i < 3) {
                int j = state.get(AGE);
                if (j == 15) {
                    world.setBlockState(pos.up(), this.getDefaultState().with(WATERLOGGED, false));
                    world.setBlockState(pos, state.with(AGE, 0), Block.NO_REDRAW);
                } else {
                    world.setBlockState(pos, state.with(AGE, j + 1), Block.NO_REDRAW);
                }
            }else {
                if (!world.getBlockState(pos.down(i-1)).get(WATERLOGGED)) {
                    world.setBlockState(pos.down(i - 1), this.getDefaultState().with(WATERLOGGED, true));
                }
            }
        }

    }

    public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState, WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        if (!state.canPlaceAt(world, pos)) {
            return Blocks.AIR.getDefaultState();
        } else {
            if (state.get(WATERLOGGED)) {
                world.scheduleFluidTick(pos, Fluids.WATER, Fluids.WATER.getTickRate(world));
            }

            return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
        }
    }

    public FluidState getFluidState(BlockState state) {
        return Defaults.getFluidState(state);
    }

    public boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        BlockState blockState = world.getBlockState(pos.down());
        if (blockState.isOf(BlockInit.BLOCK_REED)) {
            return true;
        } else {
            if (blockState.isIn(BlockTags.DIRT) || blockState.isOf(Blocks.SAND) || blockState.isOf(Blocks.RED_SAND)) {
                FluidState fluidState = world.getFluidState(pos);
                FluidState topFluidState = world.getFluidState(pos.up());
                return fluidState.isIn(FluidTags.WATER) && !topFluidState.isIn(FluidTags.WATER);
            }
            return false;
        }
    }

    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(AGE, WATERLOGGED, FLUIDLOGGED);
    }

    static {
        AGE = Properties.AGE_15;
        WATERLOGGED = Properties.WATERLOGGED;
        FLUIDLOGGED = BlockProperties.fluidLogged;
        SHAPE = Block.createCuboidShape(2.0D, 0.0D, 2.0D, 14.0D, 16.0D, 14.0D);
    }
}
