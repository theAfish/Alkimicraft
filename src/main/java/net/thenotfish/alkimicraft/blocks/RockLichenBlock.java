package net.thenotfish.alkimicraft.blocks;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.state.StateManager;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.*;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.weather.DryClimate;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.FluidInit;

import static net.minecraft.state.property.Properties.AGE_3;
import static net.minecraft.state.property.Properties.FACING;

public final class RockLichenBlock extends Block {
    public RockLichenBlock() {
        this(Settings.create().ticksRandomly().noCollision().nonOpaque().sounds(BlockSoundGroup.GRASS));
    }

    private RockLichenBlock(Settings settings) {
        super(settings);
        // Legacy patches were always planted on the upper surface.
        setDefaultState(getDefaultState().with(FACING, Direction.UP).with(AGE_3, 0));
    }

    @Override protected MapCodec<RockLichenBlock> getCodec() {
        return createCodec(RockLichenBlock::new);
    }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, AGE_3);
    }

    private static BlockPos support(BlockState state, BlockPos pos) {
        return pos.offset(state.get(FACING).getOpposite());
    }

    @Override public BlockState getPlacementState(ItemPlacementContext ctx) {
        var state = getDefaultState().with(FACING, ctx.getSide());
        var pos = ctx.getBlockPos();
        if (!ctx.getWorld().getFluidState(pos).isEmpty()
                || ctx.getWorld().getBlockState(support(state, pos)).isOf(Blocks.GRAVEL)) return null;
        return state;
    }

    @Override public boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        var rock = world.getBlockState(support(state, pos));
        // A patch stays attached when this or a neighboring patch weathers the same rock.
        return rock.isOf(Blocks.STONE) || rock.isOf(Blocks.COBBLESTONE) || rock.isOf(Blocks.GRAVEL)
                || rock.isOf(Blocks.SANDSTONE) || rock.isOf(Blocks.RED_SANDSTONE)
                || rock.isOf(BlockInit.SILTSTONE) || rock.isOf(BlockInit.CALCAREOUS_SANDSTONE);
    }

    @Override public BlockState getStateForNeighborUpdate(BlockState state, Direction side, BlockState neighbor,
            WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        if (side == state.get(FACING).getOpposite() && !canPlaceAt(state, world, pos))
            return Blocks.AIR.getDefaultState();
        return state;
    }

    @Override protected BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }

    @Override protected BlockState mirror(BlockState state, BlockMirror mirror) {
        return state.with(FACING, mirror.apply(state.get(FACING)));
    }

    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return switch (state.get(FACING)) {
            case UP -> createCuboidShape(0, 0, 0, 16, 1, 16);
            case DOWN -> createCuboidShape(0, 15, 0, 16, 16, 16);
            case EAST -> createCuboidShape(0, 0, 0, 1, 16, 16);
            case WEST -> createCuboidShape(15, 0, 0, 16, 16, 16);
            case SOUTH -> createCuboidShape(0, 0, 0, 16, 16, 1);
            case NORTH -> createCuboidShape(0, 0, 15, 16, 16, 16);
        };
    }

    @Override public boolean hasRandomTicks(BlockState state) {
        return state.get(AGE_3) < 3;
    }

    private enum Condition { READY, DARK, EDGE, POLLUTED, GROW, WEATHER, DRY }

    private Condition condition(World world, BlockPos pos, BlockState state) {
        if (!hasRandomTicks(state)) return Condition.READY;
        if (world.getBaseLightLevel(pos, 0) < 9) return Condition.DARK;
        boolean wet = false;
        for (var p : BlockPos.iterate(pos.add(-2,-2,-2), pos.add(2,2,2))) {
            if (!world.isChunkLoaded(p)) return Condition.EDGE;
            var fluid = world.getFluidState(p).getFluid();
            if (fluid == FluidInit.TOXIC_SEWAGE_STILL || fluid == FluidInit.TOXIC_SEWAGE_FLOW) return Condition.POLLUTED;
            wet |= Fluids.WATER.matchesType(fluid);
        }
        if (wet) return Condition.GROW;
        return world.getRegistryKey() == AlkimiCraft.WORLD_KEY && world.isSkyVisible(pos)
                ? Condition.WEATHER : Condition.DRY;
    }

    @Override protected void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState previous, boolean notify) {
        super.onBlockAdded(state, world, pos, previous, notify);
        if (!previous.isOf(this) && hasRandomTicks(state) && world instanceof ServerWorld server
                && world.getRegistryKey() == AlkimiCraft.WORLD_KEY)
            world.scheduleBlockTick(pos, this, 20 * DryClimate.weatheringSeconds(server, pos));
    }

    // Dry surfaces weather slowly. A wet colony can also grow on the usual random ticks.
    @Override public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (world.getRegistryKey() != AlkimiCraft.WORLD_KEY || !hasRandomTicks(state)) return;
        var status = condition(world, pos, state);
        if (status == Condition.WEATHER || status == Condition.GROW) grow(state, world, pos);
        var next = world.getBlockState(pos);
        if (next.isOf(this) && hasRandomTicks(next)) {
            int seconds = status == Condition.GROW ? 32 : DryClimate.weatheringSeconds(world, pos);
            world.scheduleBlockTick(pos, this, 20 * seconds);
        }
    }

    @Override public void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        int age = state.get(AGE_3);
        var status = condition(world, pos, state);
        if (status == Condition.EDGE || status == Condition.READY || status == Condition.WEATHER) return;
        if (status != Condition.GROW) {
            if (age > 0) world.setBlockState(pos, state.with(AGE_3, age - 1));
            return;
        }
        grow(state, world, pos);
    }

    private void grow(BlockState state, ServerWorld world, BlockPos pos) {
        int age = state.get(AGE_3);
        var rock = support(state, pos);
        if (age == 2 && state.get(FACING) != Direction.DOWN && !world.getBlockState(rock).isOf(Blocks.GRAVEL)
                && world.getBlockState(rock.down()).isSideSolidFullSquare(world, rock.down(), Direction.UP)) {
            world.setBlockState(rock, Blocks.GRAVEL.getDefaultState());
        }
        world.setBlockState(pos, state.with(AGE_3, age + 1));
    }

    private void inspect(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient) player.sendMessage(Text.translatable("pioneer.stage", state.get(AGE_3),
                Text.translatable("pioneer." + condition(world, pos, state).name().toLowerCase(java.util.Locale.ROOT))), true);
    }

    @Override public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (placer instanceof PlayerEntity player) inspect(world, pos, state, player);
    }

    @Override protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        inspect(world, pos, state, player);
        return ActionResult.SUCCESS;
    }
}
