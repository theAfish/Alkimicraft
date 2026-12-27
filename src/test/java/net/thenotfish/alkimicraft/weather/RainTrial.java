package net.thenotfish.alkimicraft.weather;

import java.util.Set;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.thenotfish.alkimicraft.blocks.AbstractWoodenBarrel;
import net.thenotfish.alkimicraft.blocks.entities.WoodenBarrelEntity;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.blocks.PlumeDew;
import net.thenotfish.alkimicraft.blocks.PlantVitality;
import net.thenotfish.alkimicraft.blocks.BrushBarrier;
import net.thenotfish.alkimicraft.blocks.WindPioneer;
import net.thenotfish.alkimicraft.blocks.DesertPoplarSaplingBlock;
import org.slf4j.LoggerFactory;

/** Headless integration check using The Dry wind in the flat test world. Keep the same 120 mature plants,
 * fixed day phase, wind and front while advancing only climate observations. */
final class RainTrial {
    private static final BlockPos SITE = new BlockPos(264, 192, -24);
    private static final org.slf4j.Logger LOG = LoggerFactory.getLogger("RainTrial");

    // A flat GameTest server has no custom dimensions. Use the same surface
    // calculation as The Dry, bypassing only the dimension check for wind.
    private static final DryClimate.Wind WIND = (w, p, wind) ->
            wind.openWind(p.getY()) * AshWind.surfaceExposure(w, p, wind);

    static void verify(ServerWorld world) {
        var chunk = new ChunkPos(SITE);
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) world.getChunk(chunk.x + x, chunk.z + z);
        for (var p : BlockPos.iterate(SITE.add(-14, 0, -14), SITE.add(14, 0, 14))) {
            boolean inPlot = Math.max(Math.abs(p.getX() - SITE.getX()), Math.abs(p.getZ() - SITE.getZ())) <= 5;
            world.setBlockState(p.down(2), Blocks.STONE.getDefaultState());
            world.setBlockState(p.down(), (inPlot ? BlockInit.LOAMY_SAND : BlockInit.ASH_BLOCK).getDefaultState());
            if (inPlot && !p.equals(SITE)) world.setBlockState(p, RegimeTrial.canopy(p.getX(), p.getZ()));
        }
        world.removeBlock(SITE, false);
        world.setBlockState(SITE, BlockInit.WOODEN_BARREL.getDefaultState());
        var climate = new DryClimate();
        var centers = Set.of(chunk);
        int stage = 0, dry = 0;
        for (int samples = 1; samples <= 1440; samples++) {
            if (AbstractWoodenBarrel.getLevel(world.getBlockState(SITE)) == 3) {
                // A partial drizzle step can leave residual progress at level 3.
                // The block state determines whether a barrel can catch more.
                int full = water(world);
                DryClimate.collect(world, SITE, 1);
                if (water(world) != full) throw new AssertionError("Full barrel caught more rain");
                world.removeBlock(SITE, false);
                world.setBlockState(SITE, BlockInit.WOODEN_BARREL.getDefaultState());
            }
            int before = water(world);
            // Use a lifting front with cool ground. Clear noon no longer
            // saturates the column, even above a mature canopy.
            climate.step(world, centers, 3300L, 18000L, WIND);
            var air = climate.sample(SITE);
            var field = climate.rainField(SITE);
            int collected = water(world) - before;
            if ((collected > 0) != (air.rain() > .01f))
                throw new AssertionError("Barrel mismatch: sample=" + samples + " before=" + before
                        + " change=" + collected + " rate=" + air.rain());
            dry = field.rates().length == 0 ? dry + 1 : 0;
            if (stage == 1 ? dry >= 8 : air.rain() > .4f && field.at(SITE.getX(), SITE.getZ() - 3) > .25f) {
                LOG.info("RAIN_STAGE {} seconds={} rain={} drySamples={} barrelChange={} cover={}",
                        stage, samples * 5, air.rain(), dry, collected, air.cover());
                if (++stage == 3) return;
            }
        }
        throw new AssertionError("No transition " + stage);
    }

    private static int water(ServerWorld w) {
        return AbstractWoodenBarrel.getLevel(w.getBlockState(SITE)) * 100
                + ((WoodenBarrelEntity)w.getBlockEntity(SITE)).progressPercent();
    }

    // Advance only the relevant growth callbacks, then run seven normal day
    // profiles with the same bed and with a surrounding ring of mature moss.
    static void pioneerBed(ServerWorld w) {
        var p = new BlockPos(-168, 64, 168);
        var centers = Set.of(new ChunkPos(p));
        for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++)
            w.getChunk((p.getX() >> 4) + i, (p.getZ() >> 4) + j);
        for (var pos : BlockPos.iterate(p.add(-12, 0, -12), p.add(12, 0, 12))) {
            w.removeBlock(pos, false);
            w.setBlockState(pos.down(2), Blocks.STONE.getDefaultState());
            w.setBlockState(pos.down(), BlockInit.ASH_BLOCK.getDefaultState());
        }
        var bud = p.west(2);
        var wind = new AshWind.Weather(0, .55f, 0);
        w.setBlockState(bud, BlockInit.EMBERBUD.getDefaultState().with(BrushBarrier.GRID, true));
        var rng = net.minecraft.util.math.random.Random.create(1066);
        for (int i = 0; i < 3; i++) ((WindPioneer)BlockInit.EMBERBUD)
                .tickInWind(w.getBlockState(bud), w, bud, rng, WIND.at(w, bud, wind));
        if (w.getBlockState(bud).get(Properties.AGE_3) != 3) throw new AssertionError("Grid did not protect bud");
        var patch = new java.util.ArrayList<BlockPos>();
        for (var pos : BlockPos.iterate(p.add(-1, 0, -1), p.add(1, 0, 1))) {
            w.setBlockState(pos, BlockInit.CINDERMOSS.getDefaultState());
            if (!pos.equals(p)) patch.add(pos.toImmutable());
        }
        var climate = new DryClimate();
        for (int i = 1; i <= 16; i++) {
            for (var pos : BlockPos.iterate(p.add(-1, 0, -1), p.add(1, 0, 1)))
                ((WindPioneer)BlockInit.CINDERMOSS).tickInWind(w.getBlockState(pos), w, pos.toImmutable(),
                        rng, WIND.at(w, pos, wind));
            climate.step(w, centers, i * 100, i * 100, WIND);
        }
        var roots = climate.report(1600, p);
        LOG.info("RAIN_SOIL after moss {}", roots);
        for (var pos : BlockPos.iterate(p.add(-1, 0, -1), p.add(1, 0, 1))) {
            if (!w.getBlockState(pos.down()).isOf(Blocks.SAND)) throw new AssertionError("No sand");
            w.setBlockState(pos, (pos.equals(p) ? BlockInit.ARTEMISIA_ARENARIA : BlockInit.PLUMEGRASS).getDefaultState());
        }
        for (int i = 0; i < 200 && w.getBlockState(p.down()).isOf(Blocks.SAND); i++)
            w.getBlockState(p).randomTick(w, p, rng);
        if (!w.getBlockState(p.down()).isOf(BlockInit.LOAMY_SAND)) throw new AssertionError("No artemisia loam");
        w.setBlockState(p, BlockInit.DESERT_POPLAR_SAPLING.getDefaultState());
        int worstStress = 0;
        for (int i = 1; i <= 1680; i++) {
            if (i == 1441) {
                // Stress the humidity model with more moss than the eight
                // plumes alone can provide. Do not add water or extra plumes.
                for (var q : BlockPos.iterate(p.add(-5, 0, -5), p.add(5, 0, 5))) {
                    if (q.equals(bud) || q.equals(p) || patch.contains(q)) continue;
                    w.setBlockState(q.down(), Blocks.SAND.getDefaultState());
                    w.setBlockState(q, BlockInit.CINDERMOSS.getDefaultState().with(Properties.AGE_3, 3));
                }
            }
            climate.step(w, centers, i * 100, i * 100, WIND);
            for (var q : patch) {
                var state = w.getBlockState(q);
                if (!state.isOf(BlockInit.PLUMEGRASS) || state.get(PlumeDew.DROUGHT) >= 5)
                    throw new AssertionError("Could not establish a bed after moss " + i + " " + state + " " + climate.report(i * 100, q));
                worstStress = Math.max(worstStress, state.get(PlumeDew.DROUGHT));
                if (i <= 30 && i % 5 == 0 && state.get(PlumeDew.DROUGHT) == 0
                        && PlantVitality.response(w, q, state, climate.report(i * 100, q),
                        i * 100, WIND.at(w, q, AshWind.forecast(i * 100))) == PlantVitality.Response.GROW)
                    state.scheduledTick(w, q, rng);
                if (i <= 120 && state.get(PlumeDew.BEADS) > 0) throw new AssertionError("Daytime uptake");
            }
            var air = climate.report(i * 100, p);
            if (air.rain() != 0) throw new AssertionError("Eight plumes + moss brought rain");
            if (i % 60 == 0 && (i <= 240 || i > 1440)) LOG.info("RAIN_BED seconds={} wet={} {}", i * 5,
                    patch.stream().filter(q -> w.getBlockState(q).get(PlumeDew.BEADS) == 6).count(), air);
            if (i == 110) {
                LOG.info("RAIN_WOOD daytime 550s {}", air);
                var sapling = w.getBlockState(p);
                if (!sapling.isOf(BlockInit.DESERT_POPLAR_SAPLING) || PlantVitality.stress(sapling) != 0
                        || PlantVitality.response(w, p, sapling, air, i * 100,
                        WIND.at(w, p, AshWind.forecast(i * 100))) != PlantVitality.Response.GROW
                        || !DesertPoplarSaplingBlock.suitable(w.getBlockState(p.down()), air))
                    throw new AssertionError("Poplar not viable in daylight");
            }
            if (i == 240 && patch.stream().noneMatch(q -> w.getBlockState(q).get(PlumeDew.BEADS) == 6))
                throw new AssertionError("No wet fiber by dawn");
        }
        // Check the actual generator with the dry-dimension predicate. These
        // selected sapling ticks are not a measure of elapsed growth time.
        LOG.info("LIFE_BED days=7 plumes={} maxStress={} rain=0", patch.size(), worstStress);
        var dawn = climate.report(168000, p);
        int ticks = 0;
        while (ticks < 200 && w.getBlockState(p).isOf(BlockInit.DESERT_POPLAR_SAPLING)
                && PlantVitality.stress(w.getBlockState(p)) == 0
                && PlantVitality.response(w, p, w.getBlockState(p), dawn, 168000,
                        WIND.at(w, p, AshWind.forecast(168000))) == PlantVitality.Response.GROW
                && DesertPoplarSaplingBlock.suitable(w.getBlockState(p.down()), dawn)) {
            w.getBlockState(p).randomTick(w, p, rng);
            ticks++;
        }
        LOG.info("RAIN_WOOD ticks={} result={}", ticks, w.getBlockState(p));
        if (!w.getBlockState(p).isOf(BlockInit.DESERT_POPLAR_LOG)) throw new AssertionError("No wood before rain");
        for (var q : BlockPos.iterate(p.add(-8, 0, -8), p.add(8, 20, 8)))
            if (!w.isAir(q)) w.removeBlock(q, false);
    }
}
