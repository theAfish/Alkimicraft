package net.thenotfish.alkimicraft.glass;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

import static net.minecraft.state.property.Properties.HORIZONTAL_AXIS;

/** One ingot rests in the swage from first heat to the closing blow. */
public final class StoneAnvil extends Block {
    private static final MapCodec<StoneAnvil> CODEC = createCodec(StoneAnvil::new);
    public static final int FINISHED = 4;
    public static final IntProperty STAGE = IntProperty.of("stage", 0, FINISHED);
    private static final VoxelShape BASE = createCuboidShape(2, 0, 2, 14, 8, 14);
    private static final VoxelShape X_SHAPE = VoxelShapes.union(BASE, createCuboidShape(0, 8, 2, 16, 13, 14));
    private static final VoxelShape Z_SHAPE = VoxelShapes.union(BASE, createCuboidShape(2, 8, 0, 14, 13, 16));

    public StoneAnvil(Settings settings) {
        super(settings.nonOpaque().pistonBehavior(PistonBehavior.BLOCK));
        setDefaultState(getDefaultState().with(HORIZONTAL_AXIS, Direction.Axis.X).with(STAGE, 0));
    }

    @Override protected MapCodec<StoneAnvil> getCodec() { return CODEC; }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(STAGE, HORIZONTAL_AXIS);
    }

    @Override public BlockState getPlacementState(ItemPlacementContext ctx) {
        return getDefaultState().with(HORIZONTAL_AXIS, ctx.getHorizontalPlayerFacing().rotateYClockwise().getAxis());
    }

    @Override protected BlockState rotate(BlockState state, BlockRotation rotation) {
        return switch (rotation) {
            case CLOCKWISE_90, COUNTERCLOCKWISE_90 -> state.cycle(HORIZONTAL_AXIS);
            default -> state;
        };
    }

    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return state.get(HORIZONTAL_AXIS) == Direction.Axis.X ? X_SHAPE : Z_SHAPE;
    }

    private static boolean allowed(BlockState state, World world, BlockPos pos, PlayerEntity player) {
        return !player.isSpectator() && player.canModifyBlocks() && world.getWorldBorder().contains(pos)
                && world.canPlayerModifyAt(player, pos) && world.getBlockState(pos) == state;
    }

    @Override protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
        int stage = state.get(STAGE);
        if (stage == FINISHED || !stack.isOf(stage == 0 ? Glassworks.HOT_IRON : Glassworks.STONE_HAMMER))
            return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!allowed(state, world, pos, player) || (stage == 0 && !Glassworks.isHot(world, stack)))
            return ItemActionResult.FAIL;
        if (world instanceof ServerWorld server && world.setBlockState(pos, state.with(STAGE, stage + 1), NOTIFY_LISTENERS)) {
            if (stage == 0) {
                stack.decrementUnlessCreative(1, player);
                server.playSound(null, pos, SoundEvents.BLOCK_METAL_PLACE, SoundCategory.BLOCKS, .6f, .7f);
            } else {
                stack.damage(1, player, LivingEntity.getSlotForHand(hand));
                server.playSound(null, pos, SoundEvents.BLOCK_SMITHING_TABLE_USE, SoundCategory.BLOCKS, .55f, .85f + stage * .14f);
                server.spawnParticles(ParticleTypes.CRIT, pos.getX() + .5, pos.getY() + .94, pos.getZ() + .5,
                        6 - stage, .12, .03, .12, .09);
            }
        }
        return ItemActionResult.success(world.isClient);
    }

    private static ItemStack contents(int stage) {
        return (stage == FINISHED ? Glassworks.IRON_BLOWPIPE : Items.IRON_INGOT).getDefaultStack();
    }

    @Override protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        int stage = state.get(STAGE);
        // Holding use after loading the billet must not immediately take it back.
        if (stage == 0 || (stage < FINISHED && !player.isSneaking()) || !player.getMainHandStack().isEmpty()
                || !player.getOffHandStack().isEmpty() || !allowed(state, world, pos, player)) return ActionResult.PASS;
        if (!world.isClient && world.setBlockState(pos, state.with(STAGE, 0), NOTIFY_LISTENERS)) {
            player.getInventory().offerOrDrop(contents(stage));
            world.playSound(null, pos, SoundEvents.BLOCK_METAL_HIT, SoundCategory.BLOCKS, .45f, 1.3f);
        }
        return ActionResult.success(world.isClient);
    }

    @Override protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState next, boolean moved) {
        if (!world.isClient && !next.isOf(this) && state.get(STAGE) > 0) dropStack(world, pos, contents(state.get(STAGE)));
        super.onStateReplaced(state, world, pos, next, moved);
    }
}
