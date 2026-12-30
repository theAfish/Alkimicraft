package net.thenotfish.alkimicraft.water;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.fluid.FlowableFluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.FluidInit;

/** A surface and the soil under it. Both volumes use the same signed units as SoilMoisture. */
public record SurfaceWater(BlockPos soil, int level, int interval, int untilNext, int moisture) implements CustomPayload {
    public static final Id<SurfaceWater> ID = new Id<>(AlkimiCraft.id("surface_water"));
    public static final PacketCodec<RegistryByteBuf, SurfaceWater> CODEC = PacketCodec.tuple(
            BlockPos.PACKET_CODEC, SurfaceWater::soil, PacketCodecs.INTEGER, SurfaceWater::level,
            PacketCodecs.INTEGER, SurfaceWater::interval, PacketCodecs.INTEGER, SurfaceWater::untilNext,
            PacketCodecs.INTEGER, SurfaceWater::moisture, SurfaceWater::new);

    @Override public Id<SurfaceWater> getId() { return ID; }

    /** Use Minecraft's own mapping from fluid levels to block states, heights and shapes. */
    public static FluidState fluid(int volume) {
        if (volume == 0) return Fluids.EMPTY.getDefaultState();
        FlowableFluid type = volume < 0 ? FluidInit.TOXIC_SEWAGE_STILL : Fluids.WATER;
        int units = Math.abs(volume);
        return units == SoilMoisture.BUCKET ? type.getStill(false) : type.getFlowing(units, false);
    }

    public static int volume(BlockState state) {
        if (!state.isOf(Blocks.WATER) && !state.isOf(BlockInit.TOXIC_SEWAGE)) return 0;
        var fluid = state.getFluidState();
        if (fluid.get(FlowableFluid.FALLING)) return 0;
        return state.isOf(Blocks.WATER) ? fluid.getLevel() : -fluid.getLevel();
    }

    void send(ServerWorld world) {
        for (var player : PlayerLookup.tracking(world, soil)) {
            if (ServerPlayNetworking.canSend(player, ID)) ServerPlayNetworking.send(player, this);
        }
    }
}
