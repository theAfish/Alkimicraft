package net.thenotfish.alkimicraft;

import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.*;
import net.minecraft.client.gui.screen.recipebook.*;
import net.minecraft.client.gui.widget.*;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.item.*;
import net.minecraft.recipe.book.RecipeBookCategory;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.thenotfish.alkimicraft.init.*;
import net.thenotfish.alkimicraft.preview.*;
import org.slf4j.LoggerFactory;

/** Exercise vanilla discovery, filters, button selection and crafting on a fresh survival player. */
final class RecipeBookTrial {
    private static final org.slf4j.Logger LOG = LoggerFactory.getLogger("RecipeBookTrial");
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static void server(MinecraftClient c, java.util.function.Consumer<ServerPlayerEntity> task) {
        var server = c.getServer();
        var id = c.player.getUuid();
        server.execute(() -> task.accept(server.getPlayerManager().getPlayer(id)));
    }

    private static void give(MinecraftClient c, Item item, int n) {
        server(c, player -> check(player.getInventory().insertStack(new ItemStack(item, n)), "Inventory full"));
    }

    private static void click(MinecraftClient c, ClickableWidget b) {
        int x = b.getX() + b.getWidth() / 2, y = b.getY() + b.getHeight() / 2;
        c.currentScreen.mouseClicked(x, y, 0);
        c.currentScreen.mouseReleased(x, y, 0);
    }

    private static RecipeBookWidget book(MinecraftClient c) {
        return ((RecipeBookProvider)c.currentScreen).getRecipeBookWidget();
    }

    private static void open(MinecraftClient c) {
        if (!book(c).isOpen()) click(c, c.currentScreen.children().stream()
                .filter(TexturedButtonWidget.class::isInstance).map(TexturedButtonWidget.class::cast).findFirst().orElseThrow());
        check(book(c).isOpen(), "Recipe book closed");
    }

    private static void filter(MinecraftClient c, boolean craftable) {
        var recipes = c.player.getRecipeBook();
        if (recipes.isFilteringCraftable(RecipeBookCategory.CRAFTING) != craftable)
            click(c, ((BookAccess)book(c)).getToggleCraftableButton());
        check(recipes.isFilteringCraftable(RecipeBookCategory.CRAFTING) == craftable, "Wrong filter");
    }

    private static AnimatedResultButton result(MinecraftClient c, String path) {
        var id = path.contains(":") ? Identifier.of(path) : AlkimiCraft.id(path);
        var results = ((ResultsAccess)((BookAccess)book(c)).getRecipesArea()).getResultButtons();
        return results.stream().filter(b -> b.visible && b.currentRecipe() != null
                && b.currentRecipe().id().equals(id)).findFirst().orElse(null);
    }

    private static void search(MinecraftClient c, String query) {
        var field = ((BookAccess)book(c)).getSearchField();
        click(c, field);
        field.setCursorToEnd(false);
        for (int i = field.getText().length(); i > 0; i--) c.currentScreen.keyPressed(259, 0, 0);
        for (char ch : query.toCharArray()) c.currentScreen.charTyped(ch, 0);
        check(field.getText().equals(query), "Search did not update " + field.getText());
    }

    private static void take(MinecraftClient c, Item item) {
        var handler = c.player.currentScreenHandler;
        check(handler.getSlot(0).getStack().isOf(item), "Wrong preview " + handler.getSlot(0).getStack());
        c.interactionManager.clickSlot(handler.syncId, 0, 0, SlotActionType.QUICK_MOVE, c.player);
    }

    private static void shot(MinecraftClient c, String name) {
        ScreenshotRecorder.saveScreenshot(c.runDirectory, name + ".png", c.getFramebuffer(), msg -> LOG.info(msg.getString()));
    }

    static boolean tick(MinecraftClient c, int t) {
        var recipes = c.player.getRecipeBook();
        var inv = c.player.getInventory();
        if (t == 0) {
            check(!recipes.contains(AlkimiCraft.id("fire_plough")) && !recipes.contains(AlkimiCraft.id("brush_barrier"))
                    && !recipes.contains(AlkimiCraft.id("plume_press")), "Not a fresh player");
            give(c, Items.STICK, 1);
        }
        if (t == 14) {
            check(recipes.contains(AlkimiCraft.id("fire_plough")) && recipes.contains(AlkimiCraft.id("brush_barrier"))
                    && !recipes.contains(AlkimiCraft.id("plume_press")), "Stick discovery failed");
            c.setScreen(new InventoryScreen(c.player));
        }
        if (t == 20) {
            open(c);
            filter(c, false);
        }
        if (t == 42) {
            check(result(c, "brush_barrier") != null && result(c, "fire_plough") != null, "Not shown in all");
            shot(c, "book-one-stick");
        }
        if (t == 46) filter(c, true);
        if (t == 56) {
            check(result(c, "brush_barrier") == null && result(c, "fire_plough") == null, "Filter ignored quantities");
            give(c, Items.STICK, 7);
        }
        if (t == 84) {
            check(result(c, "brush_barrier") != null && result(c, "fire_plough") != null, "Craftable icons absent");
            shot(c, "book-sticks");
            click(c, result(c, "brush_barrier"));
        }
        if (t == 99) {
            shot(c, "book-grid");
            take(c, ItemInit.BRUSH_BARRIER);
        }
        if (t == 110) click(c, result(c, "fire_plough"));
        if (t == 124) take(c, ItemInit.FIRE_PLOUGH);
        if (t == 136) {
            check(inv.count(ItemInit.BRUSH_BARRIER) == 1 && inv.count(ItemInit.FIRE_PLOUGH) == 1
                    && inv.count(Items.STICK) == 2, "Wrong inventory after crafting");
            LOG.info("BOOK_STICK_PASS one stick unlocks both, eight make grid + plough with two left");
            c.player.closeHandledScreen();
            give(c, ItemInit.DESERT_POPLAR_LOG, 1);
        }
        if (t == 154) {
            check(recipes.contains(Identifier.ofVanilla("bowl")) && recipes.contains(AlkimiCraft.id("plume_press"))
                    && recipes.contains(AlkimiCraft.id("wooden_barrel")) && recipes.contains(AlkimiCraft.id("wooden_bucket"))
                    && recipes.contains(AlkimiCraft.id("desert_poplar_planks"))
                    && !recipes.contains(AlkimiCraft.id("copper_ingot")), "Log discovery failed");
            server(c, p -> {
                var world = p.getServerWorld();
                var pos = p.getBlockPos().east();
                world.setBlockState(pos, Blocks.CRAFTING_TABLE.getDefaultState());
                p.openHandledScreen(world.getBlockState(pos).createScreenHandlerFactory(world, pos));
            });
        }
        if (t == 168) {
            check(c.currentScreen instanceof CraftingScreen, "No crafting screen");
            open(c);
            filter(c, true);
            check(result(c, "plume_press") == null, "Press craftable from just a log");
            filter(c, false);
            search(c, "press");
        }
        if (t == 183) {
            check(result(c, "plume_press") != null, "No press before manual crafting");
            click(c, result(c, "plume_press"));
        }
        if (t == 200) {
            shot(c, "book-log");
            give(c, ItemInit.DESERT_POPLAR_PLANKS, 8);
            give(c, ItemInit.DESERT_POPLAR_SLAB, 6);
        }
        if (t == 216) filter(c, true);
        if (t == 226) click(c, result(c, "plume_press"));
        if (t == 247) {
            shot(c, "book-press");
            take(c, ItemInit.PLUME_PRESS);
        }
        if (t == 260) {
            check(inv.count(ItemInit.PLUME_PRESS) == 1 && inv.count(ItemInit.DESERT_POPLAR_PLANKS) == 5
                    && inv.count(ItemInit.DESERT_POPLAR_SLAB) == 3 && inv.count(Items.STICK) == 1, "Press payment");
            LOG.info("BOOK_WOOD_PASS log -> vanilla bowl, press, buckets, planks. Crafted press via vanilla book");
            give(c, ItemInit.DESERT_POPLAR_PLANKS, 12);
            give(c, ItemInit.DESERT_POPLAR_SLAB, 6);
        }
        if (t >= 275 && t < 380) {
            int i = (t - 275) / 35;
            int step = (t - 275) % 35;
            String[] terms = {"bowl", "bucket", "barrel"};
            String[] keys = {"minecraft:bowl", "wooden_bucket", "wooden_barrel"};
            Item[] outputs = {Items.BOWL, ItemInit.WOODEN_BUCKET, ItemInit.WOODEN_BARREL};
            if (step == 0) search(c, terms[i]);
            if (step == 8) {
                var button = result(c, keys[i]);
                check(button != null, "Missing button for " + keys[i]);
                click(c, button);
            }
            if (step == 22) {
                shot(c, "book-" + terms[i]);
                take(c, outputs[i]);
            }
            if (step == 33) check(inv.count(outputs[i]) > 0, "No output " + keys[i]);
        }
        if (t == 381) {
            LOG.info("BOOK_VESSELS_PASS crafted vanilla bowl, wooden bucket and collector");
            c.player.closeHandledScreen();
            server(c, p -> {
                // Simulate an inventory restored before the first container-change notification.
                var id = AlkimiCraft.id("plume_string");
                p.getInventory().setStack(25, ItemInit.PLUME_FIBER.getDefaultStack());
                check(!p.getRecipeBook().contains(id), "Unexpected early unlock");
                RecipeInit.discoverCarriedMaterials(p);
                RecipeInit.discoverCarriedMaterials(p);
                check(p.getRecipeBook().contains(id), "Existing inventory not recognized");
                LOG.info("BOOK_RETURN_PASS stored dry fiber recognized on replay");
            });
        }
        if (t == 397) check(recipes.contains(AlkimiCraft.id("plume_string")), "Backfill not synced");
        return t >= 404;
    }
}
