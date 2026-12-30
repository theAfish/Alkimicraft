package net.thenotfish.alkimicraft.weather;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashSet;
import java.util.WeakHashMap;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.StainedGlassPaneBlock;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.*;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkStatus;
import net.thenotfish.alkimicraft.blocks.BrushBarrier;
import net.thenotfish.alkimicraft.blocks.BranchSpan;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.wonders.WindFold;
import net.thenotfish.alkimicraft.world.LoadedChunks;

/** Windblown grit at body height. A canopy stops rain, but not lateral abrasion. */
public final class AshStorm {
    private AshStorm() {}
    private record Dose(long time, float load) {}
    private static final WeakHashMap<PlayerEntity, Dose> DOSES = new WeakHashMap<>();

    // The more sustained half of the existing fronts carry dangerous dust.
    public static boolean severe(long time) {
        return AshWind.duration(AshWind.front(time)) >= 2700;
    }

    public static float exposure(World world, Vec3d feet, float height, AshWind.Weather wind) {
        var probe = new BlockPos.Mutable();
        int x = MathHelper.floor(feet.x), z = MathHelper.floor(feet.z);
        int top = MathHelper.floor(feet.y + .88 * height);
        int floor = MathHelper.floor(feet.y);
        if (!world.isChunkLoaded(x >> 4, z >> 4)) return 0;
        if (world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z) > top) {
            var search = new Openings(world, x, z);
            if (!search.reachesOutside(probe, top) && (floor == top || !search.reachesOutside(probe, floor))) return 0;
        }
        return .50f * ray(world, feet, height, wind.angle(), probe)
                + .25f * ray(world, feet, height, wind.angle() - .38, probe)
                + .25f * ray(world, feet, height, wind.angle() + .38, probe);
    }

    // A roof leaves sideways access to grit. Look for a connected open column
    // without crossing diagonal cracks or treating an unloaded chunk as outdoors.
    // Only covered samples pay for this search. The short rays still set strength.
    private static final class Openings {
        private static final int REACH = 16;
        private static final int WIDTH = REACH * 2 + 1;
        private static final int[] STEPS = {1, -1, WIDTH, -WIDTH};
        private final World world;
        private final int x, z;
        private final Chunk[] chunks = new Chunk[9];
        private final BitSet seen = new BitSet(WIDTH * WIDTH);
        private final int[] queue = new int[1 + 2 * REACH * (REACH + 1)]; // Diamond of reachable cells.

        Openings(World world, int x, int z) {
            this.world = world;
            this.x = x;
            this.z = z;
        }

        // The two horizontal slices share at most 3x3 chunks for this sample only.
        private Chunk chunk(int cx, int cz) {
            int index = 4 + (cx - (x >> 4)) + 3 * (cz - (z >> 4));
            if (chunks[index] == null && world.isChunkLoaded(cx, cz))
                chunks[index] = world.getChunk(cx, cz, ChunkStatus.FULL, false);
            return chunks[index];
        }

        private boolean sealed(BlockState state, BlockPos pos) {
            if (state.isAir() || WindFold.matches(state)) return false;
            if (state.getBlock() instanceof DoorBlock) return !state.get(Properties.OPEN);
            return state.isFullCube(world, pos) || state.isOf(Blocks.GLASS_PANE)
                    || state.getBlock() instanceof StainedGlassPaneBlock;
        }

        boolean reachesOutside(BlockPos.Mutable probe, int y) {
            seen.clear();
            int head = 0, tail = 1;
            queue[0] = WIDTH * WIDTH / 2;
            seen.set(queue[0]);
            for (int distance = 1; distance <= REACH && head < tail; distance++) {
                int end = tail;
                while (head < end) {
                    int cell = queue[head++];
                    for (int step : STEPS) {
                        int next = cell + step;
                        if (seen.get(next)) continue;
                        seen.set(next);
                        int nx = x + next % WIDTH - REACH, nz = z + next / WIDTH - REACH;
                        var chunk = chunk(nx >> 4, nz >> 4);
                        if (chunk == null) continue;
                        probe.set(nx, y, nz);
                        if (sealed(chunk.getBlockState(probe), probe)) continue;
                        if (chunk.sampleHeightmap(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, nx & 15, nz & 15) < y)
                            return true;
                        queue[tail++] = next;
                    }
                }
            }
            return false;
        }
    }

    private static float ray(World world, Vec3d feet, float h, double angle, BlockPos.Mutable p) {
        double dx = Math.cos(angle), dz = Math.sin(angle);
        double step = 1 / Math.max(Math.abs(dx), Math.abs(dz));
        int floor = MathHelper.floor(feet.y);
        int top = MathHelper.floor(feet.y + .88 * h);
        float ankle = 1, waist = 1, face = 1;
        float ankleFolds = 1, waistFolds = 1, faceFolds = 1;
        for (int i = 1; i <= 6; i++) {
            double x = feet.x - dx * step * i, z = feet.z - dz * step * i;
            p.set(x, feet.y, z);
            if (!LoadedChunks.contains(world, p)) break;
            float falloff = 1 - (i - 1) * .15f;
            for (int y = floor; y <= top; y++) {
                p.setY(y);
                var state = world.getBlockState(p);
                if (state.isAir()) continue;
                if (WindFold.matches(state)) {
                    float through = WindFold.transmission(state, p, i, dx, dz);
                    double low = y - feet.y;
                    double high = low + WindFold.height(state, p);
                    if (low <= .08 * h && high > .08 * h) ankleFolds = WindFold.combine(ankleFolds, through);
                    if (low <= .50 * h && high > .50 * h) waistFolds = WindFold.combine(waistFolds, through);
                    if (low <= .88 * h && high > .88 * h) faceFolds = WindFold.combine(faceFolds, through);
                    continue;
                }
                if (BrushBarrier.hasGrid(state)) {
                    if (y == floor && i <= 3) {
                        float through = 1 - BrushBarrier.shelter(state, i, dx, dz);
                        double lip = floor + 3.0 / 16 - feet.y;
                        if (.08 * h <= lip) ankle = Math.min(ankle, through);
                        if (.50 * h <= lip) waist = Math.min(waist, through);
                        if (.88 * h <= lip) face = Math.min(face, through);
                    }
                    continue;
                }
                var shape = state.getCollisionShape(world, p);
                if (shape.isEmpty()) continue;
                double low = y + shape.getMin(Direction.Axis.Y) - feet.y;
                double high = y + shape.getMax(Direction.Axis.Y) - feet.y;
                float through = 1 - falloff * (state.getBlock() instanceof BranchSpan span && span.screen()
                        ? span.shelter(state, dx, dz) : state.isOf(BlockInit.STONE_PILE) ? .84f :
                        state.isFullCube(world, p) ? .96f : .66f);
                if (low <= .08 * h && high >= .08 * h) ankle = Math.min(ankle, through);
                if (low <= .50 * h && high >= .50 * h) waist = Math.min(waist, through);
                if (low <= .88 * h && high >= .88 * h) face = Math.min(face, through);
            }
        }
        return .18f * Math.min(ankle, ankleFolds) + .32f * Math.min(waist, waistFolds)
                + .50f * Math.min(face, faceFolds);
    }

    static void tick(ServerWorld world, boolean running) {
        long now = world.getTime();
        if (!running || now % 5 != 0 || !severe(now)) return;
        var weather = AshWind.forecast(now);
        if (weather.storm() < .45f) return;
        // Overlapping player searches must not process the same item twice,
        // including items that were sheltered or wet on the first pass.
        var checked = new HashSet<ItemEntity>();
        var nearby = new ArrayList<ItemEntity>();
        var climate = DryClimate.get(world);
        for (var player : world.getPlayers()) {
            if (player.isSpectator()) continue;
            if (susceptible(player)) {
                float load = weather.storm() * exposure(world, player.getPos(), player.getHeight(), weather)
                        * (1 - climate.rainAt(player.getBlockPos()));
                abrade(player, now, load);
            }
            nearby.clear();
            world.collectEntitiesByType(EntityType.ITEM, player.getBoundingBox().expand(18, 6, 18),
                    e -> e.isOnGround() && light(e) && !checked.contains(e), nearby, 24);
            for (var e : nearby) {
                checked.add(e);
                if (climate.rainAt(e.getBlockPos()) <= .01f) push(e, weather);
            }
        }
    }

    private static boolean susceptible(PlayerEntity player) {
        return !player.isCreative() && player.isAlive() && !player.isTouchingWater()
                && !player.hasStatusEffect(StatusEffects.SLOW_FALLING);
    }

    static void abrade(PlayerEntity player, long now, float load) {
        var old = DOSES.get(player);
        float prev = old == null || old.time != now - 5 ? 0 : old.load;
        // Four observations per second. A fresh dose requires at least 12 s.
        float total = load > .8f ? prev + load : Math.max(0, prev - 4);
        if (total >= 48) {
            float damage = Math.min(1f, player.getHealth() - 4f);
            if (damage > 0) player.damage(player.getDamageSources().generic(), damage);
            total = 0;
        }
        DOSES.put(player, new Dose(now, total));
    }

    private static boolean light(ItemEntity item) {
        var stack = item.getStack();
        return stack.isOf(ItemInit.ASH) || stack.isOf(ItemInit.PLANT_ASH) || stack.isOf(Items.FEATHER)
                || stack.isOf(Items.STICK) || stack.isOf(Items.STRING);
    }

    static boolean push(ItemEntity item, AshWind.Weather wind) {
        if (wind.storm() < .45f || !light(item) || item.isTouchingWater() || item.isRemoved()) return false;
        var world = item.getWorld();
        var pos = item.getPos();
        double dx = wind.x(), dz = wind.z();
        var to = BlockPos.ofFloored(pos.x + dx, pos.y, pos.z + dz);
        if (!LoadedChunks.contains(world, to) || !world.isAir(to)) return false;
        var floor = to.down();
        if (!world.getBlockState(floor).isSideSolidFullSquare(world, floor, Direction.UP)) return false;
        float force = wind.storm() * exposure(world, pos, item.getHeight(), wind);
        if (force < .42f || item.getVelocity().horizontalLengthSquared() > .01) return false;
        item.addVelocity(.082 * force * dx, 0, .082 * force * dz);
        item.velocityModified = true;
        return true;
    }
}
