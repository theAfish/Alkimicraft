package net.thenotfish.alkimicraft.water;

import net.minecraft.block.Blocks;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.BucketItem;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.thenotfish.alkimicraft.blocks.StandingWaterBlock;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.FluidInit;
import org.slf4j.LoggerFactory;

import static net.thenotfish.alkimicraft.water.SoilMoisture.Pour.*;

public final class SoilTrial {
    private static final BucketItem WATER = (BucketItem) Items.WATER_BUCKET;

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    // Fixtures run in one server tick. Each pour starts at the same world time.
    public static void settle(ServerWorld world) {
        ticks(world, 1, 480);
    }

    private static void ticks(ServerWorld world, int first, int last) {
        var soil = SoilMoisture.get(world);
        for (int i = first; i <= last; i++) soil.tickSurface(world, world.getTime() + i);
    }

    public static void dry(ServerWorld world, BlockPos origin) {
        var area = BlockPos.iterate(origin.add(-3, -15, -3), origin.add(3, 2, 3));
        for (var p : area) check(world.isAir(p), "Soil trial requires open air at " + p);
        try {
            check(SoilMoisture.capacity(Blocks.SAND.getDefaultState()) == 3
                    && SoilMoisture.capacity(BlockInit.LOAMY_SAND.getDefaultState()) == 3
                    && SoilMoisture.capacity(Blocks.DIRT.getDefaultState()) == 4
                    && SoilMoisture.capacity(Blocks.FARMLAND.getDefaultState()) == 4
                    && SoilMoisture.capacity(BlockInit.ASH_BLOCK.getDefaultState()) == 5
                    && SoilMoisture.capacity(Blocks.STONE.getDefaultState()) == 0, "Wrong pore capacities");
            distribution(world, origin.west(3), origin.east(3), origin.north(3).west(2), origin);
            covers(world, origin.south(3));
            openGround(world, origin.down(9).east(2));
            LoggerFactory.getLogger("SoilTrial").info("SOIL_PASS retention, deep seepage, barriers, still water, saves and crops");
        } finally {
            for (var p : area) if (!world.isAir(p)) world.setBlockState(p, Blocks.AIR.getDefaultState());
        }
    }

    private static void openGround(ServerWorld world, BlockPos bed) {
        var soil = SoilMoisture.get(world);
        var patch = new BlockPos[]{bed, bed.north(), bed.east(), bed.south(), bed.west()};
        for (var p : patch) {
            world.setBlockState(p.down(), Blocks.STONE.getDefaultState());
            world.setBlockState(p, BlockInit.ASH_BLOCK.getDefaultState());
        }
        check(WATER.placeFluid(null, world, bed.up(), null), "Open ground refused a bucket");
        int previous = 0;
        for (int t = 0; t <= 140; t++) {
            if (t > 0) soil.tickSurface(world, world.getTime() + t);
            int absorbed = soil.amount(bed);
            check(absorbed == previous || (t > 10 && absorbed == previous + 1 && absorbed <= 5),
                    "Open ash skipped an intake step at tick " + t);
            standing(world, bed, 8 - absorbed);
            for (var p : patch) if (!p.equals(bed))
                check(world.isAir(p.up()) && soil.surface(p) == 0 && soil.amount(p) == 0,
                        "Pour spread beyond its landing block at tick " + t);
            previous = absorbed;
        }
        check(soil.amount(bed) == 5 && !WATER.placeFluid(null, world, bed.up(), null), "Filled ash stacked a source");
        standing(world, bed, 3);
    }

    private static void standing(ServerWorld w, BlockPos bed, int expected) {
        var p = bed.up();
        var fluid = w.getFluidState(p);
        check(SoilMoisture.get(w).surface(bed) == expected && StandingWaterBlock.amount(w.getBlockState(p)) == expected
                && fluid.isOf(expected < 0 ? FluidInit.STANDING_SEWAGE : FluidInit.STANDING_WATER)
                && fluid.isStill() && fluid.getLevel() == Math.abs(expected) && fluid.getVelocity(w, p).equals(Vec3d.ZERO),
                "Expected " + expected + " units of still water at " + p);
        float height = Math.abs(expected) / 8f;
        check(fluid.getHeight() == height && fluid.getHeight(w, p) == height
                && fluid.getShape(w, p).getMax(Direction.Axis.Y) == height,
                "Expected still water height " + height + " at " + p);
    }

    private static void distribution(ServerWorld w, BlockPos sand, BlockPos mixed, BlockPos row, BlockPos ash) {
        var soil = SoilMoisture.get(w);
        for (int i = 15; i >= 0; i--) w.setBlockState(sand.down(i), Blocks.SAND.getDefaultState());
        for (int i = 4; i >= 2; i--) w.setBlockState(mixed.down(i), Blocks.SAND.getDefaultState());
        w.setBlockState(mixed.down(), Blocks.DIRT.getDefaultState());
        w.setBlockState(mixed, BlockInit.LOAMY_SAND.getDefaultState());
        w.setBlockState(row.down(2), Blocks.SAND.getDefaultState());
        w.setBlockState(row.down(), Blocks.STONE.getDefaultState());
        for (int i = 0; i < 4; i++) w.setBlockState(row.east(i), Blocks.SAND.getDefaultState());
        w.setBlockState(row.east().up(), Blocks.SAND.getDefaultState());
        w.setBlockState(ash.down(), Blocks.SAND.getDefaultState());
        w.setBlockState(ash, BlockInit.ASH_BLOCK.getDefaultState());

        for (var p : new BlockPos[]{sand, mixed, row, ash})
            check(SoilMoisture.pour(w, p, p.equals(ash)) == PLACED, "First pour refused at " + p);
        ticks(w, 1, 10);
        standing(w, sand, 8);
        standing(w, ash, -8);
        check(soil.amount(sand) == 0 && SoilMoisture.pour(w, ash, false) == BLOCKED, "Delay or overlap");
        ticks(w, 11, 19);
        check(soil.amount(sand) == 1 && soil.amount(mixed) == 0, "Sand and loamy sand infiltration rates");
        standing(w, sand, 7);
        ticks(w, 20, 25);
        var copy = SoilMoisture.read(soil.writeNbt(new NbtCompound(), w.getRegistryManager()), w.getRegistryManager());
        for (var p : new BlockPos[]{sand, mixed, ash}) {
            check(copy.amount(p) == soil.amount(p) && copy.amount(p.down()) == soil.amount(p.down())
                    && copy.surface(p) == soil.surface(p)
                    && copy.amount(p) != 0 && copy.surface(p) != 0
                    && copy.amount(p) + copy.amount(p.down()) + copy.surface(p) == (p.equals(ash) ? -8 : 8),
                    "Lost split water at " + p);
        }

        int previous = soil.surface(sand);
        for (int tick = 26; tick <= 480; tick++) {
            soil.tickSurface(w, w.getTime() + tick);
            int remaining = soil.surface(sand);
            if (remaining == previous) continue;
            check(remaining == previous - 1, "Sand skipped a water level");
            if (remaining != 0) standing(w, sand, remaining);
            int water = remaining;
            for (int i = 0; i < 16; i++) water += soil.amount(sand.down(i));
            check(water == 8, "Sand lost or duplicated water at tick " + tick);
            previous = remaining;
        }
        check(soil.amount(mixed) == 2 && soil.amount(mixed.down()) == 3 && soil.surface(mixed) == 0
                && soil.amount(mixed.down(2)) == 1 && soil.amount(mixed.down(3)) == 1
                && soil.amount(mixed.down(4)) == 1, "Sand, dirt and loamy sand did not retain their shares");
        int total = soil.surface(row);
        for (int i = 0; i < 4; i++) total += soil.amount(row.east(i));
        check(total == 8 && soil.amount(row.east()) > 0 && soil.amount(row.down(2)) == 0
                && soil.amount(row.east().up()) == 0, "Lateral flow lost water or crossed stone or climbed uphill");

        // Every layer keeps one unit after passing its excess to the layer below.
        for (int i = 0; i < 16; i++) check(soil.amount(sand.down(i)) == (i < 8 ? 1 : 0), "First bucket at depth " + i);
        check(w.isAir(sand.up()) && WATER.placeFluid(null, w, sand.up(), null), "Second sand pour refused");
        ticks(w, 1, 960);
        for (int i = 0; i < 16; i++) check(soil.amount(sand.down(i)) == 1, "Deep sand at depth " + i);
        check(w.isAir(sand.up()) && soil.surface(sand) == 0, "Deep sand retained a source");

        standing(w, ash, -3);
        check(soil.amount(ash) == -5 && soil.amount(ash.down()) == 0
                && BlockInit.STANDING_WATER.tryDrainFluid(null, w, ash.up(), w.getBlockState(ash.up())).isEmpty()
                && !WATER.placeFluid(null, w, ash.up(), null) && !WATER.placeFluid(null, w, ash.up(2), null),
                "Wet ash leaked or partial water filled a bucket");
        standing(w, ash, -3);
        w.setBlockState(ash.up(), Blocks.AIR.getDefaultState());
        ticks(w, 961, 1020);
        check(soil.surface(ash) == 0 && soil.amount(ash) == -5 && w.isAir(ash.up()), "Removed water returned");
        w.setBlockState(ash, Blocks.AIR.getDefaultState());
        w.setBlockState(ash, Blocks.SAND.getDefaultState());
        check(soil.amount(ash) == 0, "Replacement inherited sewage");
    }

    private static void covers(ServerWorld w, BlockPos bed) {
        var soil = SoilMoisture.get(w);
        var top = bed.up();
        w.setBlockState(bed, Blocks.SAND.getDefaultState());
        SoilMoisture.rain(w, bed);
        check(soil.amount(bed) == 1, "Rain did not soak in");
        soil.advance(w, bed);
        check(soil.amount(bed) == 0, "Exposed sand did not dry");
        w.setBlockState(top, Fluids.FLOWING_WATER.getFlowing(4, false).getBlockState());
        check(WATER.placeFluid(null, w, top, null) && soil.surface(bed) == 8
                && w.getFluidState(top).isOf(Fluids.FLOWING_WATER), "Flowing water bypassed infiltration");
        w.setBlockState(top, Blocks.AIR.getDefaultState());
        w.setBlockState(bed, Blocks.STONE.getDefaultState());
        SoilMoisture.rain(w, bed);
        check(soil.amount(bed) == 0 && soil.surface(bed) == 0, "Stone stored pore water");

        w.setBlockState(bed, BlockInit.ASH_BLOCK.getDefaultState());
        w.setBlockState(top, BlockInit.LOOSE_ASH.getDefaultState());
        check(WATER.placeFluid(null, w, top.up(), null) && soil.surface(bed) == 8, "Loose ash hid its bed");
        settle(w);
        check(soil.amount(bed) == 5 && soil.surface(bed) == 3 && !WATER.placeFluid(null, w, top.up(), null)
                && w.getBlockState(top).isOf(BlockInit.LOOSE_ASH) && w.isAir(top.up()), "Loose ash gained a source");
        w.setBlockState(top, Blocks.AIR.getDefaultState());
        w.setBlockState(bed, Blocks.AIR.getDefaultState());

        w.setBlockState(bed.down(), Blocks.STONE.getDefaultState());
        w.setBlockState(bed, Blocks.FARMLAND.getDefaultState());
        w.setBlockState(top, Blocks.WHEAT.getDefaultState());
        check(WATER.placeFluid(null, w, top, null) && soil.surface(bed) == 8, "Crop refused water");
        ticks(w, 1, 22);
        check(soil.amount(bed) == 0, "Farmland absorbed too quickly");
        ticks(w, 23, 480);
        check(soil.amount(bed) == 4 && soil.surface(bed) == 4
                && !WATER.placeFluid(null, w, top, null) && !WATER.placeFluid(null, w, top.up(), null)
                && w.getBlockState(top).isOf(Blocks.WHEAT) && w.isAir(top.up()),
                "Second pour destroyed a crop on saturated soil");
        w.setBlockState(top, Blocks.AIR.getDefaultState());
        ticks(w, 481, 520);
        standing(w, bed, 4);
        w.setBlockState(top, Blocks.WHEAT.getDefaultState());
        check(soil.surface(bed) == 0 && !WATER.placeFluid(null, w, top, null)
                && w.getBlockState(top).isOf(Blocks.WHEAT), "Replanted saturated bed accepted a bucket");
    }
}
