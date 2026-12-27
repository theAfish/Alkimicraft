package net.thenotfish.alkimicraft.blocks;

import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.init.BlockInit;

/** The client reports intent only. One server tick can earn at most one step. */
public final class PlumeHarvest {
    public static final int HAND_TICKS = 40, SHEAR_TICKS = 12;
    private static final Map<ServerPlayerEntity, PlumeHarvest> ACTIVE = new HashMap<>();
    private BlockPos pending;
    private int missed;
    private BlockPos target;
    private ServerWorld world;
    private ItemStack tool;
    private int slot, progress, session;

    public record Progress(int session, int percent) implements CustomPayload {
        public static final Id<Progress> ID = new Id<>(AlkimiCraft.id("plume_progress"));
        static final PacketCodec<RegistryByteBuf, Progress> CODEC = PacketCodec.tuple(
                PacketCodecs.VAR_INT, Progress::session, PacketCodecs.VAR_INT, Progress::percent, Progress::new);
        @Override public Id<Progress> getId() { return ID; }
    }

    public record Hold(BlockPos pos, boolean held, int session) implements CustomPayload {
        public static final Id<Hold> ID = new Id<>(AlkimiCraft.id("hold_plume"));
        static final PacketCodec<RegistryByteBuf, Hold> CODEC = PacketCodec.tuple(
                BlockPos.PACKET_CODEC, Hold::pos, PacketCodecs.BOOL, Hold::held, PacketCodecs.VAR_INT, Hold::session, Hold::new);

        @Override public Id<Hold> getId() { return ID; }
    }

    public static void init() {
        PayloadTypeRegistry.playS2C().register(Progress.ID, Progress.CODEC);
        PayloadTypeRegistry.playC2S().register(Hold.ID, Hold.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Hold.ID, (input, context) -> {
            if (!input.held()) ACTIVE.remove(context.player());
            else {
                var action = ACTIVE.computeIfAbsent(context.player(), key -> new PlumeHarvest());
                if (action.session != input.session()) action.progress = 0;
                action.session = input.session();
                action.pending = input.pos();
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server ->
                ACTIVE.entrySet().removeIf(entry -> !entry.getValue().tick(entry.getKey())));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> ACTIVE.remove(handler.player));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ACTIVE.clear());
    }

    private boolean tick(ServerPlayerEntity player) {
        boolean active = validateAndAdvance(player);
        if (ServerPlayNetworking.canSend(player, Progress.ID)) {
            int percent = active ? 100 * progress / duration(tool) : 0;
            ServerPlayNetworking.send(player, new Progress(session, percent));
        }
        return active;
    }

    private static int duration(ItemStack stack) {
        return stack.isEmpty() ? HAND_TICKS : SHEAR_TICKS;
    }

    // Replacing a stack with another copy of the same item also interrupts work.
    private boolean sameToolAndWorld(PlayerEntity player) {
        return tool == player.getMainHandStack() && slot == player.getInventory().selectedSlot
                && world == player.getWorld();
    }

    private boolean validateAndAdvance(ServerPlayerEntity player) {
        // Client frames may batch several use packets. Bridge at most two silent
        // ticks, still checking aim and tool. Never finish without fresh input.
        boolean fresh = pending != null;
        if (fresh) missed = 0;
        else if (++missed > 2 || target == null || !sameToolAndWorld(player)) return false;
        var pos = fresh ? pending : target;
        pending = null;
        var hit = player.raycast(player.getBlockInteractionRange(), 1, false);
        if (!(hit instanceof BlockHitResult block) || hit.getType() != HitResult.Type.BLOCK
                || !block.getBlockPos().equals(pos) || player.currentScreenHandler != player.playerScreenHandler)
            return false;
        if (!fresh && progress + 1 >= duration(tool))
            return canGather(player, world.getBlockState(pos));
        return advance(player, pos);
    }

    public static boolean canGather(PlayerEntity player, BlockState state) {
        var stack = player.getMainHandStack();
        return state.isOf(BlockInit.PLUMEGRASS) && state.get(Properties.AGE_3) == 3
                && player.isAlive() && !player.isSpectator() && !player.isSneaking() && !player.isUsingItem()
                && player.canModifyBlocks() && (stack.isOf(Items.SHEARS)
                || stack.isEmpty() && player.getOffHandStack().isEmpty());
    }

    /** Return true only while the same harvest still needs more input. */
    public boolean advance(PlayerEntity player, BlockPos pos) {
        var server = (ServerWorld) player.getWorld();
        var state = server.getBlockState(pos);
        if (!canGather(player, state) || !server.canPlayerModifyAt(player, pos)) {
            progress = 0;
            return false;
        }
        if (!pos.equals(target) || !sameToolAndWorld(player)) {
            world = server;
            target = pos.toImmutable();
            tool = player.getMainHandStack();
            slot = player.getInventory().selectedSlot;
            progress = 0;
        }
        if (++progress == duration(tool)) {
            progress = 0;
            ((PlumeDew) state.getBlock()).harvest(server, pos, state, player);
            return false;
        }
        if (progress % 8 == 4) {
            player.swingHand(Hand.MAIN_HAND, true);
            server.playSound(null, pos, SoundEvents.BLOCK_GRASS_HIT, SoundCategory.BLOCKS, .4f, 1.1f);
        }
        return true;
    }
}
