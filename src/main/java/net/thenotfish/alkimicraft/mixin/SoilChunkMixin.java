package net.thenotfish.alkimicraft.mixin;

import net.minecraft.server.network.ChunkDataSender;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.chunk.WorldChunk;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.water.SoilMoisture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A player arriving mid-pour needs the current waterline, including after reloading a save. */
@Mixin(ChunkDataSender.class)
public abstract class SoilChunkMixin {
    @Inject(method = "sendChunkData", at = @At("TAIL"))
    private static void alkimicraft$syncSoil(ServerPlayNetworkHandler handler, ServerWorld world,
                                             WorldChunk chunk, CallbackInfo ci) {
        if (world.getRegistryKey() == AlkimiCraft.WORLD_KEY)
            SoilMoisture.sendChunk(handler.player, world, chunk.getPos());
    }
}
