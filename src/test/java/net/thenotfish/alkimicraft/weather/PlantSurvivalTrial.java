package net.thenotfish.alkimicraft.weather;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.ChunkSerializer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.storage.StorageKey;
import net.minecraft.world.storage.VersionedChunkStorage;
import net.thenotfish.alkimicraft.blocks.BrushBarrier;
import net.thenotfish.alkimicraft.blocks.PlantVitality;
import net.thenotfish.alkimicraft.blocks.PlumeDew;
import net.thenotfish.alkimicraft.blocks.WindPioneer;
import net.thenotfish.alkimicraft.init.BlockInit;
import org.slf4j.LoggerFactory;

import static net.thenotfish.alkimicraft.blocks.PlantVitality.Response.*;

final class PlantSurvivalTrial {
    private static final org.slf4j.Logger LOG = LoggerFactory.getLogger("PlantSurvivalTrial");
    private static final BlockPos SITE = new BlockPos(-376, 96, -376);
    private static final DryClimate.Report DRY = new DryClimate.Report(34, .045f, 0, .02f, .02f);
    private static final DryClimate.Report BED = new DryClimate.Report(27, .52f, 0, .42f, .61f);

    static void compatibility(TestContext c) {
        var blocks = Registries.BLOCK.getReadOnlyWrapper();
        int count = 0;
        for (var block : PlantVitality.blocks()) {
            var healthy = block.getDefaultState();
            c.assertTrue(PlantVitality.stress(healthy) == 0, "Nonzero initial stress " + healthy);
            var key = healthy.contains(PlantVitality.STRESS) ? PlantVitality.STRESS
                    : healthy.contains(PlumeDew.DROUGHT) ? PlumeDew.DROUGHT : WindPioneer.STRESS;
            for (var state : block.getStateManager().getStates()) {
                if (state.get(key) != 0) continue;
                count++;
                var old = NbtHelper.fromBlockState(state);
                if (key == PlantVitality.STRESS) old.getCompound("Properties").remove(key.getName());
                c.assertTrue(NbtHelper.toBlockState(blocks, old) == state, "Legacy block lost properties " + state);
                var wilted = state.with(key, 3);
                c.assertTrue(NbtHelper.toBlockState(blocks, NbtHelper.fromBlockState(wilted)) == wilted,
                        "Reload reset health " + state);
                c.assertTrue(PlantVitality.tint(wilted) != PlantVitality.tint(state)
                        && PlantVitality.tint(state.with(key, 6)) != PlantVitality.tint(wilted), "Missing tint");
            }
        }
        LOG.info("LIFE_NBT species={} legacyStates={} stressRoundTrips={}", PlantVitality.blocks().length, count, count);
    }

    // Use an isolated Anvil region in the GameTest run directory. Closing the
    // writer before opening the reader rules out an in-memory or pending write.
    static Chunk reload(ServerWorld world, Chunk chunk) throws IOException {
        var key = new StorageKey("plant-harvest-test", world.getRegistryKey(), "chunk");
        var folder = Path.of("plant-harvest-test", "region");
        var fixer = world.getServer().getDataFixer();
        var pos = chunk.getPos();
        try (var writer = new VersionedChunkStorage(key, folder, fixer, true)) {
            writer.setNbt(pos, ChunkSerializer.serialize(world, chunk)).join();
            writer.completeAll();
        }
        try (var reader = new VersionedChunkStorage(key, folder, fixer, true)) {
            var saved = reader.getNbt(pos).join().orElseThrow();
            return ChunkSerializer.deserialize(world, world.getPointOfInterestStorage(), key, pos, saved);
        }
    }

    static void compare(TestContext c) {
        var w = c.getWorld();
        var p = SITE;
        var cp = new ChunkPos(p);
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++) w.getChunk(cp.x + x, cp.z + z);
        for (var q : BlockPos.iterate(p.add(-2, -2, -2), p.add(2, 3, 2))) w.removeBlock(q, false);
        w.setBlockState(p.down(2), Blocks.STONE.getDefaultState());
        w.setBlockState(p.down(), Blocks.SAND.getDefaultState());
        var rng = Random.create(1066);
        for (var block : PlantVitality.blocks()) {
            boolean pioneer = block == BlockInit.CINDERMOSS || block == BlockInit.EMBERBUD
                    || block == BlockInit.ROCK_LICHEN || block == BlockInit.OCHRE_ROSETTE;
            for (var state : block.getStateManager().getStates()) {
                if (PlantVitality.stress(state) != 0) continue;
                c.assertTrue(PlantVitality.response(w, p, state, BED, 0, .2f) == GROW, "No healthy range " + state);
                c.assertTrue(PlantVitality.response(w, p, state, DRY, 0, .2f) == (pioneer ? GROW :
                        block instanceof net.thenotfish.alkimicraft.blocks.AshRelic ? REST : HARM),
                        "Wrong dry survival niche " + state);
            }
        }
        var bush = BlockInit.SEA_BUCKTHORN.getDefaultState().with(Properties.AGE_5, 5);
        var marginal = new DryClimate.Report(29, .15f, 0, 0, 0);
        c.assertTrue(PlantVitality.response(w, p, bush, marginal, 0, .2f) == REST &&
                PlantVitality.response(w, p, bush.with(Properties.AGE_5, 0), marginal, 0, .2f) == HARM,
                "Shrub and seedling have identical tolerance");
        c.assertTrue(PlantVitality.response(w, p, bush, new DryClimate.Report(50, .6f, 0, .5f, 1), 0, .2f) == HARM,
                "Water masked chronic heat");
        w.setBlockState(p, bush);
        for (int n = 0; n < 300; n++) PlantVitality.observe(w, p, w.getBlockState(p), BED, 0, .2f, rng);
        c.assertTrue(w.getBlockState(p) == bush, "Healthy mature shrub died");
        for (int n = 0; n < 5; n++) PlantVitality.observe(w, p, w.getBlockState(p), DRY, 0, .2f, rng);
        c.assertTrue(PlantVitality.stress(w.getBlockState(p)) == 5, "Shrub not visibly wilted");
        w.setBlockState(p.east(), Blocks.WATER.getDefaultState());
        for (int n = 0; n < 3; n++) PlantVitality.observe(w, p, w.getBlockState(p), DRY, 0, .2f, rng);
        c.assertTrue(w.getBlockState(p) == bush, "Irrigation failed to revive mature shrub");
        w.setBlockState(p.east(), Blocks.AIR.getDefaultState());
        int readings = 0;
        while (readings < 120 && w.getBlockState(p).isOf(BlockInit.SEA_BUCKTHORN)) {
            PlantVitality.observe(w, p, w.getBlockState(p), DRY, 0, .2f, rng);
            readings++;
        }
        c.assertTrue(readings > 5 && w.isAir(p), "Mature shrub immune to chronic drought");
        c.assertTrue(w.getEntitiesByClass(net.minecraft.entity.ItemEntity.class, new net.minecraft.util.math.Box(p),
                e -> true).isEmpty(), "Death dropped mature fruit");
        LOG.info("LIFE_SHRUB healthySamples=300 wilt=5 irrigation=3 deathSamples={} seed=1066", readings);

        w.setBlockState(p.down(), BlockInit.ASH_BLOCK.getDefaultState());
        var bud = BlockInit.EMBERBUD.getDefaultState().with(Properties.AGE_3, 3).with(BrushBarrier.GRID, true);
        w.setBlockState(p, bud);
        for (int n = 0; n < 160 && w.getBlockState(p).isOf(BlockInit.EMBERBUD); n++)
            PlantVitality.observe(w, p, w.getBlockState(p), DRY, 0, .50f, rng);
        c.assertTrue(w.getBlockState(p) == BlockInit.BRUSH_BARRIER.getDefaultState(), "Adult wind damage or grid lost");
        w.setBlockState(p, BlockInit.POPLAR_ROOT.getDefaultState().with(Properties.AGE_15, 15));
        w.setBlockState(p.up(), BlockInit.DESERT_POPLAR_LOG.getDefaultState());
        for (int n = 0; n < 120 && w.getBlockState(p).isOf(BlockInit.POPLAR_ROOT); n++)
            PlantVitality.observe(w, p, w.getBlockState(p), DRY, 0, 0, rng);
        c.assertTrue(w.getBlockState(p).isOf(BlockInit.LOAMY_SAND)
                && w.getBlockState(p.up()).isOf(BlockInit.DESERT_POPLAR_LOG), "Dead roots removed wood");
        w.removeBlock(p.up(), false);
    }

    static void sampling(TestContext c) {
        var w = c.getWorld();
        var cp = new ChunkPos(SITE);
        var chunk = w.getChunk(cp.x, cp.z);
        var bush = BlockInit.SEA_BUCKTHORN.getDefaultState().with(Properties.AGE_5, 5);
        var start = new BlockPos(cp.getStartX(), SITE.getY(), cp.getStartZ());
        for (var q : BlockPos.iterate(start, start.add(15, 0, 15))) {
            w.setBlockState(q.down(2), Blocks.STONE.getDefaultState());
            w.setBlockState(q.down(), Blocks.SAND.getDefaultState());
            w.setBlockState(q, bush);
        }
        var all = new HashSet<BlockPos>();
        var list = new ArrayList<BlockPos>();
        for (int i = 0; i < 8; i++) {
            list.clear();
            ClimateSurvey.healthTargets(chunk, i * 100L, list);
            c.assertTrue(list.size() == 32, "Unbalanced chunk sampling " + list.size());
            all.addAll(list);
        }
        c.assertTrue(all.size() == 256, "Overlapping health samples");
        long begin = System.nanoTime();
        for (int i = 0; i < 400; i++) {
            list.clear();
            ClimateSurvey.healthTargets(chunk, i * 100L, list);
        }
        LOG.info("LIFE_COST mature=256 perSample=32 completePass=40s meanLookupUs={}",
                (System.nanoTime() - begin) / 400000.0);
        // Diagnostic only. Include the climate survey, wind and plant updates
        // for one player's active area. Never assert on machine-dependent timings.
        var dense = new DryClimate();
        var centers = Set.of(cp);
        begin = System.nanoTime();
        for (int i = 1; i <= 32; i++) {
            dense.step(w, centers, i * 100L, i * 100L, (world, pos, forecast) ->
                    forecast.openWind(pos.getY()) * AshWind.surfaceExposure(world, pos, forecast));
        }
        LOG.info("LIFE_STEP shrubs=256 samples=32 meanStepMs={}", (System.nanoTime() - begin) / 32000000.0);
        for (var q : BlockPos.iterate(start, start.add(15, 0, 15))) {
            w.removeBlock(q, false);
            w.setBlockState(q.down(), BlockInit.ASH_BLOCK.getDefaultState());
        }
        // The crop under a roof is absent from the surface heightmap. It must
        // still be assessed, even without a single growth or random tick.
        w.setBlockState(SITE.down(), BlockInit.BARREN_LOAM.getDefaultState());
        w.setBlockState(SITE, BlockInit.FERTILE_BEANS.getDefaultState().with(Properties.AGE_7, 7));
        w.setBlockState(SITE.up(2), Blocks.STONE.getDefaultState());
        var climate = new DryClimate();
        for (int i = 1; i <= 960 && !w.isAir(SITE); i++)
            climate.step(w, Set.of(cp), i * 100, i * 100);
        c.assertTrue(w.isAir(SITE), "Sheltered mature crop immune to drought");
        w.removeBlock(SITE.up(2), false);

        // Real surface and vapor feedback. One mature shrub cannot irrigate
        // itself indefinitely on a lone square of sand in an ash desert.
        for (var q : BlockPos.iterate(SITE.add(-24, -1, -24), SITE.add(24, -1, 24)))
            w.setBlockState(q, BlockInit.ASH_BLOCK.getDefaultState());
        w.setBlockState(SITE.down(), Blocks.SAND.getDefaultState());
        w.setBlockState(SITE, bush);
        climate = new DryClimate();
        float peak = 0;
        int i = 0;
        for (; i < 960 && w.getBlockState(SITE).isOf(BlockInit.SEA_BUCKTHORN); i++) {
            int tick = (i + 1) * 100;
            climate.step(w, Set.of(cp), tick, tick, (world, pos, forecast) -> .2f);
            peak = Math.max(peak, climate.report(tick, SITE).humidity());
        }
        LOG.info("LIFE_ISOLATED peakRH={} seconds={} result={}", peak, i * 5, w.getBlockState(SITE));
        c.assertTrue(w.isAir(SITE), "Isolated bush survived on its own transpiration");
    }
}
