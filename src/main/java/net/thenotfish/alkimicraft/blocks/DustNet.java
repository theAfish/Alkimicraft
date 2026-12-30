package net.thenotfish.alkimicraft.blocks;

import com.mojang.serialization.MapCodec;
import java.util.function.DoubleSupplier;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.*;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.weather.AshStorm;
import net.thenotfish.alkimicraft.weather.AshWind;
import net.thenotfish.alkimicraft.weather.DryClimate;
import net.thenotfish.alkimicraft.weather.SurfaceClimate;
import net.thenotfish.alkimicraft.world.LoadedChunks;

import static net.minecraft.state.property.Properties.HORIZONTAL_AXIS;

/** A two-sided mesh. The horizontal axis is the normal of the mesh. */
public final class DustNet extends Block {
    public static final int CAPACITY = 4;
    public static final IntProperty DUST = IntProperty.of("dust", 0, CAPACITY);
    public static final BooleanProperty LINED = BooleanProperty.of("lined");
    private static final MapCodec<DustNet> CODEC = createCodec(DustNet::new);
    private static final VoxelShape ACROSS_X = createCuboidShape(7, 0, 0, 9, 16, 16);
    private static final VoxelShape ACROSS_Z = createCuboidShape(0, 0, 7, 16, 16, 9);

    public DustNet() { this(Settings.create().nonOpaque().strength(.35f).sounds(BlockSoundGroup.WOOD)); }
    private DustNet(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(HORIZONTAL_AXIS, Direction.Axis.X).with(DUST, 0).with(LINED, false));
    }

    @Override protected MapCodec<DustNet> getCodec() { return CODEC; }
    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(HORIZONTAL_AXIS, DUST, LINED);
    }
    @Override public BlockState getPlacementState(ItemPlacementContext ctx) {
        if (!ctx.getWorld().getFluidState(ctx.getBlockPos()).isEmpty()) return null;
        var support = ctx.getWorld().getBlockState(ctx.getBlockPos().down());
        var axis = support.isOf(this) ? support.get(HORIZONTAL_AXIS) : panelAxis(ctx);
        return getDefaultState().with(HORIZONTAL_AXIS, axis);
    }

    // The feet stay on the ground. A panel beside a mouth spans the opening even when
    // the player builds the rig from the side. Freestanding nets still face the player.
    private static Direction.Axis panelAxis(ItemPlacementContext ctx) {
        var facing = ctx.getHorizontalPlayerFacing().getAxis();
        var axis = facing;
        for (var side : Direction.Type.HORIZONTAL) {
            var p = ctx.getBlockPos().offset(side);
            if (!LoadedChunks.contains(ctx.getWorld(), p)) continue;
            var frame = ctx.getWorld().getBlockState(p);
            if (!frame.isOf(BlockInit.WINNOWER) || frame.get(HORIZONTAL_AXIS) != side.getAxis()) continue;
            axis = side.getAxis();
            if (axis == facing || ctx.getSide() == side.getOpposite()) return axis;
        }
        return axis;
    }
    @Override protected BlockState rotate(BlockState state, BlockRotation rotation) {
        return switch (rotation) {
            case CLOCKWISE_90, COUNTERCLOCKWISE_90 -> state.cycle(HORIZONTAL_AXIS);
            default -> state;
        };
    }
    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return state.get(HORIZONTAL_AXIS) == Direction.Axis.X ? ACROSS_X : ACROSS_Z;
    }
    @Override protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        var base = pos.down();
        var support = world.getBlockState(base);
        return support.isOf(this) ? support.get(HORIZONTAL_AXIS) == state.get(HORIZONTAL_AXIS)
                : support.isSideSolidFullSquare(world, base, Direction.UP);
    }
    @Override protected BlockState getStateForNeighborUpdate(BlockState state, Direction side, BlockState neighbor,
            WorldAccess world, BlockPos pos, BlockPos other) {
        return side == Direction.DOWN && !state.canPlaceAt(world, pos) ? Blocks.AIR.getDefaultState() : state;
    }

    // The climate survey visits each open net at most once per five seconds.
    // In dusty air a 40% headwind gives one handful per 50 s on average.
    static float chance(Direction.Axis axis, int height, AshWind.Weather wind, SurfaceClimate air) {
        if (air.rain() > .01f) return 0;
        float normal = (float) Math.abs(axis == Direction.Axis.X ? wind.x() : wind.z());
        return normal * wind.openWind(height) * (1 - air.clarity()) * (.25f + .25f * wind.storm());
    }

    /** Check the sky once per column. Each panel sees its own horizontal wind and shelter. */
    public static void collectColumn(ServerWorld world, BlockPos top, AshWind.Weather wind, SurfaceClimate air,
                                     DoubleSupplier rolls) {
        if (!DryClimate.exposed(world, top)) return;
        var pos = top.mutableCopy();
        for (; pos.getY() >= world.getBottomY(); pos.move(Direction.DOWN)) {
            var state = world.getBlockState(pos);
            if (!state.isOf(BlockInit.DUST_NET)) break;
            // A fiber-lined panel is reserved for the winnower. Never mix ambient ash into its catch.
            if (state.get(LINED) || state.get(DUST) >= CAPACITY) continue;
            float rate = chance(state.get(HORIZONTAL_AXIS), pos.getY(), wind, air);
            double roll = rolls.getAsDouble();
            if (roll >= rate) continue;
            // Trace lateral shelter only for promising samples. Upwind nets also cast a shadow.
            float exposure = AshStorm.exposure(world, Vec3d.ofBottomCenter(pos), 1, wind);
            if (exposure > .1f && roll < rate * exposure)
                world.setBlockState(pos.toImmutable(), state.with(DUST, state.get(DUST) + 1), Block.NOTIFY_LISTENERS);
        }
    }

    @Override protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (state.get(LINED) && state.get(DUST) > 0 && !player.isSneaking()
                && (stack.isOf(ItemInit.ASH) || stack.isOf(ItemInit.PEBBLE))) {
            if (!SortingBlock.allowed(state, world, pos, player)) return ItemActionResult.FAIL;
            collect(state, world, pos, player, false);
            return ItemActionResult.success(world.isClient);
        }
        if (!stack.isOf(ItemInit.PLUME_FIBER)) return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!SortingBlock.allowed(state, world, pos, player)) return ItemActionResult.FAIL;
        if (!world.isClient) {
            if (!state.get(LINED) && state.get(DUST) == 0 && world.setBlockState(pos, state.with(LINED, true), Block.NOTIFY_LISTENERS)) {
                stack.decrementUnlessCreative(1, player);
                world.playSound(null, pos, SoundEvents.BLOCK_WOOL_PLACE, SoundCategory.BLOCKS, .7f, 1.1f);
            }
        }
        return ItemActionResult.success(world.isClient);
    }

    @Override protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player,
                                            BlockHitResult hit) {
        boolean removeLining = state.get(LINED) && player.isSneaking();
        if ((state.get(DUST) == 0 && !removeLining) || !player.getMainHandStack().isEmpty()
                || player.getOffHandStack().isOf(ItemInit.DUST_NET) || player.getOffHandStack().isOf(ItemInit.PLUME_FIBER)
                || !SortingBlock.allowed(state, world, pos, player)) return ActionResult.PASS;
        collect(state, world, pos, player, removeLining);
        return ActionResult.success(world.isClient());
    }

    private static void collect(BlockState state, World world, BlockPos pos, PlayerEntity player, boolean removeLining) {
        int count = state.get(DUST);
        var next = state.with(DUST, 0);
        if (removeLining) next = next.with(LINED, false);
        if (!world.isClient && world.setBlockState(pos, next, Block.NOTIFY_LISTENERS)) {
            if (count > 0) player.getInventory().offerOrDrop(
                    new ItemStack(state.get(LINED) ? ItemInit.FINE_EARTH : ItemInit.ASH, count));
            if (removeLining) player.getInventory().offerOrDrop(ItemInit.PLUME_FIBER.getDefaultStack());
            world.playSound(null, pos, SoundEvents.BLOCK_WOOL_BREAK, SoundCategory.BLOCKS, .65f, .85f);
        }
    }
}
