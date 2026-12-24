package net.thenotfish.alkimicraft.client.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.thenotfish.alkimicraft.client.model.ColonyModel;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.items.PlantGuide;
import org.lwjgl.glfw.GLFW;
import org.slf4j.LoggerFactory;

/** Exercise real widgets and packets. Allow multiple frames to render between each input. */
public final class FieldGuideTrial {
    private int step, delay;
    private boolean showingColony, showingNotes;

    public boolean tick(MinecraftClient client) {
        if (delay-- > 0) return false;
        if (!(client.currentScreen instanceof GuideBookScreen screen)) throw new AssertionError("Guide did not open");
        int w = Math.min(screen.width - 4, 400) & ~1;
        int left = (screen.width - w) / 2 + 13, right = (screen.width - w) / 2 + w / 2 + 11;
        int span = w / 2 - 24, y = (screen.height - 234) / 2;
        delay = 4;
        switch (step++) {
            case 0 -> {
                validate(client);
                shot(client, "guide");
                click(screen, right + 12, y + 157);
            }
            case 1 -> {
                shot(client, "basin");
                click(screen, right + span - 37, y + 18);
            }
            case 2 -> {
                shot(client, "soil");
                click(screen, right + 17, y + 131);
            }
            case 3 -> {
                shot(client, "soil-mix");
                click(screen, right + 22, y + 18);
                click(screen, right + 24, y + 107);
                click(screen, right + span / 2, y + 206);
                click(screen, right + 20, y + 206);
                delay = 20;
            }
            case 4 -> {
                checkTaken(client, FieldEntry.EMBER, 1);
                shot(client, "specimen");
                click(screen, left + 16, y + 168);
            }
            case 5 -> {
                shot(client, "emberbud-young");
                click(screen, right + span - 42, y + 18);
            }
            case 6 -> {
                shot(client, "notes");
                click(screen, right + 30, y + 160);
            }
            case 7 -> {
                shot(client, "moss-page");
                click(screen, left + span - 18, y + 18);
            }
            case 8 -> {
                shot(client, showingNotes ? "notes-moss" : "moss-colony");
                click(screen, right + span - 42, y + 18);
                showingNotes = !showingNotes;
                if (showingNotes) step--;
                else click(screen, left + 16, y + 167);
            }
            case 9 -> {
                shot(client, "moss-spores");
                click(screen, left + span - 16, y + 167);
                click(screen, right + span - 25, y + 206);
                delay = 20;
            }
            case 10 -> {
                checkTaken(client, FieldEntry.MOSS, PlantGuide.CAPACITY);
                shot(client, "empty-stock");
                screen.keyPressed(GLFW.GLFW_KEY_RIGHT, 0, 0);
            }
            default -> {
                int current = step - 10;
                if (current < ItemInit.SEEDS.size()) {
                    var entry = FieldEntry.at(current);
                    var name = entry.name().toLowerCase(java.util.Locale.ROOT);
                    if (showingNotes) {
                        shot(client, "notes-" + name);
                        showingNotes = false;
                        screen.keyPressed(GLFW.GLFW_KEY_RIGHT, 0, 0);
                    } else {
                        shot(client, (showingColony ? "colony-" : "plate-") + name);
                        showingColony = entry.isMat() && !showingColony;
                        showingNotes = !showingColony;
                        click(screen, showingColony ? left + span - 18 : right + span - 42, y + 18);
                        step--;
                    }
                } else if (current == ItemInit.SEEDS.size()) {
                    click(screen, left + 20, y + 18);
                    click(screen, left + span - 18, y + 210);
                } else if (current == ItemInit.SEEDS.size() + 1) {
                    shot(client, "second-index");
                    click(screen, left + 20, y + 114);
                    click(screen, right + 20, y + 206);
                    delay = 20;
                } else {
                    for (var entry : FieldEntry.values()) checkTaken(client, entry, switch (entry) {
                        case EMBER, RESURRECTION -> 1;
                        case MOSS -> PlantGuide.CAPACITY;
                        default -> 0;
                    });
                    shot(client, "pioneers");
                    LoggerFactory.getLogger(FieldGuideTrial.class).info("FIELD_GUIDE_PASS all species, links and stocks");
                    return true;
                }
            }
        }
        return false;
    }

    private static void click(GuideBookScreen screen, int x, int y) {
        if (!screen.mouseClicked(x, y, 0)) throw new AssertionError("No button at " + x + ", " + y);
    }

    private static void checkTaken(MinecraftClient client, FieldEntry entry, int count) {
        if (client.player.getInventory().count(entry.seed) != count ||
                PlantGuide.remaining(client.player.getMainHandStack(), entry.seed) != PlantGuide.CAPACITY - count)
            throw new AssertionError("Wrong stock for " + entry);
    }

    private static void shot(MinecraftClient client, String name) {
        ScreenshotRecorder.saveScreenshot(client.runDirectory, name + ".png", client.getFramebuffer(), msg -> {});
    }

    private static void resource(MinecraftClient client, Identifier id) {
        if (id != null && client.getResourceManager().getResource(id).isEmpty())
            throw new AssertionError("Missing plate texture " + id);
    }

    private static void checkParagraph(MinecraftClient client, Text text, int height) {
        String value = text.getString();
        if (value.isBlank() || value.startsWith("guide.") || value.contains("/alki") || value.contains("%s"))
            throw new AssertionError("Unexpected guide text: " + value);
        // At Minecraft's smallest 320px GUI, the book leaves 130px per paragraph.
        for (int width = 130; width <= 172; width++) {
            var lines = GuideBookScreen.wrapParagraph(client.textRenderer, text, width);
            if (lines.size() * client.textRenderer.fontHeight > height)
                throw new AssertionError("Guide text does not fit at " + width + "px: " + value);
            for (var line : lines) {
                if (client.textRenderer.getWidth(line) > width ||
                        !line.accept((i, style, c) -> i > 0 || "，。？！、」）".indexOf(c) == -1))
                    throw new AssertionError("Bad line break: " + value);
            }
        }
    }

    private static void validate(MinecraftClient client) {
        for (var block : java.util.List.of(BlockInit.CINDERMOSS, BlockInit.ROCK_LICHEN, BlockInit.SAND_CRUST))
            for (var state : block.getStateManager().getStates())
                if (!(client.getBlockRenderManager().getModels().getModel(state) instanceof ColonyModel))
                    throw new AssertionError("Missing connected model for " + state);
        for (int layer = 0; layer < 4; layer++) {
            String hint = Text.translatable("pioneer.status", BlockInit.CINDERMOSS.getName(),
                    Text.translatable("ashplant.sand." + layer)).getString();
            if (hint.contains("pioneer.") || hint.contains("ashplant.") || hint.contains("%"))
                throw new AssertionError("Unexpected cindermoss hint: " + hint);
        }
        for (var route : FieldRoutes.values()) {
            checkParagraph(client, route.details(), 64);
            if (route.title().getString().startsWith("guide."))
                throw new AssertionError("Untranslated field method " + route);
            for (var link : route.links)
                if (!ItemInit.SEEDS.contains(link.seed)) throw new AssertionError("Broken route link " + link);
        }
        for (var seed : ItemInit.SEEDS) {
            var entry = FieldEntry.of(seed);
            if (entry == null || FieldEntry.of(entry.related) == null ||
                    entry.caption("phases").getString().split("[|]").length != entry.samples.length)
                throw new AssertionError("Incomplete guide entry for " + seed);
            checkParagraph(client, entry.caption("summary"), 41);
            checkParagraph(client, FieldEntry.label(entry.key), entry.isMat() ? 94 : 108);
            for (String section : new String[]{"name", "heading", "diagram", "soil", "phases"}) {
                String caption = entry.caption(section).getString();
                if (caption.isBlank() || caption.startsWith("guide.")) throw new AssertionError("Missing " + section + " for " + seed);
            }
            resource(client, entry.habitat);
            resource(client, entry.runners);
            for (var frame : entry.samples) {
                resource(client, frame.sprite());
                resource(client, frame.overlay());
            }
        }
    }
}
