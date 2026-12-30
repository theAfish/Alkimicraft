package net.thenotfish.alkimicraft.fluid;

import net.minecraft.block.BlockState;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldView;
import net.thenotfish.alkimicraft.blocks.StandingWaterBlock;
import net.thenotfish.alkimicraft.water.SoilMoisture;

/** A finite, still layer. Only the soil simulation changes its volume.
 * Fluid's identity matching keeps both qualities separate from flowing water. */
public final class StandingFluid extends Fluid {
    private static final VoxelShape[] SHAPES = new VoxelShape[SoilMoisture.BUCKET + 1];
    static {
        for (int level = 1; level <= SoilMoisture.BUCKET; level++)
            SHAPES[level] = VoxelShapes.cuboid(0, 0, 0, 1, height(level), 1);
    }

    public static float height(int units) {
        return Math.abs(units) / (float) SoilMoisture.BUCKET;
    }

    private final boolean polluted;

    public StandingFluid(boolean polluted) {
        this.polluted = polluted;
    }

    @Override protected void appendProperties(StateManager.Builder<Fluid, FluidState> builder) {
        builder.add(Properties.LEVEL_1_8);
    }

    @Override protected BlockState toBlockState(FluidState state) {
        return StandingWaterBlock.state(polluted ? -getLevel(state) : getLevel(state));
    }

    @Override public boolean isStill(FluidState state) { return true; }
    @Override public int getLevel(FluidState state) { return state.get(Properties.LEVEL_1_8); }
    @Override public float getHeight(FluidState state) { return height(getLevel(state)); }
    @Override public float getHeight(FluidState state, BlockView world, BlockPos pos) { return getHeight(state); }
    @Override public VoxelShape getShape(FluidState state, BlockView world, BlockPos pos) {
        return SHAPES[getLevel(state)];
    }

    @Override protected Vec3d getVelocity(BlockView world, BlockPos pos, FluidState state) { return Vec3d.ZERO; }
    @Override protected boolean canBeReplacedWith(FluidState state, BlockView world, BlockPos pos,
                                                  Fluid fluid, Direction direction) {
        return false;
    }
    @Override public int getTickRate(WorldView world) { return 0; }
    @Override protected float getBlastResistance() { return 100; }

    // This method has no level parameter. The block verifies the volume before issuing a bucket.
    @Override public Item getBucketItem() { return Items.AIR; }
}
