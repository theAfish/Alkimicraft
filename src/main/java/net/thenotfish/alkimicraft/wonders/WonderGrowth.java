package net.thenotfish.alkimicraft.wonders;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Direction.Axis;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.chunk.ChunkStatus;
import net.thenotfish.alkimicraft.blocks.Burial;

import static net.thenotfish.alkimicraft.wonders.AshWonders.*;

/**
 * Eight winding arms, one short extension per visit. The site determines the
 * angles and forks. Only the next step needs saving, never a list of blocks.
 * All buried parts stay in the substrate. Excavation exposes the arches.
 */
public final class WonderGrowth {
    public static final int STEPS = 64;
    private static final int ARMS = 8;
    // All buried tissue still supports the ash above it. Avoid propagating
    // neighbour updates across unloaded chunk edges during growth.
    private static final int UPDATE = Block.NOTIFY_LISTENERS | Block.FORCE_STATE;

    private final ServerWorld world;
    private final BlockPos crown;
    private final Block tissue;
    private final int arm, ring;
    private final double angle, bend, stride;
    private final int tier, side;
    private final Random variation;

    private WonderGrowth(ServerWorld world, BlockPos crown, boolean organ, int step) {
        this.world = world;
        this.crown = crown;
        tissue = organ ? CHANNEL : ROOT;
        arm = step % ARMS;
        ring = step / ARMS;
        long seed = world.getSeed() ^ MathHelper.hashCode(crown.getX(), crown.getY(), crown.getZ());
        var shape = new Random(seed + 7837L * (arm + 1));
        angle = new Random(seed).nextDouble() * Math.PI * 2 + arm * Math.PI / 4 + (shape.nextDouble() - .5) * .34;
        bend = (shape.nextDouble() - .5) * .46;
        stride = 1.65 + shape.nextDouble() * .4;
        tier = shape.nextInt(3);
        side = shape.nextBoolean() ? 1 : -1;
        variation = new Random(seed ^ MathHelper.hashCode(arm, ring, 7727));
    }

    public static void grow(ServerWorld world, BlockPos crown, boolean organ, int step) {
        if (step < 0 || step >= STEPS) return;
        var shoot = new WonderGrowth(world, crown, organ, step);
        if (!shoot.loaded(crown)) return;
        if (step == 0 && !shoot.place(crown.down(), Axis.Y)) return;
        if (!world.getBlockState(crown.down()).isOf(shoot.tissue)) return;
        if (organ) shoot.pipes(false);
        else shoot.tree();
    }

    /** Revisit the original mouths, leaving broken stumps and the buried network. */
    public static void wilt(ServerWorld world, BlockPos crown, int step) {
        if (step >= 0 && step < STEPS) new WonderGrowth(world, crown, true, step).pipes(true);
    }

    private boolean loaded(BlockPos p) {
        return world.getWorldBorder().contains(p)
                && world.getChunk(p.getX() >> 4, p.getZ() >> 4, ChunkStatus.FULL, false) != null;
    }

    private static boolean soft(BlockState state) {
        return loose(state) || state.isOf(Blocks.SAND);
    }

    private boolean available(BlockPos p) {
        var ground = world.getBlockState(p);
        if (p.up().equals(crown)) return loose(ground);
        if (!soft(ground)) return false;
        var above = world.getBlockState(p.up());
        return above.isAir() || soft(above) || above.isOf(tissue) || above.isOf(BOUND);
    }

    // Calls here only use a column that was checked by surface() or loaded().
    private boolean place(BlockPos p, Axis axis) {
        if (world.getBlockState(p).isOf(tissue)) return true;
        if (!available(p)) return false;
        var state = tissue.getDefaultState().with(Properties.AXIS, axis)
                .with(tissue == ROOT ? Burial.ROOT_COVER : Burial.CHANNEL_COVER, Burial.material(world.getBlockState(p)));
        return world.setBlockState(p, state, UPDATE);
    }

    private boolean bind(BlockPos p) {
        return loaded(p) && loose(world.getBlockState(p)) && available(p)
                && world.setBlockState(p, BOUND.getDefaultState(), UPDATE);
    }

    // A shelf must touch the root with a whole face, even along diagonal arms.
    private BlockPos shelf(BlockPos end) {
        double dx = side * Math.sin(angle), dz = -side * Math.cos(angle);
        return Math.abs(dx) > Math.abs(dz) ? end.add(dx > 0 ? 1 : -1, 0, 0)
                : end.add(0, 0, dz > 0 ? 1 : -1);
    }

    private BlockPos radial(BlockPos origin, double bearing, double radius) {
        return origin.add((int) Math.round(Math.cos(bearing) * radius), 0,
                (int) Math.round(Math.sin(bearing) * radius));
    }

    private BlockPos station(int i) {
        return radial(crown, angle + bend * Math.sin(i * .58), stride * i);
    }

    // Follow the surface across gentle dunes. Skip cliffs and roofs. Do not
    // replace a supporting block under another plant, even on a one-deep bed.
    private BlockPos surface(BlockPos column) {
        if (!loaded(column)) return null;
        for (int dy = 2; dy >= -5; dy--) {
            var p = column.withY(crown.getY() + dy);
            var state = world.getBlockState(p);
            if (state.isOf(tissue) || soft(state)) return p;
            if (!state.isAir() && !state.isOf(PIPE) && !p.equals(crown)) break;
        }
        return null;
    }

    private BlockPos anchor(BlockPos column) {
        if (!loaded(column)) return null;
        // A cut branch cannot simply reappear beyond the break.
        for (int i = 0; i <= (tissue == CHANNEL ? 10 : 22); i++) {
            int dy = tissue == CHANNEL ? 2 - i : i - 20;
            var p = column.withY(crown.getY() + dy);
            if (world.getBlockState(p).isOf(tissue)) return p;
        }
        return null;
    }

    // Join face to face, rising before a ledge and descending after it. A thin
    // ash layer naturally flattens the boughs against the underlying stone.
    private BlockPos extend(BlockPos from, BlockPos target, int depth) {
        var p = anchor(from);
        if (p == null) return null;
        while (p.getX() != target.getX() || p.getZ() != target.getZ()) {
            int dx = target.getX() - p.getX(), dz = target.getZ() - p.getZ();
            var dir = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST)
                    : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
            var top = surface(p.offset(dir));
            if (top == null) return null;
            var goal = top;
            for (int i = 1; i < depth; i++) {
                var next = world.getBlockState(goal.down());
                if (!soft(next) && !next.isOf(tissue)) break;
                goal = goal.down();
            }
            while (p.getY() < goal.getY()) {
                p = p.up();
                if (!place(p, Axis.Y)) return null;
            }
            while (p.getY() > top.getY()) {
                p = p.down();
                if (!place(p, Axis.Y)) return null;
            }
            p = p.offset(dir);
            if (!place(p, dir.getAxis())) return null;
            while (p.getY() > goal.getY()) {
                p = p.down();
                if (!place(p, Axis.Y)) return null;
            }
        }
        return p;
    }

    private void pipes(boolean decay) {
        var previous = station(ring);
        var head = station(ring + 1);
        int depth = 1 + variation.nextInt(4);
        int width = 1 + variation.nextInt(3);
        int height = Math.min(7, width + variation.nextInt(3) + (ring >= 2 && ring <= 5 ? 2 : 0));
        // An occasional blind junction or lateral pair breaks up radial symmetry.
        boolean open = variation.nextInt(6) != 0;
        int satellite = variation.nextInt(3);
        var spur = radial(head, angle + side * Math.PI / 2, 1 + satellite * .35);
        if (!decay && extend(previous, head, depth) == null) return;
        if (open) pipe(head, height, width, decay);
        if (satellite > 0 && (decay || extend(head, spur, 1 + tier) != null))
            pipe(spur, Math.max(1, height - satellite - 1), Math.max(1, width - 1), decay);
        if (!decay && ring > 0) {
            var vein = anchor(previous);
            if (vein != null) {
                bind(vein.down());
                bind(shelf(vein));
            }
        }
    }

    private void pipe(BlockPos site, int height, int width, boolean decay) {
        var ground = surface(site);
        if (ground == null) return;
        height = Math.min(height, Math.min(world.getTopY() - 1, crown.getY() + 8) - ground.getY());
        if (height < 1) return;
        for (int i = 1; i <= height; i++) {
            var old = world.getBlockState(ground.up(i));
            if (decay) {
                if (!old.isOf(PIPE) || old.get(THICKNESS) != width || old.get(TIP) != (i == height)) return;
            } else if (!old.isAir()) return;
        }
        if (decay) {
            if (height <= 2 || !world.getBlockState(ground).isOf(CHANNEL)) return;
            for (int i = height; i > 1; i--) world.setBlockState(ground.up(i), Blocks.AIR.getDefaultState(), UPDATE);
            world.setBlockState(ground.up(), world.getBlockState(ground.up()).with(TIP, true), UPDATE);
            return;
        }
        var foot = anchor(site);
        if (foot == null) return;
        for (var p = foot.up(); p.getY() <= ground.getY(); p = p.up())
            if (!place(p, Axis.Y)) return;
        var pipe = PIPE.getDefaultState().with(THICKNESS, width);
        for (int i = 1; i <= height; i++) world.setBlockState(ground.up(i), pipe.with(TIP, i == height), UPDATE);
    }

    private void tree() {
        if (ring == 0) {
            // A fluted central bole. Each rib has its own stopping depth.
            var base = crown.down(1 + arm);
            if (arm > 0 && (!world.getBlockState(base.up()).isOf(ROOT) || !place(base, Axis.Y))) return;
            for (var dir : Direction.Type.HORIZONTAL) {
                var rib = base.offset(dir);
                if (!loaded(rib)) continue;
                if (arm > 0 && arm <= 2 + tier && place(rib, Axis.Y)) {
                    if (arm == 2) bind(rib.offset(dir));
                }
            }
            return;
        }

        // Each arch rises from the bole before curving down to hanging tips.
        var head = station(ring);
        int depth = 2 + tier + Math.max(0, ring - 3) * 3;
        var end = extend(station(ring - 1), head, depth);
        if (end != null) {
            if (ring <= 3) place(end.down(), Axis.Y);
            if (ring >= 3) {
                // Forks grow alongside the leading tips. Keep the underside open.
                int i = ring - 3;
                var branch = station(3);
                double bearing = angle + side * (.66 + .13 * tier);
                if (i > 0) {
                    var twig = extend(radial(branch, bearing, (i - 1) * 1.8),
                            radial(branch, bearing, i * 1.8), 2 + tier + i * 2);
                    if (twig != null) bind(twig.down());
                }
                if (ring == 7) {
                    var droop = end;
                    for (int j = 0; j <= tier && droop.getY() > crown.getY() - 21; j++) {
                        droop = droop.down();
                        if (!place(droop, Axis.Y)) break;
                    }
                }
            }
            // Staggered shelves of harvestable material, never placed in air.
            var ledge = shelf(end);
            if (bind(ledge)) {
                bind(ledge.down());
                if (ring > 1 && ring < 6) bind(shelf(ledge));
            }
        }
        if (ring >= 6 && arm % 2 == 0) deepen();
    }

    private void deepen() {
        // Only the mature taproot enters stone. One stone at most per pulse,
        // with occasional weathering of a neighbouring stone into gravel.
        var p = crown.down();
        while (world.getBlockState(p).isOf(ROOT) && p.getY() > crown.getY() - 22) p = p.down();
        if (world.getBlockState(p).isOf(Blocks.STONE)) {
            world.setBlockState(p, ROOT.getDefaultState().with(Properties.AXIS, Axis.Y)
                    .with(Burial.ROOT_COVER, Burial.STONE), UPDATE);
            var flank = p.offset(Direction.fromHorizontal(variation.nextInt(4)));
            if (loaded(flank) && world.getBlockState(flank).isOf(Blocks.STONE)
                    && world.getBlockState(flank.down()).isOf(Blocks.STONE))
                world.setBlockState(flank, Blocks.GRAVEL.getDefaultState(), UPDATE);
        } else {
            place(p, Axis.Y);
        }
    }
}
