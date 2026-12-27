package net.thenotfish.alkimicraft.blocks;

import net.minecraft.block.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;

public class SeaBuckthorn extends PlantBlock implements Fertilizable {
    @Override
    protected com.mojang.serialization.MapCodec<SeaBuckthorn> getCodec() {
        return createCodec(SeaBuckthorn::new);
    }

    // Ages 3 and 4 share the full branch sprite. Fruit appears at 5.
    private static final int BRANCHED = 3;
    private static final Vec3d BRANCH_DRAG = new Vec3d(.8, .75, .8);
    public static final int MAX_AGE = 5;
    public static final IntProperty AGE;

    public SeaBuckthorn(AbstractBlock.Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState().with(AGE, 0));
    }

    public ItemStack getPickStack(BlockView world, BlockPos pos, BlockState state) {
        return new ItemStack(ItemInit.SEA_BUCKTHORN_FRUITS);
    }

    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return PlantOutlines.BUCKTHORN[state.get(AGE)];
    }

    public boolean hasRandomTicks(BlockState state) {
        return state.get(AGE) < MAX_AGE;
    }

    public void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (!PlantVitality.canGrow(world, pos, state)) return;
        int i = state.get(AGE);
        if (i < MAX_AGE && random.nextInt(5) == 0 && world.getBaseLightLevel(pos.up(), 0) >= 9) {
            world.setBlockState(pos, state.with(AGE, i + 1), Block.NOTIFY_LISTENERS);
        }

    }

    @Override
    public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity) {
        int age = state.get(AGE);
        if (age < BRANCHED || !(entity instanceof LivingEntity)
                || entity.getType() == EntityType.FOX || entity.getType() == EntityType.BEE
                || !PlantOutlines.BUCKTHORN[age].getBoundingBox().offset(pos).intersects(entity.getBoundingBox())) return;
        entity.slowMovement(state, BRANCH_DRAG);
        if (!world.isClient && (Math.abs(entity.getX() - entity.lastRenderX) >= .003
                || Math.abs(entity.getZ() - entity.lastRenderZ) >= .003))
            entity.damage(world.getDamageSources().sweetBerryBush(), 1f);
    }

    public ItemActionResult onUseWithItem(net.minecraft.item.ItemStack heldStack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        int i = state.get(AGE);
        boolean bl = i == MAX_AGE;
        if (!bl && player.getStackInHand(hand).isOf(Items.BONE_MEAL)) {
            return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        } else if (bl) {
            int j = 1 + world.random.nextInt(2);
            dropStack(world, pos, new ItemStack(ItemInit.SEA_BUCKTHORN_FRUITS, j + (bl ? 1 : 0)));
            world.playSound(null, pos, SoundEvents.BLOCK_SWEET_BERRY_BUSH_PICK_BERRIES, SoundCategory.BLOCKS, 1.0F, 0.8F + world.random.nextFloat() * 0.4F);
            world.setBlockState(pos, state.with(AGE, i-1), Block.NOTIFY_LISTENERS);
            return ItemActionResult.success(world.isClient);
        } else {
            return super.onUseWithItem(heldStack, state, world, pos, player, hand, hit);
        }
    }

    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(AGE, PlantVitality.STRESS);
    }

    public boolean isFertilizable(net.minecraft.world.WorldView world, BlockPos pos, BlockState state) {
        return state.get(AGE) < 5;
    }

    public boolean canGrow(World world, Random random, BlockPos pos, BlockState state) {
        return true;
    }

    public void grow(ServerWorld world, Random random, BlockPos pos, BlockState state) {
        if (!PlantVitality.canGrow(world, pos, state)) return;
        int i = Math.min(5, state.get(AGE) + 1);
        world.setBlockState(pos, state.with(AGE, i), Block.NOTIFY_LISTENERS);
    }

    @Override
    protected boolean canPlantOnTop(BlockState floor, BlockView world, BlockPos pos) {
        return floor.isOf(BlockInit.LOAMY_SAND) || floor.isOf(Blocks.SAND);
    }

    static {
        AGE = Properties.AGE_5;
    }
}
