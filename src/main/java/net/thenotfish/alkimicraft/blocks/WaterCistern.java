package net.thenotfish.alkimicraft.blocks;

import com.mojang.serialization.MapCodec;
import java.util.ArrayDeque;
import java.util.HashSet;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsage;
import net.minecraft.item.Items;
import net.minecraft.potion.Potions;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.function.BooleanBiFunction;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.items.DewBowl;
import net.thenotfish.alkimicraft.world.LoadedChunks;

import static net.minecraft.state.property.Properties.OPEN;

/** One level is a bottle, as in the existing wooden barrel. Only an open gate releases water. */
public final class WaterCistern extends Block {
    private static final int CAPACITY = 12;
    private static final int PER_LEVEL = 24;
    private static final int MAX_SEGMENTS = 16;
    public static final IntProperty LEVEL = IntProperty.of("level", 0, CAPACITY);
    private static final MapCodec<WaterCistern> CODEC = createCodec(WaterCistern::new);
    private static final VoxelShape SHAPE = VoxelShapes.combineAndSimplify(
            createCuboidShape(1, 0, 1, 15, 16, 15), createCuboidShape(3, 2, 3, 13, 16, 13), BooleanBiFunction.ONLY_FIRST);

    public WaterCistern(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(LEVEL, 0).with(OPEN, false));
    }

    @Override protected MapCodec<WaterCistern> getCodec() { return CODEC; }
    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) { builder.add(LEVEL, OPEN); }
    @Override protected boolean hasComparatorOutput(BlockState state) { return true; }
    @Override protected int getComparatorOutput(BlockState state, World world, BlockPos pos) { return state.get(LEVEL); }
    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return SHAPE;
    }
    @Override public BlockState getPlacementState(ItemPlacementContext ctx) {
        return ctx.getWorld().getFluidState(ctx.getBlockPos()).isEmpty() ? getDefaultState() : null;
    }

    private static boolean allowed(World world, BlockPos pos, PlayerEntity player, BlockState state) {
        return !player.isSpectator() && player.canModifyBlocks() && world.canPlayerModifyAt(player, pos)
                && world.getBlockState(pos) == state;
    }

    @Override protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!player.getMainHandStack().isEmpty() || !player.getOffHandStack().isEmpty()) return ActionResult.PASS;
        if (world instanceof ServerWorld server && !player.isSneaking() && allowed(world, pos, player, state)) {
            var next = state.cycle(OPEN);
            if (world.setBlockState(pos, next)) {
                world.playSound(null, pos, next.get(OPEN) ? SoundEvents.BLOCK_FENCE_GATE_OPEN
                        : SoundEvents.BLOCK_FENCE_GATE_CLOSE, SoundCategory.BLOCKS, .75f, 1f);
                scheduledTick(next, server, pos, world.random);
            }
        }
        return ActionResult.success(world.isClient);
    }

    private static ItemActionResult reject(World world) {
        // Consume the click so a rejected bucket cannot spill onto an adjacent block.
        return ItemActionResult.success(world.isClient);
    }

    @Override protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
        int change;
        ItemStack result;
        if (stack.isOf(Items.WATER_BUCKET) || stack.isOf(ItemInit.WATER_WOODEN_BUCKET)) {
            change = 3;
            result = (stack.isOf(Items.WATER_BUCKET) ? Items.BUCKET : ItemInit.WOODEN_BUCKET).getDefaultStack();
        } else if (stack.isOf(Items.BUCKET) || stack.isOf(ItemInit.WOODEN_BUCKET)) {
            change = -3;
            result = (stack.isOf(Items.BUCKET) ? Items.WATER_BUCKET : ItemInit.WATER_WOODEN_BUCKET).getDefaultStack();
        } else if (stack.isOf(Items.GLASS_BOTTLE)) {
            change = -1;
            result = PotionContentsComponent.createStack(Items.POTION, Potions.WATER);
        } else if (stack.isOf(Items.POTION) && stack.getOrDefault(DataComponentTypes.POTION_CONTENTS,
                PotionContentsComponent.DEFAULT).matches(Potions.WATER)) {
            change = 1;
            result = Items.GLASS_BOTTLE.getDefaultStack();
        } else if (stack.isOf(ItemInit.DEWDROP)) {
            if (stack.getCount() < 4) return reject(world);
            change = 3;
            result = ItemStack.EMPTY;
        } else if (DewBowl.filled(stack) || stack.isOf(ItemInit.SEWAGE_WOODEN_BUCKET)
                || stack.isOf(ItemInit.TOXIC_SEWAGE_BUCKET) || stack.isOf(Items.POTION))
            return reject(world);
        else return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        if (!allowed(world, pos, player, state)) return ItemActionResult.FAIL;
        int level = state.get(LEVEL) + change;
        if (level < 0 || level > CAPACITY) return reject(world);
        var next = state.with(LEVEL, level);
        if (world instanceof ServerWorld server && world.setBlockState(pos, next)) {
            if (result.isEmpty()) stack.decrementUnlessCreative(4, player);
            else player.setStackInHand(hand, ItemUsage.exchangeStack(stack, player, result));
            world.playSound(null, pos, switch (change) {
                case -1 -> SoundEvents.ITEM_BOTTLE_FILL;
                case 1 -> SoundEvents.ITEM_BOTTLE_EMPTY;
                case -3 -> SoundEvents.ITEM_BUCKET_FILL;
                default -> SoundEvents.ITEM_BUCKET_EMPTY;
            }, SoundCategory.BLOCKS, .85f, 1);
            world.emitGameEvent(player, change > 0 ? GameEvent.FLUID_PLACE : GameEvent.FLUID_PICKUP, pos);
            if (next.get(OPEN) && change > 0) scheduledTick(next, server, pos, world.random);
        }
        return ItemActionResult.success(world.isClient);
    }

    @Override protected void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState old, boolean notify) {
        if (!world.isClient && state.get(OPEN)) world.scheduleBlockTick(pos, this, 1);
    }

    @Override public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (!state.get(OPEN) || state.get(LEVEL) == 0 || world.getBlockState(pos) != state) return;
        int spent = supply(world, pos, state.get(LEVEL) * PER_LEVEL);
        int remaining = state.get(LEVEL) - Math.ceilDiv(spent, PER_LEVEL);
        if (spent > 0) {
            world.setBlockState(pos, state.with(LEVEL, remaining));
            world.playSound(null, pos, SoundEvents.BLOCK_WATER_AMBIENT, SoundCategory.BLOCKS, .8f, 1.1f);
        }
        if (remaining > 0) world.scheduleBlockTick(pos, this, 100);
    }

    // Breadth first, nearest branches first. A wet reach conducts the next delivery
    // without charging twice. Check actual blocks so water cannot climb a return lip.
    private static int supply(ServerWorld world, BlockPos source, int budget) {
        var queue = new ArrayDeque<BlockPos>();
        var seen = new HashSet<BlockPos>();
        for (var side : Direction.Type.HORIZONTAL) queue.add(source.offset(side));
        int spent = 0, count = 0;
        while (!queue.isEmpty() && count < MAX_SEGMENTS && spent < budget) {
            var pos = queue.removeFirst();
            if (!seen.add(pos) || !LoadedChunks.contains(world, pos)) continue;
            var state = world.getBlockState(pos);
            if (!(state.getBlock() instanceof IrrigationChannel channel)) continue;
            count++;
            if (!IrrigationChannel.isWet(state)) {
                if (spent + channel.cost > budget || !channel.fill(world, pos, state)) continue;
                spent += channel.cost;
            }
            for (var side : Direction.Type.HORIZONTAL) {
                var next = pos.offset(side);
                if (!LoadedChunks.contains(world, next)) continue;
                if (world.isAir(next)) next = next.down();
                queue.addLast(next);
            }
        }
        return spent;
    }
}
