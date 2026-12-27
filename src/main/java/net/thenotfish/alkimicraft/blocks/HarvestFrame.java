package net.thenotfish.alkimicraft.blocks;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.*;
import net.thenotfish.alkimicraft.blocks.entities.HarvestFrameEntity;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.world.LoadedChunks;

import static net.minecraft.state.property.Properties.HORIZONTAL_FACING;

/** Two end frames guide a high blade along one unobstructed row. */
public final class HarvestFrame extends BlockWithEntity {
    public static final int MAX_PLANTS = 8;
    private static final MapCodec<HarvestFrame> CODEC = createCodec(HarvestFrame::new);
    private static final VoxelShape ACROSS_X = VoxelShapes.union(
            createCuboidShape(1, 0, 2, 6, 2, 14), createCuboidShape(10, 0, 2, 15, 2, 14),
            createCuboidShape(1, 2, 5, 15, 16, 11));
    private static final VoxelShape ACROSS_Z = VoxelShapes.union(
            createCuboidShape(2, 0, 1, 14, 2, 6), createCuboidShape(2, 0, 10, 14, 2, 15),
            createCuboidShape(5, 2, 1, 11, 16, 15));

    public HarvestFrame() { this(Settings.create().nonOpaque().strength(1).sounds(BlockSoundGroup.WOOD)); }
    private HarvestFrame(Settings settings) { super(settings); }
    @Override protected MapCodec<HarvestFrame> getCodec() { return CODEC; }
    @Override protected BlockRenderType getRenderType(BlockState state) { return BlockRenderType.MODEL; }
    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new HarvestFrameEntity(pos, state);
    }
    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(HORIZONTAL_FACING);
    }
    @Override public BlockState getPlacementState(ItemPlacementContext ctx) {
        if (!ctx.getWorld().getFluidState(ctx.getBlockPos()).isEmpty()) return null;
        return getDefaultState().with(HORIZONTAL_FACING, ctx.getHorizontalPlayerFacing().getOpposite());
    }
    @Override protected BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(HORIZONTAL_FACING, rotation.rotate(state.get(HORIZONTAL_FACING)));
    }
    @Override protected BlockState mirror(BlockState state, BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(HORIZONTAL_FACING)));
    }
    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return state.get(HORIZONTAL_FACING).getAxis() == Direction.Axis.Z ? ACROSS_X : ACROSS_Z;
    }
    @Override protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        var base = pos.down();
        return world.getBlockState(base).isSideSolidFullSquare(world, base, Direction.UP);
    }
    @Override protected BlockState getStateForNeighborUpdate(BlockState state, Direction side, BlockState neighbor,
            WorldAccess world, BlockPos pos, BlockPos other) {
        return side == Direction.DOWN && !state.canPlaceAt(world, pos) ? Blocks.AIR.getDefaultState() : state;
    }

    public static int span(World world, BlockPos start, Direction dir) {
        for (int i = 1; i <= MAX_PLANTS + 1; i++) {
            var p = start.offset(dir, i);
            if (!LoadedChunks.contains(world, p)) return 0;
            var state = world.getBlockState(p);
            if (state.isOf(BlockInit.HARVEST_FRAME))
                return i > 1 && state.get(HORIZONTAL_FACING) == dir.getOpposite() ? i : 0;
            if (!canCross(state)) return 0;
        }
        return 0;
    }

    public static boolean canCross(BlockState state) {
        return state.isAir() || state.isOf(BlockInit.PLUMEGRASS)
                || state.isOf(BlockInit.BRUSH_BARRIER) || state.isOf(BlockInit.BLOCK_REED);
    }

    @Override protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player,
                                            BlockHitResult hit) {
        if (!player.getMainHandStack().isEmpty() || player.getOffHandStack().isOf(ItemInit.HARVEST_FRAME)
                || !player.canModifyBlocks() || player.isSpectator()
                || !world.canPlayerModifyAt(player, pos)) return ActionResult.PASS;
        if (world instanceof ServerWorld server && world.getBlockEntity(pos) instanceof HarvestFrameEntity frame) {
            var dir = state.get(HORIZONTAL_FACING);
            int length = span(world, pos, dir);
            if (length > 0 && world.getBlockEntity(pos.offset(dir, length)) instanceof HarvestFrameEntity other
                    && !other.busy() && !frame.busy()) {
                frame.pull(server, player, length);
                server.playSound(null, pos, SoundEvents.BLOCK_TRIPWIRE_CLICK_ON, SoundCategory.BLOCKS, .7f, .7f);
            }
        }
        return ActionResult.success(world.isClient());
    }

    @Override protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (world.getBlockEntity(pos) instanceof HarvestFrameEntity frame) frame.advance(world);
    }

    public static boolean cut(ServerWorld world, BlockPos p, PlayerEntity player) {
        if (!world.canPlayerModifyAt(player, p)) return false;
        var state = world.getBlockState(p);
        if (state.getBlock() instanceof PlumeDew plume) return plume.cut(world, p, state, player);
        // Leave both lower segments intact and let a polluted bed finish filtering first.
        if (!state.isOf(BlockInit.BLOCK_REED) || !world.getBlockState(p.down()).isOf(BlockInit.BLOCK_REED)
                || world.getBlockState(p.up()).isOf(BlockInit.BLOCK_REED) || !state.getFluidState().isEmpty()) return false;
        var root = world.getBlockState(p.down(2));
        if (!root.isOf(BlockInit.BLOCK_REED) || !root.get(BlockReed.WATERLOGGED)) return false;
        var loot = Block.getDroppedStacks(state, world, p, null, player, ItemStack.EMPTY);
        if (!world.removeBlock(p, false)) return false;
        if (world.getGameRules().getBoolean(GameRules.DO_TILE_DROPS))
            loot.forEach(player.getInventory()::offerOrDrop);
        return true;
    }
}
