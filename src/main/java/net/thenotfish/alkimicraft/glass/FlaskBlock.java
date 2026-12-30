package net.thenotfish.alkimicraft.glass;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemUsage;
import net.minecraft.item.Items;
import net.minecraft.potion.Potions;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.state.StateManager;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.Properties;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.*;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;

import static net.thenotfish.alkimicraft.glass.Glassworks.*;

/** A flask only checks for light when placed, filled or when the neighbouring flower changes. */
final class FlaskBlock extends Block {
    private static final MapCodec<FlaskBlock> CODEC = createCodec(FlaskBlock::new);
    private static final VoxelShape BODY = VoxelShapes.union(
            createCuboidShape(4, 0, 4, 12, 6, 12),
            createCuboidShape(5, 6, 5, 11, 7, 11),
            createCuboidShape(6, 7, 6, 10, 8, 10),
            createCuboidShape(6.8, 8, 6.8, 9.2, 10.7, 9.2),
            createCuboidShape(6.25, 10.7, 6.25, 9.75, 11.9, 9.75));
    private static final VoxelShape STOPPERED = VoxelShapes.union(BODY,
            createCuboidShape(6.9, 11.9, 6.9, 9.1, 13, 9.1));

    FlaskBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(Properties.HORIZONTAL_AXIS, Direction.Axis.X));
    }
    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> b) { b.add(Properties.HORIZONTAL_AXIS); }
    @Override public BlockState getPlacementState(ItemPlacementContext ctx) {
        return getDefaultState().with(Properties.HORIZONTAL_AXIS, ctx.getHorizontalPlayerFacing().rotateYClockwise().getAxis());
    }
    @Override protected BlockState rotate(BlockState state, BlockRotation rotation) {
        return rotation == BlockRotation.CLOCKWISE_90 || rotation == BlockRotation.COUNTERCLOCKWISE_90
                ? state.cycle(Properties.HORIZONTAL_AXIS) : state;
    }
    @Override protected MapCodec<FlaskBlock> getCodec() { return CODEC; }
    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView w, BlockPos pos, ShapeContext ctx) {
        return this == ROUND_FLASK ? BODY : STOPPERED;
    }
    @Override protected boolean canPlaceAt(BlockState state, WorldView w, BlockPos pos) {
        return Block.sideCoversSmallSquare(w, pos.down(), Direction.UP);
    }

    @Override protected void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState old, boolean notify) {
        if (this == DEW_FLASK && !world.isClient) world.scheduleBlockTick(pos, this, 60);
    }

    @Override protected BlockState getStateForNeighborUpdate(BlockState state, Direction dir, BlockState neighbor,
            WorldAccess world, BlockPos pos, BlockPos other) {
        if (dir == Direction.DOWN && !state.canPlaceAt(world, pos)) return Blocks.AIR.getDefaultState();
        if (this == DEW_FLASK && !world.isClient() && neighbor.isOf(BlockInit.SNOW_LANTERN_PLANT)
                && neighbor.get(Properties.LIT)) world.scheduleBlockTick(pos, this, 60);
        return state;
    }

    @Override protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (this != DEW_FLASK) return;
        for (var dir : Direction.Type.HORIZONTAL) {
            var flower = world.getBlockState(pos.offset(dir));
            if (!flower.isOf(BlockInit.SNOW_LANTERN_PLANT) || !flower.get(Properties.LIT)) continue;
            if (world.setBlockState(pos, GLOW_FLASK.getStateWithProperties(state))) {
                world.spawnParticles(ParticleTypes.END_ROD, pos.getX() + .5, pos.getY() + .65, pos.getZ() + .5,
                        9, .12, .13, .12, .016);
                world.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, .8f, 1.12f);
            }
            return;
        }
    }

    @Override protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
        boolean draw = this == DISTILLED_FLASK && stack.isOf(Items.GLASS_BOTTLE);
        if (!draw && (this != ROUND_FLASK || !stack.isOf(ItemInit.DEWDROP)))
            return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!player.canModifyBlocks() || !world.canPlayerModifyAt(player, pos)
                || world.getBlockState(pos) != state) return ItemActionResult.FAIL;
        if (!world.isClient && world.setBlockState(pos, (draw ? ROUND_FLASK : DEW_FLASK).getStateWithProperties(state))) {
            if (draw) player.setStackInHand(hand, ItemUsage.exchangeStack(stack, player,
                    PotionContentsComponent.createStack(Items.POTION, Potions.WATER)));
            else stack.decrementUnlessCreative(1, player);
            world.playSound(null, pos, SoundEvents.ITEM_BOTTLE_FILL, SoundCategory.BLOCKS, .65f, 1.25f);
        }
        return ItemActionResult.success(world.isClient);
    }

    @Override protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!player.getMainHandStack().isEmpty() || !player.getOffHandStack().isEmpty() || !player.canModifyBlocks()
                || !world.canPlayerModifyAt(player, pos) || world.getBlockState(pos) != state) return ActionResult.PASS;
        if (!world.isClient) {
            if (player.isSneaking() && this == GLOW_FLASK) {
                if (world.setBlockState(pos, ROUND_FLASK.getStateWithProperties(state))) {
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 2400, 0));
                    world.playSound(null, pos, SoundEvents.ITEM_BOTTLE_EMPTY, SoundCategory.BLOCKS, .75f, 1.25f);
                }
            } else if (world.removeBlock(pos, false)) player.getInventory().offerOrDrop(new ItemStack(this));
        }
        return ActionResult.success(world.isClient);
    }

    @Override public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (this == GLOW_FLASK && random.nextInt(6) == 0) world.addParticle(ParticleTypes.END_ROD,
                pos.getX() + .5, pos.getY() + .78, pos.getZ() + .5, 0, .008, 0);
    }
}
