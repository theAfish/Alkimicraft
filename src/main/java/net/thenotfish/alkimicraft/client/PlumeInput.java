package net.thenotfish.alkimicraft.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.thenotfish.alkimicraft.blocks.PlumeHarvest;

public final class PlumeInput {
    private static BlockPos target;
    private static int session, slot, percent;
    private static boolean shears;

    public static int progress() { return percent; }

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(PlumeHarvest.Progress.ID, (packet, context) -> {
            if (target != null && session == packet.session()) percent = packet.percent();
        });
        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((g, delta) -> {
            var client = net.minecraft.client.MinecraftClient.getInstance();
            if (percent <= 0 || client.options.hudHidden || client.currentScreen != null
                    || !client.options.useKey.isPressed() || !(client.crosshairTarget instanceof BlockHitResult hit)
                    || !hit.getBlockPos().equals(target)) return;
            if (client.player == null || client.world == null || client.player.getInventory().selectedSlot != slot
                    || shears != !client.player.getMainHandStack().isEmpty()
                    || !PlumeHarvest.canGather(client.player, client.world.getBlockState(target))) return;
            int x = g.getScaledWindowWidth() / 2 - 12, y = g.getScaledWindowHeight() / 2 + 13;
            g.fill(x - 1, y - 1, x + 25, y + 3, 0xb0000000);
            g.fill(x, y, x + 24, y + 2, 0x88565956);
            g.fill(x, y, x + Math.max(1, 24 * percent / 100), y + 2, 0xfff2edce);
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.world == null || client.getNetworkHandler() == null) {
                target = null;
                percent = 0;
                return;
            }
            if (client.currentScreen == null && !client.isPaused() && client.options.useKey.isPressed()
                    && !client.options.attackKey.isPressed() && client.crosshairTarget instanceof BlockHitResult hit
                    && hit.getType() == HitResult.Type.BLOCK
                    && PlumeHarvest.canGather(client.player, client.world.getBlockState(hit.getBlockPos()))
                    && ClientPlayNetworking.canSend(PlumeHarvest.Hold.ID)) {
                int selected = client.player.getInventory().selectedSlot;
                boolean cutting = !client.player.getMainHandStack().isEmpty();
                if (!hit.getBlockPos().equals(target) || selected != slot || cutting != shears) {
                    target = hit.getBlockPos();
                    percent = 0;
                    session++;
                    slot = selected;
                    shears = cutting;
                }
                ClientPlayNetworking.send(new PlumeHarvest.Hold(target, true, session));
            } else if (target != null) {
                if (ClientPlayNetworking.canSend(PlumeHarvest.Hold.ID))
                    ClientPlayNetworking.send(new PlumeHarvest.Hold(BlockPos.ORIGIN, false, session));
                target = null;
                percent = 0;
            }
        });
    }
}
