package net.thenotfish.alkimicraft.blocks;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FluidDrainable;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.FluidInit;
import net.thenotfish.alkimicraft.init.ItemInit;

/** Signed amounts follow the soil convention. A negative volume denotes sewage. */
public final class StandingWaterBlock extends Block implements FluidDrainable {
    private static final MapCodec<StandingWaterBlock> CODEC = createCodec(StandingWaterBlock::new);
    public static final BooleanProperty POLLUTED = BooleanProperty.of("polluted");

    public StandingWaterBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(Properties.LEVEL_1_8, 1).with(POLLUTED, false));
    }

    @Override protected MapCodec<StandingWaterBlock> getCodec() { return CODEC; }
    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(Properties.LEVEL_1_8, POLLUTED);
    }

    public static BlockState state(int signedAmount) {
        if (signedAmount == 0) return Blocks.AIR.getDefaultState();
        return BlockInit.STANDING_WATER.getDefaultState()
                .with(Properties.LEVEL_1_8, Math.abs(signedAmount)).with(POLLUTED, signedAmount < 0);
    }

    public static int amount(BlockState state) {
        if (!(state.getBlock() instanceof StandingWaterBlock)) return 0;
        int level = state.get(Properties.LEVEL_1_8);
        return state.get(POLLUTED) ? -level : level;
    }

    @Override protected FluidState getFluidState(BlockState state) {
        var fluid = state.get(POLLUTED) ? FluidInit.STANDING_SEWAGE : FluidInit.STANDING_WATER;
        return fluid.getDefaultState().with(Properties.LEVEL_1_8, state.get(Properties.LEVEL_1_8));
    }

    @Override protected BlockRenderType getRenderType(BlockState state) { return BlockRenderType.INVISIBLE; }
    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return VoxelShapes.empty();
    }

    @Override protected void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity) {
        if (state.get(POLLUTED) && entity.getBoundingBox().minY < pos.getY() + state.getFluidState().getHeight())
            BlockInit.TOXIC_SEWAGE.getDefaultState().onEntityCollision(world, pos, entity);
    }

    // The default implementation allows a bucket to replace any non-solid block.
    @Override protected boolean canBucketPlace(BlockState state, Fluid fluid) { return false; }

    @Override public ItemStack tryDrainFluid(PlayerEntity player, WorldAccess world, BlockPos pos, BlockState state) {
        int volume = amount(state);
        if (Math.abs(volume) != 8 || world.getBlockState(pos) != state
                || !world.setBlockState(pos, Blocks.AIR.getDefaultState(), NOTIFY_ALL_AND_REDRAW))
            return ItemStack.EMPTY;
        return (volume < 0 ? ItemInit.TOXIC_SEWAGE_BUCKET : Items.WATER_BUCKET).getDefaultStack();
    }

    @Override public Optional<SoundEvent> getBucketFillSound() {
        return Optional.of(SoundEvents.ITEM_BUCKET_FILL);
    }
}
