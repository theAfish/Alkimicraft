package net.thenotfish.alkimicraft;

import net.minecraft.util.Hand;
import net.thenotfish.alkimicraft.weather.AshWind;
import net.thenotfish.alkimicraft.weather.FirstRainTrial;
import net.thenotfish.alkimicraft.wonders.AshWonders;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.state.property.Properties;
import net.thenotfish.alkimicraft.blocks.AshBlock;
import net.minecraft.util.math.BlockPos;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.client.gui.FieldGuideTrial;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;
import net.thenotfish.alkimicraft.client.PlumeInput;
import net.thenotfish.alkimicraft.weather.PressTrial;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.resource.DataConfiguration;
import net.minecraft.server.world.ServerWorld;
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
    private final FirstRainTrial trial = new FirstRainTrial();
    private final FieldGuideTrial guide = new FieldGuideTrial();
    private static final boolean BOOK = Boolean.getBoolean("alkimicraft.bookPreview");
    private int phase;
    private int ticks;
    private int opened;
    private String captured;
    private volatile boolean waitingForResume;
    private volatile boolean terrainVerified;
    private int dustStart;
    private volatile BlockPos plot;
    private static volatile BlockPos crater;

    @Override
    public void onInitializeClient() {
        if (Boolean.getBoolean("alkimicraft.smokeTest")) {
            ServerTickEvents.END_WORLD_TICK.register(trial::tick);
            ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        }
    }

    private void tick(MinecraftClient client) {
        if (++ticks > (FirstRainTrial.REAL_TIME ? 300000 : 18000)) throw new AssertionError("Client smoke test timed out at phase " + phase);
        if (phase == 0 && client.isFinishedLoading() && client.getOverlay() == null
                && client.currentScreen instanceof TitleScreen) {
            phase++;
            client.options.pauseOnLostFocus = false;
            if (Boolean.getBoolean("alkimicraft.ecologyPreview"))
                client.options.tutorialStep = net.minecraft.client.tutorial.TutorialStep.NONE;
            client.options.getViewDistance().setValue(3);
            client.options.getSimulationDistance().setValue(5);
            client.options.getMaxFps().setValue(30);
            var info = new LevelInfo("Oasis test", FirstRainTrial.REAL_TIME || BOOK ? GameMode.SURVIVAL : GameMode.CREATIVE,
                    false, FirstRainTrial.REAL_TIME ? Difficulty.NORMAL : Difficulty.PEACEFUL, !FirstRainTrial.REAL_TIME,
                    new GameRules(), DataConfiguration.SAFE_MODE);
            long seed = Long.getLong("alkimicraft.smokeSeed", 1066L);
            LOGGER.info("Creating a new Oasis smoke-test world with seed {}", seed);
            client.createIntegratedServerLoader().createAndStart("Oasis-" + System.currentTimeMillis(), info,
                    new GeneratorOptions(seed, false, false),
                    manager -> manager.get(RegistryKeys.WORLD_PRESET).getOrThrow(WorldPresets.DEFAULT)
                            .createDimensionsRegistryHolder(), client.currentScreen);
        } else if (BOOK && phase == 1 && client.player != null && client.player.age > 25 && client.world != null) {
            if (dustStart == 0) dustStart = ticks;
            if (RecipeBookTrial.tick(client, ticks - dustStart)) finish(client);
        } else if (!BOOK && phase == 1 && client.player != null && client.player.age > 15) {
            phase = FirstRainTrial.REAL_TIME ? 9 : 2;
            var server = client.getServer();
            var uuid = client.player.getUuid();
            server.execute(() -> {
                var player = server.getPlayerManager().getPlayer(uuid);
                var dry = server.getWorld(AlkimiCraft.WORLD_KEY);
                player.setStackInHand(Hand.MAIN_HAND, ItemInit.THE_DRY_TELEPORTER.getDefaultStack());
                ItemInit.THE_DRY_TELEPORTER.use(player.getWorld(), player, Hand.MAIN_HAND);
                if (dry == null || player.getWorld() != dry) throw new AssertionError("Cannot enter The Dry");
                if (FirstRainTrial.REAL_TIME) {
                    LOGGER.info("ENTRY tick {}", dry.getTime());
                    trial.begin(player, new BlockPos(10000, 0, 10000));
                    return;
                }
                if (Boolean.getBoolean("alkimicraft.ecologyPreview")) {
                    checkWind(dry);
                    ecologyPreview(player);
                    terrainVerified = true;
                    return;
                }
                checkTerrain(dry);
                checkWind(dry);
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
                && client.player != null && client.player.age > 50 && (client.currentScreen == null
                || Boolean.getBoolean("alkimicraft.ecologyPreview") && dustStart > 0)) {
            if (Boolean.getBoolean("alkimicraft.ecologyPreview")) {
                if (dustStart == 0) {
                    dustStart = ticks;
                    preview(client, "clear");
                }
                pressShots(client, ticks - dustStart);
                if (ticks - dustStart >= 180) verifyGathering(client, ticks - dustStart - 180);
                return;
            }
            if (dustStart == 0) {
                dustStart = ticks;
                client.options.hudHidden = true;
                preview(client, "clear");
            }
            int elapsed = ticks - dustStart;
            if (elapsed == 75 || elapsed == 155) {
                boolean storm = elapsed == 155;
                var forecast = AshWind.forecast(client.world.getTime());
                float expected = AshWind.exposure(client.world, client.gameRenderer.getCamera().getBlockPos(), forecast);
                require(Math.abs(net.thenotfish.alkimicraft.client.DustWeather.exposure() - expected) < .12f,
                        "Camera wind differs from local terrain");
                require(net.thenotfish.alkimicraft.client.DustWeather.storm() == (storm ? 1f : 0f), "Dust preview failed");
                net.minecraft.client.util.ScreenshotRecorder.saveScreenshot(client.runDirectory,
                        storm ? "storm.png" : "haze.png", client.getFramebuffer(), msg -> LOGGER.info(msg.getString()));
                client.options.hudHidden = storm;
                preview(client, storm ? "auto" : "storm");
            }
            if (elapsed < 175) return;
            client.options.hudHidden = false;
            phase++;
            if (!client.player.getMainHandStack().isOf(ItemInit.PLANT_GUIDE)) throw new AssertionError("Missing guide");
            client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
            opened = ticks;
        } else if (phase == 3 && ticks - opened > 15) {
            if (!guide.tick(client)) return;
            client.currentScreen.close();
            var server = client.getServer();
            var uuid = client.player.getUuid();
            server.execute(() -> {
                var player = server.getPlayerManager().getPlayer(uuid);
                var world = server.getWorld(AlkimiCraft.WORLD_KEY);
                // Keep the wall and its exposed faces clear of nearby cliffs, including
                // when a new spawn lands at the foot of a basalt ridge.
                var anchor = player.getBlockPos().south(3).down();
                int y = anchor.getY();
                for (var column : BlockPos.iterate(anchor.add(-3, 0, -2), anchor.add(3, 0, 2)))
                    y = Math.max(y, world.getTopY(Heightmap.Type.WORLD_SURFACE, column.getX(), column.getZ()) + 1);
                var p = anchor.withY(y);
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
        } else if (phase == 4 && plot != null && client.world.getBlockState(plot.down()).isOf(BlockInit.SANDY_LOAM)) {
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
        } else if (phase == 5 && ticks - opened > 15) {
            LOGGER.info("Resurrection grass bloomed in The Dry from seed using vanilla random ticks");
            net.minecraft.client.util.ScreenshotRecorder.saveScreenshot(client.runDirectory,
                    "bloom.png", client.getFramebuffer(), msg -> LOGGER.info(msg.getString()));
            phase++;
            client.options.hudHidden = true;
            var server = client.getServer();
            var uuid = client.player.getUuid();
            server.execute(() -> {
                var player = server.getPlayerManager().getPlayer(uuid);
                var world = server.getWorld(AlkimiCraft.WORLD_KEY);
                var wall = plot.south(2);
                player.teleport(world, plot.getX() + .5, plot.getY(), plot.getZ() - 2.5,
                        java.util.Set.of(), 0, -9);
                for (int x = -3; x <= 3; x++) {
                    for (int y = 0; y <= 3; y++) {
                        world.setBlockState(wall.add(x,y,0), BlockInit.SILTSTONE.getDefaultState());
                    }
                    world.setBlockState(wall.add(x,3,-1), BlockInit.CALCAREOUS_SANDSTONE.getDefaultState());
                    world.setBlockState(wall.add(x,3,-2), BlockInit.CALCAREOUS_SANDSTONE.getDefaultState());
                }
                world.setBlockState(wall.add(0,2,0), Blocks.SEA_LANTERN.getDefaultState());
                world.setBlockState(wall.add(0,1,-1), Blocks.GLASS.getDefaultState());
                world.setBlockState(wall.add(0,1,1), Blocks.STONE.getDefaultState());
                world.setBlockState(wall.add(0,1,0), Blocks.WATER.getDefaultState());
                for (int x : new int[]{-2,-1,1,2}) {
                    for (var face : java.util.List.of(net.minecraft.util.math.Direction.NORTH,
                            net.minecraft.util.math.Direction.DOWN)) {
                        var rock = face == net.minecraft.util.math.Direction.NORTH ? wall.add(x,1,0) : wall.add(x,3,-2);
                        var hit = new net.minecraft.util.hit.BlockHitResult(net.minecraft.util.math.Vec3d.ofCenter(rock)
                                .offset(face, .5), face, rock, false);
                        player.setStackInHand(Hand.MAIN_HAND, ItemInit.ROCK_LICHEN_SPORES.getDefaultStack());
                        player.getMainHandStack().useOnBlock(new net.minecraft.item.ItemUsageContext(player, Hand.MAIN_HAND, hit));
                        require(world.getBlockState(rock.offset(face)).isOf(BlockInit.ROCK_LICHEN), "Spore failed " + face);
                    }
                }
                player.setStackInHand(Hand.MAIN_HAND, net.minecraft.item.ItemStack.EMPTY);
            });
        } else if (phase == 6) {
            for (int x : new int[]{-2,-1,1,2}) {
                for (var p : java.util.List.of(plot.add(x,1,1), plot.add(x,2,0))) {
                    var state = client.world.getBlockState(p);
                    if (!state.isOf(BlockInit.ROCK_LICHEN) || state.get(net.minecraft.state.property.Properties.AGE_3) < 3) return;
                }
            }
            opened = ticks;
            phase++;
        } else if (phase == 7 && ticks - opened > 15) {
            net.minecraft.client.util.ScreenshotRecorder.saveScreenshot(client.runDirectory,
                    "lichen.png", client.getFramebuffer(), msg -> LOGGER.info(msg.getString()));
            opened = ticks;
            phase++;
            preview(client, "clear");
            var server = client.getServer();
            var uuid = client.player.getUuid();
            server.execute(() -> {
                var player = server.getPlayerManager().getPlayer(uuid);
                var world = server.getWorld(AlkimiCraft.WORLD_KEY);
                player.teleport(world, crater.getX() + .5, crater.getY() + 19, crater.getZ() - 8.5,
                        java.util.Set.of(), 0, 59);
            });
        } else if (phase == 8 && ticks - opened > 90) {
            net.minecraft.client.util.ScreenshotRecorder.saveScreenshot(client.runDirectory,
                    "crater.png", client.getFramebuffer(), msg -> LOGGER.info(msg.getString()));
            preview(client, "auto");
            var server = client.getServer();
            var uuid = client.player.getUuid();
            server.execute(() -> trial.begin(server.getPlayerManager().getPlayer(uuid), plot));
            phase++;
        } else if (phase == 9 && trial.frame() != null && (!trial.frame().equals(captured)
                || "soot-dew".equals(captured) && !waitingForResume)) {
            opened = ticks;
            phase++;
        } else if (phase == 10 && ticks - opened > 45) {
            String name = trial.frame();
            net.minecraft.client.util.ScreenshotRecorder.saveScreenshot(client.runDirectory,
                    name + ".png", client.getFramebuffer(), msg -> LOGGER.info(msg.getString()));
            if (FirstRainTrial.REAL_TIME && name.equals("first-water")) {
                finish(client);
            } else if (name.equals("regional-rain")) {
                preview(client, "clear");
                var server = client.getServer();
                var uuid = client.player.getUuid();
                server.execute(() -> showSpecimens(server.getPlayerManager().getPlayer(uuid)));
                opened = ticks;
                phase++;
            } else {
                captured = name;
                waitingForResume = true;
                client.getServer().execute(() -> {
                    trial.resume();
                    waitingForResume = false;
                });
                phase = 9;
            }
        } else if (phase == 11 && ticks - opened > 75) {
            net.minecraft.client.util.ScreenshotRecorder.saveScreenshot(client.runDirectory,
                    "pioneer-garden.png", client.getFramebuffer(), msg -> LOGGER.info(msg.getString()));
            var server = client.getServer();
            var uuid = client.player.getUuid();
            server.execute(() -> showColonies(server.getPlayerManager().getPlayer(uuid)));
            opened = ticks;
            phase++;
            // Let pending chunks from the final long teleport settle before disconnect.
        } else if (phase == 12 && ticks - opened > 300) {
            net.minecraft.client.util.ScreenshotRecorder.saveScreenshot(client.runDirectory,
                    "colonies.png", client.getFramebuffer(), msg -> LOGGER.info(msg.getString()));
            finish(client);
        }
    }

    /** Mature mats, young margins and holes on a ledge crossing the X chunk boundary. */
    private static void showColonies(net.minecraft.server.network.ServerPlayerEntity player) {
        var w = player.getServerWorld();
        w.getGameRules().get(GameRules.RANDOM_TICK_SPEED).set(0, w.getServer());
        // Keep the previous display and its show plants intact.
        var site = player.getBlockPos().north(16);
        var center = new BlockPos(((site.getX() + 8) & ~15) + 2, site.getY() + 1, site.getZ());
        for (int x = -9; x <= 9; x++) {
            for (int z = -6; z <= 6; z++) {
                var p = center.add(x, 0, z);
                int top = w.getTopY(Heightmap.Type.WORLD_SURFACE, p.getX(), p.getZ());
                for (int y = top - 1; y >= p.getY(); y--) w.removeBlock(p.withY(y), false);
                w.setBlockState(p.down(2), Blocks.STONE.getDefaultState());
                w.setBlockState(p.down(), x <= 0 ? BlockInit.ASH_BLOCK.getDefaultState() : Blocks.SAND.getDefaultState());
                if (z >= 3) {
                    int rise = 2 + Math.floorMod(x * x + 7 * x + z, 4) + (z > 3 ? 1 : 0);
                    for (int h = 0; h < rise; h++) w.setBlockState(p.up(h), Blocks.STONE.getDefaultState());
                }
            }
        }

        String[] ground = {
                "..12......1..",
                ".23332...233.",
                ".333333..3332",
                "..333...3333.",
                "..13...2332.."
        };
        for (int z = 0; z < ground.length; z++) {
            for (int i = 0; i < ground[z].length(); i++) {
                int age = Character.digit(ground[z].charAt(i), 10);
                if (age < 0) continue;
                var p = center.add(i - 6, 0, z - 3);
                if (i <= 6) {
                    if (age == 3) w.setBlockState(p.down(), Blocks.SAND.getDefaultState());
                    else w.setBlockState(p.down(), BlockInit.ASH_BLOCK.getDefaultState().with(AshBlock.CLEANED, age));
                    specimen(w, p, BlockInit.CINDERMOSS, age);
                } else {
                    if (age == 3) w.setBlockState(p.down(), BlockInit.LOAMY_SAND.getDefaultState());
                    specimen(w, p, BlockInit.SAND_CRUST, age);
                }
            }
        }
        for (int z = -2; z <= 0; z++) w.setBlockState(center.add(1, -1, z), Blocks.WATER.getDefaultState());
        w.setBlockState(center.add(2, -1, -2), Blocks.WATER.getDefaultState());
        String[] wall = {".13332..1233.", "..33333332...", "....12332...."};
        for (int h = 0; h < wall.length; h++) {
            for (int i = 0; i < wall[h].length(); i++) {
                int age = Character.digit(wall[h].charAt(i), 10);
                if (age < 0) continue;
                var p = center.add(i - 6, h, 2);
                w.setBlockState(p.south(), Blocks.STONE.getDefaultState());
                w.setBlockState(p, BlockInit.ROCK_LICHEN.getDefaultState().with(Properties.AGE_3, age)
                        .with(Properties.FACING, net.minecraft.util.math.Direction.NORTH));
            }
        }
        specimen(w, center.west(), BlockInit.EMBERBUD, 3);
        specimen(w, center.west(5).north(3), BlockInit.EMBERBUD, 3);
        specimen(w, center.east(6).south(), BlockInit.PLUMEGRASS, 3);
        specimen(w, center.west(5).south(), BlockInit.EMBERBUD, 2);
        specimen(w, center.east().north(3), BlockInit.FROSTBELL, 3);
        specimen(w, center.east(3).north(3), BlockInit.PLUMEGRASS, 3);
        var seam = center.west(3).north();
        var state = w.getBlockState(seam);
        require((seam.getX() & 15) == 15 && (net.thenotfish.alkimicraft.blocks.MatConnections.read(w, seam, state) & 56) != 0,
                "Cross-chunk link failed");
        player.getAbilities().flying = true;
        player.sendAbilitiesUpdate();
        player.teleport(w, center.getX() + .5, center.getY() + 2.3, center.getZ() - 5.1, java.util.Set.of(), 0, 32);
    }

    /** A separate creative display for texture review, after the survival checks. */
    private static void showSpecimens(net.minecraft.server.network.ServerPlayerEntity player) {
        var w = player.getServerWorld();
        player.changeGameMode(GameMode.CREATIVE);
        w.getServer().getOverworld().setTimeOfDay(5100);
        var start = crater.north(70);
        for (int i = 0; i < 75; i++) {
            start = start.north();
            w.getChunk(start);
            int y = w.getTopY(Heightmap.Type.WORLD_SURFACE, start.getX(), start.getZ());
            start = start.withY(y);
            if (w.getBlockState(start.down()).isOf(BlockInit.ASH_BLOCK) && y < 80) break;
        }
        var origin = start.north(5);
        for (int i = -5; i <= 5; i++) {
            for (int k = -4; k <= 4; k++) {
                var p = origin.add(i, 0, k);
                w.getChunk(p);
                int top = w.getTopY(Heightmap.Type.WORLD_SURFACE, p.getX(), p.getZ());
                for (int y = top - 1; y >= p.getY(); y--) w.removeBlock(p.withY(y), false);
                for (int y = Math.min(top, p.getY() - 2); y < p.getY(); y++)
                    w.setBlockState(p.withY(y), BlockInit.ASH_BLOCK.getDefaultState());
                if (i * i + k * k < 8 && i <= 1) w.setBlockState(p.down(), Blocks.SAND.getDefaultState());
            }
        }
        for (var p : new BlockPos[]{origin.west(), origin.west().south(), origin.west(2).south()})
            w.setBlockState(p.down(), Blocks.WATER.getDefaultState());
        specimen(w, origin.east(2), BlockInit.EMBERBUD, 3);
        specimen(w, origin.east(3).south(2), BlockInit.EMBERBUD, 2);
        specimen(w, origin.east(), BlockInit.CINDERMOSS, 3);
        specimen(w, origin.east().north(), BlockInit.CINDERMOSS, 3);
        var partly = origin.east(2).north();
        w.setBlockState(partly.down(), BlockInit.ASH_BLOCK.getDefaultState().with(AshBlock.CLEANED, 2));
        specimen(w, partly, BlockInit.CINDERMOSS, 2);
        specimen(w, origin.east(3), BlockInit.CINDERMOSS, 1);
        specimen(w, origin.south().east(), BlockInit.PLUMEGRASS, 3);
        specimen(w, origin.south(2), BlockInit.PLUMEGRASS, 2);
        specimen(w, origin.south(2).west(), BlockInit.PLUMEGRASS, 3);
        specimen(w, origin.north(), BlockInit.OCHRE_ROSETTE, 3);
        w.setBlockState(origin.down(), Blocks.WATER.getDefaultState());
        w.setBlockState(origin.south().down(), Blocks.WATER.getDefaultState());
        w.setBlockState(origin.west(2).south(2).down(), Blocks.GRAVEL.getDefaultState());
        specimen(w, origin.west(2).south(2), BlockInit.OCHRE_ROSETTE, 2);
        specimen(w, origin.west(2), BlockInit.FROSTBELL, 3);
        specimen(w, origin.west().north(), BlockInit.FROSTBELL, 3);
        player.teleport(w, origin.getX() + 1.55, origin.getY(), origin.getZ() - 3.15,
                java.util.Set.of(), 17, 19);
    }

    private static void specimen(ServerWorld w, BlockPos p, Block block, int age) {
        var state = block.getDefaultState().with(Properties.AGE_3, age);
        require(state.canPlaceAt(w, p), "Bad specimen " + block);
        w.setBlockState(p, state);
    }

    private static void preview(MinecraftClient client, String mode) {
        try {
            var dispatcher = net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.getActiveDispatcher();
            var source = (net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource)
                    client.getNetworkHandler().getCommandSource();
            require(dispatcher.execute("alkidust " + mode, source) == 1, "Dust command failed");
            if (mode.equals("storm") || mode.equals("auto")) {
                require(dispatcher.execute("alkiwind", source) == 1, "Wind meter toggle failed");
            }
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException error) {
            throw new AssertionError(error);
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void checkWind(ServerWorld dry) {
        var p = new BlockPos(12, 210, 8);
        var wind = new AshWind.Weather(0, .4f, 0);
        dry.getChunk(0, 0);
        float open = AshWind.strength(dry, p, wind);
        require(open == wind.openWind(p.getY()), "Unexpected wind in open air");
        try {
            for (int z = -2; z <= 2; z++) dry.setBlockState(p.west().add(0, 0, z), Blocks.STONE.getDefaultState());
            float low = AshWind.strength(dry, p, wind);
            for (int z = -2; z <= 2; z++) dry.setBlockState(p.west().add(0, 1, z), Blocks.STONE.getDefaultState());
            float lee = AshWind.strength(dry, p, wind);
            require(lee < low && low < open, "Wall height should affect shelter");
            require(AshWind.strength(dry, p.west(2), wind) == open, "Wall sheltered its upwind side");
            require(AshWind.strength(dry, p.east(2), wind) > lee, "No recovery beyond wall");
            dry.setBlockState(p.up(2), Blocks.STONE.getDefaultState());
            require(AshWind.strength(dry, p, wind) == 0, "Wind under a roof");
            LOGGER.info("WIND_PASS open {} low wall {} high wall {}", open, low, lee);
        } finally {
            dry.removeBlock(p.up(2), false);
            for (int z = -2; z <= 2; z++) {
                dry.removeBlock(p.west().add(0, 0, z), false);
                dry.removeBlock(p.west().add(0, 1, z), false);
            }
        }
    }

    private static void checkTerrain(ServerWorld dry) {
        var biomes = dry.getChunkManager().getChunkGenerator().getBiomeSource().getBiomes();
        require(biomes.size() == 1 && biomes.iterator().next().matchesId(AlkimiCraft.id("ash_flats")),
                "Unexpected dry biomes " + biomes);
        var allowed = java.util.Set.of(Blocks.AIR, Blocks.CAVE_AIR, Blocks.BEDROCK, Blocks.STONE,
                Blocks.DEEPSLATE, Blocks.BASALT, Blocks.BLACKSTONE, Blocks.MAGMA_BLOCK, Blocks.LAVA,
                BlockInit.ASH_BLOCK, BlockInit.LOOSE_ASH, BlockInit.ASH_FUNGUS, BlockInit.CINDER_SPROUT,
                AshWonders.ORGAN, AshWonders.TREE);
        int flats = 0, dunes = 0, peaks = 0, lakes = 0, caves = 0, deepLava = 0;
        var random = net.minecraft.util.math.random.Random.create(dry.getSeed()
                ^ net.minecraft.util.math.MathHelper.hashCode(0, 79, 0));
        int cx = 180 + random.nextInt(121), cz = 180 + random.nextInt(121);
        for (int i = 0; i < 18; i++) {
            int bx = i < 3 ? cx + i * 16 : i * 64 - 640;
            int bz = i < 3 ? cz : 0;
            var chunk = dry.getChunk(bx >> 4, bz >> 4);
            for (var section : chunk.getSectionArray()) {
                require(!section.hasAny(state -> !allowed.contains(state.getBlock())),
                        "Unexpected natural block in " + chunk.getPos());
            }
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    var top = new BlockPos(chunk.getPos().getStartX() + x,
                            chunk.sampleHeightmap(Heightmap.Type.WORLD_SURFACE, x, z), chunk.getPos().getStartZ() + z);
                    var state = chunk.getBlockState(top);
                    if (state.isOf(BlockInit.ASH_BLOCK)) {
                        if (chunk.getBlockState(top.down(7)).isOf(BlockInit.ASH_BLOCK)) dunes++;
                        else flats++;
                    } else if (state.isOf(Blocks.LAVA)) lakes++;
                    else if (state.isOf(Blocks.BASALT) && top.getY() > 99) peaks++;
                    if (chunk.getBlockState(top.withY(-20)).isAir()) caves++;
                    if (chunk.getBlockState(top.withY(-51)).isOf(Blocks.LAVA)) deepLava++;
                }
            }
        }
        crater = new BlockPos(cx, dry.getTopY(Heightmap.Type.WORLD_SURFACE, cx, cz), cz);
        LOGGER.info("Crater {},{} flats {} dunes {} peaks {} lake {} cave {} deep lava {}",
                cx, cz, flats, dunes, peaks, lakes, caves, deepLava);
        require(flats > 0 && dunes > 0 && peaks > 0 && lakes > 0 && caves > 0 && deepLava > 0,
                "Missing terrain in survey");
        var probe = new BlockPos(0, dry.getTopY() - 2, 0);
        var previous = dry.getBlockState(probe);
        try {
            dry.setBlockState(probe, Blocks.WATER.getDefaultState(), 2);
            require(dry.getFluidState(probe).isOf(net.minecraft.fluid.Fluids.WATER), "Water placement failed");
        } finally {
            dry.setBlockState(probe, previous, 2);
        }
        LOGGER.info("DRY_TERRAIN_PASS: checked 18 full-height chunks");
    }

    private void verifyGathering(MinecraftClient client, int t) {
        var pos = new BlockPos(8, 210, 7);
        var server = client.getServer();
        var id = client.player.getUuid();
        if (t == 0) client.options.hudHidden = false;
        if (t == 0 || t == 132) {
            server.execute(() -> {
                var player = server.getPlayerManager().getPlayer(id);
                var w = player.getServerWorld();
                player.getInventory().clear();
                player.getInventory().selectedSlot = 0;
                if (t == 132) player.setStackInHand(Hand.MAIN_HAND, net.minecraft.item.Items.SHEARS.getDefaultStack());
                w.setBlockState(pos.down(2), Blocks.STONE.getDefaultState());
                w.setBlockState(pos.down(), Blocks.SAND.getDefaultState());
                w.setBlockState(pos, BlockInit.PLUMEGRASS.getDefaultState().with(Properties.AGE_3, 3)
                        .with(net.thenotfish.alkimicraft.blocks.PlumeDew.BEADS, 6));
                w.setBlockState(new BlockPos(8, 209, 4), Blocks.STONE.getDefaultState());
                player.teleport(w, 8.5, 210, 4.6, java.util.Set.of(), 0, 21);
            });
        }
        if (t == 15 || t == 35 || t == 147) {
            require(client.crosshairTarget instanceof net.minecraft.util.hit.BlockHitResult hit
                    && hit.getBlockPos().equals(pos), "Preview crosshair missed plume");
            client.options.useKey.setPressed(true);
        }
        if (t == 25 || t == 122 || t == 195) client.options.useKey.setPressed(false);
        if (t == 22 || t == 62 || t == 154) {
            require(PlumeInput.progress() > 0 && PlumeInput.progress() < 100, "No active progress " + t);
            LOGGER.info("GATHER_PROGRESS tick={} percent={}", t, PlumeInput.progress());
            if (t != 22) net.minecraft.client.util.ScreenshotRecorder.saveScreenshot(client.runDirectory,
                    t == 62 ? "gather.png" : "shears.png", client.getFramebuffer(), msg -> LOGGER.info(msg.getString()));
        }
        if (t == 11 || t == 28 || t == 119 || t == 192)
            require(PlumeInput.progress() == 0, "Progress lingered " + t);
        if (t == 29) client.options.useKey.setPressed(true);
        if (t == 30) client.player.setPitch(-45);
        if (t == 33) {
            require(PlumeInput.progress() == 0, "Aim change kept progress");
            client.options.useKey.setPressed(false);
            client.player.setPitch(21);
        }
        if (t == 68) require(client.world.getBlockState(pos).get(Properties.AGE_3) == 3, "Release retained progress");
        if (t == 130 || t == 201) {
            var inventory = client.player.getInventory();
            require(client.world.getBlockState(pos).get(Properties.AGE_3) == 2
                    && inventory.count(ItemInit.WET_PLUME_FIBER) == 1
                    && inventory.count(ItemInit.PLUME_FIBER) == (t == 130 ? 0 : 1), "Wrong held-use yield at " + t);
            LOGGER.info("HOLD_PASS {} wet=1 extraDry={}", t == 130 ? "hand after release" : "shears", t == 130 ? 0 : 1);
        }
        if (t >= 205 && t < 490) GridTrial.run(client, t - 205);
        if (t >= 490 && WorkshopTrial.run(client, t - 490)) finish(client);
    }

    private static void checkBowlTransfer(net.minecraft.server.network.ServerPlayerEntity player, BlockPos pos) {
        var w = player.getServerWorld();
        player.getInventory().clear();
        var press = pos.up();
        var bowl = Items.BOWL.getDefaultStack();
        player.getInventory().setStack(10, new net.minecraft.item.ItemStack(ItemInit.WET_PLUME_FIBER, 48));
        // Keep test inputs away from the selected slot.
        player.getInventory().selectedSlot = 8;
        w.setBlockState(pos, BlockInit.WOODEN_BARREL.getDefaultState());
        var hit = new net.minecraft.util.hit.BlockHitResult(pos.toCenterPos(),
                net.minecraft.util.math.Direction.UP, pos, false);
        for (int level = 1; level <= 3; level++) {
            player.setStackInHand(Hand.MAIN_HAND, net.minecraft.item.ItemStack.EMPTY);
            if (level == 2) bowl = Items.GLASS_BOTTLE.getDefaultStack();
            player.setStackInHand(Hand.OFF_HAND, bowl);
            for (int n = 0; n < 16; n++) PressTrial.cycle(player, press);
            w.getBlockState(pos).onUseWithItem(player.getOffHandStack(), w, player, Hand.OFF_HAND, hit);
            bowl = player.getOffHandStack();
            require(bowl.isOf(level == 1 ? Items.BOWL : Items.GLASS_BOTTLE) && net.thenotfish.alkimicraft.items.DewBowl.amount(bowl) == 0,
                    "Bowl not emptied");
            require(w.getBlockState(pos).isOf(BlockInit.WOODEN_BARREL_SEWAGE)
                    && w.getBlockState(pos).get(Properties.LEVEL_3) == level, "Missing polluted water");
        }
        require(player.getInventory().count(ItemInit.WET_PLUME_FIBER) == 0
                && player.getInventory().count(ItemInit.PLUME_FIBER) == 48, "Fiber not conserved");
        LOGGER.info("PRESS_PASS 48 wet tufts -> 48 dry tufts + bowl + 2 bottles -> full polluted barrel");
        player.getInventory().selectedSlot = 0;
        w.removeBlock(press, false);
        w.removeBlock(pos, false);
    }

    private static void ecologyPreview(net.minecraft.server.network.ServerPlayerEntity player) {
        var world = player.getServerWorld();
        var p = new BlockPos(8, 210, 8);
        world.setTimeOfDay(6000);
        player.removeStatusEffect(net.minecraft.entity.effect.StatusEffects.SLOW_FALLING);
        checkBowlTransfer(player, p.east(6));
        net.thenotfish.alkimicraft.weather.WoodlandTrial.verify(world);
        for (int x = -8; x <= 8; x++)
            for (int z = -6; z <= 8; z++) {
                // The preview floats above the terrain. Ash needs solid support just like sand.
                world.setBlockState(p.add(x, -2, z), Blocks.STONE.getDefaultState());
                world.setBlockState(p.add(x, -1, z), BlockInit.ASH_BLOCK.getDefaultState());
            }
        for (int x = -2; x <= 2; x++) {
            var spot = p.add(x, 0, 1);
            world.setBlockState(spot.down(2), Blocks.STONE.getDefaultState());
            world.setBlockState(spot.down(), Blocks.SAND.getDefaultState());
            world.setBlockState(spot, BlockInit.PLUMEGRASS.getDefaultState().with(Properties.AGE_3, 3)
                    .with(net.thenotfish.alkimicraft.blocks.PlumeDew.BEADS, Math.min(6, (x + 2) * 2)));
        }
        player.changeGameMode(GameMode.SURVIVAL);
        for (int x = -4; x <= 4; x++)
            for (int z = -2; z <= 0; z++) {
                var at = p.add(x, 0, z);
                world.removeBlock(at, false);
                world.setBlockState(at.down(2), Blocks.STONE.getDefaultState());
                world.setBlockState(at.down(), Blocks.SAND.getDefaultState());
                if (z == -2 && x >= -1 && x <= 1) continue;
                place(player, at, ItemInit.BRUSH_BARRIER);
                var grid = world.getBlockState(at);
                require(grid.get(Properties.NORTH) && grid.get(Properties.SOUTH)
                        && grid.get(Properties.EAST) && grid.get(Properties.WEST), "Grid needs more than one click");
            }
        for (int x : new int[]{-1, 1}) {
            var at = p.add(x, 0, -2);
            place(player, at, ItemInit.PLUME_PRESS);
            player.setStackInHand(Hand.MAIN_HAND, (x < 0 ? Items.BOWL : Items.GLASS_BOTTLE).getDefaultStack());
            PressTrial.click(player, at, Hand.MAIN_HAND, true);
            for (int n = 0; n < (x < 0 ? 15 : 8); n++) {
                player.setStackInHand(Hand.MAIN_HAND, ItemInit.WET_PLUME_FIBER.getDefaultStack());
                PressTrial.click(player, at, Hand.MAIN_HAND, false);
                ((net.thenotfish.alkimicraft.blocks.entities.PressEntity) world.getBlockEntity(at)).finish();
            }
        }
        var inventory = player.getInventory();
        inventory.clear();
        int slot = 0;
        for (var item : java.util.List.of(Items.STICK, ItemInit.BRUSH_BARRIER, Items.CRAFTING_TABLE, ItemInit.PLUME_PRESS,
                Items.STRING, ItemInit.PLUME_FIBER, ItemInit.WET_PLUME_FIBER, Items.FEATHER, Items.SHEARS,
                Items.BOWL, Items.MUSHROOM_STEW, ItemInit.DEW_BOWL, Items.GLASS_BOTTLE, ItemInit.GREYWATER_BOTTLE,
                Items.OAK_PLANKS, ItemInit.DESERT_POPLAR_PLANKS, Items.BARREL, ItemInit.WOODEN_BARREL))
            inventory.setStack(slot++, item.getDefaultStack());
        inventory.setStack(11, net.thenotfish.alkimicraft.items.DewBowl.withAmount(Items.BOWL.getDefaultStack(), 16));
        inventory.setStack(13, net.thenotfish.alkimicraft.items.DewBowl.withAmount(Items.GLASS_BOTTLE.getDefaultStack(), 8));
        for (int i = 9; i < 18; i++) inventory.setStack(i + 9, inventory.removeStack(i));
        player.teleport(world, 8.5, 210, 4.35, java.util.Set.of(), 0, 22);
        LOGGER.info("GRID_PASS placed 24 complete cells and two presses");
    }

    private static void place(net.minecraft.server.network.ServerPlayerEntity player, BlockPos at, net.minecraft.item.Item item) {
        player.setStackInHand(Hand.MAIN_HAND, item.getDefaultStack());
        player.getMainHandStack().useOnBlock(new net.minecraft.item.ItemUsageContext(player, Hand.MAIN_HAND,
                new net.minecraft.util.hit.BlockHitResult(net.minecraft.util.math.Vec3d.ofBottomCenter(at),
                        net.minecraft.util.math.Direction.UP, at.down(), false)));
        require(player.getMainHandStack().isEmpty(), "Placement failed " + item);
    }

    private void pressShots(MinecraftClient client, int time) {
        if (time == 25) client.setScreen(new net.minecraft.client.gui.screen.ingame.InventoryScreen(client.player));
        if (time == 48 || time == 82 || time == 112 || time == 149) {
            String name = switch (time) {
                case 48 -> "inventory";
                case 82 -> "workshop";
                case 112 -> "pressing";
                default -> "filled";
            };
            net.minecraft.client.util.ScreenshotRecorder.saveScreenshot(client.runDirectory,
                    name + ".png", client.getFramebuffer(), msg -> LOGGER.info(msg.getString()));
        }
        if (time == 56) {
            client.setScreen(null);
            client.options.hudHidden = true;
        }
        var pos = new BlockPos(7, 210, 6);
        var id = client.player.getUuid();
        var server = client.getServer();
        if (time == 86 || time == 107) server.execute(() -> {
            var player = server.getPlayerManager().getPlayer(id);
            if (time == 86) {
                var w = player.getServerWorld();
                for (int x = 6; x <= 10; x++) for (int z = 3; z <= 5; z++) {
                    w.setBlockState(new BlockPos(x, 208, z), Blocks.STONE.getDefaultState());
                    w.removeBlock(new BlockPos(x, 209, z), false);
                }
                player.teleport(w, 8.35, 209, 4.95, java.util.Set.of(), 16, 6);
            }
            else {
                player.setStackInHand(Hand.MAIN_HAND, ItemInit.WET_PLUME_FIBER.getDefaultStack());
                PressTrial.click(player, pos, Hand.MAIN_HAND, false);
            }
        });
        if (time == 152 || time == 164) {
            boolean bottom = time == 152;
            client.player.getInventory().selectedSlot = bottom ? 0 : 1;
            if (!bottom) {
                server.execute(() -> server.getPlayerManager().getPlayer(id).getInventory().setStack(1,
                        net.minecraft.item.ItemStack.EMPTY));
            }
        }
        if (time == 154 || time == 168) {
            var hit = new net.minecraft.util.hit.BlockHitResult(pos.toCenterPos().add(0, time == 154 ? -.3 : .2, -.5),
                    net.minecraft.util.math.Direction.NORTH, pos, false);
            client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, hit);
        }
        if (time == 176) {
            var inv = client.player.getInventory();
            require(net.thenotfish.alkimicraft.items.DewBowl.amount(inv.getStack(0)) == 16
                    && inv.getStack(1).isOf(ItemInit.PLUME_FIBER) && inv.getStack(1).getCount() == 16,
                    "Client did not receive full bowl and residue");
            LOGGER.info("PRESS_PICKUP_PASS full bowl and 16 dry fibers");
        }
        if (time == 149) require(client.world.getBlockState(pos).get(net.thenotfish.alkimicraft.blocks.PressBlock.FILL) == 3,
                "Press did not finish on scheduled tick");
    }

    private void finish(MinecraftClient client) {
        phase++;
        LOGGER.info("OASIS_SMOKE_PASS: arrived in The Dry");
        client.world.disconnect();
        client.disconnect();
        client.scheduleStop();
    }
}
