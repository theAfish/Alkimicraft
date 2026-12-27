package net.thenotfish.alkimicraft.client;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.thenotfish.alkimicraft.blocks.Grinding;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;

/** Show the matching mortar step after a short look, or both steps with empty hands. */
public final class GrindingGuide {
    private static BlockPos target;
    private static int since;

    public static void init() {
        var pebbles = ItemInit.PEBBLE.getDefaultStack();
        var crush = Grinding.match(pebbles);
        pebbles.setCount(crush.cost());
        var gravel = crush.product().getDefaultStack();
        var sand = Grinding.match(gravel).product().getDefaultStack();
        HudRenderCallback.EVENT.register((g, delta) -> {
            var client = MinecraftClient.getInstance();
            var player = client.player;
            if (player == null || client.world == null || client.options.hudHidden || client.currentScreen != null
                    || player.isSpectator() || !(client.crosshairTarget instanceof BlockHitResult hit)
                    || hit.getType() != HitResult.Type.BLOCK || !client.world.getBlockState(hit.getBlockPos()).isOf(BlockInit.STONE_MORTAR)) {
                target = null;
                return;
            }
            var held = player.getMainHandStack();
            if (held.isEmpty()) held = player.getOffHandStack();
            if (!held.isEmpty() && Grinding.match(held) == null) {
                target = null;
                return;
            }
            if (!hit.getBlockPos().equals(target)) {
                target = hit.getBlockPos();
                since = player.age;
            }
            if (player.age - since < 5) return;
            int x = g.getScaledWindowWidth() / 2 + 25, y = g.getScaledWindowHeight() / 2 + 12;
            g.fill(x - 2, y - 2, x + (held.isEmpty() ? 74 : 46), y + 18, 0x88000000);
            if (!held.isOf(gravel.getItem())) {
                g.drawItem(pebbles, x, y);
                g.drawItemInSlot(client.textRenderer, pebbles, x, y);
                arrow(g, x + 18, y + 8, !held.isEmpty() && held.getCount() < crush.cost());
                x += 28;
            }
            g.drawItem(gravel, x, y);
            if (!held.isOf(pebbles.getItem())) {
                arrow(g, x + 18, y + 8, false);
                g.drawItem(sand, x + 28, y);
            }
        });
    }

    private static void arrow(DrawContext g, int x, int y, boolean shortOfInput) {
        int color = shortOfInput ? 0xffef8666 : 0xfff2edce;
        g.fill(x, y, x + 8, y + 1, color);
        for (int i = 1; i <= 2; i++) {
            g.fill(x + 6 - i, y - i, x + 8 - i, y - i + 1, color);
            g.fill(x + 6 - i, y + i, x + 8 - i, y + i + 1, color);
        }
    }
}
