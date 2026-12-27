package net.thenotfish.alkimicraft.weather;

import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.state.property.Properties;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.thenotfish.alkimicraft.blocks.BrushBarrier;
import net.thenotfish.alkimicraft.blocks.DustNet;
import net.thenotfish.alkimicraft.init.BlockInit;

/** Ground storage is Z-major. The player packet is X-major, even west of zero. */
final class RainFieldTrial {
    static void verify(TestContext context) {
        var saved = new NbtCompound();
        var showers = new NbtList();
        for (int cx = -2; cx <= 1; cx++) {
            for (int cz = -2; cz <= 1; cz++) {
                var tile = new NbtCompound();
                tile.putLong("chunk", ChunkPos.toLong(cx, cz));
                var rates = new byte[256];
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        rates[z * 16 + x] = (byte) rate(cx * 16 + x, cz * 16 + z);
                    }
                }
                tile.putByteArray("rates", rates);
                showers.add(tile);
            }
        }
        saved.put("showers", showers);
        var climate = DryClimate.read(saved, context.getWorld().getRegistryManager());
        for (int n = -16; n < 16; n++) {
            var center = new BlockPos(n, 80, -1 - n);
            var field = climate.rainField(center);
            int x0 = center.getX() - 12, z0 = center.getZ() - 12;
            context.assertTrue(field.firstX() == x0 && field.firstZ() == z0 && field.rates().length == 625,
                    "Changed rain packet extent");
            for (int i = 0; i < 25; i++) {
                for (int j = 0; j < 25; j++) {
                    int x = x0 + i, z = z0 + j;
                    int expected = rate(x, z);
                    var pos = new BlockPos(x, center.getY(), z);
                    context.assertTrue((field.rates()[i * 25 + j] & 255) == expected
                            && field.at(x, z) == expected / 255f && climate.rainAt(pos) == expected / 255f
                            && climate.sample(pos).rain() == expected / 255f,
                            "Mismatched rain at chunk seam");
                }
            }
            context.assertTrue(field.at(x0 - 1, z0) == 0 && field.at(x0 + 25, z0) == 0
                    && field.at(x0, z0 - 1) == 0 && field.at(x0, z0 + 25) == 0, "Rain outside packet");
        }
        checkPacket(context, climate.rainField(new BlockPos(-7, 60, -3)));
        var dry = climate.rainField(new BlockPos(44, 80, 0));
        context.assertTrue(dry.rates().length == 0 && dry.at(44, 0) == 0, "Dry packet retained old rain");
        checkPacket(context, dry);
        context.complete();
    }

    private static void checkPacket(TestContext context, DryClimate.RainField field) {
        var buffer = new RegistryByteBuf(Unpooled.buffer(), context.getWorld().getRegistryManager());
        try {
            DryClimate.RainField.CODEC.encode(buffer, field);
            var decoded = DryClimate.RainField.CODEC.decode(buffer);
            context.assertTrue(!buffer.isReadable() && decoded.firstX() == field.firstX()
                    && decoded.firstZ() == field.firstZ() && Arrays.equals(decoded.rates(), field.rates()),
                    "Rain field changed during packet round trip");
        } finally {
            buffer.release();
        }
    }

    static void overlap(TestContext context) {
        var world = context.getWorld();
        var center = new ChunkPos(119, -159);
        var neighbor = new ChunkPos(center.x + 1, center.z);
        var shared = new BlockPos(center.getStartX() + 8, 118, center.getStartZ() + 8);
        var secondOnly = shared.east(32);
        var halo = shared.west(32);
        var plume = BlockInit.PLUMEGRASS.getDefaultState().with(Properties.AGE_3, 3).with(BrushBarrier.GRID, true);
        for (var pos : List.of(shared, secondOnly, halo)) {
            world.setBlockState(pos.down(2), Blocks.STONE.getDefaultState());
            world.setBlockState(pos.down(), Blocks.SAND.getDefaultState());
            world.setBlockState(pos, plume);
        }
        var collector = shared.east();
        world.setBlockState(collector, BlockInit.WOODEN_BARREL.getDefaultState());
        var panel = BlockInit.DUST_NET.getDefaultState();
        var full = panel.with(DustNet.DUST, DustNet.CAPACITY);
        var base = shared.west();
        for (var p : List.of(base, halo.west())) {
            world.setBlockState(p.down(), Blocks.STONE.getDefaultState());
            world.setBlockState(p, panel);
            world.setBlockState(p.up(), full);
        }
        var survey = new ClimateSurvey(world, Set.of(center, neighbor), 0);
        for (var targets : List.of(survey.plumes, survey.plants, survey.grids)) {
            context.assertTrue(Collections.frequency(targets, shared) == 1
                    && Collections.frequency(targets, secondOnly) == 1 && !targets.contains(halo),
                    "Overlapping active chunks or halo changed the survey targets");
        }
        context.assertTrue(Collections.frequency(survey.collectors, collector) == 1, "Double-counted a barrel");
        context.assertTrue(Collections.frequency(survey.nets, base.up()) == 1 && !survey.nets.contains(base)
                && !survey.nets.contains(halo.west().up()), "Stacked net survey missed the base, counted twice or used halo");
        world.setBlockState(base, full);
        var filled = new ClimateSurvey(world, Set.of(center, neighbor), 0);
        context.assertTrue(!filled.nets.contains(base.up()), "Fully loaded net column still being sampled");
        context.complete();
    }

    private static int rate(int x, int z) {
        return (x * 73 + z * 29 + 255) & 255;
    }
}
