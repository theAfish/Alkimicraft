package net.thenotfish.alkimicraft.weather;

import net.minecraft.block.BlockState;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkStatus;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.init.BlockInit;

/** Shared, dimension-local weather. All strengths are fractions of full gale. */
public final class AshWind {
    public static final double PREVAILING = Math.atan(.28);
    private static final int REACH = 10;
    private AshWind() {}

    public record Weather(double angle, float breeze, float storm) {
        public double x() { return Math.cos(angle); }
        public double z() { return Math.sin(angle); }

        public float openWind(int y) {
            float elevation = MathHelper.clamp((y - 64) / 100f, 0, 1);
            return MathHelper.lerp(storm, breeze + .26f * elevation, 1f);
        }
    }

    // World age advances through sleep and is unaffected by /time set.
    public static Weather forecast(long time) {
        long cycle = time / 18000;
        long hash = MathHelper.hashCode((int) cycle, 17, 43);
        int start = 2400 + Math.floorMod(hash, 9600);
        int duration = 1800 + Math.floorMod(hash >> 16, 1800);
        int elapsed = (int) (time % 18000) - start;
        float storm = MathHelper.clamp(Math.min(elapsed, duration - elapsed) / 360f, 0, 1);
        double angle = PREVAILING + .19 * Math.sin(time / 1250.0) + .06 * Math.sin(time / 217.0);
        float breeze = (float) (.405 + .145 * Math.sin(time / 850.0) + .045 * Math.sin(time / 62.0));
        return new Weather(angle, breeze, storm);
    }

    /** Sample the air at the growing tip, not the supporting ground. */
    public static float strength(World world, BlockPos pos) {
        return strength(world, pos, forecast(world.getTime()));
    }

    public static float strength(World world, BlockPos pos, Weather weather) {
        return weather.openWind(pos.getY()) * exposure(world, pos, weather);
    }

    public static float exposure(World world, BlockPos pos, Weather weather) {
        if (world.getRegistryKey() != AlkimiCraft.WORLD_KEY || !world.isChunkLoaded(pos)
                || !world.getFluidState(pos).isEmpty()) return 0;
        // Heightmaps update on placement, before the asynchronous skylight pass.
        if (world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) > pos.getY()) return 0;
        // A narrow obstacle leaves wind on either side. A ridge blocks all three paths.
        var probe = new BlockPos.Mutable();
        float centre = path(world, pos, probe, weather.angle());
        float left = path(world, pos, probe, weather.angle() - .38);
        float right = path(world, pos, probe, weather.angle() + .38);
        float shelter = switch (emberScore(world, pos) / 10) {
            case 1 -> .15f;
            case 2 -> .30f;
            case 3 -> .50f;
            default -> 0;
        };
        return (.5f * centre + .25f * (left + right)) * (1 - shelter);
    }

    private static boolean warm(BlockState state) {
        return state.isOf(BlockInit.EMBERBUD) && state.get(Properties.AGE_3) > 0;
    }

    /** Tens encode growth stage, units favor a nearer bud of the same stage.
     * Only the strongest bud applies. Skip whole palette sections in unplanted terrain. */
    public static int emberScore(World world, BlockPos pos) {
        int best = 0;
        int x0 = pos.getX(), z0 = pos.getZ(), y0 = pos.getY();
        int bottom = Math.max(world.getBottomY(), y0 - 1);
        int top = Math.min(world.getTopY() - 1, y0 + 1);
        for (int cx = (x0 - 5) >> 4; cx <= (x0 + 5) >> 4; cx++) {
            for (int cz = (z0 - 5) >> 4; cz <= (z0 + 5) >> 4; cz++) {
                if (!world.isChunkLoaded(cx, cz)) continue;
                var chunk = world.getChunk(cx, cz, ChunkStatus.FULL, false);
                if (chunk == null) continue;
                for (int sy = bottom >> 4; sy <= top >> 4; sy++) {
                    var section = chunk.getSection(chunk.getSectionIndex(sy << 4));
                    if (section.isEmpty() || !section.hasAny(AshWind::warm)) continue;
                    for (int y = Math.max(bottom, sy << 4); y <= Math.min(top, (sy << 4) + 15); y++) {
                        for (int x = Math.max(x0 - 5, cx << 4); x <= Math.min(x0 + 5, (cx << 4) + 15); x++) {
                            for (int z = Math.max(z0 - 5, cz << 4); z <= Math.min(z0 + 5, (cz << 4) + 15); z++) {
                                var state = section.getBlockState(x & 15, y & 15, z & 15);
                                if (!warm(state)) continue;
                                int age = state.get(Properties.AGE_3);
                                int d2 = (x - x0) * (x - x0) + (z - z0) * (z - z0);
                                int radius = 2 * age - 1;
                                if (d2 <= radius * radius)
                                    best = Math.max(best, 10 * age + 5 - (int) Math.ceil(Math.sqrt(d2)));
                            }
                        }
                    }
                }
            }
        }
        return best;
    }

    private static boolean plume(BlockState state) {
        return state.isOf(BlockInit.PLUMEGRASS) && state.get(Properties.AGE_3) == 3;
    }

    private static float path(World world, BlockPos origin, BlockPos.Mutable probe, double angle) {
        double dx = Math.cos(angle), dz = Math.sin(angle);
        // Step one block on the dominant axis so diagonal rays never skip or repeat a column.
        double scale = Math.max(Math.abs(dx), Math.abs(dz));
        float remaining = 1;
        for (int i = 1; i <= REACH; i++) {
            probe.set(origin.getX() - (int) Math.round(dx * i / scale), origin.getY(),
                    origin.getZ() - (int) Math.round(dz * i / scale));
            if (!world.isChunkLoaded(probe)) break;
            var state = world.getBlockState(probe);
            if (i <= 4 && (plume(state) || plume(world.getBlockState(probe.down())))) {
                remaining = Math.min(remaining, .35f + .15f * (i - 1));
            }
            if (!state.isFullCube(world, probe)) continue;
            probe.move(0, 1, 0);
            boolean tall = world.getBlockState(probe).isFullCube(world, probe);
            float block = (tall ? .95f : .68f) * (REACH + 1 - i) / REACH;
            remaining = Math.min(remaining, 1 - block);
            if (tall) break;
        }
        return remaining;
    }
}
