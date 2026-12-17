package net.thenotfish.alkimicraft.structures;

import net.minecraft.block.Blocks;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.ChunkRegion;
import net.minecraft.world.Heightmap;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.init.BlockInit;

/** Finish the dry surface before carvers, lakes or vegetation can interrupt a crest. */
public final class WindLandforms {
    static final RegistryKey<Biome> YARDANG = RegistryKey.of(RegistryKeys.BIOME, AlkimiCraft.id("wind_erosion_land"));
    private static final RegistryKey<Biome> DESERT = RegistryKey.of(RegistryKeys.BIOME, AlkimiCraft.id("barren_desert"));

    private WindLandforms() {}

    public static void buildSurface(ChunkRegion region, Chunk chunk) {
        if (region.toServerWorld().getRegistryKey() != AlkimiCraft.WORLD_KEY) return;
        var climate = chunk.getSection(chunk.getSectionIndex(region.getSeaLevel())).getBiomeContainer();
        if (!climate.hasAny(b -> b.matchesKey(DESERT) || b.matchesKey(YARDANG))) return;

        var relief = new WindRelief(region.getSeed());
        var biomes = surroundingBiomes(region, chunk.getPos());
        var field = climate.hasAny(b -> b.matchesKey(YARDANG)) ? new YardangField(region, chunk.getPos()) : null;
        var pos = new BlockPos.Mutable();
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int x = chunk.getPos().getStartX() + dx;
                int z = chunk.getPos().getStartZ() + dz;
                int y = chunk.sampleHeightmap(Heightmap.Type.WORLD_SURFACE_WG, dx, dz);
                var biome = region.getBiome(pos.set(x, y, z));
                boolean yardang = biome.matchesKey(YARDANG);
                if (!yardang && !biome.matchesKey(DESERT)) continue;
                var ground = chunk.getBlockState(pos);
                if (!ground.isOf(Blocks.SAND) && !ground.isOf(Blocks.STONE)
                        && !(yardang && ground.isOf(BlockInit.SILTSTONE))) continue;

                // The preliminary surface can sit above the actual ground near mountains.
                // Give bare stone the same cover here instead of cutting a hole in the dune.
                if (ground.isOf(Blocks.STONE)) {
                    for (int depth = 0; depth < 6; depth++) {
                        pos.setY(y - depth);
                        if (!chunk.getBlockState(pos).isOf(Blocks.STONE) || region.getBiome(pos).value() != biome.value()) break;
                        var cover = yardang ? BlockInit.SILTSTONE : depth < 4 ? Blocks.SAND : Blocks.SANDSTONE;
                        chunk.setBlockState(pos, cover.getDefaultState(), false);
                    }
                }

                double edge = fade(biomes, biome.value(), dx, dz);
                if (edge == 0) continue;
                double rock = yardang && field != null ? field.strength(dx, dz) : 0;
                int height = (int) Math.round(relief.height(x, z, yardang, rock) * edge);
                for (int h = 1; h <= height && y + h < chunk.getTopY(); h++) {
                    pos.setY(y + h);
                    if (region.getBiome(pos).value() != biome.value()) break;
                    var block = Blocks.SAND;
                    if (yardang) {
                        boolean hardBed = height >= 4 && (h == height || (y + h) % 7 == 0);
                        block = hardBed ? BlockInit.CALCAREOUS_SANDSTONE : BlockInit.SILTSTONE;
                    }
                    chunk.setBlockState(pos, block.getDefaultState(), false);
                }
            }
        }
    }

    // Sample the wider field on a coarser grid directly from the biome source.
    // Never load distant chunks. Only the outer belt can host isolated pedestals.
    static final class YardangField {
        private final boolean[][] inside = new boolean[8][8];

        YardangField(StructureWorldAccess world, ChunkPos chunk) {
            for (int i = 0; i < 8; i++) {
                for (int j = 0; j < 8; j++) {
                    inside[i][j] = world.getGeneratorStoredBiome((chunk.x + i - 3) * 4, world.getSeaLevel() >> 2,
                            (chunk.z + j - 3) * 4).matchesKey(YARDANG);
                }
            }
        }

        double strength(int x, int z) {
            int nearest = 56 * 56;
            for (int i = 0; i < 8; i++) {
                for (int j = 0; j < 8; j++) {
                    if (inside[i][j]) continue;
                    int dx = (i - 3) * 16 - x;
                    int dz = (j - 3) * 16 - z;
                    nearest = Math.min(nearest, dx * dx + dz * dz);
                }
            }
            return Math.max(0, (Math.sqrt(nearest) - 12) / 44);
        }
    }

    // The surface climate is horizontal. Read the immutable 4-block biome grid
    // with one chunk of padding, never a neighbour's partially built heightmap.
    private static Biome[][] surroundingBiomes(ChunkRegion world, ChunkPos chunk) {
        Biome[][] grid = new Biome[12][12];
        for (int i = 0; i < 12; i++) {
            for (int j = 0; j < 12; j++) {
                grid[i][j] = world.getBiomeForNoiseGen(chunk.x * 4 + i - 4, world.getSeaLevel() >> 2,
                        chunk.z * 4 + j - 4).value();
            }
        }
        return grid;
    }

    private static double fade(Biome[][] grid, Biome biome, int x, int z) {
        int nearest = 16 * 16;
        for (int i = x / 4; i <= x / 4 + 8; i++) {
            for (int j = z / 4; j <= z / 4 + 8; j++) {
                if (grid[i][j] == biome) continue;
                int dx = i * 4 - 14 - x;
                int dz = j * 4 - 14 - z;
                nearest = Math.min(nearest, dx * dx + dz * dz);
            }
        }
        return Math.max(0, (Math.sqrt(nearest) - 4) / 12);
    }
}
