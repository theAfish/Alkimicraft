package net.thenotfish.alkimicraft.glass;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

public final class GlassKiln extends HorizontalFacingBlock implements BlockEntityProvider {
    public static final IntProperty STAGE = IntProperty.of("stage", 0, 4);
    private static final MapCodec<GlassKiln> CODEC = createCodec(GlassKiln::new);

    GlassKiln(Settings settings) { super(settings); }
    @Override protected MapCodec<GlassKiln> getCodec() { return CODEC; }
    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) { return new KilnEntity(pos, state); }
    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) { builder.add(FACING, STAGE); }
    @Override public BlockState getPlacementState(ItemPlacementContext ctx) {
        return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
    }

    @Override protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!KilnEntity.accepts(stack)) return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!player.canModifyBlocks() || !world.canPlayerModifyAt(player, pos)) return ItemActionResult.FAIL;
        if (world instanceof ServerWorld server && world.getBlockEntity(pos) instanceof KilnEntity kiln)
            kiln.use(server, stack, player, hand);
        return ItemActionResult.success(world.isClient);
    }

    @Override protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player,
                                           BlockHitResult hit) {
        if (!player.getMainHandStack().isEmpty() || !player.getOffHandStack().isEmpty()) return ActionResult.PASS;
        if (world instanceof ServerWorld server && world.getBlockEntity(pos) instanceof KilnEntity kiln) {
            if (player.isSneaking()) kiln.inspect(server, player);
            else if (player.canModifyBlocks() && world.canPlayerModifyAt(player, pos)) kiln.unload(server, player);
        }
        return ActionResult.success(world.isClient);
    }

    @Override protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (world.getBlockEntity(pos) instanceof KilnEntity kiln) kiln.fire(world);
    }

    @Override protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState next, boolean moved) {
        if (!next.isOf(this) && world instanceof ServerWorld server && world.getBlockEntity(pos) instanceof KilnEntity kiln)
            kiln.spill(server);
        super.onStateReplaced(state, world, pos, next, moved);
    }

    @Override public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (state.get(STAGE) < 2) return;
        var dir = state.get(FACING);
        var lip = pos.toCenterPos().offset(dir, .49).add(0, -.16, 0)
                .offset(dir.rotateYClockwise(), random.nextDouble() * .35 - .175);
        if (random.nextInt(4) == 0) world.addParticle(ParticleTypes.SMALL_FLAME,
                lip.x, lip.y, lip.z, 0, .018, 0);
        if (random.nextInt(9) == 0) world.playSound(lip.x, lip.y, lip.z, SoundEvents.BLOCK_FURNACE_FIRE_CRACKLE,
                SoundCategory.BLOCKS, .6f, .8f + random.nextFloat() * .25f, false);
    }
}
