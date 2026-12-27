package net.thenotfish.alkimicraft.blocks;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntBinaryOperator;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.thenotfish.alkimicraft.world.LoadedChunks;

/** Shared by selection rays and the client mesh. Connections are derived from the
 * live surface, so there is nothing extra to save, synchronize or repair on reload. */
public final class MatConnections {
    private static final Map<Integer, VoxelShape> SHAPES = new ConcurrentHashMap<>();
    private static final int[] MOSS = {3, 5, 6, 8};
    private static final int[] CRUST = {5, 6, 7, 8};
    private static final int[] REACH = {0, 2, 4, 5, 7};
    public static final int FILLED_CORNER = 25;

    private MatConnections() {}

    public static Direction face(BlockState state) {
        return state.contains(Properties.FACING) ? state.get(Properties.FACING) : Direction.UP;
    }

    // Local coordinates on a floor, ceiling or wall. Positive axes never flip at a chunk edge.
    public static Direction uAxis(Direction face) {
        return face.getAxis() == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
    }

    public static Direction vAxis(Direction face) {
        return face.getAxis() == Direction.Axis.Y ? Direction.SOUTH : Direction.UP;
    }

    private static int link(BlockView view, BlockPos p, BlockState state, Direction face) {
        if (view instanceof World level && !LoadedChunks.contains(level, p)) return 0;
        var other = view.getBlockState(p);
        if (!other.isOf(state.getBlock()) || face(other) != face) return 0;
        // Two plants agree on the width of the join even when they differ in age.
        return 1 + Math.min(state.get(Properties.AGE_3), other.get(Properties.AGE_3));
    }

    public static int read(BlockView view, BlockPos p, BlockState state) {
        var face = face(state);
        var u = uAxis(face);
        var v = vAxis(face);
        var cursor = new BlockPos.Mutable();
        return pattern((du, dv) -> link(view, cursor.set(p).move(u, du).move(v, dv), state, face));
    }

    /** Four three-bit edge widths, then four diagonal fills. The guide can query
     * the same rules on a specimen grid without needing to place real blocks. */
    public static int pattern(IntBinaryOperator width) {
        int links = width.applyAsInt(-1, 0) | width.applyAsInt(1, 0) << 3
                | width.applyAsInt(0, -1) << 6 | width.applyAsInt(0, 1) << 9;
        if ((links & 63) == 0 || (links >> 6) == 0) return links;
        for (int q = 0; q < 4; q++) {
            int a = q & 1, b = q >> 1;
            // Thin new runners do not fill the middle of a two-by-two nursery.
            if (edge(links, a) < 3 || edge(links, b + 2) < 3) continue;
            if (width.applyAsInt(a * 2 - 1, b * 2 - 1) >= 3) links |= 1 << (12 + q);
        }
        return links;
    }

    private static int edge(int links, int side) {
        return (links >> (3 * side)) & 7;
    }

    public static int tile(int links, int q) {
        if ((links & (1 << (12 + q))) != 0) return FILLED_CORNER;
        return 5 * edge(links, q & 1) + edge(links, 2 + (q >> 1));
    }

    public static VoxelShape outline(BlockView view, BlockPos p, BlockState state) {
        int links = read(view, p, state);
        var face = face(state);
        int r = (state.getBlock() instanceof AshPioneer ? MOSS : CRUST)[state.get(Properties.AGE_3)];
        int key = links | (face.ordinal() << 16) | (r << 19);
        return SHAPES.computeIfAbsent(key, unused -> build(face, r, links));
    }

    private static VoxelShape build(Direction face, int r, int links) {
        // Trim the empty corners of a solitary patch. Linked edges extend only
        // along the runner, leaving nearby bare sand targetable.
        int neck = r - (r >= 6 ? 2 : 1);
        var shape = VoxelShapes.union(rect(face, -r, -neck, r, neck), rect(face, -neck, -r, neck, r));
        for (int i = 0; i < 4; i++) {
            int w = REACH[edge(links, i)];
            if (w > 0) {
                int min = (i & 1) == 0 ? -8 : 0;
                shape = VoxelShapes.union(shape, i < 2 ? rect(face, min, -w, min + 8, w)
                        : rect(face, -w, min, w, min + 8));
            }
            if (tile(links, i) == FILLED_CORNER) {
                int u = (i & 1) * 8 - 8, v = (i >> 1) * 8 - 8;
                shape = VoxelShapes.union(shape, rect(face, u, v, u + 8, v + 8));
            }
        }
        return shape.simplify();
    }

    private static VoxelShape rect(Direction face, int u, int v, int uu, int vv) {
        double near = face.getDirection() == Direction.AxisDirection.POSITIVE ? 0 : 15.25;
        return switch (face.getAxis()) {
            case X -> Block.createCuboidShape(near, v + 8, u + 8, near + .75, vv + 8, uu + 8);
            case Y -> Block.createCuboidShape(u + 8, near, v + 8, uu + 8, near + .75, vv + 8);
            case Z -> Block.createCuboidShape(u + 8, v + 8, near, uu + 8, vv + 8, near + .75);
        };
    }
}
