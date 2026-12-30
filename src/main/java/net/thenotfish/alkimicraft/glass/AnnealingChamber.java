package net.thenotfish.alkimicraft.glass;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.thenotfish.alkimicraft.world.LoadedChunks;

import static net.thenotfish.alkimicraft.glass.GlassKiln.STAGE;
import static net.thenotfish.alkimicraft.glass.Glassworks.*;

public final class AnnealingChamber extends HorizontalFacingBlock {
    private static final MapCodec<AnnealingChamber> CODEC = createCodec(AnnealingChamber::new);
    AnnealingChamber(Settings settings) { super(settings); }
    @Override protected MapCodec<AnnealingChamber> getCodec() { return CODEC; }
    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) { builder.add(FACING, STAGE); }
    @Override public BlockState getPlacementState(ItemPlacementContext ctx) {
        return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
    }

    private boolean warm(World world, BlockPos pos, Direction front) {
        var side = front.rotateYClockwise();
        for (var mouth : new BlockPos[]{pos.offset(side), pos.offset(side.getOpposite())}) {
            if (!LoadedChunks.contains(world, mouth)) continue;
            var state = world.getBlockState(mouth);
            if (state.isOf(GLASS_KILN) && state.get(FACING) == front && state.get(STAGE) >= 3
                    && KilnStructure.inspect(world, mouth, front) == KilnStructure.Form.VAULTED) return true;
        }
        return false;
    }

    @Override protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof Blowpipe)) return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!player.canModifyBlocks() || !world.canPlayerModifyAt(player, pos) || world.getBlockState(pos) != state
                || state.get(STAGE) != 0 || Blowpipe.stage(stack) != 3) return ItemActionResult.FAIL;
        if (world instanceof ServerWorld server) {
            if (!isHot(world, stack) || !warm(world, pos, state.get(FACING))) return ItemActionResult.FAIL;
            boolean large = stack.isOf(IRON_BLOWPIPE);
            if (!world.setBlockState(pos, state.with(STAGE, large ? 3 : 1), NOTIFY_LISTENERS)) return ItemActionResult.FAIL;
            Blowpipe.setStage(stack, world, 0);
            stack.damage(1, player, LivingEntity.getSlotForHand(hand));
            server.scheduleBlockTick(pos, this, large ? 360 : 240);
            server.playSound(null, pos, SoundEvents.BLOCK_DECORATED_POT_PLACE, SoundCategory.BLOCKS, .6f, .85f);
        }
        return ItemActionResult.success(world.isClient);
    }

    @Override protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (state.get(STAGE) % 2 == 0) return;
        world.setBlockState(pos, state.cycle(STAGE), NOTIFY_LISTENERS);
        world.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, .6f, 1.2f);
    }

    private static ItemStack output(int stage) {
        if (stage % 2 == 1) return GLASS_BATCH.getDefaultStack();
        return new ItemStack(stage == 4 ? ROUND_FLASK.asItem() : Items.GLASS_BOTTLE);
    }

    @Override protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player,
                                           BlockHitResult hit) {
        int stage = state.get(STAGE);
        if (stage == 0 || stage % 2 == 1 || !player.getMainHandStack().isEmpty() || !player.getOffHandStack().isEmpty()
                || !player.canModifyBlocks() || !world.canPlayerModifyAt(player, pos) || world.getBlockState(pos) != state)
            return ActionResult.PASS;
        if (!world.isClient && world.setBlockState(pos, state.with(STAGE, 0), NOTIFY_LISTENERS)) {
            player.getInventory().offerOrDrop(output(stage));
            world.playSound(null, pos, SoundEvents.BLOCK_GLASS_PLACE, SoundCategory.BLOCKS, .5f, 1.25f);
        }
        return ActionResult.success(world.isClient);
    }

    @Override protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState next, boolean moved) {
        if (!next.isOf(this) && !world.isClient && state.get(STAGE) > 0) dropStack(world, pos, output(state.get(STAGE)));
        super.onStateReplaced(state, world, pos, next, moved);
    }
}
