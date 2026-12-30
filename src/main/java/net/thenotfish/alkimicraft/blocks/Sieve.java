package net.thenotfish.alkimicraft.blocks;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;

/** A single batch travels from the coarse mesh to the fine mesh. Nothing is paid out mid-stroke. */
public final class Sieve extends SortingBlock {
    public static final int BATCH = 16;
    public static final int COARSE = BATCH + 1;
    public static final int READY = BATCH + 2;
    public static final int WINNOWED = READY + 1;
    // Keep the original saved stages. Falling heaps are a full, committed batch,
    // even when they look like a partly loaded tray.
    public static final int FALLING = WINNOWED + 1;
    public static final int THIN = FALLING + 2;
    public static final IntProperty STAGE = IntProperty.of("stage", 0, THIN);
    private static final MapCodec<Sieve> CODEC = createCodec(Sieve::new);
    private static final VoxelShape SHAPE = createCuboidShape(1, 0, 1, 15, 8, 15);
    private static final VoxelShape HEAP = VoxelShapes.union(SHAPE, createCuboidShape(4, 8, 4, 12, 9.55, 12));
    private static final VoxelShape STONE = VoxelShapes.union(SHAPE, createCuboidShape(5, 8, 6, 8, 8.95, 9));

    public Sieve() { this(wood()); }
    private Sieve(Settings settings) { super(settings); }
    @Override protected MapCodec<Sieve> getCodec() { return CODEC; }
    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) { builder.add(STAGE); }

    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        int stage = state.get(STAGE);
        if (stage == BATCH) return HEAP;
        return finished(stage) ? STONE : SHAPE;
    }

    @Override protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return SHAPE;
    }

    @Override protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        return world.getBlockState(pos.down()).isOf(BlockInit.WINNOWER) || super.canPlaceAt(state, world, pos);
    }

    public static boolean finished(int stage) {
        return stage == READY || stage == WINNOWED;
    }

    public static boolean canSift(int stage) {
        return stage >= BATCH && !finished(stage);
    }

    @Override void work(BlockState state, ServerWorld world, BlockPos pos, PlayerEntity player, ItemStack hand) {
        int stage = state.get(STAGE);
        if (stage > 0 && !finished(stage) && player.isSneaking() && hand.isEmpty()) {
            if (world.setBlockState(pos, getDefaultState(), NOTIFY_LISTENERS))
                player.getInventory().offerOrDrop(new ItemStack(ItemInit.ASH, Math.min(stage, BATCH)));
            return;
        }
        if (stage < BATCH) {
            if (!hand.isOf(ItemInit.ASH)) return;
            int added = Math.min(BATCH - stage, player.isCreative() ? BATCH : hand.getCount());
            if (!world.setBlockState(pos, state.with(STAGE, stage + added), NOTIFY_LISTENERS)) return;
            hand.decrementUnlessCreative(added, player);
            world.playSound(null, pos, SoundEvents.BLOCK_SAND_PLACE, SoundCategory.BLOCKS, .7f, .75f);
            return;
        }
        if (finished(stage) && world.setBlockState(pos, getDefaultState(), NOTIFY_LISTENERS)) {
            if (stage == READY) scatter(world, pos, this, COARSE, pos);
            player.getInventory().offerOrDrop(ItemInit.PEBBLE.getDefaultStack());
            world.playSound(null, pos, SoundEvents.BLOCK_GRAVEL_BREAK, SoundCategory.BLOCKS, .5f, 1.3f);
        }
    }

    /** Only a held stroke advances the material. It can never load or collect. */
    void stroke(BlockState state, ServerWorld world, BlockPos pos, PlayerEntity player) {
        int stage = state.get(STAGE);
        if (!canSift(stage) || !allowed(state, world, pos, player)) return;
        int next = switch (stage) {
            case BATCH -> FALLING;
            case THIN -> COARSE;
            case COARSE -> READY;
            default -> stage + 1;
        };
        if (!world.setBlockState(pos, state.with(STAGE, next), NOTIFY_LISTENERS)) return;
        player.swingHand(Hand.MAIN_HAND, true);
        scatter(world, pos, this, stage == COARSE ? COARSE : BATCH, pos);
        if (next >= FALLING) {
            world.playSound(null, pos, SoundEvents.BLOCK_SAND_HIT, SoundCategory.BLOCKS, .6f, .85f + .12f * (next - FALLING));
        } else {
            world.playSound(null, pos, SoundEvents.BLOCK_GRAVEL_HIT, SoundCategory.BLOCKS, .75f, next == COARSE ? .85f : 1.3f);
            if (next == READY) Winnower.catchFines(world, pos.down(), player);
        }
    }

    @Override protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState next, boolean moved) {
        if (!next.isOf(this) && !world.isClient) {
            int stage = state.get(STAGE);
            if (finished(stage)) dropStack(world, pos, ItemInit.PEBBLE.getDefaultStack());
            else if (stage != 0) dropStack(world, pos, new ItemStack(ItemInit.ASH, Math.min(stage, BATCH)));
        }
        super.onStateReplaced(state, world, pos, next, moved);
    }
}
