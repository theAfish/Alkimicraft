package net.thenotfish.alkimicraft.glass;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.*;
import net.thenotfish.alkimicraft.items.DewBowl;
import net.thenotfish.alkimicraft.world.LoadedChunks;

import static net.thenotfish.alkimicraft.glass.Glassworks.*;

/** One press vessel per charge. The neck reaches a receiver one block lower. */
final class Retort extends HorizontalFacingBlock {
    private static final MapCodec<Retort> CODEC = createCodec(Retort::new);
    private static final IntProperty STAGE = IntProperty.of("stage", 0, 2);
    private static final IntProperty TIME = IntProperty.of("elapsed", 0, 19);
    private static final VoxelShape[] SHAPES = new VoxelShape[4];
    static {
        for (var d : Direction.Type.HORIZONTAL) {
            SHAPES[d.getHorizontal()] = VoxelShapes.union(
                    box(d,3.5,0,6,12.5,7,15), box(d,4.75,7,7.25,11.25,9,13.75),
                    box(d,6.4,9,6,9.6,15,12),
                    box(d,6.75,11,2,9.25,14,6), box(d,7,8,0,9,12,2));
        }
    }

    private static VoxelShape box(Direction dir, double x, double y, double z, double u, double v, double w) {
        return switch (dir) {
            case WEST -> createCuboidShape(z,y,x,w,v,u);
            case EAST -> createCuboidShape(16-w,y,x,16-z,v,u);
            case SOUTH -> createCuboidShape(x,y,16-w,u,v,16-z);
            default -> createCuboidShape(x,y,z,u,v,w);
        };
    }

    Retort(Settings settings) { super(settings); }
    @Override protected MapCodec<Retort> getCodec() { return CODEC; }
    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> b) { b.add(FACING, STAGE, TIME); }
    @Override public BlockState getPlacementState(ItemPlacementContext ctx) {
        return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
    }
    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return SHAPES[state.get(FACING).getHorizontal()];
    }
    @Override protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        return Block.sideCoversSmallSquare(world,pos.down(),Direction.UP);
    }
    @Override protected BlockState getStateForNeighborUpdate(BlockState state, Direction d, BlockState other,
            WorldAccess world, BlockPos pos, BlockPos neighbor) {
        return d == Direction.DOWN && !state.canPlaceAt(world,pos) ? Blocks.AIR.getDefaultState() : state;
    }

    @Override protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!DewBowl.accepts(stack)) return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        boolean filling = state.get(STAGE) == 0;
        if (!player.canModifyBlocks() || !world.canPlayerModifyAt(player,pos) || world.getBlockState(pos) != state
                || (filling ? DewBowl.amount(stack) != DewBowl.CAPACITY : DewBowl.filled(stack))) return ItemActionResult.FAIL;
        if (!world.isClient && world.setBlockState(pos,state.with(STAGE,filling ? 1 : 0).with(TIME,0))) {
            var vessel = DewBowl.withAmount(stack,filling ? 0 : DewBowl.CAPACITY);
            player.setStackInHand(hand, ItemUsage.exchangeStack(stack,player,vessel));
            if (filling) world.scheduleBlockTick(pos,this,20);
            world.playSound(null,pos,SoundEvents.ITEM_BOTTLE_EMPTY, SoundCategory.BLOCKS,.6f,1);
        }
        return ItemActionResult.success(world.isClient);
    }

    @Override protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!player.getMainHandStack().isEmpty() || !player.getOffHandStack().isEmpty()
                || !player.canModifyBlocks() || !world.canPlayerModifyAt(player,pos)) return ActionResult.PASS;
        if (!world.isClient) world.setBlockState(pos, state.rotate(BlockRotation.CLOCKWISE_90)
                .with(STAGE, Math.min(1,state.get(STAGE))));
        return ActionResult.success(world.isClient);
    }

    @Override protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (state.get(STAGE) == 0) return;
        var facing = state.get(FACING);
        var outlet = pos.offset(facing);
        var to = outlet.down();
        if (!LoadedChunks.contains(world,to) || !SandBath.hot(world,pos) || !world.isAir(outlet)
                || !world.getBlockState(to).isOf(ROUND_FLASK)) {
            if (state.get(STAGE) != 1) world.setBlockState(pos,state.with(STAGE,1),NOTIFY_LISTENERS);
            world.scheduleBlockTick(pos,this,40);
            return;
        }
        int elapsed = state.get(TIME);
        if (elapsed == 19) {
            if (world.setBlockState(to, DISTILLED_FLASK.getStateWithProperties(world.getBlockState(to)))) {
                world.setBlockState(pos, state.with(STAGE,0).with(TIME,0));
                world.playSound(null,to,SoundEvents.ITEM_BOTTLE_FILL,SoundCategory.BLOCKS,.6f,1.3f);
                return;
            }
        } else {
            world.setBlockState(pos,state.with(STAGE,2).with(TIME,elapsed+1), NOTIFY_LISTENERS);
            var tip = Vec3d.ofBottomCenter(pos).offset(facing,.925).add(0,.2,0);
            world.spawnParticles(ParticleTypes.FALLING_WATER,tip.x,tip.y,tip.z,0,
                    facing.getOffsetX(),-1.0,facing.getOffsetZ(),.016);
            if (elapsed % 4 == 0) world.playSound(null,pos,SoundEvents.BLOCK_BUBBLE_COLUMN_BUBBLE_POP,
                    SoundCategory.BLOCKS,.25f,1.4f);
        }
        world.scheduleBlockTick(pos,this,20);
    }
}
