package net.thenotfish.alkimicraft.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Waterloggable;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.StateManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;
import net.thenotfish.alkimicraft.utils.Defaults;
import static net.minecraft.state.property.Properties.WATERLOGGED;
import static net.thenotfish.alkimicraft.blocks.BlockProperties.fluidLogged;

abstract class FluidLoggedStone extends Block implements Waterloggable {
    protected FluidLoggedStone(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(WATERLOGGED, false).with(fluidLogged, LoggableFluidsEnum.EMPTY));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(WATERLOGGED, fluidLogged);
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return Defaults.getFluidState(state);
    }

    @Override
    public boolean tryFillWithFluid(WorldAccess world, BlockPos pos, BlockState state, FluidState fluid) {
        return Defaults.tryFillWithFluid(this, world, pos, state, fluid);
    }

    @Override
    public boolean canFillWithFluid(PlayerEntity player, BlockView world, BlockPos pos, BlockState state, Fluid fluid) {
        return Defaults.canFillWithFluid(this, world, pos, state, fluid);
    }

    @Override
    public ItemStack tryDrainFluid(PlayerEntity player, WorldAccess world, BlockPos pos, BlockState state) {
        return Defaults.tryDrainFluid(this, world, pos, state);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        FluidState fluid = ctx.getWorld().getFluidState(ctx.getBlockPos());
        return getDefaultState().with(fluidLogged, LoggableFluidsEnum.getByFluid(fluid.getFluid(), fluid.getLevel()));
    }

    @Override
    public BlockState getStateForNeighborUpdate(BlockState state, Direction side, BlockState neighbor,
                                                WorldAccess world, BlockPos pos, BlockPos otherPos) {
        Fluid fluid = state.getFluidState().getFluid();
        if (!state.getFluidState().isEmpty()) world.scheduleFluidTick(pos, fluid, fluid.getTickRate(world));
        return state;
    }
}
