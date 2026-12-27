package net.thenotfish.alkimicraft.weather;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.thenotfish.alkimicraft.AlkimiCraft;

import static net.minecraft.server.command.CommandManager.literal;

/** Operator-only, read-only surface measurements. One byte for relative Y,
 * one for strength or humidity. Wind angle is shared by the local forecast. */
public record ClimateMap(BlockPos center, boolean humidity, float angle, byte[] cells) implements CustomPayload {
    public static final int RADIUS = 5;
    public static final int SIDE = RADIUS * 2 + 1;
    private static final int SIZE = 2 * SIDE * SIDE;
    public static final Id<ClimateMap> ID = new Id<>(AlkimiCraft.id("climate_map"));
    public static final PacketCodec<RegistryByteBuf, ClimateMap> CODEC = PacketCodec.tuple(
            BlockPos.PACKET_CODEC, ClimateMap::center, PacketCodecs.BOOL, ClimateMap::humidity,
            PacketCodecs.FLOAT, ClimateMap::angle, PacketCodecs.byteArray(SIZE), ClimateMap::cells, ClimateMap::new);
    private enum Mode { WIND, HUMIDITY, OFF }
    private static final Map<UUID, Mode> ACTIVE = new HashMap<>();

    @Override public Id<ClimateMap> getId() { return ID; }
    public boolean valid(int index) { return cells.length == SIZE && cells[2 * index] != Byte.MIN_VALUE; }
    public int y(int index) { return center.getY() + cells[2 * index]; }
    public float value(int index) { return (cells[2 * index + 1] & 255) / 255f; }

    public static void init() {
        PayloadTypeRegistry.playS2C().register(ID, CODEC);
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, env) ->
                dispatcher.register(literal("alkiclimate").requires(s -> s.hasPermissionLevel(2))
                        .then(literal("wind").executes(c -> select(c.getSource(), Mode.WIND)))
                        .then(literal("humidity").executes(c -> select(c.getSource(), Mode.HUMIDITY)))
                        .then(literal("off").executes(c -> select(c.getSource(), Mode.OFF)))));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> ACTIVE.remove(handler.player.getUuid()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ACTIVE.clear());
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (ACTIVE.isEmpty() || server.getTicks() % 20 != 0) return;
            ACTIVE.entrySet().removeIf(entry -> {
                var player = server.getPlayerManager().getPlayer(entry.getKey());
                if (player == null || player.isDisconnected() || !ServerPlayNetworking.canSend(player, ID)) return true;
                var world = player.getServerWorld();
                var mode = entry.getValue();
                if (mode == Mode.OFF || !player.hasPermissionLevel(2) || world.getRegistryKey() != AlkimiCraft.WORLD_KEY) {
                    ServerPlayNetworking.send(player, new ClimateMap(BlockPos.ORIGIN, false, 0, new byte[0]));
                    return true;
                }
                ServerPlayNetworking.send(player, sample(world, player.getBlockPos(), mode == Mode.HUMIDITY,
                        DryClimate.get(world), world.getTime(), world.getTimeOfDay(), AshWind::strength));
                return false;
            });
        });
    }

    private static int select(ServerCommandSource source, Mode mode) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var player = source.getPlayerOrThrow();
        if (mode != Mode.OFF && player.getWorld().getRegistryKey() != AlkimiCraft.WORLD_KEY) {
            source.sendError(Text.translatable("wind.alkimicraft.dimension"));
            return 0;
        }
        // Commands only select a layer. Sampling and sending are rate limited above.
        ACTIVE.put(player.getUuid(), mode);
        return 1;
    }

    static ClimateMap sample(ServerWorld world, BlockPos center, boolean humidity, DryClimate climate,
                             long time, long day, DryClimate.Wind wind) {
        var weather = AshWind.forecast(time);
        byte[] cells = new byte[SIZE];
        Arrays.fill(cells, Byte.MIN_VALUE);
        for (int i = 0; i < SIZE / 2; i++) {
            int x = center.getX() + i % SIDE - RADIUS, z = center.getZ() + i / SIDE - RADIUS;
            if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;
            int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (Math.abs(y - center.getY()) > 6) continue;
            var p = new BlockPos(x, y, z);
            float value = humidity ? climate.report(day, p).humidity() : wind.at(world, p, weather);
            cells[2 * i] = (byte)(y - center.getY());
            cells[2 * i + 1] = (byte)Math.round(255 * Math.clamp(value, 0f, 1f));
        }
        return new ClimateMap(center, humidity, (float)weather.angle(), cells);
    }
}
