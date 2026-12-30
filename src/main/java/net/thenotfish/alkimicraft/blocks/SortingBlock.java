package net.thenotfish.alkimicraft.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;

/** Both parts can be worked without switching away from a stack of ash. */
public abstract class SortingBlock extends Block {
    // A single vanilla block event describes the whole burst to nearby clients.
    // The server never needs to load the particle renderer.
    public interface GrainEffect {
        void play(BlockPos origin, int stage, int dx, int dz);
    }
    private static GrainEffect effect = (pos, stage, dx, dz) -> {};
    public static void setGrainEffect(GrainEffect renderer) { effect = renderer; }

    @Override protected boolean onSyncedBlockEvent(BlockState state, World world, BlockPos pos, int type, int data) {
        if (world.isClient) effect.play(pos, type, (data & 7) - 3, (data >> 3) - 3);
        return true;
    }

    static void scatter(ServerWorld world, BlockPos pos, Block block, int stage, BlockPos end) {
        int dx = end.getX() - pos.getX(), dz = end.getZ() - pos.getZ();
        world.addSyncedBlockEvent(pos, block, stage, (dx + 3) | ((dz + 3) << 3));
    }

    static Settings wood() { return BranchSpan.wood().pistonBehavior(PistonBehavior.BLOCK); }

    SortingBlock(Settings settings) { super(settings); }

    @Override public BlockState getPlacementState(ItemPlacementContext ctx) {
        return ctx.getWorld().getFluidState(ctx.getBlockPos()).isEmpty() ? getDefaultState() : null;
    }

    @Override protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        var below = pos.down();
        return world.getBlockState(below).isSideSolidFullSquare(world, below, Direction.UP);
    }

    @Override protected BlockState getStateForNeighborUpdate(BlockState state, Direction side, BlockState neighbor,
            WorldAccess world, BlockPos pos, BlockPos other) {
        return side == Direction.DOWN && !state.canPlaceAt(world, pos) ? Blocks.AIR.getDefaultState() : state;
    }

    static boolean allowed(BlockState state, World world, BlockPos pos, PlayerEntity player) {
        return !player.isSpectator() && player.canModifyBlocks() && world.getWorldBorder().contains(pos)
                && world.canPlayerModifyAt(player, pos) && world.getBlockState(pos) == state;
    }

    /** The two halves of a mounted rig address the same full tray. */
    public static BlockPos trayAt(World world, BlockPos pos) {
        var state = world.getBlockState(pos);
        if (state.isOf(BlockInit.SIEVE)) return pos;
        if (state.isOf(BlockInit.WINNOWER) && world.getBlockState(pos.up()).isOf(BlockInit.SIEVE)) return pos.up();
        return null;
    }

    private static boolean loaded(World world, BlockPos pos) {
        var tray = trayAt(world, pos);
        return tray != null && world.getBlockState(tray).get(Sieve.STAGE) >= Sieve.BATCH;
    }

    @Override protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!stack.isOf(ItemInit.ASH) && !loaded(world, pos)) return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!allowed(state, world, pos, player)) return ItemActionResult.FAIL;
        if (world instanceof ServerWorld server) work(state, server, pos, player, stack);
        return ItemActionResult.success(world.isClient);
    }

    @Override protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player,
            BlockHitResult hit) {
        boolean emptyHands = player.getMainHandStack().isEmpty() && player.getOffHandStack().isEmpty();
        if (!emptyHands && !loaded(world, pos)) return ActionResult.PASS;
        if (!allowed(state, world, pos, player)) return ActionResult.PASS;
        if (world instanceof ServerWorld server) work(state, server, pos, player, player.getMainHandStack());
        return ActionResult.success(world.isClient);
    }

    abstract void work(BlockState state, ServerWorld world, BlockPos pos, PlayerEntity player, ItemStack hand);
}
