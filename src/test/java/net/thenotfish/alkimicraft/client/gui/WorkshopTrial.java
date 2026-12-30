package net.thenotfish.alkimicraft.client.gui;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.recipe.CraftingRecipe;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.world.GameMode;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.glass.Glassworks;
import net.thenotfish.alkimicraft.init.ItemInit;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Locale;

import static org.lwjgl.glfw.GLFW.*;

/** Exercise the actual field guide link and workshop controls in a fresh client world. */
public final class WorkshopTrial {
    private enum Phase { GUIDE, PLAYING, PAUSED, ADVANCE, PAGE, LAYERS, WAIT_FOR_ITEMS, WORLD_KEY, INVENTORY_KEY }
    private Phase phase = Phase.GUIDE;
    private GuideBookScreen guide;
    private int frames, chapter, step;
    private float paused;

    public boolean tick(MinecraftClient client) {
        if (phase == Phase.WAIT_FOR_ITEMS || phase == Phase.WORLD_KEY || phase == Phase.INVENTORY_KEY)
            return shortcuts(client);
        if (guide == null) {
            if (!client.player.getMainHandStack().isOf(ItemInit.PLANT_GUIDE) || client.currentScreen != null)
                return false;
            validate(client);
            GuideBookScreen.open(Hand.MAIN_HAND);
            guide = (GuideBookScreen) client.currentScreen;
            watch(guide);
            return false;
        }
        // Slow machines may process several ticks between renders.
        if (frames < (phase == Phase.LAYERS ? 10 : 3)) return false;
        frames = 0;
        int left = guide.left, right = guide.right, span = guide.span;
        if (phase == Phase.GUIDE) {
            shot(client, "guide");
            click(guide, right + span / 2, 206);
            if (!(client.currentScreen instanceof WorkshopScreen screen))
                throw new AssertionError("Workshop did not open from the field guide");
            watch(screen);
            click(screen, left + span / 2, 22);
            click(screen, right + span * 5 / 6, 83);
            if (screen.lesson.steps[screen.index] != WorkshopStep.ROOF) throw new AssertionError("Missing flue link");
            click(screen, right + span / 2 - 35, 73);
            if (screen.lesson.steps[screen.index] != WorkshopStep.WALL) throw new AssertionError("Missing brick recipe");
            screen.keyPressed(GLFW_KEY_BACKSPACE, 0, 0);
            if (screen.lesson.steps[screen.index] != WorkshopStep.ROOF) throw new AssertionError("Lost flue page");
            screen.mouseClicked(left, screen.y + 116, 1);
            if (screen.index != 0) throw new AssertionError("Lost kiln overview");
            click(screen, right + 5 * span / 6, 208);
            if (screen.lesson != WorkshopLesson.KILN || screen.index != 1)
                throw new AssertionError("Could not advance the kiln lesson");
            click(screen, right + span / 6, 208);
            if (screen.index != 0) throw new AssertionError("Previous button failed");
            screen.keyPressed(GLFW_KEY_RIGHT, 0, 0);
            if (screen.index != 1) throw new AssertionError("Right key failed");
            screen.keyPressed(GLFW_KEY_LEFT, 0, 0);
            if (screen.index != 0) throw new AssertionError("Left key failed");
            screen.keyPressed(GLFW_KEY_RIGHT, 0, 0);
            screen.keyPressed(GLFW_KEY_HOME, 0, 0);
            if (screen.index != 0 || !screen.playing) throw new AssertionError("Replay failed");
            phase = Phase.PLAYING;
            return false;
        }
        if (!(client.currentScreen instanceof WorkshopScreen screen)) throw new AssertionError("Lost workshop");
        if (phase == Phase.PLAYING) {
            if (screen.progress <= 0 || screen.progress > 1) throw new AssertionError("Scene did not animate");
            screen.keyPressed(GLFW_KEY_SPACE, 0, 0);
            paused = screen.progress;
            phase = Phase.PAUSED;
            return false;
        }
        if (phase == Phase.PAUSED) {
            if (screen.playing || screen.progress != paused) throw new AssertionError("Pause failed");
            click(screen, right + span / 2, 208);
            if (!screen.playing) throw new AssertionError("Play button failed");
            screen.progress = .99999f;
            phase = Phase.ADVANCE;
            return false;
        }
        if (phase == Phase.ADVANCE) {
            if (screen.index != 1 || !screen.playing) throw new AssertionError("Auto-advance failed");
            phase = Phase.PAGE;
        } else {
            var lesson = WorkshopLesson.values()[chapter];
            if (screen.lesson != lesson || screen.index != step || screen.playing || screen.progress != .75f)
                throw new AssertionError("Failed to hold " + lesson + " step " + step);
            if (phase == Phase.PAGE) {
                shot(client, lesson.name().toLowerCase(Locale.ROOT) + "-" + (step + 1));
                if (lesson.steps[step] == WorkshopStep.ROOF) {
                    int x = left + span / 2, y = screen.y + 110;
                    if (!screen.mouseClicked(x, y, 0) || !screen.mouseDragged(x + 34, y + 10, 0, 34, 10))
                        throw new AssertionError("Kiln rotation failed");
                    screen.mouseReleased(x + 34, y + 10, 0);
                    click(screen, left + 5 * span / 8, 208);
                    phase = Phase.LAYERS;
                    return false;
                }
            } else {
                shot(client, "kiln-layers");
                click(screen, left + 7 * span / 8, 208);
                phase = Phase.PAGE;
            }
            if (++step == lesson.steps.length) {
                step = 0;
                if (++chapter == WorkshopLesson.values().length) {
                    screen.keyPressed(GLFW_KEY_ESCAPE, 0, 0);
                    if (client.currentScreen != guide) throw new AssertionError("Lost original field guide");
                    guide.close();
                    prepareInventory(client);
                    phase = Phase.WAIT_FOR_ITEMS;
                    return false;
                }
            }
        }
        var lesson = WorkshopLesson.values()[chapter];
        if (step == 0) {
            int x = chapter < 3 ? left : right;
            int width = chapter < 3 ? span : span - 18;
            click(screen, x + (2 * (chapter % 3) + 1) * width / 6, 22);
        } else {
            screen.keyPressed(GLFW_KEY_SPACE, 0, 0);
            click(screen, right + (2 * step + 1) * span / (2 * lesson.steps.length), 185);
        }
        if (screen.playing) screen.keyPressed(GLFW_KEY_SPACE, 0, 0);
        screen.progress = .75f;
        return false;
    }

    // Change modes only after all plates have been captured. The preview starts in flight.
    private static void prepareInventory(MinecraftClient client) {
        var server = client.getServer();
        var id = client.player.getUuid();
        server.execute(() -> {
            var player = server.getPlayerManager().getPlayer(id);
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 500));
            player.changeGameMode(GameMode.SURVIVAL);
            player.setStackInHand(Hand.MAIN_HAND, ItemInit.SIEVE.getDefaultStack());
            player.setStackInHand(Hand.OFF_HAND, Glassworks.STONE_HAMMER.getDefaultStack());
            player.currentScreenHandler.sendContentUpdates();
        });
    }

    private boolean shortcuts(MinecraftClient client) {
        if (phase == Phase.WAIT_FOR_ITEMS) {
            if (client.interactionManager.hasCreativeInventory() || !client.player.getMainHandStack().isOf(ItemInit.SIEVE)
                    || !client.player.getOffHandStack().isOf(Glassworks.STONE_HAMMER)) return false;
            KeyBinding.onKeyPressed(InputUtil.fromKeyCode(GLFW_KEY_G, 0));
            phase = Phase.WORLD_KEY;
            return false;
        }
        if (phase == Phase.WORLD_KEY) {
            if (!(client.currentScreen instanceof WorkshopScreen screen) || screen.lesson != WorkshopLesson.WIND)
                throw new AssertionError("Held sieve did not open the wind lesson");
            screen.keyPressed(GLFW_KEY_ESCAPE, 0, 0);
            if (client.currentScreen != null) throw new AssertionError("Did not return to the world");
            client.setScreen(new InventoryScreen(client.player) {
                @Override public void render(DrawContext g, int mouseX, int mouseY, float delta) {
                    var slot = handler.getSlot(PlayerScreenHandler.OFFHAND_ID);
                    super.render(g, x + slot.x + 8, y + slot.y + 8, delta);
                }
            });
            watch(client.currentScreen);
            phase = Phase.INVENTORY_KEY;
            return false;
        }
        if (frames < 3) return false;
        shot(client, "inventory");
        var inventory = client.currentScreen;
        if (ScreenKeyboardEvents.allowKeyPress(inventory).invoker().allowKeyPress(inventory, GLFW_KEY_G, 0, 0)
                || !(client.currentScreen instanceof WorkshopScreen screen)
                || screen.lesson.steps[screen.index] != WorkshopStep.HAMMER)
            throw new AssertionError("Hovered hammer did not open the forge lesson");
        screen.keyPressed(GLFW_KEY_ESCAPE, 0, 0);
        if (client.currentScreen != inventory) throw new AssertionError("Lost original inventory");
        LoggerFactory.getLogger(WorkshopTrial.class).info("WORKSHOP CLIENT PASS {}", client.getLanguageManager().getLanguage());
        return true;
    }

    private void watch(Screen screen) {
        ScreenEvents.afterRender(screen).register((s, g, mx, my, delta) -> frames++);
    }

    private static void click(FieldBookScreen screen, int x, int y) {
        if (!screen.mouseClicked(x, screen.y + y, 0)) throw new AssertionError("No button at " + x + ", " + y);
        screen.mouseReleased(x, screen.y + y, 0);
    }

    private static void shot(MinecraftClient client, String name) {
        try (var image = ScreenshotRecorder.takeScreenshot(client.getFramebuffer())) {
            var directory = client.runDirectory.toPath().resolve("screenshots");
            image.writeTo(Files.createDirectories(directory).resolve("workshop-" + name + ".png"));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void validate(MinecraftClient client) {
        String language = client.getLanguageManager().getLanguage();
        if (!language.equals(System.getProperty("alkimicraft.workshopPreview")))
            throw new AssertionError("Unexpected preview language " + language);
        var overflow = new ArrayList<String>();
        for (var lesson : WorkshopLesson.values()) {
            translated(lesson.title());
            if (WorkshopLesson.forItem(lesson.icon).lesson() != lesson) throw new AssertionError("Broken topic " + lesson);
            for (var step : lesson.steps) {
                translated(step.title());
                var body = step.body();
                translated(body);
                for (int width = 130; width <= 172; width++) {
                    var lines = FieldBookScreen.wrapParagraph(client.textRenderer, body, width);
                    if (lines.size() > 6) {
                        overflow.add(step + " needs " + lines.size() + " lines at " + width + "px");
                        break;
                    }
                    for (var line : lines) {
                        if (client.textRenderer.getWidth(line) > width ||
                                !line.accept((i, style, c) -> i > 0 || "，。？！、」）".indexOf(c) == -1))
                            throw new AssertionError("Bad line break at " + width + "px: " + body.getString());
                    }
                }
                if (step.recipe == null) continue;
                var recipe = client.world.getRecipeManager().get(AlkimiCraft.id(step.recipe))
                        .orElseThrow(() -> new AssertionError("Missing recipe " + step.recipe)).value();
                if (!(recipe instanceof CraftingRecipe) || !recipe.fits(2, 2)
                        || recipe.getResult(client.world.getRegistryManager()).isEmpty())
                    throw new AssertionError("Expected a 2x2 recipe for " + step.recipe);
            }
        }
        if (!overflow.isEmpty()) throw new AssertionError("Workshop page overflow " + language + " " + overflow);
    }

    private static void translated(Text text) {
        var value = text.getString();
        if (value.isBlank() || value.startsWith("workshop.") || value.contains("%s"))
            throw new AssertionError("Missing workshop translation " + value);
    }
}
