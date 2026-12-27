package net.thenotfish.alkimicraft.world;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldAccess;

import static net.minecraft.util.math.ChunkSectionPos.getSectionCoord;

/** Non-loading checks for the current read pass. Never cache them across ticks. */
public final class LoadedChunks {
    private LoadedChunks() {}

    public static boolean contains(WorldAccess world, BlockPos pos) {
        return world.isChunkLoaded(getSectionCoord(pos.getX()), getSectionCoord(pos.getZ()));
    }

    /** Inclusive horizontal square in block coordinates. */
    public static boolean covers(WorldAccess world, BlockPos center, int radius) {
        int minX = getSectionCoord(center.getX() - radius), maxX = getSectionCoord(center.getX() + radius);
        int minZ = getSectionCoord(center.getZ() - radius), maxZ = getSectionCoord(center.getZ() + radius);
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (!world.isChunkLoaded(x, z)) return false;
            }
        }
        return true;
    }
}
