package net.thenotfish.alkimicraft.wonders;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.PillarBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.world.LoadedChunks;

/** The first root binds its original ash. Deeper veins follow their real neighbours. */
public final class InvertedRootBlock extends PillarBlock {
    private static final MapCodec<InvertedRootBlock> CODEC = createCodec(InvertedRootBlock::new);
    public static final BooleanProperty IN_ASH = BooleanProperty.of("in_ash");
    private static final Direction[] FACES = Direction.values();
    private static final VoxelShape[] SHAPES = new VoxelShape[64];
    private static final VoxelShape SUPPORT = createCuboidShape(0, 15, 0, 16, 16, 16);

    static {
        SHAPES[0] = createCuboidShape(4, 4, 4, 12, 12, 12);
        for (Direction face : FACES) {
            int bit = 1 << face.ordinal();
            int x = face.getOffsetX() * 4, y = face.getOffsetY() * 4, z = face.getOffsetZ() * 4;
            var arm = createCuboidShape(4 + x, 4 + y, 4 + z, 12 + x, 12 + y, 12 + z);
            for (int mask = 0; mask < bit; mask++) SHAPES[mask | bit] = VoxelShapes.union(SHAPES[mask], arm);
        }
    }

    InvertedRootBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(IN_ASH, false));
    }

    @Override public MapCodec<InvertedRootBlock> getCodec() { return CODEC; }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(IN_ASH);
    }

    public static boolean embedded(BlockView view, BlockPos pos, BlockState state) {
        // Worlds saved before in_ash was introduced still have a root below the crown.
        return state.get(IN_ASH) || (readable(view, pos) && view.getBlockState(pos.up()).isOf(AshWonders.TREE));
    }

    private static boolean readable(BlockView view, BlockPos pos) {
        return !(view instanceof ServerWorld w) || (w.getServer().isOnThread() && LoadedChunks.contains(w, pos));
    }

    public static int connections(BlockView view, BlockPos pos, BlockState state) {
        int mask = 0;
        for (Direction face : FACES) {
            var at = pos.offset(face);
            if (!readable(view, at)) continue;
            var other = view.getBlockState(at);
            if (other.isOf(AshWonders.ROOT) || other.isOf(AshWonders.BOUND)
                    || (face == Direction.UP && other.isOf(BlockInit.ASH_BLOCK)))
                mask |= 1 << face.ordinal();
        }
        // A cut segment retains its direction even after the last neighbour is removed.
        if (mask == 0) {
            for (Direction face : FACES) if (face.getAxis() == state.get(AXIS)) mask |= 1 << face.ordinal();
        }
        return mask;
    }

    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView view, BlockPos pos, ShapeContext ctx) {
        return embedded(view, pos, state) ? VoxelShapes.fullCube() : SHAPES[connections(view, pos, state)];
    }

    // Sky lighting runs off-thread while chunks are being loaded. It must never
    // request neighbours through World.getBlockState or wait on chunk futures.
    @Override protected boolean isTransparent(BlockState state, BlockView view, BlockPos pos) {
        return !state.get(IN_ASH);
    }

    @Override protected int getOpacity(BlockState state, BlockView view, BlockPos pos) {
        return state.get(IN_ASH) ? view.getMaxLightLevel() : 0;
    }

    @Override protected VoxelShape getCullingShape(BlockState state, BlockView view, BlockPos pos) {
        return state.get(IN_ASH) ? VoxelShapes.fullCube() : VoxelShapes.empty();
    }

    // Keep the ash column supported without filling the gaps between veins with invisible collision.
    @Override protected VoxelShape getSidesShape(BlockState state, BlockView view, BlockPos pos) {
        return embedded(view, pos, state) ? VoxelShapes.fullCube() : SUPPORT;
    }
}
