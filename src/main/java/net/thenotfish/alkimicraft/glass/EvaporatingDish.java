package net.thenotfish.alkimicraft.glass;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.potion.Potions;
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
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.*;
import net.thenotfish.alkimicraft.init.ItemInit;

import static net.thenotfish.alkimicraft.glass.Glassworks.POTASH;

final class EvaporatingDish extends Block {
    private static final MapCodec<EvaporatingDish> CODEC = createCodec(EvaporatingDish::new);
    private static final IntProperty STAGE = IntProperty.of("stage",0,3);
    private static final IntProperty TIME = IntProperty.of("elapsed",0,11);
    private static final VoxelShape SHAPE = VoxelShapes.union(createCuboidShape(3,0,3,13,1,13),
            createCuboidShape(2,1,2,14,4,14));
    EvaporatingDish(Settings settings) { super(settings); }
    @Override protected MapCodec<EvaporatingDish> getCodec() { return CODEC; }
    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> b) { b.add(STAGE,TIME); }
    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView w, BlockPos pos, ShapeContext ctx) {
        return SHAPE;
    }
    @Override protected boolean canPlaceAt(BlockState state, WorldView w, BlockPos pos) {
        return Block.sideCoversSmallSquare(w,pos.down(),Direction.UP);
    }
    @Override protected BlockState getStateForNeighborUpdate(BlockState state, Direction dir, BlockState neighbor,
            WorldAccess world, BlockPos pos, BlockPos other) {
        return dir == Direction.DOWN && !state.canPlaceAt(world,pos) ? Blocks.AIR.getDefaultState() : state;
    }

    @Override protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
        int stage = state.get(STAGE);
        boolean water = stack.isOf(Items.POTION) && stack.getOrDefault(DataComponentTypes.POTION_CONTENTS,
                PotionContentsComponent.DEFAULT).matches(Potions.WATER);
        if (!(stage == 0 && stack.isOf(ItemInit.PLANT_ASH) || stage == 1 && water))
            return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!player.canModifyBlocks() || !world.canPlayerModifyAt(player,pos) || world.getBlockState(pos) != state)
            return ItemActionResult.FAIL;
        if (!world.isClient && world.setBlockState(pos,state.with(STAGE,stage+1))) {
            if (water) {
                player.setStackInHand(hand,ItemUsage.exchangeStack(stack,player,new ItemStack(Items.GLASS_BOTTLE)));
                world.scheduleBlockTick(pos,this,20);
            } else stack.decrementUnlessCreative(1,player);
            world.playSound(null,pos,water ? SoundEvents.ITEM_BOTTLE_EMPTY : SoundEvents.BLOCK_SAND_PLACE,
                    SoundCategory.BLOCKS,.55f,1);
        }
        return ItemActionResult.success(world.isClient);
    }

    @Override protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (state.get(STAGE) != 2) return;
        if (SandBath.hot(world,pos) && world.isAir(pos.up())) {
            world.spawnParticles(ParticleTypes.CLOUD,pos.getX()+.5,pos.getY()+.26,pos.getZ()+.5,0,0,1,0,.025);
            if (state.get(TIME) == 11) {
                world.setBlockState(pos,state.with(STAGE,3).with(TIME,0));
                world.playSound(null,pos,SoundEvents.BLOCK_CALCITE_HIT,SoundCategory.BLOCKS,.6f,1.35f);
                return;
            }
            world.setBlockState(pos,state.cycle(TIME),NOTIFY_LISTENERS);
        }
        world.scheduleBlockTick(pos,this,20);
    }

    private static ItemStack content(BlockState state) {
        return (state.get(STAGE) == 3 ? POTASH : ItemInit.PLANT_ASH).getDefaultStack();
    }

    @Override protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (state.get(STAGE) == 0 || state.get(STAGE) == 2 || !player.getMainHandStack().isEmpty()
                || !player.getOffHandStack().isEmpty() || !player.canModifyBlocks() || !world.canPlayerModifyAt(player,pos)
                || world.getBlockState(pos) != state) return ActionResult.PASS;
        if (!world.isClient && world.setBlockState(pos,state.with(STAGE,0))) player.getInventory().offerOrDrop(content(state));
        return ActionResult.success(world.isClient);
    }
    @Override protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState next, boolean moved) {
        if (!next.isOf(this) && !world.isClient && state.get(STAGE)>0) dropStack(world,pos,content(state));
        super.onStateReplaced(state,world,pos,next,moved);
    }
}
