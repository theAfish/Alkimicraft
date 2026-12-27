package net.thenotfish.alkimicraft.weather;

import java.util.Set;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.util.math.Vec3d;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.thenotfish.alkimicraft.blocks.PlantVitality;
import net.thenotfish.alkimicraft.blocks.PlantVitality.Response;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.thenotfish.alkimicraft.init.BlockInit;
import org.slf4j.LoggerFactory;

/** Same altitude, sheltered wind and initial empty sky for every plot.
 * Advance the actual survey at five-second intervals. Canopy fixtures stand
 * for mature surface columns; this does not fast-forward world time. */
final class RegimeTrial {
    private static final BlockPos CENTER = new BlockPos(1224, 64, 1224);
    private static final Set<ChunkPos> CHUNKS = Set.of(new ChunkPos(CENTER));
    private static final DryClimate.Wind WIND = (w, p, f) -> .2f;
    private static final org.slf4j.Logger LOG = LoggerFactory.getLogger("RegimeTrial");

    static BlockState canopy(int x, int z) {
        return switch (Math.floorMod(x + 2 * z, 3)) {
            case 0 -> BlockInit.DESERT_POPLAR_LEAVES.getDefaultState().with(Properties.PERSISTENT, true);
            case 1 -> BlockInit.ARTEMISIA_ARENARIA.getDefaultState().with(Properties.AGE_7, 7);
            default -> BlockInit.PLUMEGRASS.getDefaultState().with(Properties.AGE_3, 3);
        };
    }

    static void verify(TestContext c) {
        var w = c.getWorld();
        var cp = new ChunkPos(CENTER);
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) w.getChunk(cp.x + x, cp.z + z);
        for (var p : BlockPos.iterate(CENTER.add(-32,-2,-32), CENTER.add(32,-2,32))) {
            w.setBlockState(p, Blocks.STONE.getDefaultState(), Block.NOTIFY_LISTENERS);
            w.setBlockState(p.up(), BlockInit.ASH_BLOCK.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        float mono = 0;
        for (var name : new String[]{"bare", "eight", "sixteen", "mono", "wide", "herbs", "wood"}) {
            float peak = measure(c, w, name);
            if (name.equals("mono")) mono = peak;
            if (name.equals("wide")) c.assertTrue(Math.abs(peak - mono) < .012f, "Grass area bypassed supply");
        }
        c.complete();
    }

    private static float measure(TestContext c, ServerWorld w, String name) {
        int radius = name.equals("wide") ? 15 : 7;
        for (int x = -15; x <= 15; x++) for (int z = -15; z <= 15; z++) {
            var p = CENTER.add(x, 0, z);
            w.removeBlock(p, false);
            boolean inside = switch (name) {
                case "bare" -> false;
                case "eight" -> Math.max(Math.abs(x),Math.abs(z)) == 1;
                case "sixteen" -> x >= -2 && x <= 1 && z >= -2 && z <= 1;
                default -> Math.max(Math.abs(x), Math.abs(z)) <= radius;
            };
            boolean wood = name.equals("wood");
            boolean herb = name.equals("herbs") && (x + z) % 2 == 0;
            var soil = !inside ? BlockInit.ASH_BLOCK : wood || herb ? BlockInit.LOAMY_SAND : Blocks.SAND;
            w.setBlockState(p.down(), soil.getDefaultState(), Block.NOTIFY_LISTENERS);
            if (!inside) continue;
            var crop = wood ? canopy(x,z) : herb ? BlockInit.ARTEMISIA_ARENARIA.getDefaultState().with(Properties.AGE_7, 7)
                    : BlockInit.PLUMEGRASS.getDefaultState().with(Properties.AGE_3, 3);
            w.setBlockState(p, crop, Block.NOTIFY_LISTENERS);
        }
        var climate = new DryClimate();
        float low = 1, peak = 0, gradient = 0;
        int rain = 0, first = -1, storms = 0, wet = 0;
        float sky = 0, maxSkyStep = 0;
        var ash = Vec3d.unpackRgb(1513500);
        long start = System.nanoTime();
        for (int n = 1; n <= 1440; n++) {
            int t = n * 100;
            climate.step(w, CHUNKS, t, t, WIND);
            var air = climate.report(t, CENTER);
            float view = climate.conditions(t, CENTER).clarity();
            for (int frame = 0; frame < 100; frame++) sky = SkyOptics.follow(sky, view);
            if (n > 1200) low = Math.min(low, air.humidity());
            peak = Math.max(peak, air.humidity());
            if (air.rain() > .01f) {
                if (first == -1) first = n * 5;
                if (wet == 0) storms++;
                wet++;
                rain += 5;
            } else wet = 0;
            if (n % 12 == 0) {
                float prev = air.humidity(), prevSky = view;
                for (int i = 1; i <= 16; i++) {
                    float value = climate.report(t, CENTER.east(i)).humidity();
                    gradient = Math.max(gradient, Math.abs(prev - value));
                    prev = value;
                    float across = climate.conditions(t, CENTER.east(i)).clarity();
                    maxSkyStep = Math.max(maxSkyStep, Math.abs(across - prevSky));
                    prevSky = across;
                }
            }
            if (n == 60 || n == 180 || n == 1380) {
                var map = ClimateMap.sample(w, CENTER, true, climate, t, t, WIND);
                float value = map.value(ClimateMap.SIDE * ClimateMap.SIDE / 2);
                var report = climate.conditions(t, CENTER);
                var buf = new RegistryByteBuf(Unpooled.buffer(), w.getRegistryManager());
                try {
                    DryClimate.Report.CODEC.encode(buf, report);
                    c.assertTrue(buf.readableBytes() == 28 && report.equals(DryClimate.Report.CODEC.decode(buf))
                            && !buf.isReadable(), "Climate wire roundtrip");
                } finally { buf.release(); }
                float clarity = report.clarity();
                var tint = SkyOptics.tint(ash, false, 1, sky, 0, 0);
                if (n <= 180) c.assertTrue(tint.z - ash.z < .02, "Premature blue sky " + tint);
                if (n == 1380) LOG.info("OPTICS_{} clearWeight={} blue={} sharpestEdge={}", name,sky,tint.z,maxSkyStep);
                c.assertTrue(Math.abs(value - air.humidity()) < .0021f, "Humidity map " + name);
                LOG.info("REGIME_{} t={} temp={} RH={} map={} sky={} vapor={} cloud={}", name,n*5,
                        air.temperature(),air.humidity(),value,clarity,climate.sample(CENTER).vapor(),climate.sample(CENTER).cloud());
            }
        }
        c.assertTrue(gradient < .04f && maxSkyStep < .04f, "Climate cliff " + name);
        if (name.equals("wood")) {
            c.assertTrue(first > 2400 && storms >= 1 && rain < 360 && peak >= .19f && peak < .30f,
                    "Mixed canopy should rain infrequently " + first + " " + rain);
            c.assertTrue(sky > .05 && sky < .65, "Regional clearing failed");
            var saved = climate.writeNbt(new NbtCompound(),w.getRegistryManager());
            var copy = DryClimate.read(saved,w.getRegistryManager());
            c.assertTrue(copy.conditions(144000,CENTER).equals(climate.conditions(144000,CENTER)), "Sky/storage reload");
        } else {
            c.assertTrue(rain == 0 && sky < .01f && peak < .17f, "Pioneer rain or blue sky " + name);
            if (name.equals("bare")) c.assertTrue(peak < .01f, "Background moisture");
            if (name.equals("eight")) c.assertTrue(peak > .068f, "No access to mist");
            if (name.equals("sixteen")) c.assertTrue(peak >= .085f && peak <= .13f, "Early moisture");
        }
        LOG.info("REGIME_{} minLast={} peak={} slope={} first={} showers={} wetSec={} ms/step={}",name,
                low,peak,gradient,first,storms,rain,(System.nanoTime()-start)/1440e6);
        return peak;
    }

    // Feed identical mature surfaces through the same atmospheric equations
    // with registered climatic backgrounds. No test changes any biome.
    static void backgrounds(TestContext c) {
        var registry = c.getWorld().getRegistryManager().get(RegistryKeys.BIOME);
        var desert = ClimateHabitat.Background.from(registry.getEntry(BiomeKeys.DESERT).orElseThrow());
        var forest = ClimateHabitat.Background.from(registry.getEntry(BiomeKeys.FOREST).orElseThrow());
        var swamp = ClimateHabitat.Background.from(registry.getEntry(BiomeKeys.SWAMP).orElseThrow());
        c.assertTrue(desert == ClimateHabitat.Background.ASH, "Unexpected desert boundary");
        var bed = new ClimateSurvey.Surface();
        bed.plants = bed.sand = bed.loam = 1;
        float grass = mean(bed, desert);
        bed.crown = .33f;
        float woods = mean(bed, desert), forestAir = mean(bed, forest);
        bed.crown = 0;
        bed.marsh = 1;
        float reeds = mean(bed, desert);
        bed.water = .18f;
        float pool = mean(bed, desert), marsh = mean(bed, swamp);
        LOG.info("HABITAT mean RH grass={} mixed={} forest={} reedsDry={} reedsWater={} swamp={}",
                grass, woods, forestAir, reeds, pool, marsh);
        c.assertTrue(grass < woods && woods < forestAir && pool > .3f && marsh > pool
                && reeds < .14f && marsh > .5f, "Lost habitat differentiation");
        c.complete();
    }

    private static float mean(ClimateSurvey.Surface s, ClimateHabitat.Background bg) {
        var h = ClimateHabitat.sample(s, 120, bg);
        var air = SurfaceClimate.ASH;
        float mean = 0;
        for (int n = 1; n <= 1440; n++) {
            int t = n * 100;
            air = air.evolve(s.sand,s.plants,s.water,0,.2f,SurfaceClimate.baseline(t,64),
                    (float)Math.sin(t/1800.), AshWind.forecast(t).storm(), h,h.retention(),false,0);
            if (n > 1200) mean += air.humidity(t,64) / 240;
        }
        return mean;
    }

    static void migration(TestContext c) {
        var registry = c.getWorld().getRegistryManager();
        var tag = new NbtCompound();
        var cells = new NbtList();
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            var node = new NbtCompound();
            node.putLong("node", ChunkPos.toLong(x,z));
            node.putFloat("ground", 1);
            node.putFloat("cover", 1);
            node.putFloat("heat", -19);
            node.putFloat("vapor", 1);
            node.putFloat("cloud", .17f);
            cells.add(node);
        }
        tag.put("cells", cells);
        var center = new BlockPos(0,64,0);
        var converted = DryClimate.read(tag,registry);
        var view = converted.conditions(18000,center);
        var copy = DryClimate.read(converted.writeNbt(new NbtCompound(),registry),registry);
        c.assertTrue(view.equals(copy.conditions(18000,center)) && view.ground() > .99f && view.cover() > .99f
                && view.clarity() == 0 && view.humidity() < .18f && converted.sample(center).cloud() == 0,
                "Legacy saturation survived migration or lost the bed");
        LOG.info("HABITAT_LEGACY {}",view);
        c.complete();
    }

    static void roots(TestContext c) {
        var w = c.getWorld();
        var p = new BlockPos(1096,96,1096);
        for (var q : BlockPos.iterate(p.add(-3,-3,-3),p.add(3,2,3)))
            w.setBlockState(q,(q.getY() < p.getY() ? Blocks.STONE : Blocks.AIR).getDefaultState());
        w.setBlockState(p.down(),Blocks.SAND.getDefaultState());
        var dry = new DryClimate.Report(33,.005f,0,0,0);
        var damp = new DryClimate.Report(30,.19f,0,.55f,.6f);
        var humid = new DryClimate.Report(30,.97f,0,.55f,.6f);
        var flower = BlockInit.FROSTBELL.getDefaultState().with(Properties.AGE_3,3);
        var desert = BlockInit.OCHRE_ROSETTE.getDefaultState().with(Properties.AGE_3,3);
        var rng = Random.create(258);
        c.assertTrue(PlantVitality.response(w,p,desert,dry,0,.15f) == Response.GROW
                && PlantVitality.response(w,p,flower,dry,0,.15f) == Response.HARM
                && PlantVitality.response(w,p,desert,humid,0,.15f) == Response.GROW,
                "Air RH treated as waterlogging");
        w.setBlockState(p,desert);
        for (var dir : Direction.Type.HORIZONTAL) w.setBlockState(p.down().offset(dir),Blocks.WATER.getDefaultState());
        c.assertTrue(PlantVitality.response(w,p,desert,damp,0,.15f) == Response.HARM
                && PlantVitality.response(w,p,flower,damp,0,.15f) == Response.GROW, "No flood specialization");
        for (int i = 0; i < 4; i++) PlantVitality.observe(w,p,w.getBlockState(p),damp,0,.15f,rng);
        c.assertTrue(PlantVitality.stress(w.getBlockState(p)) == 4, "No wet stress");
        for (var dir : Direction.Type.HORIZONTAL) w.setBlockState(p.down().offset(dir),Blocks.STONE.getDefaultState());
        for (int i = 0; i < 2; i++) PlantVitality.observe(w,p,w.getBlockState(p),damp,0,.15f,rng);
        c.assertTrue(w.getBlockState(p) == desert, "Drainage failed");
        for (var dir : Direction.Type.HORIZONTAL) w.setBlockState(p.down().offset(dir),Blocks.WATER.getDefaultState());
        int count = untilDeath(w,p,damp,rng);
        c.assertTrue(count > 5 && w.isAir(p), "Drowned rosette survived");
        w.setBlockState(p,flower);
        for (int i = 0; i < 120; i++) PlantVitality.observe(w,p,w.getBlockState(p),damp,0,.15f,rng);
        c.assertTrue(w.getBlockState(p) == flower, "Moderate wetland stress");
        // Stronger and sustained waterlogging from all five faces.
        w.setBlockState(p.down(2),Blocks.WATER.getDefaultState());
        var basin = new DryClimate.Report(28,.35f,0,.8f,.8f,.7f,0);
        int deep = untilDeath(w,p,basin,rng);
        c.assertTrue(deep > 5 && w.isAir(p), "No upper limit for wet flora");
        for (var dir : Direction.Type.HORIZONTAL) w.setBlockState(p.down().offset(dir),Blocks.STONE.getDefaultState());
        w.setBlockState(p.down(2),Blocks.STONE.getDefaultState());
        w.setBlockState(p,flower);
        int drought = untilDeath(w,p,dry,rng);
        c.assertTrue(drought > 5 && w.isAir(p), "No drought response");
        LOG.info("WET_ROOTS drain=4->0 rosetteFlood={} bellWetHealthy=120 bellFlood={} bellDrought={} samples",
                count,deep,drought);
        c.complete();
    }

    private static int untilDeath(ServerWorld w, BlockPos p, DryClimate.Report air, Random rng) {
        int n = 0;
        while (n < 160 && !w.isAir(p)) {
            PlantVitality.observe(w,p,w.getBlockState(p),air,0,.15f,rng);
            n++;
        }
        return n;
    }
}
