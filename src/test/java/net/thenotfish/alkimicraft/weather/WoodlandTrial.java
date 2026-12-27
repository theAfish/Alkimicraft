package net.thenotfish.alkimicraft.weather;

import java.util.Set;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.Random;
import net.thenotfish.alkimicraft.blocks.DesertPoplarSaplingBlock;
import net.thenotfish.alkimicraft.init.BlockInit;
import org.slf4j.LoggerFactory;

/** Staged test in The Dry. Count selected random ticks, not wall-clock seconds. */
public final class WoodlandTrial {
    public static void verify(ServerWorld w) {
        var p = new BlockPos(40, 210, 8);
        var chunk = new ChunkPos(p);
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++) w.getChunk(chunk.x + x, chunk.z + z);
        var climate = DryClimate.get(w);
        var rng = Random.create(1066);
        var seed = BlockInit.DESERT_POPLAR_SAPLING.getDefaultState();
        w.setBlockState(p.down(2), Blocks.STONE.getDefaultState());
        w.setBlockState(p.down(), BlockInit.LOAMY_SAND.getDefaultState());
        w.setBlockState(p, seed);
        for (int i = 0; i < 50; i++) w.getBlockState(p).randomTick(w, p, rng);
        if (w.getBlockState(p) != seed) throw new AssertionError("Bare site supported poplar");
        for (var site : BlockPos.iterate(p.add(-1, 0, -1), p.add(1, 0, 1))) {
            w.setBlockState(site.down(2), Blocks.STONE.getDefaultState());
            w.setBlockState(site.down(), Blocks.SAND.getDefaultState());
        }
        // Give the repaired bed the same climate sampling it gets during moss succession.
        // Repeated random ticks alone do not update ground moisture in The Dry.
        for (int i = 1; i <= 24; i++) climate.step(w, Set.of(chunk), i * 100L, w.getTimeOfDay());
        for (var site : BlockPos.iterate(p.add(-1, 0, -1), p.add(1, 0, 1))) {
            w.setBlockState(site, site.equals(p) ? BlockInit.ARTEMISIA_ARENARIA.getDefaultState()
                    : BlockInit.PLUMEGRASS.getDefaultState().with(Properties.AGE_3, 3));
        }
        int herb = 0;
        while (herb < 200 && w.getBlockState(p.down()).isOf(Blocks.SAND)) {
            w.getBlockState(p).randomTick(w, p, rng);
            herb++;
        }
        if (!w.getBlockState(p.down()).isOf(BlockInit.LOAMY_SAND))
            throw new AssertionError("No artemisia loam " + w.getBlockState(p) + " " + climate.report(w, p));
        w.setBlockState(p, seed);
        int first = -1;
        for (int i = 1; i <= 120; i++) {
            climate.step(w, Set.of(chunk), (i + 24) * 100L, w.getTimeOfDay());
            var air = climate.report(w, p);
            if (air.rain() > 0) throw new AssertionError("Unexpected rain before first wood");
            if (first < 0 && DesertPoplarSaplingBlock.suitable(w.getBlockState(p.down()), air)) first = i * 5;
        }
        int tree = 0;
        while (tree < 200 && w.getBlockState(p).isOf(BlockInit.DESERT_POPLAR_SAPLING)) {
            w.getBlockState(p).randomTick(w, p, rng);
            tree++;
        }
        LoggerFactory.getLogger("WoodlandTrial").info("WOOD_TRIAL herbTicks={} firstSuitableSeconds={} treeTicks={} air={} result={}",
                herb, first, tree, climate.report(w, p), w.getBlockState(p));
        if (!w.getBlockState(p).isOf(BlockInit.DESERT_POPLAR_LOG))
            throw new AssertionError("No first wood " + w.getBlockState(p) + " " + climate.report(w, p));
    }
}
