package net.thenotfish.alkimicraft.weather;

import io.netty.buffer.Unpooled;
import java.util.Set;
import net.minecraft.block.Blocks;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.state.property.Properties;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.thenotfish.alkimicraft.init.BlockInit;
import org.slf4j.LoggerFactory;

/** No client or desktop needed. Exercise the real server samplers, command
 * permissions and payload codec in the isolated flat GameTest dimension. */
final class ClimateMapTrial {
    static void verify(TestContext c) {
        var w = c.getWorld();
        var server = w.getServer();
        var node = server.getCommandManager().getDispatcher().getRoot().getChild("alkiclimate");
        c.assertTrue(node != null && !node.canUse(server.getCommandSource().withLevel(0))
                && !node.canUse(server.getCommandSource().withLevel(1))
                && node.canUse(server.getCommandSource().withLevel(2)), "Climate map permission");
        for (var mode : new String[]{"wind", "humidity", "off"})
            c.assertTrue(node.getChild(mode) != null, "Missing layer " + mode);
        // Keep the wind survey clear of the pipe bed in CrownTests.
        var center = new BlockPos(392, 96, 536);
        var cp = new ChunkPos(center);
        for (int i = -2; i <= 2; i++)
            for (int j = -2; j <= 2; j++) w.getChunk(cp.x + i, cp.z + j);
        // Isolate the entire humidity footprint from the flat world's grass.
        for (var pos : BlockPos.iterate(center.add(-24, 0, -24), center.add(24, 0, 24))) {
            w.removeBlock(pos, false);
            w.setBlockState(pos.down(2), Blocks.STONE.getDefaultState());
            w.setBlockState(pos.down(), BlockInit.ASH_BLOCK.getDefaultState());
        }
        var climate = new DryClimate();
        DryClimate.Wind wind = (world, p, weather) ->
                weather.openWind(p.getY()) * AshWind.surfaceExposure(world, p, weather);
        long time = 1000;
        int mid = ClimateMap.SIDE * ClimateMap.SIDE / 2;
        var plain = ClimateMap.sample(w, center, false, climate, time, 6000, wind);
        w.setBlockState(center, BlockInit.BRUSH_BARRIER.getDefaultState());
        var brush = ClimateMap.sample(w, center, false, climate, time, 6000, wind);
        c.assertTrue(brush.value(mid) < plain.value(mid) && brush.value(mid + 1) < brush.value(mid - 1)
                && brush.value(mid + 4) > brush.value(mid + 1), "No lee in wind field");
        w.setBlockState(center, BlockInit.EMBERBUD.getDefaultState().with(Properties.AGE_3, 3));
        var bud = ClimateMap.sample(w, center, false, climate, time, 6000, wind);
        c.assertTrue(bud.value(mid - 1) < brush.value(mid - 1), "Missing plant shelter");
        for (var q : BlockPos.iterate(center.add(-1, 0, -1), center.add(1, 0, 1))) {
            w.setBlockState(q.down(), Blocks.SAND.getDefaultState());
            w.setBlockState(q, BlockInit.PLUMEGRASS.getDefaultState().with(Properties.AGE_3, 3));
        }
        for (int n = 1; n <= 90; n++) climate.step(w, Set.of(cp), n * 100L, n * 100L, wind);
        var moisture = ClimateMap.sample(w, center, true, climate, time, 9000, wind);
        LoggerFactory.getLogger(ClimateMapTrial.class).info("LIFE_HUMIDITY center={} edge={} cell={} value={} state={}",
                moisture.value(mid), moisture.value(0), moisture.y(mid), climate.report(9000, center), w.getBlockState(center));
        // The entire pioneer range now spans about ten percentage points.
        // Resolve a local contrast without a ten-point cliff inside five blocks.
        float contrast = moisture.value(mid) - moisture.value(0);
        c.assertTrue(contrast >= .015f && contrast <= .08f, "Moisture gradient " + contrast);
        var actualWind = ClimateMap.sample(w, center, false, climate, time, 9000, wind);
        var weather = AshWind.forecast(time);
        int bytes = 0;
        for (var map : new ClimateMap[]{moisture, actualWind}) {
            var buf = new RegistryByteBuf(Unpooled.buffer(), w.getRegistryManager());
            try {
                ClimateMap.CODEC.encode(buf, map);
                bytes = buf.readableBytes();
                c.assertTrue(bytes <= 260, "Oversized climate packet");
                var copy = ClimateMap.CODEC.decode(buf);
                c.assertTrue(copy.center().equals(center) && copy.humidity() == map.humidity()
                        && Math.abs(weather.angle() - copy.angle()) < 1e-6 && !buf.isReadable(), "Map header");
                for (int i = 0; i < ClimateMap.SIDE * ClimateMap.SIDE; i++) {
                    var pos = center.add(i % ClimateMap.SIDE - ClimateMap.RADIUS, 0,
                            i / ClimateMap.SIDE - ClimateMap.RADIUS);
                    float expected = copy.humidity() ? climate.report(9000, pos).humidity() : wind.at(w, pos, weather);
                    c.assertTrue(copy.valid(i) && copy.y(i) == pos.getY()
                            && Math.abs(expected - copy.value(i)) < .002f, "Divergent cell " + i);
                }
            } finally {
                buf.release();
            }
        }
        float previous = 0;
        for (float speed : new float[]{.12f, .45f, .9f}) {
            c.assertTrue(WindCues.chance(speed) > WindCues.chance(previous)
                    && WindCues.drift(speed) > WindCues.drift(previous)
                    && WindCues.volume(speed) > WindCues.volume(previous)
                    && WindCues.pitch(speed) > WindCues.pitch(previous), "Flat wind cues");
            previous = speed;
        }
        LoggerFactory.getLogger(ClimateMapTrial.class).info("LIFE_MAP bytes={} open={} upwind={} brush={} lee={} recovery={} bud={} RHcenter={} RHcorner={} angle={}",
                bytes, plain.value(mid), brush.value(mid - 1), brush.value(mid), brush.value(mid + 1),
                brush.value(mid + 4), bud.value(mid - 1), moisture.value(mid), moisture.value(0), weather.angle());
    }
}
