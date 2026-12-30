package net.thenotfish.alkimicraft.water;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.thenotfish.alkimicraft.AlkimiCraft;

/** A surface and the soil under it. Both volumes use the same signed units as SoilMoisture. */
public record SurfaceWater(BlockPos soil, int level, int interval, int untilNext, int moisture) implements CustomPayload {
    public static final Id<SurfaceWater> ID = new Id<>(AlkimiCraft.id("surface_water"));
    public static final PacketCodec<RegistryByteBuf, SurfaceWater> CODEC = PacketCodec.tuple(
            BlockPos.PACKET_CODEC, SurfaceWater::soil, PacketCodecs.INTEGER, SurfaceWater::level,
            PacketCodecs.INTEGER, SurfaceWater::interval, PacketCodecs.INTEGER, SurfaceWater::untilNext,
            PacketCodecs.INTEGER, SurfaceWater::moisture, SurfaceWater::new);

    @Override public Id<SurfaceWater> getId() { return ID; }

    void send(ServerWorld world) {
        for (var player : PlayerLookup.tracking(world, soil)) {
            if (ServerPlayNetworking.canSend(player, ID)) ServerPlayNetworking.send(player, this);
        }
    }
}
