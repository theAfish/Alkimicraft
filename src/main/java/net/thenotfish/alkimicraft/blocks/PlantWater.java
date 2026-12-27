package net.thenotfish.alkimicraft.blocks;

import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.thenotfish.alkimicraft.init.FluidInit;
import net.thenotfish.alkimicraft.world.LoadedChunks;

/** Local water quality for plants that cannot tolerate brine. Unlike
 * irrigation, a fresh source cannot cancel a polluted one in the same bed. */
enum PlantWater {
    DRY, FRESH, POLLUTED, EDGE;

    static boolean polluted(Fluid fluid) {
        return fluid == FluidInit.TOXIC_SEWAGE_STILL || fluid == FluidInit.TOXIC_SEWAGE_FLOW;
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
        boolean fresh = false;
        for (var p : BlockPos.iterate(pos.add(-2, -2, -2), pos.add(2, above, 2))) {
            if (!loaded && !LoadedChunks.contains(world, p)) {
                if (requireLoaded) return EDGE;
                continue;
            }
            var fluid = world.getFluidState(p).getFluid();
            if (polluted(fluid)) return POLLUTED;
            fresh |= Fluids.WATER.matchesType(fluid);
        }
        return fresh ? FRESH : DRY;
    }
}
