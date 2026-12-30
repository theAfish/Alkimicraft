package net.thenotfish.alkimicraft.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.WorldChunk;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.water.SoilMoisture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Clear a dug or falling soil block immediately, including a replacement within the same tick. */
@Mixin(WorldChunk.class)
public abstract class SoilChangeMixin {
    @Inject(method = "setBlockState", at = @At("RETURN"))
    private void alkimicraft$soilRemoved(BlockPos pos, BlockState state, boolean moved,
                                         CallbackInfoReturnable<BlockState> result) {
        var previous = result.getReturnValue();
        if (previous == null || previous == state) return;
        boolean surface = !previous.getFluidState().isEmpty() && (previous.getFluidState() != state.getFluidState()
                || !previous.isOf(state.getBlock()));
        if (!surface && (previous.isAir() || previous.isOf(state.getBlock()))) return;
        if (((WorldChunk)(Object)this).getWorld() instanceof ServerWorld world
                && world.getRegistryKey() == AlkimiCraft.WORLD_KEY && world.getServer().isOnThread()) {
            if (surface) SoilMoisture.surfaceChanged(world, pos, previous.getFluidState(), state.getFluidState());
            if (!previous.isAir() && !previous.isOf(state.getBlock())) SoilMoisture.replaced(world, pos, state);
        }
    }
}
