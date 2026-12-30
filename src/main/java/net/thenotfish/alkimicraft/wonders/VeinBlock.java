package net.thenotfish.alkimicraft.wonders;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.PillarBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.thenotfish.alkimicraft.blocks.Burial;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.world.LoadedChunks;

/** Both colonies retain the surrounding material until excavation exposes a vein. */
public class VeinBlock extends PillarBlock {
    private static final MapCodec<VeinBlock> CODEC = createCodec(VeinBlock::new);
    private static final Direction[] FACES = Direction.values();
    private static final VoxelShape[] SHAPES = Burial.branchShapes(4);
    private static final VoxelShape SUPPORT = createCuboidShape(0, 15, 0, 16, 16, 16);

    VeinBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(cover(), Burial.NONE));
    }

    @Override public MapCodec<? extends VeinBlock> getCodec() { return CODEC; }
    EnumProperty<Burial> cover() { return Burial.ROOT_COVER; }

    static final class Channel extends VeinBlock {
        private static final MapCodec<Channel> CODEC = createCodec(Channel::new);

        Channel(Settings settings) {
            super(settings);
            // Legacy channels were solid cubes inside ash.
            setDefaultState(getDefaultState().with(cover(), Burial.ASH));
        }

        @Override public MapCodec<Channel> getCodec() { return CODEC; }
        @Override EnumProperty<Burial> cover() { return Burial.CHANNEL_COVER; }
    }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(cover());
    }

    @Override protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
        return Burial.strip(stack, state, world, pos, player, hand, hit);
    }

    public static boolean embedded(BlockView view, BlockPos pos, BlockState state) {
        // Worlds saved before in_ash was introduced still have a root below the crown.
        return Burial.of(state) != Burial.NONE || (readable(view, pos)
                && view.getBlockState(pos.up()).getBlock() instanceof PioneerCrown);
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
            if (other.isOf(state.getBlock()) || other.isOf(AshWonders.BOUND)
                    || (face == Direction.UP && (other.isOf(BlockInit.ASH_BLOCK)
                    || (state.isOf(AshWonders.CHANNEL) && other.isOf(AshWonders.PIPE)))))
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
        return state.get(cover()) == Burial.NONE;
    }

    @Override protected int getOpacity(BlockState state, BlockView view, BlockPos pos) {
        return state.get(cover()) != Burial.NONE ? view.getMaxLightLevel() : 0;
    }

    @Override protected VoxelShape getCullingShape(BlockState state, BlockView view, BlockPos pos) {
        return state.get(cover()) != Burial.NONE ? VoxelShapes.fullCube() : VoxelShapes.empty();
    }

    // Keep the ash column supported without filling the gaps between veins with invisible collision.
    @Override protected VoxelShape getSidesShape(BlockState state, BlockView view, BlockPos pos) {
        return embedded(view, pos, state) ? VoxelShapes.fullCube() : SUPPORT;
    }
}
