package net.thenotfish.alkimicraft.mixin;

import net.minecraft.block.*;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.StateManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;
import net.thenotfish.alkimicraft.blocks.BlockProperties;
import net.thenotfish.alkimicraft.utils.Defaults;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FenceBlock.class)
public abstract class FenceMixin extends Block implements Waterloggable
{
    public FenceMixin(AbstractBlock.Settings properties)
    {
        super(properties);
    }

    @Inject(method = "appendProperties", at = @At("TAIL"))
    private void addFluidProperty(StateManager.Builder<Block, BlockState> builder, CallbackInfo ci) {
        builder.add(BlockProperties.fluidLogged);
    }

    @Override
    public ItemStack tryDrainFluid(net.minecraft.entity.player.PlayerEntity player, WorldAccess worldIn, BlockPos pos, BlockState state)
    {
        return Defaults.tryDrainFluid(this, worldIn, pos, state);
    }

    @Override
    public boolean canFillWithFluid(net.minecraft.entity.player.PlayerEntity player, BlockView worldIn, BlockPos pos, BlockState state, Fluid fluidIn)
    {
        return Defaults.canFillWithFluid(this, worldIn, pos, state, fluidIn);
    }

    @Override
    public boolean tryFillWithFluid(WorldAccess worldIn, BlockPos pos, BlockState state, FluidState fluidStateIn)
    {
        return Defaults.tryFillWithFluid(this, worldIn, pos, state, fluidStateIn);
    }

    @Inject(method = "getPlacementState", cancellable = true, at = @At("RETURN"))
    public void getPlacementState(ItemPlacementContext context, CallbackInfoReturnable<BlockState> ci)
    {
        Defaults.getPlacementState(this, context, ci);
    }

    @Override
    public FluidState getFluidState(BlockState state)
    {
        return Defaults.getFluidState(state);
    }

    @Inject(method = "getStateForNeighborUpdate", cancellable = true, at = @At("RETURN"))
    public void getStateForNeighborUpdate(BlockState stateIn, Direction facing, BlockState facingState, WorldAccess worldIn, BlockPos currentPos, BlockPos facingPos, CallbackInfoReturnable<BlockState> ci)
    {
        Defaults.getStateForNeighborUpdate(stateIn, facing, facingState, worldIn, currentPos, facingPos, ci);
    }
}
