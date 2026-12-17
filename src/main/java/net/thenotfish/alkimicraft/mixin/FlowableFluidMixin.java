package net.thenotfish.alkimicraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.block.BlockState;
import net.minecraft.fluid.FlowableFluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.blocks.BlockProperties;
import net.thenotfish.alkimicraft.blocks.LoggableFluidsEnum;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FlowableFluid.class)
public abstract class FlowableFluidMixin {
    @ModifyExpressionValue(method = "getUpdatedState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/fluid/FlowableFluid;isInfinite(Lnet/minecraft/world/World;)Z"))
    private boolean limitSources(boolean infinite, World world, BlockPos pos, BlockState state) {
        return infinite && world.getRegistryKey() != AlkimiCraft.WORLD_KEY;
    }

    @WrapOperation(method = "onScheduledTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/World;setBlockState(Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/BlockState;I)Z"))
    private boolean updateLoggedFluid(World world, BlockPos pos, BlockState replacement, int flags,
                                      Operation<Boolean> original) {
        BlockState current = world.getBlockState(pos);
        if (current.contains(BlockProperties.fluidLogged)) {
            FluidState fluid = replacement.getFluidState();
            replacement = current.with(BlockProperties.fluidLogged,
                    LoggableFluidsEnum.getByFluid(fluid.getFluid(), fluid.getLevel()));
        }
        return original.call(world, pos, replacement, flags);
    }
}
