package net.thenotfish.alkimicraft.weather;

import java.util.ArrayList;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.world.GameMode;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.items.DewBowl;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.thenotfish.alkimicraft.blocks.AbstractWoodenBarrel;
import net.thenotfish.alkimicraft.blocks.PlumeDew;
import net.thenotfish.alkimicraft.blocks.PlumeHarvest;
import net.thenotfish.alkimicraft.blocks.entities.WoodenBarrelEntity;
import net.thenotfish.alkimicraft.init.BlockInit;
import org.slf4j.LoggerFactory;

/** Controlled 5-second observations in a disposable GameTest world. No growth or time skips
 * on a player's save. Start each plot with a cold climate cache and fully grown plants. */
final class RegionalPlots {
    private static final BlockPos SITE = new BlockPos(168, 96, 168);
    private static final ChunkPos CHUNK = new ChunkPos(SITE);

    static void verify(TestContext c) {
        var w = c.getWorld(); // The GameTest flat world provides a windless control.
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++) w.getChunk(CHUNK.x + x, CHUNK.z + z);
        for (var p : BlockPos.iterate(SITE.add(-32, -2, -32), SITE.add(32, -2, 32)))
            w.setBlockState(p, Blocks.STONE.getDefaultState(), Block.NOTIFY_LISTENERS);
        // Repeated runs reuse the isolated flat world. Keep the collector open to the sky.
        if (w.getBlockState(SITE.up(12)).isOf(BlockInit.PRESS)) w.removeBlock(SITE.up(12), false);
        int bare = run(c, w, 0, 1);
        int lone = run(c, w, 1, 1);
        int garden = run(c, w, 3, 1);
        int sparse = run(c, w, 7, 3);
        int small = run(c, w, 5, 1);
        int medium = run(c, w, 7, 1);
        int broad = run(c, w, 9, 1);
        int large = run(c, w, 11, 1);
        steadyCanopy(c, w);
        c.assertTrue(bare + lone + garden + sparse + small == 0, "Rain without continuous canopy");
        c.assertTrue(medium > 0 && large > broad && broad > medium && large < 500, "Rain footprint does not follow restored area");
    }

    private static int run(TestContext c, ServerWorld w, int side, int spacing) {
        var plot = new ArrayList<BlockPos>();

        // Keep the original grass controls. The positive rain fixtures use
        // layered vegetation over improved soil, also tested against monocrop.
        boolean mixed = side >= 7 && spacing == 1;
        var stems = BlockInit.PLUMEGRASS.getDefaultState().with(Properties.AGE_3, 3);
        for (var p : BlockPos.iterate(SITE.add(-10, 0, -10), SITE.add(10, 0, 10))) {
            w.setBlockState(p, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
            w.setBlockState(p.down(), BlockInit.ASH_BLOCK.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        for (int i = 0; i < side; i++) {
            for (int j = 0; j < side; j++) {
                var p = SITE.add((i - side / 2) * spacing, 0, (j - side / 2) * spacing);
                if (side >= 3 && p.equals(SITE)) {
                    // A rain collector needs restored soil under it. Leave the
                    // smaller legacy moisture controls exactly as they were.
                    if (side >= 7 && spacing == 1) w.setBlockState(p.down(), Blocks.SAND.getDefaultState());
                    continue;
                }
                w.setBlockState(p.down(), (mixed ? BlockInit.LOAMY_SAND : Blocks.SAND).getDefaultState());
                w.setBlockState(p, mixed ? RegimeTrial.canopy(p.getX(), p.getZ()) : stems);
                plot.add(p);
            }
        }
        var barrel = side == 1 ? SITE.north() : SITE;
        w.setBlockState(barrel, BlockInit.WOODEN_BARREL.getDefaultState());
        var climate = new DryClimate();
        int first = -1, six = -1, rain = -1, full = -1, area = 0, strong = 0;
        float peak = 0, intensity = 0, humidity = 0;
        var centers = Set.of(CHUNK);
        var gatherer = side == 3 ? c.createMockPlayer(GameMode.SURVIVAL) : null;
        if (gatherer != null) gatherer.setStackInHand(Hand.OFF_HAND, net.minecraft.item.Items.BOWL.getDefaultStack());
        var press = SITE.east(15).up(12);
        var shears = net.minecraft.item.Items.SHEARS.getDefaultStack();
        var regrow = new java.util.HashMap<BlockPos, Integer>();
        int bowlTime = -1, fills = 0, firstBowl = -1, drops = 0;
        // A marginal 7x7 catchment can take several cycles to recharge.
        int duration = mixed && side == 7 ? 5400 : side == 3 || mixed ? 2400 : 1440;
        int firstStop = -1, secondStart = -1;
        float fiveMinutes = 0, firstNight = 0;
        float[] humidMap = new float[35 * 35], rateMap = new float[35 * 35];
        float[] strongest = new float[rateMap.length];
        int peakSecond = 0;
        for (int n = 1; n <= duration; n++) {
            int t = n * 100;
            // This simulation samples every five seconds. Round the 22 s regrowth up to five samples.
            for (var site : plot)
                if (regrow.getOrDefault(site, -1) == n) w.setBlockState(site, stems);
            climate.step(w, centers, t, t);
            var air = climate.report(t, SITE);
            peak = Math.max(peak, air.humidity());
            intensity = Math.max(intensity, air.rain());
            if (n == 24) humidity = air.humidity();
            if (n == 60 && side == 1) c.assertTrue(w.isAir(SITE), "Isolated plume survived drought " + w.getBlockState(SITE) + " " + air);
            if (n <= 240) c.assertTrue(air.rain() == 0, "Freshly established bed rained on the first day");
            if (n == 180) firstNight = air.humidity();
            if (n == 60) fiveMinutes = air.humidity();
            if (rain > 0 && firstStop < 0 && air.rain() <= .01f) firstStop = n * 5;
            if (firstStop > 0 && secondStart < 0 && air.rain() > .01f) secondStart = n * 5;
            if (side == 3 && n <= 60) {
                var soil = BlockInit.LOAMY_SAND.getDefaultState();
                boolean suitable = net.thenotfish.alkimicraft.blocks.DesertPoplarSaplingBlock.suitable(soil, air);
                if (n == 1) c.assertTrue(!suitable, "Freshly planted patch instantly supported trees");
                if (n == 60) {
                    LoggerFactory.getLogger("RegionalPlots").info("POPLAR_PLOT 300s {}", air);
                    c.assertTrue(suitable && air.rain() == 0, "Small canopy failed to support poplar before rain");
                    c.assertTrue(!net.thenotfish.alkimicraft.blocks.DesertPoplarSaplingBlock.suitable(
                            Blocks.SAND.getDefaultState(), air), "No loam required");
                }
            }
            if (six < 0) {
                long ready = plot.stream().filter(p -> w.getBlockState(p).getOrEmpty(PlumeDew.BEADS).orElse(0) == 6).count();
                if (first < 0 && ready > 0) first = n * 5;
                if (ready >= 6) six = n * 5;
            }
            // Let six stems ripen for the plot comparison, then gather each new drop.
            if (gatherer != null && six > 0 && bowlTime < 0) {
                for (var p : plot) {
                    var state = w.getBlockState(p);
                    if (state.getOrEmpty(PlumeDew.BEADS).orElse(0) != 6) continue;
                    gatherer.setStackInHand(Hand.MAIN_HAND, shears);
                    var harvest = new PlumeHarvest();
                    for (int tick = 0; tick < PlumeHarvest.SHEAR_TICKS; tick++) harvest.advance(gatherer, p);
                    regrow.put(p, n + 5);
                    gatherer.setStackInHand(Hand.MAIN_HAND, net.minecraft.item.ItemStack.EMPTY);
                    PressTrial.cycle(gatherer, press);
                    drops++;
                    if (drops == DewBowl.CAPACITY) firstBowl = n * 5;
                    if (DewBowl.amount(gatherer.getOffHandStack()) == DewBowl.CAPACITY) {
                        if (++fills == 3) bowlTime = n * 5;
                        gatherer.setStackInHand(Hand.OFF_HAND, DewBowl.withAmount(gatherer.getOffHandStack(), 0));
                        break;
                    }
                }
            }
            if (side == 3 && n % 240 == 0 && bowlTime < 0)
                LoggerFactory.getLogger("RegionalPlots").info("RAIN_MIST night={} drops={} firstBowl={}", n / 240, drops, firstBowl);
            if (rain < 0 && air.rain() > .01f) rain = n * 5;
            if (full < 0 && AbstractWoodenBarrel.getLevel(w.getBlockState(barrel)) == 3) full = n * 5;
            int wet = 0, core = 0;
            var field = climate.rainField(SITE);
            for (int i = -17; i <= 17; i++) {
                for (int j = -17; j <= 17; j++) {
                    var p = SITE.add(i, 0, j);
                    int index = (j + 17) * 35 + i + 17;
                    var sample = climate.sample(p);
                    if (n == 24) humidMap[index] = sample.humidity(t, p.getY());
                    float rate = sample.rain();
                    rateMap[index] = rate;
                    if (rate > .01f) wet++;
                    if (rate >= .15f) core++;
                    if (Math.abs(i) <= 12 && Math.abs(j) <= 12)
                        c.assertTrue(Math.abs(rate - field.at(p.getX(), p.getZ())) < .0021f, "Client rain mismatch");
                }
            }
            if (wet > area || (wet == area && core > strong)) {
                strongest = rateMap.clone();
                peakSecond = n * 5;
            }
            area = Math.max(area, wet);
            strong = Math.max(strong, core);
            if (n == 120 || n * 5 == rain) {
                var old = climate.sample(SITE);
                var regs = w.getRegistryManager();
                var saved = climate.writeNbt(new NbtCompound(), regs);
                climate = DryClimate.read(saved, regs);
                if (side == 11) {
                    for (var cell : saved.getList("cells", NbtCompound.COMPOUND_TYPE))
                        ((NbtCompound) cell).remove("cloud");
                    saved.remove("showers");
                    var legacy = DryClimate.read(saved, regs);
                    var loaded = legacy.report(t, SITE);
                    c.assertTrue(loaded.humidity() == air.humidity() && loaded.temperature() == air.temperature()
                            && loaded.cover() == air.cover() && loaded.ground() == air.ground() && loaded.rain() == 0,
                            "Legacy climate lost ecology or leaked unverified surface rain");
                    c.assertTrue((legacy.sample(SITE).cloud() > 0) == (old.rain() > 0), "Legacy rain budget");
                    if (old.rain() > .01f) {
                        legacy.step(w, centers, t + 100, t + 100);
                        c.assertTrue(legacy.sample(SITE).rain() > .01f && legacy.sample(SITE.east(5)).rain() == 0,
                                "Legacy shower failed to resume over the new interior");
                    }
                }
                c.assertTrue(old.equals(climate.sample(SITE)) && air.equals(climate.report(t, SITE)), "Climate lost on reload");
            }
        }
        // Keep a spatial record for visual comparison, separate from game screenshots.
        var csv = new StringBuilder("x,z,canopy,humidity120,rainAtLargestFootprint,second\n");
        for (int k = 0; k < humidMap.length; k++) {
            int x = k % 35 - 17, z = k / 35 - 17;
            csv.append(x).append(',').append(z).append(',').append(plot.contains(SITE.add(x, 0, z)) ? 1 : 0)
                    .append(',').append(humidMap[k]).append(',').append(strongest[k]).append(',').append(peakSecond).append('\n');
        }
        try {
            java.nio.file.Files.writeString(java.nio.file.Path.of("plot-" + plot.size() + "-" + spacing + ".csv"), csv);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        LoggerFactory.getLogger("RegionalPlots").info("PLOT stems={} spacing={} RH120={} peakRH={} first={} six={} rain={} maxArea={} maxCore={} maxRate={} full={}",
                plot.size(), spacing, humidity, peak, first, six, rain, area, strong, intensity, full);
        LoggerFactory.getLogger("RegionalPlots").info("RAIN_DAY stems={} spacing={} RH120={} RH300={} RH900={} first={} stop={} resume={} full={}",
                plot.size(), spacing, humidity, fiveMinutes, firstNight, rain, firstStop, secondStart, full);
        if (side == 3) {
            w.removeBlock(press, false);
            LoggerFactory.getLogger("RegionalPlots").info("RAIN_PRESS drops={} firstBowl={} barrel={}", drops, firstBowl, bowlTime);
            c.assertTrue(six > 0 && firstBowl > six && bowlTime > firstBowl, "Small plot failed to refill the dew bowl over multiple harvests");
            LoggerFactory.getLogger("RegionalPlots").info("DEW_BOWL drops={} seconds={}", fills * DewBowl.CAPACITY, bowlTime);
        }
        if (side < 3 || spacing > 1) c.assertTrue(first == -1, "Isolated plume yielded water");
        if (side >= 7 && spacing == 1) {
            c.assertTrue(full > rain && firstStop > rain && secondStart > firstStop,
                    "No capture, dry break or second rain on a mature stand");
            if (side == 11) checkTravel(c, w, climate);
            for (var p : plot) w.removeBlock(p, false);
            for (int n = 1; n <= 30; n++) climate.step(w, centers, duration * 100L + 100 * n, 100 * n);
            c.assertTrue(climate.sample(SITE).rain() < .01f, "Rain did not recede");
        }
        return area;
    }

    private static void steadyCanopy(TestContext c, ServerWorld w) {
        for (var site : BlockPos.iterate(SITE.add(-5, 0, -5), SITE.add(5, 0, 5))) {
            if (site.equals(SITE)) continue;
            w.setBlockState(site.down(), BlockInit.LOAMY_SAND.getDefaultState());
            w.setBlockState(site, RegimeTrial.canopy(site.getX(), site.getZ()));
        }
        var climate = new DryClimate();
        var centers = Set.of(CHUNK);
        int first = -1, stopped = -1, resumed = -1, dry = 0, longest = 0, wet = 0, total = 0;
        int starts = 0, minRate = 1000;
        boolean raining = false;
        w.removeBlock(SITE, false);
        for (int i = 1; i <= 1800; i++) {
            // Drain only full barrels so the next sample can register actual new water.
            if (i == 1 || AbstractWoodenBarrel.getLevel(w.getBlockState(SITE)) == 3) {
                w.removeBlock(SITE, false);
                w.setBlockState(SITE, BlockInit.WOODEN_BARREL.getDefaultState());
            }
            int before = collected(w, SITE);
            // Constant night, front and wind. Only the internal moisture state evolves.
            climate.step(w, centers, 3300L, 18000L);
            int delta = collected(w, SITE) - before;
            float rate = climate.sample(SITE).rain();
            float client = climate.rainField(SITE).at(SITE.getX(), SITE.getZ());
            c.assertTrue(Math.abs(client - rate) < .0021f, "Rain field diverged");
            if (rate > .01f) {
                c.assertTrue(delta > 0, "Open barrel missed rain");
                if (!raining) starts++;
                if (first < 0) first = i * 5;
                if (stopped > 0 && resumed < 0) resumed = i * 5;
                dry = 0;
                wet++;
                total += delta;
            } else {
                c.assertTrue(delta == 0, "Dry interval filled barrel");
                if (raining && stopped < 0) stopped = i * 5;
                if (first > 0) longest = Math.max(longest, ++dry);
            }
            if (i > 120) minRate = Math.min(minRate, Math.round(rate * 1000));
            raining = rate > .01f;
        }
        LoggerFactory.getLogger("RegionalPlots").info("RAIN_STEADY first={} stop={} resume={} starts={} wetSeconds={} longestDry={} minAfter600s={} water={}",
                first, stopped, resumed, starts, wet * 5, longest * 5, minRate / 1000f, total);
        c.assertTrue(first > 0 && stopped > first && resumed > stopped && longest >= 6, "No break in steady-canopy rain");
    }

    private static int collected(ServerWorld w, BlockPos pos) {
        return 100 * AbstractWoodenBarrel.getLevel(w.getBlockState(pos))
                + ((WoodenBarrelEntity) w.getBlockEntity(pos)).progressPercent();
    }

    private static void checkTravel(TestContext c, ServerWorld w, DryClimate climate) {
        var here = Set.of(CHUNK);
        var away = Set.of(new ChunkPos(CHUNK.x + 2, CHUNK.z));
        for (int n = 2401; n <= 4320; n++) {
            climate.step(w, here, n * 100, n * 100);
            if (climate.sample(SITE).rain() < .3f) continue;
            w.removeBlock(SITE, false);
            w.setBlockState(SITE, BlockInit.WOODEN_BARREL.getDefaultState());
            var vessel = (WoodenBarrelEntity) w.getBlockEntity(SITE);
            DryClimate.collect(w, SITE, .075f);
            c.assertTrue(vessel.progressPercent() == 16, "Drizzle treated as heavy rain");
            var data = vessel.createNbt(w.getRegistryManager());
            w.removeBlock(SITE, false);
            w.setBlockState(SITE, BlockInit.WOODEN_BARREL.getDefaultState());
            vessel = (WoodenBarrelEntity) w.getBlockEntity(SITE);
            vessel.readNbt(data, w.getRegistryManager());
            for (int j = 1; j <= 6; j++) climate.step(w, away, (n + j) * 100, (n + j) * 100);
            c.assertTrue(vessel.progressPercent() == 16 && w.getBlockState(SITE).isOf(BlockInit.WOODEN_BARREL),
                    "Absent owner lost or gained water outside the nine chunks");
            climate.step(w, here, (n + 7) * 100, (n + 7) * 100);
            c.assertTrue(vessel.progressPercent() > 16, "Return failed to resume rain");
            LoggerFactory.getLogger("RegionalPlots").info("TRAVEL progress 16%, reload + 30s away 16%, return {}%", vessel.progressPercent());
            return;
        }
        throw new AssertionError("Travel fixture never received rain");
    }
}
