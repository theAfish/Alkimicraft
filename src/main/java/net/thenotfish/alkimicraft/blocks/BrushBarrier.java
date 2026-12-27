package net.thenotfish.alkimicraft.blocks;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.world.World;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;

/** Preserve the four flags for legacy partial grids. Leave the planting cell open. */
public final class BrushBarrier extends Block {
    private static final MapCodec<BrushBarrier> CODEC = createCodec(BrushBarrier::new);
    private static final BooleanProperty[] EDGES = {Properties.NORTH, Properties.EAST, Properties.SOUTH, Properties.WEST};
    private static final VoxelShape[] STRIPS = {
            createCuboidShape(0, 0, 0, 16, 3, 2), createCuboidShape(14, 0, 0, 16, 3, 16),
            createCuboidShape(0, 0, 14, 16, 3, 16), createCuboidShape(0, 0, 0, 2, 3, 16)
    };

    public static final BooleanProperty GRID = BooleanProperty.of("brush_grid");
    private static final VoxelShape FRAME = VoxelShapes.union(STRIPS[0], STRIPS[1], STRIPS[2], STRIPS[3]);

    /** Exposed frames and grids retained under a plant both intercept wind. */
    public static boolean hasGrid(BlockState state) {
        return state.isOf(BlockInit.BRUSH_BARRIER) || planted(state);
    }

    public static boolean planted(BlockState state) {
        return state.contains(GRID) && state.get(GRID);
    }

    // Only a complete grid may become a framed plant. BlockItem still enforces the
    // crop's normal placement, soil, light, collision and player permission checks.
    @Override protected boolean canReplace(BlockState state, ItemPlacementContext ctx) {
        var seed = ctx.getStack();
        return state == getDefaultState() && (seed.isOf(ItemInit.EMBERBUD) || seed.isOf(ItemInit.CINDERMOSS)
                || seed.isOf(ItemInit.PLUMEGRASS) || seed.isOf(ItemInit.ARTEMISIA_ARENARIA_SEEDS));
    }

    static BlockState plant(BlockState crop, BlockState previous) {
        return crop.contains(GRID) && previous.getBlock() instanceof BrushBarrier ? crop.with(GRID, true) : crop;
    }

    static VoxelShape outline(BlockState state, VoxelShape plant) {
        return planted(state) ? VoxelShapes.union(FRAME, plant) : plant;
    }

    static boolean dismantle(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!planted(state) || !player.isSneaking() || !player.getMainHandStack().isEmpty()
                || !player.getOffHandStack().isEmpty() || !player.canModifyBlocks()
                || !world.canPlayerModifyAt(player, pos)) return false;
        var offset = hit.getPos().subtract(pos.toCenterPos());
        if (offset.y > -.31249 || Math.max(Math.abs(offset.x), Math.abs(offset.z)) < .37499) return false;
        if (!world.isClient && world.getBlockState(pos) == state && world.setBlockState(pos, state.with(GRID, false))
                && !player.isCreative()) player.getInventory().offerOrDrop(ItemInit.BRUSH_BARRIER.getDefaultStack());
        return true;
    }

    public BrushBarrier() {
        this(Settings.create().nonOpaque().noCollision().strength(.25f).sounds(BlockSoundGroup.WOOD));
    }

    private BrushBarrier(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(Properties.NORTH, true).with(Properties.SOUTH, true)
                .with(Properties.WEST, true).with(Properties.EAST, true));
    }

    @Override protected MapCodec<BrushBarrier> getCodec() { return CODEC; }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(EDGES);
    }

    @Override public BlockState getPlacementState(ItemPlacementContext ctx) {
        return ctx.getWorld().getFluidState(ctx.getBlockPos()).isEmpty() ? getDefaultState() : null;
    }

    @Override protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        return world.getBlockState(pos.down()).isSideSolidFullSquare(world, pos.down(), Direction.UP);
    }

    @Override protected BlockState getStateForNeighborUpdate(BlockState state, Direction side, BlockState neighbor,
            WorldAccess world, BlockPos pos, BlockPos other) {
        return side == Direction.DOWN && !state.canPlaceAt(world, pos) ? Blocks.AIR.getDefaultState() : state;
    }

    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        VoxelShape shape = VoxelShapes.empty();
        for (int i = 0; i < EDGES.length; i++)
            if (state.get(EDGES[i])) shape = VoxelShapes.union(shape, STRIPS[i]);
        return shape;
    }

    // A porous 3/16-block lip shelters only the surface. Use the strongest crossed
    // edge on a ray, never multiply reductions from a stack of parallel rows.
    public static float shelter(BlockState state, int distance, double dx, double dz) {
        if (planted(state)) return (float) (Math.max(Math.abs(dx), Math.abs(dz)) * (.56 - .20 * (distance - 1)));
        double acrossX = state.get(Properties.EAST) || state.get(Properties.WEST) ? Math.abs(dx) : 0;
        double acrossZ = state.get(Properties.NORTH) || state.get(Properties.SOUTH) ? Math.abs(dz) : 0;
        return (float) (Math.max(acrossX, acrossZ) * (.56 - .20 * (distance - 1)));
    }
}
