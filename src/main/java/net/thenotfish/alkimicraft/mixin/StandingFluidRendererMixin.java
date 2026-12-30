package net.thenotfish.alkimicraft.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.client.render.block.FluidRenderer;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockRenderView;
import net.thenotfish.alkimicraft.fluid.StandingFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FluidRenderer.class)
public abstract class StandingFluidRendererMixin {
    // Averaging corners with air makes a finite, isolated pool look much shallower than its volume.
    @Inject(method = "calculateFluidHeight", at = @At("HEAD"), cancellable = true)
    private void flatSurface(BlockRenderView world, Fluid fluid, float center, float a, float b, BlockPos corner,
                             CallbackInfoReturnable<Float> result) {
        if (fluid instanceof StandingFluid) result.setReturnValue(center);
    }

    // Adjacent pools can have different levels. Close the exposed edge on the higher side.
    @Inject(method = "shouldRenderSide", at = @At("HEAD"), cancellable = true)
    private static void steppedEdge(BlockRenderView world, BlockPos pos, FluidState state, BlockState block,
                                    Direction face, FluidState other, CallbackInfoReturnable<Boolean> result) {
        if (state.getFluid() instanceof StandingFluid && face.getAxis().isHorizontal()
                && other.isOf(state.getFluid()) && state.getLevel() > other.getLevel()) result.setReturnValue(true);
    }
}
