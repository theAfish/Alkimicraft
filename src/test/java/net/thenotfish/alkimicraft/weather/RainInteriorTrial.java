package net.thenotfish.alkimicraft.weather;

import io.netty.buffer.Unpooled;
import java.util.Set;
import java.util.HashMap;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.thenotfish.alkimicraft.blocks.AbstractWoodenBarrel;
import net.thenotfish.alkimicraft.blocks.entities.WoodenBarrelEntity;
import net.thenotfish.alkimicraft.init.BlockInit;
import org.slf4j.LoggerFactory;

/** Identical cold-start landscapes, an exposed vessel at each probe, 5 s per step. */
final class RainInteriorTrial {
    private static final BlockPos SITE = new BlockPos(600, 96, 600);
    private static final Set<ChunkPos> CENTERS = Set.of(new ChunkPos(SITE));
    private static final org.slf4j.Logger LOG = LoggerFactory.getLogger("RainInteriorTrial");

    private enum Plot {
        SMALL(2), SQUARE(5), LARGE(7), STRIP(2), ISLANDS(2), SPLIT(4), NOTCH(7), WIND(5), OFFSET(5), SAND(5);
        final int radius;
        Plot(int radius) { this.radius = radius; }
        int center() { return this == SPLIT || this == ISLANDS ? -radius - 2 : 0; }
        boolean contains(int x, int z) {
            if (this == STRIP) return Math.abs(x) <= radius && Math.abs(z) <= 10;
            if (this == NOTCH && ((x >= 1 && z >= 2) || (x >= -4 && x <= -3 && Math.abs(z) <= 1))) return false;
            return Math.abs(Math.abs(x) + center()) <= radius && Math.abs(z) <= radius;
        }
        boolean edge(int x, int z) {
            return !contains(x - 1, z) || !contains(x + 1, z) || !contains(x, z - 1) || !contains(x, z + 1);
        }
    }

    static void verify(TestContext c) {
        var w = c.getWorld();
        var cp = new ChunkPos(SITE);
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) w.getChunk(cp.x + x, cp.z + z);
        for (var p : BlockPos.iterate(SITE.add(-32, 0, -32), SITE.add(32, 0, 32))) {
            w.setBlockState(p.down(2), Blocks.STONE.getDefaultState(), Block.NOTIFY_LISTENERS);
            w.setBlockState(p.down(), BlockInit.ASH_BLOCK.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        int square = 0;
        for (var plot : Plot.values()) {
            int area = run(c, w, plot);
            if (plot == Plot.SQUARE) square = area;
            if (plot == Plot.LARGE) c.assertTrue(area > square, "Expanding the stand did not expand its core");
            if (plot == Plot.OFFSET || plot == Plot.WIND || plot == Plot.SAND)
                c.assertTrue(area == square, "Footprint depends on phase, wind or a bare sand apron");
        }
    }

    private static int water(ServerWorld w, BlockPos p) {
        int level = AbstractWoodenBarrel.getLevel(w.getBlockState(p));
        return level == 3 ? 300 : level * 100 + ((WoodenBarrelEntity) w.getBlockEntity(p)).progressPercent();
    }

    private static int run(TestContext c, ServerWorld w, Plot plot) {
        var site = plot == Plot.OFFSET ? SITE.add(1, 0, -1) : SITE;
        var center = site.east(plot.center());
        var edge = center.east(plot.radius);
        var outer = edge.east();
        var hole = site.west(3);
        for (var p : BlockPos.iterate(SITE.add(-14, 0, -14), SITE.add(14, 0, 14))) {
            w.removeBlock(p, false);
            boolean inside = plot.contains(p.getX() - site.getX(), p.getZ() - site.getZ());
            w.setBlockState(p.down(), (inside ? BlockInit.LOAMY_SAND : plot == Plot.SAND ? Blocks.SAND : BlockInit.ASH_BLOCK).getDefaultState());
            if (inside) w.setBlockState(p, RegimeTrial.canopy(p.getX(), p.getZ()));
        }
        var barrel = BlockInit.WOODEN_BARREL.getDefaultState();
        for (var p : new BlockPos[]{center, edge, outer}) w.setBlockState(p, barrel);
        if (plot == Plot.NOTCH) w.setBlockState(hole, barrel);
        var climate = new DryClimate();
        int max = 0, heavy = 0, spill = 0, rim = 0, first = -1, stop = -1, again = -1;
        DryClimate.Report a = null, b = null, d = null;
        boolean checkedWire = false, checkedTaper = false, both = false;
        for (int n = 1; n <= 2160; n++) {
            int tick = n * 100;
            if (plot == Plot.WIND)
                climate.step(w, CENTERS, tick, tick, (world, pos, wind) ->
                        wind.openWind(pos.getY()) * AshWind.surfaceExposure(world, pos, wind));
            else climate.step(w, CENTERS, tick, tick);
            var current = climate.report(tick, center);
            if (n == 60) LOG.info("CORE_DAY {} t=300 RH={}/{}/{} temp={}/{}/{}", plot,
                    pct(current.humidity()), pct(climate.report(tick, edge).humidity()), pct(climate.report(tick, outer).humidity()),
                    current.temperature(), climate.report(tick, edge).temperature(), climate.report(tick, outer).temperature());
            if (first < 0 && current.rain() > .01f || n == 2160 && first < 0)
                snapshot(c, w, plot, site, climate, tick);
            if (current.rain() > .01f) {
                if (first < 0) first = n * 5;
                if (stop > 0 && again < 0) again = n * 5;
            } else if (first > 0 && stop < 0) stop = n * 5;
            var field = climate.rainField(site);
            int wet = 0, strong = 0, outside = 0, boundary = 0;
            if (plot == Plot.SPLIT && current.rain() > .01f && climate.sample(site.east(6)).rain() > .01f)
                both = true;
            if (plot == Plot.SQUARE && !checkedTaper && current.rain() > .8f) {
                float inner = climate.sample(site.east(2)).rain();
                float mid = climate.sample(site.east(3)).rain();
                float fringe = climate.sample(site.east(4)).rain();
                c.assertTrue(inner > mid && mid > fringe && fringe > 0 && climate.sample(edge).rain() == 0,
                        "Abrupt or reversed falloff at the rim");
                LOG.info("CORE_TAPER t={} center={} inner={} mid={} fringe={} rim=0", n * 5, current.rain(), inner, mid, fringe);
                checkedTaper = true;
            }
            if (field.rates().length > 0) {
                if (!checkedWire) {
                    var buf = new RegistryByteBuf(Unpooled.buffer(), w.getRegistryManager());
                    try {
                        DryClimate.RainField.CODEC.encode(buf, field);
                        c.assertTrue(buf.readableBytes() <= 637, "Oversized rain snapshot");
                        field = DryClimate.RainField.CODEC.decode(buf);
                        c.assertTrue(!buf.isReadable(), "Trailing rain bytes");
                        checkedWire = true;
                    } finally {
                        buf.release();
                    }
                }
                for (int x = -18; x <= 18; x++) for (int z = -18; z <= 18; z++) {
                    var pos = site.add(x, 0, z);
                    float rate = climate.sample(pos).rain();
                    if (Math.abs(x) <= 12 && Math.abs(z) <= 12)
                        c.assertTrue(rate == field.at(pos.getX(), pos.getZ()), "Client field mismatch");
                    if (rate <= .01f) continue;
                    wet++;
                    if (rate >= .15f) strong++;
                    if (!plot.contains(x, z)) outside++;
                    else if (plot.edge(x, z)) boundary++;
                }
            }
            if (n == 180 || wet > max || (wet == max && strong > heavy)) {
                a = current;
                b = climate.report(tick, edge);
                d = climate.report(tick, outer);
            }
            max = Math.max(max, wet);
            heavy = Math.max(heavy, strong);
            spill = Math.max(spill, outside);
            rim = Math.max(rim, boundary);
        }
        LOG.info("CORE_{} wet/strong={}/{} outside={} rim={} first/stop/resume={}/{}/{} RH={}/{}/{} rate={}/{}/{} barrel={}/{}/{} hole={}",
                plot, max, heavy, spill, rim, first, stop, again, pct(a.humidity()), pct(b.humidity()), pct(d.humidity()),
                pct(a.rain()), pct(b.rain()), pct(d.rain()), water(w, center), water(w, edge), water(w, outer),
                plot == Plot.NOTCH ? water(w, hole) : -1);
        c.assertTrue(rim == 0 && spill == 0 && water(w, edge) == 0 && water(w, outer) == 0,
                "Rain crossed the restored rim " + plot);
        if (plot == Plot.SMALL || plot == Plot.STRIP || plot == Plot.ISLANDS) {
            c.assertTrue(max == 0 && water(w, center) == 0, "Rain on a thin or separated plot " + plot);
        } else {
            c.assertTrue(max > heavy && heavy > 0 && checkedWire, "Missing sheltered rain gradient " + plot);
            if (plot == Plot.NOTCH)
                c.assertTrue(water(w, hole) == 0 && water(w, center) == 0, "Rain leaked across a notch or ash hole");
            else
                c.assertTrue(water(w, center) == 300 && first > 1200 && stop > first && again > stop,
                        "Failed capture, dry break or second shower " + plot);
        }
        if (plot == Plot.SQUARE) {
            c.assertTrue(checkedTaper, "No taper sample");
            expand(c, w, climate, edge);
        }
        if (plot == Plot.SPLIT) c.assertTrue(both, "Two separate stands failed to support independent cores");
        return max;
    }

    // Enlarge the same mature stand without resetting the atmosphere or moving
    // the dry rim collector. The original rim should now lie inside the new one.
    private static void expand(TestContext c, ServerWorld w, DryClimate climate, BlockPos oldEdge) {
        for (var p : BlockPos.iterate(SITE.add(-7, 0, -7), SITE.add(7, 0, 7))) {
            if (Plot.SQUARE.contains(p.getX() - SITE.getX(), p.getZ() - SITE.getZ())) continue;
            w.setBlockState(p.down(), BlockInit.LOAMY_SAND.getDefaultState());
            w.setBlockState(p, RegimeTrial.canopy(p.getX(), p.getZ()));
        }
        var rim = SITE.east(7);
        w.setBlockState(rim, BlockInit.WOODEN_BARREL.getDefaultState());
        w.setBlockState(rim.east(), BlockInit.WOODEN_BARREL.getDefaultState());
        for (int n = 2161; n <= 3600; n++) {
            climate.step(w, CENTERS, n * 100, n * 100);
            c.assertTrue(water(w, rim) == 0 && water(w, rim.east()) == 0, "Expansion leaked across the new rim");
            if (water(w, oldEdge) == 0 || climate.sample(SITE).rain() < .4f) continue;
            int before = water(w, oldEdge);
            // Open a single ash hole beneath this vessel mid-shower.
            w.setBlockState(oldEdge.down(), BlockInit.ASH_BLOCK.getDefaultState());
            climate.step(w, CENTERS, (n + 1) * 100, (n + 1) * 100);
            c.assertTrue(climate.sample(SITE).rain() > 0 && climate.sample(oldEdge).rain() == 0
                    && water(w, oldEdge) == before, "The hole kept collecting rain or the whole shower stopped");
            LOG.info("CORE_EXPAND t={} firstGain={} rim=0 outer=0 holeGain=0 center={}", n * 5, before,
                    climate.sample(SITE).rain());
            return;
        }
        throw new AssertionError("Expansion did not wet the previous rim");
    }

    // Compare the actual surface against the original unfiltered interpolation
    // on the same cloud snapshot. Neither a taper nor overlapping nuclei can
    // deliver more rain than the local sky supplies, apart from byte rounding.
    private static void snapshot(TestContext c, ServerWorld w, Plot plot, BlockPos site, DryClimate climate, int tick) {
        var cloud = new HashMap<Long, Float>();
        var saved = climate.writeNbt(new NbtCompound(), w.getRegistryManager());
        for (var entry : saved.getList("cells", NbtCompound.COMPOUND_TYPE)) {
            var tag = (NbtCompound)entry;
            cloud.put(tag.getLong("node"), tag.getFloat("rain"));
        }
        var csv = new StringBuilder("x,z,restored,humidity,temperature,aloft,surface\n");
        for (int z = -16; z <= 16; z++) for (int x = -16; x <= 16; x++) {
            var p = site.add(x, 0, z);
            int a = DryClimate.firstNode(p.getX()), b = DryClimate.firstNode(p.getZ());
            float supply = 0;
            for (int i = a; i < a + 4; i++) for (int j = b; j < b + 4; j++)
                supply += DryClimate.weight(p.getX(), i) * DryClimate.weight(p.getZ(), j)
                        * cloud.getOrDefault(ChunkPos.toLong(i, j), 0f);
            var air = climate.report(tick, p);
            c.assertTrue(air.rain() <= supply + .002f, "More precipitation than local supply");
            csv.append(x).append(',').append(z).append(',').append(plot.contains(x, z) ? 1 : 0).append(',')
                    .append(air.humidity()).append(',').append(air.temperature()).append(',')
                    .append(supply).append(',').append(air.rain()).append('\n');
        }
        try {
            java.nio.file.Files.writeString(java.nio.file.Path.of("rain-" + plot + ".csv"), csv);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private static int pct(float n) { return Math.round(100 * n); }
}
