package net.thenotfish.alkimicraft.blocks;

import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.minecraft.world.WorldView;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.FluidInit;
import net.thenotfish.alkimicraft.utils.Defaults;
import org.jetbrains.annotations.Nullable;

public class BlockReed extends PlantBlock implements Waterloggable {
    @Override
    protected com.mojang.serialization.MapCodec<BlockReed> getCodec() {
        return createCodec(BlockReed::new);
    }

    public static final IntProperty AGE;
    public static final BooleanProperty WATERLOGGED;
    public static final EnumProperty<LoggableFluidsEnum> FLUIDLOGGED;
    protected static final VoxelShape SHAPE;

    public BlockReed(AbstractBlock.Settings settings) {
        super(settings);
        this.setDefaultState(((this.stateManager.getDefaultState()).with(AGE, 0)).with(WATERLOGGED, false));
    }

    @Nullable
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        // Only growth can add the upper stalks. Planting on a reed would let
        // players skip the growth cycle and immediately harvest those seeds.
        if (ctx.getWorld().getBlockState(ctx.getBlockPos().down()).isOf(this)) return null;
        // Retain the source so that uprooting returns exactly the original fluid.
        var fluid = ctx.getWorld().getFluidState(ctx.getBlockPos()).getFluid();
        if (fluid == FluidInit.TOXIC_SEWAGE_STILL) {
            return getDefaultState().with(FLUIDLOGGED, LoggableFluidsEnum.TOXIC_SEWAGE);
        }
        return fluid == Fluids.WATER ? getDefaultState().with(WATERLOGGED, true) : null;
    }

    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    public boolean canFillWithFluid(net.minecraft.entity.player.PlayerEntity player, BlockView world, BlockPos pos, BlockState state, Fluid fluid) {
        return Defaults.canFillWithFluid(this, world, pos, state, fluid);
    }

    @Override
    public boolean tryFillWithFluid(WorldAccess world, BlockPos pos, BlockState state, FluidState fluidState) {
        return Defaults.tryFillWithFluid(this, world, pos, state, fluidState);
    }

    @Override
    public net.minecraft.item.ItemStack tryDrainFluid(net.minecraft.entity.player.PlayerEntity player,
                                                     WorldAccess world, BlockPos pos, BlockState state) {
        return Defaults.tryDrainFluid(this, world, pos, state);
    }

    @Override protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player,
                                           BlockHitResult hit) {
        if (!player.isSneaking() || !player.getMainHandStack().isEmpty() || !player.getOffHandStack().isEmpty())
            return ActionResult.PASS;
        if (world.getRegistryKey() != AlkimiCraft.WORLD_KEY)
            return ActionResult.PASS;
        if (!world.isClient()) {
            var root = pos;
            for (int i = 0; i < 2 && world.getBlockState(root.down()).isOf(this); i++) root = root.down();
            var base = world.getBlockState(root);
            if (base.get(WATERLOGGED)) {
                player.sendMessage(Text.translatable("ashplant.reed.clean"), true);
            } else if (base.get(FLUIDLOGGED) == LoggableFluidsEnum.TOXIC_SEWAGE) {
                int height = height(world, root);
                String key = height == 3 ? "filter" : world.isAir(root.up(height)) ? "grow" : "blocked";
                player.sendMessage(Text.translatable("ashplant.reed." + key), true);
            }
        }
        return ActionResult.success(world.isClient());
    }

    private int height(World world, BlockPos root) {
        int height = 1;
        while (height < 3 && world.getBlockState(root.up(height)).isOf(this)) height++;
        return height;
    }

    // A newly planted polluted reed bed grows from its root every 40 seconds.
    // Other reed beds retain their original random-tick behavior.
    @Override protected void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState previous, boolean notify) {
        super.onBlockAdded(state, world, pos, previous, notify);
        if (!world.isClient() && world.getRegistryKey() == AlkimiCraft.WORLD_KEY
                && state.get(FLUIDLOGGED) == LoggableFluidsEnum.TOXIC_SEWAGE)
            world.scheduleBlockTick(pos, this, 800);
    }

    @Override public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (!state.canPlaceAt(world, pos)) {
            world.breakBlock(pos, true);
            return;
        }
        if (world.getRegistryKey() != AlkimiCraft.WORLD_KEY
                || state.get(FLUIDLOGGED) != LoggableFluidsEnum.TOXIC_SEWAGE) return;
        int height = height(world, pos);
        if (height == 3) {
            purify(world, pos);
            return;
        }
        if (world.isAir(pos.up(height))) world.setBlockState(pos.up(height), getDefaultState());
        world.scheduleBlockTick(pos, this, 800);
    }

    private void purify(ServerWorld world, BlockPos root) {
        var state = world.getBlockState(root);
        if (state.isOf(this) && state.get(FLUIDLOGGED) == LoggableFluidsEnum.TOXIC_SEWAGE)
            world.setBlockState(root, getDefaultState().with(WATERLOGGED, true));
    }

    public void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (world.isAir(pos.up())) {
            int i;
            for(i = 1; world.getBlockState(pos.down(i)).isOf(this); ++i) {}

            if (i < 3) {
                int j = state.get(AGE);
                if (j == 15) {
                    world.setBlockState(pos.up(), this.getDefaultState().with(WATERLOGGED, false));
                    world.setBlockState(pos, state.with(AGE, 0), Block.NO_REDRAW);
                } else {
                    world.setBlockState(pos, state.with(AGE, j + 1), Block.NO_REDRAW);
                }
            }else {
                purify(world, pos.down(i - 1));
            }
        }

    }

    public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState, WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        if (!state.canPlaceAt(world, pos)) {
            return Blocks.AIR.getDefaultState();
        } else {
            if (state.get(WATERLOGGED)) {
                world.scheduleFluidTick(pos, Fluids.WATER, Fluids.WATER.getTickRate(world));
            }

            return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
        }
    }

    public FluidState getFluidState(BlockState state) {
        return Defaults.getFluidState(state);
    }

    public boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        BlockState blockState = world.getBlockState(pos.down());
        if (blockState.isOf(BlockInit.BLOCK_REED)) {
            return true;
        } else {
            if (blockState.isIn(BlockTags.DIRT) || blockState.isOf(Blocks.SAND) || blockState.isOf(Blocks.RED_SAND)) {
                FluidState fluidState = world.getFluidState(pos);
                FluidState topFluidState = world.getFluidState(pos.up());
                return fluidState.isIn(FluidTags.WATER) && !topFluidState.isIn(FluidTags.WATER);
            }
            return false;
        }
    }

    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(AGE, WATERLOGGED, FLUIDLOGGED);
    }

    static {
        AGE = Properties.AGE_15;
        WATERLOGGED = Properties.WATERLOGGED;
        FLUIDLOGGED = BlockProperties.fluidLogged;
        SHAPE = Block.createCuboidShape(2.0D, 0.0D, 2.0D, 14.0D, 16.0D, 14.0D);
    }
}
