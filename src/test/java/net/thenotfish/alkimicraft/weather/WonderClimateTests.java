package net.thenotfish.alkimicraft.weather;

import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.wonders.AshWonders;
import net.thenotfish.alkimicraft.wonders.WonderGrowth;

public final class WonderClimateTests implements FabricGameTest {
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void wondersDoNotCountAsWaterOrRestoredLand(TestContext c) {
        var world = c.getWorld();
        var site = new BlockPos(168, 96, 392);
        var center = new ChunkPos(site);
        for (int i = -2; i <= 2; i++)
            for (int j = -2; j <= 2; j++) world.getChunk(center.x + i, center.z + j);
        int flags = Block.NOTIFY_LISTENERS | Block.FORCE_STATE;
        for (var p : BlockPos.iterate(site.add(-25, 0, -25), site.add(25, 8, 25)))
            if (world.getBlockState(p).isOf(AshWonders.PIPE)) world.setBlockState(p, Blocks.AIR.getDefaultState(), flags);
        for (var p : BlockPos.iterate(site.add(-25, -5, -25), site.add(25, -5, 25)))
            world.setBlockState(p, Blocks.STONE.getDefaultState(), flags);
        for (var p : BlockPos.iterate(site.add(-25, -4, -25), site.add(25, -1, 25)))
            world.setBlockState(p, BlockInit.ASH_BLOCK.getDefaultState(), flags);
        for (boolean organ : new boolean[]{true, false}) {
            var crown = organ ? site.west(8) : site.east(8);
            world.setBlockState(crown, (organ ? AshWonders.ORGAN : AshWonders.TREE).getDefaultState(), flags);
            for (int n = 0; n < WonderGrowth.STEPS; n++) WonderGrowth.grow(world, crown, organ, n);
            c.assertTrue(world.getBlockState(crown.down()).isOf(organ ? AshWonders.CHANNEL : AshWonders.ROOT),
                    "Missing climate specimen");
        }
        var climate = new DryClimate();
        for (int t = 100; t <= 24000; t += 100) {
            climate.step(world, Set.of(center), t, t);
            for (int x = -12; x <= 12; x += 4)
                c.assertTrue(SurfaceClimate.ASH.equals(climate.sample(site.east(x))),
                        "A pioneer colony raised humidity, cooled the site or attracted rain");
        }
        c.complete();
    }
}
