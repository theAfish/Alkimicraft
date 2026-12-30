package net.thenotfish.alkimicraft.water;

import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.Comparator;
import java.util.PriorityQueue;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.block.PlantBlock;
import net.minecraft.fluid.FluidState;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.GameRules;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.blocks.StandingWaterBlock;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.weather.DryClimate;
import net.thenotfish.alkimicraft.world.LoadedChunks;

/** Pore water in The Dry. Dry ground needs no entry, and only damp positions are revisited.
 * The sign records contamination, the magnitude is the amount in a single block. */
public final class SoilMoisture extends PersistentState {
    private static final TagKey<Block> LINING = material("pond_lining");
    private static final Type<SoilMoisture> TYPE = new Type<>(SoilMoisture::new, SoilMoisture::read, null);
    public static final int BUCKET = 8;
    private static final Direction[] SIDES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    private static final int STEP = 30 * 20;
    private record Cell(int water, long due, boolean ponded, boolean poured) {}
    private record Puddle(int water, long due, boolean waiting, boolean physical) {}
    private record Drain(long key, long due) {}
    private final PriorityQueue<Drain> drainage = new PriorityQueue<>(Comparator.comparingLong(Drain::due));
    private final Long2ObjectOpenHashMap<Drain> scheduled = new Long2ObjectOpenHashMap<>();
    private boolean writingSurface;
    public enum Pour { PASS, PLACED, BLOCKED }
    // Manual pours run on a seconds-long clock, independent of the soil's 30 s drainage queue.
    private final Long2ObjectOpenHashMap<Puddle> puddles = new Long2ObjectOpenHashMap<>();
    // Vanilla owns these downstream blocks. Only the pour itself has a spendable water budget.
    private final LongOpenHashSet runoff = new LongOpenHashSet();
    // Index only hand-watered positions. Sending a chunk must never scan all rain-soaked soil.
    private final Long2ObjectOpenHashMap<LongOpenHashSet> patches = new Long2ObjectOpenHashMap<>();
    // Every write goes to the tail with the same delay. A flood cannot stall a server tick.
    private final Long2ObjectLinkedOpenHashMap<Cell> cells = new Long2ObjectLinkedOpenHashMap<>();

    private static TagKey<Block> material(String name) {
        return TagKey.of(RegistryKeys.BLOCK, AlkimiCraft.id("water/" + name));
    }

    static SoilMoisture get(ServerWorld world) {
        return world.getPersistentStateManager().getOrCreate(TYPE, "alkimicraft_soil_water");
    }

    public static void init() {
        PayloadTypeRegistry.playS2C().register(SurfaceWater.ID, SurfaceWater.CODEC);
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            if (world.getRegistryKey() == AlkimiCraft.WORLD_KEY) get(world).tick(world);
        });
    }

    /** Maximum pore water per block. Zero denotes impermeable or non-soil blocks. */
    public static int capacity(BlockState state) {
        return SoilProfile.of(state).capacity;
    }

    public static int at(World world, BlockPos pos) {
        if (!(world instanceof ServerWorld server) || world.getRegistryKey() != AlkimiCraft.WORLD_KEY
                || !LoadedChunks.contains(world, pos)) return 0;
        int value = get(server).amount(pos);
        return value == 0 ? 0 : Integer.signum(value) * Math.min(Math.abs(value), capacity(world.getBlockState(pos)));
    }

    int amount(BlockPos pos) {
        var cell = cells.get(pos.asLong());
        return cell == null ? 0 : cell.water;
    }

    private void store(BlockPos pos, int water, long now) {
        var old = cells.get(pos.asLong());
        store(pos, water, now, old != null && old.ponded, old != null && old.poured);
    }

    private void store(BlockPos pos, int water, long now, boolean ponded, boolean poured) {
        long key = pos.asLong();
        var old = water == 0 ? cells.remove(key)
                : cells.putAndMoveToLast(key, new Cell(water, now + STEP, ponded, poured));
        if (poured || old != null && old.poured) index(pos);
        markDirty();
    }

    private void index(BlockPos pos) {
        long chunk = ChunkPos.toLong(pos), key = pos.asLong();
        var cell = cells.get(key);
        if (puddles.containsKey(key) || cell != null && cell.poured) {
            patches.computeIfAbsent(chunk, k -> new LongOpenHashSet()).add(key);
        } else {
            var tracked = patches.get(chunk);
            if (tracked != null && tracked.remove(key) && tracked.isEmpty()) patches.remove(chunk);
        }
    }

    public static void sendChunk(ServerPlayerEntity player, ServerWorld world, ChunkPos chunk) {
        var soil = get(world);
        var tracked = soil.patches.get(chunk.toLong());
        if (tracked == null || !ServerPlayNetworking.canSend(player, SurfaceWater.ID)) return;
        for (long key : tracked) {
            var pos = BlockPos.fromLong(key);
            var layer = soil.puddles.get(key);
            int delay = layer == null ? 0 : (int) Math.max(0, layer.due - world.getTime());
            int interval = layer == null || layer.waiting ? 0 : interval(world, pos);
            ServerPlayNetworking.send(player, new SurfaceWater(pos, soil.surface(pos), interval, delay, soil.amount(pos)));
        }
    }

    public static void replaced(ServerWorld world, BlockPos pos, BlockState next) {
        var soil = get(world);
        long key = pos.asLong();
        var old = soil.cells.get(key);
        if (old == null && !soil.puddles.containsKey(key)) return;
        int limit = capacity(next);
        if (limit > 0) {
            if (old != null && Math.abs(old.water) > limit)
                soil.store(pos, Integer.signum(old.water) * limit, world.getTime());
            return;
        }
        var layer = soil.puddles.remove(key);
        if (layer != null && layer.physical) {
            var above = pos.up();
            var fluid = world.getFluidState(above).getFluid();
            world.scheduleFluidTick(above, fluid, fluid.getTickRate(world));
        }
        soil.scheduled.remove(key);
        boolean visible = layer != null || old != null && old.poured;
        soil.store(pos, 0, world.getTime());
        if (visible) {
            soil.index(pos);
            new SurfaceWater(pos.toImmutable(), 0, 0, 0, 0).send(world);
        }
    }

    // A thin planting layer in an enclosed, lined pond has nowhere to drain.
    // Loose sand on open ground still absorbs a pour, even if bedrock is shallow.
    private static boolean linedPond(World world, BlockPos soil) {
        var bed = soil.down();
        var lining = world.getBlockState(bed);
        if (!lining.isIn(LINING) || !lining.isFullCube(world, bed)) return false;
        for (var side : Direction.Type.HORIZONTAL) {
            var wall = soil.up().offset(side);
            if (!LoadedChunks.contains(world, wall) || !world.getBlockState(wall).isFullCube(world, wall)) return false;
        }
        return true;
    }

    private static boolean absorbsPour(World world, BlockPos soil) {
        if (world.getRegistryKey() != AlkimiCraft.WORLD_KEY || !LoadedChunks.contains(world, soil)) return false;
        var ground = world.getBlockState(soil);
        return capacity(ground) > 0 && !((ground.isIn(BlockTags.SAND) || ground.isOf(Blocks.DIRT))
                && linedPond(world, soil));
    }

    /** Called only after a bucket actually placed a source, never for lakes or flowing neighbors. */
    public static void placed(ServerWorld world, BlockPos surface, BlockState state) {
        int volume = SurfaceWater.volume(state);
        if (Math.abs(volume) != BUCKET || world.getBlockState(surface) != state) return;
        var soil = surface.down();
        if (absorbsPour(world, soil)) get(world).startPour(world, soil, volume, true);
    }

    /** Dew and occupied beds use the same levels without displacing a crop. */
    public static Pour pour(World world, BlockPos soil, boolean polluted) {
        if (!absorbsPour(world, soil)) return Pour.PASS;
        var ground = world.getBlockState(soil);
        var above = world.getBlockState(soil.up());
        if (above.isOf(BlockInit.STANDING_WATER)) return Pour.BLOCKED;
        if (!(world instanceof ServerWorld server)) return Pour.PLACED;
        var moisture = get(server);
        if (moisture.puddles.containsKey(soil.asLong())) return Pour.BLOCKED;
        if (above.getBlock() instanceof PlantBlock && Math.abs(moisture.amount(soil)) >= capacity(ground))
            return Pour.BLOCKED;
        if (above.isFullCube(world, soil.up()) || above.getFluidState().isStill() && !above.getFluidState().isEmpty())
            return Pour.BLOCKED;
        int volume = polluted ? -BUCKET : BUCKET;
        if (above.isAir() && !moisture.writeSurface(server, soil, volume)) return Pour.BLOCKED;
        moisture.startPour(server, soil, volume, above.isAir());
        server.spawnParticles(ParticleTypes.SPLASH, soil.getX() + .5,
                soil.getY() + 1 + SurfaceWater.fluid(volume).getHeight(), soil.getZ() + .5,
                10, .2, .03, .2, .06);
        return Pour.PLACED;
    }

    private boolean hasPour(BlockPos surface) {
        var layer = puddles.get(surface.down().asLong());
        return layer != null && layer.physical;
    }

    public static boolean isPour(World world, BlockPos surface) {
        return world instanceof ServerWorld server && world.getRegistryKey() == AlkimiCraft.WORLD_KEY
                && get(server).hasPour(surface);
    }

    public static boolean isFinite(World world, BlockPos surface) {
        if (!(world instanceof ServerWorld server) || world.getRegistryKey() != AlkimiCraft.WORLD_KEY) return false;
        var moisture = get(server);
        return moisture.runoff.contains(surface.asLong()) || moisture.hasPour(surface);
    }

    public static void flowed(ServerWorld world, BlockPos target, Direction direction, FluidState flow) {
        if (flow.isEmpty() || flow.isStill() || !isFinite(world, target.offset(direction.getOpposite()))) return;
        var actual = world.getFluidState(target);
        if (actual.isStill() || !flow.getFluid().matchesType(actual.getFluid())) return;
        var moisture = get(world);
        if (moisture.runoff.add(target.asLong())) moisture.markDirty();
    }

    // Picking up or replacing a source cancels its timer, including between two soil ticks.
    public static void surfaceChanged(ServerWorld world, BlockPos surface, FluidState old, FluidState next) {
        var moisture = get(world);
        if ((next.isStill() || !old.getFluid().matchesType(next.getFluid())) && moisture.runoff.remove(surface.asLong()))
            moisture.markDirty();
        if (moisture.writingSurface) return;
        var soil = surface.down();
        var layer = moisture.puddles.get(soil.asLong());
        if (layer != null && layer.physical) {
            moisture.puddles.remove(soil.asLong());
            moisture.markDirty();
            moisture.index(soil);
            new SurfaceWater(soil, 0, 0, 0, moisture.amount(soil)).send(world);
        }
    }

    private boolean writeSurface(ServerWorld world, BlockPos soil, int water) {
        writingSurface = true;
        try {
            return world.setBlockState(soil.up(), SurfaceWater.fluid(water).getBlockState());
        } finally {
            writingSurface = false;
        }
    }

    private static int interval(ServerWorld world, BlockPos soil) {
        return SoilProfile.of(world.getBlockState(soil)).intakeTicks;
    }

    private void startPour(ServerWorld world, BlockPos soil, int water, boolean physical) {
        int interval = interval(world, soil);
        int first = 10 + interval;
        var old = cells.get(soil.asLong());
        if (old != null && !old.poured) cells.put(soil.asLong(), new Cell(old.water, old.due, old.ponded, true));
        boolean full = Math.abs(amount(soil)) >= capacity(world.getBlockState(soil));
        puddles.put(soil.asLong(), new Puddle(water, world.getTime() + first, full, physical));
        index(soil);
        markDirty();
        new SurfaceWater(soil.toImmutable(), water, full ? 0 : interval, first, amount(soil)).send(world);
    }

    int surface(BlockPos pos) {
        var layer = puddles.get(pos.asLong());
        return layer == null ? 0 : layer.water;
    }

    // A fresh arrival must not push back a pending discharge. Each step crosses one face.
    private void schedule(long key, long due) {
        if (scheduled.containsKey(key)) return;
        var event = new Drain(key, due);
        scheduled.put(key, event);
        drainage.add(event);
    }

    private void setMoisture(ServerWorld world, BlockPos pos, int water, long now, boolean visible) {
        var old = cells.get(pos.asLong());
        boolean poured = visible || old != null && old.poured;
        store(pos, water, now, old != null && old.ponded, poured);
        var ground = world.getBlockState(pos);
        var profile = SoilProfile.of(ground);
        if (profile.drainageTicks > 0 && Math.abs(water) > profile.retained)
            schedule(pos.asLong(), now + profile.drainageTicks);
        if (water > 0 && ground.isOf(Blocks.FARMLAND) && ground.get(FarmlandBlock.MOISTURE) < FarmlandBlock.MAX_MOISTURE)
            world.setBlockState(pos, ground.with(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE));
        if (poured && !puddles.containsKey(pos.asLong())) new SurfaceWater(pos, 0, 0, 0, water).send(world);
    }

    private static int plusOne(int before, int incoming) {
        return (incoming < 0 || before < 0 ? -1 : 1) * (Math.abs(before) + 1);
    }

    private BlockPos outlet(ServerWorld world, BlockPos pos, int source) {
        int start = (pos.getX() ^ pos.getY() ^ pos.getZ()) & 3;
        for (int i = -1; i < SIDES.length; i++) {
            var target = i == -1 ? pos.down() : pos.offset(SIDES[(start + i) & 3]);
            if (!world.getWorldBorder().contains(target) || !LoadedChunks.contains(world, target)) continue;
            int occupied = Math.abs(amount(target));
            // Equal neighbors must not swap the same unit back and forth.
            if (i >= 0 && occupied + 1 >= source) continue;
            if (occupied < capacity(world.getBlockState(target))) return target;
        }
        return null;
    }

    private void drain(ServerWorld world, long now) {
        for (int i = 0; i < 128 && !drainage.isEmpty() && drainage.peek().due <= now; i++) {
            var event = drainage.remove();
            if (scheduled.get(event.key) != event) continue;
            scheduled.remove(event.key);
            var cell = cells.get(event.key);
            if (cell == null) continue;
            var pos = BlockPos.fromLong(event.key);
            if (!LoadedChunks.contains(world, pos)) {
                schedule(event.key, now + 40);
                continue;
            }
            var profile = SoilProfile.of(world.getBlockState(pos));
            if (profile.drainageTicks == 0 || Math.abs(cell.water) <= profile.retained) continue;
            var target = outlet(world, pos, Math.abs(cell.water));
            if (target == null) {
                schedule(event.key, now + Math.max(20, profile.drainageTicks));
                continue;
            }
            setMoisture(world, target, plusOne(amount(target), cell.water), now, cell.poured);
            setMoisture(world, pos, cell.water - Integer.signum(cell.water), now, cell.poured);
        }
    }

    void tickSurface(ServerWorld world, long now) {
        drain(world, now);
        if (puddles.isEmpty()) return;
        var it = puddles.long2ObjectEntrySet().fastIterator();
        while (it.hasNext()) {
            var entry = it.next();
            var layer = entry.getValue();
            if (layer.due > now) continue;
            var soil = BlockPos.fromLong(entry.getLongKey());
            if (!LoadedChunks.contains(world, soil)) continue;
            var above = soil.up();
            var cover = world.getBlockState(above);
            var profile = SoilProfile.of(world.getBlockState(soil));
            if (layer.physical && cover.isOf(BlockInit.STANDING_WATER)) {
                if (!writeSurface(world, soil, StandingWaterBlock.amount(cover))) continue;
                cover = world.getBlockState(above);
            }
            int volume = layer.physical ? SurfaceWater.volume(cover) : layer.water;
            if (volume == 0 || profile.capacity == 0 || cover.isFullCube(world, above)) {
                it.remove();
                index(soil);
                markDirty();
                new SurfaceWater(soil, 0, 0, 0, amount(soil)).send(world);
                continue;
            }
            // A previous-version save or a harvested crop can leave an unoccupied surface.
            boolean physical = layer.physical;
            if (!physical && cover.isAir()) physical = writeSurface(world, soil, volume);
            int old = amount(soil);
            boolean accepts = Math.abs(old) < profile.capacity;
            int left = accepts ? volume - Integer.signum(volume) : volume;
            if (accepts && physical && !writeSurface(world, soil, left)) continue;
            if (accepts) setMoisture(world, soil, plusOne(old, volume), now, true);
            int wet = amount(soil);
            boolean waiting = Math.abs(wet) >= profile.capacity;
            int delay = profile.intakeTicks;
            if (left == 0) {
                it.remove();
                index(soil);
            } else {
                entry.setValue(new Puddle(left, now + delay, waiting, physical));
            }
            if (layer.waiting && !accepts && physical == layer.physical) continue;
            markDirty();
            new SurfaceWater(soil, left, waiting ? 0 : delay, delay, wet).send(world);
        }
    }

    /** One delivery moistens the root zone. Overlapping channels cannot stack a dose into a source. */
    public static void irrigate(ServerWorld world, BlockPos pos) {
        if (world.getRegistryKey() != AlkimiCraft.WORLD_KEY) return;
        int dose = Math.min(4, capacity(world.getBlockState(pos)));
        var moisture = get(world);
        int old = moisture.amount(pos);
        if (old >= 0 && old < dose) moisture.setMoisture(world, pos, dose, world.getTime(), false);
    }

    // Seed a damp surface from the climate simulation's projected rain, never through a roof.
    public static void rain(ServerWorld world, BlockPos surface) {
        if (world.getRegistryKey() != AlkimiCraft.WORLD_KEY || !LoadedChunks.contains(world, surface)) return;
        var block = world.getBlockState(surface);
        if (capacity(block) == 0) {
            if (!block.getFluidState().isEmpty() || block.isFullCube(world, surface)) return;
            surface = surface.down();
        }
        var soil = get(world);
        if (LoadedChunks.contains(world, surface) && soil.amount(surface) == 0
                && capacity(world.getBlockState(surface)) > 0) soil.store(surface, 1, world.getTime());
    }

    private void tick(ServerWorld world) {
        long now = world.getTime();
        tickSurface(world, now);
        for (int i = 0; i < 128 && !cells.isEmpty(); i++) {
            long key = cells.firstLongKey();
            var cell = cells.get(key);
            if (cell.due > now) break;
            var pos = BlockPos.fromLong(key);
            if (!LoadedChunks.contains(world, pos)) {
                cells.putAndMoveToLast(key, new Cell(cell.water, now + STEP, cell.ponded, cell.poured));
                continue;
            }
            advance(world, pos);
        }
    }

    void advance(ServerWorld world, BlockPos pos) {
        var cell = cells.get(pos.asLong());
        if (cell == null) return;
        int water = cell.water;
        var profile = SoilProfile.of(world.getBlockState(pos));
        int n = Math.abs(water);
        var top = pos.up();
        var cover = world.getBlockState(top);
        if (profile.capacity == 0) {
            replaced(world, pos, world.getBlockState(pos));
            return;
        }
        // Previous saves could hold up to eight units in a single cell. Preserve the excess.
        if (n > profile.capacity && cover.isAir() && !puddles.containsKey(pos.asLong())) {
            int excess = Integer.signum(water) * (n - profile.capacity);
            if (writeSurface(world, pos, excess)) {
                startPour(world, pos, excess, true);
                setMoisture(world, pos, Integer.signum(water) * profile.capacity, world.getTime(), true);
                return;
            }
        }
        // Only migrate a source explicitly marked by the old bucket code, never a natural lake.
        if (cell.ponded && cover.getFluidState().isStill()
                && (cover.isOf(Blocks.WATER) || cover.isOf(BlockInit.TOXIC_SEWAGE))) {
            int volume = cover.isOf(BlockInit.TOXIC_SEWAGE) ? -BUCKET : BUCKET;
            startPour(world, pos, volume, true);
            store(pos, water, world.getTime(), false, true);
            return;
        }
        boolean exposed = !cover.isFullCube(world, top)
                && world.isSkyVisible(puddles.containsKey(pos.asLong()) ? top.up() : top);
        boolean rain = exposed && world.getGameRules().getBoolean(GameRules.DO_WEATHER_CYCLE)
                && DryClimate.get(world).rainAt(pos) > .01f;
        if (rain && n < profile.capacity) n++;
        else if (!rain && exposed && (profile == SoilProfile.SAND || (world.getTime() / STEP) % 2 == 0)) n--;
        setMoisture(world, pos, Integer.signum(water) * n, world.getTime(), cell.poured);
    }

    @Override public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        var list = new NbtList();
        cells.forEach((key, cell) -> {
            var entry = new NbtCompound();
            entry.putLong("pos", key);
            entry.putByte("water", (byte) cell.water);
            entry.putLong("due", cell.due);
            var event = scheduled.get(key.longValue());
            if (event != null) entry.putLong("drain", event.due);
            if (cell.ponded) entry.putBoolean("ponded", true);
            if (cell.poured) entry.putBoolean("poured", true);
            list.add(entry);
        });
        nbt.put("soil", list);
        var surface = new NbtList();
        puddles.forEach((key, layer) -> {
            var entry = new NbtCompound();
            entry.putLong("pos", key);
            entry.putByte("water", (byte) layer.water);
            entry.putLong("due", layer.due);
            if (layer.waiting) entry.putBoolean("waiting", true);
            if (layer.physical) entry.putBoolean("physical", true);
            surface.add(entry);
        });
        nbt.put("surface", surface);
        if (!runoff.isEmpty()) nbt.putLongArray("runoff", runoff.toLongArray());
        return nbt;
    }

    static SoilMoisture read(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        var result = new SoilMoisture();
        for (long key : nbt.getLongArray("runoff")) result.runoff.add(key);
        for (var element : nbt.getList("soil", NbtCompound.COMPOUND_TYPE)) {
            var entry = (NbtCompound) element;
            int water = entry.getByte("water");
            if (water != 0 && Math.abs(water) <= BUCKET)
                result.cells.put(entry.getLong("pos"), new Cell(water, entry.getLong("due"),
                        entry.getBoolean("ponded"), entry.getBoolean("poured")));
            if (Math.abs(water) > 1 && Math.abs(water) <= BUCKET)
                result.schedule(entry.getLong("pos"), entry.getLong("drain"));
        }
        for (var element : nbt.getList("surface", NbtCompound.COMPOUND_TYPE)) {
            var entry = (NbtCompound) element;
            int water = entry.getByte("water");
            if (water != 0 && Math.abs(water) <= BUCKET)
                result.puddles.put(entry.getLong("pos"), new Puddle(water, entry.getLong("due"), entry.getBoolean("waiting"), entry.getBoolean("physical")));
        }
        result.cells.forEach((key, cell) -> {
            if (cell.poured) result.index(BlockPos.fromLong(key));
        });
        result.puddles.forEach((key, layer) -> result.index(BlockPos.fromLong(key)));
        return result;
    }
}
