package net.thenotfish.alkimicraft.client.gui;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.thenotfish.alkimicraft.mixin.WorkshopSearchAccess;
import net.thenotfish.alkimicraft.mixin.WorkshopSlotAccess;
import org.lwjgl.glfw.GLFW;

@Environment(EnvType.CLIENT)
public final class WorkshopKey {
    private static final KeyBinding OPEN = new KeyBinding("key.alkimicraft.workshop",
            GLFW.GLFW_KEY_G, KeyBinding.MISC_CATEGORY);

    private WorkshopKey() {}

    public static void init() {
        KeyBindingHelper.registerKeyBinding(OPEN);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (OPEN.wasPressed()) {
                if (client.player != null && client.world != null && client.currentScreen == null && client.getOverlay() == null)
                    WorkshopScreen.open(null, target(client));
            }
        });
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof InventoryScreen || screen instanceof CreativeInventoryScreen)) return;
            ScreenKeyboardEvents.allowKeyPress(screen).register((s, key, scan, mods) ->
                    !OPEN.matchesKey(key, scan) || !openHovered(s));
            ScreenMouseEvents.allowMouseClick(screen).register((s, x, y, button) ->
                    !OPEN.matchesMouse(button) || !openHovered(s));
        });
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            if (stack == hovered(MinecraftClient.getInstance().currentScreen)
                    && WorkshopLesson.forItem(stack.getItem()) != null)
                lines.add(hint().copy().formatted(Formatting.AQUA));
        });
    }

    static Text hint() {
        return OPEN.isUnbound() ? WorkshopLesson.label("title") : WorkshopLesson.label("hint", OPEN.getBoundKeyLocalizedText());
    }

    private static WorkshopLesson.Page target(MinecraftClient client) {
        WorkshopLesson.Page lesson = null;
        if (client.crosshairTarget instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK)
            lesson = WorkshopLesson.forItem(client.world.getBlockState(hit.getBlockPos()).getBlock().asItem());
        if (lesson == null) lesson = WorkshopLesson.forItem(client.player.getMainHandStack().getItem());
        if (lesson == null) lesson = WorkshopLesson.forItem(client.player.getOffHandStack().getItem());
        return lesson == null ? new WorkshopLesson.Page(WorkshopLesson.KILN, 0) : lesson;
    }

    private static boolean openHovered(Screen screen) {
        var stack = hovered(screen);
        if (stack.isEmpty()) return false;
        var lesson = WorkshopLesson.forItem(stack.getItem());
        if (lesson == null) return false;
        WorkshopScreen.open(screen, lesson);
        return true;
    }

    // Share the exact same eligibility test between the tooltip and the shortcut.
    private static ItemStack hovered(Screen screen) {
        if (!(screen instanceof InventoryScreen || screen instanceof CreativeInventoryScreen) || OPEN.isUnbound()
                || OPEN.matchesMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT) || OPEN.matchesMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT)
                || !((HandledScreen<?>) screen).getScreenHandler().getCursorStack().isEmpty()) return ItemStack.EMPTY;
        var slot = ((WorkshopSlotAccess) screen).alkimicraft$focusedSlot();
        if (slot == null || !slot.hasStack()) return ItemStack.EMPTY;
        for (var child : screen.children())
            if (child instanceof TextFieldWidget field && field.isVisible() && field.isFocused()) return ItemStack.EMPTY;
        if (screen instanceof InventoryScreen inventory) {
            // Removing the player screen clears the client-side crafting result.
            if (inventory.getScreenHandler().getSlot(PlayerScreenHandler.CRAFTING_RESULT_ID).hasStack()) return ItemStack.EMPTY;
            if (inventory.getRecipeBookWidget().isOpen()) {
                var book = (WorkshopSearchAccess) inventory.getRecipeBookWidget();
                if (book.alkimicraft$narrow() || book.alkimicraft$searchField().isFocused()) return ItemStack.EMPTY;
            }
        }
        return slot.getStack();
    }
}
