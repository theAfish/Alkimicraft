package net.thenotfish.alkimicraft.structures;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.init.BlockInit;

/** An isolated remnant with a wind-scoured waist below a resistant upper bed. */
public class MushroomRockFeature extends Feature<DefaultFeatureConfig> {
    public MushroomRockFeature(Codec<DefaultFeatureConfig> codec) {
        super(codec);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        var world = context.getWorld();
        var random = context.getRandom();
        var base = context.getOrigin();
        if (world.toServerWorld().getRegistryKey() != AlkimiCraft.WORLD_KEY
                || !world.getBiome(base).matchesKey(WindLandforms.YARDANG)) return false;
        var field = new WindLandforms.YardangField(world, new ChunkPos(base));
        if (field.strength(base.getX() & 15, base.getZ() & 15) > .8) return false;

        int shoulder = random.nextBetween(3, 5);
        int thickness = random.nextBetween(2, 3);
        int length = random.nextBetween(4, 6);
        double width = 2.3 + random.nextDouble() * 1.4;
        double lean = random.nextDouble() * 1.6 - .8;
        double skew = random.nextDouble() * .4 - .2;
        double waist = .42 + random.nextDouble() * .18;
        if (base.getY() + shoulder + thickness > world.getTopY()) return false;

        // Check the whole footprint before writing. Reject steep slopes, lakes,
        // existing rock faces and ledges crossing into a neighbouring biome.
        var rock = new ArrayList<BlockPos>();
        for (int x = -length - 2; x <= length + 2; x++) {
            for (int z = -6; z <= 6; z++) {
                double u = x * WindRelief.WIND_X + z * WindRelief.WIND_Z;
                double v = z * WindRelief.WIND_X - x * WindRelief.WIND_Z + skew * u;
                double chip = random.nextDouble() * .12 - .06;
                double foot = Math.hypot(u / length, v / width) + chip;
                double ledge = Math.hypot((u - lean) / length, v / (width - .1 * u)) + chip;
                if (foot > 1.08 && ledge > 1) continue;

                var column = base.add(x, 0, z);
                int floor = world.getTopY(Heightmap.Type.WORLD_SURFACE_WG, column.getX(), column.getZ()) - base.getY();
                if (floor < -2 || floor > 1) return false;
                var ground = column.up(floor - 1);
                var state = world.getBlockState(ground);
                if ((!state.isOf(Blocks.SAND) && !state.isOf(BlockInit.SILTSTONE))
                        || !world.getBiome(ground).matchesKey(WindLandforms.YARDANG)) return false;

                int top = thickness - (ledge > .72 ? 1 : 0) - (u > length * .45 ? 1 : 0);
                for (int y = floor; y < shoulder + Math.max(1, top); y++) {
                    if (y >= shoulder) {
                        if (ledge > 1) break;
                    } else {
                        double t = Math.max(0, y) / (double) shoulder;
                        double flare = t < .4 ? 1 - t / .4 : (t - .4) / .6;
                        double radius = waist + ((t < .4 ? 1.08 : .87) - waist) * flare * flare;
                        if (foot > radius) continue;
                    }
                    var pos = column.up(y);
                    if (!world.isAir(pos) || !world.getBiome(pos).matchesKey(WindLandforms.YARDANG)) return false;
                    rock.add(pos);
                }
            }
        }
        for (var pos : rock) {
            var block = pos.getY() >= base.getY() + shoulder ? BlockInit.CALCAREOUS_SANDSTONE : BlockInit.SILTSTONE;
            setBlockState(world, pos, block.getDefaultState());
        }
        return !rock.isEmpty();
    }
}
