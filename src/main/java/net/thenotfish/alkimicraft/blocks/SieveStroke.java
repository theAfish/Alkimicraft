package net.thenotfish.alkimicraft.blocks;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.init.BlockInit;

/** A pulse of held use is distinct from a fresh click, even if the last result is still in flight. */
public record SieveStroke(BlockPos tray) implements CustomPayload {
    public static final Id<SieveStroke> ID = new Id<>(AlkimiCraft.id("sieve_stroke"));
    public static final int INTERVAL = 5;

    @Override public Id<SieveStroke> getId() { return ID; }

    public static void init() {
        PayloadTypeRegistry.playC2S().register(ID, BlockPos.PACKET_CODEC.xmap(SieveStroke::new, SieveStroke::tray));
        ServerPlayNetworking.registerGlobalReceiver(ID, (stroke, context) -> stroke.apply(context.player()));
    }

    void apply(ServerPlayerEntity player) {
        if (!player.isAlive() || player.isSpectator() || player.isSneaking() || player.isUsingItem()
                || player.currentScreenHandler != player.playerScreenHandler) return;
        var world = player.getServerWorld();
        var hit = player.raycast(player.getBlockInteractionRange(), 1, false);
        if (!(hit instanceof BlockHitResult block) || hit.getType() != HitResult.Type.BLOCK) return;
        var pos = block.getBlockPos();
        if (!tray.equals(SortingBlock.trayAt(world, pos))
                || !SortingBlock.allowed(world.getBlockState(pos), world, pos, player)) return;
        var state = world.getBlockState(tray);
        int stage = state.get(Sieve.STAGE);
        if (!Sieve.canSift(stage)) return;
        // A short per-tray cooldown also covers simultaneous players. No tick advances
        // the sieve on its own, and no running task survives release or disconnect.
        if (world.getBlockTickScheduler().isQueued(tray, BlockInit.SIEVE)) return;
        world.scheduleBlockTick(tray, BlockInit.SIEVE, INTERVAL - 1);
        BlockInit.SIEVE.stroke(state, world, tray, player);
    }
}
