package net.thenotfish.alkimicraft.blocks;

import it.unimi.dsi.fastutil.longs.Long2IntLinkedOpenHashMap;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.BlockState;
import net.minecraft.block.FallingBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkStatus;
import net.thenotfish.alkimicraft.AlkimiCraft;

/** Vanilla sand physics with bounded work for old terrain and mass collapses. */
public abstract class SettlingAsh extends FallingBlock {
    public static final int FALL_LIMIT = 12;
    private static final int COLUMNS = 64;
    private static final WeakHashMap<ServerWorld, Pending> PENDING = new WeakHashMap<>();
    private enum Support { SOLID, PARTIAL, OPEN }

    // Hold only chunk keys and cursors here. A reference to a world or chunk
    // would keep the weak map's key alive after the world closes.
    private static final class Pending {
        final Long2IntLinkedOpenHashMap chunks = new Long2IntLinkedOpenHashMap();
        private long time = Long.MIN_VALUE;
        private int falls;

        boolean reserveFall(long now) {
            if (time != now) {
                time = now;
                falls = 0;
            }
            if (falls >= FALL_LIMIT) return false;
            falls++;
            return true;
        }

        // Finish one FIFO entry in four slices. Never load a missing chunk.
        void surveyNext(ServerWorld world) {
            if (chunks.isEmpty()) return;
            long key = chunks.firstLongKey();
            int start = chunks.get(key);
            var chunk = world.getChunk(ChunkPos.getPackedX(key), ChunkPos.getPackedZ(key), ChunkStatus.FULL, false);
            if (chunk != null) survey(world, chunk, start);
            if (chunk == null || start + COLUMNS >= 256) chunks.remove(key);
            else chunks.put(key, start + COLUMNS);
        }
    }

    protected SettlingAsh(Settings settings) { super(settings); }

    public static void init() {
        ServerChunkEvents.CHUNK_LOAD.register((world, chunk) -> {
            if (world.getRegistryKey() == AlkimiCraft.WORLD_KEY)
                pending(world).chunks.put(chunk.getPos().toLong(), 0);
        });
        ServerChunkEvents.CHUNK_UNLOAD.register((world, chunk) -> {
            var pending = PENDING.get(world);
            if (pending != null) pending.chunks.remove(chunk.getPos().toLong());
        });
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            if (world.getRegistryKey() != AlkimiCraft.WORLD_KEY) return;
            var pending = PENDING.get(world);
            if (pending != null) pending.surveyNext(world);
        });
    }

    private static Pending pending(ServerWorld world) {
        return PENDING.computeIfAbsent(world, ignored -> new Pending());
    }

    // Once per load. Only the lowest unsupported member of each stack needs
    // a tick. Use section palettes to skip the entire cave and sky volume.
    public static int survey(ServerWorld world, Chunk chunk, int start) {
        int found = 0;
        var floor = new BlockPos.Mutable();
        var sections = chunk.getSectionArray();
        int x0 = chunk.getPos().getStartX(), z0 = chunk.getPos().getStartZ();
        for (int i = 0; i < sections.length; i++) {
            var section = sections[i];
            if (section.isEmpty() || !section.hasAny(s -> s.getBlock() instanceof SettlingAsh)) continue;
            int y0 = chunk.getBottomY() + 16 * i;
            for (int j = start; j < start + COLUMNS; j++) {
                int x = j & 15, z = j >> 4;
                BlockState below = null;
                for (int y = 0; y < 16; y++) {
                    var state = section.getBlockState(x, y, z);
                    if (state.getBlock() instanceof SettlingAsh && (below == null || !below.isOf(state.getBlock()))) {
                        floor.set(x0 + x, y0 + y - 1, z0 + z);
                        // Only the first block in a section needs a cross-section lookup.
                        var base = below == null ? chunk.getBlockState(floor) : below;
                        if (support(chunk, floor, base) != Support.SOLID) {
                            world.scheduleBlockTick(floor.up(), state.getBlock(), 2 + x);
                            found++;
                        }
                    }
                    below = state;
                }
            }
        }
        return found;
    }

    private static Support support(BlockView world, BlockPos floor, BlockState base) {
        if (canFallThrough(base)) return Support.OPEN;
        return base.isSideSolidFullSquare(world, floor, Direction.UP) ? Support.SOLID : Support.PARTIAL;
    }

    private static Support supportBelow(BlockView world, BlockPos pos) {
        var floor = pos.down();
        return support(world, floor, world.getBlockState(floor));
    }

    @Override protected void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState old, boolean notify) {
        if (world instanceof ServerWorld && !old.isOf(this) && supportBelow(world, pos) != Support.SOLID)
            world.scheduleBlockTick(pos, this, getFallDelay());
    }

    @Override protected BlockState getStateForNeighborUpdate(BlockState state, Direction side, BlockState neighbor,
                                                           WorldAccess world, BlockPos pos, BlockPos other) {
        if (side == Direction.DOWN && !world.isClient() && supportBelow(world, pos) != Support.SOLID)
            world.scheduleBlockTick(pos, this, getFallDelay());
        return state;
    }

    @Override protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (world.getBlockState(pos) != state) return;
        var support = supportBelow(world, pos);
        if (support == Support.SOLID) return;
        if (!pending(world).reserveFall(world.getTime())) {
            world.scheduleBlockTick(pos, this, 2 + random.nextInt(16));
            return;
        }
        // Partial support cannot carry an ash column. Do not crush a frame
        // or plant and do not leave the upper block hovering over it.
        if (support == Support.PARTIAL) {
            world.breakBlock(pos, true);
            return;
        }
        super.scheduledTick(state, world, pos, random);
    }
}
