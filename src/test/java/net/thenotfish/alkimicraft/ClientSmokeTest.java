package net.thenotfish.alkimicraft;

import net.minecraft.util.Hand;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.client.gui.GuideBookScreen;
import net.thenotfish.alkimicraft.items.PlantGuide;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.resource.DataConfiguration;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameMode;
import net.minecraft.world.GameRules;
import net.minecraft.world.Heightmap;
import net.minecraft.world.gen.GeneratorOptions;
import net.minecraft.world.gen.WorldPresets;
import net.minecraft.world.level.LevelInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Opt-in integration test. Uses only the isolated Loom smoke-client run directory. */
public class ClientSmokeTest implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger(ClientSmokeTest.class);
    private int phase;
    private int ticks;
    private int opened;
    private volatile boolean terrainVerified;
    private int dustStart;
    private volatile BlockPos plot;

    @Override
    public void onInitializeClient() {
        if (Boolean.getBoolean("alkimicraft.smokeTest")) {
            ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        }
    }

    private void tick(MinecraftClient client) {
        if (++ticks > 2400) throw new AssertionError("Client smoke test timed out at phase " + phase);
        if (phase == 0 && client.isFinishedLoading() && client.getOverlay() == null
                && client.currentScreen instanceof TitleScreen) {
            phase++;
            client.options.pauseOnLostFocus = false;
            client.options.getViewDistance().setValue(3);
            client.options.getSimulationDistance().setValue(5);
            client.options.getMaxFps().setValue(30);
            var info = new LevelInfo("Oasis test", GameMode.CREATIVE, false, Difficulty.PEACEFUL, true,
                    new GameRules(), DataConfiguration.SAFE_MODE);
            long seed = Long.getLong("alkimicraft.smokeSeed", 1066L);
            LOGGER.info("Creating a new Oasis smoke-test world with seed {}", seed);
            client.createIntegratedServerLoader().createAndStart("Oasis-" + System.currentTimeMillis(), info,
                    new GeneratorOptions(seed, false, false),
                    manager -> manager.get(RegistryKeys.WORLD_PRESET).getOrThrow(WorldPresets.DEFAULT)
                            .createDimensionsRegistryHolder(), client.currentScreen);
        } else if (phase == 1 && client.player != null && client.player.age > 15) {
            phase++;
            var server = client.getServer();
            var uuid = client.player.getUuid();
            server.execute(() -> {
                var player = server.getPlayerManager().getPlayer(uuid);
                var dry = server.getWorld(AlkimiCraft.WORLD_KEY);
                player.setStackInHand(Hand.MAIN_HAND, ItemInit.THE_DRY_TELEPORTER.getDefaultStack());
                ItemInit.THE_DRY_TELEPORTER.use(player.getWorld(), player, Hand.MAIN_HAND);
                if (dry == null || player.getWorld() != dry) throw new AssertionError("Cannot enter The Dry");
                checkTerrain(dry);
                var site = player.getBlockPos();
                int surface = dry.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING, site.getX(), site.getZ());
                player.getAbilities().flying = true;
                player.sendAbilitiesUpdate();
                player.removeStatusEffect(net.minecraft.entity.effect.StatusEffects.SLOW_FALLING);
                player.teleport(dry, site.getX() + .5, surface + 4, site.getZ() + .5, java.util.Set.of(), 47, 15);
                terrainVerified = true;
                LOGGER.info("The Dry generated at {} in {}", player.getBlockPos(), dry.getBiome(player.getBlockPos()));
            });
        } else if (phase == 2 && terrainVerified && client.world != null && client.world.getRegistryKey() == AlkimiCraft.WORLD_KEY
                && client.player != null && client.player.age > 50 && client.currentScreen == null) {
            if (dustStart == 0) {
                dustStart = ticks;
                client.options.hudHidden = true;
                preview(client, "clear");
            }
            int elapsed = ticks - dustStart;
            if (elapsed == 75 || elapsed == 155) {
                boolean storm = elapsed == 155;
                require(net.thenotfish.alkimicraft.client.DustWeather.exposure() > .9f, "Camera not outdoors");
                require(net.thenotfish.alkimicraft.client.DustWeather.storm() == (storm ? 1f : 0f), "Dust preview failed");
                net.minecraft.client.util.ScreenshotRecorder.saveScreenshot(client.runDirectory,
                        storm ? "storm.png" : "haze.png", client.getFramebuffer(), msg -> LOGGER.info(msg.getString()));
                preview(client, storm ? "auto" : "storm");
            }
            if (elapsed < 175) return;
            client.options.hudHidden = false;
            phase++;
            if (!client.player.getMainHandStack().isOf(ItemInit.PLANT_GUIDE)) throw new AssertionError("Missing guide");
            client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
            opened = ticks;
        } else if (phase == 3 && ticks - opened > 15) {
            if (!(client.currentScreen instanceof GuideBookScreen screen)) throw new AssertionError("Guide did not open");
            net.minecraft.client.util.ScreenshotRecorder.saveScreenshot(client.runDirectory,
                    "guide.png", client.getFramebuffer(), msg -> LOGGER.info(msg.getString()));
            int bookWidth = Math.min(screen.width - 4, 392);
            int x = (screen.width - bookWidth) / 2;
            int y = (screen.height - 234) / 2;
            screen.mouseClicked(x + 30, y + 34, 0);
            screen.mouseClicked(x + bookWidth / 2, y + 205, 0);
            phase++;
        } else if (phase == 4 && ticks - opened > 35) {
            var seed = ItemInit.SEEDS.getFirst();
            if (PlantGuide.remaining(client.player.getMainHandStack(), seed) != 9 || client.player.getInventory().count(seed) != 1)
                throw new AssertionError("Seed withdrawal failed");
            LOGGER.info("Guide book opened and seed withdrawn successfully");
            net.minecraft.client.util.ScreenshotRecorder.saveScreenshot(client.runDirectory,
                    "specimen.png", client.getFramebuffer(), msg -> LOGGER.info(msg.getString()));
            var screen = (GuideBookScreen) client.currentScreen;
            int width = Math.min(screen.width - 4, 392);
            int x = (screen.width - width) / 2;
            int y = (screen.height - 234) / 2;
            screen.mouseClicked(x + 30, y + 216, 0);
            screen.mouseClicked(x + 30, y + 34 + 4 * 18, 0);
            screen.mouseClicked(x + width / 2, y + 205, 0);
            phase++;
        } else if (phase == 5 && ticks - opened > 55) {
            if (client.player.getInventory().count(ItemInit.RESURRECTION_GRASS_SEEDS) != 1)
                throw new AssertionError("Second guide page withdrawal failed");
            net.minecraft.client.util.ScreenshotRecorder.saveScreenshot(client.runDirectory,
                    "pioneers.png", client.getFramebuffer(), msg -> LOGGER.info(msg.getString()));
            client.currentScreen.close();
            var server = client.getServer();
            var uuid = client.player.getUuid();
            server.execute(() -> {
                var player = server.getPlayerManager().getPlayer(uuid);
                var world = server.getWorld(AlkimiCraft.WORLD_KEY);
                var p = player.getBlockPos().south(3).down();
                player.teleport(world, p.getX() + .5, p.getY() + 1, p.getZ() - 2.5, java.util.Set.of(), 0, 32);
                for (var floor : BlockPos.iterate(p.add(-3,-2,-2), p.add(3,-1,2))) {
                    world.setBlockState(floor, BlockInit.LOAMY_SAND.getDefaultState());
                }
                world.setBlockState(p.down().south(), Blocks.WATER.getDefaultState());
                world.setBlockState(p.east(2), BlockInit.DESERT_POPLAR_LOG.getDefaultState());
                world.setBlockState(p.west(2), BlockInit.SEA_BUCKTHORN.getDefaultState()
                        .with(net.minecraft.state.property.Properties.AGE_5, 5));
                player.setStackInHand(Hand.MAIN_HAND, ItemInit.RESURRECTION_GRASS_SEEDS.getDefaultStack());
                var hit = new net.minecraft.util.hit.BlockHitResult(net.minecraft.util.math.Vec3d.ofBottomCenter(p),
                        net.minecraft.util.math.Direction.UP, p.down(), false);
                player.getMainHandStack().useOnBlock(new net.minecraft.item.ItemUsageContext(player, Hand.MAIN_HAND, hit));
                require(world.getBlockState(p).isOf(BlockInit.RESURRECTION_GRASS), "Seed placement failed");
                // Accelerate vanilla random ticks only in this disposable test world.
                world.getGameRules().get(GameRules.RANDOM_TICK_SPEED).set(512, server);
                plot = p;
            });
            phase++;
        } else if (phase == 6 && plot != null && client.world.getBlockState(plot.down()).isOf(BlockInit.SANDY_LOAM)) {
            require(client.world.getBlockState(plot).get(net.minecraft.state.property.Properties.AGE_3) == 3, "No bloom");
            var server = client.getServer();
            var uuid = client.player.getUuid();
            server.execute(() -> {
                var player = server.getPlayerManager().getPlayer(uuid);
                var world = player.getWorld();
                player.setStackInHand(Hand.MAIN_HAND, net.minecraft.item.ItemStack.EMPTY);
                var hit = new net.minecraft.util.hit.BlockHitResult(net.minecraft.util.math.Vec3d.ofCenter(plot),
                        net.minecraft.util.math.Direction.UP, plot, false);
                world.getBlockState(plot).onUse(world, player, hit);
            });
            opened = ticks;
            phase++;
        } else if (phase == 7 && ticks - opened > 15) {
            LOGGER.info("Resurrection grass bloomed in The Dry from seed using vanilla random ticks");
            net.minecraft.client.util.ScreenshotRecorder.saveScreenshot(client.runDirectory,
                    "bloom.png", client.getFramebuffer(), msg -> LOGGER.info(msg.getString()));
            finish(client);
        }
    }

    private static void preview(MinecraftClient client, String mode) {
        try {
            var dispatcher = net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.getActiveDispatcher();
            var source = (net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource)
                    client.getNetworkHandler().getCommandSource();
            require(dispatcher.execute("alkidust " + mode, source) == 1, "Dust command failed");
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException error) {
            throw new AssertionError(error);
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void checkTerrain(ServerWorld dry) {
        var biomes = dry.getChunkManager().getChunkGenerator().getBiomeSource().getBiomes();
        var expected = java.util.Set.of("barren_desert", "wind_erosion_land", "barren_badland", "rocky_desert",
                "gobi", "charred_forest", "ash_flats", "shattered_lava_plains", "dried_deep_ocean",
                "salty_ocean", "basalt_cave");
        var ids = biomes.stream().map(b -> b.getKey().orElseThrow().getValue()).collect(java.util.stream.Collectors.toSet());
        require(ids.equals(expected.stream().map(AlkimiCraft::id).collect(java.util.stream.Collectors.toSet())),
                "Unexpected dry biome set " + ids);

        // Query climate first, then generate representative chunks all the way to bedrock.
        var sites = new java.util.TreeMap<String, BlockPos>();
        var surfaceCounts = new java.util.TreeMap<String, Integer>();
        var interiors = new java.util.TreeMap<String, BlockPos>();
        java.util.function.BinaryOperator<BlockPos> closest = (a, b) ->
                a.getSquaredDistance(BlockPos.ORIGIN) < b.getSquaredDistance(BlockPos.ORIGIN) ? a : b;
        for (int x = -2048; x <= 2048; x += 96) {
            for (int z = -2048; z <= 2048; z += 96) {
                for (int y = 64; y >= -32; y -= 96) {
                    var id = dry.getGeneratorStoredBiome(x >> 2, y >> 2, z >> 2).getKey().orElseThrow().getValue();
                    if (y == 64) surfaceCounts.merge(id.getPath(), 1, Integer::sum);
                    if ((y < 0) != id.getPath().equals("basalt_cave")) continue;
                    var pos = new BlockPos(x, y, z);
                    sites.merge(id.getPath(), pos, closest);
                    if (y == 64 && (id.equals(AlkimiCraft.id("barren_desert"))
                            || id.equals(AlkimiCraft.id("wind_erosion_land"))) && isInterior(dry, pos, id)) {
                        interiors.merge(id.getPath(), pos, closest);
                    }
                }
            }
        }
        LOGGER.info("Dry climate samples at Y=64: {}", surfaceCounts);
        int samples = surfaceCounts.values().stream().mapToInt(Integer::intValue).sum();
        int volcanic = surfaceCounts.getOrDefault("ash_flats", 0)
                + surfaceCounts.getOrDefault("charred_forest", 0)
                + surfaceCounts.getOrDefault("shattered_lava_plains", 0);
        require(surfaceCounts.getOrDefault("barren_desert", 0) * 2 > samples && volcanic * 5 < samples,
                "Expected a desert majority with sparse volcanic terrain: " + surfaceCounts);
        // Rare surface biomes can lie beyond the local survey. Keep their search separate from the counts.
        for (int x = -6144; x <= 6144 && !sites.keySet().containsAll(expected); x += 128) {
            for (int z = -6144; z <= 6144; z += 128) {
                if (Math.max(Math.abs(x), Math.abs(z)) <= 2048) continue;
                var id = dry.getGeneratorStoredBiome(x >> 2, 16, z >> 2).getKey().orElseThrow().getValue();
                if (!id.getPath().equals("basalt_cave")) sites.putIfAbsent(id.getPath(), new BlockPos(x, 64, z));
            }
        }
        require(sites.keySet().equals(expected), "Unreachable dry biomes, sampled " + sites.keySet());
        sites.putAll(interiors);
        var checked = new java.util.HashSet<ChunkPos>();
        for (var pos : sites.values()) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    var chunk = dry.getChunk((pos.getX() >> 4) + dx, (pos.getZ() >> 4) + dz);
                    if (!checked.add(chunk.getPos())) continue;
                    for (var section : chunk.getSectionArray()) {
                        require(!section.hasAny(state -> state.isIn(net.minecraft.registry.tag.BlockTags.ICE)
                                || state.isIn(net.minecraft.registry.tag.BlockTags.SNOW)
                                || net.minecraft.fluid.Fluids.WATER.matchesType(state.getFluidState().getFluid())),
                                "Generated fresh water, ice or snow in " + chunk.getPos());
                        require(!section.hasAny(ClientSmokeTest::isImprovedSoil), "Generated soil in " + chunk.getPos());
                    }
                }
            }
        }
        checkLandforms(dry, checked, interiors.keySet());
        var probe = sites.get("barren_desert").withY(dry.getTopY() - 2);
        var previous = dry.getBlockState(probe);
        try {
            dry.setBlockState(probe, Blocks.WATER.getDefaultState(), 2);
            require(dry.getFluidState(probe).isOf(net.minecraft.fluid.Fluids.WATER), "Water placement failed");
        } finally {
            dry.setBlockState(probe, previous, 2);
        }
        LOGGER.info("DRY_TERRAIN_PASS: checked {} full-height chunks at {}", checked.size(), sites);
    }

    private static void checkLandforms(ServerWorld dry, java.util.Set<ChunkPos> chunks, java.util.Set<String> interiors) {
        var desert = AlkimiCraft.id("barren_desert");
        var yardang = AlkimiCraft.id("wind_erosion_land");
        int deepSand = 0;
        int caprock = 0;
        for (var pos : chunks) {
            var chunk = dry.getChunk(pos.x, pos.z);
            for (int x = pos.getStartX(); x <= pos.getEndX(); x++) {
                for (int z = pos.getStartZ(); z <= pos.getEndZ(); z++) {
                    var top = new BlockPos(x, chunk.sampleHeightmap(Heightmap.Type.WORLD_SURFACE, x & 15, z & 15), z);
                    var state = chunk.getBlockState(top);
                    if (state.isOf(BlockInit.CALCAREOUS_SANDSTONE)) {
                        require(dry.getBiome(top).matchesId(yardang), "Rock outside yardangs at " + top);
                        caprock++;
                    } else if (state.isOf(Blocks.SAND) && chunk.getBlockState(top.down(7)).isOf(Blocks.SAND)
                            && dry.getBiome(top).matchesId(desert)) {
                        deepSand++;
                    }
                }
            }
        }
        LOGGER.info("WIND_LANDFORMS: deep sand {} caprock {}", deepSand, caprock);
        if (interiors.contains(desert.getPath())) require(deepSand > 0, "No dunes generated");
        if (interiors.contains(yardang.getPath())) require(caprock > 0, "No yardang ridges generated");
    }

    private static boolean isInterior(ServerWorld dry, BlockPos pos, Identifier id) {
        for (int dx = -48; dx <= 48; dx += 24) {
            for (int dz = -48; dz <= 48; dz += 24) {
                if (!dry.getGeneratorStoredBiome((pos.getX() + dx) >> 2, pos.getY() >> 2, (pos.getZ() + dz) >> 2).matchesId(id)) return false;
            }
        }
        return true;
    }

    private static boolean isImprovedSoil(net.minecraft.block.BlockState state) {
        return state.isIn(net.minecraft.registry.tag.BlockTags.DIRT) || state.isOf(Blocks.FARMLAND)
                || state.isOf(Blocks.DIRT_PATH) || state.isOf(Blocks.MUD) || state.isOf(BlockInit.LOAMY_SAND)
                || state.isOf(BlockInit.SANDY_LOAM) || state.isOf(BlockInit.BARREN_LOAM)
                || state.isOf(BlockInit.SPARSE_GRASS_BLOCK) || state.isOf(BlockInit.POPLAR_ROOT);
    }

    private void finish(MinecraftClient client) {
        phase++;
        LOGGER.info("OASIS_SMOKE_PASS: arrived in The Dry");
        client.world.disconnect();
        client.disconnect();
        client.scheduleStop();
    }
}
