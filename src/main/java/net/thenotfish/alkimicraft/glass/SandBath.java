package net.thenotfish.alkimicraft.glass;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

import static net.minecraft.state.property.Properties.LIT;
import static net.thenotfish.alkimicraft.glass.Glassworks.SAND_BATH;

final class SandBath extends Block {
    private static final MapCodec<SandBath> CODEC = createCodec(SandBath::new);
    private static final VoxelShape SHAPE = VoxelShapes.union(createCuboidShape(1,0,1,15,15,15),
            createCuboidShape(0,15,0,16,16,16));

    SandBath(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(LIT,false));
    }

    @Override protected MapCodec<SandBath> getCodec() { return CODEC; }
    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> b) { b.add(LIT); }
    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView w, BlockPos pos, ShapeContext ctx) {
        return SHAPE;
    }

    static boolean hot(World w, BlockPos pos) {
        var heat = w.getBlockState(pos.down());
        return heat.isOf(SAND_BATH) && heat.get(LIT);
    }

    @Override protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!stack.isOf(Items.CHARCOAL)) return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (state.get(LIT) || !player.canModifyBlocks() || !world.canPlayerModifyAt(player,pos)
                || world.getBlockState(pos) != state) return ItemActionResult.FAIL;
        if (!world.isClient && world.setBlockState(pos,state.with(LIT,true))) {
            stack.decrementUnlessCreative(1,player);
            world.scheduleBlockTick(pos,this,1600);
            world.playSound(null,pos,SoundEvents.BLOCK_FIRE_AMBIENT, SoundCategory.BLOCKS,.55f,1.15f);
        }
        return ItemActionResult.success(world.isClient);
    }

    @Override protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (state.get(LIT)) world.setBlockState(pos,state.with(LIT,false));
    }

    @Override public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (state.get(LIT) && random.nextInt(4)==0) world.addParticle(ParticleTypes.SMOKE,
                pos.getX()+.5, pos.getY()+.66, pos.getZ()+.96,0,.018,0);
    }
}
