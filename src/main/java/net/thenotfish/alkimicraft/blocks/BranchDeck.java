package net.thenotfish.alkimicraft.blocks;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.state.StateManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;

import static net.minecraft.state.property.Properties.DOWN;

/** Short piles reach the ground, leaving open spans clear underneath. */
public final class BranchDeck extends BranchSpan {
    private static final MapCodec<BranchDeck> CODEC = createCodec(BranchDeck::new);
    private static final VoxelShape SUPPORTED = VoxelShapes.union(Kind.DECK.alongX,
            createCuboidShape(6, 0, 6, 10, 12, 10));

    public BranchDeck() { this(wood().sounds(BlockSoundGroup.BAMBOO_WOOD)); }
    private BranchDeck(Settings settings) {
        super(Kind.DECK, settings);
        setDefaultState(getDefaultState().with(DOWN, false));
    }
    @Override protected MapCodec<BranchDeck> getCodec() { return CODEC; }
    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(DOWN);
    }
    private static boolean pile(BlockView world, BlockPos base, BlockState below) {
        return below.getBlock() instanceof BranchPost || below.getBlock() instanceof BranchSpan
                || below.isSideSolidFullSquare(world, base, Direction.UP);
    }
    @Override public BlockState getPlacementState(ItemPlacementContext ctx) {
        var base = ctx.getBlockPos().down();
        return super.getPlacementState(ctx).with(DOWN, pile(ctx.getWorld(), base, ctx.getWorld().getBlockState(base)));
    }
    @Override protected BlockState getStateForNeighborUpdate(BlockState state, Direction side, BlockState neighbor,
            WorldAccess world, BlockPos pos, BlockPos other) {
        return side == Direction.DOWN ? state.with(DOWN, pile(world, other, neighbor)) : state;
    }
    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return state.get(DOWN) ? SUPPORTED : super.getOutlineShape(state, world, pos, ctx);
    }
}
