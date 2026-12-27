package net.thenotfish.alkimicraft.structures;

import net.minecraft.block.Blocks;
import net.minecraft.fluid.Fluids;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.noise.SimplexNoiseSampler;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.ChunkRegion;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.Chunk;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.wonders.AshWonders;

/** The noise router closes the cave roof at Y=59. All relief above it uses world coordinates. */
public final class AshLandforms {
    private static final int CELL = 480;
    private final SimplexNoiseSampler noise;
    private final WindRelief wind;
    private final int cx, cz, peak;
    private final double angle;

    // Cells are chunk-aligned. Even the longest spur ends before the cell boundary.
    private AshLandforms(long seed, int x, int z) {
        wind = new WindRelief(seed);
        noise = new SimplexNoiseSampler(Random.create(seed ^ 0x742b97L));
        int i = Math.floorDiv(x, CELL), j = Math.floorDiv(z, CELL);
        var random = Random.create(seed ^ MathHelper.hashCode(i, 79, j));
        cx = i * CELL + 180 + random.nextInt(121);
        cz = j * CELL + 180 + random.nextInt(121);
        peak = 56 + random.nextInt(39);
        angle = random.nextDouble() * Math.PI * 2;
    }

    private double field(double x, double z, double scale) {
        return noise.sample(x / scale + noise.originX, z / scale + noise.originZ);
    }

    public static void buildSurface(ChunkRegion region, Chunk chunk) {
        if (region.toServerWorld().getRegistryKey() != AlkimiCraft.WORLD_KEY) return;
        buildSurface(region.getSeed(), chunk, spring -> region.scheduleFluidTick(spring, Fluids.LAVA, 30));
        AshWonders.scatter(region, chunk);
    }

    public static void buildSurface(long seed, Chunk chunk, java.util.function.Consumer<BlockPos> springs) {
        int x0 = chunk.getPos().getStartX(), z0 = chunk.getPos().getStartZ();
        var terrain = new AshLandforms(seed, x0, z0);
        var pos = new BlockPos.Mutable();
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int base = chunk.sampleHeightmap(Heightmap.Type.WORLD_SURFACE_WG, x, z);
                terrain.column(springs, chunk, pos.set(x0 + x, base, z0 + z));
            }
        }
        scatter(chunk, seed, Heightmap.Type.WORLD_SURFACE_WG);
    }

    /** One generation pass, never a block break or a chunk-load reroll. */
    public static void scatter(Chunk chunk, long seed, Heightmap.Type map) {
        var cp = chunk.getPos();
        var random = Random.create(seed ^ MathHelper.hashCode(cp.x, 347, cp.z));
        if (random.nextInt(5) == 0) {
            // Charred debris can host a cap on a flat. A sprout additionally
            // needs a sheltered crack beside a higher shoulder of ash or rock.
            boolean sprout = random.nextBoolean();
            for (int i = 0; i < 24; i++) {
                int x = 1 + random.nextInt(14), z = 1 + random.nextInt(14);
                var p = new BlockPos(cp.getStartX() + x, chunk.sampleHeightmap(map, x, z), cp.getStartZ() + z);
                if (!chunk.getBlockState(p).isOf(BlockInit.ASH_BLOCK) || !chunk.getBlockState(p.up()).isAir()) continue;
                var shoulder = chunk.getBlockState(p.up().west());
                if (sprout && !shoulder.isOf(BlockInit.ASH_BLOCK) && !shoulder.isOf(Blocks.BLACKSTONE)
                        && !shoulder.isOf(Blocks.BASALT)) continue;
                var site = sprout ? p.up() : litterPocket(chunk, map, p.up());
                chunk.setBlockState(site, (sprout ? BlockInit.CINDER_SPROUT : BlockInit.ASH_FUNGUS).getDefaultState(), false);
                break;
            }
        }
        for (int i = 0; i < 10; i++) {
            int x = random.nextInt(16), z = random.nextInt(16);
            var p = new BlockPos(cp.getStartX() + x, chunk.sampleHeightmap(map, x, z), cp.getStartZ() + z);
            if (chunk.getBlockState(p).isOf(BlockInit.ASH_BLOCK) && chunk.getBlockState(p.up()).isAir())
                chunk.setBlockState(p.up(), BlockInit.LOOSE_ASH.getDefaultState(), false);
        }
    }

    // The prevailing wind carries debris east. Keep the same rare generation
    // roll and first eligible flat as a fallback. Only relocate the cap inside
    // this chunk when a nearby lee pocket can collect the litter instead.
    private static BlockPos litterPocket(Chunk chunk, Heightmap.Type map, BlockPos flat) {
        int x0 = chunk.getPos().getStartX(), z0 = chunk.getPos().getStartZ();
        for (int r = 0; r <= 6; r++) {
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                int x = flat.getX() + dx - x0, z = flat.getZ() + dz - z0;
                if (x < 1 || x > 14 || z < 1 || z > 14) continue;
                int y = chunk.sampleHeightmap(map, x, z);
                if (chunk.sampleHeightmap(map, x - 1, z) <= y) continue;
                var foot = new BlockPos(x0 + x, y, z0 + z);
                var ledge = chunk.getBlockState(foot.up().west());
                if (chunk.getBlockState(foot).isOf(BlockInit.ASH_BLOCK) && chunk.getBlockState(foot.up()).isAir()
                        && (ledge.isOf(BlockInit.ASH_BLOCK) || ledge.isOf(Blocks.BASALT) || ledge.isOf(Blocks.BLACKSTONE)))
                    return foot.up();
            }
        }
        return flat;
    }

    private void column(java.util.function.Consumer<BlockPos> springs, Chunk chunk, BlockPos.Mutable pos) {
        int x = pos.getX(), z = pos.getZ(), base = pos.getY();
        double dunes = MathHelper.clamp((field(x, z, 330) + .02) * 3, 0, 1);
        int ash = (int) Math.round(3.5 + 1.6 * field(x, z, 85)
                + 1.55 * dunes * wind.height(x, z, false, 0));
        double u = (x - cx) * Math.cos(angle) + (z - cz) * Math.sin(angle);
        double v = (z - cz) * Math.cos(angle) - (x - cx) * Math.sin(angle);
        double r = Math.hypot(u * .78, v * 1.16);
        double rough = field(x, z, 47);
        double radius = r + Math.min(1, r / 60) * (13 * rough + 5 * field(x, z, 19));
        double pillar = field(Math.floorDiv(x, 3), Math.floorDiv(z, 3), 2.4);
        double slope = MathHelper.clamp((94 - radius) / 72, 0, 1);
        int rock = (int) Math.round(slope * (peak + 9 * rough + 8 * pillar));
        int lake = peak - 16;
        boolean crater = radius < 15;
        if (crater) rock = lake - 4;
        else if (radius < 21) rock = Math.max(rock, lake + 3);
        // A single spring in a notch on the downhill side feeds flowing lava.
        boolean spring = x == cx + Math.round(34 * Math.cos(angle))
                && z == cz + Math.round(34 * Math.sin(angle));
        if (u > 25 && u < 76 && Math.abs(v) < 3) {
            rock = Math.min(rock, (int) (peak * (92 - u) / 74));
        }
        int top = crater ? lake : Math.max(ash, rock) + (spring ? 1 : 0);
        for (int h = 1; h <= top; h++) {
            var block = h > rock ? BlockInit.ASH_BLOCK
                    : h % 13 < 2 ? Blocks.BLACKSTONE : Blocks.BASALT;
            if (crater && h > rock || spring && h == top) block = Blocks.LAVA;
            else if (h == rock && radius < 24 && pillar > .48) block = Blocks.MAGMA_BLOCK;
            chunk.setBlockState(pos.setY(base + h), block.getDefaultState(), false);
        }
        if (spring) springs.accept(pos.toImmutable());
    }
}
