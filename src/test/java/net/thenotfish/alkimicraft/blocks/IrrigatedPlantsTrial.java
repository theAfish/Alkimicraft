package net.thenotfish.alkimicraft.blocks;

import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.water.SoilMoisture;
import net.thenotfish.alkimicraft.water.SoilTrial;
import net.thenotfish.alkimicraft.weather.DryClimate;

import static net.minecraft.state.property.Properties.MOISTURE;
import static net.thenotfish.alkimicraft.blocks.PlantVitality.Response.*;

public final class IrrigatedPlantsTrial {
    private static final DryClimate.Report DROUGHT = new DryClimate.Report(28, 0, 0, 0, 0);

    // The headless test server lacks The Dry. Check real soil storage and
    // vanilla farmland in an isolated patch of air on the integrated server.
    public static void dry(ServerWorld world, BlockPos origin) {
        var polluted = origin.west(2);
        var field = origin.east(2);
        var spill = field.east();
        var channel = origin.south();
        var bare = origin.south(2);
        var buried = bare.down();
        var beans = BlockInit.FERTILE_BEANS.getDefaultState();
        try {
            // Isolated root zones. Remove excess standing water before checking the roots alone.
            for (var p : new BlockPos[]{origin, polluted, bare, buried}) world.setBlockState(p, Blocks.SAND.getDefaultState());
            check(SoilMoisture.pour(world, origin, false) == SoilMoisture.Pour.PLACED
                    && SoilMoisture.pour(world, polluted, true) == SoilMoisture.Pour.PLACED, "Soil pour");
            check(PlantWater.soil(world, origin) == PlantWater.DRY, "Surface water reached roots instantly");
            SoilTrial.settle(world);
            for (var p : new BlockPos[]{origin, polluted}) world.setBlockState(p.up(), Blocks.AIR.getDefaultState());
            check(SoilMoisture.at(world, origin) == 3 && SoilMoisture.at(world, polluted) == -3
                    && PlantWater.nearRoots(world, origin.up()) == PlantWater.FRESH
                    && PlantWater.nearRoots(world, polluted.up()) == PlantWater.POLLUTED
                    && PlantWater.nearRoots(world, bare.up()) == PlantWater.DRY, "Shared moisture between roots");
            check(PlantVitality.response(world, origin.up(), beans, DROUGHT, 0, 0) == GROW
                    && PlantVitality.response(world, bare.up(), beans, DROUGHT, 0, 0) == HARM
                    && PlantVitality.response(world, polluted.up(), BlockInit.GLASSWORT.getDefaultState(), DROUGHT, 0, 0)
                    == GROW, "Root water or salt tolerance");

            var soil = Blocks.FARMLAND.getDefaultState().with(MOISTURE, 1);
            world.setBlockState(field.down(), Blocks.DIRT.getDefaultState());
            world.setBlockState(field, soil);
            world.setBlockState(spill, BlockInit.TOXIC_SEWAGE.getDefaultState());
            soil.randomTick(world, field, world.random);
            check(world.getBlockState(field).get(MOISTURE) == 0, "Adjacent wet soil or sewage watered farmland");
            world.setBlockState(spill, Blocks.AIR.getDefaultState());
            check(SoilMoisture.pour(world, field, false) == SoilMoisture.Pour.PLACED, "Farmland pour");
            SoilTrial.settle(world);
            check(world.getBlockState(field).get(MOISTURE) == 7 && SoilMoisture.at(world, field) == 4
                    && SoilMoisture.at(world, field.down()) == 4 && world.isAir(field.up()),
                    "Farmland failed to retain its share");
            world.setBlockState(field, soil);
            soil.randomTick(world, field, world.random);
            check(world.getBlockState(field).get(MOISTURE) == 7, "Farmland lost stored water");

            world.setBlockState(channel.down(), Blocks.STONE.getDefaultState());
            world.setBlockState(channel, BlockInit.IRRIGATION_CHANNEL.getDefaultState().with(IrrigationChannel.WET, true));
            PlantWater.irrigateFarmland(world, channel);
            check(SoilMoisture.at(world, bare) > 0 && SoilMoisture.at(world, buried) == 0, "Channel missed topsoil");
            check(PlantWater.nearRoots(world, polluted.up()) == PlantWater.POLLUTED
                    && PlantVitality.response(world, polluted.up(), beans, DROUGHT, 0, 0) == HARM,
                    "Channel masked contaminated soil");
        } finally {
            for (var p : new BlockPos[]{channel, channel.down(), spill, field.up(), field, field.down(), bare, buried,
                    origin.up(), origin, polluted.up(), polluted})
                world.setBlockState(p, Blocks.AIR.getDefaultState());
        }
    }

    private static void check(boolean condition, String failure) {
        if (!condition) throw new AssertionError(failure);
    }

    public static void verify(TestContext c) {
        var world = c.getWorld();
        var channel = c.getAbsolutePos(new BlockPos(3, 3, 3));
        var bank = channel.add(2, 0, 2);
        var plant = bank.up();
        var dry = BlockInit.IRRIGATION_CHANNEL.getDefaultState();
        var wet = dry.with(IrrigationChannel.WET, true);
        var beans = BlockInit.FERTILE_BEANS.getDefaultState();
        world.setBlockState(channel.down(), Blocks.STONE.getDefaultState());
        world.setBlockState(bank.down(), Blocks.STONE.getDefaultState());
        world.setBlockState(bank, Blocks.SAND.getDefaultState());
        world.setBlockState(plant, BlockInit.SAND_CRUST.getDefaultState());
        world.setBlockState(channel, dry);
        c.assertTrue(PlantWater.nearRoots(world, plant) == PlantWater.DRY
                && PlantVitality.response(world, plant, beans, DROUGHT, 0, 0) == HARM, "Dry channel fed roots");
        world.setBlockState(channel, wet);
        c.assertTrue(PlantWater.nearRoots(world, plant.up()) == PlantWater.DRY, "Channel watered uphill");
        c.assertTrue(world.getFluidState(channel).isEmpty() && PlantWater.nearRoots(world, plant) == PlantWater.FRESH
                && PlantWater.nearRock(world, plant) == PlantWater.FRESH
                && PlantVitality.response(world, plant, beans, DROUGHT, 0, 0) == GROW, "Channel irrigation failed");
        world.getBlockState(plant).randomTick(world, plant, world.random);
        c.assertTrue(world.getBlockState(plant).get(Properties.AGE_3) == 1, "Irrigated crust failed to grow");
        var spill = bank.north();
        world.setBlockState(spill, BlockInit.TOXIC_SEWAGE.getDefaultState());
        world.getBlockState(plant).randomTick(world, plant, world.random);
        c.assertTrue(PlantWater.nearRoots(world, plant) == PlantWater.POLLUTED
                && PlantWater.nearRock(world, plant) == PlantWater.POLLUTED
                && world.getBlockState(plant).get(Properties.AGE_3) == 0, "Channel masked sewage");
        world.setBlockState(spill, Blocks.AIR.getDefaultState());
        world.setBlockState(plant, Blocks.AIR.getDefaultState());

        var lower = channel.add(-2, -1, 2);
        var higher = channel.add(1, 1, 0);
        var far = channel.north(3);
        var field = Blocks.FARMLAND.getDefaultState().with(MOISTURE, 1);
        for (var pos : new BlockPos[]{bank, lower, higher, far}) world.setBlockState(pos, field);
        PlantWater.irrigateFarmland(world, channel);
        for (var pos : new BlockPos[]{bank, lower, higher, far}) {
            boolean reached = pos.equals(bank) || pos.equals(lower);
            c.assertTrue(world.getBlockState(pos).get(MOISTURE) == (reached ? 7 : 1), "Pulse range " + pos);
            world.setBlockState(pos, field);
            field.randomTick(world, pos, world.random);
            c.assertTrue(world.getBlockState(pos).get(MOISTURE) == (reached ? 7 : 0), "Tick range " + pos);
        }
        world.setBlockState(channel, dry);
        world.getBlockState(bank).randomTick(world, bank, world.random);
        c.assertTrue(world.getBlockState(bank).get(MOISTURE) == 6, "Empty channel prevented drying");
        world.setBlockState(channel, Blocks.WATER.getDefaultState());
        world.getBlockState(far).randomTick(world, far, world.random);
        c.assertTrue(world.getBlockState(far).get(MOISTURE) == 7, "Reduced vanilla irrigation reach");
        c.complete();
    }
}
