package net.thenotfish.alkimicraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.block.BlockState;
import net.minecraft.block.FluidFillable;
import net.minecraft.block.PlantBlock;
import net.minecraft.fluid.FlowableFluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.blocks.BlockProperties;
import net.thenotfish.alkimicraft.blocks.LoggableFluidsEnum;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.water.SoilMoisture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FlowableFluid.class)
public abstract class FlowableFluidMixin {
    @Unique private static final int POUR_DROP = 3;
    @Shadow protected abstract int getLevelDecreasePerBlock(WorldView world);

    // Only the poured cell is metered. Vanilla still performs tryFlow, including drops and slope selection.
    @ModifyExpressionValue(method = "onScheduledTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/fluid/FlowableFluid;getUpdatedState(Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/BlockState;)Lnet/minecraft/fluid/FluidState;"))
    private FluidState retainPour(FluidState updated, World world, BlockPos pos, FluidState current) {
        return SoilMoisture.isPour(world, pos) ? current : updated;
    }

    // Adjust the contribution of this neighbor only. An ordinary source in the same scan keeps its reach.
    @ModifyExpressionValue(method = "getUpdatedState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/fluid/FluidState;getLevel()I"))
    private int shortenRunoff(int level, World world, BlockPos pos, BlockState state,
                              @Local(ordinal = 1) BlockPos neighbor) {
        if (!SoilMoisture.isFinite(world, neighbor)) return level;
        return Math.max(0, level + getLevelDecreasePerBlock(world) - POUR_DROP);
    }

    @ModifyExpressionValue(method = "flowToSides", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/fluid/FlowableFluid;getLevelDecreasePerBlock(Lnet/minecraft/world/WorldView;)I"))
    private int limitSpread(int decrease, World world, BlockPos pos) {
        return SoilMoisture.isFinite(world, pos) ? POUR_DROP : decrease;
    }

    @Inject(method = "flow", at = @At("HEAD"), cancellable = true)
    private void keepBeds(WorldAccess view, BlockPos target, BlockState block, Direction side, FluidState flow,
                          CallbackInfo ci) {
        if (view instanceof ServerWorld world && !(block.getBlock() instanceof FluidFillable)
                && (block.getBlock() instanceof PlantBlock || block.isOf(BlockInit.LOOSE_ASH))
                && SoilMoisture.isFinite(world, target.offset(side.getOpposite()))) ci.cancel();
    }

    @Inject(method = "flow", at = @At("RETURN"))
    private void trackRunoff(WorldAccess view, BlockPos target, BlockState block, Direction side, FluidState flow,
                             CallbackInfo ci) {
        if (view instanceof ServerWorld world && world.getRegistryKey() == AlkimiCraft.WORLD_KEY)
            SoilMoisture.flowed(world, target, side, flow);
    }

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
