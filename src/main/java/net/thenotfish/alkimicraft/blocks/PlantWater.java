package net.thenotfish.alkimicraft.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.FluidInit;
import net.thenotfish.alkimicraft.water.SoilMoisture;
import net.thenotfish.alkimicraft.world.LoadedChunks;

/** Local water quality for plants that cannot tolerate brine. Unlike
 * irrigation, a fresh source cannot cancel a polluted one in the same bed. */
public enum PlantWater {
    DRY, FRESH, POLLUTED, EDGE;

    public static final int CHANNEL_REACH = 2;

    public static boolean polluted(Fluid fluid) {
        return fluid == FluidInit.TOXIC_SEWAGE_STILL || fluid == FluidInit.TOXIC_SEWAGE_FLOW
                || fluid == FluidInit.STANDING_SEWAGE;
    }

    static boolean fresh(BlockState state, int heightAboveRoot) {
        return Fluids.WATER.matchesType(state.getFluidState().getFluid())
                || heightAboveRoot >= 0 && heightAboveRoot <= 1 && IrrigationChannel.isWet(state);
    }

    static BlockPos root(BlockState plant, BlockPos pos) {
        if (plant.isOf(BlockInit.POPLAR_ROOT) || plant.isOf(BlockInit.SPARSE_GRASS_BLOCK)) return pos;
        if (plant.isOf(BlockInit.ROCK_LICHEN)) return pos.offset(plant.get(Properties.FACING).getOpposite());
        return pos.down();
    }

    // Soil can feed its own plant but cannot act as another irrigation source.
    public static PlantWater soil(World world, BlockPos pos) {
        int moisture = SoilMoisture.at(world, pos);
        return moisture < 0 ? POLLUTED : moisture >= 2 ? FRESH : DRY;
    }

    // Wet the bed as soon as water arrives. Later random ticks keep it moist
    // for as long as the channel holds water, then dry it at the vanilla rate.
    static void irrigateFarmland(ServerWorld world, BlockPos channel) {
        if (!IrrigationChannel.isWet(world.getBlockState(channel))) return;
        int r = CHANNEL_REACH;
        boolean loaded = LoadedChunks.covers(world, channel, r);
        for (var p : BlockPos.iterate(channel.add(-r, -1, -r), channel.add(r, 0, r))) {
            if (!loaded && !LoadedChunks.contains(world, p)) continue;
            var bed = world.getBlockState(p);
            if (bed.isAir() || bed.getBlock() instanceof IrrigationChannel) continue;
            var above = p.up();
            var cover = world.getBlockState(above);
            if (!cover.getFluidState().isEmpty() || cover.isFullCube(world, above) || cover.isOf(Blocks.FARMLAND)
                    || cover.getBlock() instanceof IrrigationChannel) continue;
            SoilMoisture.irrigate(world, p);
            if (bed.isOf(Blocks.FARMLAND) && bed.get(FarmlandBlock.MOISTURE) < FarmlandBlock.MAX_MOISTURE
                    && soil(world, p) != POLLUTED)
                world.setBlockState(p, bed.with(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE), Block.NOTIFY_LISTENERS);
        }
    }

    static PlantWater nearRoots(World world, BlockPos pos) {
        return scan(world, pos, 1, false);
    }

    static PlantWater nearRock(World world, BlockPos pos) {
        return scan(world, pos, 2, true);
    }

    private static PlantWater scan(World world, BlockPos pos, int above, boolean requireLoaded) {
        // A 5x5 bed spans at most four chunks. At an edge, preserve the order
        // in which rock lichen encounters pollution and unknown columns.
        boolean loaded = LoadedChunks.covers(world, pos, 2);
        if (!loaded && requireLoaded && !LoadedChunks.contains(world, pos)) return EDGE;
        var root = requireLoaded ? root(world.getBlockState(pos), pos) : pos.down();
        var water = loaded || LoadedChunks.contains(world, root) ? soil(world, root) : DRY;
        if (water == POLLUTED) return POLLUTED;
        for (var p : BlockPos.iterate(pos.add(-2, -2, -2), pos.add(2, above, 2))) {
            if (!loaded && !LoadedChunks.contains(world, p)) {
                if (requireLoaded) return EDGE;
                continue;
            }
            var state = world.getBlockState(p);
            if (polluted(state.getFluidState().getFluid())) return POLLUTED;
            if (fresh(state, p.getY() - root.getY())) water = FRESH;
        }
        return water;
    }
}
