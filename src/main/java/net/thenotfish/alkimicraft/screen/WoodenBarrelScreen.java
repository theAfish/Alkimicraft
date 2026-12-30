package net.thenotfish.alkimicraft.screen;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.init.ItemInit;

public class WoodenBarrelScreen extends HandledScreen<WoodenBarrelScreenHandler> {
    private static final Identifier TEXTURE = Identifier.of(AlkimiCraft.MOD_ID, "textures/gui/container/wooden_barrel.png");
    private static final Identifier PROGRESS = Identifier.of(AlkimiCraft.MOD_ID, "textures/gui/container/barrel_progress.png");
    private final ItemStack barrel = ItemInit.WOODEN_BARREL.getDefaultStack();

    public WoodenBarrelScreen(WoodenBarrelScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
    }

    @Override
    protected void drawBackground(DrawContext matrices, float delta, int mouseX, int mouseY) {
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        matrices.drawTexture(TEXTURE, x, y, 0, 0, backgroundWidth, backgroundHeight);
        // Cover the painted icon with a clean patch of the panel, then use the actual barrel model.
        matrices.drawTexture(TEXTURE, x + 14, y + 28, 14, 51, 16, 21);
        matrices.drawItem(barrel, x + 14, y + 30);
        int width = Math.min(24, handler.getMixProgress() + 1);
        matrices.drawTexture(PROGRESS, x + 88, y + 35, 0, 0, width, 16, 24, 16);
    }

    @Override
    public void render(DrawContext matrices, int mouseX, int mouseY, float delta) {
        super.render(matrices, mouseX, mouseY, delta);
        drawMouseoverTooltip(matrices, mouseX, mouseY);
    }

    @Override
    protected void init() {
        super.init();
        // Center the title
        titleX = (backgroundWidth - textRenderer.getWidth(title)) / 2;
    }
}
