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
import net.minecraft.item.Items;
import net.minecraft.state.property.Properties;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.resource.DataConfiguration;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameMode;
import net.minecraft.world.GameRules;
import net.minecraft.world.Heightmap;
import net.minecraft.world.gen.GeneratorOptions;
import net.minecraft.world.gen.WorldPresets;
import net.minecraft.world.level.LevelInfo;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.blocks.Burial;
import net.thenotfish.alkimicraft.blocks.LoamySandBlock;
import net.thenotfish.alkimicraft.blocks.Sieve;
import net.thenotfish.alkimicraft.client.gui.FieldGuideTrial;
import net.thenotfish.alkimicraft.client.gui.WorkshopTrial;
import net.thenotfish.alkimicraft.init.BlockInit;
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
    private static final boolean CAMP = Boolean.getBoolean("alkimicraft.branchPreview");
    private static final boolean BENCH = Boolean.getBoolean("alkimicraft.branchBenchmark");
    private static final boolean SIEVING = Boolean.getBoolean("alkimicraft.sievingPreview");
    private static final boolean GLASS = Boolean.getBoolean("alkimicraft.glassPreview");
    private static final boolean IRRIGATION = Boolean.getBoolean("alkimicraft.irrigationPreview");
    private static final boolean SOAK_FRAMES = Boolean.getBoolean("alkimicraft.soakFrames");
    private final WorkshopTrial workshop = System.getProperty("alkimicraft.workshopPreview") == null ? null : new WorkshopTrial();
    private final java.util.ArrayList<Long> frames = new java.util.ArrayList<>();
    private long previous;
    private static final String[] SCENES = {"organ mature", "organ section", "tree section",
            "organ young", "tree sprout", "tree mature"};
    private int scene = -2, elapsed, timeout;
    private int glassInventoryTicks;
    private int sieveStage, sieveStageSince;
    private BlockPos site;
    private volatile BlockPos ready;
    private volatile BlockPos[] planted;
    private volatile int wild;

    @Override public void onInitializeClient() {
        if (Boolean.getBoolean("alkimicraft.wonderTest")) ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        if (BENCH) net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.END.register(ctx -> {
            if (elapsed < 145 || elapsed >= 345) return;
            long now = System.nanoTime();
            if (previous != 0) frames.add(now - previous);
            previous = now;
        });
    }

    private void tick(MinecraftClient c) {
        if (++timeout > 10000) throw new AssertionError("Trial stalled on " + scene);
        if (scene == -2) {
            if (!c.isFinishedLoading() || c.getOverlay() != null || !(c.currentScreen instanceof TitleScreen)) return;
            scene++;
            c.options.pauseOnLostFocus = false;
            c.options.getViewDistance().setValue(5);
            c.options.getSimulationDistance().setValue(5);
            c.options.getMaxFps().setValue(BENCH ? 260 : 30);
            if (BENCH) c.options.getEnableVsync().setValue(false);
            c.options.hudHidden = true;
            c.getSoundManager().registerListener((sound, set, range) -> {
                if (sound.getId().getPath().startsWith("block.wind_organ."))
                    LOG.info("HEARD {} pitch {} volume {}", sound.getId(), sound.getPitch(), sound.getVolume());
            });
            var info = new LevelInfo(CAMP ? "荒境 · 枝条营地" : "Ash Wonders", GameMode.CREATIVE, false, Difficulty.PEACEFUL,
                    true, new GameRules(), DataConfiguration.SAFE_MODE);
            c.createIntegratedServerLoader().createAndStart((CAMP ? "Camp-" : "Wonders-") + System.currentTimeMillis(), info,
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
        if (workshop != null) {
            if (t == 1) {
                c.options.hudHidden = false;
                server(c, p -> {
                    p.setStackInHand(Hand.MAIN_HAND, ItemInit.PLANT_GUIDE.getDefaultStack());
                    p.currentScreenHandler.sendContentUpdates();
                });
            }
            if (workshop.tick(c)) c.scheduleStop();
            return;
        }
        if (IRRIGATION) {
            if (t == 1) {
                preview(c, "clear");
                FieldGuideTrial.validate(c);
                server(c, p -> ready = IrrigationPreview.build(p));
            }
            if (ready == null) {
                elapsed = 1;
                return;
            }
            site = ready;
            if (t == 2) {
                c.options.getFov().setValue(41);
                view(c, -4.6, 4.7, -8, -32, 32);
            }
            if (t == 35) server(c, p -> IrrigationPreview.plant(p.getServerWorld(), site));
            if (t == 75) {
                IrrigationPreview.check(c.world, site, false);
                IrrigationPreview.checkModels(c, site, false);
                shot(c, "irrigation-dry");
            }
            if (t == 76) server(c, p -> IrrigationPreview.release(p.getServerWorld(), site));
            if (t == 116) {
                IrrigationPreview.check(c.world, site, true);
                IrrigationPreview.checkModels(c, site, true);
                shot(c, "irrigation");
            }
            if (t == 118) {
                c.options.getFov().setValue(37);
                view(c, 2.35, 1.58, -4.25, 20, 25);
            }
            if (t == 154) shot(c, "irrigation-fall");
            if (t == 156) {
                c.options.getFov().setValue(42);
                view(c, 3.2, 3.8, .3, 44, 56);
            }
            if (t == 190) shot(c, "irrigation-cistern");
            if (t < 192) return;
            var beds = site.add(7, 1, 5);
            if (t == 192) {
                server(c, p -> IrrigationPreview.prepareSoak(p.getServerWorld(), beds));
                c.options.getFov().setValue(38);
                view(c, 7, 5.4, -3.3, 0, 35);
            }
            int age = t - 235;
            if (age == 0) server(c, p -> IrrigationPreview.pour(p.getServerWorld(), beds));
            if (SOAK_FRAMES && age >= -10 && age <= 140 && age % 2 == 0)
                shot(c, String.format(java.util.Locale.ROOT, "soak-%03d", (age + 10) / 2));
            if (age == 5) shot(c, "irrigation-pour");
            if (age == 34) shot(c, "irrigation-half");
            if (age == 72) shot(c, "irrigation-sand");
            if (age == 130) shot(c, "irrigation-soaked");
            if (age == 145) server(c, p -> IrrigationPreview.waterCrop(p.getServerWorld(), beds));
            if (age == 178) shot(c, "irrigation-crop");
            if (age == 185) {
                LOG.info("IRRIGATION CLIENT PASS at {}", site);
                c.scheduleStop();
            }
            return;
        }
        if (GLASS) {
            if (t == 1) {
                preview(c, "clear");
                server(c, p -> ready = GlassPreview.build(p));
            }
            if (ready == null) {
                elapsed = 1;
                return;
            }
            site = ready;
            if (t == 2) {
                // Two upright bevels are exactly edge-on from this angle.
                c.options.getFov().setValue(31);
                view(c, .38, -.78, -2.62, -45, 12);
            }
            if (t == 39) shot(c, "flasks-45");
            if (t == 40) {
                c.options.getFov().setValue(48);
                view(c, -2.85, 1.35, -5.85, -24, 20);
            }
            if (t == 66) shot(c, "glass-workshop");
            if (t == 67) {
                c.options.getFov().setValue(43);
                view(c, .16, -.65, -2.20, -10, 14);
            }
            if (t == 79) shot(c, "kiln-mouth");
            if (t == 80) {
                c.options.getFov().setValue(42);
                view(c, 2.05, -.34, -3.54, -19, 18);
            }
            if (t == 93) shot(c, "flasks");
            // Check the front and side together, then the footprint of the empty and filled bottles.
            if (t == 94) {
                c.options.getFov().setValue(37);
                view(c, 1.02, -.61, -2.66, -46, 18);
            }
            if (t == 106) shot(c, "flasks-side");
            if (t == 107) {
                c.options.getFov().setValue(30);
                view(c, 2.5, .60, -1.65, 0, 71);
            }
            if (t == 120) shot(c, "flasks-top");
            if (t == 121) {
                c.options.getFov().setValue(70);
                view(c, -.8, -1, -2.85, -15, 3);
                c.options.hudHidden = false;
                server(c, p -> {
                    var pipe = net.thenotfish.alkimicraft.glass.Glassworks.IRON_BLOWPIPE.getDefaultStack();
                    net.minecraft.component.type.NbtComponent.set(net.minecraft.component.DataComponentTypes.CUSTOM_DATA,
                            pipe, n -> {
                                n.putInt("Gather", 1);
                                n.putLong("HotUntil", p.getWorld().getTime() + 500);
                            });
                    p.setStackInHand(Hand.MAIN_HAND, pipe);
                });
            }
            if (t == 149) shot(c, "glass-gather");
            if (t == 150 || t == 174) c.interactionManager.interactItem(c.player, Hand.MAIN_HAND);
            if (t == 172) shot(c, "glass-bubble");
            if (t == 202) shot(c, "glass-blown");
            if (t == 203) {
                c.options.hudHidden = true;
                c.options.getFov().setValue(31);
                server(c, p -> GlassPreview.smallBottles(p, site));
                view(c, 2.21, -.03, -3.32, -27, 27);
            }
            if (t == 218) shot(c, "flasks-small");
            if (t == 219) {
                c.options.getFov().setValue(43);
                server(c, p -> GlassPreview.laboratory(p, site));
                view(c, 2.35, .10, -4.4, -10, 12);
            }
            if (t == 246) {
                if (!c.world.getBlockState(site.add(3,1,-1)).isOf(net.thenotfish.alkimicraft.glass.Glassworks.RETORT))
                    throw new AssertionError("Missing retort");
                shot(c, "distillation");
            }
            if (t == 247) {
                c.options.getFov().setValue(45);
                view(c, 5.05, .70, -4.55, 29, 19);
            }
            if (t == 276) shot(c, "retort");
            if (t == 278) {
                c.options.getFov().setValue(46);
                view(c, 3.45, 1.25, -6.55, 15, 20);
            }
            if (t == 306) shot(c, "glass-lab");
            if (t == 308) {
                c.options.getFov().setValue(60);
                c.options.hudHidden = false;
                server(c, p -> {
                    var w = p.getServerWorld();
                    var cap = site.south().up();
                    w.removeBlock(cap, false);
                    for (var dir : Direction.Type.HORIZONTAL) w.removeBlock(cap.offset(dir), false);
                    w.setBlockState(site, w.getBlockState(site)
                            .with(net.thenotfish.alkimicraft.glass.GlassKiln.STAGE, 0));
                    p.setStackInHand(Hand.MAIN_HAND, new ItemStack(net.thenotfish.alkimicraft.glass.Glassworks.KILN_BRICKS,4));
                });
                view(c, 0, 1.45, -2.8, 0, 42);
            }
            if (t == 364) shot(c, "kiln-plan");
            if (t == 365) {
                c.options.hudHidden = true;
                c.options.getFov().setValue(43);
                view(c, 2.35, .10, -4.4, -10, 12);
            }
            if (t > 615 && c.world.getBlockState(site.add(4,0,-1))
                    .isOf(net.thenotfish.alkimicraft.glass.Glassworks.DISTILLED_FLASK)) {
                if (++glassInventoryTicks == 1) {
                    shot(c, "distillate");
                    server(c, GlassPreview::stock);
                }
                if (glassInventoryTicks == 13) {
                    c.options.hudHidden = false;
                    c.setScreen(GlassPreview.inventory(c.player));
                }
                if (glassInventoryTicks == 128) {
                    shot(c, "glass-inventory");
                    LOG.info("GLASS CLIENT PASS at {}", site);
                    c.scheduleStop();
                }
                return;
            }
            if (t > 920) throw new AssertionError("No distillate");
            return;
        }
        if (SIEVING) {
            if (t == 1) {
                server(c, p -> ready = SievingPreview.build(p));
            }
            if (ready == null) {
                elapsed = 1;
                return;
            }
            site = ready;
            if (t == 2) {
                c.options.getFov().setValue(50);
                view(c, -1.5, .84, -3.12, -35, 23);
            }
            if (t == 75) shot(c, "wind-workshop");
            if (t == 76) view(c, -4.5, 1.12, -2.2, 0, 48);
            if (t == 109) shot(c, "sieve-steps");
            if (t == 110) {
                c.options.getFov().setValue(58);
                view(c, 1.9, 1, 2.15, 147, 36);
                server(c, p -> SievingPreview.prepare(p, site));
            }
            if (t >= 110 && t <= SievingPreview.END) SievingPreview.test(c, site, t);
            if (t == 128) shot(c, "wind-stand");
            if (t == 136) shot(c, "wind-top");
            if (t == 144) shot(c, "wind-bare");
            if (t == 154) shot(c, "wind-lined");
            int first = t - SievingPreview.FIRST;
            if (first >= 0 && first < SievingPreview.BATCH_TICKS) {
                int stage = c.world.getBlockState(site.up()).get(Sieve.STAGE);
                if (stage != sieveStage) {
                    sieveStage = stage;
                    sieveStageSince = t;
                }
                // Give the renderer a frame to show the new pile and the outgoing grains.
                if (t == sieveStageSince + 2) {
                    if (stage == Sieve.BATCH) shot(c, "wind-load");
                    if (stage == Sieve.COARSE) shot(c, "wind-coarse");
                    if (stage == Sieve.WINNOWED) shot(c, "wind-catch");
                }
                if (first == 22) shot(c, "wind-paused");
                if (first == SievingPreview.RELEASE) shot(c, "sieve-ready");
                if (first == SievingPreview.BATCH_TICKS - 2) shot(c, "wind-result");
            }
            if (t == SievingPreview.FULL) c.options.getFov().setValue(50);
            if (t == SievingPreview.HARVEST - 6) shot(c, "wind-full");
            if (t == SievingPreview.HARVEST + 10) shot(c, "wind-harvest");
            if (t == SievingPreview.SETTLE + 300) shot(c, "clay-settling");
            if (t == SievingPreview.SETTLE + 623) shot(c, "clay-result");
            if (t == SievingPreview.END + 1) {
                c.options.hudHidden = true;
                server(c, p -> SievingPreview.display(p, site));
                view(c, 3.7, 1.38, -.46, 63, 33);
            }
            if (t == SievingPreview.END + 26) shot(c, "sieving-camp");
            if (t == SievingPreview.END + 27) view(c, .5, 0, -.9, 180, 15);
            if (t == SievingPreview.END + 49) shot(c, "net-stages");
            if (t == SievingPreview.END + 50) view(c, 1.1, 4.05, -1, -90, 45);
            if (t == SievingPreview.END + 72) shot(c, "barrel-stages");
            if (t == SievingPreview.END + 76) {
                LOG.info("SIEVING CLIENT PASS at {}", site);
                c.scheduleStop();
            }
            return;
        }
        if (CAMP) {
            if (t == 1) {
                preview(c, "clear");
                server(c, p -> ready = BranchCamp.build(p));
            }
            if (ready == null) {
                elapsed = 1;
                return;
            }
            site = ready;
            if (BENCH) {
                if (t == 2) {
                    c.options.getFov().setValue(70);
                    server(c, p -> BranchCamp.dense(p.getServerWorld(), site.up(90)));
                    view(c, 0, 116, -20, 0, 51);
                }
                if (t == 110) shot(c, "camp-dense");
                if (t == 345) {
                    frames.sort(Long::compare);
                    int n = frames.size();
                    LOG.info("BRANCH BENCH frames={} medianMs={} p95Ms={} meanMs={}", n,
                            frames.get(n/2) / 1e6, frames.get(n*95/100) / 1e6,
                            frames.stream().mapToLong(Long::longValue).average().orElseThrow() / 1e6);
                    c.scheduleStop();
                }
                return;
            }
            if (t == 2) {
                c.options.getFov().setValue(54);
                view(c, 5.9, 3.2, -9.6, 22, 10);
            }
            if (t == 92) {
                BranchCamp.check(c.world, site);
                shot(c, "camp");
            }
            if (t == 96) view(c, -1.9, 1.05, -5.7, -14, 14);
            if (t == 135) shot(c, "camp-racks");
            if (t == 136) view(c, -3.1, 1.15, -3.68, -24, 26);
            if (t == 156) shot(c, "camp-fiber");
            if (t == 157) view(c, -2.5, 0, -3.45, 0, 6);
            if (t == 170) shot(c, "camp-stack-front");
            if (t == 171) view(c, -2.5, 0, -.62, 180, 6);
            if (t == 177) shot(c, "camp-stack-back");
            if (t == 178) view(c, -6, 4.7, -11, -28, 16);
            if (t == 184) shot(c, "camp-wide");
            if (t == 185) view(c, 6.7, 4.95, -.3, 24, 3);
            if (t == 213) shot(c, "camp-vane");
            if (t == 215) {
                server(c, p -> BranchCamp.workshop(p.getServerWorld(), site.up(80)));
                view(c, 0, 80.5, -3.65, 0, 24);
            }
            if (t == 251) shot(c, "camp-workshop");
            if (t == 253) view(c, 11, 80.1, -2.8, 0, 24);
            if (t == 273) shot(c, "camp-details");
            if (t == 274) view(c, -11, 80.75, -2.7, 0, 35);
            if (t == 292) shot(c, "camp-stack-counts");
            if (t == 293) view(c, -4.36, .64, -2.96, -55, 24);
            if (t == 313) shot(c, "camp-stack-side");
            if (t == 315) {
                view(c, 1, 0, -8, 1, -6);
                server(c, p -> {
                    p.getServer().getOverworld().getGameRules().get(GameRules.DO_DAYLIGHT_CYCLE).set(true, p.getServer());
                    p.getAbilities().flying = false;
                    p.sendAbilitiesUpdate();
                });
            }
            if (t == 345) {
                c.options.hudHidden = false;
                c.setScreen(new InventoryScreen(c.player));
            }
            if (t == 367) shot(c, "camp-inventory");
            if (t == 372) {
                c.setScreen(null);
                LOG.info("BRANCH CAMP PASS at {}", site);
                c.scheduleStop();
            }
            return;
        }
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
            if (t == 250) {
                shot(c, "tree-sprout-cutaway");
                showPoplar(c);
            }
            if (t < 285) return;
            shot(c, "poplar-burial");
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
                    if (!vein.isOf(ROOT) || Burial.of(vein) != Burial.ASH || !vein.isFullCube(w, target))
                        throw new AssertionError("Excavating adjacent ash left a cavity " + vein);
                    var shovel = new ItemStack(Items.IRON_SHOVEL);
                    p.setStackInHand(Hand.MAIN_HAND, shovel);
                    int bound = p.getInventory().count(BOUND.asItem());
                    var hit = new BlockHitResult(Vec3d.ofCenter(target).add(0, 0, -.5), Direction.NORTH, target, false);
                    var result = p.interactionManager.interactBlock(p, w, shovel, Hand.MAIN_HAND, hit);
                    if (!result.isAccepted() || shovel.getDamage() != 1 || p.getInventory().count(BOUND.asItem()) != bound + 1
                            || p.getInventory().count(ItemInit.ASH) != 0 || p.getInventory().count(ItemInit.PLANT_ASH) != 0)
                        throw new AssertionError("Cannot strip side vein in survival " + result);
                    LOG.info("SURVIVAL recovered one bound ash from a side vein");
                    p.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
                });
            }
            if (t == 470) {
                var stratum = c.world.getBlockState(site.down(2).north());
                if (!stratum.isOf(ROOT) || Burial.of(stratum) != Burial.NONE)
                    throw new AssertionError("Stripping did not sync to client " + stratum);
                shot(c, "tree-mature-peeled");
                server(c, p -> {
                    var w = p.getServerWorld();
                    var target = site.down(2).north();
                    var vein = w.getBlockState(target);
                    if (!vein.isOf(ROOT) || Burial.of(vein) != Burial.NONE)
                        throw new AssertionError("Expected an exposed side root, got " + vein);
                    if (p.interactionManager.getGameMode() != GameMode.SURVIVAL || !p.getMainHandStack().isEmpty()
                            || p.getInventory().count(ROOT.asItem()) != 0 || !p.interactionManager.tryBreakBlock(target))
                        throw new AssertionError("Could not mine a side root bare-handed in survival");
                    // Step into the opening and let the normal pickup delay elapse.
                    p.teleport(w, target.getX() + .5, target.getY(), target.getZ() + .5, Set.of(), 0, 10);
                });
            }
            if (t >= 500) {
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

    // Show the same lateral root inside and outside loam on the disposable test platform.
    private void showPoplar(MinecraftClient c) {
        var centre = site.east(8).south(8);
        server(c, p -> {
            var w = p.getServerWorld();
            var soil = BlockInit.LOAMY_SAND.getDefaultState();
            for (var q : BlockPos.iterate(centre.add(-6, 0, 0), centre.add(6, 0, 5)))
                w.setBlockState(q, soil);
            w.setBlockState(centre.east(2), BlockInit.POPLAR_ROOT.getDefaultState());
            for (int y = 1; y <= 4; y++)
                w.setBlockState(centre.east(2).up(y), BlockInit.DESERT_POPLAR_LOG.getDefaultState());
            var branch = soil.with(LoamySandBlock.ROOTED, true).with(Properties.EAST, true);
            for (int x = -2; x <= 1; x++)
                w.setBlockState(centre.east(x), branch.with(Properties.WEST, x != -2));
            var fork = centre.west().north();
            var tip = soil.with(LoamySandBlock.ROOTED, true);
            w.setBlockState(fork.down(), tip.with(Properties.UP, true));
            w.setBlockState(fork, tip.with(Properties.SOUTH, true).with(Properties.DOWN, true));
            w.setBlockState(centre.west(), w.getBlockState(centre.west()).with(Properties.NORTH, true));
            for (var pos : new BlockPos[]{centre.west(), centre, fork})
                w.setBlockState(pos, Burial.uncover(w.getBlockState(pos)));
            p.teleport(w, centre.getX() + 1.6, centre.getY() + .33, centre.getZ() - 2.45, Set.of(), 24, 26);
        });
    }

    // Open a viewing trench in the disposable platform. Keep the target side root
    // intact and the two sowing plots, four blocks north, outside the trench.
    private void exposeTree(MinecraftClient c) {
        var support = c.world.getBlockState(site.down());
        if (!support.isOf(ROOT) || Burial.of(support) != Burial.ASH)
            throw new AssertionError("Missing ash around the first root: " + support);
        server(c, p -> {
            var w = p.getServerWorld();
            var feet = site.east().north(3).down(2);
            for (var q : BlockPos.iterate(site.add(-2, -3, -3), site.add(3, 0, 1))) {
                if (q.getX() <= site.getX() && q.getZ() >= site.getZ()) continue;
                if (q.getY() < feet.getY()) continue;
                if (q.getZ() <= site.getZ() - 2 || loose(w.getBlockState(q))) w.removeBlock(q, false);
            }
            p.teleport(w, feet.getX() + .5, feet.getY(), feet.getZ() + .5, Set.of(), 24, 9);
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
