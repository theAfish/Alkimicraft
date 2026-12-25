package net.thenotfish.alkimicraft.weather;

import java.util.ArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.GameRules;
import net.minecraft.world.Heightmap;
import net.minecraft.world.PersistentState;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkStatus;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.blocks.AshBlock;
import net.thenotfish.alkimicraft.blocks.PlumeDew;
import net.thenotfish.alkimicraft.blocks.entities.WoodenBarrelEntity;
import net.thenotfish.alkimicraft.init.BlockInit;

/** Local surface weather. The same overlapping footprints measure the landscape
 * and reconstruct the air at a plant. Unloaded terrain is never fetched. */
public final class DryClimate extends PersistentState {
    private static final Type<DryClimate> TYPE = new Type<>(DryClimate::new, DryClimate::read, null);
    private final Long2ObjectMap<SurfaceClimate> cells = new Long2ObjectOpenHashMap<>();
    private static final int STEP = 3;
    private static final int RADIUS = 2 * STEP;
    // Four neighboring nodes per axis. Both the weight sum and the sum of squares
    // stay constant as a patch moves, so a plot on a grid line gets no extra rain.
    private static final float[] WEIGHTS = new float[RADIUS + 1];
    static {
        for (int d = 0; d < RADIUS; d++) WEIGHTS[d] = (float) ((1 + Math.cos(Math.PI * d / RADIUS)) / 4);
    }

    static int firstNode(int coordinate) {
        return Math.floorDiv(coordinate, STEP) - 1;
    }

    static float weight(int coordinate, int node) {
        return WEIGHTS[Math.abs(coordinate - node * STEP)];
    }

    public static void init() {
        PayloadTypeRegistry.playS2C().register(Report.ID, Report.CODEC);
        PayloadTypeRegistry.playS2C().register(RainField.ID, RainField.CODEC);
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            if (world.getRegistryKey() != AlkimiCraft.WORLD_KEY || world.getPlayers().isEmpty()) return;
            boolean running = world.getGameRules().getBoolean(GameRules.DO_WEATHER_CYCLE);
            if (running && world.getTime() % 100 == 0) {
                var centers = new HashSet<ChunkPos>();
                for (var player : world.getPlayers()) centers.add(player.getChunkPos());
                get(world).advance(world, centers);
            }
            if (world.getTime() % 20 == 0) {
                var climate = get(world);
                for (var player : world.getPlayers()) {
                    ServerPlayNetworking.send(player, climate.report(world, player.getBlockPos()));
                    ServerPlayNetworking.send(player, climate.rainField(player.getBlockPos()));
                }
            }
        });
    }

    public static DryClimate get(ServerWorld world) {
        return world.getPersistentStateManager().getOrCreate(TYPE, "alkimicraft_climate");
    }

    public record Report(float temperature, float humidity, float rain, float ground, float cover)
            implements CustomPayload {
        public static final Id<Report> ID = new Id<>(AlkimiCraft.id("local_climate"));
        public static final PacketCodec<RegistryByteBuf, Report> CODEC = PacketCodec.tuple(
                PacketCodecs.FLOAT, Report::temperature, PacketCodecs.FLOAT, Report::humidity,
                PacketCodecs.FLOAT, Report::rain, PacketCodecs.FLOAT, Report::ground,
                PacketCodecs.FLOAT, Report::cover, Report::new);
        @Override public Id<Report> getId() { return ID; }
    }

    // Quantize the same 3-block nodes used by the server, once a second.
    // The extra nodes cover the interpolation footprint beyond the visible rain.
    public record RainField(int firstX, int firstZ, byte[] rates) implements CustomPayload {
        static final int SIDE = 13;
        public static final Id<RainField> ID = new Id<>(AlkimiCraft.id("rain_field"));
        public static final PacketCodec<RegistryByteBuf, RainField> CODEC = PacketCodec.tuple(
                PacketCodecs.VAR_INT, RainField::firstX, PacketCodecs.VAR_INT, RainField::firstZ,
                PacketCodecs.BYTE_ARRAY, RainField::rates, RainField::new);
        @Override public Id<RainField> getId() { return ID; }

        public float at(int x, int z) {
            int a = firstNode(x), b = firstNode(z);
            if (rates.length == 0 || a < firstX || b < firstZ
                    || a + 3 >= firstX + SIDE || b + 3 >= firstZ + SIDE) return 0;
            float rain = 0;
            for (int i = a; i < a + 4; i++)
                for (int j = b; j < b + 4; j++)
                    rain += weight(x, i) * weight(z, j) * (rates[(i - firstX) * SIDE + j - firstZ] & 255);
            return rain / 255f;
        }
    }

    RainField rainField(BlockPos pos) {
        int a = firstNode(pos.getX() - 12), b = firstNode(pos.getZ() - 12);
        byte[] rates = new byte[RainField.SIDE * RainField.SIDE];
        boolean wet = false;
        for (int i = 0; i < rates.length; i++) {
            var air = cells.get(ChunkPos.toLong(a + i / RainField.SIDE, b + i % RainField.SIDE));
            if (air == null) continue;
            rates[i] = (byte) Math.round(255 * air.rain());
            wet |= rates[i] != 0;
        }
        return new RainField(a, b, wet ? rates : new byte[0]);
    }

    /** On exposed stone, damp air and wind speed the release of mineral grains. */
    public static int weatheringSeconds(ServerWorld world, BlockPos pos) {
        var air = get(world).report(world, pos);
        return Math.round(85 - 40 * air.humidity() - 12 * AshWind.strength(world, pos));
    }

    public Report report(ServerWorld world, BlockPos pos) {
        return report(world.getTimeOfDay(), pos);
    }

    Report report(long day, BlockPos pos) {
        var air = sample(pos);
        return new Report(air.temperature(day, pos.getY()), air.humidity(day, pos.getY()),
                air.rain(), air.ground(), air.cover());
    }

    public SurfaceClimate sample(BlockPos pos) {
        int x = pos.getX(), z = pos.getZ();
        int firstX = firstNode(x), firstZ = firstNode(z);
        float ground = 0, cover = 0, vapor = 0, heat = 0, rain = 0;
        for (int i = firstX; i < firstX + 4; i++) {
            for (int k = firstZ; k < firstZ + 4; k++) {
                var air = cells.get(ChunkPos.toLong(i, k));
                if (air == null) continue;
                float w = weight(x, i) * weight(z, k);
                ground += w * air.ground();
                cover += w * air.cover();
                vapor += w * air.vapor();
                heat += w * air.heat();
                rain += w * air.rain();
            }
        }
        return new SurfaceClimate(ground, cover, vapor, heat, rain);
    }

    private static float ground(BlockState state) {
        if (state.isOf(BlockInit.ASH_BLOCK)) return state.get(AshBlock.CLEANED) * .25f;
        if (state.isOf(Blocks.SAND) || state.isOf(Blocks.RED_SAND) || state.isIn(BlockTags.DIRT)
                || state.isOf(Blocks.FARMLAND) || state.isOf(BlockInit.LOAMY_SAND)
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
                || state.isOf(Blocks.GRASS_BLOCK) || state.isIn(BlockTags.LEAVES)) return 1;
        return 0;
    }

    static final class Surface {
        float sand, plants, water, lava;
        void add(float weight, float earth, float canopy, boolean wet, boolean hot) {
            // A fully covered surface contributes one unit at each node.
            float w = weight / (STEP * STEP);
            sand += earth * w;
            plants += canopy * w;
            if (wet) water += w;
            if (hot) lava += w;
        }
    }

    private static void survey(Chunk chunk, Long2ObjectMap<Surface> nodes, List<BlockPos> collectors,
                               List<BlockPos> plumes) {
        var p = new BlockPos.Mutable();
        int x0 = chunk.getPos().getStartX(), z0 = chunk.getPos().getStartZ();
        for (int i = 0; i < 16; i++) {
            for (int j = 0; j < 16; j++) {
                int x = x0 + i, z = z0 + j;
                int y = chunk.sampleHeightmap(Heightmap.Type.WORLD_SURFACE, i, j);
                p.set(x, y, z);
                var top = chunk.getBlockState(p);
                // A bare ash column contributes zero and is by far the common case.
                if (top.isOf(BlockInit.ASH_BLOCK) && top.get(AshBlock.CLEANED) == 0) continue;
                if (collectors != null && (top.isOf(BlockInit.WOODEN_BARREL)
                        || top.isOf(BlockInit.WOODEN_BARREL_SEWAGE))) collectors.add(p.toImmutable());
                if (plumes != null && top.isOf(BlockInit.PLUMEGRASS) && top.get(Properties.AGE_3) == 3)
                    plumes.add(p.toImmutable());
                boolean wet = top.getFluidState().isIn(FluidTags.WATER);
                boolean hot = top.isOf(Blocks.MAGMA_BLOCK) || top.getFluidState().isIn(FluidTags.LAVA);
                float canopy = leaves(top);
                float earth = ground(top);
                if (earth == 0 && (wet || canopy > 0 || !top.isFullCube(chunk, p)))
                    earth = ground(chunk.getBlockState(p.down()));
                if (!wet && !hot && earth == 0 && canopy == 0) continue;
                int firstX = firstNode(x), firstZ = firstNode(z);
                for (int a = firstX; a < firstX + 4; a++) {
                    for (int b = firstZ; b < firstZ + 4; b++) {
                        var surface = nodes.get(ChunkPos.toLong(a, b));
                        if (surface != null) surface.add(weight(x, a) * weight(z, b), earth, canopy, wet, hot);
                    }
                }
            }
        }
    }

    // A 7x7 stencil on the 3-block grid. The separable cosine goes to zero at
    // 12 blocks. Multiply by the area per node to express support in mature plants.
    private static final float[] WINDOW = {1, .8535534f, .5f, .1464466f};

    static float smooth(float t) {
        float x = Math.clamp(t, 0f, 1f);
        return x * x * (3 - 2 * x);
    }

    static float support(Long2ObjectMap<Surface> nodes, int a, int b) {
        float sum = 0;
        for (int i = -3; i <= 3; i++) {
            for (int k = -3; k <= 3; k++) {
                var s = nodes.get(ChunkPos.toLong(a + i, b + k));
                if (s == null || s.plants == 0) continue;
                // Isolated shoots on bare ash have little transpiring surface.
                float connected = Math.min(1f, 4 * s.plants) * Math.min(1f, 2 * s.sand);
                sum += WINDOW[Math.abs(i)] * WINDOW[Math.abs(k)] * s.plants * connected;
            }
        }
        return sum * STEP * STEP;
    }

    // Let neighboring air cool and humidify before a rain column can form.
    // Read the old state for every node so hash iteration order cannot affect weather.
    float lift(Long2ObjectMap<Surface> nodes, int a, int b, float ambient, float front) {
        float area = support(nodes, a, b);
        if (area <= 18) return 0;
        float humid = 0, mass = 0;
        for (int i = -3; i <= 3; i++) {
            for (int k = -3; k <= 3; k++) {
                long key = ChunkPos.toLong(a + i, b + k);
                var s = nodes.get(key);
                if (s == null || s.plants == 0) continue;
                float w = WINDOW[Math.abs(i)] * WINDOW[Math.abs(k)] * s.plants;
                var air = cells.getOrDefault(key, SurfaceClimate.ASH);
                humid += w * air.surplus(ambient, front);
                mass += w;
            }
        }
        return smooth((area - 18) / 26) * smooth((humid / mass + .06f) / .22f);
    }

    // A single step per distinct area even when two players share a farm.
    void advance(ServerWorld world, Set<ChunkPos> centers) {
        if (world.getRegistryKey() != AlkimiCraft.WORLD_KEY) return;
        step(world, centers, world.getTime(), world.getTimeOfDay());
    }

    void step(ServerWorld world, Set<ChunkPos> centers, long time, long day) {
        var nodes = new Long2ObjectOpenHashMap<Surface>();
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
        var collectors = new ArrayList<BlockPos>();
        var plumes = new ArrayList<BlockPos>();
        for (var c : chunks) {
            var chunk = world.getChunk(c.x, c.z, ChunkStatus.FULL, false);
            if (chunk == null) continue;
            boolean nearby = active.contains(c);
            survey(chunk, nodes, nearby ? collectors : null, nearby ? plumes : null);
        }
        evolve(world, nodes, time, day);
        for (var target : collectors) collect(world, target, sample(target).rain());
        for (var target : plumes) PlumeDew.observe(world, target, report(day, target));
    }

    private void evolve(ServerWorld world, Long2ObjectMap<Surface> nodes, long time, long day) {
        var weather = AshWind.forecast(time);
        var changes = new Long2ObjectOpenHashMap<SurfaceClimate>();
        for (var node : nodes.long2ObjectEntrySet()) {
            long key = node.getLongKey();
            var s = node.getValue();
            if (s.sand + s.plants + s.water + s.lava == 0 && !cells.containsKey(key)) continue;
            int x = ChunkPos.getPackedX(key) * STEP, z = ChunkPos.getPackedZ(key) * STEP;
            int reach = RADIUS - 1;
            if (!world.isRegionLoaded(x - reach, 0, z - reach, x + reach, 0, z + reach)) continue;
            int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
            var p = new BlockPos(x, y, z);
            float wind = AshWind.strength(world, p, weather);
            float front = (float) Math.sin((time - x * 2 - z) / 1800.0);
            var old = cells.getOrDefault(key, SurfaceClimate.ASH);
            float ambient = SurfaceClimate.baseline(day, y);
            float regional = s.plants > 0 ? lift(nodes, x / STEP, z / STEP, ambient, front) : 0;
            var now = old.evolve(s.sand, s.plants, s.water, s.lava, wind,
                    ambient, front, weather.storm(), regional);
            if (!old.equals(now)) changes.put(key, now);
        }
        for (var change : changes.long2ObjectEntrySet()) {
            if (change.getValue().equals(SurfaceClimate.ASH)) cells.remove(change.getLongKey());
            else cells.put(change.getLongKey(), change.getValue());
        }
        if (!changes.isEmpty()) markDirty();
    }

    public static boolean exposed(ServerWorld world, BlockPos pos) {
        // WORLD_SURFACE also stops collection under transparent roofs.
        return world.getTopY(Heightmap.Type.WORLD_SURFACE, pos.getX(), pos.getZ()) == pos.getY() + 1;
    }

    static void collect(ServerWorld world, BlockPos pos, float rain) {
        if (rain <= .01f || !exposed(world, pos)) return;
        var state = world.getBlockState(pos);
        if (!state.isOf(BlockInit.WOODEN_BARREL) && !state.isOf(BlockInit.WOODEN_BARREL_SEWAGE)) return;
        int level = state.isOf(BlockInit.WOODEN_BARREL) ? 0 : state.get(Properties.LEVEL_3);
        if (level < 3 && world.getBlockEntity(pos) instanceof WoodenBarrelEntity barrel
                && barrel.isEmpty() && barrel.catchRain(rain)) {
            world.setBlockState(pos, BlockInit.WOODEN_BARREL_SEWAGE.getDefaultState()
                    .with(Properties.LEVEL_3, level + 1));
        }
    }

    // A prepared planting bed for deliberate irrigation with dew. Rain never fills it.
    public static boolean basin(ServerWorld world, BlockPos target) {
        if (world.getRegistryKey() != AlkimiCraft.WORLD_KEY || !world.isChunkLoaded(target)
                || !world.isAir(target) || !world.getBlockState(target.down()).isOf(Blocks.SAND)
                || world.getTopY(Heightmap.Type.WORLD_SURFACE, target.getX(), target.getZ()) != target.getY())
            return false;
        for (var dir : Direction.Type.HORIZONTAL) {
            var wall = target.offset(dir);
            if (!world.isChunkLoaded(wall) || !world.getBlockState(wall).isFullCube(world, wall)) return false;
        }
        return true;
    }

    @Override public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        var entries = new NbtList();
        cells.forEach((key, cell) -> {
            var tag = new NbtCompound();
            tag.putLong("node", key);
            tag.putFloat("ground", cell.ground());
            tag.putFloat("cover", cell.cover());
            tag.putFloat("vapor", cell.vapor());
            tag.putFloat("heat", cell.heat());
            tag.putFloat("rain", cell.rain());
            entries.add(tag);
        });
        nbt.put("cells", entries);
        return nbt;
    }

    static DryClimate read(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        var climate = new DryClimate();
        var entries = nbt.getList("cells", NbtCompound.COMPOUND_TYPE);
        for (int i = 0; i < entries.size(); i++) {
            var tag = entries.getCompound(i);
            climate.cells.put(tag.getLong("node"), new SurfaceClimate(tag.getFloat("ground"),
                    tag.getFloat("cover"), tag.getFloat("vapor"), tag.getFloat("heat"), tag.getFloat("rain")));
        }
        return climate;
    }
}
