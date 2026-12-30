package net.thenotfish.alkimicraft.weather;

import net.minecraft.block.BlockState;
import net.minecraft.text.Text;
import net.thenotfish.alkimicraft.blocks.BranchSpan;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkStatus;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.blocks.BrushBarrier;
import net.thenotfish.alkimicraft.blocks.StonePile;
import net.thenotfish.alkimicraft.wonders.WindFold;
import net.thenotfish.alkimicraft.world.LoadedChunks;

/** Shared, dimension-local weather. All strengths are fractions of full gale. */
public final class AshWind {
    public static final double PREVAILING = Math.atan(.28);
    private static final int FRONT_TICKS = 18_000;
    private static final int TURN_TICKS = 3_200;
    private static final int REACH = 10;
    private static final String[] COMPASS = {"n", "ne", "e", "se", "s", "sw", "w", "nw"};
    private AshWind() {}

    public record Weather(double angle, float breeze, float storm) {
        public double x() { return Math.cos(angle); }
        public double z() { return Math.sin(angle); }

        /** Direction of travel, clockwise from north (+X is east, +Z is south). */
        public int bearing() {
            return Math.floorMod((int) Math.round(Math.toDegrees(angle) + 90), 360);
        }

        public Text direction() {
            return Text.translatable("wind.alkimicraft." + COMPASS[((bearing() + 22) / 45) % 8]);
        }

        public float openWind(int y) {
            float elevation = MathHelper.clamp((y - 64) / 100f, 0, 1);
            return MathHelper.lerp(storm, breeze + .26f * elevation, 1f);
        }
    }

    static long front(long time) {
        return MathHelper.hashCode((int) Math.floorDiv(time, FRONT_TICKS), 17, 43);
    }

    private static int start(long hash) {
        return 2400 + Math.floorMod(hash, 9600);
    }

    static int duration(long hash) {
        return 1800 + Math.floorMod(hash >> 16, 1800);
    }

    // Stateless samples keep client and server in step even after skipping ticks or reloading.
    private static double sample(long index, int channel) {
        long hash = MathHelper.hashCode((int) index, (int) (index >> 32), channel);
        return (hash & 0xffffff) / 8388608.0 - 1;
    }

    private static double ease(double t) {
        return t * t * (3 - 2 * t);
    }

    private static double noise(long time, int interval) {
        long knot = Math.floorDiv(time, interval);
        double t = Math.floorMod(time, interval) / (double) interval;
        return MathHelper.lerp(ease(t), sample(knot, interval), sample(knot + 1, interval));
    }

    // Squaring the signed offset favours the prevailing wind while admitting every heading.
    // Leg zero is the steady wind of the front itself.
    private static double heading(long cycle, int leg) {
        double offset = sample(cycle, 1000 + leg);
        return PREVAILING + Math.PI * offset * Math.abs(offset);
    }

    // World age advances through sleep and is unaffected by /time set.
    public static Weather forecast(long time) {
        long cycle = Math.floorDiv(time, FRONT_TICKS);
        long hash = front(time);
        int duration = duration(hash);
        int elapsed = Math.floorMod(time, FRONT_TICKS) - start(hash);
        float storm = MathHelper.clamp(Math.min(elapsed, duration - elapsed) / 360f, 0, 1);
        double angle, lull = 0;
        if (elapsed >= 0 && elapsed < duration) {
            angle = heading(cycle, 0);
        } else {
            // Anchor each fair interval to its two storms, including across a cycle boundary.
            long previous = elapsed < 0 ? cycle - 1 : cycle;
            long left = elapsed < 0 ? front(time - FRONT_TICKS) : hash;
            long right = elapsed < 0 ? hash : front(time + FRONT_TICKS);
            int gap = FRONT_TICKS - start(left) - duration(left) + start(right);
            int since = elapsed < 0 ? gap + elapsed : elapsed - duration;
            int legs = Math.max(1, Math.round(gap / (float) TURN_TICKS));
            double phase = since * legs / (double) gap;
            int leg = (int) phase;
            double t = ease(phase - leg);
            double from = heading(previous, leg);
            double to = leg + 1 == legs ? heading(previous + 1, 0) : heading(previous, leg + 1);
            double turn = Math.IEEEremainder(to - from, 2 * Math.PI);
            angle = from + turn * t;
            // A major change of direction passes through a lull instead of rotating a strong wind.
            lull = 2.6 * t * (1 - t) * Math.pow(turn / Math.PI, 2);
        }
        angle += (.20 * noise(time, 437) + .07 * noise(time, 103)) * (1 - .6 * storm);
        double breeze = .41 + .17 * noise(time, 811) + .095 * noise(time, 119) + .025 * noise(time, 47);
        return new Weather(angle, (float) (breeze * (1 - lull)), storm);
    }

    /** Sample the air at the growing tip, not the supporting ground. */
    public static float strength(World world, BlockPos pos) {
        return strength(world, pos, forecast(world.getTime()));
    }

    public static float strength(World world, BlockPos pos, Weather weather) {
        return weather.openWind(pos.getY()) * exposure(world, pos, weather);
    }

    public static float exposure(World world, BlockPos pos, Weather weather) {
        if (world.getRegistryKey() != AlkimiCraft.WORLD_KEY || !LoadedChunks.contains(world, pos)
                || !world.getFluidState(pos).isEmpty()) return 0;
        return surfaceExposure(world, pos, weather);
    }

    static float surfaceExposure(World world, BlockPos pos, Weather weather) {
        // Heightmaps update on placement, before the asynchronous skylight pass.
        if (world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) > pos.getY()) return 0;
        return lateralExposure(world, pos, weather);
    }

    /** Sample at the open sides of a structure. Its caller checks sky access above the top block. */
    public static float lateralExposure(World world, BlockPos pos, Weather weather) {
        // A narrow obstacle leaves wind on either side. A ridge blocks all three paths.
        var probe = new BlockPos.Mutable();
        var local = world.getBlockState(pos);
        float centre = path(world, pos, local, probe, weather.angle());
        float left = path(world, pos, local, probe, weather.angle() - .38);
        float right = path(world, pos, local, probe, weather.angle() + .38);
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
                                if (d2 > radius * radius) continue;
                                best = Math.max(best, 10 * age + 5 - (int) Math.ceil(Math.sqrt(d2)));
                                if (best == 35) return best; // Mature bud in this column.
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

    private static float path(World world, BlockPos origin, BlockState local, BlockPos.Mutable probe, double angle) {
        double dx = Math.cos(angle), dz = Math.sin(angle);
        // Step one block on the dominant axis so diagonal rays never skip or repeat a column.
        double scale = Math.max(Math.abs(dx), Math.abs(dz));
        float remaining = BrushBarrier.hasGrid(local)
                ? 1 - BrushBarrier.shelter(local, 1, dx, dz) : 1;
        float folds = 1;
        for (int i = 1; i <= REACH; i++) {
            probe.set(origin.getX() - (int) Math.round(dx * i / scale), origin.getY(),
                    origin.getZ() - (int) Math.round(dz * i / scale));
            if (!LoadedChunks.contains(world, probe)) break;
            var state = world.getBlockState(probe);
            if (WindFold.matches(state)) {
                folds = WindFold.combine(folds, WindFold.transmission(state, probe, i, dx, dz));
                continue;
            }
            if (i <= 3 && BrushBarrier.hasGrid(state))
                remaining = Math.min(remaining, 1 - BrushBarrier.shelter(state, i, dx, dz));
            if (i <= 4 && (plume(state) || plume(world.getBlockState(probe.down())))) {
                remaining = Math.min(remaining, .35f + .15f * (i - 1));
            }
            if (i <= 4 && state.getBlock() instanceof BranchSpan span && span.screen())
                remaining = Math.min(remaining, 1 - span.shelter(state, dx, dz) * (1 - .2f * (i - 1)));
            if (state.isOf(BlockInit.STONE_PILE))
                remaining = Math.min(remaining, 1 - StonePile.shelter(state, i));
            if (!state.isFullCube(world, probe)) continue;
            probe.move(0, 1, 0);
            var above = world.getBlockState(probe);
            boolean tall = !WindFold.matches(above) && above.isFullCube(world, probe);
            float block = (tall ? .95f : .68f) * (REACH + 1 - i) / REACH;
            remaining = Math.min(remaining, 1 - block);
            if (tall) break;
        }
        return Math.min(remaining, folds);
    }
}
