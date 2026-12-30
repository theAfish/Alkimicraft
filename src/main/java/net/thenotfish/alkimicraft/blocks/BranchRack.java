package net.thenotfish.alkimicraft.blocks;

import net.minecraft.block.*;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.*;

/** Each rack holds a single homogeneous batch. The state is the only inventory. */
abstract class BranchRack extends HorizontalFacingBlock {
    private final VoxelShape alongX, alongZ;

    static Settings rackSettings() { return BranchSpan.wood().pistonBehavior(PistonBehavior.BLOCK); }
    BranchRack(Settings settings, int height, int depthInset) {
        super(settings);
        alongX = createCuboidShape(0, 0, depthInset, 16, height, 16-depthInset);
        alongZ = createCuboidShape(depthInset, 0, 0, 16-depthInset, height, 16);
    }
    abstract IntProperty count();
    abstract Item input();
    abstract Item output(BlockState state);
    abstract BlockState change(BlockState state, int amount);

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, count());
    }
    @Override public BlockState getPlacementState(ItemPlacementContext ctx) {
        if (!ctx.getWorld().getFluidState(ctx.getBlockPos()).isEmpty()) return null;
        return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
    }
    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return state.get(FACING).getAxis() == Direction.Axis.Z ? alongX : alongZ;
    }
    @Override protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        return world.getBlockState(pos.down()).isSideSolidFullSquare(world, pos.down(), Direction.UP);
    }
    @Override protected BlockState getStateForNeighborUpdate(BlockState state, Direction side, BlockState neighbor,
            WorldAccess world, BlockPos pos, BlockPos other) {
        return side == Direction.DOWN && !state.canPlaceAt(world, pos) ? Blocks.AIR.getDefaultState() : state;
    }

    private boolean allowed(BlockState state, World world, BlockPos pos, PlayerEntity player) {
        return !player.isSpectator() && player.canModifyBlocks() && world.canPlayerModifyAt(player, pos)
                && world.getBlockState(pos) == state;
    }

    @Override protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!stack.isOf(input())) return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        int n = state.get(count());
        if (!allowed(state, world, pos, player) || output(state) != input() || n == count().getValues().size() - 1)
            return ItemActionResult.FAIL;
        if (world instanceof ServerWorld server && server.setBlockState(pos, change(state, n + 1), NOTIFY_LISTENERS)) {
            stack.decrementUnlessCreative(1, player);
            loaded(server, pos);
            server.playSound(null, pos, SoundEvents.BLOCK_WOOD_PLACE, SoundCategory.BLOCKS, .55f, .9f + n * .04f);
        }
        return ItemActionResult.success(world.isClient);
    }
    void loaded(ServerWorld world, BlockPos pos) {}

    @Override protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player,
                                          BlockHitResult hit) {
        int n = state.get(count());
        if (n == 0 || !player.getMainHandStack().isEmpty() || !player.getOffHandStack().isEmpty()
                || !allowed(state, world, pos, player)) return ActionResult.PASS;
        if (!world.isClient && world.setBlockState(pos, change(state, 0), NOTIFY_LISTENERS)) {
            player.getInventory().offerOrDrop(new ItemStack(output(state), n));
            world.playSound(null, pos, SoundEvents.BLOCK_WOOD_HIT, SoundCategory.BLOCKS, .65f, .8f);
        }
        return ActionResult.success(world.isClient);
    }

    // Spill the batch once on removal, including when the supporting block goes away.
    @Override protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState next, boolean moved) {
        if (!next.isOf(this) && !world.isClient && state.get(count()) > 0)
            dropStack(world, pos, new ItemStack(output(state), state.get(count())));
        super.onStateReplaced(state, world, pos, next, moved);
    }
}
