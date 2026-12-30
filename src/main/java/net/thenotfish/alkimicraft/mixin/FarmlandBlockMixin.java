package net.thenotfish.alkimicraft.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.blocks.IrrigationChannel;
import net.thenotfish.alkimicraft.blocks.PlantWater;
import net.thenotfish.alkimicraft.fluid.StandingFluid;
import net.thenotfish.alkimicraft.world.LoadedChunks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FarmlandBlock.class)
public abstract class FarmlandBlockMixin {
    @Inject(method = "isWaterNearby", at = @At("HEAD"), cancellable = true)
    private static void alkimicraft$soilWater(WorldView view, BlockPos soil, CallbackInfoReturnable<Boolean> cir) {
        if (!(view instanceof World world) || world.getRegistryKey() != AlkimiCraft.WORLD_KEY) return;
        var water = PlantWater.soil(world, soil);
        if (water != PlantWater.DRY) cir.setReturnValue(water == PlantWater.FRESH);
    }

    // Reuse the vanilla scan and drying cycle. Only this moisture check sees
    // channel water. The channel itself stays empty to fluids and buckets.
    @WrapOperation(method = "isWaterNearby", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/WorldView;getFluidState(Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/fluid/FluidState;"))
    private static FluidState alkimicraft$irrigation(WorldView view, BlockPos sample, Operation<FluidState> original,
                                                    WorldView ignored, BlockPos soil) {
        if (!(view instanceof World world)) return original.call(view, sample);
        if (!LoadedChunks.contains(world, sample)) return Fluids.EMPTY.getDefaultState();
        if (Math.abs(soil.getX() - sample.getX()) <= PlantWater.CHANNEL_REACH
                && Math.abs(soil.getZ() - sample.getZ()) <= PlantWater.CHANNEL_REACH
                && IrrigationChannel.isWet(world.getBlockState(sample))) return Fluids.WATER.getDefaultState();
        var fluid = original.call(view, sample);
        // A partial layer feeds roots through the soil budget, never as a free four-block source.
        if (world.getRegistryKey() == AlkimiCraft.WORLD_KEY && (fluid.getFluid() instanceof StandingFluid
                || PlantWater.polluted(fluid.getFluid())))
            return Fluids.EMPTY.getDefaultState();
        return fluid;
    }
}
