package net.thenotfish.alkimicraft.weather;

import java.util.ArrayList;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.thenotfish.alkimicraft.blocks.AbstractWoodenBarrel;
import net.thenotfish.alkimicraft.blocks.PlumeDew;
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
        int bare = run(c, w, 0, 1);
        int lone = run(c, w, 1, 1);
        int garden = run(c, w, 3, 1);
        int sparse = run(c, w, 7, 3);
        int small = run(c, w, 5, 1);
        int medium = run(c, w, 7, 1);
        int broad = run(c, w, 9, 1);
        int large = run(c, w, 11, 1);
        c.assertTrue(bare + lone + garden + sparse + small == 0, "Rain without continuous canopy");
        c.assertTrue(medium > 0 && large > broad && broad > medium && large < 500, "Rain footprint does not follow restored area");
    }

    private static int run(TestContext c, ServerWorld w, int side, int spacing) {
        var plot = new ArrayList<BlockPos>();

        var stems = BlockInit.PLUMEGRASS.getDefaultState().with(Properties.AGE_3, 3);
        for (var p : BlockPos.iterate(SITE.add(-10, 0, -10), SITE.add(10, 0, 10))) {
            w.setBlockState(p, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
            w.setBlockState(p.down(), BlockInit.ASH_BLOCK.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        for (int i = 0; i < side; i++) {
            for (int j = 0; j < side; j++) {
                var p = SITE.add((i - side / 2) * spacing, 0, (j - side / 2) * spacing);
                if (side >= 3 && p.equals(SITE)) continue;
                w.setBlockState(p.down(), Blocks.SAND.getDefaultState());
                w.setBlockState(p, stems);
                plot.add(p);
            }
        }
        var barrel = side == 1 ? SITE.north() : SITE;
        w.setBlockState(barrel, BlockInit.WOODEN_BARREL.getDefaultState());
        var climate = new DryClimate();
        int first = -1, six = -1, rain = -1, full = -1, area = 0, strong = 0;
        float peak = 0, intensity = 0, humidity = 0;
        var centers = Set.of(CHUNK);
        int duration = side <= 3 ? 720 : 240;
        float[] humidMap = new float[35 * 35], rateMap = new float[35 * 35];
        float[] strongest = new float[rateMap.length];
        int peakSecond = 0;
        for (int n = 1; n <= duration; n++) {
            int t = n * 100;
            climate.step(w, centers, t, t);
            var air = climate.report(t, SITE);
            peak = Math.max(peak, air.humidity());
            intensity = Math.max(intensity, air.rain());
            if (n == 24) humidity = air.humidity();
            if (six < 0) {
                long ready = plot.stream().filter(p -> w.getBlockState(p).get(PlumeDew.BEADS) == 6).count();
                if (first < 0 && ready > 0) first = n * 5;
                if (ready >= 6) six = n * 5;
            }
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
            if (n == 120) {
                var regs = w.getRegistryManager();
                climate = DryClimate.read(climate.writeNbt(new NbtCompound(), regs), regs);
                c.assertTrue(air.equals(climate.report(t, SITE)), "Climate lost on reload");
            }
        }
        // Keep a spatial record for visual comparison, separate from game screenshots.
        var csv = new StringBuilder("x,z,plume,humidity120,rainAtLargestFootprint,second\n");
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
        if (side == 3) c.assertTrue(six > 0, "Small plot failed to dew");
        if (side < 3 || spacing > 1) c.assertTrue(first == -1, "Isolated plume yielded water");
        if (side >= 7 && spacing == 1) {
            c.assertTrue(full > 0, "No rain captured");
            if (side == 11) checkTravel(c, w, climate);
            for (var p : plot) w.removeBlock(p, false);
            for (int n = 1; n <= 30; n++) climate.step(w, centers, 24000 + 100 * n, 100 * n);
            c.assertTrue(climate.sample(SITE).rain() < .01f, "Rain did not recede");
        }
        return area;
    }

    private static void checkTravel(TestContext c, ServerWorld w, DryClimate climate) {
        var here = Set.of(CHUNK);
        var away = Set.of(new ChunkPos(CHUNK.x + 2, CHUNK.z));
        for (int n = 241; n <= 480; n++) {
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
