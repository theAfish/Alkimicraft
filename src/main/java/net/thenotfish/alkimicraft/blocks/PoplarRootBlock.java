package net.thenotfish.alkimicraft.blocks;

import java.util.ArrayDeque;
import java.util.HashSet;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.world.LoadedChunks;

public final class PoplarRootBlock extends PoplarSoilBlock {
    public static final IntProperty AGE = Properties.AGE_15;
    public static final int MAX_GROWTH = 15;
    private static final int RADIUS = 4;
    private static final int MAX_DEPTH = 3;
    private static final Direction[] DIRECTIONS = Direction.values();

    public PoplarRootBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(AGE, 0));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(AGE, PlantVitality.STRESS);
    }

    @Override
    protected boolean hasRandomTicks(BlockState state) {
        return state.get(AGE) < MAX_GROWTH;
    }

    @Override
    public void randomTick(BlockState state, ServerWorld world, BlockPos origin, Random random) {
        if (!hasRandomTicks(state)) return;
        var trunk = world.getBlockState(origin.up());
        if (!trunk.isOf(BlockInit.DESERT_POPLAR_LOG) && !trunk.isOf(BlockInit.STRIPPED_DESERT_POPLAR_LOG)) {
            world.setBlockState(origin, remnant(world, origin));
            return;
        }

        if (!PlantVitality.canGrow(world, origin, state)) return;
        // Trace only connected roots. Reservoir sampling gives each frontier cell one chance.
        var queue = new ArrayDeque<BlockPos>();
        var seen = new HashSet<BlockPos>();
        queue.add(origin);
        seen.add(origin);
        BlockPos target = null;
        Direction growth = null;
        int candidates = 0;
        boolean foundPreferred = false;
        while (!queue.isEmpty()) {
            var pos = queue.remove();
            var current = world.getBlockState(pos);
            for (var direction : DIRECTIONS) {
                var next = pos.offset(direction);
                int depth = origin.getY() - next.getY();
                if (depth < 0 || depth > MAX_DEPTH || origin.getSquaredDistance(next) > RADIUS * RADIUS || seen.contains(next)
                        || !LoadedChunks.contains(world, next)) continue;
                var soil = world.getBlockState(next);
                if (soil.isOf(BlockInit.LOAMY_SAND) && soil.get(LoamySandBlock.ROOTED)) {
                    if ((pos.equals(origin) || current.get(LoamySandBlock.branch(direction)))
                            && soil.get(LoamySandBlock.branch(direction.getOpposite()))) {
                        seen.add(next);
                        queue.add(next);
                    }
                } else if (soil.isOf(Blocks.SAND)) {
                    seen.add(next);
                    // Alternate taproot, surface, underground branches and free growth.
                    // With a blocked taproot or shallow sand, any reachable sand is eligible.
                    boolean preferred = switch (state.get(AGE) % 4) {
                        case 0 -> direction == Direction.DOWN && next.equals(origin.down(depth));
                        case 1 -> depth == 0;
                        case 2 -> depth > 0 && direction.getAxis().isHorizontal();
                        default -> true;
                    };
                    if (foundPreferred && !preferred) continue;
                    if (preferred && !foundPreferred) {
                        candidates = 0;
                        foundPreferred = true;
                    }
                    if (random.nextInt(++candidates) == 0) {
                        target = next;
                        growth = direction;
                    }
                }
            }
        }
        if (target == null) return;
        var from = target.offset(growth.getOpposite());
        var tip = rootedSand().with(LoamySandBlock.branch(growth.getOpposite()), true);
        if (world.setBlockState(target, tip)) {
            if (!from.equals(origin)) {
                world.setBlockState(from, world.getBlockState(from).with(LoamySandBlock.branch(growth), true), NOTIFY_LISTENERS);
            }
            world.setBlockState(origin, state.cycle(AGE), NOTIFY_LISTENERS);
        }
    }

    static BlockState remnant(ServerWorld world, BlockPos origin) {
        var remnant = rootedSand();
        for (var dir : DIRECTIONS) {
            var pos = origin.offset(dir);
            if (!LoadedChunks.contains(world, pos)) continue;
            var neighbor = world.getBlockState(pos);
            if (neighbor.isOf(BlockInit.LOAMY_SAND) && neighbor.get(LoamySandBlock.branch(dir.getOpposite()))) {
                remnant = remnant.with(LoamySandBlock.branch(dir), true);
            }
        }
        return remnant;
    }

    private static BlockState rootedSand() {
        return BlockInit.LOAMY_SAND.getDefaultState().with(LoamySandBlock.ROOTED, true);
    }
}
