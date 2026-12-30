package net.thenotfish.alkimicraft.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.thenotfish.alkimicraft.blocks.Sieve;
import net.thenotfish.alkimicraft.blocks.SieveStroke;
import net.thenotfish.alkimicraft.blocks.SortingBlock;
import net.thenotfish.alkimicraft.init.ItemInit;

public final class SieveInput {
    private static BlockPos tray;
    private static int ticks;

    public static void init() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (!world.isClient || player.isSpectator()) return ActionResult.PASS;
            // Vanilla repeats use every four ticks. Only the first click may load or lift.
            if (tray != null) return ActionResult.FAIL;
            if (player.isSneaking()) return ActionResult.PASS;
            var pos = hit.getBlockPos();
            var target = SortingBlock.trayAt(world, pos);
            if (target == null) return ActionResult.PASS;
            int stage = world.getBlockState(target).get(Sieve.STAGE);
            if (stage >= Sieve.BATCH || target.equals(pos) && player.getStackInHand(hand).isOf(ItemInit.ASH)) {
                tray = target;
                ticks = 0;
            }
            return ActionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (tray == null) return;
            if (client.world == null || client.player == null || !client.options.useKey.isPressed()) {
                tray = null;
                return;
            }
            if (client.currentScreen != null || client.isPaused() || client.options.attackKey.isPressed()
                    || client.player.isSneaking() || client.player.isUsingItem()
                    || !(client.crosshairTarget instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK
                    || !tray.equals(SortingBlock.trayAt(client.world, hit.getBlockPos()))) {
                ticks = 0;
                return;
            }
            int stage = client.world.getBlockState(tray).get(Sieve.STAGE);
            if (Sieve.canSift(stage) && ++ticks % SieveStroke.INTERVAL == 0
                    && ClientPlayNetworking.canSend(SieveStroke.ID)) {
                ClientPlayNetworking.send(new SieveStroke(tray));
            }
        });
    }
}
