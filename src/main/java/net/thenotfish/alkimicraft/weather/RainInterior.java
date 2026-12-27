package net.thenotfish.alkimicraft.weather;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMaps;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.Arrays;
import net.minecraft.util.math.ChunkPos;

/** Per-survey ground interception. Cloud droplets can evaporate over exposed
 * ground. Only the part that reaches the surface is weather or collectible. */
final class RainInterior {
    // Small, survey-local tiles keep scattered beds cheap. Only the final
    // rain field uses the 16x16 chunk layout shared with saved worlds.
    private static final int SHIFT = 3;
    private static final int SIDE = 1 << SHIFT;
    private static final int MASK = SIDE - 1;

    // Dry tiles only need foliage. Negative cover means unknown or unrestored soil,
    // whereas zero cover can still be a collector on a restored bed.
    private static final class Tile {
        final float[] foliage = unknown();
        float[] sky;
        float[] shelter;

        static long key(int x, int z) { return ChunkPos.toLong(x >> SHIFT, z >> SHIFT); }
        static int index(int x, int z) { return (x & MASK) + SIDE * (z & MASK); }

        private static float[] unknown() {
            var values = new float[SIDE * SIDE];
            Arrays.fill(values, -1f);
            return values;
        }
    }

    private final Long2ObjectMap<Tile> tiles = new Long2ObjectOpenHashMap<>(4);

    private Tile tile(int x, int z) {
        return tiles.get(Tile.key(x, z));
    }

    void restored(int x, int z, float canopy) {
        var tile = tiles.computeIfAbsent(Tile.key(x, z), ignored -> new Tile());
        tile.foliage[Tile.index(x, z)] = canopy;
    }

    // Reconstruct precipitation aloft on the original grid. Each cloud
    // touches at most nine tiles. Add rates in the original node order.
    void cloud(int a, int b, float rate) {
        int x0 = a * DryClimate.STEP, z0 = b * DryClimate.STEP;
        int reach = DryClimate.RADIUS - 1;
        for (int tx = (x0 - reach) & ~MASK; tx <= x0 + reach; tx += SIDE) {
            for (int tz = (z0 - reach) & ~MASK; tz <= z0 + reach; tz += SIDE) {
                var tile = tile(tx, tz);
                if (tile == null) continue;
                int endX = Math.min(tx + MASK, x0 + reach), endZ = Math.min(tz + MASK, z0 + reach);
                for (int x = Math.max(tx, x0 - reach); x <= endX; x++) {
                    float columnRate = rate * DryClimate.weight(x, a);
                    for (int z = Math.max(tz, z0 - reach); z <= endZ; z++) {
                        int index = Tile.index(x, z);
                        if (tile.foliage[index] < 0) continue;
                        if (tile.sky == null) tile.sky = new float[SIDE * SIDE];
                        tile.sky[index] += columnRate * DryClimate.weight(z, b);
                    }
                }
            }
        }
    }

    // Every receiving square must have restored substrate all around it.
    // Check foliage on all four sides, too. A strip of bare sand or two
    // stands separated by a clearing must not count as a single canopy.
    private float enclosed(int x, int z) {
        var tile = tile(x, z);
        int index = Tile.index(x, z);
        if (tile == null || tile.foliage[index] < 0) return 0;
        if (tile.shelter == null) tile.shelter = Tile.unknown();
        float cached = tile.shelter[index];
        if (cached >= 0) return cached;
        float density = 0, west = 0, east = 0, north = 0, south = 0;
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                var neighbor = tile(x + i, z + j);
                float cover = neighbor == null ? -1 : neighbor.foliage[Tile.index(x + i, z + j)];
                if (cover < 0) {
                    tile.shelter[index] = 0;
                    return 0;
                }
                density += cover;
                if (i == -1) west += cover;
                if (i == 1) east += cover;
                if (j == -1) north += cover;
                if (j == 1) south += cover;
            }
        }
        float side = Math.min(Math.min(west, east), Math.min(north, south));
        float quality = DryClimate.smooth((density - 4) / 3) * DryClimate.smooth((side - .5f) / 1.5f);
        tile.shelter[index] = quality;
        return quality;
    }

    // A nucleus needs two further blocks of enclosed ground in every
    // direction. Evaluate every possible nucleus, not a plot's centroid.
    private float interior(int x, int z) {
        float quality = enclosed(x, z);
        for (int i = -2; i <= 2 && quality > 0; i++) {
            for (int j = -2; j <= 2 && quality > 0; j++) {
                int d = i * i + j * j;
                if (d > 0 && d <= 4) quality = Math.min(quality, enclosed(x + i, z + j));
            }
        }
        return quality;
    }

    private static final float[] TAPER = {1, DryClimate.smooth(2f / 3),
            DryClimate.smooth(1 - (float)Math.sqrt(2) / 3), 0, DryClimate.smooth(1f / 3)};

    Long2ObjectMap<byte[]> project() {
        var ground = new Long2ObjectOpenHashMap<byte[]>(4);
        for (var entry : Long2ObjectMaps.fastIterable(tiles)) {
            var sky = entry.getValue().sky;
            if (sky == null) continue;
            int x0 = ChunkPos.getPackedX(entry.getLongKey()) << SHIFT;
            int z0 = ChunkPos.getPackedZ(entry.getLongKey()) << SHIFT;
            for (int k = 0; k < sky.length; k++) {
                if (sky[k] <= .01f) continue;
                int x = x0 + (k & MASK), z = z0 + (k >> SHIFT);
                float core = sky[k] * interior(x, z);
                if (core > .01f) spread(ground, x, z, core);
            }
        }
        return ground;
    }

    private void spread(Long2ObjectMap<byte[]> ground, int x, int z, float core) {
        for (int i = -2; i <= 2; i++) {
            for (int j = -2; j <= 2; j++) {
                int d = i * i + j * j;
                if (d > 4) continue;
                // Overlapping nuclei never add water. The local cloud
                // flux is an upper bound even on the sheltered side.
                int tx = x + i, tz = z + j;
                var tile = tile(tx, tz);
                if (tile == null || tile.sky == null) continue;
                float rate = Math.min(core * TAPER[d] * TAPER[d], tile.sky[Tile.index(tx, tz)]);
                if (rate <= .01f) continue;
                long chunk = ChunkPos.toLong(tx >> 4, tz >> 4);
                var rates = ground.computeIfAbsent(chunk, ignored -> new byte[256]);
                int index = chunkIndex(tx, tz);
                rates[index] = (byte) Math.max(rates[index] & 255, Math.round(rate * 255));
            }
        }
    }

    static int chunkIndex(int x, int z) { return (x & 15) + 16 * (z & 15); }
}
