package net.thenotfish.alkimicraft.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.fluid.Fluids;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.state.property.Properties;
import net.minecraft.world.ChunkRegion;
import net.thenotfish.alkimicraft.AlkimiCraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Only feature and structure placement, never player actions or reed purification. */
@Mixin(ChunkRegion.class)
public abstract class DryChunkRegionMixin {
    @ModifyVariable(method = "setBlockState", at = @At("HEAD"), argsOnly = true)
    private BlockState alkimicraft$dryPlacement(BlockState state) {
        if (((ChunkRegion) (Object) this).toServerWorld().getRegistryKey() != AlkimiCraft.WORLD_KEY) return state;
        if (state.isIn(BlockTags.ICE) || state.isIn(BlockTags.SNOW)) return Blocks.AIR.getDefaultState();
        // Toxic sewage also belongs to FluidTags.WATER.
        if (!Fluids.WATER.matchesType(state.getFluidState().getFluid())) return state;
        return state.contains(Properties.WATERLOGGED)
                ? state.with(Properties.WATERLOGGED, false) : Blocks.AIR.getDefaultState();
    }
}
