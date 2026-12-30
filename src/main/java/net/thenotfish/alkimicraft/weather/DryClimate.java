package net.thenotfish.alkimicraft.weather;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMaps;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.GameRules;
import net.minecraft.world.Heightmap;
import net.minecraft.world.PersistentState;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.blocks.BrushBarrier;
import net.thenotfish.alkimicraft.blocks.DustNet;
import net.thenotfish.alkimicraft.blocks.PlumeDew;
import net.thenotfish.alkimicraft.blocks.PlantVitality;
import net.thenotfish.alkimicraft.blocks.entities.WoodenBarrelEntity;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.water.SoilMoisture;
import net.thenotfish.alkimicraft.weather.ClimateSurvey.Surface;
import net.thenotfish.alkimicraft.world.LoadedChunks;

/** Local surface weather. The same overlapping footprints measure the landscape
 * and reconstruct the air at a plant. Unloaded terrain is never fetched. */
public final class DryClimate extends PersistentState {
    private static final Type<DryClimate> TYPE = new Type<>(DryClimate::new, DryClimate::read, null);
    private final Long2ObjectMap<SurfaceClimate> cells = new Long2ObjectOpenHashMap<>();
    // Nodes retain the cloud budget. These sparse tiles hold only rain that
    // reached the ground in the most recent survey, shared by all consumers.
    private Long2ObjectMap<byte[]> showers = new Long2ObjectOpenHashMap<>();
    static final int SURVEY_TICKS = 100;
    static final int STEP = 3;
    static final int RADIUS = 2 * STEP;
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
        ClimateMap.init();
        PayloadTypeRegistry.playS2C().register(Report.ID, Report.CODEC);
        PayloadTypeRegistry.playS2C().register(RainField.ID, RainField.CODEC);
        ServerTickEvents.END_WORLD_TICK.register(DryClimate::tick);
    }

    private static void tick(ServerWorld world) {
        if (world.getRegistryKey() != AlkimiCraft.WORLD_KEY || world.getPlayers().isEmpty()) return;
        boolean running = world.getGameRules().getBoolean(GameRules.DO_WEATHER_CYCLE);
        AshStorm.tick(world, running);
        long time = world.getTime();
        if (running && time % SURVEY_TICKS == 0) {
            var centers = new HashSet<ChunkPos>();
            for (var player : world.getPlayers()) centers.add(player.getChunkPos());
            get(world).advance(world, centers);
        }
        // A paused climate still needs to follow players across the saved field.
        if (time % 20 == 0) get(world).sendConditions(world);
    }

    private void sendConditions(ServerWorld world) {
        for (var player : world.getPlayers()) {
            var pos = player.getBlockPos();
            ServerPlayNetworking.send(player, conditions(world.getTimeOfDay(), pos));
            ServerPlayNetworking.send(player, rainField(pos));
        }
    }

    public static DryClimate get(ServerWorld world) {
        return world.getPersistentStateManager().getOrCreate(TYPE, "alkimicraft_climate");
    }

    public record Report(float temperature, float humidity, float rain, float ground, float cover,
                         float storage, float clarity)
            implements CustomPayload {
        public static final Id<Report> ID = new Id<>(AlkimiCraft.id("local_climate"));
        public Report(float temperature, float humidity, float rain, float ground, float cover) {
            this(temperature, humidity, rain, ground, cover, 0, 0);
        }
        public static final PacketCodec<RegistryByteBuf, Report> CODEC = PacketCodec.of((r, buf) -> {
            buf.writeFloat(r.temperature).writeFloat(r.humidity).writeFloat(r.rain).writeFloat(r.ground)
                    .writeFloat(r.cover).writeFloat(r.storage).writeFloat(r.clarity);
        }, buf -> new Report(buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(),
                buf.readFloat(), buf.readFloat(), buf.readFloat()));
        @Override public Id<Report> getId() { return ID; }
    }

    // A single byte per ground column. A second interpolation on the client
    // would spill drops into the dry rim and across holes in the canopy.
    public record RainField(int firstX, int firstZ, byte[] rates) implements CustomPayload {
        static final int SIDE = 25;
        private static final byte[] DRY = new byte[0];
        public static final Id<RainField> ID = new Id<>(AlkimiCraft.id("rain_field"));
        public static final PacketCodec<RegistryByteBuf, RainField> CODEC = PacketCodec.tuple(
                PacketCodecs.VAR_INT, RainField::firstX, PacketCodecs.VAR_INT, RainField::firstZ,
                PacketCodecs.byteArray(SIDE * SIDE), RainField::rates, RainField::new);
        @Override public Id<RainField> getId() { return ID; }

        public float at(int x, int z) {
            int i = x - firstX, j = z - firstZ;
            if (rates.length != SIDE * SIDE || i < 0 || j < 0 || i >= SIDE || j >= SIDE) return 0;
            return intensity(rates[i * SIDE + j]);
        }
    }

    private static float intensity(byte rate) {
        return Byte.toUnsignedInt(rate) / 255f;
    }

    /** Ground rain is already projected. Reading it never needs an air sample. */
    public float rainAt(BlockPos pos) {
        int x = pos.getX(), z = pos.getZ();
        var rates = showers.get(ChunkPos.toLong(x >> 4, z >> 4));
        return rates == null ? 0 : intensity(rates[RainInterior.chunkIndex(x, z)]);
    }

    RainField rainField(BlockPos pos) {
        int side = RainField.SIDE;
        int firstX = pos.getX() - side / 2, firstZ = pos.getZ() - side / 2;
        int endX = firstX + side, endZ = firstZ + side;
        byte[] rates = RainField.DRY;
        if (showers.isEmpty()) return new RainField(firstX, firstZ, rates);

        // Intersect at most nine chunks. Stored rows run along X, while the
        // wire format advances Z first. Keep the empty packet for dry windows.
        for (int x0 = firstX & ~15; x0 < endX; x0 += 16) {
            for (int z0 = firstZ & ~15; z0 < endZ; z0 += 16) {
                var tile = showers.get(ChunkPos.toLong(x0 >> 4, z0 >> 4));
                if (tile == null) continue;
                for (int x = Math.max(x0, firstX); x < Math.min(x0 + 16, endX); x++) {
                    for (int z = Math.max(z0, firstZ); z < Math.min(z0 + 16, endZ); z++) {
                        byte rate = tile[RainInterior.chunkIndex(x, z)];
                        if (rate == 0) continue;
                        if (rates.length == 0) rates = new byte[side * side];
                        rates[(x - firstX) * side + z - firstZ] = rate;
                    }
                }
            }
        }
        return new RainField(firstX, firstZ, rates);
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
        float temperature = air.temperature(day, pos.getY());
        return new Report(temperature, air.humidityAt(temperature),
                air.rain(), air.ground(), air.cover(), air.storage(), air.clarity());
    }

    // Sky is a broad view, not the single column under the camera. Missing
    // cells are dusty. This is sampled once per player per second, never per plant.
    Report conditions(long day, BlockPos pos) {
        var r = report(day, pos);
        int x = pos.getX(), z = pos.getZ();
        int a = Math.floorDiv(x, STEP), b = Math.floorDiv(z, STEP);
        float clean = 0;
        for (int i = a - 4; i <= a + 5; i++) {
            float wx = 15 - Math.abs(x - STEP * i);
            for (int j = b - 4; j <= b + 5; j++) {
                var cell = cells.get(ChunkPos.toLong(i, j));
                if (cell != null) clean += wx * (15 - Math.abs(z - STEP * j)) * cell.clarity();
            }
        }
        return new Report(r.temperature, r.humidity, r.rain, r.ground, r.cover, r.storage, clean / (75 * 75));
    }

    public SurfaceClimate sample(BlockPos pos) {
        if (cells.isEmpty() && showers.isEmpty()) return SurfaceClimate.ASH;
        int x = pos.getX(), z = pos.getZ();
        int firstX = firstNode(x), firstZ = firstNode(z);
        float ground = 0, cover = 0, vapor = 0, heat = 0, cloud = 0, storage = 0, clarity = 0;
        for (int i = firstX; i < firstX + 4; i++) {
            float wx = weight(x, i);
            for (int k = firstZ; k < firstZ + 4; k++) {
                var air = cells.get(ChunkPos.toLong(i, k));
                if (air == null) continue;
                float w = wx * weight(z, k);
                ground += w * air.ground();
                cover += w * air.cover();
                vapor += w * air.vapor();
                heat += w * air.heat();
                cloud += w * air.cloud();
                storage += w * air.storage();
                clarity += w * air.clarity();
            }
        }
        return new SurfaceClimate(ground, cover, vapor, heat, rainAt(pos), cloud, storage, clarity);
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
    private float lift(Long2ObjectMap<Surface> nodes, int a, int b, float ambient, float front, float area) {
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
        return mass == 0 ? 0 : smooth((area - 18) / 13) * smooth((humid / mass + .018f) / .04f);
    }

    // A single step per distinct area even when two players share a farm.
    void advance(ServerWorld world, Set<ChunkPos> centers) {
        if (world.getRegistryKey() != AlkimiCraft.WORLD_KEY) return;
        step(world, centers, world.getTime(), world.getTimeOfDay());
    }

    @FunctionalInterface
    interface Wind {
        float at(ServerWorld world, BlockPos pos, AshWind.Weather forecast);
    }

    void step(ServerWorld world, Set<ChunkPos> centers, long time, long day) {
        step(world, centers, time, day, AshWind::strength);
    }

    void step(ServerWorld world, Set<ChunkPos> centers, long time, long day, Wind wind) {
        var survey = new ClimateSurvey(world, centers, time);
        var weather = AshWind.forecast(time);
        evolve(world, survey.nodes, time, day, weather, wind);
        projectRain(world, survey);
        if (time % 600 == 0 && world.getRegistryKey() == AlkimiCraft.WORLD_KEY) wetGround(world);

        // Apply changes only after the entire sky and ground field are ready.
        // Health can remove a stem or its beads before it takes up more dew.
        for (var target : survey.collectors) collect(world, target, rainAt(target));
        for (var target : survey.nets)
            DustNet.collectColumn(world, target, weather, sample(target), world.random::nextFloat);
        driftAsh(world, survey.grids, centers.size(), weather);
        for (var target : survey.plants) {
            var state = world.getBlockState(target);
            if (!PlantVitality.tracked(state)) continue;
            PlantVitality.observe(world, target, state, report(day, target), day,
                    wind.at(world, target, weather), world.random);
        }
        for (var target : survey.plumes) PlumeDew.observe(world, target, report(day, target), day);
    }

    private void wetGround(ServerWorld world) {
        for (var tile : Long2ObjectMaps.fastIterable(showers)) {
            int cx = ChunkPos.getPackedX(tile.getLongKey()), cz = ChunkPos.getPackedZ(tile.getLongKey());
            if (!world.isChunkLoaded(cx, cz)) continue;
            byte[] rates = tile.getValue();
            for (int i = 0; i < rates.length; i++) {
                if (intensity(rates[i]) <= .01f) continue;
                int x = cx * 16 + (i & 15), z = cz * 16 + (i >> 4);
                SoilMoisture.rain(world, new BlockPos(x, world.getTopY(Heightmap.Type.WORLD_SURFACE, x, z) - 1, z));
            }
        }
    }

    private void projectRain(ServerWorld world, ClimateSurvey survey) {
        var keys = survey.nodes.keySet().iterator();
        while (keys.hasNext()) {
            long key = keys.nextLong();
            var air = cells.get(key);
            if (air == null || air.rain() <= 0) continue;
            int a = ChunkPos.getPackedX(key), b = ChunkPos.getPackedZ(key);
            if (loaded(world, a * STEP, b * STEP)) survey.interior.cloud(a, b, air.rain());
        }
        var next = survey.interior.project();
        if (!showers.isEmpty() || !next.isEmpty()) markDirty();
        showers = next;
    }

    private void driftAsh(ServerWorld world, List<BlockPos> grids, int centers, AshWind.Weather weather) {
        if (grids.isEmpty() || weather.storm() < .4f) return;
        int start = world.random.nextInt(grids.size());
        int probes = Math.min(grids.size(), 12 * centers);
        for (int i = 0; i < probes; i++) {
            var grid = grids.get((start + i) % grids.size());
            if (world.random.nextInt(5) == 0) trap(world, grid, weather);
        }
    }

    // One real, loose surface layer moves across a permeable grid. Never
    // consume the rooting bed, invent material or cover a crop in the lee.
    boolean trap(ServerWorld world, BlockPos grid, AshWind.Weather wind) {
        var frame = world.getBlockState(grid);
        if (!BrushBarrier.hasGrid(frame) || wind.storm() < .4f) return false;
        double wx = wind.x(), wz = wind.z();
        if (BrushBarrier.shelter(frame, 1, wx, wz) < .35f || !exposed(world, grid)) return false;
        double scale = Math.max(Math.abs(wx), Math.abs(wz));
        double dx = wx / scale, dz = wz / scale;
        var to = grid.add((int)Math.round(dx), 0, (int)Math.round(dz));
        if (!LoadedChunks.contains(world, to) || !world.isAir(to)) return false;
        var bed = to.down();
        if (!exposed(world, bed) || !world.getBlockState(bed).isOf(BlockInit.ASH_BLOCK) || rainAt(to) > .01f) return false;
        for (int i = 1; i <= 3; i++) {
            var from = grid.add(-(int)Math.round(dx * i), 0, -(int)Math.round(dz * i));
            if (!LoadedChunks.contains(world, from)) break;
            var loose = world.getBlockState(from);
            if (loose.isAir()) continue;
            if (!loose.isOf(BlockInit.LOOSE_ASH) || !exposed(world, from) || rainAt(from) > .01f
                    || wind.openWind(from.getY()) * AshWind.surfaceExposure(world, from, wind) < .5f) break;
            if (!world.removeBlock(from, false)) break;
            if (world.setBlockState(to, loose)) return true;
            world.setBlockState(from, loose);
            break;
        }
        return false;
    }

    // Use the same loaded sky neighborhood as the canopy calculation. Read
    // only the previous step, so update order and overlapping players do not
    // alter the front. Do not pin a shower to a frozen, unloaded neighbor.
    private boolean nearbyRain(ServerWorld world, Long2ObjectMap<Surface> nodes, int a, int b) {
        for (int i = -3; i <= 3; i++) {
            for (int j = -3; j <= 3; j++) {
                if (i * i + j * j > 10) continue;
                long key = ChunkPos.toLong(a + i, b + j);
                var cell = cells.get(key);
                if (cell != null && cell.rain() > .01f && nodes.containsKey(key)
                        && loaded(world, (a + i) * STEP, (b + j) * STEP)) return true;
            }
        }
        return false;
    }

    private static boolean loaded(ServerWorld world, int x, int z) {
        int reach = RADIUS - 1;
        return world.isRegionLoaded(x - reach, 0, z - reach, x + reach, 0, z + reach);
    }

    private float vapor(int a, int b) {
        return cells.getOrDefault(ChunkPos.toLong(a,b), SurfaceClimate.ASH).vapor();
    }

    private void evolve(ServerWorld world, Long2ObjectMap<Surface> nodes, long time, long day,
                        AshWind.Weather weather, Wind windAt) {
        var changes = new Long2ObjectOpenHashMap<SurfaceClimate>();
        for (var node : Long2ObjectMaps.fastIterable(nodes)) {
            long key = node.getLongKey();
            var s = node.getValue();
            int a = ChunkPos.getPackedX(key), b = ChunkPos.getPackedZ(key);
            var old = cells.getOrDefault(key, SurfaceClimate.ASH);
            float exchange = .013f * (vapor(a+1,b) + vapor(a-1,b) + vapor(a,b+1) + vapor(a,b-1) - 4 * old.vapor());
            int x = a * STEP, z = b * STEP;
            if (!loaded(world, x, z)) continue;
            int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
            var p = new BlockPos(x, y, z);
            // Only the Dry runs natural surveys. Headless plots in the
            // vanilla test dimension use the same ash-flat background.
            var background = world.getRegistryKey() == AlkimiCraft.WORLD_KEY
                    ? ClimateHabitat.Background.from(world.getBiome(p)) : ClimateHabitat.Background.ASH;
            // Only a dry, thermally neutral boundary can skip bare cells.
            if (background == ClimateHabitat.Background.ASH && old == SurfaceClimate.ASH && exchange < .0001f
                    && s.sand + s.plants + s.water + s.lava == 0) continue;
            float wind = windAt.at(world, p, weather);
            float front = (float) Math.sin((time - x * 2 - z) / 1800.0);
            float ambient = SurfaceClimate.baseline(day, y);
            float area = s.plants > 0 ? support(nodes, a, b) : 0;
            var habitat = ClimateHabitat.sample(s, area, background);
            float regional = habitat.retention() > 0
                    ? habitat.retention() * lift(nodes, a, b, ambient, front, area) : 0;
            var now = old.evolve(s.sand, s.plants, s.water, s.lava, wind,
                    ambient, front, weather.storm(), habitat, regional,
                    regional > 0 && old.rain() == 0 && nearbyRain(world, nodes, a, b), exchange);
            if (!old.equals(now)) changes.put(key, now);
        }
        for (var change : Long2ObjectMaps.fastIterable(changes)) {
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
        if (world.getRegistryKey() != AlkimiCraft.WORLD_KEY || !LoadedChunks.contains(world, target)
                || !world.isAir(target) || !world.getBlockState(target.down()).isFullCube(world, target.down())
                || world.getTopY(Heightmap.Type.WORLD_SURFACE, target.getX(), target.getZ()) != target.getY())
            return false;
        for (var dir : Direction.Type.HORIZONTAL) {
            var wall = target.offset(dir);
            if (!LoadedChunks.contains(world, wall) || !world.getBlockState(wall).isFullCube(world, wall)) return false;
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
            tag.putFloat("cloud", cell.cloud());
            tag.putFloat("storage", cell.storage());
            tag.putFloat("clarity", cell.clarity());
            entries.add(tag);
        });
        nbt.putInt("climateVersion", 2);
        nbt.put("cells", entries);
        var tiles = new NbtList();
        showers.forEach((key, rates) -> {
            var tile = new NbtCompound();
            tile.putLong("chunk", key);
            tile.putByteArray("rates", rates);
            tiles.add(tile);
        });
        nbt.put("showers", tiles);
        return nbt;
    }

    static DryClimate read(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        var climate = new DryClimate();
        boolean legacy = nbt.getInt("climateVersion") < 2;
        var entries = nbt.getList("cells", NbtCompound.COMPOUND_TYPE);
        for (int i = 0; i < entries.size(); i++) {
            var tag = entries.getCompound(i);
            float rain = tag.getFloat("rain");
            // A legacy shower may finish, but a dry legacy cell has no stored cloud.
            float cloud = tag.contains("cloud") ? tag.getFloat("cloud") : (rain > 0 ? SurfaceClimate.RAIN_START / 2 : 0);
            float ground = tag.getFloat("ground"), cover = tag.getFloat("cover");
            float vapor = tag.getFloat("vapor"), heat = tag.getFloat("heat");
            if (legacy) {
                // The old mass and shading curves were much larger. Preserve
                // the bed, never import instant saturation or a new wet front.
                vapor = Math.min(vapor, .024f * ground + .079f * cover);
                heat = Math.max(heat, -4.5f * (ground + cover));
                if (rain == 0) cloud = 0;
            }
            climate.cells.put(tag.getLong("node"), new SurfaceClimate(ground, cover, vapor, heat, rain, cloud,
                    tag.getFloat("storage"), tag.getFloat("clarity")));
        }
        // An old save has only aloft fields. Keep its cloud and humidity,
        // and survey the ground before displaying any inherited shower.
        for (var element : nbt.getList("showers", NbtCompound.COMPOUND_TYPE)) {
            var tile = (NbtCompound) element;
            byte[] rates = tile.getByteArray("rates");
            if (rates.length == 256) climate.showers.put(tile.getLong("chunk"), rates);
        }
        return climate;
    }
}
