package net.thenotfish.alkimicraft.wonders;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.resource.DataConfiguration;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameMode;
import net.minecraft.world.GameRules;
import net.minecraft.world.Heightmap;
import net.minecraft.world.gen.GeneratorOptions;
import net.minecraft.world.gen.WorldPresets;
import net.minecraft.world.level.LevelInfo;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.weather.AshStorm;
import net.thenotfish.alkimicraft.weather.AshWind;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.Set;
import java.util.function.Consumer;
import static net.thenotfish.alkimicraft.wonders.AshWonders.*;

/** Run with runWonderClient. Use the public commands through the client in a fresh save only. */
public final class WonderClientTrial implements ClientModInitializer {
    private static final Logger LOG = LoggerFactory.getLogger(WonderClientTrial.class);
    private static final String[] SCENES = {"organ mature", "organ section", "tree section",
            "organ young", "tree sprout", "tree mature"};
    private int scene = -2, elapsed, timeout;
    private BlockPos site;
    private volatile BlockPos ready;
    private volatile BlockPos[] planted;
    private volatile int wild;

    @Override public void onInitializeClient() {
        if (Boolean.getBoolean("alkimicraft.wonderTest")) ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(MinecraftClient c) {
        if (++timeout > 10000) throw new AssertionError("Trial stalled on " + scene);
        if (scene == -2) {
            if (!c.isFinishedLoading() || c.getOverlay() != null || !(c.currentScreen instanceof TitleScreen)) return;
            scene++;
            c.options.pauseOnLostFocus = false;
            c.options.getViewDistance().setValue(5);
            c.options.getSimulationDistance().setValue(5);
            c.options.getMaxFps().setValue(30);
            c.options.hudHidden = true;
            c.getSoundManager().registerListener((sound, set, range) -> {
                if (sound.getId().getPath().startsWith("block.wind_organ."))
                    LOG.info("HEARD {} pitch {} volume {}", sound.getId(), sound.getPitch(), sound.getVolume());
            });
            var info = new LevelInfo("Ash Wonders", GameMode.CREATIVE, false, Difficulty.PEACEFUL,
                    true, new GameRules(), DataConfiguration.SAFE_MODE);
            c.createIntegratedServerLoader().createAndStart("Wonders-" + System.currentTimeMillis(), info,
                    new GeneratorOptions(1066, false, false),
                    manager -> manager.get(RegistryKeys.WORLD_PRESET).getOrThrow(WorldPresets.DEFAULT)
                            .createDimensionsRegistryHolder(), c.currentScreen);
            return;
        }
        if (c.player == null || c.player.age < 15 || c.currentScreen instanceof TitleScreen) return;
        if (scene == -1) {
            scene++;
            server(c, p -> {
                var overworld = p.getServer().getOverworld();
                overworld.getGameRules().get(GameRules.DO_DAYLIGHT_CYCLE).set(false, p.getServer());
                overworld.setTimeOfDay(4300);
                p.setStackInHand(Hand.MAIN_HAND, ItemInit.THE_DRY_TELEPORTER.getDefaultStack());
                ItemInit.THE_DRY_TELEPORTER.use(p.getWorld(), p, Hand.MAIN_HAND);
                if (p.getWorld().getRegistryKey() != AlkimiCraft.WORLD_KEY) throw new AssertionError("Entry failed");
                p.removeStatusEffect(net.minecraft.entity.effect.StatusEffects.SLOW_FALLING);
                p.getInventory().clear();
                p.getAbilities().flying = true;
                p.sendAbilitiesUpdate();
            });
            return;
        }
        if (c.world.getRegistryKey() != AlkimiCraft.WORLD_KEY) return;
        if (elapsed == 0 && (c.currentScreen != null || c.getOverlay() != null)) return;
        int t = ++elapsed;
        String cmd = SCENES[scene];
        int x = 96 * scene;
        boolean last = scene == SCENES.length - 1;
        if (t == 1) {
            preview(c, "clear");
            server(c, p -> p.teleport(p.getServerWorld(), x + .5, 115, .5, Set.of(), 0, 12));
        }
        if (t >= 40 && t < 76 && t % 10 == 0) {
            server(c, p -> {
                if (p.getBlockX() == x && p.getBlockZ() == 0)
                    ready = WonderCommand.skySite(p.getServerWorld(), p.getBlockPos().south(24));
            });
        }
        if (t == 76) {
            if (ready == null || ready.getX() != x) {
                elapsed = 60;
                return;
            }
            site = ready;
            server(c, p -> {
                var w = p.getServerWorld();
                // Sample only nearby loaded columns in this new world, before placing a display.
                for (var column : BlockPos.iterate(p.getBlockPos().add(-38, 0, -38), p.getBlockPos().add(38, 0, 38))) {
                    if (!w.isChunkLoaded(column)) continue;
                    var pos = w.getTopPosition(net.minecraft.world.Heightmap.Type.WORLD_SURFACE, column).down();
                    var plant = w.getBlockState(pos);
                    if (plant.isOf(ORGAN) || plant.isOf(TREE)) {
                        wild++;
                        LOG.info("WILD {} {}", pos, plant);
                    }
                }
            });
            c.player.networkHandler.sendChatCommand("alkiwonder " + cmd);
        }
        if (t == 165) {
            if (c.player.getY() < 120 || c.currentScreen != null) { elapsed = 150; return; }
            if (!c.world.isChunkLoaded(site)) { elapsed = 150; return; }
            var plant = cmd.startsWith("organ") ? ORGAN : TREE;
            if (site.getY() < 128 || !c.world.getBlockState(site).isOf(plant))
                throw new AssertionError(cmd + " missing at " + site + " got " + c.world.getBlockState(site));
            LOG.info("PLOT {} {} {}", cmd, site, c.world.getBlockState(site));
            shot(c, cmd.replace(' ', '-'));
        }
        if (t == 172) {
            if (scene == 0) view(c, 8, 6.2, -12, 32, 18);
            if (scene == 1) view(c, 3, -4.6, -10, 17, -6);
            if (scene == 2) view(c, -4.3, -15.9, -9, -26, -42);
            if (scene >= 4) view(c, 1.2, -.05, -1.55, 38, 34);
        }
        if (scene == 2 && t == 190) {
            shot(c, "tree-underside");
            view(c, 6, -12, -10, 30, -21);
        }
        if (t == 210 && scene != 3) shot(c, cmd.replace(' ', '-') + "-near");
        if (scene == 0) {
            if (t == 215) view(c, -4, .25, -12, -16, -5);
            if (t == 235) {
                shot(c, "organ-ground");
                view(c, 12, 9, -13, 40, 26);
            }
            if (t == 255) {
                checkWind(c);
                shot(c, "organ-above");
                preview(c, "storm");
            }
            if (t == 335) shot(c, "organ-storm");
            if (t == 340) {
                preview(c, "clear");
                view(c, -.86, .04, .96, -138, 42);
            }
            if (t == 378) shot(c, "organ-crown");
            if (t < 385) return;
        }
        if (scene == 4) {
            if (t == 215) exposeTree(c);
            if (t < 250) return;
            shot(c, "tree-sprout-cutaway");
        }
        if (last) {
            if (t == 225) {
                c.options.hudHidden = false;
                server(c, p -> {
                    p.teleport(p.getServerWorld(), site.getX() + .5, site.getY(), site.getZ() - 1.5, Set.of(), 0, 32);
                    p.changeGameMode(GameMode.SURVIVAL);
                    var bag = p.getInventory();
                    bag.clear();
                    bag.setStack(21, new ItemStack(ORGAN_SEED, 2));
                    bag.setStack(22, new ItemStack(TREE_SEED, 2));
                    bag.setStack(23, new ItemStack(BOUND, 16));
                    bag.setStack(0, ORGAN_SEED.getDefaultStack());
                    bag.setStack(1, TREE_SEED.getDefaultStack());
                    bag.setStack(2, BOUND.asItem().getDefaultStack());
                });
            }
            if (t == 252) c.setScreen(new InventoryScreen(c.player));
            if (t == 274) shot(c, "inventory");
            if (t == 295) {
                c.setScreen(null);
                // The mature tree can already have moved the top layer of its ash bed.
                server(c, p -> {
                    var positions = new BlockPos[2];
                    var world = p.getServerWorld();
                    for (int i = 0; i < positions.length; i++) {
                        var column = site.north(4).east(i == 0 ? -1 : 1);
                        var at = world.getTopPosition(Heightmap.Type.WORLD_SURFACE, column);
                        var soil = at.down();
                        if (!loose(world.getBlockState(soil))) throw new AssertionError("Missing ash bed at " + soil);
                        var hit = new net.minecraft.util.hit.BlockHitResult(
                                net.minecraft.util.math.Vec3d.ofBottomCenter(at),
                                net.minecraft.util.math.Direction.UP, soil, false);
                        p.getInventory().selectedSlot = i;
                        var result = p.getMainHandStack().useOnBlock(
                                new net.minecraft.item.ItemUsageContext(p, Hand.MAIN_HAND, hit));
                        if (!result.isAccepted() || !p.getMainHandStack().isEmpty()
                                || !world.getBlockState(at).isOf(i == 0 ? ORGAN : TREE))
                            throw new AssertionError("Sowing failed " + soil + " " + world.getBlockState(soil));
                        positions[i] = at;
                    }
                    planted = positions;
                });
            }
            if (t == 410) {
                var positions = planted;
                if (positions == null) throw new AssertionError("Sowing did not complete");
                for (int i = 0; i < positions.length; i++) {
                    var at = positions[i];
                    var plant = c.world.getBlockState(at);
                    if (!plant.isOf(i == 0 ? ORGAN : TREE) || PioneerCrown.steps(plant) < 1)
                        throw new AssertionError("Natural tick missing at " + at + " " + plant);
                    LOG.info("SURVIVAL {} {}", plant, c.world.getBlockState(at.down()));
                }
                if (wild == 0) throw new AssertionError("No wild crowns in surveyed ash");
                c.options.hudHidden = true;
                exposeTree(c);
            }
            if (t == 445) {
                shot(c, "tree-mature-cutaway");
                server(c, p -> {
                    var w = p.getServerWorld();
                    var target = site.down(2).north();
                    var vein = w.getBlockState(target);
                    if (!vein.isOf(ROOT) || vein.get(InvertedRootBlock.IN_ASH))
                        throw new AssertionError("Expected an exposed side root, got " + vein);
                    if (p.interactionManager.getGameMode() != GameMode.SURVIVAL || !p.getMainHandStack().isEmpty()
                            || p.getInventory().count(ROOT.asItem()) != 0 || !p.interactionManager.tryBreakBlock(target))
                        throw new AssertionError("Could not mine a side root bare-handed in survival");
                    // Step into the opening and let the normal pickup delay elapse.
                    p.teleport(w, target.getX() + .5, target.getY(), target.getZ() + .5, Set.of(), 0, 10);
                });
            }
            if (t >= 475) {
                int roots = c.player.getInventory().count(ROOT.asItem());
                if (roots == 0 && t < 545) return;
                if (roots != 1) throw new AssertionError("Expected one collected root, got " + roots);
                LOG.info("SURVIVAL collected one side root");
                LOG.info("WONDERS CLIENT PASS, {} wild plants", wild);
                c.scheduleStop();
            }
        } else if (t >= 216) {
            ready = null;
            scene++;
            elapsed = 0;
        }
    }

    // Compare walkable spaces one block east of live folds with the open west
    // edge of the same level plot. Freeze the heading so every sample is comparable.
    private void checkWind(MinecraftClient c) {
        var breeze = new AshWind.Weather(0, .4f, 0);
        var gale = new AshWind.Weather(0, .4f, 1);
        var edge = site.west(18);
        float open = AshWind.strength(c.world, edge, breeze);
        if (open != breeze.openWind(site.getY())
                || AshStorm.exposure(c.world, Vec3d.ofBottomCenter(edge), 1.8f, gale) != 1)
            throw new AssertionError("Unexpected shelter on the open edge");
        int n = 0;
        double ground = 0, body = 0;
        for (var at : BlockPos.iterate(site.add(-17, 0, -17), site.add(17, 0, 17))) {
            if (!c.world.getBlockState(at.west()).isOf(PIPE) || !c.world.isAir(at) || !c.world.isAir(at.up())) continue;
            float local = AshWind.strength(c.world, at, breeze);
            float exposure = AshStorm.exposure(c.world, Vec3d.ofBottomCenter(at), 1.8f, gale);
            if (!(local > 0 && local < open && exposure > 0 && exposure < 1))
                throw new AssertionError("Bad wind in the lee at " + at + " " + local + " " + exposure);
            ground += local;
            body += exposure;
            n++;
        }
        if (n == 0) throw new AssertionError("No accessible spaces behind wind folds");
        LOG.info("WIND ORGAN eastward samples={} open={} meanWind={} meanGrit={}", n, open, ground / n, body / n);
    }

    // Open two sides of the original planting column, leaving the crown, roots
    // and a foothold for the camera intact. The sowing plots are four blocks north.
    private void exposeTree(MinecraftClient c) {
        var support = c.world.getBlockState(site.down());
        if (!support.isOf(ROOT) || !support.get(InvertedRootBlock.IN_ASH))
            throw new AssertionError("Missing ash around the first root: " + support);
        server(c, p -> {
            var w = p.getServerWorld();
            var feet = site.east().north(2).down();
            for (var q : BlockPos.iterate(site.add(-2, -3, -3), site.add(3, 0, 1))) {
                if (q.getX() <= site.getX() && q.getZ() >= site.getZ()) continue;
                if (q.getX() == feet.getX() && q.getZ() == feet.getZ() && q.getY() < feet.getY()) continue;
                if (loose(w.getBlockState(q))) w.removeBlock(q, false);
            }
            p.teleport(w, feet.getX() + .5, feet.getY(), feet.getZ() + .5, Set.of(), 27, 28);
        });
    }

    private static void server(MinecraftClient c, Consumer<ServerPlayerEntity> action) {
        var server = c.getServer();
        var id = c.player.getUuid();
        server.execute(() -> action.accept(server.getPlayerManager().getPlayer(id)));
    }

    private void view(MinecraftClient c, double x, double y, double z, float yaw, float pitch) {
        server(c, p -> p.teleport(p.getServerWorld(), site.getX() + .5 + x, site.getY() + y,
                site.getZ() + .5 + z, Set.of(), yaw, pitch));
    }

    private static void preview(MinecraftClient c, String mode) {
        try {
            var source = (FabricClientCommandSource) c.getNetworkHandler().getCommandSource();
            ClientCommandManager.getActiveDispatcher().execute("alkidust " + mode, source);
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException error) {
            throw new AssertionError(error);
        }
    }

    private static void shot(MinecraftClient c, String name) {
        ScreenshotRecorder.saveScreenshot(c.runDirectory, name + ".png", c.getFramebuffer(), msg -> LOG.info(msg.getString()));
    }
}
