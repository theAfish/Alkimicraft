package net.thenotfish.alkimicraft.blocks;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.blocks.entities.WinnowerEntity;
import net.thenotfish.alkimicraft.weather.AshWind;
import net.thenotfish.alkimicraft.weather.DryClimate;
import net.thenotfish.alkimicraft.world.LoadedChunks;

import static net.minecraft.state.property.Properties.HORIZONTAL_AXIS;

/** Drop one size-graded batch through a cross-draft. The open axis runs through both mouths. */
public final class Winnower extends SortingBlock implements BlockEntityProvider {
    public static final int MIN_WIND = 25;
    public static final int MAX_WIND = 65;
    private static final MapCodec<Winnower> CODEC = createCodec(Winnower::new);
    private static final VoxelShape OUTLINE = createCuboidShape(0, 0, 0, 16, 16, 16);
    private static final VoxelShape COLLISION = VoxelShapes.union(
            createCuboidShape(1, 0, 1, 15, 4, 15), createCuboidShape(0, 13, 0, 16, 16, 16),
            createCuboidShape(1, 4, 1, 3, 13, 3), createCuboidShape(13, 4, 1, 15, 13, 3),
            createCuboidShape(1, 4, 13, 3, 13, 15), createCuboidShape(13, 4, 13, 15, 13, 15));

    public Winnower() { this(wood()); }
    private Winnower(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(HORIZONTAL_AXIS, Direction.Axis.Z));
    }

    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new WinnowerEntity(pos, state);
    }
    @Override protected MapCodec<Winnower> getCodec() { return CODEC; }
    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(HORIZONTAL_AXIS);
    }
    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return OUTLINE;
    }
    @Override protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return COLLISION;
    }
    @Override public BlockState getPlacementState(ItemPlacementContext ctx) {
        var state = super.getPlacementState(ctx);
        if (state == null) return null;
        var world = ctx.getWorld();
        var axis = world.getRegistryKey() == AlkimiCraft.WORLD_KEY
                ? channel(AshWind.forecast(world.getTime())) : ctx.getHorizontalPlayerFacing().getAxis();
        return state.with(HORIZONTAL_AXIS, axis);
    }

    public static Direction.Axis channel(AshWind.Weather wind) {
        return Math.abs(wind.x()) >= Math.abs(wind.z()) ? Direction.Axis.X : Direction.Axis.Z;
    }

    public static Direction outlet(Direction.Axis axis, AshWind.Weather wind) {
        if (axis == Direction.Axis.X) return wind.x() < 0 ? Direction.WEST : Direction.EAST;
        return wind.z() < 0 ? Direction.NORTH : Direction.SOUTH;
    }
    @Override protected BlockState rotate(BlockState state, BlockRotation rotation) {
        return switch (rotation) {
            case CLOCKWISE_90, COUNTERCLOCKWISE_90 -> state.cycle(HORIZONTAL_AXIS);
            default -> state;
        };
    }

    @Override void work(BlockState state, ServerWorld world, BlockPos pos, PlayerEntity player, ItemStack hand) {
        if (player.isSneaking() && hand.isEmpty()) {
            if (world.setBlockState(pos, state.cycle(HORIZONTAL_AXIS), NOTIFY_LISTENERS))
                world.playSound(null, pos, SoundEvents.BLOCK_WOODEN_TRAPDOOR_CLOSE, SoundCategory.BLOCKS, .6f, 1.25f);
            return;
        }
        var above = pos.up();
        var sieve = world.getBlockState(above);
        if (!sieve.isOf(BlockInit.SIEVE) || !allowed(sieve, world, above, player)) return;
        // The frame retries the draft without lifting the pebble from the top mesh.
        if (sieve.get(Sieve.STAGE) == Sieve.READY) {
            if (!catchFines(world, pos, player))
                world.playSound(null, pos, SoundEvents.BLOCK_WOOD_HIT, SoundCategory.BLOCKS, .38f, .78f);
        } else if (sieve.get(Sieve.STAGE) >= Sieve.BATCH) {
            BlockInit.SIEVE.work(sieve, world, above, player, hand);
        }
    }

    static boolean catchFines(ServerWorld world, BlockPos pos, PlayerEntity player) {
        var state = world.getBlockState(pos);
        if (!state.isOf(BlockInit.WINNOWER) || world.getRegistryKey() != AlkimiCraft.WORLD_KEY) return false;
        var wind = AshWind.forecast(world.getTime());
        boolean rain = DryClimate.get(world).rainAt(pos) > .01f || world.hasRain(pos.up(2));
        return sift(state, world, pos, player, wind, windPercent(world, pos, wind), rain);
    }

    public static int windPercent(World world, BlockPos pos, AshWind.Weather wind) {
        return Math.round(100 * wind.openWind(pos.getY()) * AshWind.lateralExposure(world, pos, wind));
    }

    /** A blocked chute leaves the batch intact, including the coarse grains in the upper mesh. */
    static boolean sift(BlockState state, ServerWorld world, BlockPos pos, PlayerEntity player,
                        AshWind.Weather wind, int percent, boolean rain) {
        var above = pos.up();
        var sieve = world.getBlockState(above);
        if (!state.isOf(BlockInit.WINNOWER) || !sieve.isOf(BlockInit.SIEVE) || sieve.get(Sieve.STAGE) != Sieve.READY
                || !allowed(state, world, pos, player) || !allowed(sieve, world, above, player)
                || rain || !DryClimate.exposed(world, above) || percent < MIN_WIND || percent > MAX_WIND
                || !open(world, pos, state.get(HORIZONTAL_AXIS), wind)) return false;
        var p = driftEnd(world, pos, wind, percent);
        var panel = world.getBlockState(p);
        if (!panel.isOf(BlockInit.DUST_NET) || !aligned(panel.get(HORIZONTAL_AXIS), wind)
                || !panel.get(DustNet.LINED) || !allowed(panel, world, p, player)) return false;
        int fill = panel.get(DustNet.DUST);
        if (fill >= DustNet.CAPACITY) return false;
        // Mark the batch first. Repeated shakes and unloading the chunk cannot mint more fines.
        if (!world.setBlockState(above, sieve.with(Sieve.STAGE, Sieve.WINNOWED), NOTIFY_LISTENERS)) return false;
        if (!world.setBlockState(p, panel.with(DustNet.DUST, fill + 1), NOTIFY_LISTENERS)) {
            world.setBlockState(above, sieve, NOTIFY_LISTENERS);
            return false;
        }
        scatter(world, pos, state.getBlock(), Sieve.READY, p);
        world.playSound(null, pos, SoundEvents.BLOCK_SAND_BREAK, SoundCategory.BLOCKS, .8f, .95f);
        world.playSound(null, p, SoundEvents.BLOCK_WOOL_HIT, SoundCategory.BLOCKS, .6f, 1.35f);
        return true;
    }

    public static boolean open(World world, BlockPos pos, Direction.Axis axis, AshWind.Weather wind) {
        if (!aligned(axis, wind)) return false;
        var side = axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
        for (int step = -1; step <= 1; step += 2) {
            var mouth = pos.offset(side, step);
            if (!LoadedChunks.contains(world, mouth)) return false;
            var block = world.getBlockState(mouth);
            if (!block.isAir() && !block.isOf(BlockInit.DUST_NET)) return false;
        }
        return true;
    }

    private static boolean aligned(Direction.Axis axis, AshWind.Weather wind) {
        return Math.abs(axis == Direction.Axis.X ? wind.x() : wind.z()) >= Math.sqrt(.5) - 1e-6;
    }

    /** Particle trails stop where the actual flow stops, including a wall or the first net. */
    public static BlockPos driftEnd(World world, BlockPos pos, AshWind.Weather wind, int percent) {
        // A panel at the outlet intercepts the jet before a crosswind can deflect it.
        var frame = world.getBlockState(pos);
        if (frame.isOf(BlockInit.WINNOWER)) {
            var mouth = pos.offset(outlet(frame.get(HORIZONTAL_AXIS), wind));
            if (!LoadedChunks.contains(world, mouth)) return pos;
            if (world.getBlockState(mouth).isOf(BlockInit.DUST_NET)) return mouth;
        }
        int reach = percent >= 55 ? 3 : percent >= 40 ? 2 : 1;
        var end = pos;
        for (int i = 1; i <= reach; i++) {
            var next = downwind(pos, wind, i);
            if (!clearStep(world, pos, wind, end, next)) break;
            var state = world.getBlockState(next);
            if (state.isOf(BlockInit.DUST_NET)) return next;
            if (!state.isAir()) break;
            end = next;
        }
        return end;
    }

    /** Follow the center of the plume one cell at a time along its dominant axis. */
    public static BlockPos downwind(BlockPos pos, AshWind.Weather wind, int distance) {
        double step = distance / Math.max(Math.abs(wind.x()), Math.abs(wind.z()));
        return pos.add((int) Math.round(wind.x() * step), 0, (int) Math.round(wind.z() * step));
    }

    // A diagonal step can cross a third cell before reaching the next cell center.
    // Test it as well so a net cannot collect through the corner of a wall.
    private static boolean clearStep(World world, BlockPos pos, AshWind.Weather wind, BlockPos from, BlockPos to) {
        if (!LoadedChunks.contains(world, to)) return false;
        if (to.getX() == from.getX() || to.getZ() == from.getZ()) return true;
        double tx = (from.getX() + to.getX() - 2 * pos.getX()) / wind.x();
        double tz = (from.getZ() + to.getZ() - 2 * pos.getZ()) / wind.z();
        // At an exact corner the plume needs clearance on at least one side.
        return tx <= tz + 1e-6 && empty(world, new BlockPos(to.getX(), pos.getY(), from.getZ()))
                || tz <= tx + 1e-6 && empty(world, new BlockPos(from.getX(), pos.getY(), to.getZ()));
    }

    private static boolean empty(World world, BlockPos p) {
        return LoadedChunks.contains(world, p) && world.isAir(p);
    }
}
