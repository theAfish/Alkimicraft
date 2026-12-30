package net.thenotfish.alkimicraft.weather;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.registry.RegistryKeys;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.minecraft.block.Block;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkStatus;
import net.thenotfish.alkimicraft.blocks.AshBlock;
import net.thenotfish.alkimicraft.blocks.BrushBarrier;
import net.thenotfish.alkimicraft.blocks.DustNet;
import net.thenotfish.alkimicraft.blocks.LoamySandBlock;
import net.thenotfish.alkimicraft.blocks.PlantVitality;
import net.thenotfish.alkimicraft.init.BlockInit;

import static net.thenotfish.alkimicraft.weather.DryClimate.STEP;
import static net.thenotfish.alkimicraft.weather.DryClimate.firstNode;
import static net.thenotfish.alkimicraft.weather.DryClimate.weight;

/** One read-only pass over loaded terrain. A halo supplies surface data,
 * but only active chunks contribute targets for world changes. */
final class ClimateSurvey {
    private static final TagKey<Block> SHRUBS = TagKey.of(RegistryKeys.BLOCK, AlkimiCraft.id("climate/shrubs"));
    private static final TagKey<Block> MARSH = TagKey.of(RegistryKeys.BLOCK, AlkimiCraft.id("climate/wetland"));

    final Long2ObjectMap<Surface> nodes = new Long2ObjectOpenHashMap<>();
    final RainInterior interior = new RainInterior();
    final List<BlockPos> collectors = new ArrayList<>();
    final List<BlockPos> nets = new ArrayList<>();
    final List<BlockPos> plumes = new ArrayList<>();
    final List<BlockPos> grids = new ArrayList<>();
    final List<BlockPos> plants = new ArrayList<>();

    static final class Surface {
        float sand, plants, water, lava, crown, shrubs, loam, marsh;

        // A mixed overstory and understory intercept different flows. Use
        // fractions so no single functional group wins by sheer stem count.
        float retention(float area) {
            if (plants <= 0 || area <= 8) return 0;
            float wood = crown / plants;
            float layered = DryClimate.smooth(wood * 6) * DryClimate.smooth((1 - wood) * 5);
            float herbs = shrubs / plants;
            float mosaic = 4 * herbs * (1 - herbs);
            float access = Math.max(layered, .13f * mosaic);
            return DryClimate.smooth((area - 8) / 20) * access * (.78f + .22f * DryClimate.smooth(loam * 2));
        }

        void add(float weight, float earth, float canopy, boolean wet, boolean hot, boolean tree, boolean shrub, boolean rich, boolean wetland) {
            // A fully covered surface contributes one unit at each node.
            float w = weight / (STEP * STEP);
            sand += earth * w;
            plants += canopy * w;
            if (tree) crown += canopy * w;
            if (shrub) shrubs += canopy * w;
            if (wetland) marsh += canopy * w;
            if (rich) loam += w;
            if (wet) water += w;
            if (hot) lava += w;
        }
    }

    ClimateSurvey(ServerWorld world, Set<ChunkPos> centers, long time) {
        var chunks = new HashSet<ChunkPos>();
        var active = new HashSet<ChunkPos>();
        for (var center : centers) {
            // The inner three chunks per axis evolve, plus a loaded halo for sampling.
            for (int i = -2; i <= 2; i++) {
                for (int j = -2; j <= 2; j++) {
                    var chunk = new ChunkPos(center.x + i, center.z + j);
                    chunks.add(chunk);
                    if (Math.abs(i) <= 1 && Math.abs(j) <= 1) active.add(chunk);
                }
            }
            int endX = firstNode(center.getEndX() + 16) + 4;
            int endZ = firstNode(center.getEndZ() + 16) + 4;
            for (int a = firstNode(center.getStartX() - 16); a < endX; a++) {
                for (int b = firstNode(center.getStartZ() - 16); b < endZ; b++) {
                    nodes.computeIfAbsent(ChunkPos.toLong(a, b), unused -> new Surface());
                }
            }
        }
        for (var pos : chunks) {
            var chunk = world.getChunk(pos.x, pos.z, ChunkStatus.FULL, false);
            if (chunk == null) continue;
            boolean nearby = active.contains(pos);
            if (nearby) healthTargets(chunk, time, plants);
            scan(chunk, nearby);
        }
    }

    private void scan(Chunk chunk, boolean nearby) {
        var pos = new BlockPos.Mutable();
        var below = new BlockPos.Mutable();
        int x0 = chunk.getPos().getStartX(), z0 = chunk.getPos().getStartZ();
        for (int i = 0; i < 16; i++) {
            for (int j = 0; j < 16; j++) {
                int x = x0 + i, z = z0 + j;
                int y = chunk.sampleHeightmap(Heightmap.Type.WORLD_SURFACE, i, j);
                pos.set(x, y, z);
                var top = chunk.getBlockState(pos);
                // Bare ash contributes nothing and is by far the common case.
                if (top.isOf(BlockInit.ASH_BLOCK) && top.get(AshBlock.CLEANED) == 0) continue;
                boolean collector = top.isOf(BlockInit.WOODEN_BARREL) || top.isOf(BlockInit.WOODEN_BARREL_SEWAGE);
                if (nearby) {
                    if (collector) collectors.add(pos.toImmutable());
                    if (top.isOf(BlockInit.PLUMEGRASS) && top.get(Properties.AGE_3) == 3) plumes.add(pos.toImmutable());
                    if (BrushBarrier.hasGrid(top)) grids.add(pos.toImmutable());
                }

                var fluid = top.getFluidState();
                boolean wet = fluid.isIn(FluidTags.WATER);
                boolean hot = top.isOf(Blocks.MAGMA_BLOCK) || fluid.isIn(FluidTags.LAVA);
                float canopy = leaves(top);
                float earth = ground(top);
                boolean useBelow = earth == 0 && (wet || canopy > 0 || !top.isFullCube(chunk, pos));
                // Air responds to the visible surface. Rain needs the actual soil,
                // including beds under collectors and beneath tall canopies.
                float bed = earth;
                if (useBelow || collector || top.isOf(BlockInit.WOODEN_BARREL_WATER)) {
                    var support = chunk.getBlockState(below.set(x, y - 1, z));
                    if (top.isOf(BlockInit.DUST_NET)) {
                        // One climate sample per column, even with a full panel on top.
                        // Use the terrain beneath the entire stack for soil and rain.
                        boolean room = top.get(DustNet.DUST) < DustNet.CAPACITY;
                        while (support.isOf(BlockInit.DUST_NET)) {
                            room |= support.get(DustNet.DUST) < DustNet.CAPACITY;
                            support = chunk.getBlockState(below.move(Direction.DOWN));
                        }
                        if (nearby && room) nets.add(pos.toImmutable());
                    }
                    bed = ground(support);
                    if (useBelow) earth = bed;
                }
                boolean tree = top.isIn(BlockTags.LEAVES) || top.isOf(BlockInit.DESERT_POPLAR_LEAVES);
                if (tree) {
                    bed = treeBed(chunk, pos, below, bed);
                    earth = bed;
                }
                if (bed >= 1) interior.restored(x, z, canopy);
                if (wet || hot || earth != 0 || canopy != 0) {
                    var soil = tree || useBelow ? chunk.getBlockState(below) : top;
                    boolean rich = LoamySandBlock.isSoil(soil) || soil.isOf(BlockInit.SANDY_LOAM)
                            || soil.isOf(BlockInit.POPLAR_ROOT) || soil.isIn(BlockTags.DIRT);
                    boolean shrub = top.isIn(SHRUBS);
                    distribute(x, z, earth, canopy, wet, hot, tree && bed >= 1, shrub, rich, top.isIn(MARSH));
                }
            }
        }
    }

    private static float treeBed(Chunk chunk, BlockPos top, BlockPos.Mutable below, float fallback) {
        for (int depth = 1; depth <= 12 && top.getY() - depth >= chunk.getBottomY(); depth++) {
            var state = chunk.getBlockState(below.set(top.getX(), top.getY() - depth, top.getZ()));
            if (state.isAir() || state.isIn(BlockTags.LEAVES) || state.isIn(BlockTags.LOGS)
                    || state.isOf(BlockInit.DESERT_POPLAR_LOG)) continue;
            float bed = ground(state);
            if (bed == 0 && PlantVitality.tracked(state)) continue;
            return bed;
        }
        return fallback;
    }

    private void distribute(int x, int z, float earth, float canopy, boolean wet, boolean hot,
                            boolean tree, boolean shrub, boolean rich, boolean wetland) {
        int firstX = firstNode(x), firstZ = firstNode(z);
        for (int a = firstX; a < firstX + 4; a++) {
            float wx = weight(x, a);
            for (int b = firstZ; b < firstZ + 4; b++) {
                var surface = nodes.get(ChunkPos.toLong(a, b));
                if (surface != null) surface.add(wx * weight(z, b), earth, canopy, wet, hot, tree, shrub, rich, wetland);
            }
        }
    }

    private static float ground(BlockState state) {
        if (state.isOf(BlockInit.ASH_BLOCK)) return state.get(AshBlock.CLEANED) * .25f;
        if (state.isOf(Blocks.SAND) || state.isOf(Blocks.RED_SAND) || state.isIn(BlockTags.DIRT)
                || state.isOf(Blocks.FARMLAND) || LoamySandBlock.isSoil(state)
                || state.isOf(BlockInit.SANDY_LOAM) || state.isOf(BlockInit.BARREN_LOAM)
                || state.isOf(BlockInit.SPARSE_GRASS_BLOCK) || state.isOf(BlockInit.POPLAR_ROOT)) return 1;
        return 0;
    }

    private static float leaves(BlockState state) {
        if (state.isOf(BlockInit.EMBERBUD)) return .025f * state.get(Properties.AGE_3);
        if (state.isOf(BlockInit.CINDERMOSS)) return .04f * state.get(Properties.AGE_3);
        if (state.isOf(BlockInit.PLUMEGRASS) || state.isOf(BlockInit.SAND_CRUST)
                || state.isOf(BlockInit.OCHRE_ROSETTE) || state.isOf(BlockInit.GLASSWORT)
                || state.isOf(BlockInit.FROSTBELL) || state.isOf(BlockInit.RESURRECTION_GRASS))
            return state.get(Properties.AGE_3) / 3f;
        if (state.isOf(BlockInit.ARTEMISIA_ARENARIA)) return state.get(Properties.AGE_7) / 7f;
        if (state.isOf(BlockInit.SEA_BUCKTHORN)) return state.get(Properties.AGE_5) / 5f;
        if (state.isOf(BlockInit.BLOCK_REED) || state.isOf(BlockInit.SPARSE_GRASS_BLOCK)
                || state.isOf(Blocks.GRASS_BLOCK) || state.isOf(BlockInit.DESERT_POPLAR_LEAVES) || state.isIn(BlockTags.LEAVES)) return 1;
        if (state.isIn(SHRUBS) || state.isIn(MARSH)) return 1;
        return 0;
    }

    // Reuse the active climate chunks, including shaded plants hidden from
    // the surface heightmap. Skip entire palettes without managed plants and
    // inspect one quarter of the columns per sample. No persistent position index.
    static void healthTargets(Chunk chunk, long time, List<BlockPos> targets) {
        int x0 = chunk.getPos().getStartX(), z0 = chunk.getPos().getStartZ();
        var sections = chunk.getSectionArray();
        long sample = time / DryClimate.SURVEY_TICKS;
        for (int i = 0; i < sections.length; i++) {
            var section = sections[i];
            if (section.isEmpty() || !section.hasAny(PlantVitality::tracked)) continue;
            int y0 = chunk.getBottomY() + 16 * i;
            for (int z = 0; z < 16; z++) {
                for (int x = Math.floorMod(-sample - 2 * z, 4); x < 16; x += 4) {
                    for (int y = 0; y < 16; y++) {
                        var state = section.getBlockState(x, y, z);
                        if (!PlantVitality.tracked(state)) continue;
                        int interval = state.isOf(BlockInit.POPLAR_ROOT) ? 16
                                : PlantVitality.established(state) ? 8 : 4;
                        if (Math.floorMod(sample + x + 2 * z, interval) == 0)
                            targets.add(new BlockPos(x0 + x, y0 + y, z0 + z));
                    }
                }
            }
        }
    }
}
