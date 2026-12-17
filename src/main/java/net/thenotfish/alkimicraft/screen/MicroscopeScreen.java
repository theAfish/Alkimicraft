package net.thenotfish.alkimicraft.screen;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.thenotfish.alkimicraft.AlkimiCraft;

public class MicroscopeScreen extends HandledScreen<ScreenHandler> {
    private static final Identifier TEXTURE = Identifier.of(AlkimiCraft.MOD_ID, "textures/gui/container/microscope.png");
    private static final int window_x = 83;
    private static final int window_y = 84;
    private static final int bg_x = 256;
    private static final int bg_y = 256;
    private static final int bg_start_x = 0;
    private static final int bg_start_y = 256;

    public MicroscopeScreen(ScreenHandler screenHandler, PlayerInventory playerInventory, Text text) {
        super(screenHandler, playerInventory, text);
        this.titleX = 0;
        this.titleY = 0;
    }

    @Override
    protected void drawBackground(DrawContext matrixStack, float f, int i, int j) {
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2 - 21;
        matrixStack.drawTexture(TEXTURE, x, y, 0, 0, 176, 187, 512,512);

//        int k = ((MicroscopeScreenHandler)this.handler).getMixProgress();
        matrixStack.drawTexture(TEXTURE, x+86, y+7, Math.max(bg_start_x, Math.min(i-100, bg_start_x + bg_x -window_x)), Math.max(bg_start_y, Math.min(j+100, bg_start_y + bg_y-window_y)), window_x, window_y, 512, 512);
        matrixStack.drawTexture(TEXTURE, x+86, y+7, 176, 0, 83, 84, 512, 512);
    }
}
